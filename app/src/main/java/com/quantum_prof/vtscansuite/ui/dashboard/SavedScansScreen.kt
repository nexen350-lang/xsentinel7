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

internal fun formatHistoryTimestamp(epochMillis: Long, isToday: Boolean): String = runCatching {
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
