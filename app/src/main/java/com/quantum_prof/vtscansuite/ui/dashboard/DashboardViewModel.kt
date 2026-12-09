// ui/dashboard/DashboardViewModel.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.data.model.savedScanFrom
import com.quantum_prof.vtscansuite.data.remote.GeminiModelInfo
import com.quantum_prof.vtscansuite.data.remote.GeminiReportAnalyzer
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.data.repository.AppScanCacheRepository
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.data.repository.SavedScansRepository
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.domain.usecase.AppIconLoader
import com.quantum_prof.vtscansuite.domain.usecase.ExtractApkUseCase
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.scan.AppCheckManager
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.scan.ScanManager
import com.quantum_prof.vtscansuite.scan.ScanState
import com.quantum_prof.vtscansuite.scan.UploadSubject
import com.quantum_prof.vtscansuite.ui.components.AiAnalysisState
import com.quantum_prof.vtscansuite.ui.util.ReportMarkdownExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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

sealed interface GeminiTestState {
    data object Idle : GeminiTestState
    data class Testing(val statusMessage: String = "Testing Gemini API…") : GeminiTestState
    data class Success(
        val message: String,
        val modelUsed: String,
        val fallbackFrom: String? = null,
        val modelCount: Int = 0
    ) : GeminiTestState
    data class Error(val message: String) : GeminiTestState
}

