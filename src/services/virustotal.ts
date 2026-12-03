import { incrementRequestsUsedToday } from './storage';
import type {
  AnalysisStats,
  AppScanRecord,
  FileReportResponse,
  ScanPhase,
} from '../types/virustotal';

interface FileUploadResponse {
  data: {
    type: string;
    id: string;
  };
}

interface UrlSubmitResponse {
  data: {
    id: string;
    type?: string;
  };
}

interface AnalysisResponse {
  data: {
    id: string;
    type: string;
    attributes: {
      status?: string;
      stats?: AnalysisStats;
    };
  };
  meta?: {
    url_info?: {
      id?: string;
      url?: string;
    };
  };
}
import {
  getAnalysisTotal,
  isReportPopulated,
  normalizeUrl,
  PollSchedule,
  sleep,
  vtUrlId,
} from '../utils/format';

export class RateLimitException extends Error {
  readonly retryAfterSec?: number;
  constructor(
    message = 'VirusTotal rate limit reached (free tier allows 4 requests/min and 500/day). Please wait a moment and try again.',
    retryAfterSec?: number
  ) {
    super(message);
    this.name = 'RateLimitException';
    this.retryAfterSec = retryAfterSec;
  }
}

export class VtHttpException extends Error {
  readonly status: number;
  constructor(status: number, message: string) {
    super(message);
    this.name = 'VtHttpException';
    this.status = status;
  }
}

async function parseErrorDetail(res: Response, fallback: string): Promise<string> {
  try {
    const json = (await res.json()) as { error?: { message?: string } };
    if (json?.error?.message) return json.error.message;
  } catch {
    // ignore JSON parse errors
  }
  return `${fallback} (HTTP ${res.status})`;
}

async function vtFetchJson<T>(
  url: string,
  apiKey: string,
  init: RequestInit = {},
  context = 'Request failed'
): Promise<{ status: number; data: T | null; retryAfterSec?: number }> {
  incrementRequestsUsedToday();
  const res = await fetch(url, {
    ...init,
    headers: {
      'x-apikey': apiKey,
      Accept: 'application/json',
      ...(init.headers || {}),
    },
  });

  const retryHeader = res.headers.get('Retry-After');
  const retryAfterSec = retryHeader ? Math.min(120, Math.max(0, Number(retryHeader) || 0)) : undefined;

  if (res.status === 404) {
    return { status: 404, data: null, retryAfterSec };
  }
  if (res.status === 429) {
    throw new RateLimitException(undefined, retryAfterSec);
  }
  if (!res.ok) {
    const msg = await parseErrorDetail(res, context);
    throw new VtHttpException(res.status, msg);
  }

  const data = (await res.json()) as T;
  return { status: res.status, data, retryAfterSec };
}

export async function getFileReport(
  apiKey: string,
  hash: string,
  signal?: AbortSignal
): Promise<FileReportResponse | null> {
  const { status, data } = await vtFetchJson<FileReportResponse>(
    `/api/vt/files/${encodeURIComponent(hash)}`,
    apiKey,
    { signal },
    'Could not load file report'
  );
  if (status === 404) return null;
  return data;
}

export async function getUrlReport(
  apiKey: string,
  urlId: string,
  signal?: AbortSignal
): Promise<FileReportResponse | null> {
  const { status, data } = await vtFetchJson<FileReportResponse>(
    `/api/vt/urls/${encodeURIComponent(urlId)}`,
    apiKey,
    { signal },
    'Could not load URL report'
  );
  if (status === 404) return null;
  return data;
}

export async function submitUrl(
  apiKey: string,
  url: string,
  signal?: AbortSignal
): Promise<UrlSubmitResponse> {
  const { data } = await vtFetchJson<UrlSubmitResponse>(
    '/api/vt/urls',
    apiKey,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ url }),
      signal,
    },
    'Could not submit the URL'
  );
  if (!data) throw new Error('Empty response from VirusTotal URL submission');
  return data;
}

