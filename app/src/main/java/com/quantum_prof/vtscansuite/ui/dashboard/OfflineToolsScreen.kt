package com.quantum_prof.vtscansuite.ui.dashboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.offline.ApkTrackerReport
import com.quantum_prof.vtscansuite.offline.ComponentKind
import com.quantum_prof.vtscansuite.offline.ExportedComponentItem
import com.quantum_prof.vtscansuite.offline.ExportedComponentsReport
import com.quantum_prof.vtscansuite.offline.OfflineAppInspector
import com.quantum_prof.vtscansuite.offline.OfflinePreferencesStore
import com.quantum_prof.vtscansuite.offline.OfflineRiskLevel
import com.quantum_prof.vtscansuite.offline.OfflineTrackerDatabase
import com.quantum_prof.vtscansuite.offline.TrackerCategory
import com.quantum_prof.vtscansuite.offline.TrackerMatch
import com.quantum_prof.vtscansuite.ui.components.AppleCircleIconBadge
import com.quantum_prof.vtscansuite.ui.components.AppleIcons
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
import com.quantum_prof.vtscansuite.ui.components.frostedGlass
import com.quantum_prof.vtscansuite.ui.components.frostedTintedGlass
import com.quantum_prof.vtscansuite.ui.theme.AmoledChevron
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurface
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurfaceHigh
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextMuted
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.AppleGreen
import com.quantum_prof.vtscansuite.ui.theme.AppleOrange
import com.quantum_prof.vtscansuite.ui.theme.ApplePurple
import com.quantum_prof.vtscansuite.ui.theme.AppleRed
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.TintOrange
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.theme.subPageTransition
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import com.quantum_prof.vtscansuite.ui.util.pressScaleState
import com.quantum_prof.vtscansuite.ui.util.scaleOnPress
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

enum class OfflineTool(val title: String) {
    Hub("Offline Tools"),
    TrackerDetector("Tracker Detector"),
    ExportedComponents("Exported Components"),
    UrlInspector("URL Inspector"),
    FileTypeDetector("File Type Detector"),
    OsintDorkBuilder("OSINT Dork Builder"),
    ApkExtractor("APK Extractor")
}

private enum class ComponentSortMode(val label: String) {
    RISK("Risk"),
    KIND("Kind"),
    NAME("Name")
}

@Composable
fun OfflineToolsScreen(
    appList: AppListState,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    activeTool: OfflineTool,
    onSelectTool: (OfflineTool) -> Unit
) {
    AnimatedContent(
        targetState = activeTool,
        transitionSpec = { subPageTransition(forward = targetState != OfflineTool.Hub) },
        label = "offlineToolNav",
        modifier = Modifier.fillMaxSize()
    ) { tool ->
        when (tool) {
            OfflineTool.Hub -> OfflineToolsHub(
                onOpenTool = onSelectTool
            )
            OfflineTool.TrackerDetector -> TrackerDetectorScreen(
                appList = appList,
                peekIcon = peekIcon,
                loadIcon = loadIcon
            )
            OfflineTool.ExportedComponents -> ExportedComponentsScreen(
                appList = appList,
                peekIcon = peekIcon,
                loadIcon = loadIcon
            )
            OfflineTool.UrlInspector -> OfflineUrlInspectorScreen()
            OfflineTool.FileTypeDetector -> OfflineFileTypeDetectorScreen()
            OfflineTool.OsintDorkBuilder -> OsintDorkBuilderScreen()
            OfflineTool.ApkExtractor -> ApkExtractorScreen(
                appList = appList,
                peekIcon = peekIcon,
                loadIcon = loadIcon
            )
        }
    }
}

