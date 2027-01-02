package com.quantum_prof.vtscansuite.ui.dashboard

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantum_prof.vtscansuite.offline.OfflineRiskLevel
import com.quantum_prof.vtscansuite.osint.DnsSummary
import com.quantum_prof.vtscansuite.osint.DomainRoleHint
import com.quantum_prof.vtscansuite.osint.HttpHeaderAudit
import com.quantum_prof.vtscansuite.osint.InternetDbSummary
import com.quantum_prof.vtscansuite.osint.IpIntelInfo
import com.quantum_prof.vtscansuite.osint.NextDnsDecision
import com.quantum_prof.vtscansuite.osint.NextDnsDomainNote
import com.quantum_prof.vtscansuite.osint.RdapInfo
import com.quantum_prof.vtscansuite.osint.SecurityDnsCheck
import com.quantum_prof.vtscansuite.osint.SecurityDnsStatus
import com.quantum_prof.vtscansuite.osint.TlsCertInfo
import com.quantum_prof.vtscansuite.osint.TrustHistoryEntry
import com.quantum_prof.vtscansuite.osint.TrustSignal
import com.quantum_prof.vtscansuite.osint.TrustVerdict
import com.quantum_prof.vtscansuite.osint.WebsiteTrustChecker
import com.quantum_prof.vtscansuite.osint.WebsiteTrustParser
import com.quantum_prof.vtscansuite.osint.WebsiteTrustReport
import com.quantum_prof.vtscansuite.osint.WebsiteTrustStore
import com.quantum_prof.vtscansuite.scan.ScanTargetClassifier
import com.quantum_prof.vtscansuite.ui.components.AppleCircleIconBadge
import com.quantum_prof.vtscansuite.ui.components.AppleIcons
import com.quantum_prof.vtscansuite.ui.components.FlatButton
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
import com.quantum_prof.vtscansuite.ui.components.frostedGlass
import com.quantum_prof.vtscansuite.ui.components.frostedTintedGlass
import com.quantum_prof.vtscansuite.ui.theme.AmoledBlack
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val AccentCyan = Color(0xFF6CA8E8)
private val TintCyan = Color(0xFF14243B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WebsiteTrustCheckScreen(
    onScanWithVirusTotal: (String) -> Unit,
    initialInput: String? = null,
    onInitialInputConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    var input by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var progressLabel by remember { mutableStateOf("Starting check…") }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf<WebsiteTrustReport?>(null) }
    var history by remember { mutableStateOf(WebsiteTrustStore.loadHistory(context)) }
    var savedNotes by remember { mutableStateOf(WebsiteTrustStore.loadNotes(context)) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var clipboardSuggestion by remember { mutableStateOf<String?>(null) }

    fun runCheck(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            errorMsg = "Enter a domain name or URL (for example: analytics.example.com)."
            return
        }
        keyboard?.hide()
        activeJob?.cancel()
        input = trimmed
        isLoading = true
        progressLabel = "Preparing inspection…"
        errorMsg = null
        activeJob = scope.launch {
            try {
                WebsiteTrustChecker.inspect(trimmed) { step ->
                    scope.launch { progressLabel = step }
                }
                    .onSuccess { result ->
                        report = result
                        history = WebsiteTrustStore.saveHistoryFromReport(context, result)
                    }
                    .onFailure { err ->
                        errorMsg = err.message ?: "Could not inspect this domain. Check your internet connection."
                    }
            } catch (_: CancellationException) {
                // User cancelled check
            } finally {
                isLoading = false
                activeJob = null
            }
        }
    }

    // Check clipboard once on screen open for a handy domain/URL suggestion
    LaunchedEffect(Unit) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clipText = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.trim()
            val detected = ScanTargetClassifier.detectExternalTarget(clipText)
            if (detected != null && detected.normalized.isNotBlank()) {
                clipboardSuggestion = detected.normalized
            }
        }
    }

    // Auto-run when opened via URL Inspector or ACTION_PROCESS_TEXT
    LaunchedEffect(initialInput) {
        val target = initialInput?.trim()
        if (!target.isNullOrEmpty()) {
            onInitialInputConsumed()
            runCheck(target)
        }
    }

    if (showNotesSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var filterDecision by remember { mutableStateOf<NextDnsDecision?>(null) }
        val filteredNotes = remember(savedNotes, filterDecision) {
            if (filterDecision == null) savedNotes else savedNotes.filter { it.decision == filterDecision }
        }
        ModalBottomSheet(
            onDismissRequest = { showNotesSheet = false },
            sheetState = sheetState,
            containerColor = AmoledSurface,
            contentColor = AmoledTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My NextDNS List (${savedNotes.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AmoledTextPrimary
                    )
                    if (savedNotes.isNotEmpty()) {
                        TextButton(onClick = {
                            shareOfflineText(
                                context,
                                "My NextDNS Decisions",
                                WebsiteTrustStore.exportNotesMarkdown(savedNotes)
                            )
                        }) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Export", color = AccentCyan, maxLines = 1, softWrap = false)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill("All (${savedNotes.size})", selected = filterDecision == null) { filterDecision = null }
                    NextDnsDecision.entries.forEach { dec ->
                        val count = savedNotes.count { it.decision == dec }
                        FilterPill("${dec.label} ($count)", selected = filterDecision == dec) { filterDecision = dec }
                    }
                }
                if (filteredNotes.isEmpty()) {
                    Text(
                        text = "No saved decisions yet. Check a domain and mark it Allow, Block, or Monitor.",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredNotes.forEach { item ->
                            val decColor = decisionColor(item.decision)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .frostedGlass(shape = VetoShapes.Input)
                                    .clickable {
                                        showNotesSheet = false
                                        runCheck(item.domain)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.domain,
                                        color = AmoledTextPrimary,
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (item.note.isNotBlank()) {
                                        Text(
                                            text = item.note,
                                            color = AmoledTextSecondary,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                CompactTag(item.decision.label, decColor)
                                IconButton(
                                    onClick = { savedNotes = WebsiteTrustStore.deleteNote(context, item.domain) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete note",
                                        tint = AmoledTextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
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
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Intro & input card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppleCircleIconBadge(
                    icon = AppleIcons.Globe,
                    iconTint = AccentCyan,
                    containerColor = TintCyan,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "In-app domain & link inspector",
                        color = AmoledTextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Age, DNS, Security DNS, Shodan, SSL & redirects. Free · No API key.",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(
                    onClick = { showNotesSheet = true },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AmoledSurface)
                        .border(0.6.dp, AmoledDivider, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkBorder,
                        contentDescription = "My NextDNS List",
                        tint = AccentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    errorMsg = null
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("domain.com or https://…", color = AmoledTextMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = AppleIcons.Link,
                        contentDescription = null,
                        tint = AmoledTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (input.isNotEmpty()) {
                        IconButton(onClick = {
                            input = ""
                            errorMsg = null
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = AmoledTextSecondary)
                        }
                    } else {
                        IconButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.trim()
                            if (!clip.isNullOrEmpty()) {
                                input = clip
                                errorMsg = null
                            }
                        }) {
                            Icon(
                                Icons.Default.ContentPaste,
                                contentDescription = "Paste",
                                tint = AccentCyan,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = VetoShapes.Input,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(onSearch = { runCheck(input) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = AmoledDivider,
                    focusedTextColor = AmoledTextPrimary,
                    unfocusedTextColor = AmoledTextPrimary,
                    focusedContainerColor = AmoledSurface,
                    unfocusedContainerColor = AmoledSurface
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlatButton(
                    text = if (isLoading) "Checking…" else "Check Trust",
                    icon = if (isLoading) null else AppleIcons.ShieldCheck,
                    containerColor = AppleBlue,
                    enabled = !isLoading && input.isNotBlank(),
                    onClick = { runCheck(input) },
                    modifier = Modifier.weight(1f)
                )
                if (isLoading) {
                    FlatOutlinedButton(
                        text = "Cancel",
                        icon = Icons.Default.Close,
                        contentColor = AppleRed,
                        borderColor = AppleRed.copy(alpha = 0.45f),
                        horizontalPadding = 12.dp,
                        onClick = {
                            activeJob?.cancel()
                            isLoading = false
                        }
                    )
                }
            }
        }

        // Clipboard quick-check suggestion
        val clip = clipboardSuggestion
        if (clip != null && !isLoading && report?.queryHost.equals(clip, ignoreCase = true).not()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedTintedGlass(tintColor = TintCyan, accentColor = AccentCyan, shape = VetoShapes.Card)
                    .clickable {
                        clipboardSuggestion = null
                        runCheck(clip)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Check copied link/domain",
                        color = AccentCyan,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = clip,
                        color = AmoledTextPrimary,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { clipboardSuggestion = null }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = AmoledTextSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Loading state
        AnimatedVisibility(visible = isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(color = AccentCyan, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                Text(
                    text = "Inspecting domain live…",
                    color = AmoledTextPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = progressLabel,
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Error state
        errorMsg?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedTintedGlass(tintColor = TintRed, accentColor = AppleRed)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(AppleIcons.Info, contentDescription = null, tint = AppleRed, modifier = Modifier.size(20.dp))
                Text(text = msg, color = AmoledTextPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }

        // Report results
        report?.let { r ->
            if (!isLoading) {
                val existingNote = savedNotes.firstOrNull { it.domain.equals(r.queryHost, ignoreCase = true) }

                TrustHeroCard(
                    report = r,
                    savedNote = existingNote,
                    onCopy = {
                        copyOfflineText(
                            context,
                            "Website Trust Report",
                            WebsiteTrustParser.formatMarkdownReport(r),
                            "Report copied"
                        )
                    },
                    onShare = {
                        shareOfflineText(
                            context,
                            "Trust Check — ${r.queryHost}",
                            WebsiteTrustParser.formatMarkdownReport(r)
                        )
                    },
                    onRefresh = { runCheck(r.queryHost) },
                    onScanVt = { onScanWithVirusTotal(r.offlineInspection.cleanedUrl) }
                )

                NextDnsDecisionCard(
                    domain = r.queryHost,
                    existing = existingNote,
                    onSave = { decision, noteText ->
                        savedNotes = WebsiteTrustStore.upsertNote(context, r.queryHost, decision, noteText)
                    },
                    onDelete = {
                        savedNotes = WebsiteTrustStore.deleteNote(context, r.queryHost)
                    }
                )

                if (r.securityDnsChecks.isNotEmpty()) {
                    SecurityDnsCard(r.securityDnsChecks)
                }

                r.rdap?.let { rdap -> RdapCard(rdap) }

                if (r.signals.isNotEmpty()) {
                    SignalsCard(r.signals)
                }

                if (r.ipIntel != null || r.internetDb != null) {
                    HostingAndShodanCard(r.ipIntel, r.internetDb)
                }

                r.httpAudit?.let { audit -> HttpAuditCard(audit) }

                r.tls?.let { tls -> TlsCertificateCard(tls) }

                r.dns?.let { dns -> DnsCard(dns, r.registrableDomain) }

                if (r.partialNotes.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostedGlass(shape = VetoShapes.Card)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "NOTES",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.8.sp,
                            color = AmoledTextMuted
                        )
                        r.partialNotes.forEach { note ->
                            Text(
                                text = "• $note",
                                color = AmoledTextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        // Saved recent checks with summary scores
        if (history.isNotEmpty() && !isLoading) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT CHECKS (${history.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = AmoledTextSecondary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    TextButton(onClick = {
                        WebsiteTrustStore.clearHistory(context)
                        history = emptyList()
                    }) {
                        Text("Clear", color = AmoledTextSecondary, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(shape = VetoShapes.Card)
                ) {
                    history.take(8).forEachIndexed { idx, entry ->
                        val note = savedNotes.firstOrNull { it.domain.equals(entry.host, ignoreCase = true) }
                        HistoryEntryRow(
                            entry = entry,
                            note = note,
                            onClick = { runCheck(entry.host) }
                        )
                        if (idx < history.take(8).lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .height(0.5.dp)
                                    .background(Color.White.copy(alpha = 0.08f))
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryEntryRow(
    entry: TrustHistoryEntry,
    note: NextDnsDomainNote?,
    onClick: () -> Unit
) {
    val (color, _) = verdictColors(entry.verdict)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${entry.score}",
                color = color,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = entry.host,
                color = AmoledTextPrimary,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompactTag(entry.verdict.label, color)
                if (entry.ageDays != null) {
                    CompactTag(WebsiteTrustParser.formatAge(entry.ageDays), AmoledTextSecondary)
                }
                if (entry.blockedBy.isNotEmpty()) {
                    CompactTag("Blocked: ${entry.blockedBy.size}", AppleRed)
                }
                note?.let { CompactTag(it.decision.label, decisionColor(it.decision)) }
            }
        }
        Icon(
            imageVector = AppleIcons.ChevronRight,
            contentDescription = null,
            tint = AmoledTextMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrustHeroCard(
    report: WebsiteTrustReport,
    savedNote: NextDnsDomainNote?,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onRefresh: () -> Unit,
    onScanVt: () -> Unit
) {
    val (verdictColor, verdictTint) = verdictColors(report.verdict)
    val roleColor = when (report.domainRole) {
        DomainRoleHint.AD_NETWORK -> AppleRed
        DomainRoleHint.TRACKER -> AppleOrange
        DomainRoleHint.PUSH_CRASH -> ApplePurple
        DomainRoleHint.CDN_INFRA -> AccentCyan
        DomainRoleHint.EMAIL_INFRA -> AppleBlue
        DomainRoleHint.NORMAL -> AmoledTextSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedTintedGlass(tintColor = verdictTint, accentColor = verdictColor, shape = VetoShapes.HeroCard)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TrustScoreRing(score = report.trustScore, color = verdictColor)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = report.queryHost,
                    color = AmoledTextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactTag(label = report.verdict.label, color = verdictColor)
                    CompactTag(label = report.domainRole.label, color = roleColor)
                    savedNote?.let { CompactTag(it.decision.label, decisionColor(it.decision)) }
                }
                Text(
                    text = "Checked in ${report.durationMs} ms · ${report.domainRoleReason}",
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(VetoShapes.Input)
                .background(Color.Black.copy(alpha = 0.28f))
                .border(0.6.dp, verdictColor.copy(alpha = 0.3f), VetoShapes.Input)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "NEXTDNS ADVICE",
                color = verdictColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp
            )
            Text(
                text = report.nextDnsAdvice,
                color = AmoledTextPrimary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlatOutlinedButton(
                text = "Copy",
                icon = Icons.Default.ContentCopy,
                contentColor = AmoledTextPrimary,
                borderColor = Color.White.copy(alpha = 0.16f),
                horizontalPadding = 10.dp,
                fontSize = 13.5.sp,
                iconSize = 15.dp,
                onClick = onCopy,
                modifier = Modifier.weight(1f)
            )
            FlatOutlinedButton(
                text = "Share",
                icon = Icons.Default.Share,
                contentColor = AmoledTextPrimary,
                borderColor = Color.White.copy(alpha = 0.16f),
                horizontalPadding = 10.dp,
                fontSize = 13.5.sp,
                iconSize = 15.dp,
                onClick = onShare,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Re-check", tint = AccentCyan, modifier = Modifier.size(19.dp))
            }
        }

        FlatOutlinedButton(
            text = "Deep scan on VirusTotal",
            icon = AppleIcons.ShieldCheck,
            contentColor = AccentCyan,
            borderColor = AccentCyan.copy(alpha = 0.38f),
            onClick = onScanVt,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun NextDnsDecisionCard(
    domain: String,
    existing: NextDnsDomainNote?,
    onSave: (NextDnsDecision, String) -> Unit,
    onDelete: () -> Unit
) {
    var selected by remember(domain, existing?.decision) {
        mutableStateOf(existing?.decision ?: NextDnsDecision.MONITOR)
    }
    var noteText by remember(domain, existing?.note) {
        mutableStateOf(existing?.note.orEmpty())
    }

    TrustSectionCard(title = "My NextDNS Decision") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NextDnsDecision.entries.forEach { dec ->
                FilterPill(
                    label = dec.label,
                    selected = selected == dec,
                    onClick = { selected = dec }
                )
            }
        }
        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Optional note (e.g., breaks banking app if blocked)", color = AmoledTextMuted) },
            singleLine = true,
            shape = VetoShapes.Input,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = decisionColor(selected),
                unfocusedBorderColor = AmoledDivider,
                focusedTextColor = AmoledTextPrimary,
                unfocusedTextColor = AmoledTextPrimary,
                focusedContainerColor = AmoledSurface,
                unfocusedContainerColor = AmoledSurface
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlatButton(
                text = if (existing == null) "Save decision" else "Update",
                containerColor = decisionColor(selected),
                contentColor = AmoledBlack,
                horizontalPadding = 12.dp,
                verticalPadding = 12.dp,
                fontSize = 13.5.sp,
                onClick = { onSave(selected, noteText) },
                modifier = Modifier.weight(1f)
            )
            if (existing != null) {
                FlatOutlinedButton(
                    text = "Remove",
                    contentColor = AppleRed,
                    borderColor = AppleRed.copy(alpha = 0.4f),
                    horizontalPadding = 12.dp,
                    verticalPadding = 12.dp,
                    fontSize = 13.5.sp,
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun SecurityDnsCard(checks: List<SecurityDnsCheck>) {
    TrustSectionCard(title = "Security DNS Consensus") {
        checks.forEachIndexed { idx, chk ->
            val badgeColor = when {
                chk.status == SecurityDnsStatus.BLOCKED && chk.isMalwareFilter -> AppleRed
                chk.status == SecurityDnsStatus.BLOCKED -> AppleOrange
                chk.status == SecurityDnsStatus.ALLOWED -> AppleGreen
                else -> AmoledTextMuted
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = chk.provider,
                        color = AmoledTextPrimary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${chk.category}${if (chk.detail.isNotBlank()) " · ${chk.detail}" else ""}",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                CompactTag(chk.status.label, badgeColor)
            }
            if (idx < checks.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(Color.White.copy(alpha = 0.08f))
                )
            }
        }
    }
}

@Composable
private fun TrustScoreRing(score: Int, color: Color) {
    Box(
        modifier = Modifier.size(76.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 7.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = (score.coerceIn(0, 100) / 100f) * 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                color = AmoledTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "/100",
                color = AmoledTextSecondary,
                fontSize = 10.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RdapCard(rdap: RdapInfo) {
    val context = LocalContext.current
    val ageColor = when {
        rdap.ageDays == null -> AmoledTextSecondary
        rdap.ageDays < 30 -> AppleRed
        rdap.ageDays < 180 -> AppleOrange
        rdap.ageDays >= 365 -> AppleGreen
        else -> AccentCyan
    }

    TrustSectionCard(title = "Domain Age & Registration (RDAP)") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = rdap.registrableDomain,
                color = AmoledTextPrimary,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium
            )
            CompactTag(label = WebsiteTrustParser.formatAge(rdap.ageDays), color = ageColor)
        }
        rdap.registrar?.let { CopyableDetailRow("Registrar", it) }
        rdap.createdDateIso?.let { CopyableDetailRow("Created", it) }
        rdap.expiresDateIso?.let { exp ->
            val extra = rdap.daysUntilExpiry?.let { " ($it days left)" }.orEmpty()
            CopyableDetailRow("Expires", "$exp$extra")
        }
        rdap.updatedDateIso?.let { CopyableDetailRow("Updated", it) }
        rdap.abuseEmail?.let { email ->
            CopyableDetailRow("Abuse contact", email, valueColor = AccentCyan) {
                copyOfflineText(context, "Abuse Email", email, "Abuse email copied")
            }
        }
        if (rdap.nameservers.isNotEmpty()) {
            CopyableDetailRow("Nameservers", rdap.nameservers.joinToString("\n"))
        }
        if (rdap.statuses.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rdap.statuses.forEach { st ->
                    CompactTag(label = st, color = AmoledTextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SignalsCard(signals: List<TrustSignal>) {
    TrustSectionCard(title = "Signals & Findings (${signals.size})") {
        signals.forEachIndexed { idx, sig ->
            val color = when (sig.severity) {
                OfflineRiskLevel.HIGH -> AppleRed
                OfflineRiskLevel.MODERATE -> AppleOrange
                OfflineRiskLevel.LOW -> AppleGreen
            }
            val deltaLabel = when {
                sig.scoreDelta > 0 -> "+${sig.scoreDelta}"
                sig.scoreDelta < 0 -> "${sig.scoreDelta}"
                else -> "Info"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = sig.title,
                        color = AmoledTextPrimary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = sig.detail,
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                CompactTag(label = deltaLabel, color = color)
            }
            if (idx < signals.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(Color.White.copy(alpha = 0.08f))
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HostingAndShodanCard(
    ipIntel: IpIntelInfo?,
    internetDb: InternetDbSummary?
) {
    TrustSectionCard(title = "Hosting & Shodan InternetDB") {
        ipIntel?.let { ip ->
            CopyableDetailRow("Host IP", ip.ip, valueColor = AccentCyan)
            ip.org?.let { CopyableDetailRow("Organization", it) }
            ip.isp?.takeIf { it != ip.org }?.let { CopyableDetailRow("ISP", it) }
            ip.asn?.let { CopyableDetailRow("ASN", it) }
            val location = listOfNotNull(ip.city, ip.country ?: ip.countryCode).joinToString(", ")
            if (location.isNotBlank()) CopyableDetailRow("Location", location)
            if (ip.sourceLabel.isNotBlank()) CopyableDetailRow("Source", ip.sourceLabel)
        }

        internetDb?.let { db ->
            if (db.tags.isNotEmpty()) {
                SubLabel("Shodan tags")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    db.tags.forEach { tag ->
                        val risky = tag.lowercase(Locale.US) in setOf(
                            "compromised", "malware", "c2", "phishing", "botnet", "scanner", "honeypot"
                        )
                        CompactTag(label = tag, color = if (risky) AppleRed else AppleBlue)
                    }
                }
            }
            if (db.ports.isNotEmpty()) {
                SubLabel("Open ports (${db.ports.size})")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    db.ports.forEach { port ->
                        val highlight = port in setOf(22, 23, 3389, 445, 3306, 5432, 6379, 27017)
                        CompactTag(label = "$port", color = if (highlight) AppleOrange else AccentCyan)
                    }
                }
            }
            if (db.hostnames.isNotEmpty()) {
                CopyableDetailRow("Reverse DNS", db.hostnames.joinToString("\n"))
            }
            if (db.vulns.isNotEmpty()) {
                SubLabel("Known CVEs (${db.vulns.size})")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    db.vulns.take(12).forEach { cve ->
                        CompactTag(label = cve, color = AppleRed)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HttpAuditCard(audit: HttpHeaderAudit) {
    TrustSectionCard(title = "Redirects & Security Headers") {
        audit.pageTitle?.let { CopyableDetailRow("Page title", it) }
        if (audit.statusCode > 0) CopyableDetailRow("Final status", "HTTP ${audit.statusCode}")
        audit.server?.let { CopyableDetailRow("Server", it) }
        CopyableDetailRow("Final URL", audit.finalUrl)

        SubLabel("Browser protection headers (${audit.securityHeaderCount}/5)")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeaderStatusPill("HSTS", audit.hasHsts)
            HeaderStatusPill("CSP", audit.hasCsp)
            HeaderStatusPill("X-Frame", audit.hasXFrameOptions)
            HeaderStatusPill("nosniff", audit.hasXContentTypeOptions)
            HeaderStatusPill("Referrer", audit.hasReferrerPolicy)
        }

        if (audit.redirectChain.isNotEmpty()) {
            SubLabel("Redirect chain (${audit.redirectChain.size} step${if (audit.redirectChain.size == 1) "" else "s"})")
            audit.redirectChain.forEachIndexed { idx, hop ->
                val codeColor = when {
                    hop.statusCode in 200..299 -> AppleGreen
                    hop.statusCode in 300..399 -> AppleOrange
                    hop.statusCode == 0 -> AppleRed
                    else -> AmoledTextSecondary
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    CompactTag(
                        label = if (hop.statusCode > 0) "${idx + 1} · ${hop.statusCode}" else "${idx + 1} · Stop",
                        color = codeColor
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = hop.url,
                            color = AmoledTextPrimary,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall
                        )
                        hop.note?.let { note ->
                            Text(text = note, color = AppleOrange, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderStatusPill(name: String, present: Boolean) {
    val color = if (present) AppleGreen else AmoledTextMuted
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (present) {
            Icon(Icons.Default.Check, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
        }
        Text(
            text = name,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TlsCertificateCard(tls: TlsCertInfo) {
    var expandSans by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    TrustSectionCard(title = "SSL / TLS Certificate") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val allOk = tls.isChainTrusted && !tls.isExpired && !tls.isSelfSigned && !tls.isHostnameMismatch
            CompactTag(label = if (allOk) "Trusted" else "Attention", color = if (allOk) AppleGreen else AppleRed)
            if (tls.isExpired) CompactTag("Expired", AppleRed)
            if (tls.isSelfSigned) CompactTag("Self-signed", AppleRed)
            if (tls.isHostnameMismatch) CompactTag("Hostname mismatch", AppleRed)
            CompactTag(tls.protocol, AccentCyan)
        }
        CopyableDetailRow("Common Name", tls.commonName)
        CopyableDetailRow("Issuer", tls.issuer)
        CopyableDetailRow("Cipher", tls.cipherSuite)
        val validRange = buildString {
            if (tls.validFromMs > 0L) append(dateFmt.format(Date(tls.validFromMs)))
            append(" → ")
            if (tls.validUntilMs > 0L) append(dateFmt.format(Date(tls.validUntilMs)))
        }
        CopyableDetailRow("Validity", "$validRange (${tls.daysRemaining}d left)")

        if (tls.sans.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandSans = !expandSans }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Alternative names (${tls.sans.size})",
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Icon(
                    imageVector = if (expandSans) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AmoledTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(visible = expandSans) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tls.sans.forEach { san ->
                        CompactTag(label = san, color = AmoledTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun DnsCard(dns: DnsSummary, registrable: String) {
    TrustSectionCard(title = "DNS & Email Posture (tap row to copy)") {
        if (dns.aRecords.isNotEmpty()) CopyableDetailRow("A", dns.aRecords.joinToString("\n"))
        if (dns.aaaaRecords.isNotEmpty()) CopyableDetailRow("AAAA", dns.aaaaRecords.joinToString("\n"))
        if (dns.cnameRecords.isNotEmpty()) CopyableDetailRow("CNAME", dns.cnameRecords.joinToString("\n"))
        if (dns.nsRecords.isNotEmpty()) CopyableDetailRow("NS ($registrable)", dns.nsRecords.joinToString("\n"))
        if (dns.mxRecords.isNotEmpty()) CopyableDetailRow("MX", dns.mxRecords.joinToString("\n"))
        CopyableDetailRow("SPF", dns.spfRecord ?: "Not configured")
        CopyableDetailRow("DMARC", dns.dmarcRecord ?: "Not configured")
    }
}

/**
 * Full, non-truncated key/value row with tap-to-copy support so DNS records,
 * Nameservers, CNAMEs, and certificate values are never silently clipped.
 */
@Composable
private fun CopyableDetailRow(
    label: String,
    value: String,
    valueColor: Color = AmoledTextPrimary,
    onCustomCopy: (() -> Unit)? = null
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                if (onCustomCopy != null) onCustomCopy()
                else copyOfflineText(context, label, value, "$label copied")
            }
            .padding(vertical = 3.dp),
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
            color = valueColor,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TrustSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = AmoledTextSecondary
        )
        content()
    }
}

@Composable
private fun SubLabel(text: String) {
    Text(
        text = text,
        color = AmoledTextSecondary,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 4.dp)
    )
}

private fun verdictColors(verdict: TrustVerdict): Pair<Color, Color> = when (verdict) {
    TrustVerdict.TRUSTED -> AppleGreen to TintGreen
    TrustVerdict.CAUTION -> AppleOrange to TintOrange
    TrustVerdict.SUSPICIOUS -> AppleRed to TintRed
    TrustVerdict.UNREACHABLE -> AmoledTextSecondary to AmoledSurfaceHigh
}

private fun decisionColor(decision: NextDnsDecision): Color = when (decision) {
    NextDnsDecision.ALLOW -> AppleGreen
    NextDnsDecision.BLOCK -> AppleRed
    NextDnsDecision.MONITOR -> AppleOrange
}
