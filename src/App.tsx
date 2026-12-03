import { useCallback, useEffect, useRef, useState } from 'react';
import { IntroScreen } from './components/IntroScreen';
import { DashboardScreen } from './components/DashboardScreen';
import { ResultsScreen } from './components/ResultsScreen';
import {
  MAX_PER_RUN,
  MIN_INTERVAL_MS,
  getRemainingBudget,
  loadApiKey,
  loadAppRecords,
  loadAskBeforeUpload,
  loadPackageInventory,
  loadRequestsUsedToday,
  loadSavedScans,
  loadShowHelp,
  loadTheme,
  persistAppRecords,
  persistPackageInventory,
  persistSavedScans,
  saveApiKey as storeApiKey,
  saveAskBeforeUpload as storeAskBeforeUpload,
  saveShowHelp as storeShowHelp,
  saveTheme as storeTheme,
} from './services/storage';
import {
  RateLimitException,
  checkFileOrUpload,
  checkHashOnly,
  refreshSavedReport,
  scanUrl as apiScanUrl,
  uploadAndAnalyzeFile,
} from './services/virustotal';
import type {
  AppScanRecord,
  BulkCheckState,
  CheckedPackageItem,
  FileReportResponse,
  SavedScan,
  ScanPhase,
  ScanState,
  StopReason,
} from './types/virustotal';
import { calculateSha256, savedScanFrom, sleep } from './utils/format';

function phaseMessage(phase: ScanPhase): string {
  switch (phase) {
    case 'CHECKING':
      return 'Checking the VirusTotal database…';
    case 'UPLOADING':
      return 'Uploading file to VirusTotal…';
    case 'SUBMITTING':
      return 'Submitting URL for analysis…';
    case 'ANALYZING':
      return 'Analyzing with 70+ security engines…';
    case 'FETCHING':
      return 'Fetching the full report…';
  }
}