// ====================================================================================
// HUB
// ====================================================================================
@Composable
private fun OfflineToolsHub(
    onOpenTool: (OfflineTool) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OfflineToolGridCard(
                title = "Tracker Detector",
                subtitle = "66+ SDK signatures & privacy score",
                icon = AppleIcons.Radar,
                iconTint = AppleOrange,
                iconTileColor = TintOrange,
                onClick = { onOpenTool(OfflineTool.TrackerDetector) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            OfflineToolGridCard(
                title = "Exported Components",
                subtitle = "Risk audit & adb commands",
                icon = AppleIcons.LockOpen,
                iconTint = AppleRed,
                iconTileColor = TintRed,
                onClick = { onOpenTool(OfflineTool.ExportedComponents) },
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
            OfflineToolGridCard(
                title = "URL Inspector",
                subtitle = "Defang, JWT decode & cleaner",
                icon = AppleIcons.Link,
                iconTint = AppleBlue,
                iconTileColor = Color(0xFF0A2440),
                onClick = { onOpenTool(OfflineTool.UrlInspector) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            OfflineToolGridCard(
                title = "File Type Detector",
                subtitle = "Magic bytes, entropy & ZIP peek",
                icon = AppleIcons.DocSearch,
                iconTint = AppleGreen,
                iconTileColor = TintGreen,
                onClick = { onOpenTool(OfflineTool.FileTypeDetector) },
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
            OfflineToolGridCard(
                title = "OSINT Dork Builder",
                subtitle = "8 engines, operators & bookmarks",
                icon = AppleIcons.Search,
                iconTint = Color(0xFF8E8CFF),
                iconTileColor = Color(0xFF1E1D44),
                onClick = { onOpenTool(OfflineTool.OsintDorkBuilder) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            OfflineToolGridCard(
                title = "APK Extractor",
                subtitle = "Certs, hashes & split bundles",
                icon = AppleIcons.ArchiveBox,
                iconTint = ApplePurple,
                iconTileColor = Color(0xFF2A1538),
                onClick = { onOpenTool(OfflineTool.ApkExtractor) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        Text(
            text = "All checks run locally on your device. No internet connection or VirusTotal API quota is used.",
            color = AmoledTextSecondary,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun OfflineToolGridCard(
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

    Column(
        modifier = modifier
            .scaleOnPress(scale)
            .frostedGlass(shape = VetoShapes.Card)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        AppleCircleIconBadge(
            icon = icon,
            iconTint = iconTint,
            containerColor = iconTileColor,
            size = 44.dp,
            iconSize = 22.dp
        )
        Spacer(modifier = Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                color = AmoledTextPrimary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = AmoledTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ====================================================================================
// 1. OFFLINE TRACKER & AD SDK DETECTOR
// ====================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackerDetectorScreen(
    appList: AppListState,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(OfflinePreferencesStore.loadTrackerSettings(context)) }
    var showSettings by remember { mutableStateOf(false) }

    var query by remember { mutableStateOf("") }
    var matchSearch by remember { mutableStateOf("") }
    var isScanning by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf<ApkTrackerReport?>(null) }
    var selectedCategory by remember { mutableStateOf<TrackerCategory?>(null) }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isScanning = true
                errorMsg = null
                selectedCategory = null
                matchSearch = ""
                OfflineAppInspector.scanApkUriForTrackers(
                    context = context,
                    uri = uri,
                    maxDexSizeMb = settings.maxDexSizeMb
                )
                    .onSuccess { report = it }
                    .onFailure { errorMsg = it.message ?: "Failed to inspect APK file." }
                isScanning = false
            }
        }
    }

    if (showSettings) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            sheetState = sheetState,
            containerColor = AmoledSurface,
            contentColor = AmoledTextPrimary,
            shape = VetoShapes.Sheet
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Tracker Detector Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AmoledTextPrimary
                )
                OfflineSettingSwitchRow(
                    title = "Include system apps",
                    subtitle = "Show preinstalled packages in the picker",
                    checked = settings.includeSystemApps,
                    onCheckedChange = {
                        settings = settings.copy(includeSystemApps = it)
                        OfflinePreferencesStore.saveTrackerSettings(context, settings)
                    }
                )
                OfflineSettingSwitchRow(
                    title = "Scan split APKs",
                    subtitle = "Inspect config/feature split DEX files too",
                    checked = settings.scanSplitApks,
                    onCheckedChange = {
                        settings = settings.copy(scanSplitApks = it)
                        OfflinePreferencesStore.saveTrackerSettings(context, settings)
                    }
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MAX DEX ENTRY SIZE",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(16, 24, 48, 64).forEach { mb ->
                            FilterPill(
                                label = "$mb MB",
                                selected = settings.maxDexSizeMb == mb,
                                onClick = {
                                    settings = settings.copy(maxDexSizeMb = mb)
                                    OfflinePreferencesStore.saveTrackerSettings(context, settings)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (report != null) {
        val current = report!!
        val privacyScore = remember(current) {
            OfflineTrackerDatabase.computePrivacyScore(current.matches)
        }
        val privacyText = remember(privacyScore) {
            OfflineTrackerDatabase.privacyLabel(privacyScore)
        }
        val filteredMatches = remember(current, selectedCategory, matchSearch) {
            val q = matchSearch.trim()
            current.matches.filter { match ->
                val catOk = selectedCategory == null || match.signature.category == selectedCategory
                val searchOk = q.isEmpty() ||
                    match.signature.name.contains(q, ignoreCase = true) ||
                    match.signature.note.contains(q, ignoreCase = true) ||
                    match.matchedNeedle.contains(q, ignoreCase = true)
                catOk && searchOk
            }
        }
        val categoryCounts = remember(current) {
            current.matches.groupingBy { it.signature.category }.eachCount()
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { report = null; selectedCategory = null; matchSearch = "" }) {
                        Text("Pick another app", color = AppleBlue)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            copyOfflineText(
                                context = context,
                                label = "Tracker Report",
                                text = buildTrackerMarkdown(current, privacyScore, privacyText),
                                toast = "Report copied"
                            )
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy report", tint = AppleBlue, modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = {
                            shareOfflineText(
                                context = context,
                                title = "Share Tracker Report",
                                text = buildTrackerMarkdown(current, privacyScore, privacyText)
                            )
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share report", tint = AppleBlue, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }

            item {
                val (tint, accent) = when {
                    privacyScore >= 85 -> TintGreen to AppleGreen
                    privacyScore >= 50 -> TintOrange to AppleOrange
                    else -> TintRed to AppleRed
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedTintedGlass(tint, accent, VetoShapes.HeroCard)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.5.dp, accent.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$privacyScore",
                                color = accent,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = current.targetName,
                                color = AmoledTextPrimary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$privacyText · ${current.matches.size} SDK(s)",
                                color = accent,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            current.packageName?.let { pkg ->
                                Text(
                                    text = pkg,
                                    color = AmoledTextSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${current.dexCount} DEX scanned · ${current.scanDurationMs} ms",
                            color = AmoledTextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (current.skippedOversizedDex > 0) {
                            Text(
                                text = "${current.skippedOversizedDex} skipped (>${settings.maxDexSizeMb} MB)",
                                color = AppleOrange,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    if (current.matches.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = AppleGreen, modifier = Modifier.size(16.dp))
                            Text(
                                text = "No known ad, analytics, profiling, or attribution SDK signatures detected.",
                                color = AppleGreen,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            if (current.matches.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = matchSearch,
                        onValueChange = { matchSearch = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Filter SDKs or signatures…", color = AmoledTextMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AmoledTextSecondary) },
                        trailingIcon = {
                            if (matchSearch.isNotEmpty()) {
                                IconButton(onClick = { matchSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = AmoledTextSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = VetoShapes.Pill,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppleOrange,
                            unfocusedBorderColor = AmoledDivider,
                            focusedTextColor = AmoledTextPrimary,
                            unfocusedTextColor = AmoledTextPrimary,
                            focusedContainerColor = AmoledSurface,
                            unfocusedContainerColor = AmoledSurface
                        )
                    )
                }
            }

            if (categoryCounts.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill(
                            label = "All (${current.matches.size})",
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null }
                        )
                        categoryCounts.entries.sortedBy { it.key.ordinal }.forEach { (cat, count) ->
                            FilterPill(
                                label = "${cat.label} ($count)",
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                            )
                        }
                    }
                }
            }

            if (current.matches.isNotEmpty() && filteredMatches.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostedGlass(shape = VetoShapes.Card)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No SDK signatures match your filter.",
                            color = AmoledTextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(filteredMatches, key = { it.signature.id }) { match ->
                    TrackerMatchCard(match)
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
        return
    }

    OfflineAppPickerScreen(
        headerText = "Scan DEX bytecode (and optional split APKs) against 66+ known ad, analytics, profiling, attribution, push, and crash SDK signatures.",
        pickButtonLabel = "Inspect APK file",
        appList = appList,
        query = query,
        onQueryChange = { query = it },
        includeSystem = settings.includeSystemApps,
        onToggleSystem = {
            settings = settings.copy(includeSystemApps = it)
            OfflinePreferencesStore.saveTrackerSettings(context, settings)
        },
        onOpenSettings = { showSettings = true },
        isBusy = isScanning,
        errorMsg = errorMsg,
        peekIcon = peekIcon,
        loadIcon = loadIcon,
        onPickFile = {
            apkPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*"))
        },
        onSelectApp = { app ->
            scope.launch {
                isScanning = true
                errorMsg = null
                selectedCategory = null
                matchSearch = ""
                val splits = if (settings.scanSplitApks) resolveSplitApkFiles(context, app.packageName) else emptyList()
                OfflineAppInspector.scanApkFileForTrackers(
                    apkFile = app.apkFile,
                    displayName = app.name,
                    packageName = app.packageName,
                    extraSplitFiles = splits,
                    maxDexSizeMb = settings.maxDexSizeMb
                )
                    .onSuccess { report = it }
                    .onFailure { errorMsg = it.message ?: "Failed to scan ${app.name}." }
                isScanning = false
            }
        }
    )
}

@Composable
private fun TrackerMatchCard(match: TrackerMatch) {
    val context = LocalContext.current
    var expanded by remember(match.signature.id) { mutableStateOf(false) }
    val accent = when (match.signature.category) {
        TrackerCategory.ADS -> AppleRed
        TrackerCategory.PROFILING -> AppleRed
        TrackerCategory.ATTRIBUTION -> AppleOrange
        TrackerCategory.ANALYTICS -> AppleBlue
        TrackerCategory.SOCIAL -> ApplePurple
        TrackerCategory.PUSH -> AppleOrange
        TrackerCategory.CRASH -> AppleGreen
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card)
            .clickable { expanded = !expanded }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.TrackChanges,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = match.signature.name,
                color = AmoledTextPrimary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = match.signature.category.label,
                color = accent,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = AmoledTextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = match.signature.note,
            color = AmoledTextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = "${match.matchedNeedle} · ${match.sources.size} DEX file(s)",
            color = AmoledTextMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(VetoShapes.Input)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "DEX Sources",
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                match.sources.forEach { src ->
                    Text(
                        text = "• $src",
                        color = AmoledTextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Copy signature",
                        color = AppleBlue,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AppleBlue.copy(alpha = 0.14f))
                            .clickable {
                                copyOfflineText(context, "SDK Needle", match.matchedNeedle, "Signature copied")
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

// ====================================================================================
// 2. EXPORTED COMPONENTS INSPECTOR
// ====================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportedComponentsScreen(
    appList: AppListState,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(OfflinePreferencesStore.loadExportedSettings(context)) }
    var showSettings by remember { mutableStateOf(false) }

    var query by remember { mutableStateOf("") }
    var componentSearch by remember { mutableStateOf("") }
    var isScanning by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf<ExportedComponentsReport?>(null) }
    var unprotectedOnly by remember { mutableStateOf(settings.defaultUnprotectedOnly) }
    var grantUriOnly by remember { mutableStateOf(false) }
    var kindFilter by remember { mutableStateOf<ComponentKind?>(null) }
    var sortMode by remember { mutableStateOf(ComponentSortMode.RISK) }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isScanning = true
                errorMsg = null
                unprotectedOnly = settings.defaultUnprotectedOnly
                grantUriOnly = false
                kindFilter = null
                componentSearch = ""
                OfflineAppInspector.inspectApkUriComponents(context, uri)
                    .onSuccess { report = it }
                    .onFailure { errorMsg = it.message ?: "Failed to read APK components." }
                isScanning = false
            }
        }
    }

    if (showSettings) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            sheetState = sheetState,
            containerColor = AmoledSurface,
            contentColor = AmoledTextPrimary,
            shape = VetoShapes.Sheet
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Exported Components Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AmoledTextPrimary
                )
                OfflineSettingSwitchRow(
                    title = "Include system apps",
                    subtitle = "Show preinstalled packages in the picker",
                    checked = settings.includeSystemApps,
                    onCheckedChange = {
                        settings = settings.copy(includeSystemApps = it)
                        OfflinePreferencesStore.saveExportedSettings(context, settings)
                    }
                )
                OfflineSettingSwitchRow(
                    title = "Default to unprotected only",
                    subtitle = "Auto-filter out permission-gated entries",
                    checked = settings.defaultUnprotectedOnly,
                    onCheckedChange = {
                        settings = settings.copy(defaultUnprotectedOnly = it)
                        unprotectedOnly = it
                        OfflinePreferencesStore.saveExportedSettings(context, settings)
                    }
                )
                OfflineSettingSwitchRow(
                    title = "Hide disabled components",
                    subtitle = "Skip components flagged enabled=false",
                    checked = settings.hideDisabledComponents,
                    onCheckedChange = {
                        settings = settings.copy(hideDisabledComponents = it)
                        OfflinePreferencesStore.saveExportedSettings(context, settings)
                    }
                )
            }
        }
    }

    if (report != null) {
        val current = report!!
        val highRiskCount = remember(current) {
            current.components.count { it.riskLevel == OfflineRiskLevel.HIGH }
        }
        val grantUriCount = remember(current) {
            current.components.count { it.grantUriPermissions }
        }
        val filtered = remember(
            current,
            unprotectedOnly,
            grantUriOnly,
            kindFilter,
            componentSearch,
            sortMode,
            settings.hideDisabledComponents
        ) {
            val q = componentSearch.trim()
            val list = current.components.filter { item ->
                (!settings.hideDisabledComponents || item.enabled) &&
                    (!unprotectedOnly || !item.isProtected) &&
                    (!grantUriOnly || item.grantUriPermissions) &&
                    (kindFilter == null || item.kind == kindFilter) &&
                    (q.isEmpty() ||
                        item.fullName.contains(q, ignoreCase = true) ||
                        item.shortName.contains(q, ignoreCase = true) ||
                        (item.permissionNote?.contains(q, ignoreCase = true) == true) ||
                        (item.authority?.contains(q, ignoreCase = true) == true) ||
                        (item.processName?.contains(q, ignoreCase = true) == true))
            }
            when (sortMode) {
                ComponentSortMode.RISK -> list.sortedWith(
                    compareByDescending<ExportedComponentItem> { it.riskLevel.ordinal }
                        .thenBy { it.isProtected }
                        .thenBy { it.kind.ordinal }
                )
                ComponentSortMode.KIND -> list.sortedWith(
                    compareBy<ExportedComponentItem> { it.kind.ordinal }
                        .thenByDescending { it.riskLevel.ordinal }
                        .thenBy { it.shortName.lowercase(Locale.US) }
                )
                ComponentSortMode.NAME -> list.sortedBy { it.shortName.lowercase(Locale.US) }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { report = null; componentSearch = "" }) {
                        Text("Pick another app", color = AppleBlue)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        current.versionName?.let { ver ->
                            Text(
                                text = "v$ver",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmoledTextMuted,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                        IconButton(onClick = {
                            copyOfflineText(
                                context = context,
                                label = "Exported Audit",
                                text = buildExportedMarkdown(current),
                                toast = "Audit copied"
                            )
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy report", tint = AppleBlue, modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = {
                            shareOfflineText(
                                context = context,
                                title = "Share Exported Components Audit",
                                text = buildExportedMarkdown(current)
                            )
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share report", tint = AppleBlue, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }

            item {
                val hasHigh = highRiskCount > 0
                val hasUnprotected = current.unprotectedCount > 0
                val (tint, accent) = when {
                    hasHigh -> TintRed to AppleRed
                    hasUnprotected -> TintOrange to AppleOrange
                    else -> TintGreen to AppleGreen
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedTintedGlass(tint, accent, VetoShapes.HeroCard)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = current.targetName,
                        color = AmoledTextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    current.packageName?.let {
                        Text(
                            text = it,
                            color = AmoledTextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniMetric("High risk", highRiskCount.toString(), if (hasHigh) AppleRed else AppleGreen)
                        MiniMetric("Unprotected", current.unprotectedCount.toString(), if (hasUnprotected) AppleOrange else AppleGreen)
                        MiniMetric("Total", current.totalExported.toString(), AmoledTextPrimary)
                        MiniMetric("Providers", current.providerCount.toString(), ApplePurple)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = componentSearch,
                    onValueChange = { componentSearch = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search name, permission, or authority…", color = AmoledTextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AmoledTextSecondary) },
                    trailingIcon = {
                        if (componentSearch.isNotEmpty()) {
                            IconButton(onClick = { componentSearch = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = AmoledTextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = VetoShapes.Pill,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppleRed,
                        unfocusedBorderColor = AmoledDivider,
                        focusedTextColor = AmoledTextPrimary,
                        unfocusedTextColor = AmoledTextPrimary,
                        focusedContainerColor = AmoledSurface,
                        unfocusedContainerColor = AmoledSurface
                    )
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill(
                            label = "Unprotected (${current.unprotectedCount})",
                            selected = unprotectedOnly,
                            onClick = { unprotectedOnly = !unprotectedOnly }
                        )
                        if (grantUriCount > 0) {
                            FilterPill(
                                label = "Grant URI ($grantUriCount)",
                                selected = grantUriOnly,
                                onClick = { grantUriOnly = !grantUriOnly }
                            )
                        }
                        FilterPill(
                            label = "All",
                            selected = kindFilter == null,
                            onClick = { kindFilter = null }
                        )
                        ComponentKind.entries.forEach { kind ->
                            val count = when (kind) {
                                ComponentKind.ACTIVITY -> current.activityCount
                                ComponentKind.SERVICE -> current.serviceCount
                                ComponentKind.RECEIVER -> current.receiverCount
                                ComponentKind.PROVIDER -> current.providerCount
                            }
                            if (count > 0) {
                                FilterPill(
                                    label = "${kind.label} ($count)",
                                    selected = kindFilter == kind,
                                    onClick = { kindFilter = if (kindFilter == kind) null else kind }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SORT",
                            color = AmoledTextMuted,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        ComponentSortMode.entries.forEach { mode ->
                            FilterPill(
                                label = mode.label,
                                selected = sortMode == mode,
                                onClick = { sortMode = mode }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostedGlass(shape = VetoShapes.Card)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No components match the current filter.",
                            color = AmoledTextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(filtered, key = { "${it.kind.name}:${it.fullName}" }) { item ->
                    ExportedComponentCard(packageName = current.packageName, item = item)
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
        return
    }

    OfflineAppPickerScreen(
        headerText = "Audit exported Activities, Services, Broadcast Receivers, and Content Providers with risk scoring, URI flags, and copyable adb test commands.",
        pickButtonLabel = "Inspect APK file",
        appList = appList,
        query = query,
        onQueryChange = { query = it },
        includeSystem = settings.includeSystemApps,
        onToggleSystem = {
            settings = settings.copy(includeSystemApps = it)
            OfflinePreferencesStore.saveExportedSettings(context, settings)
        },
        onOpenSettings = { showSettings = true },
        isBusy = isScanning,
        errorMsg = errorMsg,
        peekIcon = peekIcon,
        loadIcon = loadIcon,
        onPickFile = {
            apkPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*"))
        },
        onSelectApp = { app ->
            scope.launch {
                isScanning = true
                errorMsg = null
                unprotectedOnly = settings.defaultUnprotectedOnly
                grantUriOnly = false
                kindFilter = null
                componentSearch = ""
                OfflineAppInspector.inspectInstalledAppComponents(context, app.packageName, app.name)
                    .onSuccess { report = it }
                    .onFailure { errorMsg = it.message ?: "Failed to inspect ${app.name}." }
                isScanning = false
            }
        }
    )
}

@Composable
private fun ExportedComponentCard(packageName: String?, item: ExportedComponentItem) {
    val context = LocalContext.current
    val kindColor = when (item.kind) {
        ComponentKind.ACTIVITY -> AppleBlue
        ComponentKind.SERVICE -> AppleOrange
        ComponentKind.RECEIVER -> ApplePurple
        ComponentKind.PROVIDER -> AppleRed
    }
    val riskColor = when (item.riskLevel) {
        OfflineRiskLevel.HIGH -> AppleRed
        OfflineRiskLevel.MODERATE -> AppleOrange
        OfflineRiskLevel.LOW -> AppleGreen
    }
    val adbCommand = remember(packageName, item) {
        buildAdbCommand(packageName, item)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card)
            .clickable {
                copyOfflineText(context, "Component Name", item.fullName, "Class name copied")
            }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (item.isProtected) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
                tint = riskColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = item.shortName,
                color = AmoledTextPrimary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = item.kind.label,
                color = kindColor,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(kindColor.copy(alpha = 0.16f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
        Text(
            text = item.fullName,
            color = AmoledTextMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = item.permissionNote?.let { "Protected by $it" } ?: "No permission required (callable by any app)",
            color = if (item.isProtected) AppleGreen else riskColor,
            style = MaterialTheme.typography.bodySmall
        )
        item.authority?.let { auth ->
            Text(
                text = "Authority: $auth",
                color = AmoledTextSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }
        // Extra manifest metadata flags
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactTag(
                label = when (item.riskLevel) {
                    OfflineRiskLevel.HIGH -> "High Risk"
                    OfflineRiskLevel.MODERATE -> "Moderate"
                    OfflineRiskLevel.LOW -> "Low"
                },
                color = riskColor
            )
            if (!item.enabled) {
                CompactTag("Disabled", AmoledTextSecondary)
            }
            if (item.grantUriPermissions) {
                CompactTag("Grant URI", AppleOrange)
            }
            if (item.directBootAware) {
                CompactTag("Direct Boot", ApplePurple)
            }
            item.processName?.let { proc ->
                CompactTag("Process: $proc", AppleBlue)
            }
        }

        if (adbCommand != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(AmoledSurfaceHigh)
                        .clickable {
                            copyOfflineText(context, "ADB Command", adbCommand, "adb command copied")
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = AppleBlue, modifier = Modifier.size(13.dp))
                    Text("Copy adb", color = AppleBlue, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Tap card to copy class",
                    color = AmoledTextMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

// ====================================================================================
// SHARED HELPERS
// ====================================================================================
@Composable
private fun OfflineAppPickerScreen(
    headerText: String,
    pickButtonLabel: String,
    appList: AppListState,
    query: String,
    onQueryChange: (String) -> Unit,
    includeSystem: Boolean,
    onToggleSystem: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    isBusy: Boolean,
    errorMsg: String?,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onPickFile: () -> Unit,
    onSelectApp: (InstalledApp) -> Unit
) {
    val apps = remember(appList, query, includeSystem) {
        val base = appList.appsOrEmpty
        val q = query.trim()
        base
            .filter { includeSystem || !it.isSystem }
            .filter {
                q.isEmpty() ||
                    it.name.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
            .sortedBy { it.name.lowercase(Locale.US) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = headerText,
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AmoledSurface)
                        .border(0.6.dp, AmoledDivider, CircleShape)
                ) {
                    Icon(
                        imageVector = AppleIcons.Sliders,
                        contentDescription = "Settings",
                        tint = AmoledTextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            FlatOutlinedButton(
                text = pickButtonLabel,
                icon = Icons.Default.FolderOpen,
                onClick = onPickFile,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search installed apps…", color = AmoledTextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AmoledTextSecondary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = AmoledTextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = VetoShapes.Pill,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppleBlue,
                    unfocusedBorderColor = AmoledDivider,
                    focusedTextColor = AmoledTextPrimary,
                    unfocusedTextColor = AmoledTextPrimary,
                    focusedContainerColor = AmoledSurface,
                    unfocusedContainerColor = AmoledSurface
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterPill(label = "User apps", selected = !includeSystem, onClick = { onToggleSystem(false) })
                FilterPill(label = "Include system", selected = includeSystem, onClick = { onToggleSystem(true) })
                Spacer(Modifier.weight(1f))
                if (appList !is AppListState.Loading) {
                    Text(
                        text = "${apps.size} apps",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            errorMsg?.let { msg ->
                Text(msg, color = AppleRed, style = MaterialTheme.typography.bodySmall)
            }
        }

        when {
            isBusy -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = AppleBlue)
                    Text("Inspecting locally…", color = AmoledTextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
            }
            appList is AppListState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AppleBlue)
            }
            apps.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching apps found.",
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    OfflineAppRow(
                        app = app,
                        peekIcon = peekIcon,
                        loadIcon = loadIcon,
                        onClick = { onSelectApp(app) }
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
internal fun OfflineAppRow(
    app: InstalledApp,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit
) {
    var iconBitmap by remember(app.packageName) { mutableStateOf(peekIcon(app.packageName)) }
    LaunchedEffect(app.packageName) {
        if (iconBitmap == null) {
            iconBitmap = loadIcon(app.packageName)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap!!,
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
                    .background(TintOrange),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Android, contentDescription = null, tint = AppleOrange, modifier = Modifier.size(22.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.name,
                color = AmoledTextPrimary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${app.packageName} · ${formatFileSize(app.apkSize)}",
                color = AmoledTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AmoledChevron)
    }
}

@Composable
internal fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) AppleBlue.copy(alpha = 0.22f) else AmoledSurface
    val borderColor = if (selected) AppleBlue.copy(alpha = 0.65f) else AmoledDivider
    val textColor = if (selected) AppleBlue else AmoledTextSecondary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(0.8.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun OfflineSettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = AmoledTextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = AmoledTextSecondary,
                style = MaterialTheme.typography.bodySmall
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

@Composable
internal fun CompactTag(label: String, color: Color) {
    Text(
        text = label,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun MiniMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = value, color = color, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Text(text = label, color = AmoledTextSecondary, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
internal fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = AmoledTextSecondary,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            color = AmoledTextPrimary,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun copyOfflineText(context: Context, label: String, text: String, toast: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, toast, Toast.LENGTH_SHORT).show()
    }
}

internal fun shareOfflineText(context: Context, title: String, text: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}

private fun resolveSplitApkFiles(context: Context, packageName: String): List<File> = runCatching {
    val info = context.packageManager.getApplicationInfo(packageName, 0)
    info.splitSourceDirs
        ?.mapNotNull { path -> File(path).takeIf { it.exists() && it.canRead() } }
        .orEmpty()
}.getOrDefault(emptyList())

private fun buildAdbCommand(packageName: String?, item: ExportedComponentItem): String? {
    val pkg = packageName?.takeIf { it.isNotBlank() } ?: return null
    return when (item.kind) {
        ComponentKind.ACTIVITY -> "adb shell am start -n $pkg/${item.fullName}"
        ComponentKind.SERVICE -> "adb shell am startservice -n $pkg/${item.fullName}"
        ComponentKind.RECEIVER -> "adb shell am broadcast -n $pkg/${item.fullName}"
        ComponentKind.PROVIDER -> {
            val auth = item.authority?.substringBefore(';') ?: return null
            "adb shell content query --uri content://$auth/"
        }
    }
}

private fun buildTrackerMarkdown(report: ApkTrackerReport, score: Int, label: String): String =
    buildString {
        appendLine("# Tracker Detector Report — ${report.targetName}")
        report.packageName?.let { appendLine("**Package:** `$it`") }
        appendLine("**Privacy Score:** $score/100 ($label)")
        appendLine("**DEX Scanned:** ${report.dexCount} (${report.scanDurationMs} ms)")
        appendLine("**SDK Matches:** ${report.matches.size}")
        appendLine()
        if (report.matches.isEmpty()) {
            appendLine("No known ad, analytics, profiling, or attribution SDK signatures detected.")
        } else {
            report.matches.forEach { m ->
                appendLine("- **${m.signature.name}** (${m.signature.category.label}) — `${m.matchedNeedle}`")
                appendLine("  - ${m.signature.note}")
                appendLine("  - Sources: ${m.sources.joinToString(", ")}")
            }
        }
    }.trim()

private fun buildExportedMarkdown(report: ExportedComponentsReport): String =
    buildString {
        appendLine("# Exported Components Audit — ${report.targetName}")
        report.packageName?.let { appendLine("**Package:** `$it`") }
        report.versionName?.let { appendLine("**Version:** `$it`") }
        appendLine("**Total:** ${report.totalExported} · **Unprotected:** ${report.unprotectedCount} · **Providers:** ${report.providerCount}")
        appendLine()
        report.components.forEach { item ->
            val prot = item.permissionNote ?: "UNPROTECTED"
            appendLine("- [${item.riskLevel.label}] **${item.kind.label}** `${item.fullName}` — $prot")
            item.authority?.let { appendLine("  - Authority: `$it`") }
        }
    }.trim()
