// ui/results/ResultsScreen.kt
package com.quantum_prof.vtscansuite.ui.results

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.quantum_prof.vtscansuite.data.model.AndroguardInfo
import com.quantum_prof.vtscansuite.data.model.DnsRecord
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.ReportAttributes
import com.quantum_prof.vtscansuite.scan.ScanTargetClassifier
import com.quantum_prof.vtscansuite.scan.ScanTargetType
import com.quantum_prof.vtscansuite.ui.components.AnimatedCounter
import com.quantum_prof.vtscansuite.ui.components.CopyableField
import com.quantum_prof.vtscansuite.ui.components.ExpandableCard
import com.quantum_prof.vtscansuite.ui.components.FlatButton
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
import com.quantum_prof.vtscansuite.ui.components.FrostedGlassHighFillBrush
import com.quantum_prof.vtscansuite.ui.components.GroupedListCard
import com.quantum_prof.vtscansuite.ui.components.GroupedListDivider
import com.quantum_prof.vtscansuite.ui.components.GroupedListRow
import com.quantum_prof.vtscansuite.ui.components.HelpIcon
import com.quantum_prof.vtscansuite.ui.components.KeyValueRow
import com.quantum_prof.vtscansuite.ui.components.LocalShowHelp
import com.quantum_prof.vtscansuite.ui.components.Pill
import com.quantum_prof.vtscansuite.ui.components.SectionCard
import com.quantum_prof.vtscansuite.ui.components.SectionHeader
import com.quantum_prof.vtscansuite.ui.components.StatBar
import com.quantum_prof.vtscansuite.ui.components.TagFlow
import com.quantum_prof.vtscansuite.ui.components.ambientSlateBackdrop
import com.quantum_prof.vtscansuite.ui.components.frostedGlass
import com.quantum_prof.vtscansuite.ui.components.frostedTintedGlass
import com.quantum_prof.vtscansuite.ui.theme.AmoledBlack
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
import com.quantum_prof.vtscansuite.ui.theme.BackdropOchreGlow
import com.quantum_prof.vtscansuite.ui.theme.BackdropOxbloodGlow
import com.quantum_prof.vtscansuite.ui.theme.BackdropSageGlow
import com.quantum_prof.vtscansuite.ui.theme.BackdropSteelGlow
import com.quantum_prof.vtscansuite.ui.theme.ExpressiveColors
import com.quantum_prof.vtscansuite.ui.theme.GlassNavBarFill
import com.quantum_prof.vtscansuite.ui.theme.GlassNavBarHairline
import com.quantum_prof.vtscansuite.ui.theme.TintBlue
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.TintOrange
import com.quantum_prof.vtscansuite.ui.theme.TintPurple
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.theme.expressive
import com.quantum_prof.vtscansuite.ui.theme.subPageTransition
import com.quantum_prof.vtscansuite.ui.util.asDisplayString
import com.quantum_prof.vtscansuite.ui.util.formatEpochSeconds
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.Locale

private enum class Verdict { MALICIOUS, SUSPICIOUS, SAFE, UNKNOWN }

private enum class DetailSubPage(val title: String) {
    HASHES("Hashes & signatures"),
    DNS("DNS records"),
    CERTIFICATE("HTTPS certificate"),
    WHOIS("WHOIS record"),
    ANDROID("Android app analysis"),
    SANDBOX("Sandbox verdicts"),
    BEHAVIOR("Behavior analysis"),
    NETWORK("Network analysis"),
    RELATIONS("Relations"),
    YARA("Crowdsourced YARA"),
    SIGNATURE("Signature info"),
    PE("PE file structure"),
    EXIF("ExifTool metadata"),
    ADDITIONAL("Additional data")
}

private object Help {
    const val DETECTION = "How VirusTotal's security engines judged this item.\n" +
        "• Malicious — the engine believes it is harmful.\n" +
        "• Suspicious — the engine is unsure but sees warning signs.\n" +
        "• Harmless — the engine explicitly considers it safe.\n" +
        "• Undetected — the engine scanned it and found nothing.\n" +
        "• Unsupported / Timeout / Failure — the engine could not analyse it."
    const val THREAT = "VirusTotal's aggregated guess at what this threat is, based on the labels many engines assigned.\n" +
        "• Suggested label — the single most likely name.\n" +
        "• Categories — the type of threat (trojan, adware, …).\n" +
        "• Family names — specific malware families and how many engines named each."
    const val FILE_IDENTITY = "What this file actually is.\n" +
        "• Name / Other names — filenames it has been seen under.\n" +
        "• Type & Extension — the detected file format.\n" +
        "• Size — the file size.\n" +
        "• Magic — a signature describing the format from its first bytes.\n" +
        "• TrID — a probability guess of the file type from its content."
    const val URL = "Details about the scanned link.\n" +
        "• URL / Final URL — the address you scanned and where it ends up after redirects.\n" +
        "• Page title & HTTP status — what the server returned.\n" +
        "• Categories — topic labels vendors assign to the site.\n" +
        "• Threat names — threats associated with the URL, if any."
    const val HASHES = "Cryptographic fingerprints of the file — unique IDs you can use to look it up elsewhere or to prove two files are identical. Tap any value to copy it.\n" +
        "• SHA-256 / SHA-1 / MD5 — standard content hashes (SHA-256 is the strongest).\n" +
        "• SSDEEP / TLSH — \"fuzzy\" hashes that also match near-identical files.\n" +
        "• VHASH / Authentihash / Permhash — VirusTotal and signature/permission-based fingerprints."
    const val HISTORY = "How long VirusTotal has known this item and what the community thinks.\n" +
        "• First seen / Last submitted / Last analysis — key dates.\n" +
        "• Times submitted / Unique sources — how often and by how many different submitters.\n" +
        "• Reputation — a score (negative = bad, positive = trusted).\n" +
        "• Community votes — harmless vs. malicious votes from VirusTotal users."
    const val ANDROID = "Static analysis of the Android app via Androguard (without running it).\n" +
        "• Package / Main activity — the app's ID and entry screen.\n" +
        "• Version code — the app's internal build number.\n" +
        "• Min / Target SDK — the Android versions it supports and targets."
    const val PERMISSIONS = "Android permissions the app requests. Highlighted entries are sensitive — they can access SMS, calls, contacts, location, camera, microphone or storage. Many dangerous permissions on an unknown app is a red flag."
    const val SANDBOX = "Verdicts from automated sandboxes that actually ran the file in an isolated environment to watch its behaviour.\n" +
        "• Sandbox name — which analysis system produced the verdict.\n" +
        "• Category — its overall judgement (e.g. malicious).\n" +
        "• Malware names / classification — threats the sandbox observed at runtime."
    const val YARA = "Community-contributed YARA rules that matched this file. Each rule is a pattern describing known malware or noteworthy traits.\n" +
        "• Rule name & description — what the rule looks for.\n" +
        "• Ruleset & author — where the rule comes from."
    const val SIGNATURE = "Digital code-signing details: who signed the file and whether the signature is valid. A trusted, valid signature makes tampering less likely."
    const val PE = "Internal structure of a Windows executable (PE format): its sections, imported libraries and header fields. Unusual imports or packed sections can hint at malicious behaviour."
    const val EXIF = "Metadata embedded in the file by the tool that created it — for example author, software, camera model and timestamps."
    const val ENGINES = "The individual verdict from each security vendor.\n" +
        "• Detections — engines that flagged this item as malicious or suspicious (with the threat name they used).\n" +
        "• The rest reported no threat, or could not scan this file type."
    const val ADDITIONAL = "Every other field VirusTotal returned for this item that doesn't have a dedicated section above — shown exactly as the API delivered it, so nothing is hidden (e.g. packers, Sigma/IDS results, format-specific metadata, capabilities…)."
    const val BEHAVIOR = "Dynamic behavior observed when running the file inside VirusTotal sandboxes: spawned processes, file system changes, registry edits, mutexes, and MITRE ATT&CK techniques."
    const val NETWORK = "Network activity observed during sandbox execution or analysis: DNS lookups, HTTP requests, IP traffic, TLS/JA3 fingerprints, and contacted endpoints."
    const val RELATIONS = "Related domains, IP addresses, URLs, and linked files in VirusTotal. Tap any indicator to scan it directly or open its report."
    const val IP_INFO = "Network ownership and geolocation intelligence for this IP address, including ASN, CIDR range, registry, and TLS/JARM fingerprint."
    const val DOMAIN_INFO = "Domain registration, registrar, lifecycle dates, categories, and traffic popularity rankings."
    const val DNS = "Latest DNS resource records observed by VirusTotal (A, AAAA, MX, NS, TXT, CNAME). Tap IP or domain targets to scan them directly."
    const val CERTIFICATE = "TLS/SSL certificate details last observed by VirusTotal for this domain or endpoint."
    const val WHOIS = "Raw WHOIS registration record retrieved by VirusTotal."
}

private val HANDLED_ATTR_KEYS = setOf(
    "last_analysis_stats", "last_analysis_results",
    "meaningful_name", "names", "size", "magic",
    "type_description", "type_extension", "type_tags", "tags", "trid",
    "md5", "sha1", "sha256", "ssdeep", "tlsh", "vhash", "authentihash", "permhash",
    "reputation", "total_votes",
    "first_submission_date", "last_submission_date", "last_analysis_date", "creation_date",
    "times_submitted", "unique_sources",
    "popular_threat_classification",
    "sandbox_verdicts", "crowdsourced_yara_results",
    "androguard", "signature_info", "pe_info", "exiftool",
    "url", "final_url", "title", "categories",
    "last_http_response_code", "last_http_response_content_length",
    "redirection_chain", "outgoing_links", "threat_names",
    "asn", "as_owner", "country", "continent", "network", "regional_internet_registry",
    "registrar", "last_update_date", "expiration_date", "whois", "whois_date",
    "jarm", "last_dns_records", "last_dns_records_date",
    "last_https_certificate", "last_https_certificate_date", "popularity_ranks"
)

private data class VerdictStyle(
    val color: Color,
    val container: Color,
    val onContainer: Color,
    val icon: ImageVector,
    val title: String,
    val subtitle: String
)

@Composable
private fun verdictStyleFor(verdict: Verdict, e: ExpressiveColors): VerdictStyle = when (verdict) {
    Verdict.MALICIOUS -> VerdictStyle(
        color = e.danger, container = e.dangerContainer, onContainer = e.onDangerContainer,
        icon = Icons.Default.GppBad, title = "Threat detected",
        subtitle = "Multiple engines flag this as malicious."
    )
    Verdict.SUSPICIOUS -> VerdictStyle(
        color = e.warning, container = e.warningContainer, onContainer = e.onWarningContainer,
        icon = Icons.Default.GppMaybe, title = "Suspicious",
        subtitle = "Some engines report suspicious behaviour."
    )
    Verdict.SAFE -> VerdictStyle(
        color = e.safe, container = e.safeContainer, onContainer = e.onSafeContainer,
        icon = Icons.Default.GppGood, title = "No detections",
        subtitle = "No engine reported a threat."
    )
    Verdict.UNKNOWN -> VerdictStyle(
        color = AmoledTextSecondary,
        container = AmoledSurfaceHigh,
        onContainer = AmoledTextPrimary,
        icon = Icons.Default.Shield, title = "No verdict",
        subtitle = "No analysis results are available yet for this item."
    )
}

