// ui/dashboard/DashboardViewModel.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.data.model.savedScanFrom
import com.quantum_prof.vtscansuite.data.remote.GeminiReportAnalyzer
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.data.repository.AppScanCacheRepository
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.data.repository.SavedScansRepository
import com.quantum_prof.vtscansuite.ui.components.AiAnalysisState
import com.quantum_prof.vtscansuite.ui.util.ReportMarkdownExporter
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import androidx.compose.ui.graphics.ImageBitmap
import com.quantum_prof.vtscansuite.domain.usecase.AppIconLoader
import com.quantum_prof.vtscansuite.domain.usecase.ExtractApkUseCase
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.scan.AppCheckManager
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.scan.ScanManager
import com.quantum_prof.vtscansuite.scan.ScanState
import com.quantum_prof.vtscansuite.scan.UploadSubject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val scanManager: ScanManager,
    private val appCheckManager: AppCheckManager,
    private val appScanCache: AppScanCacheRepository,
    private val apiBudget: ApiBudgetRepository,
    private val extractApkUseCase: ExtractApkUseCase,
    private val appIconLoader: AppIconLoader,
    private val prefsRepository: PrefsRepository,
    private val savedScansRepository: SavedScansRepository,
    private val geminiAnalyzer: GeminiReportAnalyzer
) : ViewModel() {

    // UI-Status leitet sich vom app-weiten ScanManager ab (überlebt die Activity)
    val uiState: StateFlow<DashboardState> = scanManager.state
        .map { it.toDashboardState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardState.Idle)

    /**
     * Die Liste folgt den Einstellungen (System-Apps, WebAPKs) und meldet dabei einen
     * eigenen Ladezustand – sonst stünde beim Umschalten sekundenlang die alte Liste da.
     */
    /** Hochzählen lädt die Liste neu (Ziehen zum Aktualisieren). */
    private val refreshTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val appList: StateFlow<AppListState> = combine(
        prefsRepository.showSystemAppsFlow,
        prefsRepository.hideWebApksFlow,
        refreshTrigger
    ) { includeSystem, hideWebApks, _ -> includeSystem to hideWebApks }
        .flatMapLatest { (includeSystem, hideWebApks) ->
            flow {
                emit(AppListState.Loading)
                val apps = withContext(Dispatchers.IO) {
                    runCatching { extractApkUseCase.getInstalledApps(includeSystem, hideWebApks) }
                        .getOrDefault(emptyList())
                }
                emit(AppListState.Ready(apps))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppListState.Loading)

    /** Lädt ein App-Icon, sobald eine Zeile sichtbar wird. */
    val peekAppIcon: (String) -> ImageBitmap? = appIconLoader::peek
    val loadAppIcon: suspend (String) -> ImageBitmap? = appIconLoader::load

    /** Wie viele WebAPK-Verknüpfungen installiert sind (Text in den Einstellungen). */
    val webApkCount: StateFlow<Int> = flow { emit(extractApkUseCase.countWebApks()) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val hideWebApks: StateFlow<Boolean> = prefsRepository.hideWebApksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    /** Gemerkte Hash-Ergebnisse, nach Paketnamen. */
    val appRecords: StateFlow<Map<String, AppScanRecord>> = appScanCache.records
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /** Stand des Sammellaufs. */
    val bulkCheck: StateFlow<BulkCheckState> = appCheckManager.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BulkCheckState.Idle)

    /** Heute verbrauchte VirusTotal-Anfragen (lokal mitgezählt). */
    val requestsUsedToday: StateFlow<Int> = apiBudget.usedToday
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val showSystemApps: StateFlow<Boolean> = prefsRepository.showSystemAppsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _clipboardUrl = MutableStateFlow<String?>(null)
    val clipboardUrl: StateFlow<String?> = _clipboardUrl.asStateFlow()

    val apiKey: StateFlow<String> = prefsRepository.apiKeyFlow
        .map { it ?: "" }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ""
        )

    val geminiApiKey: StateFlow<String> = prefsRepository.geminiApiKeyFlow
        .map { it ?: "" }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ""
        )

    private val _aiAnalysisState = MutableStateFlow<AiAnalysisState>(AiAnalysisState.Idle)
    val aiAnalysisState: StateFlow<AiAnalysisState> = _aiAnalysisState.asStateFlow()

    val savedScans: StateFlow<List<SavedScan>> = savedScansRepository.savedScans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val showHelp: StateFlow<Boolean> = prefsRepository.showHelpFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    /** Rückfrage vor jedem Upload – an, solange der Nutzer sie nicht abgeschaltet hat. */
    val askBeforeUpload: StateFlow<Boolean> = prefsRepository.askBeforeUploadFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    /** Editable AI instructions included at the top of exported/shared Markdown reports. */
    val aiPrompt: StateFlow<String> = prefsRepository.aiPromptFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PrefsRepository.DEFAULT_AI_REPORT_PROMPT
        )

    init {
        // Ergebnisse zu deinstallierten Apps verwerfen. Bewusst über *alle* Pakete, nicht
        // über die gefilterte Liste: sonst flöge beim Ausblenden von System-Apps deren
        // Ergebnis gleich mit.
        viewModelScope.launch(Dispatchers.IO) {
            appCheckManager.forgetUninstalled(extractApkUseCase.installedPackageNames())
        }

        // Das Ergebnis einer einzeln gestarteten App-Prüfung landet im selben Cache wie
        // der Sammellauf – sonst stünde in der Liste weiter "unbekannt".
        viewModelScope.launch {
            scanManager.state.collect { state ->
                val app = pendingSingleCheck ?: return@collect
                when (state) {
                    is ScanState.Success -> {
                        appCheckManager.recordSingleResult(app, state.report)
                        pendingSingleCheck = null
                    }

                    // Dieser Zustand wird nur nach einer bestätigten 404 erreicht: die App
                    // ist VirusTotal unbekannt. Das gehört in die Liste, egal wie der
                    // Nutzer die Upload-Frage beantwortet.
                    is ScanState.UploadConsent -> appCheckManager.recordUnknown(app)

                    is ScanState.Error -> pendingSingleCheck = null
                    else -> Unit
                }
            }
        }
    }

    /** Welche App gerade einzeln geprüft wird (für die Übernahme ins Ergebnis). */
    private var pendingSingleCheck: InstalledApp? = null

    fun updateClipboardUrl(url: String?) {
        _clipboardUrl.value = url
    }

    fun saveApiKey(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.saveApiKey(key)
        }
    }

    fun saveGeminiApiKey(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.saveGeminiApiKey(key)
        }
    }

    fun analyzeReportWithAi(report: FileReportResponse, label: String) {
        val display = label.ifBlank {
            report.data.attributes.meaningfulName
                ?: report.data.attributes.url
                ?: report.data.id
        }
        val key = geminiApiKey.value
        if (key.isBlank()) {
            _aiAnalysisState.value = AiAnalysisState.Error(
                label = display,
                message = "No Gemini API key configured. Add your free Gemini API key in Settings -> Gemini AI Key."
            )
            return
        }
        _aiAnalysisState.value = AiAnalysisState.Loading(display)
        viewModelScope.launch {
            val markdown = withContext(Dispatchers.Default) {
                ReportMarkdownExporter.buildMarkdown(
                    report = report,
                    label = display,
                    aiPrompt = aiPrompt.value
                )
            }
            geminiAnalyzer.analyze(key, markdown)
                .onSuccess { text ->
                    _aiAnalysisState.value = AiAnalysisState.Success(display, text)
                }
                .onFailure { err ->
                    _aiAnalysisState.value = AiAnalysisState.Error(
                        label = display,
                        message = err.message ?: "Failed to analyze report with Gemini."
                    )
                }
        }
    }

    fun clearAiAnalysis() {
        _aiAnalysisState.value = AiAnalysisState.Idle
    }

    fun setShowHelp(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setShowHelp(enabled)
        }
    }

    fun setAskBeforeUpload(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setAskBeforeUpload(enabled)
        }
    }

    fun setAiPrompt(prompt: String) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setAiPrompt(prompt)
        }
    }

    fun resetAiPrompt() {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.resetAiPrompt()
        }
    }

    fun resetState() = scanManager.acknowledge()

    /** Upload dieser einen Datei freigeben bzw. ablehnen. */
    fun confirmUpload() = scanManager.confirmUpload()

    fun declineUpload() = scanManager.declineUpload()

    fun chooseCachedOpen() = scanManager.chooseCachedOpen()

    fun chooseCachedRescan() = scanManager.chooseCachedRescan()

    fun cancelCachedChoice() = scanManager.cancelCachedChoice()

    suspend fun findSavedForUri(uri: Uri): SavedScan? =
        withContext(Dispatchers.IO) { scanManager.findSavedByUri(uri) }

    fun findSavedForUrl(url: String, scans: List<SavedScan> = savedScans.value): SavedScan? =
        scanManager.findSavedForUrl(scans, url)

    fun scanUrl(url: String) {
        if (url.isBlank()) return
        scanManager.scanTarget(url)
    }

    fun scanTarget(target: String) {
        if (target.isBlank()) return
        scanManager.scanTarget(target)
    }

    fun scanApp(app: InstalledApp) {
        pendingSingleCheck = app
        scanManager.scanApp(app.apkFile, app.name, isSystemApp = app.isSystem)
    }

    /** Sammellauf über alle sichtbaren Nicht-System-Apps. */
    fun checkAllHashes() = appCheckManager.checkAll(appList.value.appsOrEmpty)

    /** Liste neu einlesen, etwa nachdem eine App installiert oder entfernt wurde. */
    fun refreshApps() {
        refreshTrigger.value++
    }

    fun setHideWebApks(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setHideWebApks(enabled)
        }
    }

    fun cancelBulkCheck() = appCheckManager.cancel()

    fun acknowledgeBulkCheck() = appCheckManager.acknowledge()

    fun setShowSystemApps(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setShowSystemApps(enabled)
        }
    }

    fun scanUri(uri: Uri) = scanManager.scanUri(uri)

    fun toggleSave(report: FileReportResponse, label: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            val id = report.data.id
            if (savedScans.value.any { it.id == id }) {
                savedScansRepository.remove(id)
            } else {
                savedScansRepository.upsert(savedScanFrom(report, labelOverride = label))
            }
        }
    }

    /** Öffnet einen gespeicherten Scan erneut – die Daten werden dabei automatisch aktualisiert. */
    fun openSavedScan(saved: SavedScan) = scanManager.openSaved(saved)

    fun refreshReport(report: FileReportResponse, label: String) =
        scanManager.refreshReport(report, label)

    fun deleteSavedScan(saved: SavedScan) {
        viewModelScope.launch(Dispatchers.IO) {
            savedScansRepository.remove(saved.id)
        }
    }

    fun clearSavedScans() {
        viewModelScope.launch(Dispatchers.IO) {
            savedScansRepository.clearAll()
        }
    }

    private fun ScanState.toDashboardState(): DashboardState = when (this) {
        ScanState.Idle -> DashboardState.Idle
        is ScanState.Running -> DashboardState.Loading(
            message = phaseMessage(phase),
            progress = progress,
            phase = phase,
            startedAt = startedAt
        )
        is ScanState.Success -> DashboardState.Success(report, label)
        is ScanState.Error -> DashboardState.Error(message, isRateLimit)
        is ScanState.UploadConsent -> DashboardState.UploadConsent(
            label = label,
            sizeBytes = sizeBytes,
            isInstalledApp = subject == UploadSubject.INSTALLED_APP
        )
        is ScanState.CachedMatch -> DashboardState.CachedMatch(cached, label)
    }

    private fun phaseMessage(phase: ScanPhase): String = when (phase) {
        ScanPhase.CHECKING -> "Checking the VirusTotal database…"
        ScanPhase.UPLOADING -> "Uploading file to VirusTotal…"
        ScanPhase.SUBMITTING -> "Submitting URL for analysis…"
        ScanPhase.ANALYZING -> "Analyzing with 70+ security engines…"
        ScanPhase.FETCHING -> "Fetching the full report…"
    }
}
