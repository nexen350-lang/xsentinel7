// ui/dashboard/DashboardScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.data.remote.GeminiModelInfo
import com.quantum_prof.vtscansuite.data.remote.GeminiReportAnalyzer
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.ui.components.AppleCircleIconBadge
import com.quantum_prof.vtscansuite.ui.components.AppleIcons
import com.quantum_prof.vtscansuite.ui.components.ExpressiveProgressBar
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
import com.quantum_prof.vtscansuite.ui.components.FrostedGlassHighFillBrush
import com.quantum_prof.vtscansuite.ui.components.FrostedGlassOpaqueFillBrush
import com.quantum_prof.vtscansuite.ui.components.frostedGlass
import com.quantum_prof.vtscansuite.ui.dashboard.components.ClipboardBanner
import com.quantum_prof.vtscansuite.ui.theme.AmoledBlack
import com.quantum_prof.vtscansuite.ui.theme.AmoledChevron
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurface
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.AppleGreen
import com.quantum_prof.vtscansuite.ui.theme.AppleOrange
import com.quantum_prof.vtscansuite.ui.theme.ApplePurple
import com.quantum_prof.vtscansuite.ui.theme.AppleRed
import com.quantum_prof.vtscansuite.ui.theme.GlassBorderSubtle
import com.quantum_prof.vtscansuite.ui.theme.TintBlue
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.TintOrange
import com.quantum_prof.vtscansuite.ui.theme.TintPurple
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.theme.subPageTransition
import com.quantum_prof.vtscansuite.ui.theme.tabCrossfade
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import com.quantum_prof.vtscansuite.ui.util.pressScaleState
import com.quantum_prof.vtscansuite.ui.util.scaleOnPress
import kotlinx.coroutines.delay
import java.util.Locale

