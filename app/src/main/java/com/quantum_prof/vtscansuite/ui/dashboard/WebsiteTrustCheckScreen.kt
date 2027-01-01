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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.quantum_prof.vtscansuite.offline.OfflinePreferencesStore
import com.quantum_prof.vtscansuite.offline.OfflineRiskLevel
import com.quantum_prof.vtscansuite.osint.DnsSummary
import com.quantum_prof.vtscansuite.osint.DomainRoleHint
import com.quantum_prof.vtscansuite.osint.HttpHeaderAudit
import com.quantum_prof.vtscansuite.osint.InternetDbSummary
import com.quantum_prof.vtscansuite.osint.IpIntelInfo
import com.quantum_prof.vtscansuite.osint.RdapInfo
import com.quantum_prof.vtscansuite.osint.TlsCertInfo
import com.quantum_prof.vtscansuite.osint.TrustSignal
import com.quantum_prof.vtscansuite.osint.TrustVerdict
import com.quantum_prof.vtscansuite.osint.WebsiteTrustChecker
import com.quantum_prof.vtscansuite.osint.WebsiteTrustParser
import com.quantum_prof.vtscansuite.osint.WebsiteTrustReport
import com.quantum_prof.vtscansuite.ui.components.AppleCircleIconBadge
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
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.TintOrange
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val AccentCyan = Color(0xFF64D2FF)
private val TintCyan = Color(0xFF0A2C38)

