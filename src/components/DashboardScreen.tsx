import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Bookmark,
  CheckCircle2,
  ClipboardPaste,
  Eye,
  EyeOff,
  ExternalLink,
  FileText,
  FileUp,
  Globe,
  Hourglass,
  Info,
  KeyRound,
  Lock,
  Moon,
  Package,
  Plus,
  Send,
  Settings,
  Shield,
  ShieldAlert,
  ShieldCheck,
  ShieldX,
  Smartphone,
  Sun,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import { CookieBadge } from './VetoLogo';
import { DAILY_LIMIT, MIN_INTERVAL_MS, getRemainingBudget } from '../services/storage';
import type {
  AppScanRecord,
  BulkCheckState,
  CheckedPackageItem,
  DashboardSubScreen,
  SavedScan,
  ScanPhase,
  ScanState,
} from '../types/virustotal';
import {
  formatElapsedMmSs,
  formatEpochSeconds,
  formatFileSize,
  getAnalysisTotal,
  isValidUrlLike,
} from '../utils/format';

const VT_API_KEY_URL = 'https://www.virustotal.com/gui/my-apikey';
const LOW_BUDGET_THRESHOLD = 40;

interface DashboardScreenProps {
  scanState: ScanState;
  apiKeySaved: boolean;
  savedScans: SavedScan[];
  requestsUsedToday: number;
  showHelp: boolean;
  askBeforeUpload: boolean;
  theme: 'dark' | 'light';
  packages: CheckedPackageItem[];
  appRecords: Record<string, AppScanRecord>;
  bulkCheck: BulkCheckState;
  onScanUrl: (url: string) => void;
  onScanFile: (file: File, label?: string) => void;
  onSaveApiKey: (key: string) => void;
  onSetShowHelp: (val: boolean) => void;
  onSetAskBeforeUpload: (val: boolean) => void;
  onToggleTheme: () => void;
  onOpenSavedScan: (saved: SavedScan) => void;
  onDeleteSavedScan: (id: string) => void;
  onConfirmUpload: () => void;
  onDeclineUpload: () => void;
  onDismissError: () => void;
  onAddPackageFiles: (files: FileList | File[]) => void;
  onRemovePackage: (id: string) => void;
  onCheckAllHashes: () => void;
  onCancelBulkCheck: () => void;
  onAcknowledgeBulkCheck: () => void;
}