export function uploadFileWithProgress(
  apiKey: string,
  file: File,
  onProgress: (fraction: number) => void,
  signal?: AbortSignal
): Promise<FileUploadResponse> {
  incrementRequestsUsedToday();
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open('POST', '/api/vt/files/upload');
    xhr.setRequestHeader('x-apikey', apiKey);
    xhr.setRequestHeader('Accept', 'application/json');

    const onAbort = () => {
      xhr.abort();
      reject(new DOMException('Aborted', 'AbortError'));
    };
    if (signal?.aborted) {
      onAbort();
      return;
    }
    signal?.addEventListener('abort', onAbort, { once: true });

    xhr.upload.onprogress = (ev) => {
      if (ev.lengthComputable && ev.total > 0) {
        onProgress(Math.min(1, Math.max(0, ev.loaded / ev.total)));
      }
    };

    xhr.onload = () => {
      signal?.removeEventListener('abort', onAbort);
      if (xhr.status === 429) {
        const retry = Number(xhr.getResponseHeader('Retry-After') || '0');
        reject(new RateLimitException(undefined, Number.isFinite(retry) ? retry : undefined));
        return;
      }
      if (xhr.status >= 200 && xhr.status < 300) {
        try {
          resolve(JSON.parse(xhr.responseText) as FileUploadResponse);
        } catch {
          reject(new Error('Invalid upload response from server'));
        }
        return;
      }
      let msg = `Upload failed (HTTP ${xhr.status})`;
      try {
        const parsed = JSON.parse(xhr.responseText) as { error?: { message?: string } };
        if (parsed?.error?.message) msg = parsed.error.message;
      } catch {
        // ignore
      }
      reject(new VtHttpException(xhr.status, msg));
    };

    xhr.onerror = () => {
      signal?.removeEventListener('abort', onAbort);
      reject(new Error('Network error while uploading file'));
    };

    const form = new FormData();
    form.append('file', file, file.name || 'file.bin');
    xhr.send(form);
  });
}

const ANALYSIS_TIMEOUT_MS = 6 * 60 * 1000;
const ANALYSIS_POLL_INITIAL_MS = 4_000;
const ANALYSIS_POLL_MAX_MS = 20_000;
const POPULATE_INITIAL_MS = 2_500;
const POPULATE_MAX_MS = 12_000;
const POPULATE_RETRIES = 5;

async function awaitAnalysisCompletion(
  apiKey: string,
  analysisId: string,
  onPhase: (phase: ScanPhase) => void,
  signal?: AbortSignal
): Promise<string | undefined> {
  const deadline = Date.now() + ANALYSIS_TIMEOUT_MS;
  const schedule = new PollSchedule(ANALYSIS_POLL_INITIAL_MS, ANALYSIS_POLL_MAX_MS);
  let urlInfoId: string | undefined;

  while (Date.now() < deadline) {
    onPhase('ANALYZING');
    await sleep(schedule.nextDelayMs(), signal);
    try {
      const { data } = await vtFetchJson<AnalysisResponse>(
        `/api/vt/analyses/${encodeURIComponent(analysisId)}`,
        apiKey,
        { signal },
        'Could not poll analysis'
      );
      if (data) {
        urlInfoId = data.meta?.url_info?.id || urlInfoId;
        if (data.data.attributes.status === 'completed') {
          return urlInfoId;
        }
      }
    } catch (err) {
      if (err instanceof DOMException && err.name === 'AbortError') throw err;
      if (err instanceof RateLimitException) {
        const waitMs = (err.retryAfterSec ?? 16) * 1000;
        await sleep(waitMs, signal);
        continue;
      }
      // Continue polling on transient errors until deadline
    }
  }
  return urlInfoId;
}

async function fetchPopulatedReport(
  apiKey: string,
  id: string,
  isUrl: boolean,
  onPhase: (phase: ScanPhase) => void,
  signal?: AbortSignal
): Promise<FileReportResponse> {
  const fetcher = () => (isUrl ? getUrlReport(apiKey, id, signal) : getFileReport(apiKey, id, signal));
  let last = await fetcher();
  const schedule = new PollSchedule(POPULATE_INITIAL_MS, POPULATE_MAX_MS, 1.8);

  for (let tries = 0; tries < POPULATE_RETRIES; tries++) {
    if (isReportPopulated(last)) return last!;
    onPhase('ANALYZING');
    await sleep(schedule.nextDelayMs(), signal);
    last = await fetcher();
  }

  if (isReportPopulated(last)) return last!;
  throw new Error('VirusTotal is still analyzing this item. Please try again in a minute.');
}

