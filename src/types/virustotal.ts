export interface AnalysisStats {
  harmless: number;
  malicious: number;
  suspicious: number;
  undetected: number;
  'type-unsupported'?: number;
  timeout?: number;
  'confirmed-timeout'?: number;
  failure?: number;
}

export interface EngineResult {
  engine_name: string;
  category: string; // "malicious" | "suspicious" | "harmless" | "undetected" | "type-unsupported" | "timeout" | "failure"
  result?: string | null;
  method?: string | null;
  engine_version?: string | null;
  engine_update?: string | null;
}

export interface Votes {
  harmless: number;
  malicious: number;
}

export interface TridResult {
  file_type: string;
  probability: number;
}

export interface ThreatCount {
  count: number;
  value: string;
}

export interface PopularThreatClassification {
  suggested_threat_label?: string | null;
  popular_threat_category?: ThreatCount[];
  popular_threat_name?: ThreatCount[];
}

export interface SandboxVerdict {
  category?: string | null;
  sandbox_name?: string | null;
  confidence?: number | null;
  malware_classification?: string[];
  malware_names?: string[];
}

export interface YaraResult {
  rule_name?: string | null;
  ruleset_name?: string | null;
  description?: string | null;
  author?: string | null;
  source?: string | null;
}

export interface AndroguardInfo {
  Package?: string | null;
  main_activity?: string | null;
  internal_version?: string | number | null;
  MinSdkVersion?: string | number | null;
  TargetSdkVersion?: string | number | null;
  Activities?: string[];
  Services?: string[];
  Receivers?: string[];
  Providers?: string[];
  Libraries?: string[];
  Permissions?: Record<string, unknown> | null;
  RiskIndicator?: Record<string, unknown> | null;
  certificate?: Record<string, unknown> | null;
}

export interface ReportAttributes {
  last_analysis_stats?: AnalysisStats;
  last_analysis_results?: Record<string, EngineResult>;
  meaningful_name?: string | null;
  names?: string[];
  size?: number;
  magic?: string | null;
  type_description?: string | null;
  type_extension?: string | null;
  type_tags?: string[];
  tags?: string[];
  trid?: TridResult[];
  md5?: string | null;
  sha1?: string | null;
  sha256?: string | null;
  ssdeep?: string | null;
  tlsh?: string | null;
  vhash?: string | null;
  authentihash?: string | null;
  permhash?: string | null;
  reputation?: number | null;
  total_votes?: Votes | null;
  first_submission_date?: number | null;
  last_submission_date?: number | null;
  last_analysis_date?: number | null;
  creation_date?: number | null;
  times_submitted?: number | null;
  unique_sources?: number | null;
  popular_threat_classification?: PopularThreatClassification | null;
  sandbox_verdicts?: Record<string, SandboxVerdict>;
  crowdsourced_yara_results?: YaraResult[];
  androguard?: AndroguardInfo | null;
  signature_info?: Record<string, unknown> | null;
  pe_info?: Record<string, unknown> | null;
  exiftool?: Record<string, unknown> | null;
  bundle_info?: Record<string, unknown> | null;
  // URL-specific
  url?: string | null;
  final_url?: string | null;
  title?: string | null;
  categories?: Record<string, string>;
  last_http_response_code?: number | null;
  last_http_response_content_length?: number | null;
  redirection_chain?: string[];
  outgoing_links?: string[];
  threat_names?: string[];
  // Dynamic catch-all for any extra VirusTotal attributes
  [key: string]: unknown;
}

export interface FileData {
  id: string;
  type: string;
  attributes: ReportAttributes;
}

export interface FileReportResponse {
  data: FileData;
}

export interface SavedScan {
  id: string;
  isUrl: boolean;
  label: string;
  savedAt: number;
  report: FileReportResponse;
}

export type AppScanOutcome = 'KNOWN' | 'UNKNOWN';

export interface AppScanRecord {
  packageName: string; // unique ID (filename or package identifier)
  sha256: string;
  sizeBytes: number;
  checkedAt: number;
  outcome: AppScanOutcome;
  malicious: number;
  suspicious: number;
  total: number;
}

export interface CheckedPackageItem {
  id: string;
  name: string;
  packageName: string;
  sha256: string;
  sizeBytes: number;
  isSystem?: boolean;
  file?: File;
}

export type ScanPhase = 'CHECKING' | 'UPLOADING' | 'SUBMITTING' | 'ANALYZING' | 'FETCHING';

export type Verdict = 'MALICIOUS' | 'SUSPICIOUS' | 'SAFE' | 'UNKNOWN';

export type DashboardSubScreen =
  | 'Home'
  | 'UrlScan'
  | 'CustomFileScan'
  | 'AppHashScan'
  | 'SavedScans'
  | 'Settings';

export type ScanState =
  | { status: 'Idle' }
  | {
      status: 'Loading';
      message: string;
      progress: number | null;
      phase: ScanPhase;
      startedAt: number;
      label: string;
    }
  | {
      status: 'UploadConsent';
      label: string;
      sizeBytes: number;
      sha256: string;
      file: File;
    }
  | { status: 'Success'; report: FileReportResponse; label: string }
  | { status: 'Error'; errorMsg: string; isRateLimit: boolean };

export type StopReason = 'COMPLETED' | 'RUN_LIMIT' | 'DAILY_LIMIT' | 'RATE_LIMITED' | 'NO_API_KEY' | 'CANCELLED';

export type BulkCheckState =
  | { status: 'Idle' }
  | { status: 'Running'; done: number; total: number; currentName: string }
  | {
      status: 'Finished';
      checked: number;
      unknown: number;
      flagged: number;
      failed: number;
      remainingApps: number;
      reason: StopReason;
    };
