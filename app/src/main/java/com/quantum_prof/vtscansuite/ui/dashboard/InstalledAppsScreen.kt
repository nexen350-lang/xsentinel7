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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Pill(
                        text = status.label,
                        container = status.container,
                        content = status.content,
                        icon = status.icon
                    )
                    if (app.dangerousPermissions.isNotEmpty()) {
                        Pill(
                            text = "${app.dangerousPermissions.size} sensitive",
                            container = TintOrange,
                            content = AppleOrange,
                            icon = Icons.Default.Warning
                        )
                    }
                }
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

internal fun relativeTime(epochMillis: Long): String {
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
                    if (app.dangerousPermissions.isNotEmpty()) {
                        DetailRow(
                            "Sensitive perms (${app.dangerousPermissions.size})",
                            app.dangerousPermissions.joinToString(", ")
                        )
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
