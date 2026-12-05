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
                        onResetAiPrompt = onResetAiPrompt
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
                    title = "Scan a link",
                    subtitle = "Web addresses & URLs",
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

// ====================================================================================
// SUB-SCREEN 2: URL SCAN
// ====================================================================================
@Composable
fun UrlScanScreen(
    apiKeySaved: Boolean,
    clipboardUrl: String?,
    savedScans: List<SavedScan> = emptyList(),
    onFindSavedForUrl: (String, List<SavedScan>) -> SavedScan? = { _, _ -> null },
    onOpenSavedScan: (SavedScan) -> Unit = {},
    onScan: (String) -> Unit
) {
    var urlText by remember { mutableStateOf("") }
    val matchedSaved = remember(urlText, savedScans) {
        onFindSavedForUrl(urlText, savedScans)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            "Scan suspicious web addresses",
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Medium,
            color = AmoledTextPrimary
        )
        Text(
            "Enter any web address. VirusTotal checks it against 90+ URL/domain blocklists and security engines, then returns a full verdict.",
            style = MaterialTheme.typography.bodyMedium,
            color = AmoledTextSecondary
        )

        OutlinedTextField(
            value = urlText,
            onValueChange = { urlText = it },
            label = { Text("Enter a URL (e.g. google.com)") },
            placeholder = { Text("https://example.com/suspicious-file") },
            modifier = Modifier.fillMaxWidth(),
            shape = VetoShapes.Input,
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AmoledSurface,
                unfocusedContainerColor = AmoledSurface,
                focusedBorderColor = AppleBlue,
                unfocusedBorderColor = AmoledDivider,
                focusedTextColor = AmoledTextPrimary,
                unfocusedTextColor = AmoledTextPrimary
            ),
            trailingIcon = {
                if (urlText.isNotEmpty()) {
                    IconButton(onClick = { urlText = "" }) {
                        Icon(Icons.Default.Clear, "Clear", tint = AmoledTextSecondary)
                    }
                }
            }
        )

        if (!clipboardUrl.isNullOrBlank()) {
            val clipInteraction = remember { MutableInteractionSource() }
            val clipScale = pressScaleState(clipInteraction)
            Card(
                onClick = { urlText = clipboardUrl },
                modifier = Modifier
                    .fillMaxWidth()
                    .scaleOnPress(clipScale)
                    .frostedGlass(shape = VetoShapes.Card),
                shape = VetoShapes.Card,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                interactionSource = clipInteraction
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(VetoShapes.IconTile)
                            .background(TintBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = AppleBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Paste from clipboard",
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.labelMedium,
                            color = AppleBlue
                        )
                        Text(
                            clipboardUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = AmoledTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (matchedSaved != null) {
            SavedMatchBanner(
                saved = matchedSaved,
                onOpen = { onOpenSavedScan(matchedSaved) }
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        FlatButton(
            text = "Analyze link",
            icon = Icons.AutoMirrored.Filled.Send,
            enabled = urlText.isNotBlank() && (apiKeySaved || matchedSaved != null),
            onClick = { onScan(urlText) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ====================================================================================
// SUB-SCREEN 3: CUSTOM FILE SCAN
// ====================================================================================
@Composable
fun CustomFileScanScreen(
    apiKeySaved: Boolean,
    onFindSavedForUri: suspend (Uri) -> SavedScan? = { null },
    onOpenSavedScan: (SavedScan) -> Unit = {},
    onFileSelected: (Uri) -> Unit
) {
    val context = LocalContext.current
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }
    var matchedSaved by remember { mutableStateOf<SavedScan?>(null) }

    LaunchedEffect(selectedFileUri) {
        val uri = selectedFileUri
        matchedSaved = if (uri != null) onFindSavedForUri(uri) else null
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedFileUri = uri
            selectedFileName = getFileName(context, uri) ?: "Selected file"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            "Check a local file",
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Medium,
            color = AmoledTextPrimary
        )
        Text(
            "Pick a document, image, PDF or APK. The file is hashed first; if a report already exists it loads instantly, otherwise it's uploaded and analyzed live.",
            style = MaterialTheme.typography.bodyMedium,
            color = AmoledTextSecondary
        )

        val pickerInteraction = remember { MutableInteractionSource() }
        val pickerScale = pressScaleState(pickerInteraction, scaleDown = 0.98f)
        Card(
            onClick = { filePickerLauncher.launch("*/*") },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .scaleOnPress(pickerScale)
                .then(
                    if (selectedFileUri != null) {
                        Modifier.frostedTintedGlass(
                            tintColor = TintGreen,
                            accentColor = AppleGreen,
                            shape = VetoShapes.HeroCard,
                            borderWidth = 1.dp
                        )
                    } else {
                        Modifier.frostedGlass(shape = VetoShapes.HeroCard)
                    }
                ),
            shape = VetoShapes.HeroCard,
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            interactionSource = pickerInteraction
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(if (selectedFileUri != null) TintGreen else AmoledSurfaceHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (selectedFileUri != null) Icons.Default.Done else Icons.Default.Description,
                            contentDescription = null,
                            tint = if (selectedFileUri != null) AppleGreen else AmoledTextSecondary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    if (selectedFileUri != null) {
                        Text(
                            "Selected file:",
                            fontWeight = FontWeight.Medium,
                            color = AppleGreen,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            selectedFileName,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyLarge,
                            color = AmoledTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Tap to choose a different file",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmoledTextSecondary
                        )
                    } else {
                        Text(
                            "Tap to select a file",
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleMedium,
                            color = AmoledTextPrimary
                        )
                        Text(
                            "All file formats are supported",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmoledTextSecondary
                        )
                    }
                }
            }
        }

        matchedSaved?.let { saved ->
            SavedMatchBanner(
                saved = saved,
                onOpen = { onOpenSavedScan(saved) }
            )
        }

        FlatButton(
            text = "Start security check",
            icon = Icons.Default.Shield,
            enabled = selectedFileUri != null && (apiKeySaved || matchedSaved != null),
            onClick = { selectedFileUri?.let { onFileSelected(it) } },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SavedMatchBanner(
    saved: SavedScan,
    onOpen: () -> Unit
) {
    val stats = saved.report.data.attributes.lastAnalysisStats
    val flagged = stats.malicious + stats.suspicious
    val (accent, tint, icon) = when {
        stats.malicious > 0 -> Triple(AppleRed, TintRed, Icons.Default.GppBad)
        stats.suspicious > 0 -> Triple(AppleOrange, TintOrange, Icons.Default.GppMaybe)
        stats.total > 0 -> Triple(AppleGreen, TintGreen, Icons.Default.GppGood)
        else -> Triple(AppleBlue, TintBlue, Icons.Default.History)
    }
    val summary = if (flagged > 0) {
        "$flagged/${stats.total} flagged · ${relativeTime(saved.savedAt)}"
    } else {
        "No detections · ${relativeTime(saved.savedAt)}"
    }

    Card(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .frostedTintedGlass(
                tintColor = tint,
                accentColor = accent,
                shape = VetoShapes.Card
            ),
        shape = VetoShapes.Card,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(VetoShapes.IconTile)
                    .background(tint),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Already scanned (0 requests)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = accent
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Open",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = AmoledTextPrimary
            )
        }
    }
}

@Composable
private fun CachedMatchDialog(
    saved: SavedScan,
    displayLabel: String,
    apiKeySaved: Boolean,
    onOpenSaved: () -> Unit,
    onRescanLive: () -> Unit,
    onCancel: () -> Unit
) {
    val stats = saved.report.data.attributes.lastAnalysisStats
    val (accent, tint, icon) = when {
        stats.malicious > 0 -> Triple(AppleRed, TintRed, Icons.Default.GppBad)
        stats.suspicious > 0 -> Triple(AppleOrange, TintOrange, Icons.Default.GppMaybe)
        stats.total > 0 -> Triple(AppleGreen, TintGreen, Icons.Default.GppGood)
        else -> Triple(AppleBlue, TintBlue, Icons.Default.Shield)
    }
    val verdictText = when {
        stats.malicious > 0 -> "${stats.malicious}/${stats.total} malicious"
        stats.suspicious > 0 -> "${stats.suspicious}/${stats.total} suspicious"
        stats.total > 0 -> "No detections (0/${stats.total})"
        else -> "Saved report"
    }

    Dialog(onDismissRequest = onCancel) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(
                    shape = VetoShapes.HeroCard,
                    fillBrush = FrostedGlassOpaqueFillBrush
                ),
            shape = VetoShapes.HeroCard,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(tint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                }

                Text(
                    text = "Already scanned before",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = AmoledTextPrimary,
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(
                            shape = VetoShapes.Card,
                            fillBrush = FrostedGlassHighFillBrush
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = displayLabel.ifBlank { saved.label },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = AmoledTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Pill(
                            text = verdictText,
                            container = tint,
                            content = accent,
                            icon = icon
                        )
                        Text(
                            text = relativeTime(saved.savedAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = AmoledTextSecondary
                        )
                    }
                    Text(
                        text = "Scanned on ${formatHistoryTimestamp(saved.savedAt, isToday = false)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary
                    )
                }

                Text(
                    text = "This item is already in History. Opening the saved report uses 0 API requests.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary,
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlatButton(
                        text = "Open saved report (0 req)",
                        icon = Icons.Default.History,
                        onClick = onOpenSaved,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlatOutlinedButton(
                        text = if (apiKeySaved) "Rescan on VirusTotal (1 req)" else "Add API key to rescan",
                        icon = Icons.Default.Refresh,
                        enabled = apiKeySaved,
                        onClick = onRescanLive,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Cancel", color = AmoledTextSecondary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

private fun getFileName(context: Context, uri: Uri): String? {
    var result: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (columnIndex != -1) {
                    result = cursor.getString(columnIndex)
                }
            }
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/')
        if (cut != null && cut != -1) {
            result = result?.substring(cut + 1)
        }
    }
    return result
}

// ====================================================================================
// SUB-SCREEN 4: INSTALLED APPS SCAN
// ====================================================================================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun InstalledAppsScreen(
    appList: AppListState,
    apiKeySaved: Boolean,
    onAppSelected: (InstalledApp) -> Unit,
    peekIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap? = { null },
    records: Map<String, AppScanRecord> = emptyMap(),
    bulkCheck: BulkCheckState = BulkCheckState.Idle,
    requestsUsedToday: Int = 0,
    showSystemApps: Boolean = false,
    onSetShowSystemApps: (Boolean) -> Unit = {},
    onRequestBulkRun: () -> Unit = {},
    onCancelBulkCheck: () -> Unit = {},
    onAcknowledgeBulkCheck: () -> Unit = {},
    onRefreshApps: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    var detailApp by remember { mutableStateOf<InstalledApp?>(null) }

    val apps = appList.appsOrEmpty
    val isLoading = appList is AppListState.Loading
    fun recordFor(app: InstalledApp): AppScanRecord? =
        records[app.packageName]?.takeIf { it.matches(app.versionCode, app.apkSize) }

    val userApps = remember(apps) { apps.filterNot { it.isSystem } }
    val checkedApps = remember(userApps, records) { userApps.filter { recordFor(it) != null } }
    val unknownCount = remember(checkedApps, records) {
        checkedApps.count { recordFor(it)?.outcome == AppScanOutcome.UNKNOWN }
    }
    val detectionCount = remember(checkedApps, records) {
        checkedApps.count { (recordFor(it)?.flagged ?: 0) > 0 }
    }
    val pendingCount = userApps.size - checkedApps.size
    val estimateMinutes = ((pendingCount * ApiBudgetRepository.MIN_INTERVAL_MS) / 60_000L).toInt()

    val visibleApps = remember(apps, searchQuery, filter, records) {
        val trimmedQuery = searchQuery.trim()
        apps
            .filter { app ->
                trimmedQuery.isEmpty() ||
                    app.name.contains(trimmedQuery, ignoreCase = true) ||
                    app.packageName.contains(trimmedQuery, ignoreCase = true) ||
                    app.versionName?.contains(trimmedQuery, ignoreCase = true) == true
            }
            .filter { app ->
                when (filter) {
                    AppFilter.ALL -> true
                    AppFilter.UNCHECKED -> recordFor(app) == null
                    AppFilter.UNKNOWN -> recordFor(app)?.outcome == AppScanOutcome.UNKNOWN
                }
            }
            .sortedWith(
                compareByDescending<InstalledApp> { (recordFor(it)?.flagged ?: 0) > 0 }
                    .thenBy { it.isSystem }
                    .thenComparator { a, b -> String.CASE_INSENSITIVE_ORDER.compare(a.name, b.name) }
            )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
    ) {
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = onRefreshApps,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 128.dp)
            ) {
                item(key = "counts", contentType = "summary") {
                    Text(
                        if (isLoading) "Reading the app list…" else buildString {
                            append("${userApps.size} apps")
                            append(" · ${checkedApps.size} checked")
                            if (unknownCount > 0) append(" · $unknownCount unknown")
                            if (detectionCount > 0) append(" · $detectionCount with detections")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = AmoledTextPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                item(key = "quota") {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        QuotaChip(
                            used = requestsUsedToday,
                            pendingApps = pendingCount,
                            estimateMinutes = estimateMinutes
                        )
                    }
                }

                item(key = "search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search apps…", color = AmoledTextSecondary) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(50),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = AmoledSurface,
                            unfocusedContainerColor = AmoledSurface,
                            focusedBorderColor = AppleBlue,
                            unfocusedBorderColor = AmoledDivider,
                            focusedTextColor = AmoledTextPrimary,
                            unfocusedTextColor = AmoledTextPrimary
                        ),
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = AmoledTextSecondary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, null, tint = AmoledTextSecondary)
                                }
                            }
                        }
                    )
                }

                stickyHeader(key = "filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AmoledBlack)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppFilter.entries.forEach { option ->
                            val selected = filter == option
                            FilterChip(
                                selected = selected,
                                onClick = { filter = option },
                                label = {
                                    Text(
                                        option.label,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = AmoledSurface,
                                    labelColor = AmoledTextSecondary,
                                    selectedContainerColor = AmoledTextPrimary,
                                    selectedLabelColor = AmoledBlack
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = AmoledDivider,
                                    selectedBorderColor = AmoledTextPrimary,
                                    borderWidth = 0.5.dp
                                )
                            )
                        }
                    }
                }

                item(key = "system-toggle") {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SystemAppsToggle(
                            checked = showSystemApps,
                            onCheckedChange = onSetShowSystemApps
                        )
                    }
                }

                if (isLoading) {
                    items(5, key = { "skeleton-$it" }, contentType = { "skeleton" }) {
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) { AppRowSkeleton() }
                    }
                } else if (visibleApps.isEmpty()) {
                    item(key = "empty-apps", contentType = "empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                when {
                                    apps.isEmpty() -> "No apps found."
                                    filter == AppFilter.UNCHECKED -> "Every app has been checked."
                                    filter == AppFilter.UNKNOWN -> "No app is unknown to VirusTotal."
                                    else -> "Nothing matches that search."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmoledTextSecondary
                            )
                        }
                    }
                } else {
                    items(
                        items = visibleApps,
                        key = { it.packageName },
                        contentType = { if (it.isSystem) "sys-app" else "user-app" }
                    ) { app ->
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            AppScanRow(
                                app = app,
                                record = recordFor(app),
                                peekIcon = peekIcon,
                                loadIcon = loadIcon,
                                onOpen = { detailApp = app }
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            when (bulkCheck) {
                is BulkCheckState.Running -> BulkRunningPill(
                    state = bulkCheck,
                    onCancel = onCancelBulkCheck
                )

                is BulkCheckState.Finished -> BulkFinishedBanner(
                    state = bulkCheck,
                    onContinue = if (bulkCheck.remainingApps > 0 && apiKeySaved) {
                        {
                            onAcknowledgeBulkCheck()
                            onRequestBulkRun()
                        }
                    } else null,
                    onDismiss = onAcknowledgeBulkCheck
                )

                BulkCheckState.Idle -> Unit
            }
        }
    }

    detailApp?.let { app ->
        AppDetailSheet(
            app = app,
            record = recordFor(app),
            apiKeySaved = apiKeySaved,
            onScan = {
                detailApp = null
                onAppSelected(app)
            },
            onDismiss = { detailApp = null }
        )
    }
}