data class ReportSelection(
    val report: FileReportResponse,
    val label: String,
    val initialSubPage: String? = null
)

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

    /** Active report stack & last report live in ViewModel so configuration changes and IOC pivots preserve navigation. */
    private val _reportStack = MutableStateFlow<List<ReportSelection>>(emptyList())
    val activeReport: StateFlow<ReportSelection?> = _reportStack
        .map { it.lastOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val reportStackDepth: StateFlow<Int> = _reportStack
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _lastReport = MutableStateFlow<ReportSelection?>(null)
    val lastReport: StateFlow<ReportSelection?> = _lastReport.asStateFlow()

    private var pendingPivotStack: List<ReportSelection> = emptyList()
    private var lastHandledSuccessReport: FileReportResponse? = null

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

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

    private val _rawClipboardTarget = MutableStateFlow<String?>(null)
    private val _dismissedClipboardTarget = MutableStateFlow<String?>(null)
    val clipboardUrl: StateFlow<String?> = combine(
        _rawClipboardTarget,
        _dismissedClipboardTarget
    ) { raw, dismissed ->
        if (raw.isNullOrBlank() || raw == dismissed) null else raw
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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

    val geminiModel: StateFlow<String> = prefsRepository.geminiModelFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PrefsRepository.DEFAULT_GEMINI_MODEL
        )

    private val _availableGeminiModels = MutableStateFlow(geminiAnalyzer.defaultModels())
    val availableGeminiModels: StateFlow<List<GeminiModelInfo>> = _availableGeminiModels.asStateFlow()

    private val _geminiModelsLoading = MutableStateFlow(false)
    val geminiModelsLoading: StateFlow<Boolean> = _geminiModelsLoading.asStateFlow()

    private val _geminiTestState = MutableStateFlow<GeminiTestState>(GeminiTestState.Idle)
    val geminiTestState: StateFlow<GeminiTestState> = _geminiTestState.asStateFlow()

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

    private var aiAnalysisJob: Job? = null
    private var geminiTestJob: Job? = null
    private var geminiModelsJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            appCheckManager.forgetUninstalled(extractApkUseCase.installedPackageNames())
        }

        // Track single-app scan outcome and always clear pendingSingleCheck on Idle/Success/Error
        viewModelScope.launch {
            scanManager.state.collect { state ->
                if (state !is ScanState.Success) {
                    lastHandledSuccessReport = null
                }
                val app = pendingSingleCheck ?: return@collect
                when (state) {
                    is ScanState.Success -> {
                        appCheckManager.recordSingleResult(app, state.report)
                        pendingSingleCheck = null
                    }
                    is ScanState.UploadConsent -> appCheckManager.recordUnknown(app)
                    is ScanState.Error, ScanState.Idle -> pendingSingleCheck = null
                    is ScanState.Running, is ScanState.CachedMatch -> Unit
                }
            }
        }
    }

    /** Welche App gerade einzeln geprüft wird (für die Übernahme ins Ergebnis). */
    private var pendingSingleCheck: InstalledApp? = null

    fun updateClipboardUrl(url: String?) {
        val cleaned = url?.trim()?.takeIf { it.isNotEmpty() }
        if (cleaned != null && cleaned != _dismissedClipboardTarget.value) {
            _dismissedClipboardTarget.value = null
        }
        _rawClipboardTarget.value = cleaned
    }

    fun dismissClipboardBanner() {
        _dismissedClipboardTarget.value = _rawClipboardTarget.value
    }

    fun openReport(report: FileReportResponse, label: String, fromScanSuccess: Boolean = false) {
        if (fromScanSuccess) {
            if (lastHandledSuccessReport === report) return
            lastHandledSuccessReport = report
        }
        val currentStack = _reportStack.value
        val updatedStack = when {
            pendingPivotStack.isNotEmpty() -> {
                val base = pendingPivotStack
                pendingPivotStack = emptyList()
                base + ReportSelection(report, label)
            }
            currentStack.lastOrNull()?.report?.data?.id == report.data.id -> {
                val preservedSubPage = currentStack.last().initialSubPage
                currentStack.dropLast(1) + ReportSelection(report, label, preservedSubPage)
            }
            else -> listOf(ReportSelection(report, label))
        }
        _reportStack.value = updatedStack
        _lastReport.value = updatedStack.last()
    }

    fun updateCurrentReportSubPage(subPageName: String?) {
        val current = _reportStack.value
        val top = current.lastOrNull() ?: return
        if (top.initialSubPage == subPageName) return
        _reportStack.value = current.dropLast(1) + top.copy(initialSubPage = subPageName)
    }

    fun closeReport() {
        val current = _reportStack.value
        if (current.size > 1) {
            val popped = current.dropLast(1)
            _reportStack.value = popped
            _lastReport.value = popped.last()
        } else {
            _reportStack.value = emptyList()
            pendingPivotStack = emptyList()
            scanManager.acknowledge()
        }
    }

    fun closeAllReports() {
        _reportStack.value = emptyList()
        pendingPivotStack = emptyList()
        scanManager.acknowledge()
    }

    fun saveApiKey(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.saveApiKey(key)
        }
    }

    fun saveGeminiApiKey(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.saveGeminiApiKey(key)
            _geminiTestState.value = GeminiTestState.Idle
            val trimmed = key.trim()
            if (trimmed.isNotEmpty()) {
                refreshGeminiModels(trimmed)
            }
        }
    }

    fun setGeminiModel(modelId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setGeminiModel(modelId)
        }
    }

    fun refreshGeminiModels(overrideKey: String? = null) {
        val key = overrideKey?.trim()?.takeIf { it.isNotEmpty() } ?: geminiApiKey.value
        if (key.isBlank()) {
            _geminiTestState.value = GeminiTestState.Error("Enter or save a Gemini API key to load available models.")
            return
        }
        geminiModelsJob?.cancel()
        geminiModelsJob = viewModelScope.launch {
            _geminiModelsLoading.value = true
            try {
                geminiAnalyzer.fetchAvailableModels(key)
                    .onSuccess { models ->
                        _availableGeminiModels.value = models
                    }
                    .onFailure { err ->
                        _geminiTestState.value = GeminiTestState.Error(
                            err.message ?: "Failed to fetch available Gemini models."
                        )
                    }
            } finally {
                _geminiModelsLoading.value = false
            }
        }
    }

    fun testGeminiApi(overrideKey: String? = null, modelId: String = geminiModel.value) {
        val key = overrideKey?.trim()?.takeIf { it.isNotEmpty() } ?: geminiApiKey.value
        if (key.isBlank()) {
            _geminiTestState.value = GeminiTestState.Error("Enter or save a Gemini API key first.")
            return
        }
        geminiTestJob?.cancel()
        geminiTestJob = viewModelScope.launch {
            _geminiTestState.value = GeminiTestState.Testing("Testing $modelId…")
            _geminiModelsLoading.value = true
            try {
                val result = geminiAnalyzer.testConnection(
                    apiKey = key,
                    preferredModel = modelId,
                    onStatusUpdate = { status ->
                        _geminiTestState.value = GeminiTestState.Testing(status)
                    }
                )
                if (result.availableModels.isNotEmpty()) {
                    _availableGeminiModels.value = result.availableModels
                }
                if (result.success) {
                    if (result.fallbackFrom != null && result.modelUsed.isNotBlank()) {
                        withContext(Dispatchers.IO) {
                            prefsRepository.setGeminiModel(result.modelUsed)
                        }
                    }
                    _geminiTestState.value = GeminiTestState.Success(
                        message = result.message,
                        modelUsed = result.modelUsed,
                        fallbackFrom = result.fallbackFrom,
                        modelCount = result.availableModels.size
                    )
                } else {
                    _geminiTestState.value = GeminiTestState.Error(result.message)
                }
            } finally {
                _geminiModelsLoading.value = false
            }
        }
    }

    fun clearGeminiTestState() {
        geminiTestJob?.cancel()
        geminiTestJob = null
        _geminiTestState.value = GeminiTestState.Idle
    }

    fun analyzeReportWithAi(
        report: FileReportResponse,
        label: String,
        forceRefresh: Boolean = false
    ) {
        val display = label.ifBlank {
            report.data.attributes.meaningfulName
                ?: report.data.attributes.url
                ?: report.data.id
        }

        aiAnalysisJob?.cancel()
        aiAnalysisJob = viewModelScope.launch {
            if (!forceRefresh) {
                val cached = savedScansRepository.getCachedAiAnalysis(report.data.id)
                if (cached != null) {
                    _aiAnalysisState.value = AiAnalysisState.Success(
                        label = display,
                        analysis = cached.analysis,
                        modelUsed = cached.modelUsed,
                        isCached = true,
                        analyzedAt = cached.analyzedAt
                    )
                    return@launch
                }
            }

            val key = geminiApiKey.value
            if (key.isBlank()) {
                _aiAnalysisState.value = AiAnalysisState.Error(
                    label = display,
                    message = "No Gemini API key configured. Add your free Gemini API key in Settings -> Gemini AI Key."
                )
                return@launch
            }

            val preferred = geminiModel.value
            _aiAnalysisState.value = AiAnalysisState.Loading(
                label = display,
                statusMessage = "Analyzing VirusTotal report with $preferred…"
            )

            val markdown = withContext(Dispatchers.Default) {
                ReportMarkdownExporter.buildMarkdown(
                    report = report,
                    label = display,
                    aiPrompt = aiPrompt.value
                )
            }

            geminiAnalyzer.analyze(
                apiKey = key,
                markdownReport = markdown,
                preferredModel = preferred,
                onStatusUpdate = { status ->
                    _aiAnalysisState.value = AiAnalysisState.Loading(
                        label = display,
                        statusMessage = status
                    )
                }
            )
                .onSuccess { res ->
                    val analyzedAt = System.currentTimeMillis()
                    if (res.fallbackFrom != null && res.modelUsed.isNotBlank()) {
                        withContext(Dispatchers.IO) {
                            prefsRepository.setGeminiModel(res.modelUsed)
                        }
                    }
                    savedScansRepository.saveAiAnalysis(
                        reportId = report.data.id,
                        analysis = res.text,
                        modelUsed = res.modelUsed,
                        analyzedAt = analyzedAt
                    )
                    _aiAnalysisState.value = AiAnalysisState.Success(
                        label = display,
                        analysis = res.text,
                        modelUsed = res.modelUsed,
                        fallbackFrom = res.fallbackFrom,
                        isCached = false,
                        analyzedAt = analyzedAt
                    )
                }
                .onFailure { err ->
                    _aiAnalysisState.value = AiAnalysisState.Error(
                        label = display,
                        message = err.message ?: "Failed to analyze report with Gemini."
                    )
                }
        }
    }

    fun reanalyzeReportWithAi(report: FileReportResponse, label: String) {
        analyzeReportWithAi(report, label, forceRefresh = true)
    }

    fun clearAiAnalysis() {
        aiAnalysisJob?.cancel()
        aiAnalysisJob = null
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

    private fun restorePendingPivotIfAny() {
        if (pendingPivotStack.isNotEmpty()) {
            _reportStack.value = pendingPivotStack
            pendingPivotStack = emptyList()
        }
    }

    fun resetState() {
        scanManager.acknowledge()
        restorePendingPivotIfAny()
    }

    fun confirmUpload() = scanManager.confirmUpload()

    fun declineUpload() {
        scanManager.declineUpload()
        restorePendingPivotIfAny()
    }

    fun chooseCachedOpen() = scanManager.chooseCachedOpen()

    fun chooseCachedRescan() = scanManager.chooseCachedRescan()

    fun cancelCachedChoice() {
        scanManager.cancelCachedChoice()
        restorePendingPivotIfAny()
    }

    suspend fun findSavedForUri(uri: Uri): SavedScan? =
        withContext(Dispatchers.IO) { scanManager.findSavedByUri(uri) }

    fun findSavedForUrl(url: String, scans: List<SavedScan> = savedScans.value): SavedScan? =
        scanManager.findSavedForUrl(scans, url)

    fun scanUrl(url: String): Boolean = scanTarget(url)

    fun scanTarget(target: String): Boolean {
        if (target.isBlank()) return false
        pendingPivotStack = emptyList()
        val started = scanManager.scanTarget(target)
        if (!started && scanManager.isRunning) {
            _toastEvents.tryEmit("A scan is already in progress. Please wait for it to finish.")
        }
        return started
    }

    fun scanIocFromReport(target: String): Boolean {
        if (target.isBlank()) return false
        val stackToRestore = _reportStack.value
        val started = scanManager.scanTarget(target)
        if (!started) {
            if (scanManager.isRunning) {
                _toastEvents.tryEmit("A scan is already in progress. Please wait for it to finish.")
            }
            return false
        }
        pendingPivotStack = stackToRestore
        _reportStack.value = emptyList()
        return true
    }

    fun scanApp(app: InstalledApp): Boolean {
        if (scanManager.isRunning) {
            _toastEvents.tryEmit("A scan is already in progress. Please wait for it to finish.")
            return false
        }
        pendingPivotStack = emptyList()
        pendingSingleCheck = app
        val started = scanManager.scanApp(app.apkFile, app.name, isSystemApp = app.isSystem)
        if (!started) {
            pendingSingleCheck = null
        }
        return started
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

    fun scanUri(uri: Uri): Boolean {
        pendingPivotStack = emptyList()
        val started = scanManager.scanUri(uri)
        if (!started && scanManager.isRunning) {
            _toastEvents.tryEmit("A scan is already in progress. Please wait for it to finish.")
        }
        return started
    }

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

    /** Opens a saved scan directly without colliding with any background scan. */
    fun openSavedScan(saved: SavedScan) {
        pendingPivotStack = emptyList()
        openReport(saved.report, saved.label)
    }

    fun refreshReport(report: FileReportResponse, label: String, fromOpenReport: Boolean = false): Boolean {
        val canStart = !scanManager.isRunning
        if (!canStart) {
            _toastEvents.tryEmit("A scan is already in progress. Please wait for it to finish.")
            return false
        }
        if (fromOpenReport) {
            pendingPivotStack = _reportStack.value.dropLast(1)
            _reportStack.value = emptyList()
        } else {
            pendingPivotStack = emptyList()
        }
        scanManager.refreshReport(report, label)
        return true
    }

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