export const DashboardScreen: React.FC<DashboardScreenProps> = ({
  scanState,
  apiKeySaved,
  savedScans,
  requestsUsedToday,
  showHelp,
  askBeforeUpload,
  theme,
  packages,
  appRecords,
  bulkCheck,
  onScanUrl,
  onScanFile,
  onSaveApiKey,
  onSetShowHelp,
  onSetAskBeforeUpload,
  onToggleTheme,
  onOpenSavedScan,
  onDeleteSavedScan,
  onConfirmUpload,
  onDeclineUpload,
  onDismissError,
  onAddPackageFiles,
  onRemovePackage,
  onCheckAllHashes,
  onCancelBulkCheck,
  onAcknowledgeBulkCheck,
}) => {
  const [currentScreen, setCurrentScreen] = useState<DashboardSubScreen>('Home');
  const [clipboardUrl, setClipboardUrl] = useState<string | null>(null);
  const [backgrounded, setBackgrounded] = useState(false);
  const [bulkActionExpanded, setBulkActionExpanded] = useState(false);
  const [showRunWarning, setShowRunWarning] = useState(false);

  const loadingStartedAt = scanState.status === 'Loading' ? scanState.startedAt : null;
  useEffect(() => {
    if (loadingStartedAt !== null) {
      setBackgrounded(false);
    }
  }, [loadingStartedAt]);

  useEffect(() => {
    if (!bulkActionExpanded) return;
    const t = window.setTimeout(() => setBulkActionExpanded(false), 12_000);
    return () => window.clearTimeout(t);
  }, [bulkActionExpanded]);

  useEffect(() => {
    if (currentScreen !== 'AppHashScan') {
      setBulkActionExpanded(false);
    }
  }, [currentScreen]);

  const tryReadClipboard = async () => {
    try {
      if (!navigator.clipboard?.readText) return;
      const text = (await navigator.clipboard.readText()).trim();
      if (isValidUrlLike(text)) {
        setClipboardUrl(text);
      }
    } catch {
      // Clipboard read requires permission in browser; ignore quietly
    }
  };

  const pendingCount = useMemo(
    () =>
      packages.filter((pkg) => {
        const rec = appRecords[pkg.packageName];
        return !(rec && rec.sizeBytes === pkg.sizeBytes && rec.sha256 === pkg.sha256);
      }).length,
    [packages, appRecords]
  );

  const screenTitle =
    currentScreen === 'Home'
      ? 'Sentinel'
      : currentScreen === 'UrlScan'
        ? 'Link Scanner'
        : currentScreen === 'CustomFileScan'
          ? 'File Scanner'
          : currentScreen === 'AppHashScan'
            ? 'App Hash Scanner'
            : currentScreen === 'SavedScans'
              ? 'Saved Scans'
              : 'Settings';

  return (
    <div className="min-h-screen bg-[var(--vt-bg)] text-[var(--vt-on-bg)]">
      {/* Top Bar */}
      <header className="sticky top-0 z-30 border-b border-[var(--vt-outline-variant)] bg-[var(--vt-surface)]/95 backdrop-blur-md">
        <div className="max-w-4xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            {currentScreen !== 'Home' && (
              <button
                type="button"
                onClick={() => setCurrentScreen('Home')}
                aria-label="Back to home"
                className="p-2 rounded-xl hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface)] transition-colors shrink-0"
              >
                <ArrowLeft className="w-5 h-5" />
              </button>
            )}
            <h1 className="text-xl font-extrabold tracking-tight text-[var(--vt-on-surface)] truncate">
              {screenTitle}
            </h1>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            {currentScreen === 'AppHashScan' && (
              <button
                type="button"
                disabled={!apiKeySaved || packages.length === 0 || bulkCheck.status === 'Running'}
                onClick={() => {
                  if (bulkActionExpanded) {
                    setBulkActionExpanded(false);
                    setShowRunWarning(true);
                  } else {
                    setBulkActionExpanded(true);
                  }
                }}
                className="inline-flex items-center gap-2 px-3.5 py-2 rounded-xl bg-[var(--vt-secondary-container)] text-[var(--vt-on-secondary-container)] text-xs font-bold disabled:opacity-45 disabled:cursor-not-allowed transition-all"
              >
                <ShieldCheck className="w-4 h-4 shrink-0" />
                {bulkActionExpanded && <span className="whitespace-nowrap">Check all hashes</span>}
              </button>
            )}
            <button
              type="button"
              onClick={onToggleTheme}
              aria-label={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
              className="p-2.5 rounded-xl hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface-variant)] transition-colors"
            >
              {theme === 'dark' ? <Sun className="w-5 h-5" /> : <Moon className="w-5 h-5" />}
            </button>
            {currentScreen === 'Home' && (
              <button
                type="button"
                onClick={() => setCurrentScreen('Settings')}
                aria-label="Settings"
                className="p-2.5 rounded-xl hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface-variant)] transition-colors"
              >
                <Settings className="w-5 h-5" />
              </button>
            )}
          </div>
        </div>
      </header>

      {/* Backgrounded Scan Banner */}
      {scanState.status === 'Loading' && backgrounded && (
        <div className="max-w-4xl mx-auto px-4 sm:px-6 pt-4">
          <button
            type="button"
            onClick={() => setBackgrounded(false)}
            className="w-full rounded-2xl border border-[var(--vt-primary)]/40 bg-[var(--vt-primary-container)]/50 px-4 py-3 flex items-center justify-between gap-3 text-left"
          >
            <div className="flex items-center gap-3 min-w-0">
              <Hourglass className="w-4 h-4 text-[var(--vt-primary)] shrink-0" />
              <div className="min-w-0">
                <div className="text-xs font-bold text-[var(--vt-on-primary-container)] truncate">
                  {scanState.label}: {scanState.message}
                </div>
                <div className="text-[11px] text-[var(--vt-on-surface-variant)]">
                  Running in background — click to view progress
                </div>
              </div>
            </div>
            <span className="text-xs font-bold text-[var(--vt-primary)] shrink-0">View</span>
          </button>
        </div>
      )}

      {/* Main Content */}
      <main className="max-w-4xl mx-auto px-4 sm:px-6 py-6">
        {currentScreen === 'Home' && (
          <HomeView
            apiKeySaved={apiKeySaved}
            clipboardUrl={clipboardUrl}
            savedCount={savedScans.length}
            requestsUsedToday={requestsUsedToday}
            packagesCount={packages.length}
            onCheckClipboard={tryReadClipboard}
            onScanClipboard={(u) => onScanUrl(u)}
            onNavigate={setCurrentScreen}
          />
        )}

        {currentScreen === 'UrlScan' && (
          <UrlScanView
            apiKeySaved={apiKeySaved}
            clipboardUrl={clipboardUrl}
            onReadClipboard={tryReadClipboard}
            onScan={onScanUrl}
          />
        )}

        {currentScreen === 'CustomFileScan' && (
          <CustomFileScanView apiKeySaved={apiKeySaved} onScanFile={onScanFile} />
        )}

        {currentScreen === 'AppHashScan' && (
          <AppHashScanView
            apiKeySaved={apiKeySaved}
            packages={packages}
            appRecords={appRecords}
            bulkCheck={bulkCheck}
            requestsUsedToday={requestsUsedToday}
            pendingCount={pendingCount}
            onAddFiles={onAddPackageFiles}
            onRemovePackage={onRemovePackage}
            onOpenBulkWarning={() => setShowRunWarning(true)}
            onCancelBulk={onCancelBulkCheck}
            onAcknowledgeBulk={onAcknowledgeBulkCheck}
            onScanPackageFile={(item) => {
              if (item.file) onScanFile(item.file, item.name);
            }}
          />
        )}

        {currentScreen === 'SavedScans' && (
          <SavedScansView
            savedScans={savedScans}
            onOpen={onOpenSavedScan}
            onDelete={onDeleteSavedScan}
          />
        )}

        {currentScreen === 'Settings' && (
          <SettingsView
            apiKeySaved={apiKeySaved}
            showHelp={showHelp}
            askBeforeUpload={askBeforeUpload}
            theme={theme}
            onSaveApiKey={onSaveApiKey}
            onSetShowHelp={onSetShowHelp}
            onSetAskBeforeUpload={onSetAskBeforeUpload}
            onToggleTheme={onToggleTheme}
          />
        )}
      </main>

      {/* Scanning Overlay */}
      {scanState.status === 'Loading' && !backgrounded && (
        <ScanningOverlay loading={scanState} onRunInBackground={() => setBackgrounded(true)} />
      )}

      {/* Upload Consent Dialog */}
      {scanState.status === 'UploadConsent' && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="max-w-md w-full rounded-3xl bg-[var(--vt-surface)] border border-[var(--vt-outline-variant)] p-6 space-y-4 shadow-xl">
            <div className="flex items-center gap-3">
              <div className="p-2.5 rounded-2xl bg-[var(--vt-primary-container)] text-[var(--vt-on-primary-container)]">
                <Upload className="w-5 h-5" />
              </div>
              <h2 className="text-lg font-extrabold text-[var(--vt-on-surface)]">
                Upload unknown file?
              </h2>
            </div>
            <p className="text-sm text-[var(--vt-on-surface-variant)] leading-relaxed">
              VirusTotal does not have a report for{' '}
              <span className="font-bold text-[var(--vt-on-surface)]">{scanState.label}</span> (
              {formatFileSize(scanState.sizeBytes)}). Analyzing it requires uploading the full
              file. Uploaded files are shared with VirusTotal&apos;s security partners and cannot be
              withdrawn.
            </p>
            <div className="p-3 rounded-xl bg-[var(--vt-surface-low)] border border-[var(--vt-outline-variant)]/60">
              <div className="text-[11px] font-bold text-[var(--vt-on-surface-variant)]">
                Computed SHA-256
              </div>
              <div className="text-xs font-mono text-[var(--vt-on-surface)] break-all mt-0.5">
                {scanState.sha256}
              </div>
            </div>
            <div className="flex items-center justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={onDeclineUpload}
                className="px-4 py-2.5 rounded-xl text-sm font-bold text-[var(--vt-on-surface-variant)] hover:bg-[var(--vt-surface-high)] transition-colors"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={onConfirmUpload}
                className="px-5 py-2.5 rounded-xl aurora-bg text-white text-sm font-bold hover:opacity-95 transition-opacity"
              >
                Upload &amp; analyze
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Error Dialog */}
      {scanState.status === 'Error' && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="max-w-md w-full rounded-3xl bg-[var(--vt-surface)] border border-[var(--vt-outline-variant)] p-6 space-y-4 shadow-xl">
            <div className="flex items-center gap-3">
              <div
                className="p-2.5 rounded-2xl"
                style={{
                  backgroundColor: scanState.isRateLimit
                    ? 'var(--vt-warning-container)'
                    : 'var(--vt-danger-container)',
                  color: scanState.isRateLimit
                    ? 'var(--vt-on-warning-container)'
                    : 'var(--vt-on-danger-container)',
                }}
              >
                <AlertTriangle className="w-5 h-5" />
              </div>
              <h2 className="text-lg font-extrabold text-[var(--vt-on-surface)]">
                {scanState.isRateLimit ? 'Rate limit reached' : 'Scan failed'}
              </h2>
            </div>
            <p className="text-sm text-[var(--vt-on-surface-variant)] leading-relaxed">
              {scanState.errorMsg}
            </p>
            <button
              type="button"
              onClick={onDismissError}
              className="w-full py-2.5 rounded-xl bg-[var(--vt-primary-container)] text-[var(--vt-on-primary-container)] text-sm font-bold"
            >
              OK
            </button>
          </div>
        </div>
      )}

      {/* Bulk Check Warning Dialog */}
      {showRunWarning && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="max-w-md w-full rounded-3xl bg-[var(--vt-surface)] border border-[var(--vt-outline-variant)] p-6 space-y-4 shadow-xl">
            <h2 className="text-lg font-extrabold text-[var(--vt-on-surface)]">
              Check all package hashes?
            </h2>
            <p className="text-sm text-[var(--vt-on-surface-variant)] leading-relaxed">
              Only SHA-256 hashes are sent to VirusTotal — no files are uploaded. To respect the
              free-tier limit (4 lookups/min, 500/day), Sentinel waits 16 seconds between requests and
              checks up to 100 items per run.
            </p>
            <div className="text-xs font-mono text-[var(--vt-on-surface-variant)] bg-[var(--vt-surface-low)] p-3 rounded-xl border border-[var(--vt-outline-variant)]/60 tabular-nums">
              Pending items: {pendingCount} · Remaining today: {getRemainingBudget(requestsUsedToday)}{' '}
              / {DAILY_LIMIT}
            </div>
            <div className="flex items-center justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowRunWarning(false)}
                className="px-4 py-2.5 rounded-xl text-sm font-bold text-[var(--vt-on-surface-variant)] hover:bg-[var(--vt-surface-high)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowRunWarning(false);
                  onCheckAllHashes();
                }}
                className="px-5 py-2.5 rounded-xl aurora-bg text-white text-sm font-bold"
              >
                Start check
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