@Composable
private fun BulkRunAction(
    expanded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .padding(end = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(if (expanded) AmoledSurfaceHigh else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = if (expanded) 14.dp else 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.Default.TravelExplore,
            contentDescription = "Check all app hashes",
            tint = if (expanded) AppleBlue else AmoledTextPrimary,
            modifier = Modifier.size(22.dp)
        )
        AnimatedVisibility(visible = expanded) {
            Text(
                "Check all app hashes",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = AppleBlue,
                maxLines = 1
            )
        }
    }
}

private enum class AppFilter(val label: String) {
    ALL("All"),
    UNCHECKED("Unchecked"),
    UNKNOWN("Unknown")
}

@Composable
private fun QuotaChip(used: Int, pendingApps: Int, estimateMinutes: Int) {
    val remaining = ApiBudgetRepository.remaining(used)
    val low = remaining < LOW_BUDGET
    Surface(
        modifier = if (low) {
            Modifier.frostedTintedGlass(
                tintColor = TintOrange,
                accentColor = AppleOrange,
                shape = RoundedCornerShape(50)
            )
        } else {
            Modifier.frostedGlass(shape = RoundedCornerShape(50))
        },
        shape = RoundedCornerShape(50),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.HourglassTop,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (low) AppleOrange else AmoledTextSecondary
            )
            Text(
                buildString {
                    append("$used / ${ApiBudgetRepository.DAILY_LIMIT} requests today")
                    if (pendingApps > 0) {
                        append(" · $pendingApps ")
                        append(if (pendingApps == 1) "app" else "apps")
                        append(" left")
                        if (estimateMinutes >= 1) append(", about $estimateMinutes min")
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (low) AppleOrange else AmoledTextSecondary
            )
        }
    }
}

