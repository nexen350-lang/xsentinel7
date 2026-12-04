import type { AppScanRecord, CheckedPackageItem, SavedScan } from '../types/virustotal';

const KEYS = {
  API_KEY: 'sentinel_vt_api_key',
  SAVED_SCANS: 'sentinel_saved_scans',
  APP_RECORDS: 'sentinel_app_records',
  PACKAGE_INVENTORY: 'sentinel_package_inventory',
  SHOW_HELP: 'sentinel_show_help',
  ASK_BEFORE_UPLOAD: 'sentinel_ask_before_upload',
  THEME: 'sentinel_theme',
  BUDGET_DAY: 'sentinel_budget_day_utc',
  BUDGET_USED: 'sentinel_budget_used',
} as const;

export const DAILY_LIMIT = 500;
export const PER_MINUTE_LIMIT = 4;
export const MIN_INTERVAL_MS = 16_000;
export const MAX_PER_RUN = 100;

export function todayUtc(): string {
  return new Date().toISOString().slice(0, 10);
}

export function getRemainingBudget(usedToday: number): number {
  return Math.max(0, DAILY_LIMIT - usedToday);
}

export function loadApiKey(): string {
  return localStorage.getItem(KEYS.API_KEY) || '';
}

export function saveApiKey(key: string): void {
  const trimmed = key.trim();
  if (trimmed) {
    localStorage.setItem(KEYS.API_KEY, trimmed);
  } else {
    localStorage.removeItem(KEYS.API_KEY);
  }
}

export function loadShowHelp(): boolean {
  const raw = localStorage.getItem(KEYS.SHOW_HELP);
  return raw === null ? true : raw === 'true';
}

export function saveShowHelp(val: boolean): void {
  localStorage.setItem(KEYS.SHOW_HELP, String(val));
}

export function loadAskBeforeUpload(): boolean {
  const raw = localStorage.getItem(KEYS.ASK_BEFORE_UPLOAD);
  return raw === null ? true : raw === 'true';
}

export function saveAskBeforeUpload(val: boolean): void {
  localStorage.setItem(KEYS.ASK_BEFORE_UPLOAD, String(val));
}

export function loadTheme(): 'dark' | 'light' {
  const raw = localStorage.getItem(KEYS.THEME);
  if (raw === 'light' || raw === 'dark') return raw;
  return window.matchMedia?.('(prefers-color-scheme: light)').matches ? 'light' : 'dark';
}

export function saveTheme(theme: 'dark' | 'light'): void {
  localStorage.setItem(KEYS.THEME, theme);
}

export function loadSavedScans(): SavedScan[] {
  try {
    const raw = localStorage.getItem(KEYS.SAVED_SCANS);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function persistSavedScans(scans: SavedScan[]): void {
  localStorage.setItem(KEYS.SAVED_SCANS, JSON.stringify(scans.slice(0, 100)));
}

export function loadAppRecords(): Record<string, AppScanRecord> {
  try {
    const raw = localStorage.getItem(KEYS.APP_RECORDS);
    if (!raw) return {};
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === 'object' ? parsed : {};
  } catch {
    return {};
  }
}

export function persistAppRecords(records: Record<string, AppScanRecord>): void {
  localStorage.setItem(KEYS.APP_RECORDS, JSON.stringify(records));
}

export function loadPackageInventory(): CheckedPackageItem[] {
  try {
    const raw = localStorage.getItem(KEYS.PACKAGE_INVENTORY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function persistPackageInventory(items: CheckedPackageItem[]): void {
  // Strip File objects before JSON serialization
  const serializable = items.map((item) => {
    const copy = { ...item };
    delete copy.file;
    return copy;
  });
  localStorage.setItem(KEYS.PACKAGE_INVENTORY, JSON.stringify(serializable));
}

export function loadRequestsUsedToday(): number {
  const today = todayUtc();
  const storedDay = localStorage.getItem(KEYS.BUDGET_DAY);
  if (storedDay !== today) {
    localStorage.setItem(KEYS.BUDGET_DAY, today);
    localStorage.setItem(KEYS.BUDGET_USED, '0');
    return 0;
  }
  const raw = Number(localStorage.getItem(KEYS.BUDGET_USED) || '0');
  return Number.isFinite(raw) ? raw : 0;
}

export function incrementRequestsUsedToday(): number {
  const today = todayUtc();
  const current = loadRequestsUsedToday();
  const next = current + 1;
  localStorage.setItem(KEYS.BUDGET_DAY, today);
  localStorage.setItem(KEYS.BUDGET_USED, String(next));
  return next;
}
