import type { AnalysisStats, FileReportResponse, SavedScan, Verdict } from '../types/virustotal';

export function formatFileSize(bytes?: number | null): string {
  if (bytes === undefined || bytes === null || Number.isNaN(bytes) || bytes < 0) return '—';
  if (bytes < 1024) return `${bytes} B`;
  const units = ['KB', 'MB', 'GB', 'TB'];
  let val = bytes / 1024;
  let idx = 0;
  while (val >= 1024 && idx < units.length - 1) {
    val /= 1024;
    idx++;
  }
  return `${val.toFixed(val >= 100 ? 0 : val >= 10 ? 1 : 2)} ${units[idx]}`;
}

export function formatEpochSeconds(epochSec?: number | null): string {
  if (!epochSec) return '—';
  const date = new Date(epochSec * 1000);
  if (Number.isNaN(date.getTime())) return '—';
  return date.toLocaleString(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatElapsedMmSs(startedAt: number, nowMs: number): string {
  const sec = Math.max(0, Math.floor((nowMs - startedAt) / 1000));
  const mm = String(Math.floor(sec / 60)).padStart(2, '0');
  const ss = String(sec % 60).padStart(2, '0');
  return `${mm}:${ss}`;
}

export function normalizeUrl(url: string): string {
  const trimmed = url.trim();
  if (/^https?:\/\//i.test(trimmed)) return trimmed;
  return `http://${trimmed}`;
}

export function isValidUrlLike(text: string): boolean {
  const trimmed = text.trim();
  if (!trimmed || /\s/.test(trimmed)) return false;
  try {
    const candidate = normalizeUrl(trimmed);
    const parsed = new URL(candidate);
    return parsed.hostname.includes('.');
  } catch {
    return false;
  }
}

/** VirusTotal URL identifier: base64url(url) without '=' padding */
export function vtUrlId(url: string): string {
  const bytes = new TextEncoder().encode(url);
  let binary = '';
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

export function getAnalysisTotal(stats?: AnalysisStats): number {
  if (!stats) return 0;
  return (stats.harmless || 0) + (stats.malicious || 0) + (stats.suspicious || 0) + (stats.undetected || 0);
}

export function getVerdict(stats?: AnalysisStats): Verdict {
  if (!stats) return 'UNKNOWN';
  if ((stats.malicious || 0) > 0) return 'MALICIOUS';
  if ((stats.suspicious || 0) > 0) return 'SUSPICIOUS';
  if (getAnalysisTotal(stats) > 0) return 'SAFE';
  return 'UNKNOWN';
}

export function isReportPopulated(report?: FileReportResponse | null): boolean {
  const attrs = report?.data?.attributes;
  if (!attrs) return false;
  const resultsCount = attrs.last_analysis_results ? Object.keys(attrs.last_analysis_results).length : 0;
  return resultsCount > 0 || getAnalysisTotal(attrs.last_analysis_stats) > 0;
}

export function savedScanFrom(
  report: FileReportResponse,
  savedAt: number = Date.now(),
  labelOverride?: string
): SavedScan {
  const attr = report.data.attributes;
  const isUrl = report.data.type === 'url' || Boolean(attr.url);
  const meaningful =
    attr.meaningful_name &&
    attr.meaningful_name.trim().length > 0 &&
    attr.meaningful_name.toLowerCase() !== 'base.apk'
      ? attr.meaningful_name
      : null;

  const firstOtherName = attr.names?.find(
    (n) => n && n.trim().length > 0 && n.toLowerCase() !== 'base.apk'
  );

  const label =
    (labelOverride && labelOverride.trim().length > 0 ? labelOverride.trim() : null) ??
    meaningful ??
    (attr.url && attr.url.trim().length > 0 ? attr.url : null) ??
    (attr.androguard?.Package && attr.androguard.Package.trim().length > 0
      ? attr.androguard.Package
      : null) ??
    firstOtherName ??
    attr.sha256 ??
    report.data.id;

  return {
    id: report.data.id,
    isUrl,
    label,
    savedAt,
    report,
  };
}

export async function calculateSha256(file: File): Promise<string> {
  const buffer = await file.arrayBuffer();
  const digest = await crypto.subtle.digest('SHA-256', buffer);
  const bytes = new Uint8Array(digest);
  return Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

export class PollSchedule {
  private currentMs: number;
  private readonly maxMs: number;
  private readonly factor: number;

  constructor(initialMs: number, maxMs: number, factor = 1.6) {
    this.currentMs = Math.min(initialMs, maxMs);
    this.maxMs = maxMs;
    this.factor = factor;
  }

  nextDelayMs(): number {
    const val = this.currentMs;
    this.currentMs = Math.min(Math.floor(this.currentMs * this.factor), this.maxMs);
    return val;
  }
}

export function sleep(ms: number, signal?: AbortSignal): Promise<void> {
  return new Promise((resolve, reject) => {
    if (signal?.aborted) {
      reject(new DOMException('Aborted', 'AbortError'));
      return;
    }
    const timer = window.setTimeout(() => {
      signal?.removeEventListener('abort', onAbort);
      resolve();
    }, ms);
    const onAbort = () => {
      window.clearTimeout(timer);
      reject(new DOMException('Aborted', 'AbortError'));
    };
    signal?.addEventListener('abort', onAbort, { once: true });
  });
}