private data class DetailSectionEntry(
    val subPage: DetailSubPage,
    val icon: ImageVector,
    val accent: Color,
    val tileColor: Color,
    val hint: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    report: FileReportResponse,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onBackClick: () -> Unit,
    showHelp: Boolean = true,
    onRefreshClick: (() -> Unit)? = null,
    onScanIoc: ((String) -> Unit)? = null,
    initialSubPageName: String? = null,
    onSubPageChanged: ((String?) -> Unit)? = null
) {
    val context = LocalContext.current
    val attr = report.data.attributes
    val stats = attr.lastAnalysisStats
    val e = MaterialTheme.expressive

    var activeSubPage by rememberSaveable(report.data.id) {
        mutableStateOf(
            initialSubPageName?.let { name -> DetailSubPage.entries.firstOrNull { it.name == name } }
        )
    }
    LaunchedEffect(activeSubPage) {
        onSubPageChanged?.invoke(activeSubPage?.name)
    }
    var selectedPivotIoc by remember { mutableStateOf<PivotIoc?>(null) }

    BackHandler {
        if (activeSubPage != null) {
            activeSubPage = null
        } else {
            onBackClick()
        }
    }

    val verdict = when {
        stats.malicious > 0 -> Verdict.MALICIOUS
        stats.suspicious > 0 -> Verdict.SUSPICIOUS
        stats.total > 0 -> Verdict.SAFE
        else -> Verdict.UNKNOWN
    }
    val style = verdictStyleFor(verdict, e)
    val vtTypeLower = report.data.type.lowercase(Locale.US)
    val isUrl = vtTypeLower == "url" || attr.url != null
    val isIp = vtTypeLower == "ip_address" || vtTypeLower == "ip-address"
    val isDomain = vtTypeLower == "domain"

    val availableHashesCount = remember(attr) {
        listOfNotNull(
            attr.sha256, attr.sha1, attr.md5, attr.ssdeep,
            attr.tlsh, attr.vhash, attr.authentihash, attr.permhash
        ).size
    }
    val hasHashes = availableHashesCount > 0 || (
        attr.sha256 != null || attr.sha1 != null || attr.md5 != null ||
            attr.ssdeep != null || attr.tlsh != null || attr.vhash != null
        )

    var detailed by rememberSaveable { mutableStateOf(false) }

    var onlyDetections by remember { mutableStateOf(verdict == Verdict.MALICIOUS || verdict == Verdict.SUSPICIOUS) }
    val sortedEngines = remember(attr.lastAnalysisResults) {
        attr.lastAnalysisResults.values.sortedWith(
            compareByDescending<EngineResult> { it.category == "malicious" }
                .thenByDescending { it.category == "suspicious" }
                .thenComparator { a, b -> String.CASE_INSENSITIVE_ORDER.compare(a.engineName, b.engineName) }
        )
    }
    val visibleEngines = remember(sortedEngines, onlyDetections) {
        if (onlyDetections) sortedEngines.filter { it.category == "malicious" || it.category == "suspicious" }
        else sortedEngines
    }
    val detectionEngines = remember(sortedEngines) {
        sortedEngines.filter { it.category == "malicious" || it.category == "suspicious" }
    }
    val detectionCount = detectionEngines.size
    val enginesToShow = if (detailed) visibleEngines else detectionEngines

    val extraAttributes = remember(report.data.attributesRaw) {
        JsonObject(report.data.attributesRaw.filterKeys { it !in HANDLED_ATTR_KEYS })
    }

    val behaviourSummary = report.data.behaviourSummary
    val nonNetworkBehaviour = remember(behaviourSummary) {
        behaviourSummary?.let { bs ->
            JsonObject(
                bs.filter { (k, v) -> k !in NETWORK_BEHAVIOR_KEYS && !isJsonElementEmpty(v) }
            )
        }
    }
    val networkGroupCount = remember(behaviourSummary, report.data.relationships) {
        val netB = behaviourSummary?.count { (k, v) ->
            k in NETWORK_BEHAVIOR_KEYS && !isJsonElementEmpty(v)
        } ?: 0
        val netR = report.data.relationships?.count { (k, v) ->
            k in NETWORK_RELATION_KEYS && relationItems(v).isNotEmpty()
        } ?: 0
        netB + netR
    }
    val nonEmptyRelations = remember(report.data.relationships) {
        report.data.relationships?.entries
            ?.mapNotNull { (k, v) ->
                val items = relationItems(v)
                if (items.isEmpty()) null else k to items
            }.orEmpty()
    }

    val detailSections = remember(
        report,
        hasHashes,
        availableHashesCount,
        nonNetworkBehaviour,
        networkGroupCount,
        nonEmptyRelations,
        extraAttributes
    ) {
        buildList {
            if (hasHashes) {
                val count = availableHashesCount.coerceAtLeast(1)
                add(DetailSectionEntry(DetailSubPage.HASHES, Icons.Default.Fingerprint, AppleBlue, TintBlue, "$count"))
            }
            if (attr.lastDnsRecords.isNotEmpty()) {
                add(
                    DetailSectionEntry(
                        DetailSubPage.DNS,
                        Icons.Default.Dns,
                        AppleBlue,
                        TintBlue,
                        "${attr.lastDnsRecords.size}"
                    )
                )
            }
            attr.lastHttpsCertificate?.takeIf { it.isNotEmpty() }?.let { cert ->
                add(
                    DetailSectionEntry(
                        DetailSubPage.CERTIFICATE,
                        Icons.Default.Lock,
                        AppleGreen,
                        TintGreen,
                        "${cert.size}"
                    )
                )
            }
            if (!attr.whois.isNullOrBlank()) {
                add(
                    DetailSectionEntry(
                        DetailSubPage.WHOIS,
                        Icons.Default.Public,
                        ApplePurple,
                        TintPurple,
                        "WHOIS"
                    )
                )
            }
            attr.androguard?.let { ag ->
                add(
                    DetailSectionEntry(
                        DetailSubPage.ANDROID,
                        Icons.Default.Android,
                        AppleGreen,
                        TintGreen,
                        ag.packageName ?: "Androguard"
                    )
                )
            }
            if (attr.sandboxVerdicts.isNotEmpty()) {
                add(
                    DetailSectionEntry(
                        DetailSubPage.SANDBOX,
                        Icons.Default.Science,
                        ApplePurple,
                        TintPurple,
                        "${attr.sandboxVerdicts.size}"
                    )
                )
            }
            if (nonNetworkBehaviour != null && nonNetworkBehaviour.isNotEmpty()) {
                add(
                    DetailSectionEntry(
                        DetailSubPage.BEHAVIOR,
                        Icons.Default.BugReport,
                        AppleOrange,
                        TintOrange,
                        "${nonNetworkBehaviour.size}"
                    )
                )
            }
            if (networkGroupCount > 0) {
                add(
                    DetailSectionEntry(
                        DetailSubPage.NETWORK,
                        Icons.Default.Language,
                        AppleBlue,
                        TintBlue,
                        "$networkGroupCount"
                    )
                )
            }
            if (nonEmptyRelations.isNotEmpty()) {
                add(
                    DetailSectionEntry(
                        DetailSubPage.RELATIONS,
                        Icons.Default.Link,
                        ApplePurple,
                        TintPurple,
                        "${nonEmptyRelations.size}"
                    )
                )
            }
            if (attr.crowdsourcedYaraResults.isNotEmpty()) {
                add(
                    DetailSectionEntry(
                        DetailSubPage.YARA,
                        Icons.Default.Security,
                        AppleOrange,
                        TintOrange,
                        "${attr.crowdsourcedYaraResults.size}"
                    )
                )
            }
            attr.signatureInfo?.let { sig ->
                add(
                    DetailSectionEntry(
                        DetailSubPage.SIGNATURE,
                        Icons.Default.Verified,
                        AppleGreen,
                        TintGreen,
                        "${sig.size}"
                    )
                )
            }
            attr.peInfo?.let { pe ->
                add(
                    DetailSectionEntry(
                        DetailSubPage.PE,
                        Icons.Default.Code,
                        AppleBlue,
                        TintBlue,
                        "${pe.size}"
                    )
                )
            }
            attr.exiftool?.let { ex ->
                add(
                    DetailSectionEntry(
                        DetailSubPage.EXIF,
                        Icons.Default.Description,
                        AmoledTextSecondary,
                        AmoledSurfaceHigh,
                        "${ex.size}"
                    )
                )
            }
            if (extraAttributes.isNotEmpty()) {
                add(
                    DetailSectionEntry(
                        DetailSubPage.ADDITIONAL,
                        Icons.Default.DataObject,
                        AmoledTextSecondary,
                        AmoledSurfaceHigh,
                        "${extraAttributes.size}"
                    )
                )
            }
        }
    }

    val listState = rememberLazyListState()

    CompositionLocalProvider(LocalShowHelp provides showHelp) {
        AnimatedContent(
            targetState = activeSubPage,
            transitionSpec = { subPageTransition(forward = targetState != null) },
            label = "resultsSubPage"
        ) { currentSub ->
            if (currentSub == null) {
                val verdictGlow = when (verdict) {
                    Verdict.MALICIOUS -> BackdropOxbloodGlow
                    Verdict.SUSPICIOUS -> BackdropOchreGlow
                    Verdict.SAFE -> BackdropSageGlow
                    Verdict.UNKNOWN -> BackdropSteelGlow
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .ambientSlateBackdrop(primaryGlow = verdictGlow)
                ) {
                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            Column {
                                TopAppBar(
                                    title = {
                                        Text(
                                            "Analysis report",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = AmoledTextPrimary
                                        )
                                    },
                                    navigationIcon = {
                                        IconButton(onClick = onBackClick) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                tint = AmoledTextPrimary
                                            )
                                        }
                                    },
                                    actions = {
                                        Row(
                                            modifier = Modifier.padding(end = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (onRefreshClick != null) {
                                                TopBarCircleAction(
                                                    icon = Icons.Default.Refresh,
                                                    contentDescription = "Refresh from VirusTotal",
                                                    tint = AmoledTextPrimary,
                                                    onClick = onRefreshClick
                                                )
                                            }
                                            TopBarCircleAction(
                                                icon = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = if (isSaved) "Remove from saved" else "Save scan",
                                                tint = if (isSaved) AppleBlue else AmoledTextSecondary,
                                                onClick = onToggleSave
                                            )
                                            TopBarCircleAction(
                                                icon = Icons.Default.Share,
                                                contentDescription = "Share",
                                                tint = AmoledTextPrimary,
                                                onClick = { shareReport(context, report, verdict) }
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = GlassNavBarFill,
                                        scrolledContainerColor = GlassNavBarFill
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.6.dp)
                                        .background(GlassNavBarHairline)
                                )
                            }
                        }
                    ) { innerPadding ->
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 128.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "mode-toggle", contentType = "toggle") {
                            ReportModeToggle(detailed = detailed, onChange = { detailed = it })
                        }

                        val heroTagline = attr.popularThreatClassification?.suggestedThreatLabel
                            ?: if (stats.total > 0) "${stats.total} engines analyzed" else null
                        item(key = "verdict-hero", contentType = "hero") {
                            VerdictHero(
                                verdict = verdict,
                                style = style,
                                malicious = stats.malicious,
                                suspicious = stats.suspicious,
                                total = stats.total,
                                tagline = heroTagline
                            )
                        }

                        item(key = "detection-breakdown", contentType = "card") {
                            DetectionBreakdownCard(stats, e)
                        }

                        attr.popularThreatClassification?.let { threat ->
                            item(key = "threat-classification", contentType = "card") {
                                ThreatClassificationCard(threat)
                            }
                        }

                        when {
                            isUrl -> item(key = "url-info", contentType = "card") {
                                UrlInfoCard(
                                    attr = attr,
                                    detailed = detailed,
                                    onIocClick = { selectedPivotIoc = it }
                                )
                            }
                            isIp -> item(key = "ip-info", contentType = "card") {
                                IpInfoCard(ip = report.data.id, attr = attr)
                            }
                            isDomain -> item(key = "domain-info", contentType = "card") {
                                DomainInfoCard(
                                    domain = report.data.id,
                                    attr = attr,
                                    detailed = detailed,
                                    onIocClick = { selectedPivotIoc = it }
                                )
                            }
                            else -> item(key = "file-identity", contentType = "card") {
                                FileIdentityCard(attr)
                            }
                        }

                        item(key = "history-reputation", contentType = "card") {
                            HistoryReputationCard(attr, e)
                        }

                        // Detailed mode grouped list of sections
                        if (detailed && detailSections.isNotEmpty()) {
                            item(key = "details-list", contentType = "details-list") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "Details",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = AmoledTextSecondary,
                                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                                    )
                                    GroupedListCard {
                                        detailSections.forEachIndexed { idx, entry ->
                                            GroupedListRow(
                                                title = entry.subPage.title,
                                                icon = entry.icon,
                                                accent = entry.accent,
                                                iconContainerColor = entry.tileColor,
                                                trailingText = entry.hint,
                                                onClick = { activeSubPage = entry.subPage }
                                            )
                                            if (idx < detailSections.lastIndex) {
                                                GroupedListDivider()
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Engine results (Quick shows detections only; Detailed shows filter + all/detections)
                        if (detailed || detectionEngines.isNotEmpty()) {
                            item(key = "engines-header", contentType = "engines-header") {
                                EnginesHeader(
                                    total = sortedEngines.size,
                                    detections = detectionCount,
                                    onlyDetections = onlyDetections,
                                    onToggle = { onlyDetections = it },
                                    showFilter = detailed
                                )
                            }

                            items(enginesToShow, key = { it.engineName }, contentType = { "engine" }) { engine ->
                                EngineRow(engine, e)
                            }
                        }

                        item(key = "vt-button", contentType = "button") {
                            FlatOutlinedButton(
                                text = "View full report on VirusTotal",
                                icon = Icons.AutoMirrored.Filled.OpenInNew,
                                contentColor = AppleBlue,
                                borderColor = AppleBlue.copy(alpha = 0.45f),
                                onClick = { openVtReport(context, report) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            )
                        }

                        item(key = "bottom-spacer", contentType = "spacer") {
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
                }
            } else {
                DetailSectionSubPage(
                    subPage = currentSub,
                    report = report,
                    extraAttributes = extraAttributes,
                    nonNetworkBehaviour = nonNetworkBehaviour,
                    onIocClick = { selectedPivotIoc = it },
                    onBack = { activeSubPage = null }
                )
            }
        }

        selectedPivotIoc?.let { ioc ->
            IocPivotDialog(
                ioc = ioc,
                onDismiss = { selectedPivotIoc = null },
                onScan = onScanIoc?.let { scanFn ->
                    {
                        selectedPivotIoc = null
                        scanFn(ioc.target)
                    }
                }
            )
        }
    }
}

@Composable
private fun TopBarCircleAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(36.dp)
            .frostedGlass(shape = CircleShape, borderWidth = 0.75.dp),
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ============================================================================
//  SUB-PAGE FOR EACH DETAILED SECTION
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailSectionSubPage(
    subPage: DetailSubPage,
    report: FileReportResponse,
    extraAttributes: JsonObject,
    nonNetworkBehaviour: JsonObject?,
    onIocClick: (PivotIoc) -> Unit,
    onBack: () -> Unit
) {
    val attr = report.data.attributes
    Box(
        modifier = Modifier
            .fillMaxSize()
            .ambientSlateBackdrop(primaryGlow = BackdropSteelGlow)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Text(
                                subPage.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = AmoledTextPrimary
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = AmoledTextPrimary
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = GlassNavBarFill,
                            scrolledContainerColor = GlassNavBarFill
                        )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(GlassNavBarHairline)
                    )
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (subPage) {
                DetailSubPage.HASHES -> item { HashesCard(attr, report.data.id) }
                DetailSubPage.DNS -> item {
                    DnsRecordsCard(
                        records = attr.lastDnsRecords,
                        recordedAt = attr.lastDnsRecordsDate,
                        onIocClick = onIocClick
                    )
                }
                DetailSubPage.CERTIFICATE -> attr.lastHttpsCertificate?.let { cert ->
                    item {
                        SectionCard(
                            title = "HTTPS certificate",
                            subtitle = attr.lastHttpsCertificateDate?.let { "Observed ${formatEpochSeconds(it)}" },
                            icon = Icons.Default.Lock,
                            accent = AppleGreen,
                            iconContainerColor = TintGreen,
                            help = Help.CERTIFICATE
                        ) {
                            JsonDetailList(cert)
                        }
                    }
                }
                DetailSubPage.WHOIS -> attr.whois?.takeIf { it.isNotBlank() }?.let { whois ->
                    item {
                        WhoisCard(whois = whois, whoisDate = attr.whoisDate)
                    }
                }
                DetailSubPage.ANDROID -> attr.androguard?.let { ag ->
                    val rawAndroguard = report.data.attributesRaw["androguard"] as? JsonObject
                    item { AndroidCard(ag, rawAndroguard) }
                }
                DetailSubPage.SANDBOX -> item { SandboxCard(attr) }
                DetailSubPage.BEHAVIOR -> nonNetworkBehaviour?.let { nonNet ->
                    item {
                        BehaviorAnalysisCard(
                            behaviourSummary = nonNet,
                            sandboxVerdicts = attr.sandboxVerdicts,
                            initiallyExpanded = true
                        )
                    }
                }
                DetailSubPage.NETWORK -> item {
                    NetworkAnalysisCard(
                        behaviourSummary = report.data.behaviourSummary,
                        relationships = report.data.relationships,
                        initiallyExpanded = true,
                        onIocClick = onIocClick
                    )
                }
                DetailSubPage.RELATIONS -> report.data.relationships?.let { rel ->
                    item {
                        RelationsCard(
                            relationships = rel,
                            initiallyExpanded = true,
                            onIocClick = onIocClick
                        )
                    }
                }
                DetailSubPage.YARA -> item { YaraCard(attr) }
                DetailSubPage.SIGNATURE -> attr.signatureInfo?.let { sig ->
                    item {
                        SectionCard(
                            title = "Signature info",
                            icon = Icons.Default.Verified,
                            accent = AppleGreen,
                            iconContainerColor = TintGreen,
                            help = Help.SIGNATURE
                        ) {
                            JsonDetailList(sig)
                        }
                    }
                }
                DetailSubPage.PE -> attr.peInfo?.let { pe ->
                    item {
                        SectionCard(
                            title = "PE file structure",
                            icon = Icons.Default.Code,
                            accent = AppleBlue,
                            iconContainerColor = TintBlue,
                            help = Help.PE
                        ) {
                            JsonDetailList(pe)
                        }
                    }
                }
                DetailSubPage.EXIF -> attr.exiftool?.let { ex ->
                    item {
                        SectionCard(
                            title = "ExifTool metadata",
                            icon = Icons.Default.Description,
                            accent = AmoledTextSecondary,
                            iconContainerColor = AmoledSurfaceHigh,
                            help = Help.EXIF
                        ) {
                            JsonDetailList(ex)
                        }
                    }
                }
                DetailSubPage.ADDITIONAL -> item {
                    SectionCard(
                        title = "Additional data",
                        subtitle = "${extraAttributes.size} fields",
                        icon = Icons.Default.DataObject,
                        accent = AmoledTextSecondary,
                        iconContainerColor = AmoledSurfaceHigh,
                        help = Help.ADDITIONAL
                    ) {
                        JsonDetailList(extraAttributes)
                    }
                }
            }
        }
    }
    }
}

// ============================================================================
//  QUICK / DETAILED SEGMENTED CONTROL
// ============================================================================
@Composable
private fun ReportModeToggle(detailed: Boolean, onChange: (Boolean) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = RoundedCornerShape(50)),
        shape = RoundedCornerShape(50),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentOption(
                label = "Quick",
                selected = !detailed,
                onClick = { onChange(false) },
                modifier = Modifier.weight(1f)
            )
            SegmentOption(
                label = "Detailed",
                selected = detailed,
                onClick = { onChange(true) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) AmoledSurfaceHigh.copy(alpha = 0.85f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) AmoledTextPrimary else AmoledTextSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ============================================================================
//  HERO – Frosted Glass AMOLED Verdict Card with Colored Ring
// ============================================================================
@Composable
private fun VerdictHero(
    verdict: Verdict,
    style: VerdictStyle,
    malicious: Int,
    suspicious: Int,
    total: Int,
    tagline: String?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.HeroCard),
        shape = VetoShapes.HeroCard,
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VerdictGauge(verdict, style, malicious, suspicious, total)

            Text(
                text = style.title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = AmoledTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = style.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AmoledTextSecondary,
                textAlign = TextAlign.Center
            )
            if (tagline != null) {
                Pill(
                    text = tagline,
                    container = style.container,
                    content = style.color,
                    icon = if (verdict == Verdict.MALICIOUS || verdict == Verdict.SUSPICIOUS) {
                        Icons.Default.BugReport
                    } else {
                        Icons.Default.Verified
                    }
                )
            }
        }
    }
}