enum class DashboardSubScreen {
    Home,
    UrlScan,
    CustomFileScan,
    InstalledApps,
    OfflineTools,
    WebsiteTrustCheck,
    SavedScans,
    Settings
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardState,
    appList: AppListState,
    clipboardUrl: String?,
    apiKeySaved: Boolean,
    savedScans: List<SavedScan>,
    onAppSelected: (InstalledApp) -> Unit,
    onManualScan: (String) -> Unit,
    onCustomFileSelected: (Uri) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onOpenSavedScan: (SavedScan) -> Unit,
    onDeleteSavedScan: (SavedScan) -> Unit,
    onClearSavedScans: () -> Unit = {},
    onRescanSavedScan: (SavedScan) -> Unit = {},
    onNavigateToResults: (FileReportResponse, String) -> Unit,
    onDismissError: () -> Unit,
    showHelp: Boolean,
    onSetShowHelp: (Boolean) -> Unit,
    onConfirmUpload: () -> Unit = {},
    onDeclineUpload: () -> Unit = {},
    askBeforeUpload: Boolean = true,
    onSetAskBeforeUpload: (Boolean) -> Unit = {},
    hideWebApks: Boolean = true,
    onSetHideWebApks: (Boolean) -> Unit = {},
    webApkCount: Int = 0,
    peekIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap? = { null },
    appRecords: Map<String, AppScanRecord> = emptyMap(),
    bulkCheck: BulkCheckState = BulkCheckState.Idle,
    requestsUsedToday: Int = 0,
    showSystemApps: Boolean = false,
    onSetShowSystemApps: (Boolean) -> Unit = {},
    onCheckAllHashes: () -> Unit = {},
    onCancelBulkCheck: () -> Unit = {},
    onAcknowledgeBulkCheck: () -> Unit = {},
    onRefreshApps: () -> Unit = {},
    aiPrompt: String = "",
    onSetAiPrompt: (String) -> Unit = {},
    onResetAiPrompt: () -> Unit = {},
    geminiApiKeySaved: Boolean = false,
    onSaveGeminiApiKey: (String) -> Unit = {},
    selectedGeminiModel: String = GeminiReportAnalyzer.DEFAULT_MODEL,
    availableGeminiModels: List<GeminiModelInfo> = GeminiReportAnalyzer.DEFAULT_MODELS,
    geminiModelsLoading: Boolean = false,
    geminiTestState: GeminiTestState = GeminiTestState.Idle,
    onSelectGeminiModel: (String) -> Unit = {},
    onRefreshGeminiModels: (String?) -> Unit = {},
    onTestGeminiApi: (String?) -> Unit = {},
    onOpenCachedMatch: () -> Unit = {},
    onRescanCachedMatch: () -> Unit = {},
    onCancelCachedMatch: () -> Unit = {},
    onFindSavedForUri: suspend (Uri) -> SavedScan? = { null },
    onFindSavedForUrl: (String, List<SavedScan>) -> SavedScan? = { _, _ -> null },
    onDismissClipboard: () -> Unit = {},
    onSubScreenChanged: (DashboardSubScreen) -> Unit = {}
) {
    var currentScreen by rememberSaveable { mutableStateOf(DashboardSubScreen.Home) }
    var activeOfflineTool by rememberSaveable { mutableStateOf(OfflineTool.Hub) }
    LaunchedEffect(currentScreen) {
        onSubScreenChanged(currentScreen)
        if (currentScreen != DashboardSubScreen.OfflineTools) {
            activeOfflineTool = OfflineTool.Hub
        }
    }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    val navigateBack: () -> Unit = {
        if (currentScreen == DashboardSubScreen.OfflineTools && activeOfflineTool != OfflineTool.Hub) {
            activeOfflineTool = OfflineTool.Hub
        } else {
            currentScreen = DashboardSubScreen.Home
        }
    }

    BackHandler(enabled = currentScreen != DashboardSubScreen.Home) {
        navigateBack()
    }

    var bulkActionExpanded by remember { mutableStateOf(false) }
    var showRunWarning by remember { mutableStateOf(false) }
    LaunchedEffect(bulkActionExpanded) {
        if (bulkActionExpanded) {
            delay(12_000)
            bulkActionExpanded = false
        }
    }
    LaunchedEffect(currentScreen) {
        if (currentScreen != DashboardSubScreen.InstalledApps) bulkActionExpanded = false
    }

    val pendingAppCount = remember(appList, appRecords) {
        appList.appsOrEmpty.count { app ->
            !app.isSystem &&
                appRecords[app.packageName]?.matches(app.versionCode, app.apkSize) != true
        }
    }

    var backgrounded by remember { mutableStateOf(false) }
    LaunchedEffect((state as? DashboardState.Loading)?.startedAt) {
        if (state is DashboardState.Loading) backgrounded = false
    }

    LaunchedEffect(state) {
        if (state is DashboardState.Success) {
            onNavigateToResults(state.report, state.label)
        }
    }

    val isTopTab = currentScreen == DashboardSubScreen.Home ||
        currentScreen == DashboardSubScreen.SavedScans ||
        currentScreen == DashboardSubScreen.Settings

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
    ) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = AmoledBlack,
            topBar = {
                TopAppBar(
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AmoledBlack,
                        scrolledContainerColor = AmoledBlack,
                        titleContentColor = AmoledTextPrimary,
                        navigationIconContentColor = AmoledTextPrimary,
                        actionIconContentColor = AmoledTextPrimary
                    ),
                    title = {
                        Text(
                            text = when (currentScreen) {
                                DashboardSubScreen.Home -> "Sentinel"
                                DashboardSubScreen.UrlScan -> "Link Scanner"
                                DashboardSubScreen.CustomFileScan -> "File Scanner"
                                DashboardSubScreen.InstalledApps -> "App Scanner"
                                DashboardSubScreen.OfflineTools -> activeOfflineTool.title
                                DashboardSubScreen.WebsiteTrustCheck -> "Website Trust Check"
                                DashboardSubScreen.SavedScans -> "History"
                                DashboardSubScreen.Settings -> "Settings"
                            },
                            fontSize = if (isTopTab) 26.sp else 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = AmoledTextPrimary
                        )
                    },
                    navigationIcon = {
                        if (!isTopTab) {
                            IconButton(
                                onClick = navigateBack,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .frostedGlass(
                                        shape = CircleShape,
                                        fillBrush = FrostedGlassHighFillBrush,
                                        borderWidth = 0.6.dp
                                    )
                            ) {
                                Icon(
                                    AppleIcons.BackChevron,
                                    contentDescription = "Back",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentScreen == DashboardSubScreen.SavedScans && savedScans.isNotEmpty()) {
                            TextButton(onClick = { showClearHistoryConfirm = true }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    tint = AppleRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Clear",
                                    color = AppleRed,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp
                                )
                            }
                        }
                        if (currentScreen == DashboardSubScreen.InstalledApps) {
                            BulkRunAction(
                                expanded = bulkActionExpanded,
                                onClick = {
                                    if (bulkActionExpanded) {
                                        bulkActionExpanded = false
                                        showRunWarning = true
                                    } else {
                                        bulkActionExpanded = true
                                    }
                                }
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    val initialTop = initialState == DashboardSubScreen.Home ||
                        initialState == DashboardSubScreen.SavedScans ||
                        initialState == DashboardSubScreen.Settings
                    val targetTop = targetState == DashboardSubScreen.Home ||
                        targetState == DashboardSubScreen.SavedScans ||
                        targetState == DashboardSubScreen.Settings
                    if (initialTop && targetTop) {
                        tabCrossfade()
                    } else {
                        subPageTransition(forward = targetState != DashboardSubScreen.Home)
                    }
                },
                label = "subScreenNav",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) { screen ->
                when (screen) {
                    DashboardSubScreen.Home -> HomeScreen(
                        apiKeySaved = apiKeySaved,
                        clipboardUrl = clipboardUrl,
                        requestsUsedToday = requestsUsedToday,
                        recentScans = savedScans.take(2),
                        onOpenRecentScan = { onOpenSavedScan(it) },
                        onScanClipboard = { url -> onManualScan(url) },
                        onDismissClipboard = onDismissClipboard,
                        onNavigateTo = { target -> currentScreen = target }
                    )
                    DashboardSubScreen.UrlScan -> UrlScanScreen(
                        apiKeySaved = apiKeySaved,
                        clipboardUrl = clipboardUrl,
                        savedScans = savedScans,
                        onFindSavedForUrl = onFindSavedForUrl,
                        onOpenSavedScan = { onOpenSavedScan(it) },
                        onScan = { onManualScan(it) }
                    )
                    DashboardSubScreen.CustomFileScan -> CustomFileScanScreen(
                        apiKeySaved = apiKeySaved,
                        onFindSavedForUri = onFindSavedForUri,
                        onOpenSavedScan = { onOpenSavedScan(it) },
                        onFileSelected = { onCustomFileSelected(it) }
                    )
                    DashboardSubScreen.InstalledApps -> InstalledAppsScreen(
                        appList = appList,
                        apiKeySaved = apiKeySaved,
                        onAppSelected = { onAppSelected(it) },
                        peekIcon = peekIcon,
                        loadIcon = loadIcon,
                        records = appRecords,
                        bulkCheck = bulkCheck,
                        requestsUsedToday = requestsUsedToday,
                        showSystemApps = showSystemApps,
                        onSetShowSystemApps = onSetShowSystemApps,
                        onRequestBulkRun = { showRunWarning = true },
                        onCancelBulkCheck = onCancelBulkCheck,
                        onAcknowledgeBulkCheck = onAcknowledgeBulkCheck,
                        onRefreshApps = onRefreshApps
                    )
                    DashboardSubScreen.OfflineTools -> OfflineToolsScreen(
                        appList = appList,
                        peekIcon = peekIcon,
                        loadIcon = loadIcon,
                        activeTool = activeOfflineTool,
                        onSelectTool = { activeOfflineTool = it }
                    )
                    DashboardSubScreen.WebsiteTrustCheck -> WebsiteTrustCheckScreen(
                        onScanWithVirusTotal = { onManualScan(it) }
                    )
                    DashboardSubScreen.SavedScans -> SavedScansScreen(
                        savedScans = savedScans,
                        apiKeySaved = apiKeySaved,
                        onOpenSavedScan = { onOpenSavedScan(it) },
                        onRescanSavedScan = { onRescanSavedScan(it) },
                        onDeleteSavedScan = { onDeleteSavedScan(it) }
                    )
                    DashboardSubScreen.Settings -> SettingsScreen(
                        apiKeySaved = apiKeySaved,
                        onSaveApiKey = { onSaveApiKey(it) },
                        showHelp = showHelp,
                        onSetShowHelp = onSetShowHelp,
                        askBeforeUpload = askBeforeUpload,
                        onSetAskBeforeUpload = onSetAskBeforeUpload,
                        hideWebApks = hideWebApks,
                        onSetHideWebApks = onSetHideWebApks,
                        webApkCount = webApkCount,
                        aiPrompt = aiPrompt,
                        onSetAiPrompt = onSetAiPrompt,
                        onResetAiPrompt = onResetAiPrompt,
                        geminiApiKeySaved = geminiApiKeySaved,
                        onSaveGeminiApiKey = onSaveGeminiApiKey,
                        selectedGeminiModel = selectedGeminiModel,
                        availableGeminiModels = availableGeminiModels,
                        geminiModelsLoading = geminiModelsLoading,
                        geminiTestState = geminiTestState,
                        onSelectGeminiModel = onSelectGeminiModel,
                        onRefreshGeminiModels = onRefreshGeminiModels,
                        onTestGeminiApi = onTestGeminiApi
                    )
                }
            }
        }

        // Centered floating capsule bottom navigation (Home, History, Settings only)
        if (isTopTab) {
            FloatingBottomNavBar(
                currentScreen = currentScreen,
                onSelect = { currentScreen = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            )
        }

        // Clear history confirmation dialog
        if (showClearHistoryConfirm) {
            AlertDialog(
                onDismissRequest = { showClearHistoryConfirm = false },
                containerColor = AmoledSurface,
                titleContentColor = AmoledTextPrimary,
                textContentColor = AmoledTextSecondary,
                icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = AppleRed) },
                title = { Text("Clear scan history?", fontWeight = FontWeight.Medium) },
                text = {
                    Text(
                        "This will remove all ${savedScans.size} saved reports from history. " +
                            "Re-scanning those files or links afterward will query VirusTotal again."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showClearHistoryConfirm = false
                            onClearSavedScans()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppleRed,
                            contentColor = AmoledTextPrimary
                        ),
                        shape = VetoShapes.Button
                    ) {
                        Text("Clear all", fontWeight = FontWeight.Medium)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearHistoryConfirm = false }) {
                        Text("Cancel", color = AmoledTextSecondary)
                    }
                },
                shape = VetoShapes.HeroCard
            )
        }

        // 1. FULL SCREEN LOADING OVERLAY
        AnimatedVisibility(
            visible = state is DashboardState.Loading && !backgrounded,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f)
        ) {
            ScanningOverlay(
                loading = state as? DashboardState.Loading,
                onRunInBackground = { backgrounded = true }
            )
        }

        if (showRunWarning) {
            val estimateMinutes = ((pendingAppCount * ApiBudgetRepository.MIN_INTERVAL_MS) / 60_000L).toInt()
            BulkRunWarningDialog(
                pendingApps = pendingAppCount,
                estimateMinutes = estimateMinutes,
                remainingRequests = ApiBudgetRepository.remaining(requestsUsedToday),
                apiKeySaved = apiKeySaved,
                onConfirm = {
                    showRunWarning = false
                    onCheckAllHashes()
                },
                onDismiss = { showRunWarning = false }
            )
        }

        if (state is DashboardState.UploadConsent) {
            val sizeText = formatFileSize(state.sizeBytes)
            AlertDialog(
                onDismissRequest = onDeclineUpload,
                containerColor = AmoledSurface,
                titleContentColor = AmoledTextPrimary,
                textContentColor = AmoledTextSecondary,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = AppleOrange
                    )
                },
                title = {
                    Text("Not on VirusTotal yet", fontWeight = FontWeight.Medium)
                },
                text = {
                    Text(
                        text = buildString {
                            append("VirusTotal has no report for “${state.label}” ($sizeText), so analyzing it means uploading the whole file.\n\n")
                            if (state.isInstalledApp) {
                                append("This APK belongs to its developer, not to you. ")
                            }
                            append(
                                "Uploaded files are shared with VirusTotal's security partners " +
                                    "and cannot be withdrawn. Only upload what you are entitled to share."
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmUpload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppleBlue,
                            contentColor = AmoledTextPrimary
                        ),
                        shape = VetoShapes.Button
                    ) { Text("Upload and scan", fontWeight = FontWeight.Medium) }
                },
                dismissButton = {
                    TextButton(onClick = onDeclineUpload) {
                        Text("Don't upload", color = AmoledTextSecondary)
                    }
                },
                shape = VetoShapes.HeroCard
            )
        }

        if (state is DashboardState.CachedMatch) {
            CachedMatchDialog(
                saved = state.saved,
                displayLabel = state.label,
                apiKeySaved = apiKeySaved,
                onOpenSaved = onOpenCachedMatch,
                onRescanLive = onRescanCachedMatch,
                onCancel = onCancelCachedMatch
            )
        }

        if (state is DashboardState.Error) {
            val isRateLimit = state.isRateLimit
            AlertDialog(
                onDismissRequest = onDismissError,
                containerColor = AmoledSurface,
                titleContentColor = AmoledTextPrimary,
                textContentColor = AmoledTextSecondary,
                confirmButton = {
                    Button(
                        onClick = onDismissError,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppleBlue,
                            contentColor = AmoledTextPrimary
                        ),
                        shape = VetoShapes.Button
                    ) {
                        Text(if (isRateLimit) "OK, I'll wait" else "Got it", fontWeight = FontWeight.Medium)
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (isRateLimit) Icons.Default.HourglassTop else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isRateLimit) AppleOrange else AppleRed
                    )
                },
                title = {
                    Text(
                        if (isRateLimit) "Rate limit reached" else "Scan failed",
                        fontWeight = FontWeight.Medium
                    )
                },
                text = {
                    Text(state.errorMsg, style = MaterialTheme.typography.bodyMedium)
                },
                shape = VetoShapes.HeroCard
            )
        }
    }
}

