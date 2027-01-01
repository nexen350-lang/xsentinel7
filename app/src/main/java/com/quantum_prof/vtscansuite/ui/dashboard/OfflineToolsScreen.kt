package com.quantum_prof.vtscansuite.ui.dashboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.quantum_prof.vtscansuite.offline.FileTypeInspection
import com.quantum_prof.vtscansuite.offline.FileVerdict
import com.quantum_prof.vtscansuite.offline.OfflineAppInspector
import com.quantum_prof.vtscansuite.offline.OfflineRiskLevel
import com.quantum_prof.vtscansuite.offline.OfflineUrlInspector
import com.quantum_prof.vtscansuite.offline.TrackerCategory
import com.quantum_prof.vtscansuite.offline.TrackerMatch
import com.quantum_prof.vtscansuite.offline.UrlInspectionResult
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
import com.quantum_prof.vtscansuite.ui.components.frostedGlass
import com.quantum_prof.vtscansuite.ui.components.frostedTintedGlass
import com.quantum_prof.vtscansuite.ui.theme.AmoledChevron
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurface
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextMuted
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.AppleGreen
import com.quantum_prof.vtscansuite.ui.theme.AppleOrange
import com.quantum_prof.vtscansuite.ui.theme.ApplePurple
import com.quantum_prof.vtscansuite.ui.theme.AppleRed
import com.quantum_prof.vtscansuite.ui.theme.TintBlue
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.TintOrange
import com.quantum_prof.vtscansuite.ui.theme.TintPurple
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.theme.subPageTransition
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import com.quantum_prof.vtscansuite.ui.util.pressScaleState
import com.quantum_prof.vtscansuite.ui.util.scaleOnPress
import kotlinx.coroutines.launch

