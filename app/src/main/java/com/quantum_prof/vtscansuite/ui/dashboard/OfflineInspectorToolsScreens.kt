package com.quantum_prof.vtscansuite.ui.dashboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantum_prof.vtscansuite.offline.FileTypeInspection
import com.quantum_prof.vtscansuite.offline.FileVerdict
import com.quantum_prof.vtscansuite.offline.OfflineAppInspector
import com.quantum_prof.vtscansuite.offline.OfflineFileTypeDetector
import com.quantum_prof.vtscansuite.offline.OfflinePreferencesStore
import com.quantum_prof.vtscansuite.offline.OfflineRiskLevel
import com.quantum_prof.vtscansuite.offline.OfflineUrlInspector
import com.quantum_prof.vtscansuite.offline.UrlInspectionResult
import com.quantum_prof.vtscansuite.ui.components.AppleIcons
import com.quantum_prof.vtscansuite.ui.components.FlatButton
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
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
import com.quantum_prof.vtscansuite.ui.theme.TintBlue
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.TintOrange
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// ====================================================================================
// 3. OFFLINE URL INSPECTOR & TRACKING CLEANER
// ====================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OfflineUrlInspectorScreen(
    onCheckTrustOnline: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(OfflinePreferencesStore.loadUrlSettings(context)) }
    var recents by remember { mutableStateOf(OfflinePreferencesStore.loadRecentUrls(context)) }
    var showSettings by remember { mutableStateOf(false) }

    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<UrlInspectionResult?>(null) }

    fun runInspect(targetUrl: String) {
        val trimmed = targetUrl.trim()
        if (trimmed.isBlank()) return
        val extraParams = settings.customTrackingParams
            .split(',', ';', ' ')
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotEmpty() }
            .toSet()
        input = trimmed
        result = OfflineUrlInspector.inspect(
            rawInput = trimmed,
            extraTrackingParams = extraParams,
            aggressiveClean = settings.aggressiveClean
        )
        recents = OfflinePreferencesStore.pushRecentUrl(context, trimmed)
    }

    if (showSettings) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var customDraft by remember(settings.customTrackingParams) { mutableStateOf(settings.customTrackingParams) }
        ModalBottomSheet(
            onDismissRequest = {
                settings = settings.copy(customTrackingParams = customDraft.trim())
                OfflinePreferencesStore.saveUrlSettings(context, settings)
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
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "URL Inspector Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AmoledTextPrimary
                )
                OfflineSettingSwitchRow(
                    title = "Auto-analyze on paste",
                    subtitle = "Run inspection immediately when tapping Paste",
                    checked = settings.autoAnalyzeOnPaste,
                    onCheckedChange = {
                        settings = settings.copy(autoAnalyzeOnPaste = it)
                        OfflinePreferencesStore.saveUrlSettings(context, settings)
                    }
                )
                OfflineSettingSwitchRow(
                    title = "Aggressive tracker cleaner",
                    subtitle = "Also strip referral params (tag, aff, campaign, src)",
                    checked = settings.aggressiveClean,
                    onCheckedChange = {
                        settings = settings.copy(aggressiveClean = it)
                        OfflinePreferencesStore.saveUrlSettings(context, settings)
                        if (result != null && input.isNotBlank()) runInspect(input)
                    }
                )
                OutlinedTextField(
                    value = customDraft,
                    onValueChange = { customDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Custom tracking params (comma-separated)") },
                    placeholder = { Text("e.g. ref_id, partner, promo_code", color = AmoledTextMuted) },
                    singleLine = true,
                    shape = VetoShapes.Input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppleBlue,
                        unfocusedBorderColor = AmoledDivider,
                        focusedTextColor = AmoledTextPrimary,
                        unfocusedTextColor = AmoledTextPrimary,
                        focusedContainerColor = AmoledSurfaceHigh,
                        unfocusedContainerColor = AmoledSurfaceHigh
                    )
                )
                if (recents.isNotEmpty()) {
                    FlatOutlinedButton(
                        text = "Clear recent URLs (${recents.size})",
                        icon = Icons.Default.Close,
                        contentColor = AppleRed,
                        borderColor = AppleRed.copy(alpha = 0.4f),
                        onClick = {
                            OfflinePreferencesStore.clearRecentUrls(context)
                            recents = emptyList()
                            Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "Inspect links safely offline. Refangs hxxps/[.] links, decodes JWT & Base64 params, extracts embedded redirects, and strips trackers.",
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
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Paste URL or defanged hxxps://example[.]com?utm_source=x", color = AmoledTextMuted) },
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
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val clipText = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
                    if (!clipText.isNullOrBlank()) {
                        val clean = clipText.trim()
                        if (settings.autoAnalyzeOnPaste) {
                            runInspect(clean)
                        } else {
                            input = clean
                        }
                    } else {
                        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { runInspect(input) },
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

        if (recents.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "RECENT",
                    color = AmoledTextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recents.forEach { recent ->
                        val shortLabel = recent
                            .removePrefix("https://")
                            .removePrefix("http://")
                            .take(28)
                            .let { if (recent.length > 36) "$it…" else it }
                        FilterPill(
                            label = shortLabel,
                            selected = input == recent,
                            onClick = { runInspect(recent) }
                        )
                    }
                }
            }
        }

        result?.let { info ->
            val (tint, accent) = when (info.riskLevel) {
                OfflineRiskLevel.HIGH -> TintRed to AppleRed
                OfflineRiskLevel.MODERATE -> TintOrange to AppleOrange
                OfflineRiskLevel.LOW -> TintGreen to AppleGreen
            }
            // Risk Verdict Hero
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedTintedGlass(tint, accent, VetoShapes.HeroCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (info.riskLevel == OfflineRiskLevel.LOW) Icons.Default.VerifiedUser else Icons.Default.Warning,
                        contentDescription = null,
                        tint = accent
                    )
                    Text(
                        text = info.riskLevel.label,
                        color = accent,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            shareOfflineText(context, "Share URL Report", buildUrlMarkdown(info))
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share report", tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = "${info.findings.size} finding(s) · ${info.removedTrackers.size} tracker param(s) stripped",
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // URL Breakdown Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "URL Breakdown",
                    color = AmoledTextPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                DetailLine("Scheme", info.scheme.uppercase(Locale.US))
                DetailLine("Host", info.host.ifBlank { "—" })
                info.port?.let { DetailLine("Port", it.toString()) }
                DetailLine("Path", info.path)
                info.fragment?.let { DetailLine("Fragment", "#$it") }
            }

            // Cleaned & Defanged Actions Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (info.removedTrackers.isNotEmpty()) {
                        "Cleaned URL (${info.removedTrackers.size} stripped)"
                    } else {
                        "Normalized URL"
                    },
                    color = AppleGreen,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                SelectionContainer {
                    Text(
                        text = info.cleanedUrl,
                        color = AmoledTextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }
                if (info.defangedUrl.isNotBlank()) {
                    Text(
                        text = "Defanged (safe to paste in reports)",
                        color = AppleBlue,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    SelectionContainer {
                        Text(
                            text = info.defangedUrl,
                            color = AmoledTextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlatOutlinedButton(
                        text = "Copy clean",
                        icon = Icons.Default.ContentCopy,
                        contentColor = AppleGreen,
                        borderColor = AppleGreen.copy(alpha = 0.45f),
                        horizontalPadding = 10.dp,
                        fontSize = 13.5.sp,
                        iconSize = 15.dp,
                        onClick = { copyOfflineText(context, "Clean URL", info.cleanedUrl, "Clean URL copied") },
                        modifier = Modifier.weight(0.95f)
                    )
                    if (info.defangedUrl.isNotBlank()) {
                        FlatOutlinedButton(
                            text = "Copy defanged",
                            icon = Icons.Default.ContentCopy,
                            contentColor = AppleBlue,
                            borderColor = AppleBlue.copy(alpha = 0.45f),
                            horizontalPadding = 10.dp,
                            fontSize = 13.5.sp,
                            iconSize = 15.dp,
                            onClick = { copyOfflineText(context, "Defanged URL", info.defangedUrl, "Defanged URL copied") },
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                }
                if (info.host.isNotBlank()) {
                    FlatOutlinedButton(
                        text = "Check Trust (Online)",
                        icon = AppleIcons.Globe,
                        contentColor = Color(0xFF64D2FF),
                        borderColor = Color(0xFF64D2FF).copy(alpha = 0.42f),
                        onClick = { onCheckTrustOnline(info.cleanedUrl) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Embedded / Redirect URLs
            if (info.embeddedUrls.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedTintedGlass(TintOrange, AppleOrange, VetoShapes.Card)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Embedded Redirect URLs (${info.embeddedUrls.size})",
                        color = AppleOrange,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    info.embeddedUrls.forEach { nested ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(VetoShapes.Input)
                                .background(Color.Black.copy(alpha = 0.35f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = nested,
                                color = AmoledTextPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Inspect",
                                color = AppleOrange,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(AppleOrange.copy(alpha = 0.16f))
                                    .clickable { runInspect(nested) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Decoded Query Params
            if (info.decodedParams.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(shape = VetoShapes.Card)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Query Parameters (${info.decodedParams.size})",
                        color = AmoledTextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    info.decodedParams.forEach { (k, v) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.3f))
                                .clickable {
                                    copyOfflineText(context, k, v, "Copied value of $k")
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = k,
                                color = AppleBlue,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(96.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = v,
                                color = AmoledTextPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Findings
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
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun OfflineFileTypeDetectorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(OfflinePreferencesStore.loadFileTypeSettings(context)) }
    var showSettings by remember { mutableStateOf(false) }

    var lastUri by remember { mutableStateOf<Uri?>(null) }
    var isInspecting by remember { mutableStateOf(false) }
    var isHashing by remember { mutableStateOf(false) }
    var isSavingCopy by remember { mutableStateOf(false) }
    var pendingSaveName by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var inspection by remember { mutableStateOf<FileTypeInspection?>(null) }
    var zipExpanded by remember { mutableStateOf(false) }

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val sourceUri = lastUri
        val targetName = pendingSaveName ?: "renamed_file"
        if (destUri != null && sourceUri != null) {
            scope.launch {
                isSavingCopy = true
                errorMsg = null
                val result = copyUriContent(context, sourceUri, destUri)
                result
                    .onSuccess {
                        Toast.makeText(context, "Saved copy as $targetName", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure {
                        val msg = it.message ?: "Unable to save renamed copy."
                        errorMsg = msg
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                isSavingCopy = false
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            lastUri = uri
            zipExpanded = false
            scope.launch {
                isInspecting = true
                errorMsg = null
                OfflineAppInspector.inspectUriFileType(
                    context = context,
                    uri = uri,
                    hexDumpBytes = settings.hexDumpBytes,
                    maxZipPreviewEntries = settings.maxZipPreviewEntries,
                    computeHashes = settings.autoComputeHashes
                )
                    .onSuccess { inspection = it }
                    .onFailure { errorMsg = it.message ?: "Unable to inspect file." }
                isInspecting = false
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
                    text = "File Type Detector Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AmoledTextPrimary
                )
                OfflineSettingSwitchRow(
                    title = "Auto-compute hashes",
                    subtitle = "Calculate MD5, SHA-1 & SHA-256 automatically",
                    checked = settings.autoComputeHashes,
                    onCheckedChange = {
                        settings = settings.copy(autoComputeHashes = it)
                        OfflinePreferencesStore.saveFileTypeSettings(context, settings)
                    }
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "HEX DUMP LENGTH",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(48, 96, 192, 256).forEach { len ->
                            FilterPill(
                                label = "$len B",
                                selected = settings.hexDumpBytes == len,
                                onClick = {
                                    settings = settings.copy(hexDumpBytes = len)
                                    OfflinePreferencesStore.saveFileTypeSettings(context, settings)
                                }
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MAX ZIP PREVIEW ENTRIES",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(60, 120, 250).forEach { count ->
                            FilterPill(
                                label = "$count",
                                selected = settings.maxZipPreviewEntries == count,
                                onClick = {
                                    settings = settings.copy(maxZipPreviewEntries = count)
                                    OfflinePreferencesStore.saveFileTypeSettings(context, settings)
                                }
                            )
                        }
                    }
                }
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "Analyze magic bytes, Shannon entropy, ZIP archive entries, spoofing warnings, and streaming MD5/SHA-1/SHA-256 hashes completely offline.",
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

            // Verdict Hero
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedTintedGlass(tint, accent, VetoShapes.HeroCard)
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
                    IconButton(onClick = {
                        shareOfflineText(context, "Share File Report", buildFileMarkdown(info))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share report", tint = accent, modifier = Modifier.size(19.dp))
                    }
                }
                Text(
                    text = info.verdict.label,
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
            }

            // How to Open Guide Card
            val openGuide = remember(info) { OfflineFileTypeDetector.buildOpenGuide(info) }
            val installedOpeners = remember(info.detected.mimeType, lastUri, openGuide.canOpenDirectly) {
                if (openGuide.canOpenDirectly) {
                    queryInstalledOpeners(context, info.detected.mimeType, lastUri)
                } else {
                    emptyList()
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "How to Open",
                        color = AmoledTextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    openGuide.suggestedExtension?.let { ext ->
                        CompactTag(".$ext", accent)
                    }
                }

                openGuide.safetyWarning?.let { warning ->
                    val warnTint = if (info.detected.isExecutableOrRisky || info.verdict == FileVerdict.SPOOFED) {
                        TintRed to AppleRed
                    } else {
                        TintOrange to AppleOrange
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(VetoShapes.Input)
                            .background(warnTint.first)
                            .border(0.8.dp, warnTint.second.copy(alpha = 0.45f), VetoShapes.Input)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = warnTint.second,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = warning,
                            color = AmoledTextPrimary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Text(
                    text = openGuide.howToOpen,
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )

                openGuide.suggestedFileName?.let { suggestedName ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(VetoShapes.Input)
                            .background(Color.Black.copy(alpha = 0.36f))
                            .clickable {
                                copyOfflineText(context, "Suggested filename", suggestedName, "Filename copied")
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "SUGGESTED FILENAME",
                                color = AmoledTextMuted,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = suggestedName,
                                color = AmoledTextPrimary,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy filename",
                            tint = AmoledTextMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "RECOMMENDED APPS",
                        color = AmoledTextMuted,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        openGuide.recommendedApps.forEach { appName ->
                            CompactTag(appName, AppleBlue)
                        }
                    }
                }

                if (openGuide.canOpenDirectly) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "INSTALLED ON THIS DEVICE",
                            color = AmoledTextMuted,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium
                        )
                        if (installedOpeners.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                installedOpeners.forEach { appLabel ->
                                    CompactTag(appLabel, AppleGreen)
                                }
                            }
                        } else {
                            Text(
                                text = "No installed app registered for ${info.detected.mimeType}. Save a copy with the right extension or install one of the recommended apps above.",
                                color = AmoledTextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                val showOpenButton = openGuide.canOpenDirectly && lastUri != null
                val showSaveButton = openGuide.suggestedFileName != null && lastUri != null && !info.detected.isExecutableOrRisky
                if (showOpenButton || showSaveButton) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showOpenButton) {
                            FlatButton(
                                text = "Open with…",
                                icon = Icons.AutoMirrored.Filled.OpenInNew,
                                onClick = {
                                    val target = lastUri ?: return@FlatButton
                                    openFileWithChooser(context, target, info.detected.mimeType, info.detected.shortName)
                                },
                                verticalPadding = 12.dp,
                                horizontalPadding = 12.dp,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (showSaveButton) {
                            val saveLabel = if (isSavingCopy) "Saving…" else "Save as .${openGuide.suggestedExtension}"
                            FlatOutlinedButton(
                                text = saveLabel,
                                icon = Icons.Default.Download,
                                enabled = !isSavingCopy,
                                onClick = {
                                    val name = openGuide.suggestedFileName ?: return@FlatOutlinedButton
                                    pendingSaveName = name
                                    runCatching { saveAsLauncher.launch(name) }
                                        .onFailure {
                                            Toast.makeText(context, "Unable to launch file saver.", Toast.LENGTH_SHORT).show()
                                        }
                                },
                                verticalPadding = 12.dp,
                                horizontalPadding = 12.dp,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Details Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailLine("Filename", info.fileName)
                DetailLine("Claimed ext", info.claimedExtension?.let { ".$it" } ?: "None")
                DetailLine("MIME type", info.detected.mimeType)
                DetailLine("Category", info.detected.category)
                DetailLine("File size", formatFileSize(info.fileSizeBytes))
            }

            // Entropy Card
            val entropyFraction = (info.entropyBitsPerByte / 8.0).coerceIn(0.0, 1.0).toFloat()
            val (entropyLabel, entropyColor) = when {
                info.entropyBitsPerByte >= 7.5 -> "Very High · Compressed / Encrypted" to AppleRed
                info.entropyBitsPerByte >= 6.0 -> "High · Binary / Packed" to AppleOrange
                info.entropyBitsPerByte >= 3.5 -> "Moderate · Code / Text" to AppleBlue
                else -> "Low · Structured / Repetitive" to AppleGreen
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Shannon Entropy",
                        color = AmoledTextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f / 8.00", info.entropyBitsPerByte),
                        color = entropyColor,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(entropyFraction)
                            .clip(RoundedCornerShape(50))
                            .background(entropyColor)
                    )
                }
                Text(
                    text = entropyLabel,
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Multi-Hashes Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cryptographic Hashes",
                        color = AmoledTextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (info.sha256 == null) {
                        when {
                            isHashing -> CircularProgressIndicator(color = AppleBlue, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            lastUri != null -> Text(
                                text = "Compute",
                                color = AppleBlue,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(AppleBlue.copy(alpha = 0.14f))
                                    .clickable {
                                        val target = lastUri ?: return@clickable
                                        isHashing = true
                                        scope.launch {
                                            OfflineAppInspector.computeUriHashes(context, target)
                                                .onSuccess { h ->
                                                    inspection = inspection?.copy(
                                                        md5 = h.md5,
                                                        sha1 = h.sha1,
                                                        sha256 = h.sha256
                                                    )
                                                }
                                                .onFailure { errorMsg = it.message }
                                            isHashing = false
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                if (info.sha256 != null) {
                    CopyableHashRow("MD5", info.md5.orEmpty())
                    CopyableHashRow("SHA-1", info.sha1.orEmpty())
                    CopyableHashRow("SHA-256", info.sha256.orEmpty())
                } else {
                    Text(
                        text = "Tap Compute to calculate MD5, SHA-1, and SHA-256 locally in one pass.",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Expandable ZIP Contents Card
            if (info.isZipContainer) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(shape = VetoShapes.Card)
                        .clickable { zipExpanded = !zipExpanded }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ZIP Archive Contents",
                                color = AmoledTextPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${info.zipEntryCount} entries · ${formatFileSize(info.zipUncompressedBytes)} uncompressed",
                                color = AmoledTextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Icon(
                            imageVector = if (zipExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = AmoledTextMuted
                        )
                    }
                    if (info.zipRiskyEntries.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactTag("${info.zipRiskyEntries.size} risky entry(s)", AppleRed)
                        }
                    }
                    AnimatedVisibility(visible = zipExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(VetoShapes.Input)
                                .background(Color.Black.copy(alpha = 0.36f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (info.zipRiskyEntries.isNotEmpty()) {
                                Text(
                                    text = "Risky entries:",
                                    color = AppleRed,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                info.zipRiskyEntries.forEach { entry ->
                                    Text(
                                        text = "! $entry",
                                        color = AppleRed,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(
                                text = "Sample entries:",
                                color = AmoledTextSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            info.zipSampleEntries.forEach { entry ->
                                Text(
                                    text = "• $entry",
                                    color = AmoledTextPrimary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Warnings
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
                        fontWeight = FontWeight.SemiBold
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

            // Configurable Hex Dump
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Header Hex Dump (up to ${settings.hexDumpBytes} bytes)",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Copy",
                        color = AppleBlue,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AppleBlue.copy(alpha = 0.14f))
                            .clickable {
                                copyOfflineText(context, "Hex Dump", info.hexDump, "Hex dump copied")
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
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

@Composable
internal fun CopyableHashRow(label: String, hash: String) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .clickable { copyOfflineText(context, label, hash, "$label copied") }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = ApplePurple,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
            Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label", tint = AmoledTextMuted, modifier = Modifier.size(13.dp))
        }
        SelectionContainer {
            Text(
                text = hash,
                color = AmoledTextPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }
    }
}

private fun buildUrlMarkdown(info: UrlInspectionResult): String =
    buildString {
        appendLine("# Offline URL Inspection Report")
        appendLine("**Risk:** ${info.riskLevel.label}")
        appendLine("**Host:** `${info.host}` (${info.scheme.uppercase(Locale.US)})")
        appendLine("**Clean URL:** `${info.cleanedUrl}`")
        if (info.defangedUrl.isNotBlank()) {
            appendLine("**Defanged:** `${info.defangedUrl}`")
        }
        if (info.removedTrackers.isNotEmpty()) {
            appendLine("**Removed Trackers:** ${info.removedTrackers.joinToString(", ")}")
        }
        if (info.findings.isNotEmpty()) {
            appendLine()
            appendLine("## Findings")
            info.findings.forEach { f ->
                appendLine("- [${f.severity.label}] **${f.title}**: ${f.detail}")
            }
        }
    }.trim()

private fun queryInstalledOpeners(
    context: Context,
    mimeType: String,
    sampleUri: Uri?
): List<String> {
    if (mimeType.isBlank() || mimeType == "application/octet-stream") return emptyList()
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_VIEW).apply {
        if (sampleUri != null) {
            setDataAndType(sampleUri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            type = mimeType
        }
    }
    val matches = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    }.getOrDefault(emptyList())

    return matches
        .filter { it.activityInfo?.packageName != context.packageName }
        .mapNotNull { info ->
            runCatching { info.loadLabel(pm).toString().trim() }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
        }
        .distinct()
        .sortedBy { it.lowercase(Locale.US) }
        .take(8)
}

private fun openFileWithChooser(
    context: Context,
    uri: Uri,
    mimeType: String,
    formatName: String
) {
    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(viewIntent, "Open as $formatName")
    runCatching {
        context.startActivity(chooser)
    }.onFailure {
        Toast.makeText(context, "No app found to open $formatName files.", Toast.LENGTH_SHORT).show()
    }
}

private suspend fun copyUriContent(
    context: Context,
    sourceUri: Uri,
    destUri: Uri
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val input = resolver.openInputStream(sourceUri)
            ?: error("Unable to read the original file.")
        input.use { src ->
            val output = resolver.openOutputStream(destUri, "w")
                ?: error("Unable to create the destination file.")
            output.use { dst ->
                src.copyTo(dst, bufferSize = 32 * 1024)
            }
        }
        Unit
    }
}

private fun buildFileMarkdown(info: FileTypeInspection): String =
    buildString {
        val guide = OfflineFileTypeDetector.buildOpenGuide(info)
        appendLine("# File Type Forensic Report — ${info.fileName}")
        appendLine("**Detected:** ${info.detected.shortName} (${info.detected.description})")
        appendLine("**MIME:** `${info.detected.mimeType}`")
        appendLine("**Verdict:** ${info.verdict.label}")
        appendLine("**Size:** ${formatFileSize(info.fileSizeBytes)}")
        appendLine("**Entropy:** ${String.format(Locale.US, "%.2f", info.entropyBitsPerByte)} bits/byte")
        info.md5?.let { appendLine("**MD5:** `$it`") }
        info.sha1?.let { appendLine("**SHA-1:** `$it`") }
        info.sha256?.let { appendLine("**SHA-256:** `$it`") }
        appendLine()
        appendLine("## How to Open")
        guide.suggestedFileName?.let { appendLine("**Suggested filename:** `$it`") }
        appendLine("**Recommended apps:** ${guide.recommendedApps.joinToString(", ")}")
        appendLine(guide.howToOpen)
        guide.safetyWarning?.let { appendLine("**Safety note:** $it") }
        if (info.warnings.isNotEmpty()) {
            appendLine()
            appendLine("## Warnings")
            info.warnings.forEach { appendLine("- $it") }
        }
    }.trim()
