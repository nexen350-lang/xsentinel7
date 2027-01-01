// MainActivity.kt
package com.quantum_prof.vtscansuite

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.quantum_prof.vtscansuite.scan.ScanNotifications
import com.quantum_prof.vtscansuite.scan.ScanTargetClassifier
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.components.AiAnalysisDialog
import com.quantum_prof.vtscansuite.ui.components.DraggableAiFloatingButton
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardScreen
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardState
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardSubScreen
import com.quantum_prof.vtscansuite.ui.dashboard.DashboardViewModel
import com.quantum_prof.vtscansuite.ui.intro.IntroScreen
import com.quantum_prof.vtscansuite.ui.results.ResultsScreen
import com.quantum_prof.vtscansuite.ui.theme.VTExpressTheme
import com.quantum_prof.vtscansuite.ui.theme.fadeThrough
import com.quantum_prof.vtscansuite.ui.util.ReportMarkdownExporter
import com.quantum_prof.vtscansuite.ui.util.triggerScanComplete
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: DashboardViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* optional */ }

    private var pendingExportMarkdown: String? = null
    private var shareNonce by mutableIntStateOf(0)
    private var processTextTarget by mutableStateOf<String?>(null)
    private var processTextNonce by mutableIntStateOf(0)

    private val exportMarkdownLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
            val markdown = pendingExportMarkdown
            pendingExportMarkdown = null
            if (uri != null && markdown != null) {
                ReportMarkdownExporter.writeMarkdownToUri(this, uri, markdown)
                    .onSuccess {
                        Toast.makeText(this, "Report exported successfully", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure { err ->
                        Toast.makeText(
                            this,
                            err.message ?: "Failed to export report",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        requestNotificationPermissionIfNeeded()

        setContent {
            VTExpressTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val uiState by viewModel.uiState.collectAsState()
                    val appList by viewModel.appList.collectAsState()
                    val clipboardUrl by viewModel.clipboardUrl.collectAsState()
                    val apiKey by viewModel.apiKey.collectAsState()
                    val savedScans by viewModel.savedScans.collectAsState()
                    val showHelp by viewModel.showHelp.collectAsState()
                    val askBeforeUpload by viewModel.askBeforeUpload.collectAsState()
                    val appRecords by viewModel.appRecords.collectAsState()
                    val bulkCheck by viewModel.bulkCheck.collectAsState()
                    val requestsUsedToday by viewModel.requestsUsedToday.collectAsState()
                    val showSystemApps by viewModel.showSystemApps.collectAsState()
                    val hideWebApks by viewModel.hideWebApks.collectAsState()
                    val webApkCount by viewModel.webApkCount.collectAsState()
                    val aiPrompt by viewModel.aiPrompt.collectAsState()
                    val geminiApiKey by viewModel.geminiApiKey.collectAsState()
                    val geminiModel by viewModel.geminiModel.collectAsState()
                    val availableGeminiModels by viewModel.availableGeminiModels.collectAsState()
                    val geminiModelsLoading by viewModel.geminiModelsLoading.collectAsState()
                    val geminiTestState by viewModel.geminiTestState.collectAsState()
                    val aiAnalysisState by viewModel.aiAnalysisState.collectAsState()
                    val context = LocalContext.current

                    val activeSelection by viewModel.activeReport.collectAsState()
                    val lastSelection by viewModel.lastReport.collectAsState()
                    val reportStackDepth by viewModel.reportStackDepth.collectAsState()

                    // Deutliches Abschluss-Feedback, sobald ein Scan fertig ist (einmalig pro Wechsel)
                    LaunchedEffect(uiState) {
                        when (uiState) {
                            is DashboardState.Success -> triggerScanComplete(context, success = true)
                            is DashboardState.Error -> triggerScanComplete(context, success = false)
                            else -> {}
                        }
                    }

                    LaunchedEffect(Unit) {
                        viewModel.toastEvents.collect { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }

                    // Intro only shown until continued or bypassed by a share intent
                    var showIntro by rememberSaveable { mutableStateOf(shareNonce == 0) }
                    var currentDashboardTab by rememberSaveable { mutableStateOf(DashboardSubScreen.Home) }

                    LaunchedEffect(shareNonce) {
                        if (shareNonce > 0) {
                            showIntro = false
                            currentDashboardTab = DashboardSubScreen.Home
                            viewModel.closeAllReports()
                        }
                    }

                    LaunchedEffect(processTextNonce) {
                        if (processTextNonce > 0 && !processTextTarget.isNullOrBlank()) {
                            showIntro = false
                            currentDashboardTab = DashboardSubScreen.WebsiteTrustCheck
                            viewModel.closeAllReports()
                        }
                    }

                    val topScreen: TopScreen = when {
                        showIntro -> TopScreen.Intro
                        activeSelection != null -> TopScreen.Results(
                            report = activeSelection!!.report,
                            label = activeSelection!!.label,
                            initialSubPageName = activeSelection!!.initialSubPage,
                            stackDepth = reportStackDepth
                        )
                        else -> TopScreen.Dashboard
                    }

                    val savedScanIds = remember(savedScans) {
                        savedScans.mapTo(HashSet(savedScans.size)) { it.id }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = topScreen,
                        contentKey = { screen ->
                            when (screen) {
                                TopScreen.Intro -> "intro"
                                TopScreen.Dashboard -> "dashboard"
                                is TopScreen.Results -> "results:${screen.report.data.id}:${screen.stackDepth}"
                            }
                        },
                        transitionSpec = { fadeThrough() },
                        label = "topNav"
                    ) { screen ->
                        when (screen) {
                            TopScreen.Intro -> IntroScreen(
                                apiKeySaved = apiKey.isNotEmpty(),
                                onSaveApiKey = { viewModel.saveApiKey(it) },
                                onContinue = { showIntro = false }
                            )
                            is TopScreen.Results -> ResultsScreen(
                                report = screen.report,
                                isSaved = screen.report.data.id in savedScanIds,
                                onToggleSave = { viewModel.toggleSave(screen.report, screen.label) },
                                onBackClick = { viewModel.closeReport() },
                                showHelp = showHelp,
                                onRefreshClick = {
                                    viewModel.refreshReport(screen.report, screen.label, fromOpenReport = true)
                                },
                                onScanIoc = { target ->
                                    viewModel.scanIocFromReport(target)
                                },
                                initialSubPageName = screen.initialSubPageName,
                                onSubPageChanged = { subPageName ->
                                    viewModel.updateCurrentReportSubPage(subPageName)
                                }
                            )
                            TopScreen.Dashboard -> DashboardScreen(
                                state = uiState,
                                appList = appList,
                                clipboardUrl = clipboardUrl,
                                apiKeySaved = apiKey.isNotEmpty(),
                                savedScans = savedScans,
                                onAppSelected = { app -> viewModel.scanApp(app) },
                                peekIcon = viewModel.peekAppIcon,
                                loadIcon = viewModel.loadAppIcon,
                                hideWebApks = hideWebApks,
                                onSetHideWebApks = { viewModel.setHideWebApks(it) },
                                webApkCount = webApkCount,
                                onManualScan = { url -> viewModel.scanUrl(url) },
                                onCustomFileSelected = { uri -> viewModel.scanUri(uri) },
                                onSaveApiKey = { newKey -> viewModel.saveApiKey(newKey) },
                                onOpenSavedScan = { saved -> viewModel.openSavedScan(saved) },
                                onDeleteSavedScan = { saved -> viewModel.deleteSavedScan(saved) },
                                onClearSavedScans = { viewModel.clearSavedScans() },
                                onRescanSavedScan = { saved -> viewModel.refreshReport(saved.report, saved.label) },
                                onNavigateToResults = { r, label -> viewModel.openReport(r, label, fromScanSuccess = true) },
                                onDismissError = { viewModel.resetState() },
                                showHelp = showHelp,
                                onSetShowHelp = { viewModel.setShowHelp(it) },
                                onConfirmUpload = { viewModel.confirmUpload() },
                                onDeclineUpload = { viewModel.declineUpload() },
                                askBeforeUpload = askBeforeUpload,
                                onSetAskBeforeUpload = { viewModel.setAskBeforeUpload(it) },
                                appRecords = appRecords,
                                bulkCheck = bulkCheck,
                                requestsUsedToday = requestsUsedToday,
                                showSystemApps = showSystemApps,
                                onSetShowSystemApps = { viewModel.setShowSystemApps(it) },
                                onCheckAllHashes = { viewModel.checkAllHashes() },
                                onCancelBulkCheck = { viewModel.cancelBulkCheck() },
                                onAcknowledgeBulkCheck = { viewModel.acknowledgeBulkCheck() },
                                onRefreshApps = { viewModel.refreshApps() },
                                aiPrompt = aiPrompt,
                                onSetAiPrompt = { viewModel.setAiPrompt(it) },
                                onResetAiPrompt = { viewModel.resetAiPrompt() },
                                geminiApiKeySaved = geminiApiKey.isNotEmpty(),
                                onSaveGeminiApiKey = { viewModel.saveGeminiApiKey(it) },
                                selectedGeminiModel = geminiModel,
                                availableGeminiModels = availableGeminiModels,
                                geminiModelsLoading = geminiModelsLoading,
                                geminiTestState = geminiTestState,
                                onSelectGeminiModel = { viewModel.setGeminiModel(it) },
                                onRefreshGeminiModels = { viewModel.refreshGeminiModels(it) },
                                onTestGeminiApi = { viewModel.testGeminiApi(it) },
                                onOpenCachedMatch = { viewModel.chooseCachedOpen() },
                                onRescanCachedMatch = { viewModel.chooseCachedRescan() },
                                onCancelCachedMatch = { viewModel.cancelCachedChoice() },
                                onFindSavedForUri = { uri -> viewModel.findSavedForUri(uri) },
                                onFindSavedForUrl = { url, scans -> viewModel.findSavedForUrl(url, scans) },
                                onDismissClipboard = { viewModel.dismissClipboardBanner() },
                                onSubScreenChanged = { currentDashboardTab = it },
                                initialTrustInput = processTextTarget,
                                initialTrustNonce = processTextNonce,
                                onInitialTrustConsumed = { processTextTarget = null }
                            )
                        }
                    }

                    val targetSelection = activeSelection ?: lastSelection
                    val exportTarget = targetSelection?.report
                    val exportLabel = targetSelection?.label.orEmpty()
                    val showAiFloatingButton = (topScreen is TopScreen.Results ||
                        (topScreen == TopScreen.Dashboard &&
                            currentDashboardTab == DashboardSubScreen.Home)) &&
                        uiState !is DashboardState.Loading

                    if (showAiFloatingButton) {
                        DraggableAiFloatingButton(
                            hasReport = exportTarget != null,
                            reportLabel = exportLabel,
                        onAnalyzeWithAi = {
                            if (exportTarget == null) {
                                Toast.makeText(
                                    context,
                                    "Open or run a scan first to analyze a report.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                viewModel.analyzeReportWithAi(exportTarget, exportLabel)
                            }
                        },
                        onCopyReport = {
                            if (exportTarget == null) {
                                Toast.makeText(
                                    context,
                                    "Open or run a scan first to copy a report.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                val target = exportTarget
                                val labelSnapshot = exportLabel
                                val promptSnapshot = aiPrompt
                                lifecycleScope.launch {
                                    val md = withContext(Dispatchers.Default) {
                                        ReportMarkdownExporter.buildMarkdown(
                                            report = target,
                                            label = labelSnapshot,
                                            aiPrompt = promptSnapshot
                                        )
                                    }
                                    val cm = context.getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Sentinel Report", md))
                                    Toast.makeText(
                                        context,
                                        "Report & AI prompt copied to clipboard",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        onExportReport = {
                            if (exportTarget == null) {
                                Toast.makeText(
                                    context,
                                    "Open or run a scan first to export a report.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                val target = exportTarget
                                val labelSnapshot = exportLabel
                                val promptSnapshot = aiPrompt
                                lifecycleScope.launch {
                                    val (md, filename) = withContext(Dispatchers.Default) {
                                        ReportMarkdownExporter.buildMarkdown(
                                            report = target,
                                            label = labelSnapshot,
                                            aiPrompt = promptSnapshot
                                        ) to ReportMarkdownExporter.suggestedFilename(target, labelSnapshot)
                                    }
                                    pendingExportMarkdown = md
                                    exportMarkdownLauncher.launch(filename)
                                }
                            }
                        },
                        onShareReport = {
                            if (exportTarget == null) {
                                Toast.makeText(
                                    context,
                                    "Open or run a scan first to share a report.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                val target = exportTarget
                                val labelSnapshot = exportLabel
                                val promptSnapshot = aiPrompt
                                lifecycleScope.launch {
                                    val result = withContext(Dispatchers.Default) {
                                        val md = ReportMarkdownExporter.buildMarkdown(
                                            report = target,
                                            label = labelSnapshot,
                                            aiPrompt = promptSnapshot
                                        )
                                        withContext(Dispatchers.IO) {
                                            ReportMarkdownExporter.shareMarkdownFile(
                                                context = context,
                                                report = target,
                                                label = labelSnapshot,
                                                markdown = md
                                            )
                                        }
                                    }
                                    result.onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            err.message ?: "Failed to share report",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        }
                    )
                    }

                    AiAnalysisDialog(
                        state = aiAnalysisState,
                        onCopyAnalysis = { text ->
                            val cm = context.getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Gemini Security Analysis", text))
                            Toast.makeText(context, "Analysis copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        onShareAnalysis = { text ->
                            runCatching {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share AI Analysis"))
                            }
                        },
                        onReanalyze = {
                            if (exportTarget != null) {
                                viewModel.reanalyzeReportWithAi(exportTarget, exportLabel)
                            }
                        },
                        onDismiss = { viewModel.clearAiAnalysis() }
                    )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Ergebnis-Notification entfernen, sobald der Nutzer in der App ist
        ScanNotifications.cancelResult(this)
    }

    /**
     * Die Zwischenablage erst lesen, wenn das Fenster den Fokus hat. In onResume ist er
     * noch nicht da, und Android verweigert den Zugriff dann wortlos ("application is not
     * in focus") – der Vorschlag aus der Zwischenablage blieb deshalb manchmal aus.
     */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) checkClipboardForUrl()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_PROCESS_TEXT -> {
                val raw = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()?.trim()
                if (!raw.isNullOrEmpty()) {
                    val detected = ScanTargetClassifier.detectExternalTarget(raw)?.normalized ?: raw
                    processTextTarget = detected
                    processTextNonce++
                }
            }
            Intent.ACTION_SEND -> {
                val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                if (streamUri != null) {
                    viewModel.scanUri(streamUri)
                    shareNonce++
                    return
                }

                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
                val detected = ScanTargetClassifier.detectExternalTarget(sharedText)
                if (detected != null) {
                    viewModel.scanTarget(detected.normalized)
                    shareNonce++
                }
            }
        }
    }

    private fun checkClipboardForUrl() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        if (clipboard.hasPrimaryClip()) {
            val clipData = clipboard.primaryClip
            if (clipData != null && clipData.itemCount > 0) {
                val text = clipData.getItemAt(0).text?.toString()
                val detected = ScanTargetClassifier.detectExternalTarget(text)
                if (detected != null) {
                    viewModel.updateClipboardUrl(detected.normalized)
                    return
                }
            }
        }
        viewModel.updateClipboardUrl(null)
    }
}

/** Top-Level-Ziele für den animierten Bildschirmwechsel. `order` dient als Übergangs-Key. */
private sealed interface TopScreen {
    val order: Int

    data object Intro : TopScreen {
        override val order = 0
    }

    data object Dashboard : TopScreen {
        override val order = 1
    }

    data class Results(
        val report: FileReportResponse,
        val label: String,
        val initialSubPageName: String? = null,
        val stackDepth: Int = 1
    ) : TopScreen {
        override val order = 2
    }
}