@Composable
private fun VerdictGauge(
    verdict: Verdict,
    style: VerdictStyle,
    malicious: Int,
    suspicious: Int,
    total: Int
) {
    val maliciousFraction = if (total > 0) malicious.toFloat() / total else 0f
    val suspiciousFraction = if (total > 0) suspicious.toFloat() / total else 0f

    val animMal = remember { Animatable(0f) }
    val animSus = remember { Animatable(0f) }
    LaunchedEffect(maliciousFraction, suspiciousFraction) {
        animSus.animateTo(suspiciousFraction, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow))
    }
    LaunchedEffect(maliciousFraction) {
        animMal.animateTo(maliciousFraction, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessVeryLow))
    }

    val trackColor = AmoledSurfaceHigh
    val isSafe = verdict == Verdict.SAFE
    val warnColor = AppleOrange

    Box(modifier = Modifier.size(188.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(176.dp)) {
            val stroke = 14.dp.toPx()
            drawCircle(
                color = trackColor,
                radius = (size.minDimension - stroke) / 2,
                style = Stroke(width = stroke)
            )
            if (isSafe) {
                drawArc(
                    color = style.color,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            } else if (verdict != Verdict.UNKNOWN) {
                if (animSus.value > 0f) {
                    drawArc(
                        color = warnColor,
                        startAngle = -90f + animMal.value * 360f,
                        sweepAngle = (animSus.value * 360f).coerceAtLeast(6f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                if (malicious > 0) {
                    drawArc(
                        color = style.color,
                        startAngle = -90f,
                        sweepAngle = (animMal.value * 360f).coerceAtLeast(8f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(style.icon, contentDescription = null, tint = style.color, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(4.dp))
            if (verdict == Verdict.UNKNOWN) {
                Text("–", fontSize = 30.sp, fontWeight = FontWeight.Medium, color = AmoledTextPrimary)
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    AnimatedCounter(
                        target = malicious,
                        color = AmoledTextPrimary,
                        fontWeight = FontWeight.Medium,
                        fontSize = 30.sp
                    )
                    Text(
                        " / $total",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal,
                        color = AmoledTextSecondary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Text("detections", style = MaterialTheme.typography.labelSmall, color = AmoledTextSecondary)
            }
        }
    }
}

// ============================================================================
//  DETECTION OVERVIEW
// ============================================================================
@Composable
private fun DetectionBreakdownCard(
    stats: com.quantum_prof.vtscansuite.data.model.AnalysisStats,
    e: ExpressiveColors
) {
    SectionCard(
        title = "Detection overview",
        subtitle = "${stats.total} engines weighed in",
        icon = Icons.Default.Insights,
        accent = AppleBlue,
        iconContainerColor = TintBlue,
        help = Help.DETECTION
    ) {
        val total = stats.total
        StatBar("Malicious", stats.malicious, total, e.danger)
        StatBar("Suspicious", stats.suspicious, total, e.warning)
        StatBar("Harmless", stats.harmless, total, e.safe)
        StatBar("Undetected", stats.undetected, total, AmoledTextMuted)
        if (stats.typeUnsupported > 0 || stats.timeout > 0 || stats.failure > 0 || stats.confirmedTimeout > 0) {
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (stats.typeUnsupported > 0) MiniStat("Unsupported", stats.typeUnsupported)
                if (stats.timeout + stats.confirmedTimeout > 0) MiniStat("Timeout", stats.timeout + stats.confirmedTimeout)
                if (stats.failure > 0) MiniStat("Failure", stats.failure)
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: Int) {
    Surface(
        modifier = Modifier.frostedGlass(
            shape = VetoShapes.IconTile,
            fillBrush = FrostedGlassHighFillBrush,
            borderWidth = 0.65.dp
        ),
        shape = VetoShapes.IconTile,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("$value", fontWeight = FontWeight.Medium, style = MaterialTheme.typography.labelLarge, color = AmoledTextPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = AmoledTextSecondary)
        }
    }
}

// ============================================================================
//  THREAT CLASSIFICATION
// ============================================================================
@Composable
private fun ThreatClassificationCard(
    threat: com.quantum_prof.vtscansuite.data.model.PopularThreatClassification
) {
    SectionCard(
        title = "Threat classification",
        icon = Icons.Default.BugReport,
        accent = AppleRed,
        iconContainerColor = TintRed,
        help = Help.THREAT
    ) {
        threat.suggestedThreatLabel?.let { label ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedTintedGlass(TintRed, AppleRed, shape = VetoShapes.Input),
                shape = VetoShapes.Input,
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = AppleRed)
                    Column {
                        Text("Suggested label", style = MaterialTheme.typography.labelMedium, color = AppleRed.copy(alpha = 0.85f))
                        Text(
                            label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.Monospace,
                            color = AppleRed
                        )
                    }
                }
            }
        }
        if (threat.popularThreatCategory.isNotEmpty()) {
            Text("Categories", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            TagFlow(
                tags = threat.popularThreatCategory.map { "${it.value} (${it.count})" },
                container = TintRed,
                content = AppleRed
            )
        }
        if (threat.popularThreatName.isNotEmpty()) {
            Text("Family names", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            TagFlow(
                tags = threat.popularThreatName.map { "${it.value} (${it.count})" },
                container = AmoledSurfaceHigh,
                content = AmoledTextPrimary
            )
        }
    }
}

// ============================================================================
//  FILE IDENTITY
// ============================================================================
@Composable
private fun FileIdentityCard(attr: ReportAttributes) {
    SectionCard(
        title = "File identity",
        icon = Icons.Default.Description,
        accent = AppleBlue,
        iconContainerColor = TintBlue,
        help = Help.FILE_IDENTITY
    ) {
        attr.meaningfulName?.let { KeyValueRow("Name", it) }
        attr.typeDescription?.let { KeyValueRow("Type", it) }
        attr.typeExtension?.let { KeyValueRow("Extension", ".$it") }
        KeyValueRow("Size", formatFileSize(attr.size))
        attr.magic?.let { KeyValueRow("Magic", it) }

        if (attr.typeTags.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            TagFlow(attr.typeTags)
        }
        if (attr.tags.isNotEmpty()) {
            Text("Tags", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            TagFlow(
                attr.tags,
                container = TintBlue,
                content = AppleBlue
            )
        }
        if (attr.trid.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text("TrID analysis", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            attr.trid.take(5).forEach { trid ->
                StatBar(trid.fileType, trid.probability.toInt(), 100, AppleBlue)
            }
        }
        if (attr.names.size > 1) {
            Spacer(Modifier.height(2.dp))
            Text("Other known names (${attr.names.size})", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            attr.names.take(8).forEach { name ->
                Text(
                    "• $name",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = AmoledTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ============================================================================
//  URL, IP & DOMAIN DETAILS
// ============================================================================
@Composable
private fun UrlInfoCard(
    attr: ReportAttributes,
    detailed: Boolean,
    onIocClick: (PivotIoc) -> Unit = {}
) {
    SectionCard(
        title = "URL details",
        icon = Icons.Default.Link,
        accent = AppleBlue,
        iconContainerColor = TintBlue,
        help = Help.URL
    ) {
        attr.url?.let { CopyableField("URL", it) }
        attr.finalUrl?.takeIf { it != attr.url }?.let { CopyableField("Final URL", it) }
        attr.title?.let { KeyValueRow("Page title", it) }
        attr.lastHttpResponseCode?.let { KeyValueRow("HTTP status", "$it") }
        attr.lastHttpResponseContentLength?.let { KeyValueRow("Content length", formatFileSize(it)) }

        val categories = remember(attr.categories) { attr.categories.values.distinct() }
        if (categories.isNotEmpty()) {
            Text("Categories", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            TagFlow(
                tags = categories,
                container = AmoledSurfaceHigh,
                content = AmoledTextPrimary
            )
        }
        if (attr.threatNames.isNotEmpty()) {
            Text("Threat names", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            TagFlow(
                tags = attr.threatNames,
                container = TintRed,
                content = AppleRed
            )
        }
    }

    if (detailed && attr.redirectionChain.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        ExpandableCard(
            title = "Redirection chain",
            icon = Icons.AutoMirrored.Filled.AltRoute,
            accent = AppleBlue,
            iconContainerColor = TintBlue,
            badge = "${attr.redirectionChain.size}"
        ) {
            attr.redirectionChain.forEach { link ->
                PivotIocRow(
                    ioc = pivotIocFromTarget(link, fallbackVtType = "url"),
                    onClick = onIocClick
                )
            }
        }
    }
    if (detailed && attr.outgoingLinks.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        ExpandableCard(
            title = "Outgoing links",
            icon = Icons.Default.Language,
            accent = AppleBlue,
            iconContainerColor = TintBlue,
            badge = "${attr.outgoingLinks.size}"
        ) {
            attr.outgoingLinks.take(40).forEach { link ->
                PivotIocRow(
                    ioc = pivotIocFromTarget(link, fallbackVtType = "url"),
                    onClick = onIocClick
                )
            }
        }
    }
}

@Composable
private fun IpInfoCard(ip: String, attr: ReportAttributes) {
    SectionCard(
        title = "IP intelligence",
        icon = Icons.Default.Router,
        accent = AppleBlue,
        iconContainerColor = TintBlue,
        help = Help.IP_INFO
    ) {
        CopyableField("IP address", ip)
        attr.network?.takeIf { it.isNotBlank() }?.let { CopyableField("Network (CIDR)", it) }
        val asnText = when {
            attr.asn != null && !attr.asOwner.isNullOrBlank() -> "AS${attr.asn} · ${attr.asOwner}"
            attr.asn != null -> "AS${attr.asn}"
            !attr.asOwner.isNullOrBlank() -> attr.asOwner
            else -> null
        }
        asnText?.let { KeyValueRow("ASN / Owner", it) }

        val location = listOfNotNull(
            attr.country?.takeIf { it.isNotBlank() },
            attr.continent?.takeIf { it.isNotBlank() }
        ).joinToString(" / ")
        if (location.isNotBlank()) {
            KeyValueRow("Location", location)
        }
        attr.regionalInternetRegistry?.takeIf { it.isNotBlank() }?.let {
            KeyValueRow("Registry (RIR)", it)
        }
        attr.jarm?.takeIf { it.isNotBlank() }?.let { CopyableField("JARM fingerprint", it) }

        val categories = remember(attr.categories) { attr.categories.values.distinct() }
        if (categories.isNotEmpty()) {
            Text("Categories", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            TagFlow(
                tags = categories,
                container = AmoledSurfaceHigh,
                content = AmoledTextPrimary
            )
        }
        if (attr.tags.isNotEmpty()) {
            Text("Tags", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            TagFlow(
                tags = attr.tags,
                container = TintBlue,
                content = AppleBlue
            )
        }
    }
}

@Composable
private fun DomainInfoCard(
    domain: String,
    attr: ReportAttributes,
    detailed: Boolean,
    onIocClick: (PivotIoc) -> Unit
) {
    SectionCard(
        title = "Domain intelligence",
        icon = Icons.Default.Public,
        accent = AppleBlue,
        iconContainerColor = TintBlue,
        help = Help.DOMAIN_INFO
    ) {
        CopyableField("Domain", domain)
        attr.registrar?.takeIf { it.isNotBlank() }?.let { KeyValueRow("Registrar", it) }
        attr.creationDate?.let { KeyValueRow("Created", formatEpochSeconds(it)) }
        attr.lastUpdateDate?.let { KeyValueRow("Last updated", formatEpochSeconds(it)) }
        attr.expirationDate?.let { KeyValueRow("Expires", formatEpochSeconds(it)) }
        attr.jarm?.takeIf { it.isNotBlank() }?.let { CopyableField("JARM fingerprint", it) }

        val popularityList = remember(attr.popularityRanks) {
            attr.popularityRanks?.entries?.mapNotNull { (vendor, el) ->
                val rank = (el as? JsonObject)?.get("rank")?.asDisplayString()
                if (rank != null) "$vendor #$rank" else null
            }.orEmpty()
        }
        if (popularityList.isNotEmpty()) {
            KeyValueRow("Popularity", popularityList.joinToString(" · "))
        }

        val categories = remember(attr.categories) { attr.categories.values.distinct() }
        if (categories.isNotEmpty()) {
            Text("Categories", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            TagFlow(
                tags = categories,
                container = AmoledSurfaceHigh,
                content = AmoledTextPrimary
            )
        }
        if (attr.tags.isNotEmpty()) {
            Text("Tags", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            TagFlow(
                tags = attr.tags,
                container = TintBlue,
                content = AppleBlue
            )
        }
    }

    if (detailed && attr.lastDnsRecords.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        DnsRecordsCard(
            records = attr.lastDnsRecords,
            recordedAt = attr.lastDnsRecordsDate,
            onIocClick = onIocClick
        )
    }
}

@Composable
private fun DnsRecordsCard(
    records: List<DnsRecord>,
    recordedAt: Long?,
    onIocClick: (PivotIoc) -> Unit
) {
    SectionCard(
        title = "DNS records",
        subtitle = recordedAt?.let { "${records.size} records · ${formatEpochSeconds(it)}" } ?: "${records.size} records",
        icon = Icons.Default.Dns,
        accent = AppleBlue,
        iconContainerColor = TintBlue,
        help = Help.DNS
    ) {
        records.take(40).forEach { rec ->
            val targetValue = rec.value.trim().trimEnd('.')
            val classified = ScanTargetClassifier.detectExternalTarget(targetValue)
            val meta = buildString {
                append(rec.type.ifBlank { "DNS" })
                rec.priority?.let { append(" · prio $it") }
                rec.ttl?.let { append(" · TTL ${it}s") }
            }
            if (classified != null && (classified.type == ScanTargetType.IP || classified.type == ScanTargetType.DOMAIN)) {
                PivotIocRow(
                    ioc = PivotIoc(
                        target = classified.normalized,
                        vtType = if (classified.type == ScanTargetType.IP) "ip_address" else "domain",
                        displayType = meta
                    ),
                    onClick = onIocClick
                )
            } else {
                KeyValueRow(rec.type.ifBlank { "Record" }, rec.value)
            }
        }
        if (records.size > 40) {
            KeyValueRow("", "+${records.size - 40} more records")
        }
    }
}

@Composable
private fun WhoisCard(whois: String, whoisDate: Long?) {
    SectionCard(
        title = "WHOIS record",
        subtitle = whoisDate?.let { "Retrieved ${formatEpochSeconds(it)}" },
        icon = Icons.Default.Public,
        accent = ApplePurple,
        iconContainerColor = TintPurple,
        help = Help.WHOIS
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(
                    shape = VetoShapes.Input,
                    fillBrush = FrostedGlassHighFillBrush,
                    borderWidth = 0.65.dp
                ),
            shape = VetoShapes.Input,
            color = Color.Transparent
        ) {
            Text(
                text = whois.trim().take(4000),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = AmoledTextPrimary,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

// ============================================================================
//  HASHES
// ============================================================================
@Composable
private fun HashesCard(attr: ReportAttributes, fallbackSha256: String) {
    SectionCard(
        title = "Hashes & signatures",
        subtitle = "Tap any value to copy",
        icon = Icons.Default.Fingerprint,
        accent = AppleBlue,
        iconContainerColor = TintBlue,
        help = Help.HASHES
    ) {
        CopyableField("SHA-256", attr.sha256 ?: fallbackSha256)
        attr.sha1?.let { CopyableField("SHA-1", it) }
        attr.md5?.let { CopyableField("MD5", it) }
        attr.ssdeep?.let { CopyableField("SSDEEP", it) }
        attr.tlsh?.let { CopyableField("TLSH", it) }
        attr.vhash?.let { CopyableField("VHASH", it) }
        attr.authentihash?.let { CopyableField("Authentihash", it) }
        attr.permhash?.let { CopyableField("Permhash", it) }
    }
}

// ============================================================================
//  HISTORY & COMMUNITY
// ============================================================================
@Composable
private fun HistoryReputationCard(attr: ReportAttributes, e: ExpressiveColors) {
    SectionCard(
        title = "History & community",
        icon = Icons.Default.CalendarMonth,
        accent = ApplePurple,
        iconContainerColor = TintPurple,
        help = Help.HISTORY
    ) {
        attr.firstSubmissionDate?.let { KeyValueRow("First seen", formatEpochSeconds(it)) }
        attr.lastSubmissionDate?.let { KeyValueRow("Last submitted", formatEpochSeconds(it)) }
        attr.lastAnalysisDate?.let { KeyValueRow("Last analysis", formatEpochSeconds(it)) }
        attr.creationDate?.let { KeyValueRow("Creation date", formatEpochSeconds(it)) }
        attr.timesSubmitted?.let { KeyValueRow("Times submitted", "$it×") }
        attr.uniqueSources?.let { KeyValueRow("Unique sources", "$it") }
        attr.reputation?.let {
            val repColor = if (it < 0) e.danger else if (it > 0) e.safe else AmoledTextPrimary
            KeyValueRow("Reputation", "$it", repColor)
        }

        attr.totalVotes?.let { votes ->
            Spacer(Modifier.height(4.dp))
            Text("Community votes", style = MaterialTheme.typography.labelMedium, color = AmoledTextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VoteChip(Icons.Default.ThumbUp, votes.harmless, "Harmless", e.safe, e.safeContainer, e.onSafeContainer)
                VoteChip(Icons.Default.ThumbDown, votes.malicious, "Malicious", e.danger, e.dangerContainer, e.onDangerContainer)
            }
        }
    }
}

@Composable
private fun VoteChip(icon: ImageVector, count: Int, label: String, accent: Color, container: Color, onContainer: Color) {
    Surface(
        modifier = Modifier.frostedTintedGlass(container, accent, shape = VetoShapes.Input),
        shape = VetoShapes.Input,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text("$count", fontWeight = FontWeight.Medium, color = onContainer)
            Text(label, style = MaterialTheme.typography.labelMedium, color = onContainer.copy(alpha = 0.85f))
        }
    }
}

// ============================================================================
//  ANDROID / APK SUB-PAGE CONTENT
// ============================================================================
private val HANDLED_ANDROGUARD_KEYS = setOf(
    "Package", "main_activity", "internal_version", "MinSdkVersion", "TargetSdkVersion",
    "Activities", "Services", "Receivers", "Providers", "Libraries",
    "Permissions", "RiskIndicator", "certificate"
)

private enum class AndroidGroupKey {
    RISK, PERMISSIONS, ACTIVITIES, SERVICES, RECEIVERS, PROVIDERS, LIBRARIES, CERTIFICATE, EXTRA
}

@Composable
private fun AndroidCard(ag: AndroguardInfo, rawAndroguard: JsonObject? = null) {
    val permissionKeys = remember(ag) { ag.permissions?.keys?.sorted() ?: emptyList() }
    val sensitiveCount = remember(ag, permissionKeys) {
        permissionKeys.count { perm -> isSensitiveAndroidPermission(perm, ag.permissions?.get(perm)) }
    }
    val extraAndroguard = remember(rawAndroguard) {
        rawAndroguard?.filterKeys { it !in HANDLED_ANDROGUARD_KEYS }
            ?.takeIf { it.isNotEmpty() }
            ?.let(::JsonObject)
    }

    SectionCard(
        title = "Android app analysis",
        subtitle = "Androguard",
        icon = Icons.Default.Android,
        accent = AppleGreen,
        iconContainerColor = TintGreen,
        help = Help.ANDROID
    ) {
        ag.packageName?.let { KeyValueRow("Package", it) }
        ag.mainActivity?.let { KeyValueRow("Main activity", it) }
        ag.internalVersionCode.asDisplayString()?.let { KeyValueRow("Version code", it) }
        ag.minSdkVersion.asDisplayString()?.let { KeyValueRow("Min SDK", it) }
        ag.targetSdkVersion.asDisplayString()?.let { KeyValueRow("Target SDK", it) }
    }

    val sections = remember(ag, permissionKeys, sensitiveCount, extraAndroguard) {
        buildList {
            ag.riskIndicator?.takeIf { it.isNotEmpty() }?.let { risk ->
                add(AndroidGroupKey.RISK to "${risk.size}")
            }
            if (permissionKeys.isNotEmpty()) {
                val badgeText = if (sensitiveCount > 0) {
                    "$sensitiveCount sensitive / ${permissionKeys.size}"
                } else {
                    "${permissionKeys.size}"
                }
                add(AndroidGroupKey.PERMISSIONS to badgeText)
            }
            if (ag.activities.isNotEmpty()) add(AndroidGroupKey.ACTIVITIES to "${ag.activities.size}")
            if (ag.services.isNotEmpty()) add(AndroidGroupKey.SERVICES to "${ag.services.size}")
            if (ag.receivers.isNotEmpty()) add(AndroidGroupKey.RECEIVERS to "${ag.receivers.size}")
            if (ag.providers.isNotEmpty()) add(AndroidGroupKey.PROVIDERS to "${ag.providers.size}")
            if (ag.libraries.isNotEmpty()) add(AndroidGroupKey.LIBRARIES to "${ag.libraries.size}")
            ag.certificate?.let { add(AndroidGroupKey.CERTIFICATE to "${it.size}") }
            extraAndroguard?.let { add(AndroidGroupKey.EXTRA to "${it.size}") }
        }
    }

    if (sections.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        var expandedKey by remember { mutableStateOf<AndroidGroupKey?>(null) }

        GroupedListCard {
            sections.forEachIndexed { idx, (key, countText) ->
                val isExpanded = expandedKey == key
                val rotation by animateFloatAsState(if (isExpanded) 180f else 0f, label = "agChevron")
                val (label, icon, accent, tileBg) = when (key) {
                    AndroidGroupKey.RISK -> Quadruple("Android risk indicators", Icons.Default.Warning, AppleRed, TintRed)
                    AndroidGroupKey.PERMISSIONS -> Quadruple("Permission analysis", Icons.Default.Key, AppleOrange, TintOrange)
                    AndroidGroupKey.ACTIVITIES -> Quadruple("Activities", Icons.Default.Apps, AppleBlue, TintBlue)
                    AndroidGroupKey.SERVICES -> Quadruple("Services", Icons.Default.Science, AppleBlue, TintBlue)
                    AndroidGroupKey.RECEIVERS -> Quadruple("Receivers", Icons.Default.Policy, AppleBlue, TintBlue)
                    AndroidGroupKey.PROVIDERS -> Quadruple("Providers", Icons.AutoMirrored.Filled.Article, AppleBlue, TintBlue)
                    AndroidGroupKey.LIBRARIES -> Quadruple("Libraries", Icons.Default.Code, AppleBlue, TintBlue)
                    AndroidGroupKey.CERTIFICATE -> Quadruple("Certificate", Icons.Default.Verified, ApplePurple, TintPurple)
                    AndroidGroupKey.EXTRA -> Quadruple("More Androguard details", Icons.Default.DataObject, AmoledTextSecondary, AmoledSurfaceHigh)
                }

                GroupedListRow(
                    title = label,
                    icon = icon,
                    accent = accent,
                    iconContainerColor = tileBg,
                    trailingText = countText,
                    trailingChevron = Icons.Default.KeyboardArrowDown,
                    chevronRotation = rotation,
                    onClick = { expandedKey = if (isExpanded) null else key }
                )

                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 14.dp, top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (key) {
                            AndroidGroupKey.RISK -> ag.riskIndicator?.let { JsonDetailList(it) }
                            AndroidGroupKey.PERMISSIONS -> {
                                if (LocalShowHelp.current) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        HelpIcon(Help.PERMISSIONS)
                                    }
                                }
                                permissionKeys.forEach { perm ->
                                    PermissionRow(perm, ag.permissions?.get(perm))
                                }
                            }
                            AndroidGroupKey.ACTIVITIES -> ag.activities.forEach { ComponentLine(it) }
                            AndroidGroupKey.SERVICES -> ag.services.forEach { ComponentLine(it) }
                            AndroidGroupKey.RECEIVERS -> ag.receivers.forEach { ComponentLine(it) }
                            AndroidGroupKey.PROVIDERS -> ag.providers.forEach { ComponentLine(it) }
                            AndroidGroupKey.LIBRARIES -> ag.libraries.forEach { ComponentLine(it) }
                            AndroidGroupKey.CERTIFICATE -> ag.certificate?.let { ApkCertificateUiSection(it) }
                            AndroidGroupKey.EXTRA -> extraAndroguard?.let { JsonDetailList(it) }
                        }
                    }
                }

                if (idx < sections.lastIndex) {
                    GroupedListDivider()
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun ComponentLine(item: String) {
    Text(
        "• $item",
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace,
        color = AmoledTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

private fun isSensitiveAndroidPermission(perm: String, meta: JsonElement?): Boolean {
    val obj = meta as? JsonObject
    val permType = obj?.get("permission_type")?.asDisplayString() ?: ""
    val status = obj?.get("status")?.asDisplayString() ?: ""
    if (permType.contains("dangerous", true) || status.contains("dangerous", true)) {
        return true
    }
    return perm.contains("SMS", true) || perm.contains("CALL", true) ||
        perm.contains("LOCATION", true) || perm.contains("CONTACTS", true) ||
        perm.contains("CAMERA", true) || perm.contains("RECORD_AUDIO", true) ||
        perm.contains("READ_PHONE", true) || perm.contains("STORAGE", true) ||
        perm.contains("INSTALL_PACKAGES", true) || perm.contains("SYSTEM_ALERT_WINDOW", true) ||
        perm.contains("ACCESSIBILITY", true) || perm.contains("QUERY_ALL_PACKAGES", true) ||
        perm.contains("BOOT_COMPLETED", true) || perm.contains("PACKAGE_USAGE_STATS", true)
}

@Composable
private fun PermissionRow(perm: String, meta: JsonElement? = null) {
    val short = perm.substringAfterLast('.')
    val metaObj = meta as? JsonObject
    val permType = metaObj?.get("permission_type")?.asDisplayString()?.takeIf { it.isNotBlank() }
    val shortDesc = metaObj?.get("short_description")?.asDisplayString()?.takeIf { it.isNotBlank() }
    val dangerous = isSensitiveAndroidPermission(perm, meta)
    val accent = if (dangerous) AppleRed else AmoledTextSecondary
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            if (dangerous) Icons.Default.Warning else Icons.Default.Lock,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Column {
            val titleText = if (permType != null) "$short ($permType)" else short
            Text(titleText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = AmoledTextPrimary)
            Text(perm, style = MaterialTheme.typography.labelSmall, color = AmoledTextSecondary, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
            shortDesc?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = AmoledTextSecondary)
            }
        }
    }
}

// ============================================================================
//  APK CERTIFICATE UI FORMATTING
// ============================================================================
@Composable
private fun ApkCertificateUiSection(cert: JsonObject) {
    val subject = extractUiCertDn(findUiCertField(cert, "Subject", "subject", "SubjectDN", "subject_dn"))
    val issuer = extractUiCertDn(findUiCertField(cert, "Issuer", "issuer", "IssuerDN", "issuer_dn"))
    val validityObj = findUiCertField(cert, "validity", "Validity") as? JsonObject
    val validFrom = (findUiCertField(cert, "validfrom", "valid_from", "not_before", "validFrom")
        ?: validityObj?.let { findUiCertField(it, "not_before", "valid_from", "from") })
        ?.asDisplayString()?.takeIf { it.isNotBlank() }
    val validTo = (findUiCertField(cert, "validto", "valid_to", "not_after", "validTo")
        ?: validityObj?.let { findUiCertField(it, "not_after", "valid_to", "to") })
        ?.asDisplayString()?.takeIf { it.isNotBlank() }
    val thumbprint = findUiCertField(cert, "thumbprint", "thumbprint_sha1", "sha1_thumbprint", "sha1", "fingerprint")
        ?.asDisplayString()?.takeIf { it.isNotBlank() }
    val serial = findUiCertField(cert, "serialnumber", "serial_number", "serial")
        ?.asDisplayString()?.takeIf { it.isNotBlank() }

    subject?.let { KeyValueRow("Subject", it) }
    issuer?.let { KeyValueRow("Issuer", it) }
    validFrom?.let { KeyValueRow("Valid from", it) }
    validTo?.let { KeyValueRow("Valid to", it) }
    thumbprint?.let { CopyableField("SHA-1 thumbprint", it) }
    serial?.let { KeyValueRow("Serial number", it) }

    val handled = setOf(
        "subject", "subjectdn", "issuer", "issuerdn", "validity",
        "validfrom", "notbefore", "validto", "notafter",
        "thumbprint", "thumbprintsha1", "sha1thumbprint", "sha1", "fingerprint",
        "serialnumber", "serial"
    )
    val remaining = cert.filterKeys { normalizeUiKey(it) !in handled }
        .filterValues { !isJsonElementEmpty(it) }
    if (remaining.isNotEmpty()) {
        JsonDetailList(JsonObject(remaining))
    }
}

private fun normalizeUiKey(key: String): String =
    key.lowercase(Locale.US).replace("_", "").replace("-", "").replace(" ", "")

private fun findUiCertField(obj: JsonObject, vararg candidates: String): JsonElement? {
    for (c in candidates) obj[c]?.let { return it }
    val norm = candidates.map(::normalizeUiKey).toSet()
    return obj.entries.firstOrNull { (k, _) -> normalizeUiKey(k) in norm }?.value
}

private fun extractUiCertDn(el: JsonElement?): String? {
    if (el == null || el is JsonNull) return null
    if (el is JsonPrimitive) return el.content.trim().takeIf { it.isNotBlank() }
    if (el is JsonObject) {
        val direct = findUiCertField(el, "DN", "dn", "distinguished_name", "name")
            ?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() }
        if (direct != null) return direct
        val parts = el.entries.mapNotNull { (k, v) ->
            val txt = v.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            "$k=$txt"
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }
    return null
}

// ============================================================================
//  SANDBOX
// ============================================================================
private data class VerdictBadgeStyle(
    val label: String,
    val accent: Color,
    val container: Color,
    val icon: ImageVector
)

private fun sandboxVerdictBadgeStyle(rawCategory: String?): VerdictBadgeStyle {
    val clean = rawCategory?.trim()?.lowercase(Locale.US).orEmpty()
    return when {
        clean.contains("malicious") -> VerdictBadgeStyle("Malicious", AppleRed, TintRed, Icons.Default.GppBad)
        clean.contains("suspicious") -> VerdictBadgeStyle("Suspicious", AppleOrange, TintOrange, Icons.Default.GppMaybe)
        clean == "clean" || clean == "harmless" || clean == "undetected" ->
            VerdictBadgeStyle("Clean", AppleGreen, TintGreen, Icons.Default.GppGood)
        clean.isBlank() -> VerdictBadgeStyle("Unknown", AmoledTextSecondary, AmoledSurfaceHigh, Icons.Default.Shield)
        else -> VerdictBadgeStyle(
            rawCategory!!.trim().replaceFirstChar { it.uppercase() },
            AmoledTextSecondary,
            AmoledSurfaceHigh,
            Icons.Default.Shield
        )
    }
}

@Composable
private fun SandboxCard(attr: ReportAttributes) {
    SectionCard(
        title = "Sandbox verdicts",
        icon = Icons.Default.Science,
        accent = ApplePurple,
        iconContainerColor = TintPurple,
        help = Help.SANDBOX
    ) {
        attr.sandboxVerdicts.forEach { (key, v) ->
            val badge = sandboxVerdictBadgeStyle(v.category)
            val cardModifier = when (badge.accent) {
                AppleRed -> Modifier.fillMaxWidth().frostedTintedGlass(TintRed, AppleRed, shape = VetoShapes.Input)
                AppleOrange -> Modifier.fillMaxWidth().frostedTintedGlass(TintOrange, AppleOrange, shape = VetoShapes.Input)
                AppleGreen -> Modifier.fillMaxWidth().frostedTintedGlass(TintGreen, AppleGreen, shape = VetoShapes.Input)
                else -> Modifier.fillMaxWidth().frostedGlass(shape = VetoShapes.Input, fillBrush = FrostedGlassHighFillBrush)
            }
            Surface(
                modifier = cardModifier,
                shape = VetoShapes.Input,
                color = Color.Transparent
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            badge.icon,
                            contentDescription = null,
                            tint = badge.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            v.sandboxName?.takeIf { it.isNotBlank() } ?: key,
                            fontWeight = FontWeight.Medium,
                            color = AmoledTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Pill(
                            text = badge.label,
                            container = badge.container,
                            content = badge.accent,
                            icon = badge.icon
                        )
                    }
                    if (v.malwareNames.isNotEmpty()) {
                        Text(
                            v.malwareNames.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = AmoledTextPrimary
                        )
                    }
                    if (v.malwareClassification.isNotEmpty()) {
                        Text(
                            "Classification: ${v.malwareClassification.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmoledTextSecondary
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
//  BEHAVIOR, NETWORK & RELATIONS
// ============================================================================
private val NETWORK_BEHAVIOR_KEYS = setOf(
    "dns_lookups", "http_conversations", "ip_traffic",
    "tls", "ja3_digests", "memory_pattern_urls", "memory_pattern_domains"
)

private val NETWORK_RELATION_KEYS = setOf(
    "contacted_domains", "contacted_ips", "contacted_urls"
)

private val HIDDEN_BEHAVIOR_UI_KEYS = setOf(
    "refs", "ref", "signaturematches", "#signaturematches"
)

private fun isHiddenBehaviorUiKey(key: String): Boolean {
    val norm = normalizeUiKey(key)
    return norm in HIDDEN_BEHAVIOR_UI_KEYS || norm.contains("signaturematch")
}

private fun formatFriendlyBehaviorValue(raw: String): String {
    val trimmed = raw.trim()
    val upper = trimmed.uppercase(Locale.US)
    if (upper.startsWith("IMPACT_SEVERITY_") || upper.startsWith("SEVERITY_")) {
        val level = upper
            .removePrefix("IMPACT_SEVERITY_")
            .removePrefix("SEVERITY_")
        return when (level) {
            "INFORMATIONAL", "INFO" -> "Info"
            "LOW" -> "Low"
            "MEDIUM", "MODERATE" -> "Medium"
            "HIGH" -> "High"
            "CRITICAL" -> "Critical"
            else -> level.lowercase(Locale.US).replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
    }
    return trimmed
}

private data class UiMitreTechnique(
    val id: String,
    val description: String,
    val severityLabel: String,
    val severityAccent: Color,
    val severityContainer: Color,
    val details: List<Pair<String, String>>
)

private fun mitreSeverityColors(severityLabel: String): Pair<Color, Color> = when (severityLabel.lowercase(Locale.US)) {
    "critical", "high" -> AppleRed to TintRed
    "medium" -> AppleOrange to TintOrange
    "low" -> AppleGreen to TintGreen
    else -> AppleBlue to TintBlue
}

private fun extractUiMitreTechniques(el: JsonElement?): List<UiMitreTechnique> {
    if (el == null) return emptyList()
    val out = mutableListOf<UiMitreTechnique>()
    collectUiMitreTechniques(el, tactic = null, out = out)
    return out
}

private fun collectUiMitreTechniques(
    el: JsonElement,
    tactic: String?,
    out: MutableList<UiMitreTechnique>
) {
    when (el) {
        is JsonArray -> el.forEach { collectUiMitreTechniques(it, tactic, out) }
        is JsonObject -> {
            val id = listOf("id", "technique_id", "attack_id")
                .firstNotNullOfOrNull { k -> el[k]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } }
            val name = listOf("name", "technique_name")
                .firstNotNullOfOrNull { k -> el[k]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } }
            val sigDesc = listOf("signature_description", "description")
                .firstNotNullOfOrNull { k -> el[k]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } }
            val rawSeverity = el["severity"]?.asDisplayString()?.let(::formatFriendlyBehaviorValue)
            val objTactic = el["tactic"]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } ?: tactic

            val nestedSignatures = el["signatures"] as? JsonArray
            if (id != null && nestedSignatures != null && nestedSignatures.isNotEmpty()) {
                nestedSignatures.forEach { sigEl ->
                    val sigObj = sigEl as? JsonObject ?: return@forEach
                    val sDesc = listOf("signature_description", "description", "name")
                        .firstNotNullOfOrNull { k -> sigObj[k]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } }
                        ?: sigDesc ?: name ?: id
                    val sSeverity = sigObj["severity"]?.asDisplayString()
                        ?.let(::formatFriendlyBehaviorValue)
                        ?: rawSeverity
                        ?: "Info"
                    val (accent, container) = mitreSeverityColors(sSeverity)
                    val extra = buildExtraMitreDetails(sigObj, id, name, sDesc, objTactic)
                    out += UiMitreTechnique(
                        id = id,
                        description = sDesc,
                        severityLabel = sSeverity,
                        severityAccent = accent,
                        severityContainer = container,
                        details = extra
                    )
                }
                return
            }

            if (id != null && id.startsWith("T", ignoreCase = true) && id.drop(1).firstOrNull()?.isDigit() == true) {
                val desc = sigDesc ?: name ?: id
                val sev = rawSeverity ?: "Info"
                val (accent, container) = mitreSeverityColors(sev)
                val extra = buildExtraMitreDetails(el, id, name, desc, objTactic)
                out += UiMitreTechnique(
                    id = id,
                    description = desc,
                    severityLabel = sev,
                    severityAccent = accent,
                    severityContainer = container,
                    details = extra
                )
                return
            }

            val nestedTechniques = el["techniques"] as? JsonArray
            if (nestedTechniques != null) {
                collectUiMitreTechniques(nestedTechniques, name ?: tactic, out)
                return
            }
            val nestedTactics = el["tactics"] as? JsonArray
            if (nestedTactics != null) {
                collectUiMitreTechniques(nestedTactics, tactic, out)
                return
            }

            if (id != null) {
                val desc = sigDesc ?: name ?: id
                val sev = rawSeverity ?: "Info"
                val (accent, container) = mitreSeverityColors(sev)
                val extra = buildExtraMitreDetails(el, id, name, desc, objTactic)
                out += UiMitreTechnique(
                    id = id,
                    description = desc,
                    severityLabel = sev,
                    severityAccent = accent,
                    severityContainer = container,
                    details = extra
                )
            } else {
                el.entries.forEach { (k, v) ->
                    if (!isHiddenBehaviorUiKey(k)) {
                        collectUiMitreTechniques(v, tactic, out)
                    }
                }
            }
        }
        is JsonPrimitive -> Unit
    }
}

private fun buildExtraMitreDetails(
    obj: JsonObject,
    id: String,
    techniqueName: String?,
    description: String,
    tactic: String?
): List<Pair<String, String>> = buildList {
    add("Technique ID" to id)
    if (!tactic.isNullOrBlank()) add("Tactic" to tactic)
    if (!techniqueName.isNullOrBlank() && techniqueName != description) {
        add("Technique" to techniqueName)
    }
    val handled = setOf(
        "id", "technique_id", "attack_id",
        "name", "technique_name",
        "signature_description", "description",
        "severity", "tactic", "signatures"
    )
    obj.entries.forEach { (k, v) ->
        if (k in handled || isHiddenBehaviorUiKey(k) || isJsonElementEmpty(v)) return@forEach
        val valueStr = (v as? JsonPrimitive)?.content?.let(::formatFriendlyBehaviorValue)
            ?: v.asDisplayString()?.let(::formatFriendlyBehaviorValue)
        if (!valueStr.isNullOrBlank()) {
            add(prettifyKey(k) to valueStr)
        }
    }
}

private fun sanitizeUiBehaviorElement(el: JsonElement): JsonElement = when (el) {
    is JsonObject -> {
        val cleaned = linkedMapOf<String, JsonElement>()
        el.entries.forEach { (k, v) ->
            if (isHiddenBehaviorUiKey(k)) return@forEach
            val sanitized = sanitizeUiBehaviorElement(v)
            if (!isJsonElementEmpty(sanitized)) {
                cleaned[k] = sanitized
            }
        }
        JsonObject(cleaned)
    }
    is JsonArray -> JsonArray(el.map(::sanitizeUiBehaviorElement).filterNot(::isJsonElementEmpty))
    is JsonPrimitive -> JsonPrimitive(formatFriendlyBehaviorValue(el.content))
}

private fun isJsonElementEmpty(el: JsonElement): Boolean = when (el) {
    is JsonNull -> true
    is JsonArray -> el.isEmpty()
    is JsonObject -> el.isEmpty()
    is JsonPrimitive -> el.content.isBlank()
}

private data class PivotIoc(
    val target: String,
    val vtType: String,
    val displayType: String,
    val maliciousCount: Int? = null,
    val subtitle: String? = null
)

private fun pivotIocFromTarget(raw: String, fallbackVtType: String = "url"): PivotIoc {
    val cleaned = raw.trim()
    val classified = ScanTargetClassifier.classify(cleaned)
    val vtType = when (classified?.type) {
        ScanTargetType.HASH -> "file"
        ScanTargetType.IP -> "ip_address"
        ScanTargetType.DOMAIN -> "domain"
        ScanTargetType.URL -> "url"
        null -> fallbackVtType
    }
    val label = when (vtType) {
        "ip_address" -> "IP Address"
        "domain" -> "Domain"
        "file" -> "File Hash"
        else -> "URL"
    }
    return PivotIoc(
        target = classified?.normalized ?: cleaned,
        vtType = vtType,
        displayType = label
    )
}

private fun relationItems(relElement: JsonElement): List<PivotIoc> {
    val obj = relElement as? JsonObject ?: return emptyList()
    val dataEl = obj["data"] ?: return emptyList()
    return when (dataEl) {
        is JsonArray -> dataEl.mapNotNull { relationObjectToPivot(it as? JsonObject) }
        is JsonObject -> listOfNotNull(relationObjectToPivot(dataEl))
        else -> emptyList()
    }
}

private fun relationObjectToPivot(itemObj: JsonObject?): PivotIoc? {
    if (itemObj == null) return null
    val id = itemObj["id"]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val rawType = itemObj["type"]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } ?: ""
    val attrs = itemObj["attributes"] as? JsonObject
    val url = attrs?.get("url")?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() }
    val name = attrs?.get("meaningful_name")?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() }
    val statsObj = attrs?.get("last_analysis_stats") as? JsonObject
    val malicious = (statsObj?.get("malicious") as? JsonPrimitive)?.content?.toIntOrNull()

    val scanTarget = url ?: id
    val vtType = rawType.ifBlank {
        when (ScanTargetClassifier.classify(scanTarget)?.type) {
            ScanTargetType.IP -> "ip_address"
            ScanTargetType.DOMAIN -> "domain"
            ScanTargetType.URL -> "url"
            ScanTargetType.HASH, null -> "file"
        }
    }
    val displayType = when (vtType.lowercase(Locale.US)) {
        "ip_address", "ip-address", "ip" -> "IP Address"
        "domain" -> "Domain"
        "url" -> "URL"
        "file" -> "File"
        else -> vtType
    }
    return PivotIoc(
        target = scanTarget,
        vtType = vtType,
        displayType = displayType,
        maliciousCount = malicious,
        subtitle = name?.takeIf { it != scanTarget }
    )
}

@Composable
private fun BehaviorAnalysisCard(
    behaviourSummary: JsonObject,
    sandboxVerdicts: Map<String, com.quantum_prof.vtscansuite.data.model.SandboxVerdict> = emptyMap(),
    initiallyExpanded: Boolean = false
) {
    val nonNetwork = remember(behaviourSummary) {
        JsonObject(
            behaviourSummary.filter { (k, v) ->
                k !in NETWORK_BEHAVIOR_KEYS && !isJsonElementEmpty(v)
            }
        )
    }
    if (nonNetwork.isEmpty()) return

    val summaryVerdicts = remember(nonNetwork, sandboxVerdicts) {
        val rawEl = nonNetwork["verdicts"]
        val fromSummary = when (rawEl) {
            is JsonArray -> rawEl.mapNotNull { (it as? JsonPrimitive)?.content?.takeIf { s -> s.isNotBlank() } }
            is JsonPrimitive -> listOfNotNull(rawEl.content.takeIf { it.isNotBlank() })
            else -> emptyList()
        }
        if (fromSummary.isNotEmpty()) {
            fromSummary.distinct()
        } else {
            sandboxVerdicts.values.mapNotNull { it.category?.takeIf { c -> c.isNotBlank() } }.distinct()
        }
    }

    val mitreTechniques = remember(nonNetwork) {
        extractUiMitreTechniques(nonNetwork["mitre_attack_techniques"])
    }

    val remainingBehavior = remember(nonNetwork) {
        val filtered = nonNetwork
            .filterKeys { key ->
                key != "verdicts" &&
                    key != "mitre_attack_techniques" &&
                    !isHiddenBehaviorUiKey(key)
            }
            .mapValues { (_, v) -> sanitizeUiBehaviorElement(v) }
            .filterValues { !isJsonElementEmpty(it) }
        JsonObject(filtered)
    }

    ExpandableCard(
        title = "Behavior analysis",
        icon = Icons.Default.BugReport,
        accent = AppleOrange,
        iconContainerColor = TintOrange,
        badge = "${nonNetwork.size}",
        initiallyExpanded = initiallyExpanded,
        help = Help.BEHAVIOR
    ) {
        // Verdict badge row (green = Clean, orange = Suspicious, red = Malicious)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Verdict",
                style = MaterialTheme.typography.bodyMedium,
                color = AmoledTextSecondary
            )
            if (summaryVerdicts.isEmpty()) {
                Pill(
                    text = "Not executed in sandbox",
                    container = AmoledSurfaceHigh,
                    content = AmoledTextSecondary,
                    icon = Icons.Default.Shield
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    summaryVerdicts.forEach { raw ->
                        val badge = sandboxVerdictBadgeStyle(raw)
                        Pill(
                            text = badge.label,
                            container = badge.container,
                            content = badge.accent,
                            icon = badge.icon
                        )
                    }
                }
            }
        }

        // MITRE ATT&CK Techniques: one compact expandable row each
        if (mitreTechniques.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            JsonGroupLabel("MITRE ATT&CK techniques (${mitreTechniques.size})")
            mitreTechniques.forEach { technique ->
                CompactMitreTechniqueRow(technique)
            }
        }

        if (remainingBehavior.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            JsonDetailList(remainingBehavior)
        }
    }
}

@Composable
private fun CompactMitreTechniqueRow(technique: UiMitreTechnique) {
    var expanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "mitreChevron")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(
                shape = VetoShapes.Input,
                fillBrush = FrostedGlassHighFillBrush,
                borderWidth = 0.65.dp
            )
            .clickable { expanded = !expanded }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = TintBlue
            ) {
                Text(
                    text = technique.id,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    color = AppleBlue,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
            Text(
                text = technique.description,
                style = MaterialTheme.typography.bodySmall,
                color = AmoledTextPrimary,
                maxLines = if (expanded) 4 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Pill(
                text = technique.severityLabel,
                container = technique.severityContainer,
                content = technique.severityAccent
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = AmoledChevron,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = rotation }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = technique.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextPrimary
                )
                technique.details.forEach { (label, value) ->
                    KeyValueRow(label, value)
                }
            }
        }
    }
}

@Composable
private fun NetworkAnalysisCard(
    behaviourSummary: JsonObject?,
    relationships: JsonObject?,
    initiallyExpanded: Boolean = false,
    onIocClick: (PivotIoc) -> Unit = {}
) {
    val netBehaviour = remember(behaviourSummary) {
        behaviourSummary
            ?.filter { (k, v) -> k in NETWORK_BEHAVIOR_KEYS && !isJsonElementEmpty(v) }
            ?.takeIf { it.isNotEmpty() }
            ?.let(::JsonObject)
    }
    val netRelations = remember(relationships) {
        relationships
            ?.filter { (k, v) -> k in NETWORK_RELATION_KEYS && relationItems(v).isNotEmpty() }
            ?.mapValues { (_, v) -> relationItems(v) }
            .orEmpty()
    }
    val totalGroups = (netBehaviour?.size ?: 0) + netRelations.size
    if (totalGroups == 0) return

    ExpandableCard(
        title = "Network analysis",
        icon = Icons.Default.Language,
        accent = AppleBlue,
        iconContainerColor = TintBlue,
        badge = "$totalGroups",
        initiallyExpanded = initiallyExpanded,
        help = Help.NETWORK
    ) {
        netRelations.forEach { (key, items) ->
            JsonGroupLabel("${prettifyKey(key)} (${items.size})")
            items.take(30).forEach { entry ->
                PivotIocRow(ioc = entry, onClick = onIocClick)
            }
            if (items.size > 30) {
                KeyValueRow("", "+${items.size - 30} more")
            }
        }
        netBehaviour?.let { JsonDetailList(it) }
    }
}

@Composable
private fun RelationsCard(
    relationships: JsonObject,
    initiallyExpanded: Boolean = false,
    onIocClick: (PivotIoc) -> Unit = {}
) {
    val nonEmpty = remember(relationships) {
        relationships.entries
            .mapNotNull { (k, v) ->
                val items = relationItems(v)
                if (items.isEmpty()) null else k to items
            }
    }
    if (nonEmpty.isEmpty()) return
    ExpandableCard(
        title = "Relations",
        icon = Icons.Default.Link,
        accent = ApplePurple,
        iconContainerColor = TintPurple,
        badge = "${nonEmpty.size}",
        initiallyExpanded = initiallyExpanded,
        help = Help.RELATIONS
    ) {
        nonEmpty.forEach { (key, items) ->
            JsonGroupLabel("${prettifyKey(key)} (${items.size})")
            items.take(30).forEach { entry ->
                PivotIocRow(ioc = entry, onClick = onIocClick)
            }
            if (items.size > 30) {
                KeyValueRow("", "+${items.size - 30} more")
            }
        }
    }
}

@Composable
private fun PivotIocRow(
    ioc: PivotIoc,
    onClick: (PivotIoc) -> Unit
) {
    val isFlagged = (ioc.maliciousCount ?: 0) > 0
    val rowModifier = if (isFlagged) {
        Modifier
            .fillMaxWidth()
            .frostedTintedGlass(TintRed, AppleRed, shape = VetoShapes.Input, borderWidth = 0.65.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Input, fillBrush = FrostedGlassHighFillBrush, borderWidth = 0.65.dp)
    }

    Surface(
        onClick = { onClick(ioc) },
        modifier = rowModifier,
        shape = VetoShapes.Input,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = ioc.target,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = AmoledTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(ioc.displayType, ioc.subtitle).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmoledTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isFlagged) {
                Pill(
                    text = "${ioc.maliciousCount} det",
                    container = TintRed,
                    content = AppleRed
                )
            }
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Inspect indicator",
                tint = if (isFlagged) AppleRed else AppleBlue,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun IocPivotDialog(
    ioc: PivotIoc,
    onDismiss: () -> Unit,
    onScan: (() -> Unit)?
) {
    val context = LocalContext.current
    val isFlagged = (ioc.maliciousCount ?: 0) > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AmoledSurface,
        titleContentColor = AmoledTextPrimary,
        textContentColor = AmoledTextSecondary,
        shape = VetoShapes.HeroCard,
        icon = {
            Icon(
                imageVector = if (isFlagged) Icons.Default.Warning else Icons.Default.Public,
                contentDescription = null,
                tint = if (isFlagged) AppleRed else AppleBlue
            )
        },
        title = {
            Text(
                text = ioc.displayType.ifBlank { "Connected indicator" },
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(shape = VetoShapes.Input, fillBrush = FrostedGlassHighFillBrush),
                    shape = VetoShapes.Input,
                    color = Color.Transparent
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = ioc.target,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = AmoledTextPrimary
                        )
                        ioc.subtitle?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmoledTextSecondary
                            )
                        }
                    }
                }
                if (isFlagged) {
                    Pill(
                        text = "${ioc.maliciousCount} engines flagged malicious",
                        container = TintRed,
                        content = AppleRed,
                        icon = Icons.Default.GppBad
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onScan != null) {
                        FlatButton(
                            text = "Scan in Sentinel",
                            icon = Icons.Default.Search,
                            onClick = onScan,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    FlatOutlinedButton(
                        text = "Copy indicator",
                        icon = Icons.Default.ContentCopy,
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("IOC", ioc.target))
                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlatOutlinedButton(
                        text = "Open on VirusTotal",
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        contentColor = AppleBlue,
                        borderColor = AppleBlue.copy(alpha = 0.45f),
                        onClick = {
                            val guiId = if (ioc.vtType.equals("url", ignoreCase = true)) {
                                ScanTargetClassifier.vtUrlId(ScanTargetClassifier.normalizeUrl(ioc.target))
                            } else {
                                ioc.target
                            }
                            val url = ScanTargetClassifier.vtGuiUrl(ioc.vtType, guiId)
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                            }
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AmoledTextSecondary)
            }
        }
    )
}

// ============================================================================
//  YARA
// ============================================================================
@Composable
private fun YaraCard(attr: ReportAttributes) {
    SectionCard(
        title = "Crowdsourced YARA",
        subtitle = "${attr.crowdsourcedYaraResults.size} rules matched",
        icon = Icons.Default.Security,
        accent = AppleOrange,
        iconContainerColor = TintOrange,
        help = Help.YARA
    ) {
        attr.crowdsourcedYaraResults.forEach { yara ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(
                        shape = VetoShapes.Input,
                        fillBrush = FrostedGlassHighFillBrush,
                        borderWidth = 0.65.dp
                    ),
                shape = VetoShapes.Input,
                color = Color.Transparent
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        yara.ruleName ?: "Rule",
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        color = AmoledTextPrimary
                    )
                    yara.description?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = AmoledTextSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        yara.rulesetName?.let { Pill(it, AmoledSurface, AmoledTextPrimary) }
                        yara.author?.let {
                            Text(
                                "by $it",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmoledTextSecondary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
//  ENGINES
// ============================================================================
@Composable
private fun EnginesHeader(
    total: Int,
    detections: Int,
    onlyDetections: Boolean,
    onToggle: (Boolean) -> Unit,
    showFilter: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
        SectionHeader(
            title = "Engine results",
            subtitle = "$total security vendors · $detections detections",
            icon = Icons.Default.Shield,
            accent = AppleBlue,
            iconContainerColor = TintBlue,
            help = Help.ENGINES
        )
        if (showFilter) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !onlyDetections,
                    onClick = { onToggle(false) },
                    label = { Text("All ($total)", fontWeight = FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = AmoledSurface,
                        labelColor = AmoledTextSecondary,
                        selectedContainerColor = AmoledTextPrimary,
                        selectedLabelColor = AmoledBlack
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = !onlyDetections,
                        borderColor = AmoledDivider,
                        selectedBorderColor = AmoledTextPrimary,
                        borderWidth = 0.5.dp
                    )
                )
                FilterChip(
                    selected = onlyDetections,
                    onClick = { onToggle(true) },
                    label = { Text("Detections ($detections)", fontWeight = FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = AmoledSurface,
                        labelColor = AmoledTextSecondary,
                        selectedContainerColor = AmoledTextPrimary,
                        selectedLabelColor = AmoledBlack
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = onlyDetections,
                        borderColor = AmoledDivider,
                        selectedBorderColor = AmoledTextPrimary,
                        borderWidth = 0.5.dp
                    )
                )
            }
        }
    }
}

@Composable
private fun EngineRow(engine: EngineResult, e: ExpressiveColors) {
    val isMalicious = engine.category == "malicious"
    val isSuspicious = engine.category == "suspicious"
    val (accent, _, icon) = when {
        isMalicious -> Triple(e.danger, TintRed, Icons.Default.GppBad)
        isSuspicious -> Triple(e.warning, TintOrange, Icons.Default.GppMaybe)
        engine.category == "harmless" || engine.category == "undetected" -> Triple(e.safe, AmoledSurface, Icons.Default.CheckCircle)
        else -> Triple(AmoledTextSecondary, AmoledSurface, Icons.Default.Shield)
    }
    val rowModifier = when {
        isMalicious -> Modifier.fillMaxWidth().frostedTintedGlass(TintRed, e.danger, shape = VetoShapes.Input)
        isSuspicious -> Modifier.fillMaxWidth().frostedTintedGlass(TintOrange, e.warning, shape = VetoShapes.Input)
        else -> Modifier.fillMaxWidth().frostedGlass(shape = VetoShapes.Input, borderWidth = 0.7.dp)
    }

    Surface(
        modifier = rowModifier,
        shape = VetoShapes.Input,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    engine.engineName,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AmoledTextPrimary
                )
                Text(
                    engine.result ?: when (engine.category) {
                        "type-unsupported" -> "File type not supported"
                        "timeout" -> "Timed out"
                        "failure" -> "Analysis failed"
                        else -> "No threat detected"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isMalicious || isSuspicious) accent else AmoledTextSecondary,
                    fontFamily = if (engine.result != null) FontFamily.Monospace else FontFamily.Default
                )
            }
            engine.engineVersion?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = AmoledTextSecondary)
            }
        }
    }
}

// ============================================================================
//  GENERIC JSON DETAIL LIST
// ============================================================================
private const val JSON_MAX_DEPTH = 4
private const val JSON_MAX_KEYS = 100
private const val JSON_MAX_ARRAY = 30

@Composable
private fun JsonDetailList(obj: JsonObject, depth: Int = 0) {
    Column(
        modifier = Modifier.padding(start = (depth * 12).dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        obj.entries.take(JSON_MAX_KEYS).forEach { (key, value) ->
            JsonNode(prettifyKey(key), value, depth)
        }
        if (obj.size > JSON_MAX_KEYS) {
            KeyValueRow("", "+${obj.size - JSON_MAX_KEYS} more fields")
        }
    }
}

@Composable
private fun JsonNode(label: String, value: JsonElement, depth: Int) {
    when (value) {
        is JsonPrimitive -> KeyValueRow(label, value.content.ifBlank { "—" })
        is JsonArray -> {
            val primitives = value.mapNotNull { (it as? JsonPrimitive)?.content }
            when {
                value.isEmpty() -> KeyValueRow(label, "—")
                primitives.size == value.size ->
                    KeyValueRow(label, primitives.take(12).joinToString(", ") + if (primitives.size > 12) " …" else "")
                depth < JSON_MAX_DEPTH -> {
                    JsonGroupLabel("$label (${value.size})")
                    Column(
                        modifier = Modifier.padding(start = ((depth + 1) * 12).dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        value.take(JSON_MAX_ARRAY).forEachIndexed { i, el ->
                            JsonNode("#${i + 1}", el, depth + 1)
                        }
                        if (value.size > JSON_MAX_ARRAY) KeyValueRow("", "+${value.size - JSON_MAX_ARRAY} more")
                    }
                }
                else -> KeyValueRow(label, "${value.size} entries")
            }
        }
        is JsonObject -> {
            if (value.isEmpty()) {
                KeyValueRow(label, "—")
            } else if (depth < JSON_MAX_DEPTH) {
                JsonGroupLabel(label)
                JsonDetailList(value, depth + 1)
            } else {
                KeyValueRow(label, "${value.size} fields")
            }
        }
    }
}

@Composable
private fun JsonGroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = AppleBlue,
        fontWeight = FontWeight.Medium
    )
}

private fun prettifyKey(key: String): String =
    key.replace('_', ' ').replaceFirstChar { it.uppercase() }

// ============================================================================
//  VIRUSTOTAL WEB REPORT & SHARE
// ============================================================================
private fun openVtReport(context: Context, report: FileReportResponse) {
    val type = report.data.type.ifBlank { if (report.data.attributes.url != null) "url" else "file" }
    val webUrl = ScanTargetClassifier.vtGuiUrl(type, report.data.id)
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, webUrl.toUri()))
    }
}

private fun shareReport(context: Context, report: FileReportResponse, verdict: Verdict) {
    val attr = report.data.attributes
    val stats = attr.lastAnalysisStats
    val vtType = report.data.type.lowercase(Locale.US)
    val verdictText = when (verdict) {
        Verdict.MALICIOUS -> "MALICIOUS"
        Verdict.SUSPICIOUS -> "SUSPICIOUS"
        Verdict.SAFE -> "NO DETECTIONS"
        Verdict.UNKNOWN -> "NO VERDICT"
    }
    val text = buildString {
        appendLine("Sentinel: Analysis report")
        appendLine("Verdict: $verdictText")
        appendLine("Detections: ${stats.malicious} malicious / ${stats.suspicious} suspicious of ${stats.total} engines")
        when {
            attr.url != null || vtType == "url" -> appendLine("URL: ${attr.url ?: report.data.id}")
            vtType == "ip_address" || vtType == "ip-address" -> appendLine("IP: ${report.data.id}")
            vtType == "domain" -> appendLine("Domain: ${report.data.id}")
            else -> {
                attr.meaningfulName?.let { appendLine("File: $it") }
                appendLine("SHA-256: ${attr.sha256 ?: report.data.id}")
            }
        }
        attr.popularThreatClassification?.suggestedThreatLabel?.let { appendLine("Label: $it") }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share report"))
}
