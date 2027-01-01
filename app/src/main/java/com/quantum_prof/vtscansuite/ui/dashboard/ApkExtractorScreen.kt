package com.quantum_prof.vtscansuite.ui.dashboard

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import com.quantum_prof.vtscansuite.offline.ApkExtractorInspector
import com.quantum_prof.vtscansuite.offline.ApkExtractorSettings
import com.quantum_prof.vtscansuite.offline.ApkFileNameTemplate
import com.quantum_prof.vtscansuite.offline.ApkMetadata
import com.quantum_prof.vtscansuite.offline.BatchExtractSummary
import com.quantum_prof.vtscansuite.offline.ExtractedApkResult
import com.quantum_prof.vtscansuite.offline.FileHashes
import com.quantum_prof.vtscansuite.offline.OfflinePreferencesStore
import com.quantum_prof.vtscansuite.ui.components.AppleCircleIconBadge
import com.quantum_prof.vtscansuite.ui.components.AppleIcons
import com.quantum_prof.vtscansuite.ui.components.FlatButton
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
import com.quantum_prof.vtscansuite.ui.components.Pill
import com.quantum_prof.vtscansuite.ui.components.frostedGlass
import com.quantum_prof.vtscansuite.ui.components.frostedTintedGlass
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
import com.quantum_prof.vtscansuite.ui.theme.TintPurple
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ApkExtractorScreen(
    appList: AppListState,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(OfflinePreferencesStore.loadApkExtractorSettings(context)) }
    var showSettings by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var batchMode by remember { mutableStateOf(false) }
    var selectedPackages by remember { mutableStateOf(setOf<String>()) }
    var isBatchRunning by remember { mutableStateOf(false) }
    var batchCompleted by remember { mutableIntStateOf(0) }
    var batchTotal by remember { mutableIntStateOf(0) }
    var batchCurrentName by remember { mutableStateOf("") }
    var batchSummary by remember { mutableStateOf<BatchExtractSummary?>(null) }

    var selectedApp by remember { mutableStateOf<InstalledApp?>(null) }
    var selectedMeta by remember { mutableStateOf<ApkMetadata?>(null) }
    var isInspecting by remember { mutableStateOf(false) }
    var inspectError by remember { mutableStateOf<String?>(null) }

    val apps = remember(appList, searchQuery, settings.includeSystemApps) {
        val base = appList.appsOrEmpty
        val q = searchQuery.trim()
        base
            .filter { settings.includeSystemApps || !it.isSystem }
            .filter {
                q.isEmpty() ||
                    it.name.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
            .sortedBy { it.name.lowercase(Locale.US) }
    }

    if (showSettings) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var folderDraft by remember(settings.subfolderName) { mutableStateOf(settings.subfolderName) }
        ModalBottomSheet(
            onDismissRequest = {
                val safeFolder = folderDraft.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "Sentinel" }
                settings = settings.copy(subfolderName = safeFolder)
                OfflinePreferencesStore.saveApkExtractorSettings(context, settings)
                showSettings = false
            },
            sheetState = sheetState,
            containerColor = AmoledSurface,
            contentColor = AmoledTextPrimary,
            shape = VetoShapes.Sheet
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "APK Extractor Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AmoledTextPrimary
                )
                OfflineSettingSwitchRow(
                    title = "Include system apps",
                    subtitle = "Show preinstalled packages in the list",
                    checked = settings.includeSystemApps,
                    onCheckedChange = {
                        settings = settings.copy(includeSystemApps = it)
                        OfflinePreferencesStore.saveApkExtractorSettings(context, settings)
                    }
                )
                OfflineSettingSwitchRow(
                    title = "Export splits as .apks bundle",
                    subtitle = "Bundle base + split APKs into one ZIP archive",
                    checked = settings.exportSplitsAsBundle,
                    onCheckedChange = {
                        settings = settings.copy(exportSplitsAsBundle = it)
                        OfflinePreferencesStore.saveApkExtractorSettings(context, settings)
                    }
                )
                OfflineSettingSwitchRow(
                    title = "Auto-compute hashes",
                    subtitle = "Calculate MD5, SHA-1 & SHA-256 on open",
                    checked = settings.autoComputeHashes,
                    onCheckedChange = {
                        settings = settings.copy(autoComputeHashes = it)
                        OfflinePreferencesStore.saveApkExtractorSettings(context, settings)
                    }
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "FILENAME TEMPLATE",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ApkFileNameTemplate.entries.forEach { tpl ->
                            FilterPill(
                                label = tpl.label,
                                selected = settings.fileNameTemplate == tpl,
                                onClick = {
                                    settings = settings.copy(fileNameTemplate = tpl)
                                    OfflinePreferencesStore.saveApkExtractorSettings(context, settings)
                                }
                            )
                        }
                    }
                    Text(
                        text = "Example: ${settings.fileNameTemplate.example}.${if (settings.exportSplitsAsBundle) "apks" else "apk"}",
                        color = AmoledTextMuted,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "DOWNLOADS SUBFOLDER",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Sentinel", "APKBackups", "AndroidApps").forEach { preset ->
                            FilterPill(
                                label = preset,
                                selected = folderDraft == preset,
                                onClick = { folderDraft = preset }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = folderDraft,
                        onValueChange = { folderDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Custom folder inside Downloads/") },
                        singleLine = true,
                        shape = VetoShapes.Input,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ApplePurple,
                            unfocusedBorderColor = AmoledDivider,
                            focusedTextColor = AmoledTextPrimary,
                            unfocusedTextColor = AmoledTextPrimary,
                            focusedContainerColor = AmoledSurfaceHigh,
                            unfocusedContainerColor = AmoledSurfaceHigh
                        )
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "Inspect X.509 signing certs, MD5/SHA-1/SHA-256 hashes, flags, and extract base .apk or full .apks split bundles to Downloads/${settings.subfolderName}.",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showSettings = true },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AmoledSurface)
                            .border(0.6.dp, AmoledDivider, CircleShape)
                    ) {
                        Icon(AppleIcons.Sliders, contentDescription = "Settings", tint = AmoledTextPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search installed apps…", color = AmoledTextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AmoledTextSecondary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = AmoledTextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = VetoShapes.Pill,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ApplePurple,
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
                    FilterPill(
                        label = "User",
                        selected = !settings.includeSystemApps,
                        onClick = {
                            settings = settings.copy(includeSystemApps = false)
                            OfflinePreferencesStore.saveApkExtractorSettings(context, settings)
                        }
                    )
                    FilterPill(
                        label = "System",
                        selected = settings.includeSystemApps,
                        onClick = {
                            settings = settings.copy(includeSystemApps = true)
                            OfflinePreferencesStore.saveApkExtractorSettings(context, settings)
                        }
                    )
                    FilterPill(
                        label = if (batchMode) "Cancel batch" else "Batch select",
                        selected = batchMode,
                        onClick = {
                            if (!isBatchRunning) {
                                batchMode = !batchMode
                                selectedPackages = emptySet()
                                batchSummary = null
                            }
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    if (appList !is AppListState.Loading) {
                        Text(
                            text = "${apps.size}",
                            color = AmoledTextSecondary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                // Batch progress card
                if (isBatchRunning) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostedTintedGlass(TintPurple, ApplePurple, VetoShapes.Card)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Extracting $batchCompleted/$batchTotal: $batchCurrentName",
                            color = AmoledTextPrimary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { if (batchTotal > 0) batchCompleted.toFloat() / batchTotal else 0f },
                            color = ApplePurple,
                            trackColor = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }

                // Batch completion summary
                batchSummary?.let { summary ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostedTintedGlass(TintGreen, AppleGreen, VetoShapes.Card)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Done, contentDescription = null, tint = AppleGreen, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Batch done: ${summary.succeeded} saved" +
                                    if (summary.failed > 0) " · ${summary.failed} failed" else "",
                                color = AppleGreen,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${formatFileSize(summary.totalBytes)} → ${summary.folderLabel}",
                                color = AmoledTextPrimary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = { batchSummary = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = AmoledTextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            when {
                appList is AppListState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ApplePurple)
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
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 6.dp,
                        bottom = if (batchMode) 96.dp else 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        if (batchMode) {
                            val checked = app.packageName in selectedPackages
                            SelectableAppRow(
                                app = app,
                                selected = checked,
                                peekIcon = peekIcon,
                                loadIcon = loadIcon,
                                onToggle = {
                                    if (!isBatchRunning) {
                                        selectedPackages = if (checked) {
                                            selectedPackages - app.packageName
                                        } else {
                                            selectedPackages + app.packageName
                                        }
                                    }
                                }
                            )
                        } else {
                            OfflineAppRow(
                                app = app,
                                peekIcon = peekIcon,
                                loadIcon = loadIcon,
                                onClick = {
                                    selectedApp = app
                                    selectedMeta = null
                                    inspectError = null
                                    isInspecting = true
                                    scope.launch {
                                        val res = ApkExtractorInspector.inspectApk(context, app)
                                        isInspecting = false
                                        res.onSuccess { selectedMeta = it }
                                            .onFailure { inspectError = it.message ?: "Could not inspect APK." }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Floating batch action bar
        if (batchMode && !isBatchRunning) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .fillMaxWidth()
                    .frostedTintedGlass(TintPurple, ApplePurple, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (selectedPackages.size == apps.size && apps.isNotEmpty()) "Clear all" else "Select all",
                    color = AppleBlue,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        selectedPackages = if (selectedPackages.size == apps.size) {
                            emptySet()
                        } else {
                            apps.map { it.packageName }.toSet()
                        }
                    }
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selectedPackages.isNotEmpty()) ApplePurple else AmoledSurfaceHigh)
                        .clickable(enabled = selectedPackages.isNotEmpty()) {
                            val chosen = apps.filter { it.packageName in selectedPackages }
                            if (chosen.isEmpty()) return@clickable
                            isBatchRunning = true
                            batchSummary = null
                            batchCompleted = 0
                            batchTotal = chosen.size
                            batchCurrentName = chosen.first().name
                            scope.launch {
                                val summary = ApkExtractorInspector.batchSaveApksToDownloads(
                                    context = context,
                                    apps = chosen,
                                    settings = settings
                                ) { done, total, name ->
                                    batchCompleted = done
                                    batchTotal = total
                                    batchCurrentName = name
                                }
                                isBatchRunning = false
                                batchSummary = summary
                                batchMode = false
                                selectedPackages = emptySet()
                                Toast.makeText(
                                    context,
                                    "Saved ${summary.succeeded} app(s) to ${summary.folderLabel}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "Extract ${selectedPackages.size} APK(s)",
                        color = if (selectedPackages.isNotEmpty()) AmoledTextPrimary else AmoledTextMuted,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    val activeApp = selectedApp
    if (activeApp != null) {
        ApkDetailSheet(
            app = activeApp,
            metadata = selectedMeta,
            settings = settings,
            isInspecting = isInspecting,
            inspectError = inspectError,
            peekIcon = peekIcon,
            loadIcon = loadIcon,
            onDismiss = {
                selectedApp = null
                selectedMeta = null
                inspectError = null
            }
        )
    }
}

@Composable
private fun SelectableAppRow(
    app: InstalledApp,
    selected: Boolean,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onToggle: () -> Unit
) {
    var iconBitmap by remember(app.packageName) { mutableStateOf(peekIcon(app.packageName)) }
    LaunchedEffect(app.packageName) {
        if (iconBitmap == null) iconBitmap = loadIcon(app.packageName)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selected) Modifier.frostedTintedGlass(TintPurple, ApplePurple, VetoShapes.Card)
                else Modifier.frostedGlass(shape = VetoShapes.Card)
            )
            .clickable(onClick = onToggle)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) ApplePurple else AmoledTextMuted,
            modifier = Modifier.size(22.dp)
        )
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap!!,
                contentDescription = null,
                modifier = Modifier
                    .size(38.dp)
                    .clip(VetoShapes.IconTile)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(VetoShapes.IconTile)
                    .background(TintPurple),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Android, contentDescription = null, tint = ApplePurple, modifier = Modifier.size(20.dp))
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApkDetailSheet(
    app: InstalledApp,
    metadata: ApkMetadata?,
    settings: ApkExtractorSettings,
    isInspecting: Boolean,
    inspectError: String?,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var iconBitmap by remember(app.packageName) { mutableStateOf(peekIcon(app.packageName)) }
    LaunchedEffect(app.packageName) {
        if (iconBitmap == null) iconBitmap = loadIcon(app.packageName)
    }

    var hashes by remember(app.packageName) { mutableStateOf<FileHashes?>(null) }
    var isHashing by remember(app.packageName) { mutableStateOf(false) }
    var isSaving by remember(app.packageName) { mutableStateOf(false) }
    var isSharing by remember(app.packageName) { mutableStateOf(false) }
    var exportAsBundle by remember(app.packageName, settings.exportSplitsAsBundle) {
        mutableStateOf(settings.exportSplitsAsBundle)
    }
    var savedResult by remember(app.packageName) { mutableStateOf<ExtractedApkResult?>(null) }
    var actionError by remember(app.packageName) { mutableStateOf<String?>(null) }

    LaunchedEffect(metadata, settings.autoComputeHashes) {
        if (metadata != null && settings.autoComputeHashes && hashes == null && !isHashing) {
            isHashing = true
            ApkExtractorInspector.computeMultiHashes(metadata.apkFile)
                .onSuccess { hashes = it }
            isHashing = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AmoledSurface,
        contentColor = AmoledTextPrimary,
        shape = VetoShapes.Sheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val bmp = iconBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                    )
                } else {
                    AppleCircleIconBadge(
                        icon = AppleIcons.ArchiveBox,
                        iconTint = AmoledTextPrimary,
                        containerColor = ApplePurple,
                        size = 52.dp,
                        iconSize = 26.dp
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = AmoledTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when {
                isInspecting -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ApplePurple)
                }

                inspectError != null -> Text(
                    text = inspectError,
                    color = AppleRed,
                    style = MaterialTheme.typography.bodyMedium
                )

                metadata != null -> {
                    // Rich flag pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Pill(text = "v${metadata.versionName}", container = TintPurple, content = ApplePurple)
                        if (metadata.splitApkFiles.isNotEmpty()) {
                            Pill(
                                text = "Split (${metadata.splitApkFiles.size + 1})",
                                container = TintOrange,
                                content = AppleOrange
                            )
                        }
                        if (metadata.isDebuggable) {
                            Pill(text = "Debuggable", container = TintRed, content = AppleRed)
                        }
                        if (metadata.allowBackup) {
                            Pill(text = "AllowBackup", container = TintOrange, content = AppleOrange)
                        }
                        if (metadata.isTestOnly) {
                            Pill(text = "TestOnly", container = TintRed, content = AppleRed)
                        }
                        if (!metadata.enabled) {
                            Pill(text = "Disabled", container = AmoledSurfaceHigh, content = AmoledTextSecondary)
                        }
                    }

                    // Metadata card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostedGlass(shape = VetoShapes.Card)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetaRow("Base APK size", formatFileSize(metadata.apkSizeBytes))
                        if (metadata.splitApkFiles.isNotEmpty()) {
                            MetaRow("Total bundle", formatFileSize(metadata.totalBundleSizeBytes))
                        }
                        MetaRow("Version code", metadata.versionCode.toString())
                        val sdkLine = buildString {
                            append("Min ${metadata.minSdk} · Target ${metadata.targetSdk}")
                            if (metadata.compileSdk > 0) append(" · Compile ${metadata.compileSdk}")
                        }
                        MetaRow("SDK range", sdkLine)
                        MetaRow("Installer", metadata.installerSource)
                        MetaRow(
                            "ABIs",
                            if (metadata.abis.isEmpty()) "Pure DEX / Universal" else metadata.abis.joinToString(", ")
                        )
                        MetaRow("Permissions", "${metadata.permissionCount} requested")
                        MetaRow("Installed", formatDateTime(metadata.firstInstallTimeMs))
                        MetaRow("Updated", formatDateTime(metadata.lastUpdateTimeMs))
                    }

                    // Signing Certificate card
                    metadata.signingCert?.let { cert ->
                        val certTint = if (cert.isExpired || cert.isDebugCert) TintRed else TintGreen
                        val certAccent = if (cert.isExpired || cert.isDebugCert) AppleRed else AppleGreen
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .frostedTintedGlass(certTint, certAccent, VetoShapes.Card)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Signing Certificate",
                                    color = AmoledTextPrimary,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                CompactTag(cert.signingSchemeLabel, certAccent)
                            }
                            if (cert.isExpired || cert.isDebugCert) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = AppleRed, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = buildList {
                                            if (cert.isDebugCert) add("Signed with Android Debug certificate")
                                            if (cert.isExpired) add("Certificate has expired")
                                        }.joinToString(" · "),
                                        color = AppleRed,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            MetaRow("Subject", cert.subject)
                            MetaRow("Issuer", cert.issuer)
                            MetaRow("Algorithm", cert.signatureAlgorithm)
                            MetaRow("Valid", "${formatDateOnly(cert.validFromMs)} → ${formatDateOnly(cert.validUntilMs)}")
                            CopyableHashRow("Cert SHA-256", cert.sha256Fingerprint)
                            CopyableHashRow("Cert SHA-1", cert.sha1Fingerprint)
                        }
                    }

                    // Multi-Hash card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostedGlass(shape = VetoShapes.Card)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Base APK Hashes",
                                color = AmoledTextPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (hashes == null) {
                                when {
                                    isHashing -> CircularProgressIndicator(
                                        color = ApplePurple,
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    else -> Text(
                                        text = "Compute",
                                        color = ApplePurple,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(ApplePurple.copy(alpha = 0.16f))
                                            .clickable {
                                                isHashing = true
                                                actionError = null
                                                scope.launch {
                                                    val res = ApkExtractorInspector.computeMultiHashes(metadata.apkFile)
                                                    isHashing = false
                                                    res.onSuccess { hashes = it }
                                                        .onFailure { actionError = it.message }
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        hashes?.let { h ->
                            CopyableHashRow("MD5", h.md5)
                            CopyableHashRow("SHA-1", h.sha1)
                            CopyableHashRow("SHA-256", h.sha256)
                        } ?: Text(
                            text = "Single-pass local MD5, SHA-1, and SHA-256 checksums.",
                            color = AmoledTextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    // Split bundle toggle
                    if (metadata.splitApkFiles.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "EXPORT FORMAT",
                                color = AmoledTextSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterPill(
                                    label = "Full .apks bundle (${metadata.splitApkFiles.size + 1})",
                                    selected = exportAsBundle,
                                    onClick = { exportAsBundle = true }
                                )
                                FilterPill(
                                    label = "Base .apk only",
                                    selected = !exportAsBundle,
                                    onClick = { exportAsBundle = false }
                                )
                            }
                        }
                    }

                    // Saved banner
                    savedResult?.let { res ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .frostedTintedGlass(TintGreen, AppleGreen, VetoShapes.Input)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Done, contentDescription = null, tint = AppleGreen, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (if (res.isBundle) "Bundle saved" else "APK saved") + " (${formatFileSize(res.sizeBytes)})",
                                    color = AppleGreen,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = res.locationLabel,
                                    color = AmoledTextPrimary,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    actionError?.let { err ->
                        Text(text = err, color = AppleRed, style = MaterialTheme.typography.bodySmall)
                    }

                    val willBundle = exportAsBundle && metadata.splitApkFiles.isNotEmpty()
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlatButton(
                            text = when {
                                isSaving -> if (willBundle) "Building .apks bundle…" else "Saving APK…"
                                willBundle -> "Save .apks bundle to Downloads"
                                else -> "Save .apk to Downloads"
                            },
                            icon = Icons.Default.Download,
                            enabled = !isSaving && !isSharing,
                            onClick = {
                                isSaving = true
                                actionError = null
                                scope.launch {
                                    val res = ApkExtractorInspector.saveApkToDownloads(
                                        context = context,
                                        metadata = metadata,
                                        settings = settings,
                                        asBundle = willBundle
                                    )
                                    isSaving = false
                                    res.onSuccess {
                                        savedResult = it
                                        Toast.makeText(context, "Saved to ${it.locationLabel}", Toast.LENGTH_LONG).show()
                                    }.onFailure {
                                        actionError = it.message ?: "Failed to save file."
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlatOutlinedButton(
                            text = when {
                                isSharing -> "Preparing share…"
                                willBundle -> "Share .apks bundle"
                                else -> "Share .apk file"
                            },
                            icon = Icons.Default.Share,
                            enabled = !isSaving && !isSharing,
                            onClick = {
                                isSharing = true
                                actionError = null
                                scope.launch {
                                    val res = ApkExtractorInspector.prepareShareApkUri(
                                        context = context,
                                        metadata = metadata,
                                        settings = settings,
                                        asBundle = willBundle
                                    )
                                    isSharing = false
                                    res.onSuccess { (uri, fileName, mimeType) ->
                                        runCatching {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = mimeType
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_TITLE, fileName)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share $fileName"))
                                        }.onFailure {
                                            actionError = it.message ?: "No app available to share file."
                                        }
                                    }.onFailure {
                                        actionError = it.message ?: "Failed to prepare file for sharing."
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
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
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun formatDateTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return "—"
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(epochMillis))
    }.getOrDefault("—")
}

private fun formatDateOnly(epochMillis: Long): String {
    if (epochMillis <= 0L) return "—"
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(epochMillis))
    }.getOrDefault("—")
}