// ====================================================================================
// FLOATING CAPSULE NAVIGATION BAR (Scan / History / Settings)
// ====================================================================================
@Composable
private fun FloatingBottomNavBar(
    currentScreen: DashboardSubScreen,
    onSelect: (DashboardSubScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(70.dp)
            .frostedGlass(
                shape = RoundedCornerShape(50),
                fillBrush = FrostedGlassOpaqueFillBrush
            ),
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NavCapsuleTab(
                label = "Scan",
                icon = AppleIcons.ShieldCheck,
                selected = currentScreen == DashboardSubScreen.Home,
                onClick = { onSelect(DashboardSubScreen.Home) }
            )
            NavCapsuleTab(
                label = "History",
                icon = AppleIcons.HistoryClock,
                selected = currentScreen == DashboardSubScreen.SavedScans,
                onClick = { onSelect(DashboardSubScreen.SavedScans) }
            )
            NavCapsuleTab(
                label = "Settings",
                icon = AppleIcons.Sliders,
                selected = currentScreen == DashboardSubScreen.Settings,
                onClick = { onSelect(DashboardSubScreen.Settings) }
            )
        }
    }
}

@Composable
private fun NavCapsuleTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScaleState(interaction, scaleDown = 0.95f)
    val tint = if (selected) AppleBlue else AmoledTextSecondary
    val tabShape = RoundedCornerShape(50)

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .scaleOnPress(scale)
            .clip(tabShape)
            .then(
                if (selected) {
                    Modifier
                        .background(FrostedGlassHighFillBrush, tabShape)
                        .border(0.6.dp, GlassBorderSubtle, tabShape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = if (selected) 20.dp else 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            if (selected) {
                Text(
                    text = label,
                    color = AppleBlue,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

// ====================================================================================
// SCANNING OVERLAY
// ====================================================================================
@Composable
private fun ScanningOverlay(
    loading: DashboardState.Loading?,
    onRunInBackground: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .padding(28.dp)
                .fillMaxWidth()
                .frostedGlass(
                    shape = VetoShapes.HeroCard,
                    fillBrush = FrostedGlassOpaqueFillBrush
                ),
            shape = VetoShapes.HeroCard,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                AppleCircleIconBadge(
                    icon = AppleIcons.ShieldCheck,
                    iconTint = AppleBlue,
                    containerColor = TintBlue,
                    size = 72.dp,
                    iconSize = 34.dp
                )
                Text(
                    text = loading?.message ?: "Working…",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = AmoledTextPrimary
                )

                var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(loading?.startedAt) {
                    while (true) {
                        nowMs = System.currentTimeMillis()
                        delay(1000)
                    }
                }
                val startedAt = loading?.startedAt?.takeIf { it > 0 } ?: nowMs
                val elapsedSec = ((nowMs - startedAt) / 1000).coerceAtLeast(0)
                val mmss = String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60)

                ExpressiveProgressBar(progress = loading?.progress, height = 4.dp)

                Text(
                    text = loading?.progress?.let { "$mmss · ${(it * 100).toInt()}% uploaded" }
                        ?: "$mmss · ${estimateText(loading?.phase, elapsedSec)}",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AmoledTextPrimary
                )
                Text(
                    text = "VirusTotal scans can take a while for new files. You can close the app — we'll send a notification when the results are ready.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary
                )

                FlatOutlinedButton(
                    text = "Run in background",
                    icon = Icons.Default.Notifications,
                    onClick = onRunInBackground,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun estimateText(phase: ScanPhase?, elapsedSec: Long): String = when (phase) {
    ScanPhase.UPLOADING -> "uploading…"
    ScanPhase.SUBMITTING -> "submitting URL…"
    ScanPhase.ANALYZING ->
        if (elapsedSec < 120) "estimated wait: up to ~2 min"
        else "still analyzing — large or brand-new files can take several minutes"
    ScanPhase.FETCHING -> "almost done…"
    else -> "checking database…"
}

// ====================================================================================
// SUB-SCREEN 1: HOME
// ====================================================================================
@Composable
fun HomeScreen(
    apiKeySaved: Boolean,
    clipboardUrl: String?,
    requestsUsedToday: Int = 0,
    recentScans: List<SavedScan> = emptyList(),
    onOpenRecentScan: (SavedScan) -> Unit = {},
    onScanClipboard: (String) -> Unit,
    onDismissClipboard: () -> Unit = {},
    onNavigateTo: (DashboardSubScreen) -> Unit
) {
    val scrollState = rememberScrollState()
    val quotaFraction = (requestsUsedToday.toFloat() / ApiBudgetRepository.DAILY_LIMIT.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Native iOS rounded status card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.HeroCard)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AppleCircleIconBadge(
                    icon = if (apiKeySaved) AppleIcons.ShieldCheck else AppleIcons.Key,
                    iconTint = if (apiKeySaved) AppleGreen else AppleRed,
                    containerColor = if (apiKeySaved) TintGreen else TintRed,
                    size = 52.dp,
                    iconSize = 26.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (apiKeySaved) "Ready to scan" else "API key required",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AmoledTextPrimary
                    )
                    Text(
                        text = "$requestsUsedToday of ${ApiBudgetRepository.DAILY_LIMIT} daily requests used",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary
                    )
                }
            }
            ExpressiveProgressBar(
                progress = quotaFraction,
                color = AppleBlue,
                trackColor = Color.White.copy(alpha = 0.08f),
                height = 5.dp
            )
        }

        ClipboardBanner(
            visible = !clipboardUrl.isNullOrBlank() && apiKeySaved,
            url = clipboardUrl ?: "",
            onScanClick = { onScanClipboard(clipboardUrl ?: "") },
            onDismiss = onDismissClipboard
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "QUICK SCAN",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp,
                color = AmoledTextSecondary,
                modifier = Modifier.padding(start = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScanMethodGridCard(
                    title = "Scan link",
                    subtitle = "URLs, domains & IPs",
                    icon = AppleIcons.Link,
                    iconTint = AppleBlue,
                    iconTileColor = TintBlue,
                    onClick = { onNavigateTo(DashboardSubScreen.UrlScan) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                ScanMethodGridCard(
                    title = "Check file",
                    subtitle = "Docs, images & APKs",
                    icon = AppleIcons.Document,
                    iconTint = AppleGreen,
                    iconTileColor = TintGreen,
                    onClick = { onNavigateTo(DashboardSubScreen.CustomFileScan) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScanMethodGridCard(
                    title = "Installed apps",
                    subtitle = "Scan device apps",
                    icon = AppleIcons.AppsGrid,
                    iconTint = AppleOrange,
                    iconTileColor = TintOrange,
                    onClick = { onNavigateTo(DashboardSubScreen.InstalledApps) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                ScanMethodGridCard(
                    title = "Offline tools",
                    subtitle = "No API used",
                    icon = AppleIcons.WifiSlash,
                    iconTint = ApplePurple,
                    iconTileColor = TintPurple,
                    onClick = { onNavigateTo(DashboardSubScreen.OfflineTools) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            Card(
                onClick = { onNavigateTo(DashboardSubScreen.WebsiteTrustCheck) },
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card),
                shape = VetoShapes.Card,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppleCircleIconBadge(
                        icon = AppleIcons.Globe,
                        iconTint = Color(0xFF64D2FF),
                        containerColor = Color(0xFF0A2C38),
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Website Trust Check",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = AmoledTextPrimary
                        )
                        Text(
                            text = "Domain age, DNS, SSL, redirects & NextDNS advice · No API key",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmoledTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = AppleIcons.ChevronRight,
                        contentDescription = null,
                        tint = AmoledChevron,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (recentScans.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "RECENT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp,
                    color = AmoledTextSecondary,
                    modifier = Modifier.padding(start = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(shape = VetoShapes.Card)
                ) {
                    recentScans.forEachIndexed { idx, scan ->
                        val stats = scan.report.data.attributes.lastAnalysisStats
                        val flagged = stats.malicious + stats.suspicious
                        val statusColor = when {
                            stats.malicious > 0 -> AppleRed
                            stats.suspicious > 0 -> AppleOrange
                            stats.total > 0 -> AppleGreen
                            else -> AmoledTextSecondary
                        }
                        val statusBg = when {
                            stats.malicious > 0 -> TintRed
                            stats.suspicious > 0 -> TintOrange
                            stats.total > 0 -> TintGreen
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenRecentScan(scan) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppleCircleIconBadge(
                                icon = if (scan.isUrl) AppleIcons.Globe else AppleIcons.ShieldCheck,
                                iconTint = statusColor,
                                containerColor = statusBg,
                                size = 34.dp,
                                iconSize = 18.dp
                            )
                            Text(
                                text = scan.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = AmoledTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$flagged/${stats.total}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = statusColor
                            )
                            Icon(
                                imageVector = AppleIcons.ChevronRight,
                                contentDescription = null,
                                tint = AmoledChevron,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (idx < recentScans.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 62.dp)
                                    .height(0.5.dp)
                                    .background(Color.White.copy(alpha = 0.08f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanMethodGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconTileColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScaleState(interaction, scaleDown = 0.96f)

    Card(
        onClick = onClick,
        modifier = modifier
            .scaleOnPress(scale)
            .frostedGlass(shape = VetoShapes.Card),
        shape = VetoShapes.Card,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        interactionSource = interaction
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AppleCircleIconBadge(
                icon = icon,
                iconTint = iconTint,
                containerColor = iconTileColor,
                size = 44.dp,
                iconSize = 22.dp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium,
                    color = AmoledTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