/* ---------------- Sub-views ---------------- */

const HomeView: React.FC<{
  apiKeySaved: boolean;
  clipboardUrl: string | null;
  savedCount: number;
  requestsUsedToday: number;
  packagesCount: number;
  onCheckClipboard: () => void;
  onScanClipboard: (url: string) => void;
  onNavigate: (screen: DashboardSubScreen) => void;
}> = ({
  apiKeySaved,
  clipboardUrl,
  savedCount,
  requestsUsedToday,
  packagesCount,
  onCheckClipboard,
  onScanClipboard,
  onNavigate,
}) => (
  <div className="space-y-6">
    {/* Status Card */}
    <section
      className={`rounded-3xl p-6 sm:p-7 ${
        apiKeySaved
          ? 'aurora-bg text-white'
          : 'bg-[var(--vt-danger-container)] text-[var(--vt-on-danger-container)] border border-[var(--vt-danger)]/30'
      }`}
    >
      <div className="flex flex-col sm:flex-row sm:items-center gap-5">
        <div className="w-14 h-14 rounded-2xl bg-white/18 flex items-center justify-center shrink-0">
          {apiKeySaved ? <ShieldCheck className="w-8 h-8" /> : <KeyRound className="w-8 h-8" />}
        </div>
        <div className="space-y-1.5 flex-1">
          <h2 className="text-2xl font-extrabold tracking-tight">
            {apiKeySaved ? 'Ready to scan' : 'API key required'}
          </h2>
          <p className="text-sm opacity-90 leading-relaxed">
            {apiKeySaved
              ? 'Pick a module below to deep-scan links, files, or APK/app hashes against 70+ antivirus engines.'
              : 'Add your VirusTotal API key in Settings to activate the scan engine.'}
          </p>
          {apiKeySaved ? (
            <div className="pt-1 flex items-center gap-2 text-xs font-semibold opacity-95 tabular-nums">
              <Hourglass className="w-3.5 h-3.5" />
              <span>
                {requestsUsedToday} / {DAILY_LIMIT} requests today
              </span>
            </div>
          ) : (
            <div className="pt-2">
              <button
                type="button"
                onClick={() => onNavigate('Settings')}
                className="px-4 py-2 rounded-xl bg-[var(--vt-danger)] text-white text-xs font-bold"
              >
                Configure API key
              </button>
            </div>
          )}
        </div>
      </div>
    </section>

    {/* Clipboard URL Banner */}
    {apiKeySaved && clipboardUrl && (
      <div className="rounded-2xl bg-[var(--vt-secondary-container)] text-[var(--vt-on-secondary-container)] p-4 flex items-center justify-between gap-4">
        <div className="min-w-0">
          <div className="text-xs font-bold">URL detected in clipboard</div>
          <div className="text-sm font-mono truncate">{clipboardUrl}</div>
        </div>
        <button
          type="button"
          onClick={() => onScanClipboard(clipboardUrl)}
          className="px-4 py-2 rounded-xl bg-[var(--vt-secondary)] text-white text-xs font-bold shrink-0"
        >
          Scan link
        </button>
      </div>
    )}

    <div className="flex items-center justify-between">
      <h3 className="text-xs font-bold tracking-wider uppercase text-[var(--vt-primary)]">
        Scan methods
      </h3>
      {apiKeySaved && !clipboardUrl && (
        <button
          type="button"
          onClick={onCheckClipboard}
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-[var(--vt-on-surface-variant)] hover:text-[var(--vt-primary)] transition-colors"
        >
          <ClipboardPaste className="w-3.5 h-3.5" />
          <span>Check clipboard URL</span>
        </button>
      )}
    </div>

    {/* 2x2 Grid on desktop, stacked on mobile */}
    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
      <HomeMenuCard
        title="Scan a URL / link"
        subtitle="Check web addresses & downloads"
        icon={<Globe className="w-6 h-6" />}
        bgVar="var(--vt-primary-container)"
        fgVar="var(--vt-on-primary-container)"
        onClick={() => onNavigate('UrlScan')}
      />
      <HomeMenuCard
        title="Check your own file"
        subtitle="Analyze documents, images or APKs"
        icon={<FileText className="w-6 h-6" />}
        bgVar="var(--vt-secondary-container)"
        fgVar="var(--vt-on-secondary-container)"
        onClick={() => onNavigate('CustomFileScan')}
      />
      <HomeMenuCard
        title="APK & app hash scanner"
        subtitle={
          packagesCount > 0
            ? `${packagesCount} packages queued · hash-only bulk check`
            : 'Batch-check APK & binary SHA-256 hashes'
        }
        icon={<Smartphone className="w-6 h-6" />}
        bgVar="var(--vt-tertiary-container)"
        fgVar="var(--vt-on-tertiary-container)"
        onClick={() => onNavigate('AppHashScan')}
      />
      <HomeMenuCard
        title="Saved scans"
        subtitle={
          savedCount > 0
            ? `${savedCount} saved · refreshed on reopen`
            : 'Bookmark results to revisit them'
        }
        icon={<Bookmark className="w-6 h-6" />}
        bgVar="var(--vt-surface-container)"
        fgVar="var(--vt-on-surface)"
        onClick={() => onNavigate('SavedScans')}
      />
    </div>
  </div>
);

