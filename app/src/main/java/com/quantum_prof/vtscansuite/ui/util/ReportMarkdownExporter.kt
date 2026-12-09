package com.quantum_prof.vtscansuite.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.scan.ScanTargetClassifier
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object ReportMarkdownExporter {

    private val STATIC_EXTRA_KEYS = listOf(
        "elf_info", "macho_info", "dot_net_guids", "packers",
        "detectiteasy", "capabilities_tags", "compiler_products", "overlay"
    )

    private val CODE_INSIGHTS_KEYS = listOf(
        "crowdsourced_ai_results", "code_insights", "code_insight"
    )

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
        "sigma_analysis_stats", "crowdsourced_ids_stats",
        "androguard", "signature_info", "pe_info", "exiftool", "bundle_info",
        "url", "final_url", "title", "categories",
        "last_http_response_code", "last_http_response_content_length",
        "redirection_chain", "outgoing_links", "threat_names",
        "asn", "as_owner", "country", "continent", "network", "regional_internet_registry",
        "registrar", "last_update_date", "expiration_date", "whois", "whois_date",
        "jarm", "last_dns_records", "last_dns_records_date",
        "last_https_certificate", "last_https_certificate_date", "popularity_ranks"
    ) + STATIC_EXTRA_KEYS + NETWORK_ATTR_KEYS + BEHAVIOR_EXTRA_KEYS + CODE_INSIGHTS_KEYS

    private val exportDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm z", Locale.US)

    private val KEY_PERMISSION_PRIORITY = listOf(
        "SYSTEM_ALERT_WINDOW",
        "BIND_ACCESSIBILITY_SERVICE",
        "REQUEST_INSTALL_PACKAGES",
        "READ_CONTACTS",
        "WRITE_CONTACTS",
        "READ_PHONE_STATE",
        "READ_PHONE_NUMBERS",
        "QUERY_ALL_PACKAGES",
        "RECORD_AUDIO",
        "CAMERA",
        "ACCESS_FINE_LOCATION",
        "ACCESS_COARSE_LOCATION",
        "ACCESS_BACKGROUND_LOCATION",
        "READ_SMS",
        "SEND_SMS",
        "RECEIVE_SMS",
        "CALL_PHONE",
        "READ_CALL_LOG",
        "MANAGE_EXTERNAL_STORAGE",
        "READ_EXTERNAL_STORAGE",
        "WRITE_EXTERNAL_STORAGE"
    )

    fun buildMarkdown(
        report: FileReportResponse,
        label: String,
        aiPrompt: String
    ): String {
        val attr = report.data.attributes
        val rawAttrs = report.data.attributesRaw
        val stats = attr.lastAnalysisStats
        val isUrl = report.data.type.equals("url", ignoreCase = true) || attr.url != null
        val isIp = report.data.type.equals("ip_address", ignoreCase = true) ||
            report.data.type.equals("ip-address", ignoreCase = true)
        val isDomain = report.data.type.equals("domain", ignoreCase = true)
        val displayLabel = label.ifBlank {
            attr.meaningfulName?.takeIf { it.isNotBlank() }
                ?: attr.url?.takeIf { it.isNotBlank() }
                ?: attr.androguard?.packageName?.takeIf { it.isNotBlank() }
                ?: report.data.id
        }
        val vtType = report.data.type.ifBlank { if (isUrl) "url" else "file" }
        val vtGuiUrl = ScanTargetClassifier.vtGuiUrl(vtType, report.data.id)
        val exportedAt = exportDateFormatter.format(Instant.now().atZone(ZoneId.systemDefault()))

        val unsupportedCount = stats.typeUnsupported
        val timeoutCount = stats.timeout + stats.confirmedTimeout
        val failureCount = stats.failure
        val analyzedTotal = stats.malicious + stats.suspicious + stats.harmless +
            stats.undetected + unsupportedCount + timeoutCount + failureCount

        val verdictLabel = when {
            stats.malicious > 0 -> "THREAT DETECTED (Malicious)"
            stats.suspicious > 0 -> "SUSPICIOUS"
            analyzedTotal > 0 -> "NO DETECTIONS (Clean)"
            else -> "NO VERDICT YET"
        }

        val itemTypeLabel = when {
            isUrl -> "URL"
            isIp -> "IP Address"
            isDomain -> "Domain"
            attr.androguard != null -> "Android APK / File"
            else -> report.data.type.ifBlank { "File" }
        }

        val sb = StringBuilder()

        val promptText = aiPrompt.trim().ifEmpty { PrefsRepository.DEFAULT_AI_REPORT_PROMPT }
        sb.appendLine(promptText)
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()

        sb.appendLine("# VirusTotal Scan Report")
        sb.appendLine()
        sb.appendLine("- **Item:** $displayLabel")
        sb.appendLine("- **Item Type:** $itemTypeLabel")
        sb.appendLine("- **Report ID:** `${report.data.id}`")
        sb.appendLine("- **VirusTotal Link:** $vtGuiUrl")
        sb.appendLine("- **Exported At:** $exportedAt")
        sb.appendLine()

        sb.appendLine("## Overall Verdict & Detection Breakdown")
        sb.appendLine()
        sb.appendLine("- **Verdict:** **$verdictLabel**")
        sb.appendLine("- **Analyzed Engines:** $analyzedTotal")
        sb.appendLine("- **Malicious:** ${stats.malicious}")
        sb.appendLine("- **Suspicious:** ${stats.suspicious}")
        sb.appendLine("- **Harmless:** ${stats.harmless}")
        sb.appendLine("- **Undetected:** ${stats.undetected}")
        sb.appendLine("- **Unsupported:** $unsupportedCount")
        sb.appendLine("- **Timeout:** $timeoutCount")
        if (failureCount > 0) {
            sb.appendLine("- **Failure:** $failureCount")
        }
        sb.appendLine()

        val rawAndroguard = rawAttrs["androguard"] as? JsonObject
        appendKeyFindingsSection(sb, report, verdictLabel, analyzedTotal, rawAndroguard)

        attr.popularThreatClassification?.let { threat ->
            val hasThreatDetails = !threat.suggestedThreatLabel.isNullOrBlank() ||
                threat.popularThreatCategory.isNotEmpty() ||
                threat.popularThreatName.isNotEmpty()
            if (hasThreatDetails) {
                sb.appendLine("## Threat Classification")
                sb.appendLine()
                threat.suggestedThreatLabel?.takeIf { it.isNotBlank() }?.let {
                    sb.appendLine("- **Suggested Label:** `$it`")
                }
                if (threat.popularThreatCategory.isNotEmpty()) {
                    sb.appendLine(
                        "- **Categories:** " +
                            threat.popularThreatCategory.joinToString(", ") { "${it.value} (${it.count})" }
                    )
                }
                if (threat.popularThreatName.isNotEmpty()) {
                    sb.appendLine(
                        "- **Family Names:** " +
                            threat.popularThreatName.joinToString(", ") { "${it.value} (${it.count})" }
                    )
                }
                sb.appendLine()
            }
        }

        appendCodeInsightsSection(sb, rawAttrs)

        val hasHistory = attr.firstSubmissionDate != null || attr.lastSubmissionDate != null ||
            attr.lastAnalysisDate != null || attr.creationDate != null ||
            attr.timesSubmitted != null || attr.uniqueSources != null ||
            attr.reputation != null || attr.totalVotes != null
        if (hasHistory) {
            sb.appendLine("## History & Community Reputation")
            sb.appendLine()
            attr.firstSubmissionDate?.let { sb.appendLine("- **First Seen:** ${formatReportEpochSeconds(it)}") }
            attr.lastSubmissionDate?.let { sb.appendLine("- **Last Submitted:** ${formatReportEpochSeconds(it)}") }
            attr.lastAnalysisDate?.let { sb.appendLine("- **Last Analysis:** ${formatReportEpochSeconds(it)}") }
            attr.creationDate?.let { sb.appendLine("- **Creation Date:** ${formatReportEpochSeconds(it)}") }
            attr.timesSubmitted?.let { sb.appendLine("- **Times Submitted:** ${it}x") }
            attr.uniqueSources?.let { sb.appendLine("- **Unique Sources:** $it") }
            attr.reputation?.let {
                val repStr = if (it > 0) "+$it" else "$it"
                sb.appendLine("- **Reputation Score:** $repStr")
            }
            attr.totalVotes?.let {
                sb.appendLine("- **Community Votes:** ${it.harmless} harmless / ${it.malicious} malicious")
            }
            sb.appendLine()
        }

        if (isIp || isDomain) {
            appendIpOrDomainSection(sb, report, isIp, isDomain)
        } else {
            appendStaticAnalysisSection(sb, report, isUrl)
        }

        attr.androguard?.let { ag ->
            appendAndroidAnalysisSection(sb, ag, rawAndroguard, attr.signatureInfo)
            appendPermissionAnalysisSection(sb, ag, rawAndroguard)
        }

        appendBehaviorAnalysisSection(sb, report, isUrl || isIp || isDomain)
        appendNetworkAnalysisSection(sb, report, isUrl)
        appendRelationsSection(sb, report.data.relationships)

        val filteredExtra = stripNoiseKeys(rawAttrs.filterKeys { it !in HANDLED_ATTR_KEYS })
        if (filteredExtra.isNotEmpty()) {
            sb.appendLine("## Additional API Data")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, filteredExtra)
            sb.appendLine()
        }

        val sortedEngines = attr.lastAnalysisResults.values.sortedWith(
            compareByDescending<EngineResult> { it.category == "malicious" }
                .thenByDescending { it.category == "suspicious" }
                .thenBy { it.engineName.lowercase(Locale.US) }
        )
        val flaggedEngines = sortedEngines.filter {
            it.category == "malicious" || it.category == "suspicious"
        }
        val remainingEngines = sortedEngines.filter {
            it.category != "malicious" && it.category != "suspicious"
        }

        sb.appendLine("## Security Engine Results")
        sb.appendLine()
        if (flaggedEngines.isNotEmpty()) {
            sb.appendLine("### Flagged Detections (${flaggedEngines.size})")
            sb.appendLine()
            sb.appendLine("| Engine | Category | Detection / Signature | Version |")
            sb.appendLine("| --- | --- | --- | --- |")
            flaggedEngines.forEach { e ->
                val result = (e.result ?: "Flagged").replace("|", "\\|")
                val version = (e.engineVersion ?: "—").replace("|", "\\|")
                val name = e.engineName.replace("|", "\\|")
                sb.appendLine("| $name | ${e.category} | `$result` | $version |")
            }
            sb.appendLine()
        } else {
            sb.appendLine("- **Flagged Detections:** None (0 engines flagged this item).")
            sb.appendLine()
        }

        if (remainingEngines.isNotEmpty()) {
            val harmlessEngines = remainingEngines.filter { it.category == "harmless" }
            val undetectedEngines = remainingEngines.filter { it.category == "undetected" }
            val unsupportedEngines = remainingEngines.filter { it.category == "type-unsupported" }
            val timeoutFailureEngines = remainingEngines.filter {
                it.category == "timeout" || it.category == "confirmed-timeout" || it.category == "failure"
            }
            val otherCount = (remainingEngines.size -
                harmlessEngines.size -
                undetectedEngines.size -
                unsupportedEngines.size -
                timeoutFailureEngines.size).coerceAtLeast(0)

            sb.appendLine("### Summary of Remaining Engines (${remainingEngines.size})")
            sb.appendLine()
            sb.appendLine("- **Harmless:** ${harmlessEngines.size}")
            sb.appendLine("- **Undetected (Clean):** ${undetectedEngines.size}")
            if (unsupportedEngines.isNotEmpty()) {
                sb.appendLine("- **Type Unsupported:** ${unsupportedEngines.size}")
            }
            if (timeoutFailureEngines.isNotEmpty()) {
                sb.appendLine("- **Timeout / Failure:** ${timeoutFailureEngines.size}")
            }
            if (otherCount > 0) {
                sb.appendLine("- **Other:** $otherCount")
            }
            if (timeoutFailureEngines.isNotEmpty()) {
                sb.appendLine(
                    "- **Timeout / Failure Engines:** " +
                        timeoutFailureEngines.joinToString(", ") { it.engineName }
                )
            }
            if (unsupportedEngines.isNotEmpty()) {
                sb.appendLine(
                    "- **Type Unsupported Engines:** " +
                        unsupportedEngines.joinToString(", ") { it.engineName }
                )
            }
            if (undetectedEngines.isNotEmpty()) {
                sb.appendLine(
                    "- **Undetected Engines:** " +
                        undetectedEngines.joinToString(", ") { it.engineName }
                )
            }
            sb.appendLine()
        }

        return sb.toString()
    }

    private fun appendKeyFindingsSection(
        sb: StringBuilder,
        report: FileReportResponse,
        verdictLabel: String,
        analyzedTotal: Int,
        rawAndroguard: JsonObject?
    ) {
        val attr = report.data.attributes
        val stats = attr.lastAnalysisStats
        val ag = attr.androguard
        val sensitivePerms = ag?.permissions
            ?.takeIf { it.isNotEmpty() }
            ?.let { permsMap ->
                val detailFallback = rawAndroguard?.let(::findPermissionDetailsObject)
                permsMap.keys
                    .filter { perm ->
                        val meta = permsMap[perm] ?: detailFallback?.get(perm)
                        isDangerousMarkdownPermission(perm, meta)
                    }
                    .sortedWith(
                        compareBy<String> { permissionPriorityIndex(it) }
                            .thenBy { it.substringAfterLast('.') }
                    )
            }
            .orEmpty()

        val threatLabel = attr.popularThreatClassification?.suggestedThreatLabel?.takeIf { it.isNotBlank() }
        val flaggedSandboxCount = attr.sandboxVerdicts.values.count {
            it.category.equals("malicious", ignoreCase = true) ||
                it.category.equals("suspicious", ignoreCase = true)
        }

        if (sensitivePerms.isEmpty() && threatLabel == null &&
            stats.malicious == 0 && stats.suspicious == 0 && flaggedSandboxCount == 0
        ) {
            return
        }

        sb.appendLine("## Key Findings")
        sb.appendLine()
        sb.appendLine("- **Verdict Summary:** $verdictLabel (${stats.malicious} malicious, ${stats.suspicious} suspicious out of $analyzedTotal engines)")
        threatLabel?.let { sb.appendLine("- **Primary Threat Label:** `$it`") }
        if (flaggedSandboxCount > 0) {
            sb.appendLine("- **Sandbox Alerts:** $flaggedSandboxCount sandbox(es) flagged malicious/suspicious behavior")
        }
        if (sensitivePerms.isNotEmpty()) {
            val topShown = sensitivePerms.take(12).joinToString(", ") { "`${it.substringAfterLast('.')}`" }
            val extra = if (sensitivePerms.size > 12) " … (+${sensitivePerms.size - 12} more)" else ""
            sb.appendLine("- **Top Sensitive Permissions (${sensitivePerms.size} total):** $topShown$extra")
        }
        sb.appendLine()
    }

    private fun appendCodeInsightsSection(
        sb: StringBuilder,
        rawAttrs: JsonObject
    ) {
        val insightEntries = CODE_INSIGHTS_KEYS.mapNotNull { key ->
            rawAttrs[key]?.takeIf { !isMarkdownJsonEmpty(it) }?.let { key to it }
        }
        if (insightEntries.isEmpty()) return

        sb.appendLine("## Code Insights")
        sb.appendLine()
        insightEntries.forEach { (key, value) ->
            when (value) {
                is JsonArray -> {
                    value.forEachIndexed { idx, item ->
                        when (item) {
                            is JsonObject -> appendCodeInsightObject(sb, item, idx + 1)
                            is JsonPrimitive -> item.content.takeIf { it.isNotBlank() }?.let {
                                sb.appendLine("- $it")
                            }
                            else -> appendJsonNode(sb, "", "#${idx + 1}", item, indent = 0, depth = 0, rawKey = key)
                        }
                    }
                }
                is JsonObject -> appendCodeInsightObject(sb, value, index = null)
                is JsonPrimitive -> value.content.takeIf { it.isNotBlank() }?.let {
                    sb.appendLine("- $it")
                }
            }
        }
        sb.appendLine()
    }

    private fun appendCodeInsightObject(sb: StringBuilder, obj: JsonObject, index: Int?) {
        val source = obj["source"]?.asDisplayString()?.takeIf { it.isNotBlank() }
        val category = obj["category"]?.asDisplayString()?.takeIf { it.isNotBlank() }
        val title = obj["title"]?.asDisplayString()?.takeIf { it.isNotBlank() }
        val verdict = obj["verdict"]?.asDisplayString()?.takeIf { it.isNotBlank() }
        val analysis = listOf("analysis", "summary", "description", "insight", "text")
            .firstNotNullOfOrNull { k -> obj[k]?.asDisplayString()?.takeIf { it.isNotBlank() } }

        val headerParts = listOfNotNull(
            source ?: title ?: index?.let { "Insight #$it" },
            category?.takeIf { !it.equals(source, ignoreCase = true) },
            verdict?.uppercase(Locale.US)
        )
        if (headerParts.isNotEmpty() || analysis != null) {
            val prefix = if (headerParts.isNotEmpty()) "**${headerParts.joinToString(" · ")}**" else "**Insight**"
            if (analysis != null) {
                sb.appendLine("- $prefix: $analysis")
            } else {
                sb.appendLine("- $prefix")
            }
        }
        val consumed = setOf("source", "category", "title", "verdict", "analysis", "summary", "description", "insight", "text")
        val remaining = obj.filterKeys { it !in consumed }.filterValues { !isMarkdownJsonEmpty(it) }
        if (remaining.isNotEmpty()) {
            appendJsonObjectMarkdown(sb, JsonObject(remaining), indent = 1)
        }
    }

    private fun permissionPriorityIndex(perm: String): Int {
        val upper = perm.uppercase(Locale.US)
        val idx = KEY_PERMISSION_PRIORITY.indexOfFirst { upper.contains(it) }
        return if (idx >= 0) idx else KEY_PERMISSION_PRIORITY.size
    }

    private fun appendIpOrDomainSection(
        sb: StringBuilder,
        report: FileReportResponse,
        isIp: Boolean,
        isDomain: Boolean
    ) {
        val attr = report.data.attributes
        sb.appendLine(if (isIp) "## IP Intelligence" else "## Domain & DNS Intelligence")
        sb.appendLine()
        sb.appendLine("- **${if (isIp) "IP Address" else "Domain"}:** `${report.data.id}`")
        attr.network?.takeIf { it.isNotBlank() }?.let { sb.appendLine("- **Network (CIDR):** `$it`") }
        attr.asn?.let { asn ->
            val owner = attr.asOwner?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
            sb.appendLine("- **ASN:** AS$asn$owner")
        } ?: attr.asOwner?.takeIf { it.isNotBlank() }?.let {
            sb.appendLine("- **AS Owner:** $it")
        }
        if (!attr.country.isNullOrBlank() || !attr.continent.isNullOrBlank()) {
            val loc = listOfNotNull(
                attr.country?.takeIf { it.isNotBlank() },
                attr.continent?.takeIf { it.isNotBlank() }
            ).joinToString(" / ")
            sb.appendLine("- **Location:** $loc")
        }
        attr.regionalInternetRegistry?.takeIf { it.isNotBlank() }?.let {
            sb.appendLine("- **Registry (RIR):** $it")
        }
        attr.registrar?.takeIf { it.isNotBlank() }?.let {
            sb.appendLine("- **Registrar:** $it")
        }
        attr.lastUpdateDate?.let { sb.appendLine("- **Last Updated:** ${formatReportEpochSeconds(it)}") }
        attr.expirationDate?.let { sb.appendLine("- **Expiration Date:** ${formatReportEpochSeconds(it)}") }
        attr.jarm?.takeIf { it.isNotBlank() }?.let { sb.appendLine("- **JARM Fingerprint:** `$it`") }
        if (attr.categories.isNotEmpty()) {
            val cats = attr.categories.entries.joinToString(", ") { "${it.key}: ${it.value}" }
            sb.appendLine("- **Categories:** $cats")
        }
        if (attr.tags.isNotEmpty()) {
            sb.appendLine("- **Tags:** ${attr.tags.joinToString(", ")}")
        }
        attr.popularityRanks?.takeIf { it.isNotEmpty() }?.let { ranks ->
            val formatted = ranks.entries.mapNotNull { (vendor, obj) ->
                val rank = (obj as? JsonObject)?.get("rank")?.asDisplayString()
                if (rank != null) "$vendor (#$rank)" else null
            }
            if (formatted.isNotEmpty()) {
                sb.appendLine("- **Popularity Ranks:** ${formatted.joinToString(", ")}")
            }
        }
        sb.appendLine()

        if (isDomain && attr.lastDnsRecords.isNotEmpty()) {
            sb.appendLine("### DNS Records (${attr.lastDnsRecords.size})")
            sb.appendLine()
            attr.lastDnsRecords.take(40).forEach { rec ->
                val ttlPart = rec.ttl?.let { " (TTL ${it}s)" }.orEmpty()
                val prioPart = rec.priority?.let { " [prio $it]" }.orEmpty()
                sb.appendLine("- **${rec.type}:** `${rec.value}`$prioPart$ttlPart")
            }
            sb.appendLine()
        }

        attr.lastHttpsCertificate?.takeIf { it.isNotEmpty() }?.let { cert ->
            sb.appendLine("### HTTPS Certificate")
            sb.appendLine()
            attr.lastHttpsCertificateDate?.let {
                sb.appendLine("- **Observed At:** ${formatReportEpochSeconds(it)}")
            }
            appendJsonObjectMarkdown(sb, cert)
            sb.appendLine()
        }

        attr.whois?.takeIf { it.isNotBlank() }?.let { whois ->
            sb.appendLine("### WHOIS Record")
            sb.appendLine()
            attr.whoisDate?.let { sb.appendLine("- **WHOIS Date:** ${formatReportEpochSeconds(it)}") }
            sb.appendLine("```")
            sb.appendLine(whois.trim().take(2400))
            sb.appendLine("```")
            sb.appendLine()
        }
    }

    private fun appendStaticAnalysisSection(
        sb: StringBuilder,
        report: FileReportResponse,
        isUrl: Boolean
    ) {
        val attr = report.data.attributes
        val rawAttrs = report.data.attributesRaw
        val hasHashes = listOf(
            attr.sha256, attr.sha1, attr.md5, attr.ssdeep,
            attr.tlsh, attr.vhash, attr.authentihash, attr.permhash
        ).any { !it.isNullOrBlank() } || !isUrl
        val extraStatic = STATIC_EXTRA_KEYS.mapNotNull { key ->
            rawAttrs[key]?.takeIf { !isMarkdownJsonEmpty(it) }?.let { key to it }
        }
        val hasStaticDetails = !isUrl || hasHashes ||
            attr.signatureInfo?.isNotEmpty() == true ||
            attr.peInfo?.isNotEmpty() == true ||
            attr.exiftool?.isNotEmpty() == true ||
            attr.bundleInfo?.isNotEmpty() == true ||
            attr.crowdsourcedYaraResults.isNotEmpty() ||
            extraStatic.isNotEmpty()

        if (!hasStaticDetails) return

        sb.appendLine("## Static Analysis")
        sb.appendLine()

        if (!isUrl) {
            sb.appendLine("### File Identity & Format")
            sb.appendLine()
            attr.meaningfulName?.let { sb.appendLine("- **Name:** `$it`") }
            attr.typeDescription?.let { sb.appendLine("- **Type:** $it") }
            attr.typeExtension?.let { sb.appendLine("- **Extension:** `.$it`") }
            sb.appendLine("- **Size:** ${formatFileSize(attr.size)}")
            attr.magic?.let { sb.appendLine("- **Magic:** $it") }
            if (attr.typeTags.isNotEmpty()) {
                sb.appendLine("- **Type Tags:** ${attr.typeTags.joinToString(", ")}")
            }
            if (attr.tags.isNotEmpty()) {
                sb.appendLine("- **Tags:** ${attr.tags.joinToString(", ")}")
            }
            if (attr.trid.isNotEmpty()) {
                sb.appendLine("- **TrID Analysis:**")
                attr.trid.take(10).forEach { t ->
                    sb.appendLine("  - ${t.fileType}: ${t.probability.toInt()}%")
                }
            }
            if (attr.names.size > 1) {
                sb.appendLine("- **Other Known Names (${attr.names.size}):**")
                attr.names.take(25).forEach { n -> sb.appendLine("  - `$n`") }
            }
            sb.appendLine()
        }

        if (hasHashes) {
            sb.appendLine("### Hashes & Fingerprints")
            sb.appendLine()
            (attr.sha256 ?: report.data.id.takeIf { !isUrl })?.let { sb.appendLine("- **SHA-256:** `$it`") }
            attr.sha1?.let { sb.appendLine("- **SHA-1:** `$it`") }
            attr.md5?.let { sb.appendLine("- **MD5:** `$it`") }
            attr.ssdeep?.let { sb.appendLine("- **SSDEEP:** `$it`") }
            attr.tlsh?.let { sb.appendLine("- **TLSH:** `$it`") }
            attr.vhash?.let { sb.appendLine("- **VHASH:** `$it`") }
            attr.authentihash?.let { sb.appendLine("- **Authentihash:** `$it`") }
            attr.permhash?.let { sb.appendLine("- **Permhash:** `$it`") }
            sb.appendLine()
        }

        attr.signatureInfo?.takeIf { it.isNotEmpty() }?.let { sig ->
            sb.appendLine("### Digital Signature Info")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, sig)
            sb.appendLine()
        }

        attr.peInfo?.takeIf { it.isNotEmpty() }?.let { pe ->
            sb.appendLine("### PE File Structure")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, pe)
            sb.appendLine()
        }

        attr.exiftool?.takeIf { it.isNotEmpty() }?.let { ex ->
            sb.appendLine("### ExifTool Metadata")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, ex)
            sb.appendLine()
        }

        attr.bundleInfo?.takeIf { it.isNotEmpty() }?.let { bundle ->
            appendBundleInfoSection(sb, bundle)
        }

        if (extraStatic.isNotEmpty()) {
            sb.appendLine("### Binary Format, Packers & Static Indicators")
            sb.appendLine()
            extraStatic.forEach { (key, value) ->
                appendJsonNode(sb, "", prettifyMarkdownKey(key), value, indent = 0, depth = 0, rawKey = key)
            }
            sb.appendLine()
        }

        if (attr.crowdsourcedYaraResults.isNotEmpty()) {
            sb.appendLine("### Crowdsourced YARA Matches (${attr.crowdsourcedYaraResults.size})")
            sb.appendLine()
            attr.crowdsourcedYaraResults.forEach { y ->
                sb.append("- **${y.ruleName ?: "Rule"}**")
                y.rulesetName?.let { sb.append(" (`$it`)") }
                y.author?.let { sb.append(" by $it") }
                y.description?.takeIf { it.isNotBlank() }?.let { sb.append(": $it") }
                sb.appendLine()
            }
            sb.appendLine()
        }
    }

    private fun appendBundleInfoSection(sb: StringBuilder, bundle: JsonObject) {
        sb.appendLine("### Bundle Info")
        sb.appendLine()

        val extensionsObj = bundle["extensions"] as? JsonObject
        val simpleEntries = bundle.filterKeys { !it.equals("extensions", ignoreCase = true) }
        if (simpleEntries.isNotEmpty()) {
            appendJsonObjectMarkdown(sb, JsonObject(simpleEntries))
        }

        if (extensionsObj != null && extensionsObj.isNotEmpty()) {
            val grouped = linkedMapOf<String, Long>()
            extensionsObj.entries.forEach { (rawExtKey, countEl) ->
                val base = extractExtensionGroup(rawExtKey)
                val count = (countEl as? JsonPrimitive)?.content?.toLongOrNull() ?: 1L
                grouped[base] = (grouped[base] ?: 0L) + count
            }
            val sortedGroups = grouped.entries.sortedWith(
                compareByDescending<Map.Entry<String, Long>> { it.value }
                    .thenBy { it.key.lowercase(Locale.US) }
            )
            sb.appendLine("- **Extensions (${extensionsObj.size} entries in ${sortedGroups.size} groups):**")
            sortedGroups.forEach { (group, count) ->
                val unit = if (count == 1L) "file" else "files"
                sb.appendLine("  - **$group:** $count $unit")
            }
        }

        sb.appendLine()
    }

    private fun extractExtensionGroup(rawKey: String): String {
        val trimmed = rawKey.trim()
        val beforeSpace = trimmed.substringBefore(' ').trim()
        val withoutHashSuffix = beforeSpace.replace(Regex("_[0-9a-fA-F]{6,}$"), "").trim()
        val base = withoutHashSuffix.ifBlank { trimmed }
        return base.replaceFirstChar { it.uppercase() }
    }

    fun suggestedFilename(report: FileReportResponse, label: String): String {
        val raw = label.ifBlank {
            report.data.attributes.meaningfulName
                ?: report.data.attributes.url
                ?: report.data.id.take(12)
        }
        val clean = raw
            .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
            .trim('_', '.')
            .take(40)
            .ifBlank { "scan" }
        return "sentinel-report-$clean.md"
    }

    fun writeMarkdownToUri(context: Context, uri: Uri, markdown: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(markdown.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: error("Could not open destination file for writing.")
    }

    fun shareMarkdownFile(
        context: Context,
        report: FileReportResponse,
        label: String,
        markdown: String
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        val file = File(dir, suggestedFilename(report, label))
        file.writeText(markdown, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/markdown"
            putExtra(Intent.EXTRA_SUBJECT, "Sentinel Analysis Report: ${label.ifBlank { report.data.id }}")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Markdown report"))
    }
}