enum class OfflineTool(val title: String) {
    Hub("Offline Tools"),
    TrackerDetector("Tracker Detector"),
    ExportedComponents("Exported Components"),
    UrlInspector("URL Inspector"),
    FileTypeDetector("File Type Detector")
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .frostedTintedGlass(TintPurple, ApplePurple, shape = VetoShapes.Card)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(VetoShapes.IconTile)
                    .background(ApplePurple.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = null,
                    tint = ApplePurple,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "100% On-Device · Zero API Usage",
                    color = AmoledTextPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Everything runs locally on your phone without touching VirusTotal or the internet.",
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OfflineToolGridCard(
                title = "Tracker Detector",
                subtitle = "Find ad & analytics SDKs inside APKs",
                icon = Icons.Default.TrackChanges,
                iconTint = AppleOrange,
                tileColor = TintOrange,
                onClick = { onOpenTool(OfflineTool.TrackerDetector) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            OfflineToolGridCard(
                title = "Exported Components",
                subtitle = "Audit exposed activities, services & providers",
                icon = Icons.Default.Security,
                iconTint = AppleRed,
                tileColor = TintRed,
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
                subtitle = "Spot spoofing & strip tracking params",
                icon = Icons.Default.Link,
                iconTint = AppleBlue,
                tileColor = TintBlue,
                onClick = { onOpenTool(OfflineTool.UrlInspector) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            OfflineToolGridCard(
                title = "File Type Detector",
                subtitle = "Check magic bytes & disguised extensions",
                icon = Icons.Default.Description,
                iconTint = AppleGreen,
                tileColor = TintGreen,
                onClick = { onOpenTool(OfflineTool.FileTypeDetector) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun OfflineToolGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    tileColor: Color,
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
                    .background(tileColor),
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    color = AmoledTextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ====================================================================================
// 1. OFFLINE TRACKER & AD SDK DETECTOR
// ====================================================================================
@Composable
private fun TrackerDetectorScreen(
    appList: AppListState,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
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
                OfflineAppInspector.scanApkUriForTrackers(context, uri)
                    .onSuccess { report = it }
                    .onFailure { errorMsg = it.message ?: "Failed to inspect APK file." }
                isScanning = false
            }
        }
    }

    if (report != null) {
        val current = report!!
        val filteredMatches = remember(current, selectedCategory) {
            if (selectedCategory == null) current.matches
            else current.matches.filter { it.signature.category == selectedCategory }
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
                    TextButton(onClick = { report = null; selectedCategory = null }) {
                        Text("Pick another app", color = AppleBlue)
                    }
                    Text(
                        text = "${current.dexCount} DEX · ${current.scanDurationMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmoledTextMuted
                    )
                }
            }

            item {
                val foundCount = current.matches.size
                val tint = if (foundCount == 0) TintGreen else TintOrange
                val accent = if (foundCount == 0) AppleGreen else AppleOrange
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedTintedGlass(tint, accent, VetoShapes.Card)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (foundCount == 0) Icons.Default.VerifiedUser else Icons.Default.TrackChanges,
                            contentDescription = null,
                            tint = accent
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = current.targetName,
                                color = AmoledTextPrimary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            current.packageName?.let { pkg ->
                                Text(
                                    text = pkg,
                                    color = AmoledTextSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Text(
                        text = if (foundCount == 0) {
                            "No known ad, analytics, or attribution SDK signatures detected."
                        } else {
                            "$foundCount tracker / ad SDK signature(s) found inside this APK."
                        },
                        color = if (foundCount == 0) AppleGreen else AmoledTextPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (current.skippedOversizedDex > 0) {
                        Text(
                            text = "Skipped ${current.skippedOversizedDex} oversized DEX entry (>24 MB).",
                            color = AmoledTextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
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

            items(filteredMatches, key = { it.signature.id }) { match ->
                TrackerMatchCard(match)
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
        return
    }

    OfflineAppPickerScreen(
        headerText = "Pick an installed app or local .apk file to scan its DEX bytecode for ad networks, analytics, attribution, and profiling SDKs.",
        pickButtonLabel = "Inspect APK file",
        appList = appList,
        query = query,
        onQueryChange = { query = it },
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
                OfflineAppInspector.scanApkFileForTrackers(app.apkFile, app.name, app.packageName)
                    .onSuccess { report = it }
                    .onFailure { errorMsg = it.message ?: "Failed to scan ${app.name}." }
                isScanning = false
            }
        }
    )
}

@Composable
private fun TrackerMatchCard(match: TrackerMatch) {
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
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
        }
        Text(
            text = match.signature.note,
            color = AmoledTextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = "${match.matchedNeedle} · ${match.sources.joinToString(", ")}",
            color = AmoledTextMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ====================================================================================
// 2. EXPORTED COMPONENTS INSPECTOR
// ====================================================================================
@Composable
private fun ExportedComponentsScreen(
    appList: AppListState,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var isScanning by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf<ExportedComponentsReport?>(null) }
    var unprotectedOnly by remember { mutableStateOf(false) }
    var kindFilter by remember { mutableStateOf<ComponentKind?>(null) }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isScanning = true
                errorMsg = null
                unprotectedOnly = false
                kindFilter = null
                OfflineAppInspector.inspectApkUriComponents(context, uri)
                    .onSuccess { report = it }
                    .onFailure { errorMsg = it.message ?: "Failed to read APK components." }
                isScanning = false
            }
        }
    }

    if (report != null) {
        val current = report!!
        val filtered = remember(current, unprotectedOnly, kindFilter) {
            current.components.filter { item ->
                (!unprotectedOnly || !item.isProtected) &&
                    (kindFilter == null || item.kind == kindFilter)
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
                    TextButton(onClick = { report = null }) {
                        Text("Pick another app", color = AppleBlue)
                    }
                    current.versionName?.let { ver ->
                        Text(
                            text = "v$ver",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmoledTextMuted
                        )
                    }
                }
            }

            item {
                val hasUnprotected = current.unprotectedCount > 0
                val tint = if (hasUnprotected) TintOrange else TintGreen
                val accent = if (hasUnprotected) AppleOrange else AppleGreen
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedTintedGlass(tint, accent, VetoShapes.Card)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = current.targetName,
                        color = AmoledTextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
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
                        MiniMetric("Exported", current.totalExported.toString(), AmoledTextPrimary)
                        MiniMetric(
                            "Unprotected",
                            current.unprotectedCount.toString(),
                            if (hasUnprotected) AppleOrange else AppleGreen
                        )
                        MiniMetric("Providers", current.providerCount.toString(), ApplePurple)
                    }
                }
            }

            item {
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
                    ExportedComponentCard(item)
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
        return
    }

    OfflineAppPickerScreen(
        headerText = "Inspect which Activities, Services, Broadcast Receivers, and Content Providers are exported to other apps — and whether they require a permission.",
        pickButtonLabel = "Inspect APK file",
        appList = appList,
        query = query,
        onQueryChange = { query = it },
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
                unprotectedOnly = false
                kindFilter = null
                OfflineAppInspector.inspectInstalledAppComponents(context, app.packageName, app.name)
                    .onSuccess { report = it }
                    .onFailure { errorMsg = it.message ?: "Failed to inspect ${app.name}." }
                isScanning = false
            }
        }
    )
}

@Composable
private fun ExportedComponentCard(item: ExportedComponentItem) {
    val kindColor = when (item.kind) {
        ComponentKind.ACTIVITY -> AppleBlue
        ComponentKind.SERVICE -> AppleOrange
        ComponentKind.RECEIVER -> ApplePurple
        ComponentKind.PROVIDER -> AppleRed
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card)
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
                tint = if (item.isProtected) AppleGreen else AppleOrange,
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
            color = if (item.isProtected) AppleGreen else AppleOrange,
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
    }
}

// ====================================================================================
// 3. OFFLINE URL INSPECTOR & TRACKING CLEANER
// ====================================================================================
@Composable
private fun OfflineUrlInspectorScreen() {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<UrlInspectionResult?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Analyze links safely without opening them or contacting any server. Detects spoofing, shorteners, direct IPs, risky downloads, and strips tracking parameters.",
            color = AmoledTextSecondary,
            style = MaterialTheme.typography.bodySmall
        )

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Paste URL, e.g. https://example.com?utm_source=x", color = AmoledTextMuted) },
            singleLine = false,
            maxLines = 4,
            trailingIcon = {
                if (input.isNotEmpty()) {
                    IconButton(onClick = { input = ""; result = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = AmoledTextSecondary)
                    }
                }
            },
            shape = VetoShapes.Input,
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
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlatOutlinedButton(
                text = "Paste",
                icon = Icons.Default.ContentPaste,
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clipText = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
                    if (!clipText.isNullOrBlank()) {
                        input = clipText.trim()
                        result = OfflineUrlInspector.inspect(input)
                    } else {
                        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (input.isNotBlank()) {
                        result = OfflineUrlInspector.inspect(input)
                    }
                },
                enabled = input.isNotBlank(),
                shape = VetoShapes.Button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppleBlue,
                    contentColor = AmoledTextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Analyze offline", fontWeight = FontWeight.Medium)
            }
        }