const HomeMenuCard: React.FC<{
  title: string;
  subtitle: string;
  icon: React.ReactNode;
  bgVar: string;
  fgVar: string;
  onClick: () => void;
}> = ({ title, subtitle, icon, bgVar, fgVar, onClick }) => (
  <button
    type="button"
    onClick={onClick}
    className="w-full text-left rounded-3xl p-6 flex items-center justify-between gap-4 border border-[var(--vt-outline-variant)]/40 hover:scale-[0.99] active:scale-[0.97] transition-transform"
    style={{ backgroundColor: bgVar, color: fgVar }}
  >
    <div className="min-w-0">
      <div className="text-base font-extrabold">{title}</div>
      <div className="text-xs opacity-80 mt-1">{subtitle}</div>
    </div>
    <div className="w-12 h-12 rounded-2xl bg-current/12 flex items-center justify-center shrink-0">
      {icon}
    </div>
  </button>
);

const UrlScanView: React.FC<{
  apiKeySaved: boolean;
  clipboardUrl: string | null;
  onReadClipboard: () => void;
  onScan: (url: string) => void;
}> = ({ apiKeySaved, clipboardUrl, onReadClipboard, onScan }) => {
  const [urlText, setUrlText] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!urlText.trim() || !apiKeySaved) return;
    onScan(urlText.trim());
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-5 max-w-2xl">
      <div>
        <h2 className="text-2xl font-extrabold text-[var(--vt-on-surface)]">
          Scan suspicious web addresses
        </h2>
        <p className="text-sm text-[var(--vt-on-surface-variant)] mt-1.5 leading-relaxed">
          Enter any web address. VirusTotal checks it against 90+ URL/domain blocklists and
          security engines, then returns a full verdict.
        </p>
      </div>

      <div className="relative">
        <input
          type="text"
          value={urlText}
          onChange={(e) => setUrlText(e.target.value)}
          placeholder="https://example.com/suspicious-file"
          aria-label="Enter a URL"
          className="w-full rounded-2xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] px-4 py-3.5 pr-11 text-sm text-[var(--vt-on-surface)] placeholder:text-[var(--vt-outline)] focus:outline-none focus:ring-2 focus:ring-[var(--vt-primary)]"
        />
        {urlText && (
          <button
            type="button"
            onClick={() => setUrlText('')}
            aria-label="Clear URL"
            className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1.5 rounded-lg hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface-variant)]"
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <button
          type="button"
          onClick={onReadClipboard}
          className="inline-flex items-center gap-2 px-3.5 py-2 rounded-xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] text-xs font-semibold text-[var(--vt-on-surface-variant)] hover:text-[var(--vt-primary)]"
        >
          <ClipboardPaste className="w-3.5 h-3.5" />
          <span>Read clipboard</span>
        </button>
        {clipboardUrl && (
          <button
            type="button"
            onClick={() => setUrlText(clipboardUrl)}
            className="inline-flex items-center gap-2 px-3.5 py-2 rounded-xl bg-[var(--vt-secondary-container)] text-[var(--vt-on-secondary-container)] text-xs font-semibold max-w-full"
          >
            <Info className="w-3.5 h-3.5 shrink-0" />
            <span className="truncate">Paste: {clipboardUrl}</span>
          </button>
        )}
      </div>

      <button
        type="submit"
        disabled={!urlText.trim() || !apiKeySaved}
        className="w-full aurora-bg text-white font-bold py-3.5 px-6 rounded-2xl inline-flex items-center justify-center gap-2 disabled:opacity-45 disabled:cursor-not-allowed hover:opacity-95 transition-opacity"
      >
        <Send className="w-4 h-4" />
        <span>Analyze link</span>
      </button>
    </form>
  );
};