@Composable
private fun SystemAppsToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card),
        shape = VetoShapes.Card,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Show system apps",
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AmoledTextPrimary
                )
                Text(
                    "Pre-installed system apps. Never included in bulk checks or uploaded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = AmoledTextPrimary,
                    checkedTrackColor = AppleGreen,
                    uncheckedThumbColor = AmoledTextSecondary,
                    uncheckedTrackColor = AmoledSurfaceHigh
                )
            )
        }
    }
}

private data class AppStatus(
    val label: String,
    val container: Color,
    val content: Color,
    val icon: ImageVector,
    val isFlagged: Boolean = false
)

@Composable
private fun statusFor(record: AppScanRecord?, isSystem: Boolean): AppStatus {
    val neutral = AmoledSurfaceHigh
    val onNeutral = AmoledTextSecondary
    return when {
        record == null && isSystem ->
            AppStatus("System app", neutral, onNeutral, Icons.Default.Shield)

        record == null ->
            AppStatus("Not checked", neutral, onNeutral, Icons.Default.Shield)

        record.outcome == AppScanOutcome.UNKNOWN -> AppStatus(
            "Not on VirusTotal",
            TintBlue,
            AppleBlue,
            Icons.Default.Info
        )

        record.malicious > 0 -> AppStatus(
            "${record.malicious} of ${record.total} malicious",
            TintRed,
            AppleRed,
            Icons.Default.GppBad,
            isFlagged = true
        )

        record.suspicious > 0 -> AppStatus(
            "${record.suspicious} of ${record.total} suspicious",
            TintOrange,
            AppleOrange,
            Icons.Default.GppMaybe,
            isFlagged = true
        )

        record.total == 0 ->
            AppStatus("No verdict yet", neutral, onNeutral, Icons.Default.Shield)

        else -> AppStatus(
            "No detections",
            TintGreen,
            AppleGreen,
            Icons.Default.GppGood
        )
    }
}