export interface FileHashCheckResult {
  needsConsent: boolean;
  sha256: string;
  report?: FileReportResponse;
}

export async function checkFileOrUpload(
  apiKey: string,
  sha256: string,
  file: File,
  askBeforeUpload: boolean,
  onUpdate: (phase: ScanPhase, progress: number | null) => void,
  signal?: AbortSignal
): Promise<FileHashCheckResult> {
  onUpdate('CHECKING', null);
  const existing = await getFileReport(apiKey, sha256, signal);
  if (existing && isReportPopulated(existing)) {
    return { needsConsent: false, sha256, report: existing };
  }

  if (askBeforeUpload) {
    return { needsConsent: true, sha256 };
  }

  const report = await uploadAndAnalyzeFile(apiKey, sha256, file, onUpdate, signal);
  return { needsConsent: false, sha256, report };
}

export async function uploadAndAnalyzeFile(
  apiKey: string,
  sha256: string,
  file: File,
  onUpdate: (phase: ScanPhase, progress: number | null) => void,
  signal?: AbortSignal
): Promise<FileReportResponse> {
  onUpdate('UPLOADING', 0);
  const uploadRes = await uploadFileWithProgress(
    apiKey,
    file,
    (fraction) => onUpdate('UPLOADING', fraction),
    signal
  );

  await awaitAnalysisCompletion(
    apiKey,
    uploadRes.data.id,
    (phase) => onUpdate(phase, null),
    signal
  );

  onUpdate('FETCHING', null);
  return fetchPopulatedReport(
    apiKey,
    sha256,
    false,
    (phase) => onUpdate(phase, null),
    signal
  );
}

export async function scanUrl(
  apiKey: string,
  rawUrl: string,
  onUpdate: (phase: ScanPhase, progress: number | null) => void,
  signal?: AbortSignal
): Promise<FileReportResponse> {
  const normalized = normalizeUrl(rawUrl);
  const precomputedId = vtUrlId(normalized);

  onUpdate('CHECKING', null);
  try {
    const cached = await getUrlReport(apiKey, precomputedId, signal);
    if (cached && isReportPopulated(cached)) {
      return cached;
    }
  } catch (err) {
    if (err instanceof RateLimitException) throw err;
    if (err instanceof VtHttpException && err.status === 401) throw err;
  }

  onUpdate('SUBMITTING', null);
  const submitted = await submitUrl(apiKey, normalized, signal);

  const urlInfoId = await awaitAnalysisCompletion(
    apiKey,
    submitted.data.id,
    (phase) => onUpdate(phase, null),
    signal
  );

  onUpdate('FETCHING', null);
  return fetchPopulatedReport(
    apiKey,
    urlInfoId || precomputedId,
    true,
    (phase) => onUpdate(phase, null),
    signal
  );
}

export async function refreshSavedReport(
  apiKey: string,
  id: string,
  isUrl: boolean
): Promise<FileReportResponse | null> {
  return isUrl ? getUrlReport(apiKey, id) : getFileReport(apiKey, id);
}

export async function checkHashOnly(
  apiKey: string,
  packageName: string,
  sha256: string,
  sizeBytes: number,
  signal?: AbortSignal
): Promise<AppScanRecord> {
  const report = await getFileReport(apiKey, sha256, signal);
  const now = Date.now();
  if (!report) {
    return {
      packageName,
      sha256,
      sizeBytes,
      checkedAt: now,
      outcome: 'UNKNOWN',
      malicious: 0,
      suspicious: 0,
      total: 0,
    };
  }
  const stats = report.data.attributes.last_analysis_stats;
  return {
    packageName,
    sha256,
    sizeBytes,
    checkedAt: now,
    outcome: 'KNOWN',
    malicious: stats?.malicious ?? 0,
    suspicious: stats?.suspicious ?? 0,
    total: getAnalysisTotal(stats),
  };
}
