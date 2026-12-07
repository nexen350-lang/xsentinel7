// ui/dashboard/DashboardScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.quantum_prof.vtscansuite.data.model.AppScanOutcome
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.data.repository.ApiBudgetRepository
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.scan.BulkCheckState
import com.quantum_prof.vtscansuite.scan.StopReason
import com.quantum_prof.vtscansuite.ui.components.ExpressiveProgressBar
import com.quantum_prof.vtscansuite.ui.components.FlatButton
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
import com.quantum_prof.vtscansuite.ui.components.FrostedGlassHighFillBrush
import com.quantum_prof.vtscansuite.ui.components.FrostedGlassOpaqueFillBrush
import com.quantum_prof.vtscansuite.ui.components.Pill
import com.quantum_prof.vtscansuite.ui.components.frostedGlass
import com.quantum_prof.vtscansuite.ui.components.frostedTintedGlass
import com.quantum_prof.vtscansuite.ui.dashboard.components.ClipboardBanner
import com.quantum_prof.vtscansuite.ui.theme.AmoledBlack
import com.quantum_prof.vtscansuite.ui.theme.AmoledChevron
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurface
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurfaceHigh
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.AppleGreen
import com.quantum_prof.vtscansuite.ui.theme.AppleOrange
import com.quantum_prof.vtscansuite.ui.theme.AppleRed
import com.quantum_prof.vtscansuite.ui.theme.GlassBorderSubtle
import com.quantum_prof.vtscansuite.ui.theme.TintBlue
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.TintOrange
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.theme.subPageTransition
import com.quantum_prof.vtscansuite.ui.theme.tabCrossfade
import com.quantum_prof.vtscansuite.ui.util.VT_API_KEY_URL
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import com.quantum_prof.vtscansuite.ui.util.openUrl
import com.quantum_prof.vtscansuite.ui.util.pressScaleState
import com.quantum_prof.vtscansuite.ui.util.scaleOnPress
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class DashboardSubScreen {
    Home,
    UrlScan,
    CustomFileScan,
    InstalledApps,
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
    onOpenCachedMatch: () -> Unit = {},
    onRescanCachedMatch: () -> Unit = {},
    onCancelCachedMatch: () -> Unit = {},
    onFindSavedForUri: suspend (Uri) -> SavedScan? = { null },
    onFindSavedForUrl: (String, List<SavedScan>) -> SavedScan? = { _, _ -> null }
) {
    var currentScreen by remember { mutableStateOf(DashboardSubScreen.Home) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = currentScreen != DashboardSubScreen.Home) {
        currentScreen = DashboardSubScreen.Home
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
                            IconButton(onClick = { currentScreen = DashboardSubScreen.Home }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                        onScanClipboard = { url -> onManualScan(url) },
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
                        onSaveGeminiApiKey = onSaveGeminiApiKey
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
                icon = Icons.Default.Shield,
                selected = currentScreen == DashboardSubScreen.Home,
                onClick = { onSelect(DashboardSubScreen.Home) }
            )
            NavCapsuleTab(
                label = "History",
                icon = Icons.Default.History,
                selected = currentScreen == DashboardSubScreen.SavedScans,
                onClick = { onSelect(DashboardSubScreen.SavedScans) }
            )
            NavCapsuleTab(
                label = "Settings",
                icon = Icons.Default.Settings,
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
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(TintBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = AppleBlue,
                        modifier = Modifier.size(34.dp)
                    )
                }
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
    onScanClipboard: (String) -> Unit,
    onNavigateTo: (DashboardSubScreen) -> Unit
) {
    val scrollState = rememberScrollState()
    val quotaFraction = (requestsUsedToday.toFloat() / ApiBudgetRepository.DAILY_LIMIT.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Hero: centered green shield-check in dark green circle, "Ready to scan", no helper text, thin requests bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(if (apiKeySaved) TintGreen else TintRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (apiKeySaved) Icons.Default.VerifiedUser else Icons.Default.Key,
                    contentDescription = null,
                    tint = if (apiKeySaved) AppleGreen else AppleRed,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = if (apiKeySaved) "Ready to scan" else "API key required",
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = AmoledTextPrimary,
                textAlign = TextAlign.Center
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Requests today",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary
                    )
                    Text(
                        text = "$requestsUsedToday / ${ApiBudgetRepository.DAILY_LIMIT}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AmoledTextPrimary
                    )
                }
                ExpressiveProgressBar(
                    progress = quotaFraction,
                    color = AppleBlue,
                    trackColor = AmoledSurface,
                    height = 4.dp
                )
            }
        }

        ClipboardBanner(
            visible = !clipboardUrl.isNullOrBlank() && apiKeySaved,
            url = clipboardUrl ?: "",
            onScanClick = { onScanClipboard(clipboardUrl ?: "") }
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Scan methods",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = AmoledTextSecondary,
                modifier = Modifier.padding(start = 4.dp)
            )

            // Row 1: Scan a link & Check a file side by side
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScanMethodGridCard(
                    title = "Scan link / IOC",
                    subtitle = "URLs, domains, IPs & hashes",
                    icon = Icons.Default.Link,
                    iconTint = AppleBlue,
                    iconTileColor = TintBlue,
                    onClick = { onNavigateTo(DashboardSubScreen.UrlScan) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                ScanMethodGridCard(
                    title = "Check a file",
                    subtitle = "Docs, images or APKs",
                    icon = Icons.Default.Description,
                    iconTint = AppleGreen,
                    iconTileColor = TintGreen,
                    onClick = { onNavigateTo(DashboardSubScreen.CustomFileScan) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            // Row 2: Installed apps full width with chevron
            ScanMethodWideCard(
                title = "Installed apps",
                subtitle = "Security check for your apps",
                icon = Icons.Default.Android,
                iconTint = AppleOrange,
                iconTileColor = TintOrange,
                onClick = { onNavigateTo(DashboardSubScreen.InstalledApps) }
            )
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
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(VetoShapes.IconTile)
                    .background(iconTileColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Medium,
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

@Composable
private fun ScanMethodWideCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconTileColor: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScaleState(interaction, scaleDown = 0.97f)

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .scaleOnPress(scale)
            .frostedGlass(shape = VetoShapes.Card),
        shape = VetoShapes.Card,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        interactionSource = interaction
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(VetoShapes.IconTile)
                    .background(iconTileColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.titleMedium,
                    color = AmoledTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = AmoledChevron,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