@Composable
private fun AppRowSkeleton() {
    val shade = AmoledSurfaceHigh
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card),
        shape = VetoShapes.Card,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(shade, VetoShapes.IconTile)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(14.dp)
                        .background(shade, RoundedCornerShape(50))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.3f)
                        .height(10.dp)
                        .background(shade, RoundedCornerShape(50))
                )
            }
        }
    }
}

@Composable
private fun AppScanRow(
    app: InstalledApp,
    record: AppScanRecord?,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onOpen: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScaleState(interaction)
    val status = statusFor(record, app.isSystem)

    var icon by remember(app.packageName) { mutableStateOf(peekIcon(app.packageName)) }
    LaunchedEffect(app.packageName) {
        if (icon == null) {
            icon = loadIcon(app.packageName)
        }
    }

    Card(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .scaleOnPress(scale)
            .then(
                if (status.isFlagged) {
                    Modifier.frostedTintedGlass(
                        tintColor = status.container,
                        accentColor = status.content,
                        shape = VetoShapes.Card,
                        borderWidth = 0.8.dp
                    )
                } else {
                    Modifier.frostedGlass(shape = VetoShapes.Card)
                }
            ),
        shape = VetoShapes.Card,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        interactionSource = interaction
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BadgedBox(
                badge = {
                    if ((record?.flagged ?: 0) > 0) {
                        Badge(
                            containerColor = AppleRed,
                            contentColor = AmoledTextPrimary
                        ) { Text("${record?.flagged}") }
                    }
                }
            ) {
                val bitmap = icon
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(VetoShapes.IconTile)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(VetoShapes.IconTile)
                            .background(AmoledSurfaceHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Android,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = AmoledTextSecondary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    app.name,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AmoledTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Pill(
                    text = status.label,
                    container = status.container,
                    content = status.content,
                    icon = status.icon
                )
                Text(
                    buildString {
                        append(app.packageName)
                        app.versionName?.let { append(" · $it") }
                        record?.let { append(" · checked ${relativeTime(it.checkedAt)}") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = "Details",
                tint = AmoledChevron,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun relativeTime(epochMillis: Long): String {
    val minutes = ((System.currentTimeMillis() - epochMillis) / 60_000L).coerceAtLeast(0)
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 60 * 24 -> "${minutes / 60} h ago"
        else -> "${minutes / (60 * 24)} d ago"
    }
}

@Composable
private fun BulkRunWarningDialog(
    pendingApps: Int,
    estimateMinutes: Int,
    remainingRequests: Int,
    apiKeySaved: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val planned = minOf(pendingApps, ApiBudgetRepository.MAX_PER_RUN, remainingRequests)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AmoledSurface,
        titleContentColor = AmoledTextPrimary,
        textContentColor = AmoledTextSecondary,
        icon = {
            Icon(
                Icons.Default.TravelExplore,
                contentDescription = null,
                tint = AppleBlue
            )
        },
        title = { Text("Check all app hashes?", fontWeight = FontWeight.Medium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Sentinel sends only the SHA-256 of each APK and asks whether VirusTotal " +
                        "already knows it. No file is uploaded, not even an unknown one.",
                    style = MaterialTheme.typography.bodyMedium
                )
                when {
                    !apiKeySaved -> Text(
                        "Add your VirusTotal API key in Settings first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppleRed
                    )

                    planned <= 0 -> Text(
                        "Nothing to do: every app already has a current result.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    else -> {
                        Text(
                            buildString {
                                append("$planned ")
                                append(if (planned == 1) "app" else "apps")
                                append(", so $planned of your ${ApiBudgetRepository.DAILY_LIMIT} ")
                                append("daily requests. The free key allows ")
                                append("${ApiBudgetRepository.PER_MINUTE_LIMIT} per minute, so this takes ")
                                append(
                                    when {
                                        estimateMinutes < 1 -> "well under a minute."
                                        estimateMinutes == 1 -> "about a minute."
                                        else -> "about $estimateMinutes minutes."
                                    }
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "It keeps running in a notification if you leave the app, and you " +
                                "can stop it at any time. Everything found so far is kept.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmoledTextSecondary
                        )
                        if (remainingRequests < LOW_BUDGET) {
                            Text(
                                "Only $remainingRequests requests are left today. The run stops " +
                                    "when they are used up and continues tomorrow.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AppleOrange
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = apiKeySaved && planned > 0,
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppleBlue,
                    contentColor = AmoledTextPrimary
                ),
                shape = VetoShapes.Button
            ) { Text("Start", fontWeight = FontWeight.Medium) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AmoledTextSecondary) }
        },
        shape = VetoShapes.HeroCard
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppDetailSheet(
    app: InstalledApp,
    record: AppScanRecord?,
    apiKeySaved: Boolean,
    onScan: () -> Unit,
    onDismiss: () -> Unit
) {
    val status = statusFor(record, app.isSystem)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AmoledSurface,
        contentColor = AmoledTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                app.name,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = AmoledTextPrimary
            )
            Pill(
                text = status.label,
                container = status.container,
                content = status.content,
                icon = status.icon
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(
                        shape = VetoShapes.Card,
                        fillBrush = FrostedGlassHighFillBrush
                    ),
                shape = VetoShapes.Card,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DetailRow("Package", app.packageName)
                    app.versionName?.let { DetailRow("Version", it) }
                    DetailRow("APK size", formatFileSize(app.apkSize))
                    record?.let {
                        DetailRow("SHA-256", it.sha256)
                        DetailRow("Checked", relativeTime(it.checkedAt))
                        if (it.outcome == AppScanOutcome.KNOWN && it.total > 0) {
                            DetailRow("Engines", "${it.flagged} of ${it.total} reported something")
                        }
                    }
                    if (app.isSystem) {
                        DetailRow("Type", "System app, never uploaded")
                    }
                }
            }

            FlatButton(
                text = when {
                    record?.outcome == AppScanOutcome.UNKNOWN -> "Analyze this app"
                    record == null -> "Scan this app"
                    else -> "Open the full report"
                },
                icon = Icons.Default.PlayArrow,
                enabled = apiKeySaved,
                onClick = onScan,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                when {
                    app.isSystem && record?.outcome == AppScanOutcome.UNKNOWN ->
                        "VirusTotal has no report for this system app, and a system APK is " +
                            "never uploaded, so there is nothing more to find."

                    record?.outcome == AppScanOutcome.UNKNOWN ->
                        "VirusTotal has no report for this APK. Getting one means uploading " +
                            "the whole file, which belongs to its developer. Sentinel asks before " +
                            "anything leaves your device."

                    else ->
                        "Looks up the APK by its hash and opens the full report. A file " +
                            "VirusTotal has never seen is never uploaded without asking."
                },
                style = MaterialTheme.typography.bodySmall,
                color = AmoledTextSecondary
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = AmoledTextSecondary
        )
        SelectionContainer {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = AmoledTextPrimary,
                fontFamily = if (label == "SHA-256") FontFamily.Monospace else null
            )
        }
    }
}

@Composable
private fun BulkRunningPill(
    state: BulkCheckState.Running,
    onCancel: () -> Unit
) {
    Surface(
        modifier = Modifier.frostedGlass(
            shape = VetoShapes.Card,
            fillBrush = FrostedGlassOpaqueFillBrush
        ),
        shape = VetoShapes.Card,
        color = Color.Transparent,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        "Checking ${state.done + 1} of ${state.total}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = AmoledTextPrimary
                    )
                    Text(
                        state.currentApp,
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onCancel) {
                    Icon(Icons.Default.Clear, contentDescription = "Stop checking", tint = AmoledTextSecondary)
                }
            }
            LinearProgressIndicator(
                progress = {
                    if (state.total == 0) 0f else state.done.toFloat() / state.total.toFloat()
                },
                color = AppleBlue,
                trackColor = AmoledSurfaceHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun BulkFinishedBanner(
    state: BulkCheckState.Finished,
    onContinue: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val headline = when (state.reason) {
        StopReason.COMPLETED -> "All apps checked"
        StopReason.RUN_LIMIT -> "Paused after ${state.checked} apps"
        StopReason.DAILY_LIMIT -> "Daily request limit reached"
        StopReason.RATE_LIMITED -> "VirusTotal asked us to slow down"
        StopReason.NO_API_KEY -> "No API key saved"
        StopReason.CANCELLED -> "Stopped"
    }
    val detail = when (state.reason) {
        StopReason.NO_API_KEY -> "Add your VirusTotal key in Settings first."
        StopReason.DAILY_LIMIT ->
            "The free key allows ${ApiBudgetRepository.DAILY_LIMIT} requests a day. " +
                "${state.remainingApps} apps are left for tomorrow."

        StopReason.RATE_LIMITED ->
            "Nothing was lost. ${state.remainingApps} apps are left, try again in a minute."

        else -> buildString {
            append("${state.checked} checked")
            if (state.unknown > 0) append(", ${state.unknown} unknown to VirusTotal")
            if (state.flagged > 0) append(", ${state.flagged} with detections")
            if (state.failed > 0) append(", ${state.failed} could not be read")
            if (state.remainingApps > 0) append(". ${state.remainingApps} left")
        }
    }

    Surface(
        shape = VetoShapes.Card,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(
                shape = VetoShapes.Card,
                fillBrush = FrostedGlassOpaqueFillBrush
            )
    ) {
        Column(
            modifier = Modifier.padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        headline,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = AmoledTextPrimary
                    )
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary
                    )
                }
                TextButton(onClick = onDismiss) { Text("Got it", color = AppleBlue) }
            }
            if (onContinue != null) {
                FlatButton(
                    text = "Continue with the rest",
                    icon = Icons.Default.PlayArrow,
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private const val LOW_BUDGET = 50

// ====================================================================================
// SUB-SCREEN: HISTORY (replaces Saved scans)
// ====================================================================================
private enum class HistoryFilter(val label: String) {
    ALL("All"),
    THREATS("Threats"),
    CLEAN("Clean"),
    LINKS("Links")
}

private val todayTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", Locale.US)

private val earlierTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

private fun formatHistoryTimestamp(epochMillis: Long, isToday: Boolean): String = runCatching {
    val zdt = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
    if (isToday) zdt.format(todayTimeFormatter) else zdt.format(earlierTimeFormatter)
}.getOrElse { "–" }

@Composable
fun SavedScansScreen(
    savedScans: List<SavedScan>,
    apiKeySaved: Boolean,
    onOpenSavedScan: (SavedScan) -> Unit,
    onRescanSavedScan: (SavedScan) -> Unit,
    onDeleteSavedScan: (SavedScan) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }

    val startOfTodayMillis = remember {
        LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    val queryFiltered = remember(savedScans, searchQuery) {
        if (searchQuery.isBlank()) savedScans
        else savedScans.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }

    val allCount = queryFiltered.size
    val threatsCount = remember(queryFiltered) {
        queryFiltered.count {
            val s = it.report.data.attributes.lastAnalysisStats
            s.malicious + s.suspicious > 0
        }
    }
    val cleanCount = remember(queryFiltered) {
        queryFiltered.count {
            val s = it.report.data.attributes.lastAnalysisStats
            s.malicious == 0 && s.suspicious == 0 && s.total > 0
        }
    }
    val linksCount = remember(queryFiltered) {
        queryFiltered.count { it.isUrl }
    }

    val filteredScans = remember(queryFiltered, selectedFilter) {
        when (selectedFilter) {
            HistoryFilter.ALL -> queryFiltered
            HistoryFilter.THREATS -> queryFiltered.filter {
                val s = it.report.data.attributes.lastAnalysisStats
                s.malicious + s.suspicious > 0
            }
            HistoryFilter.CLEAN -> queryFiltered.filter {
                val s = it.report.data.attributes.lastAnalysisStats
                s.malicious == 0 && s.suspicious == 0 && s.total > 0
            }
            HistoryFilter.LINKS -> queryFiltered.filter { it.isUrl }
        }
    }

    val todayItems = remember(filteredScans, startOfTodayMillis) {
        filteredScans.filter { it.savedAt >= startOfTodayMillis }
    }
    val earlierItems = remember(filteredScans, startOfTodayMillis) {
        filteredScans.filter { it.savedAt < startOfTodayMillis }
    }

    val footerText = if (apiKeySaved) {
        "Saved reports open offline and don't use API requests."
    } else {
        "Saved scans open offline without an API key. Add a key in Settings to scan new items or refresh reports."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (savedScans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(VetoShapes.Card)
                            .background(AmoledSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = AmoledTextSecondary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        "No saved scans yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = AmoledTextPrimary
                    )
                    Text(
                        "Every scan you run is saved here automatically so you never scan the same file twice.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        footerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Search field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name or link", color = AmoledTextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AmoledSurface,
                    unfocusedContainerColor = AmoledSurface,
                    focusedBorderColor = AppleBlue,
                    unfocusedBorderColor = AmoledDivider,
                    focusedTextColor = AmoledTextPrimary,
                    unfocusedTextColor = AmoledTextPrimary
                ),
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = AmoledTextSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = AmoledTextSecondary)
                        }
                    }
                }
            )

            // Filter chips: All, Threats, Clean, Links
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chips = listOf(
                    HistoryFilter.ALL to allCount,
                    HistoryFilter.THREATS to threatsCount,
                    HistoryFilter.CLEAN to cleanCount,
                    HistoryFilter.LINKS to linksCount
                )
                chips.forEach { (option, count) ->
                    val selected = selectedFilter == option
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = option },
                        label = {
                            Text(
                                "${option.label} ($count)",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = AmoledSurface,
                            labelColor = AmoledTextSecondary,
                            selectedContainerColor = AmoledTextPrimary,
                            selectedLabelColor = AmoledBlack
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = AmoledDivider,
                            selectedBorderColor = AmoledTextPrimary,
                            borderWidth = 0.5.dp
                        )
                    )
                }
            }

            if (filteredScans.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No matching reports",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmoledTextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 128.dp)
                ) {
                    if (todayItems.isNotEmpty()) {
                        item(key = "header-today", contentType = "history-header") {
                            Text(
                                "Today",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = AmoledTextSecondary,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(
                            items = todayItems,
                            key = { it.id },
                            contentType = { "history-card" }
                        ) { saved ->
                            SwipeableHistoryCard(
                                saved = saved,
                                isToday = true,
                                onOpen = { onOpenSavedScan(saved) },
                                onRescan = { onRescanSavedScan(saved) },
                                onDelete = { onDeleteSavedScan(saved) }
                            )
                        }
                    }

                    if (earlierItems.isNotEmpty()) {
                        item(key = "header-earlier", contentType = "history-header") {
                            Text(
                                "Earlier",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = AmoledTextSecondary,
                                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
                            )
                        }
                        items(
                            items = earlierItems,
                            key = { it.id },
                            contentType = { "history-card" }
                        ) { saved ->
                            SwipeableHistoryCard(
                                saved = saved,
                                isToday = false,
                                onOpen = { onOpenSavedScan(saved) },
                                onRescan = { onRescanSavedScan(saved) },
                                onDelete = { onDeleteSavedScan(saved) }
                            )
                        }
                    }

                    item(key = "history-footer", contentType = "history-footer") {
                        Text(
                            text = footerText,
                            style = MaterialTheme.typography.bodySmall,
                            color = AmoledTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeableHistoryCard(
    saved: SavedScan,
    isToday: Boolean,
    onOpen: () -> Unit,
    onRescan: () -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val revealWidthDp = 152.dp
    val revealWidthPx = with(density) { revealWidthDp.toPx() }
    val offsetX = remember(saved.id) { Animatable(0f) }
    val showActions by remember(saved.id) { derivedStateOf { offsetX.value < -0.5f } }

    val stats = saved.report.data.attributes.lastAnalysisStats
    val flagged = stats.malicious + stats.suspicious
    val (accent, tileBg, icon) = when {
        stats.malicious > 0 -> Triple(AppleRed, TintRed, Icons.Default.GppBad)
        stats.suspicious > 0 -> Triple(AppleOrange, TintOrange, Icons.Default.GppMaybe)
        stats.total > 0 -> Triple(AppleGreen, TintGreen, Icons.Default.GppGood)
        else -> Triple(AmoledTextSecondary, AmoledSurfaceHigh, Icons.Default.Shield)
    }

    val subtitleText = remember(saved.id, saved.savedAt, isToday, flagged, stats.total) {
        val timeStr = formatHistoryTimestamp(saved.savedAt, isToday)
        if (flagged > 0) {
            "$flagged/${stats.total} detections · $timeStr"
        } else {
            "No detections · $timeStr"
        }
    }

    val typeIcon = remember(saved.id) {
        when {
            saved.isUrl -> Icons.Default.Link
            saved.report.data.attributes.androguard != null ||
                saved.label.endsWith(".apk", ignoreCase = true) ||
                saved.report.data.attributes.typeExtension.equals("apk", ignoreCase = true) -> Icons.Default.Android
            else -> Icons.Default.Description
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(VetoShapes.Card)
            .background(if (showActions) AmoledSurface else Color.Transparent)
    ) {
        // Swipe-left action buttons composed only when swiped open
        if (showActions) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(end = 0.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(76.dp)
                        .fillMaxHeight()
                        .background(AppleBlue)
                        .clickable {
                            scope.launch {
                                offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                            onRescan()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Rescan",
                            tint = AmoledTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            "Rescan",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = AmoledTextPrimary
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(76.dp)
                        .fillMaxHeight()
                        .background(AppleRed)
                        .clickable {
                            scope.launch {
                                offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                            onDelete()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = AmoledTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            "Delete",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = AmoledTextPrimary
                        )
                    }
                }
            }
        }

        // Foreground squircle card
        val interaction = remember { MutableInteractionSource() }
        val scale = pressScaleState(interaction)
        Card(
            onClick = {
                if (offsetX.value < -10f) {
                    scope.launch {
                        offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                    }
                } else {
                    onOpen()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .scaleOnPress(scale)
                .pointerInput(saved.id, revealWidthPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val target = if (offsetX.value < -revealWidthPx * 0.4f) -revealWidthPx else 0f
                                offsetX.animateTo(target, spring(stiffness = Spring.StiffnessMedium))
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (offsetX.value + dragAmount).coerceIn(-revealWidthPx, 0f)
                            scope.launch { offsetX.snapTo(next) }
                        }
                    )
                }
                .frostedGlass(
                    shape = VetoShapes.Card,
                    fillBrush = FrostedGlassOpaqueFillBrush
                ),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            interactionSource = interaction
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(VetoShapes.IconTile)
                        .background(tileBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        saved.label,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AmoledTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (flagged > 0) accent else AmoledTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = typeIcon,
                    contentDescription = null,
                    tint = AmoledTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ====================================================================================
// SUB-SCREEN 5: SETTINGS
// ====================================================================================
@Composable
fun SettingsScreen(
    apiKeySaved: Boolean,
    onSaveApiKey: (String) -> Unit,
    showHelp: Boolean,
    onSetShowHelp: (Boolean) -> Unit,
    askBeforeUpload: Boolean = true,
    onSetAskBeforeUpload: (Boolean) -> Unit = {},
    hideWebApks: Boolean = true,
    onSetHideWebApks: (Boolean) -> Unit = {},
    webApkCount: Int = 0,
    aiPrompt: String = "",
    onSetAiPrompt: (String) -> Unit = {},
    onResetAiPrompt: () -> Unit = {}
) {
    val context = LocalContext.current
    var keyInput by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    var promptDraft by remember { mutableStateOf(aiPrompt) }
    LaunchedEffect(aiPrompt) {
        promptDraft = aiPrompt
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            "Configuration",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium,
            color = AmoledTextPrimary
        )

        // API Key Status Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedTintedGlass(
                    tintColor = if (apiKeySaved) TintGreen else TintRed,
                    accentColor = if (apiKeySaved) AppleGreen else AppleRed,
                    shape = VetoShapes.Card
                ),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    if (apiKeySaved) Icons.Default.Done else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (apiKeySaved) AppleGreen else AppleRed
                )
                Column {
                    Text(
                        if (apiKeySaved) "API key configured" else "API key missing",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (apiKeySaved) AppleGreen else AppleRed
                    )
                    Text(
                        if (apiKeySaved) "Your scan requests are authorized." else "No scans can run without a key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary
                    )
                }
            }
        }

        OutlinedTextField(
            value = keyInput,
            onValueChange = { keyInput = it },
            label = { Text("Enter a new VirusTotal API key") },
            placeholder = { Text("Paste your key here…") },
            modifier = Modifier.fillMaxWidth(),
            shape = VetoShapes.Input,
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AmoledSurface,
                unfocusedContainerColor = AmoledSurface,
                focusedBorderColor = AppleBlue,
                unfocusedBorderColor = AmoledDivider,
                focusedTextColor = AmoledTextPrimary,
                unfocusedTextColor = AmoledTextPrimary
            ),
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false
            ),
            trailingIcon = {
                IconButton(onClick = { keyVisible = !keyVisible }) {
                    Icon(
                        if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (keyVisible) "Hide" else "Show",
                        tint = AmoledTextSecondary
                    )
                }
            }
        )

        FlatButton(
            text = "Save API key",
            icon = Icons.Default.Done,
            enabled = keyInput.isNotBlank(),
            onClick = {
                if (keyInput.isNotBlank()) {
                    onSaveApiKey(keyInput.trim())
                    keyInput = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        // Report display preferences
        Text(
            "Report display",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Show help icons",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AmoledTextPrimary
                    )
                    Text(
                        "Little “?” buttons on the results page that explain each section.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary
                    )
                }
                Switch(
                    checked = showHelp,
                    onCheckedChange = onSetShowHelp,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmoledTextPrimary,
                        checkedTrackColor = AppleGreen,
                        uncheckedThumbColor = AmoledTextSecondary,
                        uncheckedTrackColor = AmoledSurfaceHigh
                    )
                )
            }
        }

        // Upload behavior
        Text(
            "Uploads",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Ask before uploading",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AmoledTextPrimary
                    )
                    Text(
                        if (askBeforeUpload) {
                            "A file VirusTotal has never seen can only be analyzed by uploading it. " +
                                "You get asked first, every time."
                        } else {
                            "Unknown files are uploaded straight away, without asking. Uploads are " +
                                "shared with VirusTotal's partners and cannot be withdrawn."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (askBeforeUpload) AmoledTextSecondary else AppleRed
                    )
                }
                Switch(
                    checked = askBeforeUpload,
                    onCheckedChange = onSetAskBeforeUpload,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmoledTextPrimary,
                        checkedTrackColor = AppleGreen,
                        uncheckedThumbColor = AmoledTextSecondary,
                        uncheckedTrackColor = AmoledSurfaceHigh
                    )
                )
            }
        }

        // App list preferences
        Text(
            "App list",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Hide web app shortcuts",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AmoledTextPrimary
                    )
                    Text(
                        buildString {
                            append("Shortcuts Chrome creates for “add to home screen”. ")
                            append("They are not real apps and VirusTotal has nothing on them.")
                            if (webApkCount > 0) {
                                append(" Currently ")
                                append(if (hideWebApks) "hiding" else "showing")
                                append(" $webApkCount.")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary
                    )
                }
                Switch(
                    checked = hideWebApks,
                    onCheckedChange = onSetHideWebApks,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmoledTextPrimary,
                        checkedTrackColor = AppleGreen,
                        uncheckedThumbColor = AmoledTextSecondary,
                        uncheckedTrackColor = AmoledSurfaceHigh
                    )
                )
            }
        }

        // AI Report Prompt
        Text(
            "AI report prompt",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Instructions added at the top of exported or shared .md reports so an AI assistant explains the scan result and gives its assessment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary
                )
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = { promptDraft = it },
                    label = { Text("Prompt for AI") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                    shape = VetoShapes.Input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AmoledSurfaceHigh,
                        unfocusedContainerColor = AmoledSurfaceHigh,
                        focusedBorderColor = AppleBlue,
                        unfocusedBorderColor = AmoledDivider,
                        focusedTextColor = AmoledTextPrimary,
                        unfocusedTextColor = AmoledTextPrimary
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onResetAiPrompt,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset default", color = AmoledTextSecondary, fontWeight = FontWeight.Medium)
                    }
                    FlatButton(
                        text = "Save prompt",
                        icon = Icons.Default.Done,
                        enabled = promptDraft.isNotBlank() && promptDraft.trim() != aiPrompt.trim(),
                        onClick = { onSetAiPrompt(promptDraft) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // FAQ / Instructions
        Text(
            "How to get your key",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Create a free VirusTotal account, then open your profile menu (top-right) and choose “API key”. Copy the key shown there and paste it above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmoledTextPrimary
                )
                Text(
                    "Note: the free key allows up to 4 lookups per minute by default.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary
                )
                FlatOutlinedButton(
                    text = "Get your API key",
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    onClick = { openUrl(context, VT_API_KEY_URL) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}