const CustomFileScanView: React.FC<{
  apiKeySaved: boolean;
  onScanFile: (file: File) => void;
}> = ({ apiKeySaved, onScanFile }) => {
  const inputRef = useRef<HTMLInputElement | null>(null);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [dragging, setDragging] = useState(false);

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault();
    setDragging(false);
    const file = e.dataTransfer.files?.[0];
    if (file) setSelectedFile(file);
  };

  return (
    <div className="space-y-5 max-w-2xl">
      <div>
        <h2 className="text-2xl font-extrabold text-[var(--vt-on-surface)]">Check a local file</h2>
        <p className="text-sm text-[var(--vt-on-surface-variant)] mt-1.5 leading-relaxed">
          Pick a document, image, PDF, or APK. The file is hashed locally with SHA-256 first; if a
          report already exists it loads instantly, otherwise it&apos;s uploaded and analyzed live.
        </p>
      </div>

      <input
        ref={inputRef}
        type="file"
        className="hidden"
        onChange={(e) => {
          const f = e.target.files?.[0];
          if (f) setSelectedFile(f);
        }}
      />

      <button
        type="button"
        onClick={() => inputRef.current?.click()}
        onDragOver={(e) => {
          e.preventDefault();
          setDragging(true);
        }}
        onDragLeave={() => setDragging(false)}
        onDrop={handleDrop}
        className={`w-full rounded-3xl border-2 border-dashed p-10 flex flex-col items-center justify-center text-center gap-3 transition-colors ${
          dragging || selectedFile
            ? 'border-[var(--vt-primary)] bg-[var(--vt-primary-container)]/35'
            : 'border-[var(--vt-outline-variant)] bg-[var(--vt-surface-container)] hover:bg-[var(--vt-surface-high)]'
        }`}
      >
        <div className="w-16 h-16 rounded-2xl bg-[var(--vt-primary-container)] text-[var(--vt-on-primary-container)] flex items-center justify-center">
          <FileUp className="w-8 h-8" />
        </div>
        {selectedFile ? (
          <>
            <div className="text-base font-extrabold text-[var(--vt-on-surface)] break-all">
              {selectedFile.name}
            </div>
            <div className="text-xs font-mono text-[var(--vt-on-surface-variant)]">
              {formatFileSize(selectedFile.size)} · Click to change file
            </div>
          </>
        ) : (
          <>
            <div className="text-base font-bold text-[var(--vt-on-surface)]">
              Drop a file here or click to browse
            </div>
            <div className="text-xs text-[var(--vt-on-surface-variant)]">
              Supports APKs, executables, PDFs, archives, documents (up to 650 MB)
            </div>
          </>
        )}
      </button>

      <button
        type="button"
        disabled={!selectedFile || !apiKeySaved}
        onClick={() => selectedFile && onScanFile(selectedFile)}
        className="w-full aurora-bg text-white font-bold py-3.5 px-6 rounded-2xl inline-flex items-center justify-center gap-2 disabled:opacity-45 disabled:cursor-not-allowed hover:opacity-95 transition-opacity"
      >
        <Shield className="w-4 h-4" />
        <span>Scan file</span>
      </button>
    </div>
  );
};

type AppFilter = 'ALL' | 'UNCHECKED' | 'UNKNOWN';