        result?.let { info ->
            val (tint, accent) = when (info.riskLevel) {
                OfflineRiskLevel.HIGH -> TintRed to AppleRed
                OfflineRiskLevel.MODERATE -> TintOrange to AppleOrange
                OfflineRiskLevel.LOW -> TintGreen to AppleGreen
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedTintedGlass(tint, accent, VetoShapes.Card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when (info.riskLevel) {
                            OfflineRiskLevel.LOW -> Icons.Default.VerifiedUser
                            else -> Icons.Default.Warning
                        },
                        contentDescription = null,
                        tint = accent
                    )
                    Text(
                        text = info.riskLevel.label,
                        color = accent,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "Host: ${info.host.ifBlank { "—" }} · Scheme: ${info.scheme.uppercase()}" +
                        (info.port?.let { " · Port: $it" } ?: ""),
                    color = AmoledTextPrimary,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
            }

            if (info.removedTrackers.isNotEmpty() || info.cleanedUrl != info.normalized) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(shape = VetoShapes.Card)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Cleaned URL (${info.removedTrackers.size} tracker param(s) stripped)",
                        color = AppleGreen,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = info.cleanedUrl,
                        color = AmoledTextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                    FlatOutlinedButton(
                        text = "Copy clean URL",
                        icon = Icons.Default.ContentCopy,
                        contentColor = AppleGreen,
                        borderColor = AppleGreen.copy(alpha = 0.45f),
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Clean URL", info.cleanedUrl))
                            Toast.makeText(context, "Clean URL copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (info.findings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(shape = VetoShapes.Card)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "No suspicious URL patterns or tracking parameters found locally.",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Findings (${info.findings.size})",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    info.findings.forEach { finding ->
                        val fColor = when (finding.severity) {
                            OfflineRiskLevel.HIGH -> AppleRed
                            OfflineRiskLevel.MODERATE -> AppleOrange
                            OfflineRiskLevel.LOW -> AppleBlue
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .frostedGlass(shape = VetoShapes.Card)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = finding.title,
                                color = fColor,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = finding.detail,
                                color = AmoledTextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

// ====================================================================================
// 4. MAGIC BYTES & FILE TYPE DETECTOR
// ====================================================================================
@Composable
private fun OfflineFileTypeDetectorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isInspecting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var inspection by remember { mutableStateOf<FileTypeInspection?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isInspecting = true
                errorMsg = null
                OfflineAppInspector.inspectUriFileType(context, uri)
                    .onSuccess { inspection = it }
                    .onFailure { errorMsg = it.message ?: "Unable to inspect file." }
                isInspecting = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Reads the file's magic-byte header locally (no full upload or copy) to reveal its true format, detect disguised extensions, double extensions, and hidden Unicode spoofing.",
            color = AmoledTextSecondary,
            style = MaterialTheme.typography.bodySmall
        )

        Button(
            onClick = { filePicker.launch(arrayOf("*/*")) },
            enabled = !isInspecting,
            shape = VetoShapes.Button,
            colors = ButtonDefaults.buttonColors(
                containerColor = AppleBlue,
                contentColor = AmoledTextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (isInspecting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = AmoledTextPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Select any file", fontWeight = FontWeight.Medium)
            }
        }

        errorMsg?.let { msg ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedTintedGlass(TintRed, AppleRed, VetoShapes.Card)
                    .padding(14.dp)
            ) {
                Text(msg, color = AppleRed, style = MaterialTheme.typography.bodySmall)
            }
        }

        inspection?.let { info ->
            val (tint, accent) = when (info.verdict) {
                FileVerdict.MATCH -> TintGreen to AppleGreen
                FileVerdict.NO_EXTENSION -> TintBlue to AppleBlue
                FileVerdict.MISMATCH -> TintOrange to AppleOrange
                FileVerdict.SPOOFED -> TintRed to AppleRed
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedTintedGlass(tint, accent, VetoShapes.Card)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = when (info.verdict) {
                            FileVerdict.MATCH -> Icons.Default.VerifiedUser
                            FileVerdict.NO_EXTENSION -> Icons.Default.Shield
                            else -> Icons.Default.Warning
                        },
                        contentDescription = null,
                        tint = accent
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info.detected.shortName,
                            color = accent,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = info.detected.description,
                            color = AmoledTextPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Text(
                    text = info.verdict.label,
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailLine("Filename", info.fileName)
                DetailLine("Claimed extension", info.claimedExtension?.let { ".$it" } ?: "None")
                DetailLine("MIME type", info.detected.mimeType)
                DetailLine("Category", info.detected.category)
                DetailLine("File size", formatFileSize(info.fileSizeBytes))
                if (info.isZipContainer) {
                    DetailLine("Container", "ZIP archive structure inspected")
                }
            }

            if (info.warnings.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedTintedGlass(TintRed, AppleRed, VetoShapes.Card)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Warnings",
                        color = AppleRed,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    info.warnings.forEach { warning ->
                        Text(
                            text = "• $warning",
                            color = AmoledTextPrimary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Header Hex Dump (first 48 bytes)",
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = info.hexDump,
                    color = AppleBlue,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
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
    isBusy: Boolean,
    errorMsg: String?,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onPickFile: () -> Unit,
    onSelectApp: (InstalledApp) -> Unit
) {
    val apps = remember(appList, query) {
        val base = appList.appsOrEmpty
        val q = query.trim()
        if (q.isEmpty()) base
        else base.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.packageName.contains(q, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = headerText,
                color = AmoledTextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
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
                shape = VetoShapes.Input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppleBlue,
                    unfocusedBorderColor = AmoledDivider,
                    focusedTextColor = AmoledTextPrimary,
                    unfocusedTextColor = AmoledTextPrimary,
                    focusedContainerColor = AmoledSurface,
                    unfocusedContainerColor = AmoledSurface
                )
            )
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
private fun OfflineAppRow(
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
private fun FilterPill(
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
            maxLines = 1
        )
    }
}

@Composable
private fun MiniMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = value, color = color, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(text = label, color = AmoledTextSecondary, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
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
