// ui/dashboard/UrlAndFileScanScreens.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.ui.components.FlatButton
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
import com.quantum_prof.vtscansuite.ui.components.FrostedGlassHighFillBrush
import com.quantum_prof.vtscansuite.ui.components.FrostedGlassOpaqueFillBrush
import com.quantum_prof.vtscansuite.ui.components.Pill
import com.quantum_prof.vtscansuite.ui.components.frostedGlass
import com.quantum_prof.vtscansuite.ui.components.frostedTintedGlass
import com.quantum_prof.vtscansuite.ui.theme.AmoledBlack
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurface
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurfaceHigh
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.AppleGreen
import com.quantum_prof.vtscansuite.ui.theme.AppleOrange
import com.quantum_prof.vtscansuite.ui.theme.AppleRed
import com.quantum_prof.vtscansuite.ui.theme.TintBlue
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.TintOrange
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.util.pressScaleState
import com.quantum_prof.vtscansuite.ui.util.scaleOnPress
import kotlinx.coroutines.launch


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
            "Scan URL, domain, IP, or hash",
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Medium,
            color = AmoledTextPrimary
        )
        Text(
            "Enter a web URL, domain name, IPv4/IPv6 address, or file hash (MD5, SHA-1, SHA-256). Sentinel automatically detects the type and queries VirusTotal.",
            style = MaterialTheme.typography.bodyMedium,
            color = AmoledTextSecondary
        )

        OutlinedTextField(
            value = urlText,
            onValueChange = { urlText = it },
            label = { Text("URL, domain, IP, or SHA-256/SHA-1/MD5") },
            placeholder = { Text("https://example.com · 8.8.8.8 · SHA-256") },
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
            text = "Analyze target",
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
internal fun CachedMatchDialog(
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