const AppHashScanView: React.FC<{
  apiKeySaved: boolean;
  packages: CheckedPackageItem[];
  appRecords: Record<string, AppScanRecord>;
  bulkCheck: BulkCheckState;
  requestsUsedToday: number;
  pendingCount: number;
  onAddFiles: (files: FileList | File[]) => void;
  onRemovePackage: (id: string) => void;
  onOpenBulkWarning: () => void;
  onCancelBulk: () => void;
  onAcknowledgeBulk: () => void;
  onScanPackageFile: (item: CheckedPackageItem) => void;
}> = ({
  apiKeySaved,
  packages,
  appRecords,
  bulkCheck,
  requestsUsedToday,
  pendingCount,
  onAddFiles,
  onRemovePackage,
  onOpenBulkWarning,
  onCancelBulk,
  onAcknowledgeBulk,
  onScanPackageFile,
}) => {
  const inputRef = useRef<HTMLInputElement | null>(null);
  const [filter, setFilter] = useState<AppFilter>('ALL');
  const [search, setSearch] = useState('');

  const remaining = getRemainingBudget(requestsUsedToday);
  const lowBudget = remaining < LOW_BUDGET_THRESHOLD;
  const estMinutes = Math.ceil((pendingCount * MIN_INTERVAL_MS) / 60_000);

  const filteredPackages = useMemo(() => {
    const q = search.trim().toLowerCase();
    return packages.filter((pkg) => {
      if (q && !pkg.name.toLowerCase().includes(q) && !pkg.sha256.toLowerCase().includes(q)) {
        return false;
      }
      const rec = appRecords[pkg.packageName];
      const matches = Boolean(rec && rec.sha256 === pkg.sha256 && rec.sizeBytes === pkg.sizeBytes);
      if (filter === 'UNCHECKED') return !matches;
      if (filter === 'UNKNOWN') return matches && rec.outcome === 'UNKNOWN';
      return true;
    });
  }, [packages, appRecords, filter, search]);

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h2 className="text-xl font-extrabold text-[var(--vt-on-surface)]">
            APK &amp; package hash scanner
          </h2>
          <p className="text-xs text-[var(--vt-on-surface-variant)] mt-0.5">
            Add APK or app binaries to compute SHA-256 locally and batch-check against VirusTotal
            without uploading files.
          </p>
        </div>
        <input
          ref={inputRef}
          type="file"
          multiple
          className="hidden"
          onChange={(e) => {
            if (e.target.files && e.target.files.length > 0) {
              onAddFiles(e.target.files);
              e.target.value = '';
            }
          }}
        />
        <button
          type="button"
          onClick={() => inputRef.current?.click()}
          className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl aurora-bg text-white text-xs font-bold shrink-0"
        >
          <Plus className="w-4 h-4" />
          <span>Add APK / binary files</span>
        </button>
      </div>

      {/* Quota bar */}
      <div
        className={`rounded-2xl px-4 py-3 border text-xs flex flex-wrap items-center justify-between gap-2 tabular-nums ${
          lowBudget
            ? 'border-[var(--vt-warning)]/40 bg-[var(--vt-warning-container)]/40 text-[var(--vt-on-warning-container)]'
            : 'border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] text-[var(--vt-on-surface-variant)]'
        }`}
      >
        <div className="flex items-center gap-2">
          <Hourglass className="w-4 h-4 shrink-0" />
          <span>
            {requestsUsedToday} / {DAILY_LIMIT} requests today
            {pendingCount > 0 &&
              ` · ${pendingCount} ${pendingCount === 1 ? 'item' : 'items'} left${
                estMinutes >= 1 ? `, about ${estMinutes} min` : ''
              }`}
          </span>
        </div>
        {pendingCount > 0 && apiKeySaved && bulkCheck.status !== 'Running' && (
          <button
            type="button"
            onClick={onOpenBulkWarning}
            className="font-bold text-[var(--vt-primary)] hover:underline"
          >
            Run bulk hash check
          </button>
        )}
      </div>

      {/* Bulk progress */}
      {bulkCheck.status === 'Running' && (
        <div className="rounded-2xl p-4 border border-[var(--vt-primary)]/40 bg-[var(--vt-primary-container)]/35 space-y-2.5">
          <div className="flex items-center justify-between gap-3">
            <div className="text-xs font-bold text-[var(--vt-on-surface)] truncate">
              Checking {bulkCheck.done} / {bulkCheck.total}: {bulkCheck.currentName}
            </div>
            <button
              type="button"
              onClick={onCancelBulk}
              className="px-3 py-1 rounded-lg bg-[var(--vt-surface)] border border-[var(--vt-outline-variant)] text-xs font-bold"
            >
              Stop
            </button>
          </div>
          <div className="h-2 rounded-full bg-[var(--vt-surface-highest)] overflow-hidden">
            <div
              className="h-full bg-[var(--vt-primary)] transition-all duration-300"
              style={{
                width: `${Math.round((bulkCheck.done / Math.max(1, bulkCheck.total)) * 100)}%`,
              }}
            />
          </div>
        </div>
      )}

      {/* Bulk Finished Banner */}
      {bulkCheck.status === 'Finished' && (
        <div className="rounded-2xl p-4 border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="text-xs space-y-0.5 tabular-nums">
            <div className="font-extrabold text-[var(--vt-on-surface)]">
              Bulk check finished ({bulkCheck.reason.replace('_', ' ').toLowerCase()})
            </div>
            <div className="text-[var(--vt-on-surface-variant)]">
              Known: {bulkCheck.checked} · Not on VT: {bulkCheck.unknown} · Flagged:{' '}
              {bulkCheck.flagged} · Failed: {bulkCheck.failed}
            </div>
          </div>
          <button
            type="button"
            onClick={onAcknowledgeBulk}
            className="px-3.5 py-1.5 rounded-xl bg-[var(--vt-primary-container)] text-[var(--vt-on-primary-container)] text-xs font-bold self-start sm:self-auto"
          >
            Dismiss
          </button>
        </div>
      )}

      {/* Search + Filters */}
      {packages.length > 0 && (
        <div className="flex flex-col sm:flex-row gap-3 sm:items-center justify-between">
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Filter packages or SHA-256…"
            className="flex-1 rounded-xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] px-3.5 py-2 text-sm text-[var(--vt-on-surface)] focus:outline-none focus:ring-2 focus:ring-[var(--vt-primary)]"
          />
          <div className="flex items-center gap-1 p-1 rounded-xl bg-[var(--vt-surface-container)] border border-[var(--vt-outline-variant)] self-start">
            {(['ALL', 'UNCHECKED', 'UNKNOWN'] as AppFilter[]).map((f) => (
              <button
                key={f}
                type="button"
                onClick={() => setFilter(f)}
                className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-colors ${
                  filter === f
                    ? 'bg-[var(--vt-surface)] text-[var(--vt-primary)] shadow-xs'
                    : 'text-[var(--vt-on-surface-variant)]'
                }`}
              >
                {f === 'ALL' ? 'All' : f === 'UNCHECKED' ? 'Unchecked' : 'Unknown'}
              </button>
            ))}
          </div>
        </div>
      )}

      {/* Inventory list */}
      {packages.length === 0 ? (
        <div className="rounded-3xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] p-10 text-center space-y-3">
          <Package className="w-10 h-10 mx-auto text-[var(--vt-outline)]" />
          <div className="text-base font-bold text-[var(--vt-on-surface)]">
            No APKs or packages queued yet
          </div>
          <p className="text-xs text-[var(--vt-on-surface-variant)] max-w-md mx-auto">
            Add APK files or installers above to compute their SHA-256 hashes locally and check
            them against VirusTotal.
          </p>
        </div>
      ) : filteredPackages.length === 0 ? (
        <div className="rounded-2xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] p-6 text-center text-sm text-[var(--vt-on-surface-variant)]">
          No packages match the current filter.
        </div>
      ) : (
        <div className="space-y-2.5">
          {filteredPackages.map((item) => {
            const rec = appRecords[item.packageName];
            const isFresh = Boolean(
              rec && rec.sha256 === item.sha256 && rec.sizeBytes === item.sizeBytes
            );
            const status = !isFresh
              ? { label: 'Not checked', color: 'var(--vt-on-surface-variant)' }
              : rec.outcome === 'UNKNOWN'
                ? { label: 'Not on VirusTotal', color: 'var(--vt-secondary)' }
                : rec.malicious > 0
                  ? {
                      label: `${rec.malicious} of ${rec.total} malicious`,
                      color: 'var(--vt-danger)',
                    }
                  : rec.suspicious > 0
                    ? {
                        label: `${rec.suspicious} of ${rec.total} suspicious`,
                        color: 'var(--vt-warning)',
                      }
                    : rec.total === 0
                      ? { label: 'No verdict yet', color: 'var(--vt-on-surface-variant)' }
                      : { label: 'No detections', color: 'var(--vt-safe)' };

            return (
              <div
                key={item.id}
                className="rounded-2xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] p-4 flex items-center justify-between gap-3"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-sm text-[var(--vt-on-surface)] truncate">
                      {item.name}
                    </span>
                    <span className="text-[11px] font-mono text-[var(--vt-on-surface-variant)] shrink-0">
                      {formatFileSize(item.sizeBytes)}
                    </span>
                  </div>
                  <div className="text-[11px] font-mono text-[var(--vt-on-surface-variant)] truncate mt-0.5">
                    {item.sha256}
                  </div>
                  <div className="text-xs font-bold mt-1" style={{ color: status.color }}>
                    {status.label}
                  </div>
                </div>
                <div className="flex items-center gap-1.5 shrink-0">
                  {item.file && apiKeySaved && (
                    <button
                      type="button"
                      onClick={() => onScanPackageFile(item)}
                      className="px-3 py-1.5 rounded-xl bg-[var(--vt-primary-container)] text-[var(--vt-on-primary-container)] text-xs font-bold"
                    >
                      Scan
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => onRemovePackage(item.id)}
                    aria-label={`Remove ${item.name}`}
                    className="p-2 rounded-xl hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface-variant)]"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};

const SavedScansView: React.FC<{
  savedScans: SavedScan[];
  onOpen: (saved: SavedScan) => void;
  onDelete: (id: string) => void;
}> = ({ savedScans, onOpen, onDelete }) => {
  if (savedScans.length === 0) {
    return (
      <div className="rounded-3xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] p-12 text-center space-y-3">
        <Bookmark className="w-10 h-10 mx-auto text-[var(--vt-outline)]" />
        <h2 className="text-lg font-extrabold text-[var(--vt-on-surface)]">No saved scans yet</h2>
        <p className="text-sm text-[var(--vt-on-surface-variant)] max-w-sm mx-auto">
          Bookmark any analysis report from the results screen to revisit it offline or refresh it
          later.
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-3">
      {savedScans.map((saved) => {
        const stats = saved.report.data.attributes.last_analysis_stats;
        const total = getAnalysisTotal(stats);
        const flagged = (stats?.malicious || 0) + (stats?.suspicious || 0);
        const isMal = (stats?.malicious || 0) > 0;
        const isSus = !isMal && (stats?.suspicious || 0) > 0;

        const accent = isMal
          ? 'var(--vt-danger)'
          : isSus
            ? 'var(--vt-warning)'
            : total > 0
              ? 'var(--vt-safe)'
              : 'var(--vt-outline)';

        const verdictText = flagged > 0 ? `${flagged}/${total} detections` : 'No detections';

        return (
          <div
            key={saved.id}
            className="rounded-2xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] p-4 flex items-center justify-between gap-3 hover:border-[var(--vt-primary)] transition-colors"
          >
            <button
              type="button"
              onClick={() => onOpen(saved)}
              className="flex items-center gap-3.5 min-w-0 flex-1 text-left"
            >
              <div
                className="w-11 h-11 rounded-2xl flex items-center justify-center shrink-0"
                style={{
                  backgroundColor: `color-mix(in srgb, ${accent} 16%, transparent)`,
                  color: accent,
                }}
              >
                {isMal ? (
                  <ShieldX className="w-5 h-5" />
                ) : isSus ? (
                  <ShieldAlert className="w-5 h-5" />
                ) : total > 0 ? (
                  <ShieldCheck className="w-5 h-5" />
                ) : (
                  <Shield className="w-5 h-5" />
                )}
              </div>
              <div className="min-w-0">
                <div className="font-bold text-sm text-[var(--vt-on-surface)] truncate">
                  {saved.label}
                </div>
                <div className="text-xs tabular-nums mt-0.5" style={{ color: flagged > 0 ? accent : 'var(--vt-on-surface-variant)' }}>
                  {verdictText} · {formatEpochSeconds(Math.floor(saved.savedAt / 1000))}
                </div>
              </div>
            </button>
            <button
              type="button"
              onClick={() => onDelete(saved.id)}
              aria-label={`Delete ${saved.label}`}
              className="p-2 rounded-xl hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface-variant)] shrink-0"
            >
              <Trash2 className="w-4 h-4" />
            </button>
          </div>
        );
      })}
    </div>
  );
};

const SettingsView: React.FC<{
  apiKeySaved: boolean;
  showHelp: boolean;
  askBeforeUpload: boolean;
  theme: 'dark' | 'light';
  onSaveApiKey: (key: string) => void;
  onSetShowHelp: (val: boolean) => void;
  onSetAskBeforeUpload: (val: boolean) => void;
  onToggleTheme: () => void;
}> = ({
  apiKeySaved,
  showHelp,
  askBeforeUpload,
  theme,
  onSaveApiKey,
  onSetShowHelp,
  onSetAskBeforeUpload,
  onToggleTheme,
}) => {
  const [keyInput, setKeyInput] = useState('');
  const [keyVisible, setKeyVisible] = useState(false);

  return (
    <div className="space-y-6 max-w-2xl">
      <h2 className="text-2xl font-extrabold text-[var(--vt-on-surface)]">Configuration</h2>

      {/* API Key Status Card */}
      <div
        className="rounded-2xl p-4 border flex items-center justify-between gap-3"
        style={{
          backgroundColor: apiKeySaved
            ? 'color-mix(in srgb, var(--vt-primary-container) 45%, transparent)'
            : 'color-mix(in srgb, var(--vt-danger-container) 45%, transparent)',
          borderColor: 'var(--vt-outline-variant)',
        }}
      >
        <div className="flex items-center gap-3">
          {apiKeySaved ? (
            <CheckCircle2 className="w-5 h-5 text-[var(--vt-primary)] shrink-0" />
          ) : (
            <Lock className="w-5 h-5 text-[var(--vt-danger)] shrink-0" />
          )}
          <div>
            <div className="text-sm font-bold text-[var(--vt-on-surface)]">
              {apiKeySaved ? 'API key configured' : 'API key missing'}
            </div>
            <div className="text-xs text-[var(--vt-on-surface-variant)]">
              {apiKeySaved
                ? 'Your scan requests are authorized.'
                : 'No scans can run without a key.'}
            </div>
          </div>
        </div>
        {apiKeySaved && (
          <button
            type="button"
            onClick={() => onSaveApiKey('')}
            className="px-3 py-1.5 rounded-xl border border-[var(--vt-outline-variant)] text-xs font-bold text-[var(--vt-danger)] hover:bg-[var(--vt-surface)]"
          >
            Remove
          </button>
        )}
      </div>

      {/* Save new key */}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          if (!keyInput.trim()) return;
          onSaveApiKey(keyInput.trim());
          setKeyInput('');
        }}
        className="space-y-3"
      >
        <div className="relative">
          <input
            type={keyVisible ? 'text' : 'password'}
            value={keyInput}
            onChange={(e) => setKeyInput(e.target.value)}
            placeholder="Paste a new VirusTotal API key…"
            autoComplete="off"
            spellCheck={false}
            aria-label="New VirusTotal API key"
            className="w-full rounded-2xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] px-4 py-3.5 pr-12 text-sm text-[var(--vt-on-surface)] focus:outline-none focus:ring-2 focus:ring-[var(--vt-primary)]"
          />
          <button
            type="button"
            onClick={() => setKeyVisible((v) => !v)}
            aria-label={keyVisible ? 'Hide key' : 'Show key'}
            className="absolute right-2.5 top-1/2 -translate-y-1/2 p-2 rounded-xl hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface-variant)]"
          >
            {keyVisible ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
          </button>
        </div>
        <button
          type="submit"
          disabled={!keyInput.trim()}
          className="w-full aurora-bg text-white font-bold py-3 px-6 rounded-2xl disabled:opacity-45 disabled:cursor-not-allowed hover:opacity-95 transition-opacity"
        >
          Save API key
        </button>
      </form>

      {/* Preferences */}
      <div className="space-y-3">
        <h3 className="text-sm font-extrabold text-[var(--vt-on-surface)]">Appearance &amp; report</h3>

        <ToggleRow
          title="Dark theme"
          description="Use dark surfaces optimized for low-light inspection."
          checked={theme === 'dark'}
          onChange={() => onToggleTheme()}
        />

        <ToggleRow
          title="Show help icons"
          description="Little “?” buttons on the results page that explain each section."
          checked={showHelp}
          onChange={onSetShowHelp}
        />

        <ToggleRow
          title="Ask before uploading"
          description={
            askBeforeUpload
              ? 'A file VirusTotal has never seen can only be analyzed by uploading it. You get asked first, every time.'
              : "Unknown files are uploaded straight away, without asking. Uploads are shared with VirusTotal's partners and cannot be withdrawn."
          }
          dangerDesc={!askBeforeUpload}
          checked={askBeforeUpload}
          onChange={onSetAskBeforeUpload}
        />
      </div>

      {/* Instructions card */}
      <div className="rounded-2xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] p-5 space-y-3">
        <h3 className="text-sm font-extrabold text-[var(--vt-on-surface)]">How to get your key</h3>
        <p className="text-xs text-[var(--vt-on-surface-variant)] leading-relaxed">
          Create a free VirusTotal account, then open your profile menu (top-right) and choose
          &ldquo;API key&rdquo;. Copy the key shown there and paste it above. Free keys allow up to
          4 lookups per minute and 500 per day.
        </p>
        <a
          href={VT_API_KEY_URL}
          target="_blank"
          rel="noopener noreferrer"
          className="w-full py-2.5 px-4 rounded-xl bg-[var(--vt-surface-container)] hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface)] text-xs font-bold inline-flex items-center justify-center gap-2 transition-colors"
        >
          <ExternalLink className="w-4 h-4" />
          <span>Get your API key</span>
        </a>
      </div>
    </div>
  );
};

const ToggleRow: React.FC<{
  title: string;
  description: string;
  checked: boolean;
  dangerDesc?: boolean;
  onChange: (val: boolean) => void;
}> = ({ title, description, checked, dangerDesc, onChange }) => (
  <label className="rounded-2xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] p-4 flex items-center justify-between gap-4 cursor-pointer">
    <div className="min-w-0">
      <div className="text-sm font-bold text-[var(--vt-on-surface)]">{title}</div>
      <div
        className={`text-xs mt-0.5 leading-relaxed ${
          dangerDesc ? 'text-[var(--vt-danger)]' : 'text-[var(--vt-on-surface-variant)]'
        }`}
      >
        {description}
      </div>
    </div>
    <input
      type="checkbox"
      checked={checked}
      onChange={(e) => onChange(e.target.checked)}
      className="w-5 h-5 accent-[var(--vt-primary)] shrink-0 cursor-pointer"
    />
  </label>
);

const ScanningOverlay: React.FC<{
  loading: Extract<ScanState, { status: 'Loading' }>;
  onRunInBackground: () => void;
}> = ({ loading, onRunInBackground }) => {
  const [nowMs, setNowMs] = useState(() => Date.now());
  useEffect(() => {
    const t = window.setInterval(() => setNowMs(Date.now()), 1000);
    return () => window.clearInterval(t);
  }, []);

  const elapsedSec = Math.max(0, Math.floor((nowMs - loading.startedAt) / 1000));
  const mmss = formatElapsedMmSs(loading.startedAt, nowMs);

  const estimate = (phase: ScanPhase): string => {
    switch (phase) {
      case 'UPLOADING':
        return 'uploading…';
      case 'SUBMITTING':
        return 'submitting URL…';
      case 'ANALYZING':
        return elapsedSec < 120
          ? 'estimated wait: up to ~2 min'
          : 'still analyzing — large or brand-new files can take several minutes';
      case 'FETCHING':
        return 'almost done…';
      default:
        return 'checking database…';
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/65 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="max-w-sm w-full rounded-3xl bg-[var(--vt-surface)] border border-[var(--vt-outline-variant)] p-7 text-center space-y-5 shadow-2xl">
        <div className="flex justify-center">
          <CookieBadge size={88} spin />
        </div>

        <div className="space-y-1">
          <h2 className="text-base font-extrabold text-[var(--vt-on-surface)]">
            {loading.message}
          </h2>
          <p className="text-xs text-[var(--vt-on-surface-variant)] truncate">{loading.label}</p>
        </div>

        {/* Expressive Progress Bar */}
        <div className="h-2.5 rounded-full bg-[var(--vt-surface-highest)] overflow-hidden">
          {loading.progress !== null ? (
            <div
              className="h-full aurora-bg transition-all duration-200"
              style={{ width: `${Math.round(loading.progress * 100)}%` }}
            />
          ) : (
            <div className="h-full w-2/5 aurora-bg rounded-full animate-indeterminate" />
          )}
        </div>

        <div className="text-xs font-semibold tabular-nums text-[var(--vt-on-surface)]">
          {loading.progress !== null
            ? `${mmss} · ${Math.round(loading.progress * 100)}% uploaded`
            : `${mmss} · ${estimate(loading.phase)}`}
        </div>

        <p className="text-xs text-[var(--vt-on-surface-variant)] leading-relaxed">
          VirusTotal scans can take a while for new files. You can minimize this and keep browsing.
        </p>

        <button
          type="button"
          onClick={onRunInBackground}
          className="w-full py-2.5 px-4 rounded-xl bg-[var(--vt-surface-container)] hover:bg-[var(--vt-surface-high)] text-xs font-bold text-[var(--vt-on-surface)]"
        >
          Run in background
        </button>
      </div>
    </div>
  );
};