export function App() {
  const [apiKey, setApiKey] = useState<string>(() => loadApiKey());
  const [showIntro, setShowIntro] = useState(true);
  const [theme, setTheme] = useState<'dark' | 'light'>(() => loadTheme());
  const [showHelp, setShowHelp] = useState<boolean>(() => loadShowHelp());
  const [askBeforeUpload, setAskBeforeUpload] = useState<boolean>(() => loadAskBeforeUpload());
  const [savedScans, setSavedScans] = useState<SavedScan[]>(() => loadSavedScans());
  const [packages, setPackages] = useState<CheckedPackageItem[]>(() => loadPackageInventory());
  const [appRecords, setAppRecords] = useState<Record<string, AppScanRecord>>(() =>
    loadAppRecords()
  );
  const [requestsUsedToday, setRequestsUsedToday] = useState<number>(() =>
    loadRequestsUsedToday()
  );

  const [scanState, setScanState] = useState<ScanState>({ status: 'Idle' });
  const [bulkCheck, setBulkCheck] = useState<BulkCheckState>({ status: 'Idle' });
  const [activeReport, setActiveReport] = useState<{
    report: FileReportResponse;
    label: string;
  } | null>(null);

  const bulkAbortRef = useRef<AbortController | null>(null);

  useEffect(() => {
    const root = document.documentElement;
    if (theme === 'dark') {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    storeTheme(theme);
  }, [theme]);

  const syncBudget = useCallback(() => {
    setRequestsUsedToday(loadRequestsUsedToday());
  }, []);

  const handleSaveApiKey = useCallback((key: string) => {
    storeApiKey(key);
    setApiKey(key.trim());
  }, []);

  const handleSetShowHelp = useCallback((val: boolean) => {
    storeShowHelp(val);
    setShowHelp(val);
  }, []);

  const handleSetAskBeforeUpload = useCallback((val: boolean) => {
    storeAskBeforeUpload(val);
    setAskBeforeUpload(val);
  }, []);

  const handleToggleTheme = useCallback(() => {
    setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'));
  }, []);

  const handleScanUrl = useCallback(
    async (rawUrl: string) => {
      if (!apiKey) {
        setScanState({
          status: 'Error',
          errorMsg: 'Please add your VirusTotal API key in Settings first.',
          isRateLimit: false,
        });
        return;
      }
      const startedAt = Date.now();
      setScanState({
        status: 'Loading',
        message: phaseMessage('CHECKING'),
        progress: null,
        phase: 'CHECKING',
        startedAt,
        label: rawUrl,
      });

      try {
        const report = await apiScanUrl(apiKey, rawUrl, (phase, progress) => {
          syncBudget();
          setScanState({
            status: 'Loading',
            message: phaseMessage(phase),
            progress,
            phase,
            startedAt,
            label: rawUrl,
          });
        });
        syncBudget();
        setScanState({ status: 'Idle' });
        setActiveReport({ report, label: rawUrl });
      } catch (err) {
        syncBudget();
        setScanState({
          status: 'Error',
          errorMsg: err instanceof Error ? err.message : 'Failed to scan URL.',
          isRateLimit: err instanceof RateLimitException,
        });
      }
    },
    [apiKey, syncBudget]
  );

  const handleScanFile = useCallback(
    async (file: File, labelOverride?: string) => {
      if (!apiKey) {
        setScanState({
          status: 'Error',
          errorMsg: 'Please add your VirusTotal API key in Settings first.',
          isRateLimit: false,
        });
        return;
      }
      const label = labelOverride || file.name;
      const startedAt = Date.now();
      setScanState({
        status: 'Loading',
        message: 'Computing local SHA-256 hash…',
        progress: null,
        phase: 'CHECKING',
        startedAt,
        label,
      });

      try {
        const sha256 = await calculateSha256(file);
        const result = await checkFileOrUpload(
          apiKey,
          sha256,
          file,
          askBeforeUpload,
          (phase, progress) => {
            syncBudget();
            setScanState({
              status: 'Loading',
              message: phaseMessage(phase),
              progress,
              phase,
              startedAt,
              label,
            });
          }
        );
        syncBudget();

        if (result.needsConsent) {
          setScanState({
            status: 'UploadConsent',
            label,
            sizeBytes: file.size,
            sha256: result.sha256,
            file,
          });
          return;
        }

        if (result.report) {
          setScanState({ status: 'Idle' });
          setActiveReport({ report: result.report, label });
        }
      } catch (err) {
        syncBudget();
        setScanState({
          status: 'Error',
          errorMsg: err instanceof Error ? err.message : 'File scan failed.',
          isRateLimit: err instanceof RateLimitException,
        });
      }
    },
    [apiKey, askBeforeUpload, syncBudget]
  );

  const handleConfirmUpload = useCallback(async () => {
    if (scanState.status !== 'UploadConsent') return;
    const { file, sha256, label } = scanState;
    const startedAt = Date.now();
    setScanState({
      status: 'Loading',
      message: phaseMessage('UPLOADING'),
      progress: 0,
      phase: 'UPLOADING',
      startedAt,
      label,
    });

    try {
      const report = await uploadAndAnalyzeFile(apiKey, sha256, file, (phase, progress) => {
        syncBudget();
        setScanState({
          status: 'Loading',
          message: phaseMessage(phase),
          progress,
          phase,
          startedAt,
          label,
        });
      });
      syncBudget();
      setScanState({ status: 'Idle' });
      setActiveReport({ report, label });
    } catch (err) {
      syncBudget();
      setScanState({
        status: 'Error',
        errorMsg: err instanceof Error ? err.message : 'File upload failed.',
        isRateLimit: err instanceof RateLimitException,
      });
    }
  }, [apiKey, scanState, syncBudget]);

  const handleToggleSave = useCallback(
    (report: FileReportResponse, label: string) => {
      setSavedScans((prev) => {
        const exists = prev.some((s) => s.id === report.data.id);
        const next = exists
          ? prev.filter((s) => s.id !== report.data.id)
          : [savedScanFrom(report, Date.now(), label), ...prev];
        persistSavedScans(next);
        return next;
      });
    },
    []
  );

  const handleDeleteSavedScan = useCallback((id: string) => {
    setSavedScans((prev) => {
      const next = prev.filter((s) => s.id !== id);
      persistSavedScans(next);
      return next;
    });
  }, []);

  const handleOpenSavedScan = useCallback(
    async (saved: SavedScan) => {
      // Show cached offline report immediately, and refresh in background if API key exists
      setActiveReport({ report: saved.report, label: saved.label });
      if (!apiKey) return;
      try {
        const fresh = await refreshSavedReport(apiKey, saved.id, saved.isUrl);
        syncBudget();
        if (fresh) {
          setActiveReport({ report: fresh, label: saved.label });
          setSavedScans((prev) => {
            const next = prev.map((s) =>
              s.id === saved.id ? { ...s, report: fresh } : s
            );
            persistSavedScans(next);
            return next;
          });
        }
      } catch {
        // Offline / rate-limited: keep showing cached saved report
      }
    },
    [apiKey, syncBudget]
  );

  const handleAddPackageFiles = useCallback(async (files: FileList | File[]) => {
    const arr = Array.from(files);
    const added: CheckedPackageItem[] = [];
    for (const file of arr) {
      const sha256 = await calculateSha256(file);
      added.push({
        id: `${file.name}-${sha256.slice(0, 12)}`,
        name: file.name,
        packageName: file.name,
        sha256,
        sizeBytes: file.size,
        file,
      });
    }
    setPackages((prev) => {
      const map = new Map(prev.map((p) => [p.id, p]));
      for (const item of added) {
        map.set(item.id, item);
      }
      const next = Array.from(map.values());
      persistPackageInventory(next);
      return next;
    });
  }, []);

  const handleRemovePackage = useCallback((id: string) => {
    setPackages((prev) => {
      const next = prev.filter((p) => p.id !== id);
      persistPackageInventory(next);
      return next;
    });
  }, []);

  const handleCheckAllHashes = useCallback(async () => {
    if (!apiKey) {
      setBulkCheck({
        status: 'Finished',
        checked: 0,
        unknown: 0,
        flagged: 0,
        failed: 0,
        remainingApps: packages.length,
        reason: 'NO_API_KEY',
      });
      return;
    }

    const pending = packages.filter((pkg) => {
      const rec = appRecords[pkg.packageName];
      return !(rec && rec.sha256 === pkg.sha256 && rec.sizeBytes === pkg.sizeBytes);
    });

    const controller = new AbortController();
    bulkAbortRef.current = controller;

    let checked = 0;
    let unknown = 0;
    let flagged = 0;
    let failed = 0;
    let reason: StopReason = 'COMPLETED';

    const budget = getRemainingBudget(loadRequestsUsedToday());
    const maxThisRun = Math.min(pending.length, MAX_PER_RUN, budget);
    const slice = pending.slice(0, maxThisRun);

    if (slice.length === 0 && pending.length > 0 && budget <= 0) {
      setBulkCheck({
        status: 'Finished',
        checked: 0,
        unknown: 0,
        flagged: 0,
        failed: 0,
        remainingApps: pending.length,
        reason: 'DAILY_LIMIT',
      });
      return;
    }

    for (let i = 0; i < slice.length; i++) {
      const item = slice[i];
      if (controller.signal.aborted) {
        reason = 'CANCELLED';
        break;
      }

      setBulkCheck({
        status: 'Running',
        done: i,
        total: slice.length,
        currentName: item.name,
      });

      try {
        const record = await checkHashOnly(
          apiKey,
          item.packageName,
          item.sha256,
          item.sizeBytes,
          controller.signal
        );
        syncBudget();

        if (record.outcome === 'UNKNOWN') {
          unknown++;
        } else {
          checked++;
          if (record.malicious + record.suspicious > 0) flagged++;
        }

        setAppRecords((prev) => {
          const next = { ...prev, [item.packageName]: record };
          persistAppRecords(next);
          return next;
        });
      } catch (err) {
        syncBudget();
        if (err instanceof DOMException && err.name === 'AbortError') {
          reason = 'CANCELLED';
          break;
        }
        if (err instanceof RateLimitException) {
          reason = 'RATE_LIMITED';
          break;
        }
        failed++;
      }

      if (i < slice.length - 1) {
        try {
          await sleep(MIN_INTERVAL_MS, controller.signal);
        } catch {
          reason = 'CANCELLED';
          break;
        }
      }
    }

    if (reason === 'COMPLETED' && pending.length > slice.length) {
      reason = budget < MAX_PER_RUN ? 'DAILY_LIMIT' : 'RUN_LIMIT';
    }

    setBulkCheck({
      status: 'Finished',
      checked,
      unknown,
      flagged,
      failed,
      remainingApps: Math.max(0, pending.length - (checked + unknown)),
      reason,
    });
  }, [apiKey, packages, appRecords, syncBudget]);

  const handleCancelBulkCheck = useCallback(() => {
    bulkAbortRef.current?.abort();
  }, []);

  if (showIntro) {
    return (
      <IntroScreen
        apiKeySaved={apiKey.length > 0}
        onSaveApiKey={handleSaveApiKey}
        onContinue={() => setShowIntro(false)}
      />
    );
  }

  if (activeReport) {
    return (
      <ResultsScreen
        report={activeReport.report}
        label={activeReport.label}
        isSaved={savedScans.some((s) => s.id === activeReport.report.data.id)}
        showHelp={showHelp}
        onToggleSave={() => handleToggleSave(activeReport.report, activeReport.label)}
        onBackClick={() => {
          setActiveReport(null);
          setScanState({ status: 'Idle' });
        }}
      />
    );
  }

  return (
    <DashboardScreen
      scanState={scanState}
      apiKeySaved={apiKey.length > 0}
      savedScans={savedScans}
      requestsUsedToday={requestsUsedToday}
      showHelp={showHelp}
      askBeforeUpload={askBeforeUpload}
      theme={theme}
      packages={packages}
      appRecords={appRecords}
      bulkCheck={bulkCheck}
      onScanUrl={handleScanUrl}
      onScanFile={handleScanFile}
      onSaveApiKey={handleSaveApiKey}
      onSetShowHelp={handleSetShowHelp}
      onSetAskBeforeUpload={handleSetAskBeforeUpload}
      onToggleTheme={handleToggleTheme}
      onOpenSavedScan={handleOpenSavedScan}
      onDeleteSavedScan={handleDeleteSavedScan}
      onConfirmUpload={handleConfirmUpload}
      onDeclineUpload={() => setScanState({ status: 'Idle' })}
      onDismissError={() => setScanState({ status: 'Idle' })}
      onAddPackageFiles={handleAddPackageFiles}
      onRemovePackage={handleRemovePackage}
      onCheckAllHashes={handleCheckAllHashes}
      onCancelBulkCheck={handleCancelBulkCheck}
      onAcknowledgeBulkCheck={() => setBulkCheck({ status: 'Idle' })}
    />
  );
}

export default App;