@Composable
internal fun WebsiteTrustCheckScreen(
    onScanWithVirusTotal: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    var input by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf<WebsiteTrustReport?>(null) }
    var recentDomains by remember { mutableStateOf(OfflinePreferencesStore.loadRecentTrustDomains(context)) }

    fun runCheck(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            errorMsg = "Enter a domain name or URL (for example: analytics.example.com)."
            return
        }
        keyboard?.hide()
        input = trimmed
        isLoading = true
        errorMsg = null
        scope.launch {
            WebsiteTrustChecker.inspect(trimmed)
                .onSuccess { result ->
                    report = result
                    recentDomains = OfflinePreferencesStore.pushRecentTrustDomain(context, result.queryHost)
                }
                .onFailure { err ->
                    errorMsg = err.message ?: "Could not inspect this domain. Check your internet connection."
                }
            isLoading = false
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
                        text = "Domain age, DNS, hosting, Shodan, SSL & redirect chain. Free · No API key.",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.bodySmall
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
                            val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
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

            FlatButton(
                text = if (isLoading) "Checking domain…" else "Check Trust",
                icon = if (isLoading) null else AppleIcons.ShieldCheck,
                containerColor = AppleBlue,
                enabled = !isLoading && input.isNotBlank(),
                onClick = { runCheck(input) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Recent domains
        if (recentDomains.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT DOMAINS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = AmoledTextSecondary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    TextButton(onClick = {
                        OfflinePreferencesStore.clearRecentTrustDomains(context)
                        recentDomains = emptyList()
                    }) {
                        Text("Clear", color = AmoledTextSecondary, fontSize = 12.sp)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recentDomains.forEach { domain ->
                        FilterPill(
                            label = domain,
                            selected = report?.queryHost.equals(domain, ignoreCase = true),
                            onClick = { runCheck(domain) }
                        )
                    }
                }
            }
        }

        // Loading state
        AnimatedVisibility(visible = isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = AccentCyan, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                Text(
                    text = "Inspecting domain live…",
                    color = AmoledTextPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Checking DNS, Domain Age (RDAP), TLS, Redirects & Hosting",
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
                TrustHeroCard(
                    report = r,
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
                    onScanVt = { onScanWithVirusTotal(r.offlineInspection.cleanedUrl) }
                )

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

        Spacer(Modifier.height(28.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrustHeroCard(
    report: WebsiteTrustReport,
    onCopy: () -> Unit,
    onShare: () -> Unit,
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
                }
                Text(
                    text = "Checked in ${report.durationMs} ms · ${report.domainRoleReason}",
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // NextDNS recommendation banner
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
                onClick = onCopy,
                modifier = Modifier.weight(1f)
            )
            FlatOutlinedButton(
                text = "Share",
                icon = Icons.Default.Share,
                contentColor = AmoledTextPrimary,
                borderColor = Color.White.copy(alpha = 0.16f),
                onClick = onShare,
                modifier = Modifier.weight(1f)
            )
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
        rdap.registrar?.let { DetailLine("Registrar", it) }
        rdap.createdDateIso?.let { DetailLine("Created", it) }
        rdap.expiresDateIso?.let { exp ->
            val extra = rdap.daysUntilExpiry?.let { " ($it days left)" }.orEmpty()
            DetailLine("Expires", "$exp$extra")
        }
        rdap.updatedDateIso?.let { DetailLine("Updated", it) }
        rdap.abuseEmail?.let { email ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { copyOfflineText(context, "Abuse Email", email, "Abuse email copied") },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Abuse contact", color = AmoledTextSecondary, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = email,
                    color = AccentCyan,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (rdap.nameservers.isNotEmpty()) {
            DetailLine("Nameservers", rdap.nameservers.joinToString("\n"))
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
    val context = LocalContext.current
    TrustSectionCard(title = "Hosting & Shodan InternetDB") {
        ipIntel?.let { ip ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { copyOfflineText(context, "IP Address", ip.ip, "IP copied") },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Host IP", color = AmoledTextSecondary, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = ip.ip,
                    color = AccentCyan,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            ip.org?.let { DetailLine("Organization", it) }
            ip.isp?.takeIf { it != ip.org }?.let { DetailLine("ISP", it) }
            ip.asn?.let { DetailLine("ASN", it) }
            val location = listOfNotNull(ip.city, ip.country ?: ip.countryCode).joinToString(", ")
            if (location.isNotBlank()) DetailLine("Location", location)
            if (ip.sourceLabel.isNotBlank()) DetailLine("Source", ip.sourceLabel)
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
                DetailLine("Reverse DNS", db.hostnames.take(5).joinToString(", "))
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
        audit.pageTitle?.let { DetailLine("Page title", it) }
        if (audit.statusCode > 0) DetailLine("Final status", "HTTP ${audit.statusCode}")
        audit.server?.let { DetailLine("Server", it) }
        DetailLine("Final URL", audit.finalUrl)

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
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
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
            fontWeight = FontWeight.Medium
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
        DetailLine("Common Name", tls.commonName)
        DetailLine("Issuer", tls.issuer)
        DetailLine("Cipher", tls.cipherSuite)
        val validRange = buildString {
            if (tls.validFromMs > 0L) append(dateFmt.format(Date(tls.validFromMs)))
            append(" → ")
            if (tls.validUntilMs > 0L) append(dateFmt.format(Date(tls.validUntilMs)))
        }
        DetailLine("Validity", "$validRange (${tls.daysRemaining}d left)")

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
    TrustSectionCard(title = "DNS & Email Posture") {
        if (dns.aRecords.isNotEmpty()) DetailLine("A", dns.aRecords.joinToString(", "))
        if (dns.aaaaRecords.isNotEmpty()) DetailLine("AAAA", dns.aaaaRecords.take(3).joinToString("\n"))
        if (dns.cnameRecords.isNotEmpty()) DetailLine("CNAME", dns.cnameRecords.joinToString("\n"))
        if (dns.nsRecords.isNotEmpty()) DetailLine("NS ($registrable)", dns.nsRecords.take(4).joinToString("\n"))
        if (dns.mxRecords.isNotEmpty()) DetailLine("MX", dns.mxRecords.take(4).joinToString("\n"))
        DetailLine("SPF", dns.spfRecord ?: "Not configured")
        DetailLine("DMARC", dns.dmarcRecord ?: "Not configured")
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
