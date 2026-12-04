package com.quantum_prof.vtscansuite.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.quantum_prof.vtscansuite.data.model.AndroguardInfo
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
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

    private val NETWORK_ATTR_KEYS = listOf(
        "last_http_response_headers", "last_serving_ip_address",
        "html_meta", "trackers", "network_location"
    )

    private val BEHAVIOR_EXTRA_KEYS = listOf(
        "sigma_analysis_results", "crowdsourced_ids_results"
    )

    private val CODE_INSIGHTS_KEYS = listOf(
        "crowdsourced_ai_results", "code_insights", "code_insight"
    )

    private val NETWORK_BEHAVIOR_KEYS = setOf(
        "dns_lookups", "http_conversations", "ip_traffic",
        "tls", "ja3_digests", "memory_pattern_urls", "memory_pattern_domains"
    )

    private val NETWORK_RELATION_KEYS = setOf(
        "contacted_domains", "contacted_ips", "contacted_urls"
    )

    private val HANDLED_ANDROGUARD_KEYS = setOf(
        "Package", "main_activity", "internal_version", "MinSdkVersion", "TargetSdkVersion",
        "Activities", "Services", "Receivers", "Providers", "Libraries",
        "Permissions", "RiskIndicator", "certificate",
        "permission_details", "Permission_details", "PermissionDetails"
    )

    private val NOISE_RAW_KEYS = setOf(
        "filecondis", "rawmd5", "dhash", "contenthash"
    )

    private val HIDDEN_BEHAVIOR_KEYS = setOf(
        "refs", "ref", "signaturematches", "#signaturematches"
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
        "redirection_chain", "outgoing_links", "threat_names"
    ) + STATIC_EXTRA_KEYS + NETWORK_ATTR_KEYS + BEHAVIOR_EXTRA_KEYS + CODE_INSIGHTS_KEYS

    private val reportDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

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

    private const val UNKNOWN_ANDROID_REF_DESC = "Unknown permission from android reference"

    private data class MitreTechniqueExport(
        val id: String,
        val severity: String,
        val description: String
    )

    fun buildMarkdown(
        report: FileReportResponse,
        label: String,
        aiPrompt: String
    ): String {
        val attr = report.data.attributes
        val rawAttrs = report.data.attributesRaw
        val stats = attr.lastAnalysisStats
        val isUrl = report.data.type == "url" || attr.url != null
        val displayLabel = label.ifBlank {
            attr.meaningfulName?.takeIf { it.isNotBlank() }
                ?: attr.url?.takeIf { it.isNotBlank() }
                ?: attr.androguard?.packageName?.takeIf { it.isNotBlank() }
                ?: report.data.id
        }
        val vtType = report.data.type.ifBlank { if (isUrl) "url" else "file" }
        val vtGuiUrl = "https://www.virustotal.com/gui/$vtType/${report.data.id}"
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

        val sb = StringBuilder()

        // 1. Editable AI Prompt at the top
        val promptText = aiPrompt.trim().ifEmpty { PrefsRepository.DEFAULT_AI_REPORT_PROMPT }
        sb.appendLine(promptText)
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()

        // 2. Report Header & Summary
        sb.appendLine("# VirusTotal Scan Report")
        sb.appendLine()
        sb.appendLine("- **Item:** $displayLabel")
        sb.appendLine("- **Item Type:** ${if (isUrl) "URL" else if (attr.androguard != null) "Android APK / File" else "File"}")
        sb.appendLine("- **Report ID:** `${report.data.id}`")
        sb.appendLine("- **VirusTotal Link:** $vtGuiUrl")
        sb.appendLine("- **Exported At:** $exportedAt")
        sb.appendLine()

        // 3. Verdict & Detection Breakdown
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

        // 4. Key Findings (right after Overall Verdict so the AI sees top signals first)
        val rawAndroguard = rawAttrs["androguard"] as? JsonObject
        appendKeyFindingsSection(sb, report, verdictLabel, analyzedTotal, rawAndroguard)

        // 5. Threat Classification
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

        // 6. Code Insights (VirusTotal crowdsourced AI analysis when present)
        appendCodeInsightsSection(sb, rawAttrs)

        // 7. History & Community Reputation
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

        // 8. Static Analysis (Identity, Hashes, Signature, PE/ELF/Mach-O, ExifTool, Bundle, YARA)
        appendStaticAnalysisSection(sb, report, isUrl)

        // 9. Android Analysis & 10. Permissions (Dangerous & Normal)
        attr.androguard?.let { ag ->
            appendAndroidAnalysisSection(sb, ag, rawAndroguard, attr.signatureInfo)
            appendPermissionAnalysisSection(sb, ag, rawAndroguard)
        }

        // 11. Behavior Analysis
        appendBehaviorAnalysisSection(sb, report, isUrl)

        // 12. Network Analysis
        appendNetworkAnalysisSection(sb, report, isUrl)

        // 13. Relations
        appendRelationsSection(sb, report.data.relationships)

        // 14. Remaining raw API attributes (filtered of noise, timestamps formatted consistently)
        val filteredExtra = stripNoiseKeys(rawAttrs.filterKeys { it !in HANDLED_ATTR_KEYS })
        if (filteredExtra.isNotEmpty()) {
            sb.appendLine("## Additional API Data")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, filteredExtra)
            sb.appendLine()
        }

        // 15. Engine Results (Flagged in detail + summary & name lists of remaining engines)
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
                        isDangerousPermission(perm, meta)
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
            rawAttrs[key]?.takeIf { !isJsonEmpty(it) }?.let { key to it }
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
        val remaining = obj.filterKeys { it !in consumed }.filterValues { !isJsonEmpty(it) }
        if (remaining.isNotEmpty()) {
            appendJsonObjectMarkdown(sb, JsonObject(remaining), indent = 1)
        }
    }

    private fun permissionPriorityIndex(perm: String): Int {
        val upper = perm.uppercase(Locale.US)
        val idx = KEY_PERMISSION_PRIORITY.indexOfFirst { upper.contains(it) }
        return if (idx >= 0) idx else KEY_PERMISSION_PRIORITY.size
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
            rawAttrs[key]?.takeIf { !isJsonEmpty(it) }?.let { key to it }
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
                appendJsonNode(sb, "", prettifyKey(key), value, indent = 0, depth = 0, rawKey = key)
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

    private fun appendAndroidAnalysisSection(
        sb: StringBuilder,
        ag: AndroguardInfo,
        rawAndroguard: JsonObject?,
        signatureInfo: JsonObject?
    ) {
        sb.appendLine("## Android Analysis (Androguard)")
        sb.appendLine()
        ag.packageName?.let { sb.appendLine("- **Package:** `$it`") }
        ag.mainActivity?.let { sb.appendLine("- **Main Activity:** `$it`") }
        ag.internalVersionCode.asDisplayString()?.let { sb.appendLine("- **Version Code:** $it") }
        ag.minSdkVersion.asDisplayString()?.let { sb.appendLine("- **Min SDK:** $it") }
        ag.targetSdkVersion.asDisplayString()?.let { sb.appendLine("- **Target SDK:** $it") }

        ag.riskIndicator?.takeIf { it.isNotEmpty() }?.let { risk ->
            sb.appendLine("- **Risk Indicators:**")
            appendJsonObjectMarkdown(sb, risk, indent = 1)
        }

        appendComponentList(sb, "Activities", ag.activities)
        appendComponentList(sb, "Services", ag.services)
        appendComponentList(sb, "Receivers", ag.receivers)
        appendComponentList(sb, "Providers", ag.providers)
        appendComponentList(sb, "Native Libraries", ag.libraries)

        val extraAndroguard = rawAndroguard
            ?.filterKeys { key ->
                key !in HANDLED_ANDROGUARD_KEYS &&
                    !normalizeKey(key).contains("permissiondetail")
            }
            ?.filterValues { !isJsonEmpty(it) }
            .orEmpty()
        if (extraAndroguard.isNotEmpty()) {
            sb.appendLine("- **Additional Androguard Details:**")
            appendJsonObjectMarkdown(sb, JsonObject(extraAndroguard), indent = 1)
        }
        sb.appendLine()

        ag.certificate?.takeIf { it.isNotEmpty() }?.let { cert ->
            appendApkCertificateSection(sb, cert, signatureInfo)
        }
    }

    private fun appendApkCertificateSection(
        sb: StringBuilder,
        cert: JsonObject,
        signatureInfo: JsonObject?
    ) {
        sb.appendLine("### APK Certificate")
        sb.appendLine()

        val subject = extractCertificateDn(
            findCaseInsensitive(cert, "Subject", "subject", "SubjectDN", "subject_dn", "subject_name")
        ) ?: extractSignatureInfoField(signatureInfo, "subject", "Subject")

        val issuer = extractCertificateDn(
            findCaseInsensitive(cert, "Issuer", "issuer", "IssuerDN", "issuer_dn", "issuer_name")
        ) ?: extractSignatureInfoField(signatureInfo, "issuer", "Issuer")

        val validityObj = findCaseInsensitive(cert, "validity", "Validity") as? JsonObject
        val validFrom = formatCertificateDate(
            findCaseInsensitive(cert, "validfrom", "valid_from", "not_before", "notBefore", "validFrom")
                ?: validityObj?.let { findCaseInsensitive(it, "not_before", "valid_from", "from", "notBefore") }
        )
        val validTo = formatCertificateDate(
            findCaseInsensitive(cert, "validto", "valid_to", "not_after", "notAfter", "validTo")
                ?: validityObj?.let { findCaseInsensitive(it, "not_after", "valid_to", "to", "notAfter") }
        )

        val thumbprint = findCaseInsensitive(
            cert,
            "thumbprint", "thumbprint_sha1", "sha1_thumbprint", "sha1", "fingerprint"
        )?.asDisplayString()?.takeIf { it.isNotBlank() }
            ?: extractSignatureInfoField(signatureInfo, "thumbprint", "sha1")

        val serialNumber = findCaseInsensitive(cert, "serialnumber", "serial_number", "serial")
            ?.asDisplayString()?.takeIf { it.isNotBlank() }

        sb.appendLine("- **Subject:** ${subject ?: "—"}")
        sb.appendLine("- **Issuer:** ${issuer ?: "—"}")
        sb.appendLine("- **Valid From:** ${validFrom ?: "—"}")
        sb.appendLine("- **Valid To:** ${validTo ?: "—"}")
        sb.appendLine("- **SHA-1 Thumbprint:** ${thumbprint?.let { "`$it`" } ?: "—"}")
        serialNumber?.let { sb.appendLine("- **Serial Number:** `$it`") }

        val handledNorm = setOf(
            "subject", "subjectdn", "subjectname",
            "issuer", "issuerdn", "issuername",
            "validity", "validfrom", "notbefore",
            "validto", "notafter",
            "thumbprint", "thumbprintsha1", "sha1thumbprint", "sha1", "fingerprint",
            "serialnumber", "serial"
        )
        val remainingCert = cert.filterKeys { normalizeKey(it) !in handledNorm }
            .filterValues { !isJsonEmpty(it) }
        if (remainingCert.isNotEmpty()) {
            appendJsonObjectMarkdown(sb, JsonObject(remainingCert))
        }
        sb.appendLine()
    }

    private fun findCaseInsensitive(obj: JsonObject, vararg candidates: String): JsonElement? {
        for (candidate in candidates) {
            obj[candidate]?.let { return it }
        }
        val normCandidates = candidates.map(::normalizeKey).toSet()
        return obj.entries.firstOrNull { (k, _) -> normalizeKey(k) in normCandidates }?.value
    }

    private fun extractCertificateDn(el: JsonElement?): String? {
        if (el == null || el is JsonNull) return null
        if (el is JsonPrimitive) return el.content.trim().takeIf { it.isNotBlank() }
        if (el is JsonObject) {
            val directDn = findCaseInsensitive(el, "DN", "dn", "distinguished_name", "full_dn", "name")
                ?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() }
            if (directDn != null) return directDn

            val dnOrder = listOf("CN", "OU", "O", "L", "ST", "S", "C", "E", "EMAILADDRESS")
            val parts = mutableListOf<String>()
            val consumed = mutableSetOf<String>()
            for (key in dnOrder) {
                val entry = el.entries.firstOrNull { (k, _) -> k.equals(key, ignoreCase = true) }
                val value = entry?.value?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() }
                if (entry != null && value != null) {
                    parts += "${entry.key}=$value"
                    consumed += entry.key
                }
            }
            el.entries.forEach { (k, v) ->
                if (k !in consumed) {
                    val value = v.asDisplayString()?.trim()?.takeIf { it.isNotBlank() }
                    if (value != null) {
                        parts += "$k=$value"
                    }
                }
            }
            return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
        }
        return null
    }

    private fun extractSignatureInfoField(signatureInfo: JsonObject?, vararg candidates: String): String? {
        if (signatureInfo == null) return null
        findCaseInsensitive(signatureInfo, *candidates)?.let { el ->
            extractCertificateDn(el)?.let { return it }
        }
        val signers = signatureInfo["signers details"] as? JsonArray
            ?: signatureInfo["signers"] as? JsonArray
            ?: signatureInfo["x509"] as? JsonArray
        if (signers != null) {
            for (signer in signers) {
                val obj = signer as? JsonObject ?: continue
                findCaseInsensitive(obj, *candidates)?.let { el ->
                    extractCertificateDn(el)?.let { return it }
                }
            }
        }
        return null
    }

    private fun formatCertificateDate(el: JsonElement?): String? {
        val prim = el as? JsonPrimitive ?: return null
        val text = prim.content.trim()
        if (text.isBlank()) return null
        return formatTimestampPrimitiveIfApplicable("valid_date", prim) ?: text
    }

    private fun appendComponentList(sb: StringBuilder, label: String, items: List<String>) {
        if (items.isEmpty()) return
        val maxItems = 500
        val shown = items.take(maxItems).joinToString(", ") { "`$it`" }
        val extra = if (items.size > maxItems) " … (+${items.size - maxItems} more)" else ""
        sb.appendLine("- **$label (${items.size}):** $shown$extra")
    }

    private fun appendPermissionAnalysisSection(
        sb: StringBuilder,
        ag: AndroguardInfo,
        rawAndroguard: JsonObject?
    ) {
        val permsMap = ag.permissions.orEmpty()
        val detailFallback = rawAndroguard?.let(::findPermissionDetailsObject).orEmpty()
        val allKeys = (permsMap.keys + detailFallback.keys).distinct().sorted()
        if (allKeys.isEmpty()) return

        val metaFor: (String) -> JsonElement? = { key -> permsMap[key] ?: detailFallback[key] }

        val dangerous = allKeys.filter { key -> isDangerousPermission(key, metaFor(key)) }
        val normal = allKeys.filterNot { key -> isDangerousPermission(key, metaFor(key)) }

        sb.appendLine("## Permissions")
        sb.appendLine()
        sb.appendLine("- **Total Permissions:** ${allKeys.size}")
        sb.appendLine("- **Dangerous:** ${dangerous.size}")
        sb.appendLine("- **Normal:** ${normal.size}")
        sb.appendLine()

        sb.appendLine("### Dangerous (${dangerous.size})")
        sb.appendLine()
        if (dangerous.isEmpty()) {
            sb.appendLine("- None")
        } else {
            dangerous.forEach { perm ->
                appendPermissionLine(sb, perm, metaFor(perm), flagged = true)
            }
        }
        sb.appendLine()

        sb.appendLine("### Normal (${normal.size})")
        sb.appendLine()
        if (normal.isEmpty()) {
            sb.appendLine("- None")
        } else {
            val (unknownRefNormal, standardWithDetails) = normal.partition { perm ->
                isUnknownAndroidReferenceDescription(metaFor(perm))
            }
            standardWithDetails.forEach { perm ->
                appendPermissionLine(sb, perm, metaFor(perm), flagged = false)
            }
            if (unknownRefNormal.isNotEmpty()) {
                sb.appendLine(
                    "- **Unknown Android-reference permissions (${unknownRefNormal.size}):** " +
                        unknownRefNormal.joinToString(", ") { "`$it`" }
                )
            }
        }
        sb.appendLine()
    }

    private fun findPermissionDetailsObject(rawAndroguard: JsonObject): JsonObject? {
        return rawAndroguard.entries
            .firstOrNull { (k, v) -> normalizeKey(k) == "permissiondetails" && v is JsonObject }
            ?.value as? JsonObject
    }

    private fun isUnknownAndroidReferenceDescription(meta: JsonElement?): Boolean {
        val obj = meta as? JsonObject ?: return false
        val shortDesc = obj["short_description"]?.asDisplayString()?.trim()
        val fullDesc = obj["full_description"]?.asDisplayString()?.trim()
        val desc = shortDesc?.takeIf { it.isNotBlank() } ?: fullDesc?.takeIf { it.isNotBlank() }
        return desc?.equals(UNKNOWN_ANDROID_REF_DESC, ignoreCase = true) == true
    }

    private fun appendPermissionLine(
        sb: StringBuilder,
        perm: String,
        meta: JsonElement?,
        flagged: Boolean
    ) {
        val shortName = perm.substringAfterLast('.')
        val metaObj = meta as? JsonObject
        val permType = metaObj?.get("permission_type")?.asDisplayString()?.takeIf { it.isNotBlank() }
            ?: (meta as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
        val status = metaObj?.get("status")?.asDisplayString()?.takeIf { it.isNotBlank() }
        val shortDesc = metaObj?.get("short_description")?.asDisplayString()?.takeIf { it.isNotBlank() }
        val fullDesc = metaObj?.get("full_description")?.asDisplayString()?.takeIf { it.isNotBlank() }

        val badges = buildList {
            if (flagged) add("**[Dangerous]**")
            permType?.let { add("type: `$it`") }
            status?.takeIf { !it.equals(permType, ignoreCase = true) }?.let { add("status: `$it`") }
        }
        val badgeText = if (badges.isNotEmpty()) " (${badges.joinToString(", ")})" else ""
        sb.append("- **$shortName** — `$perm`$badgeText")
        val desc = shortDesc ?: fullDesc
        if (!desc.isNullOrBlank()) {
            sb.append(": $desc")
        }
        sb.appendLine()
    }

    private fun appendBehaviorAnalysisSection(
        sb: StringBuilder,
        report: FileReportResponse,
        isUrl: Boolean
    ) {
        val attr = report.data.attributes
        val rawAttrs = report.data.attributesRaw
        val behaviour = report.data.behaviourSummary

        val nonNetworkBehaviour = behaviour
            ?.filterKeys { it !in NETWORK_BEHAVIOR_KEYS }
            ?.filterValues { !isJsonEmpty(it) }
            .orEmpty()
        val extraBehaviourAttrs = BEHAVIOR_EXTRA_KEYS.mapNotNull { key ->
            rawAttrs[key]?.takeIf { !isJsonEmpty(it) }?.let { key to it }
        }

        val hasBehavior = attr.sandboxVerdicts.isNotEmpty() ||
            attr.sigmaAnalysisStats != null ||
            attr.crowdsourcedIdsStats != null ||
            extraBehaviourAttrs.isNotEmpty() ||
            nonNetworkBehaviour.isNotEmpty()

        if (isUrl && !hasBehavior) return

        sb.appendLine("## Behavior Analysis")
        sb.appendLine()

        // Always emit Sandbox Verdicts inside Behavior Analysis
        sb.appendLine("### Sandbox Verdicts")
        sb.appendLine()
        val summaryVerdicts = extractSummaryVerdicts(nonNetworkBehaviour["verdicts"])
        if (attr.sandboxVerdicts.isNotEmpty()) {
            attr.sandboxVerdicts.forEach { (key, v) ->
                val name = v.sandboxName?.takeIf { it.isNotBlank() } ?: key
                val normalized = normalizeSandboxVerdict(v.category)
                    ?: summaryVerdicts.firstOrNull()
                    ?: "UNKNOWN"
                sb.append("- **$name:** **$normalized**")
                if (v.malwareNames.isNotEmpty()) {
                    sb.append(" — Malware: ${v.malwareNames.joinToString(", ")}")
                }
                if (v.malwareClassification.isNotEmpty()) {
                    sb.append(" — Classification: ${v.malwareClassification.joinToString(", ")}")
                }
                sb.appendLine()
            }
            val unmentionedSummary = summaryVerdicts.filter { sv ->
                attr.sandboxVerdicts.values.none { normalizeSandboxVerdict(it.category) == sv }
            }
            if (unmentionedSummary.isNotEmpty()) {
                sb.appendLine("- **Overall Verdict:** **${unmentionedSummary.joinToString(", ")}**")
            }
        } else if (summaryVerdicts.isNotEmpty()) {
            sb.appendLine("- **Verdict:** **${summaryVerdicts.joinToString(", ")}**")
        } else {
            sb.appendLine("- Not executed in sandbox")
        }
        sb.appendLine()

        // MITRE ATT&CK Techniques
        val mitreTechniques = nonNetworkBehaviour["mitre_attack_techniques"]
            ?.let(::extractMitreTechniques)
            .orEmpty()
        if (mitreTechniques.isNotEmpty()) {
            sb.appendLine("### MITRE ATT&CK Techniques (${mitreTechniques.size})")
            sb.appendLine()
            mitreTechniques.forEach { tech ->
                sb.appendLine("- **${tech.id}** [${tech.severity}] — ${tech.description}")
            }
            sb.appendLine()
        }

        // Remaining Observed Sandbox Behavior (excluding verdicts, MITRE, Refs, #signature_matches)
        val filteredBehaviour = nonNetworkBehaviour
            .filterKeys { key ->
                key != "verdicts" &&
                    key != "mitre_attack_techniques" &&
                    !isHiddenBehaviorKey(key)
            }
            .mapValues { (_, v) -> sanitizeBehaviorElement(v) }
            .filterValues { !isJsonEmpty(it) }

        if (filteredBehaviour.isNotEmpty()) {
            sb.appendLine("### Observed Sandbox Behavior")
            sb.appendLine()
            val prioritizedKeys = listOf(
                "tags",
                "processes_created", "processes_terminated", "processes_injected", "processes_tree",
                "command_executions", "files_written", "files_dropped", "files_deleted",
                "files_opened", "files_copied", "files_attribute_changed",
                "registry_keys_set", "registry_keys_opened", "registry_keys_deleted",
                "mutexes_created", "mutexes_opened", "services_created", "services_started",
                "modules_loaded"
            )
            val ordered = buildMap<String, JsonElement> {
                prioritizedKeys.forEach { key ->
                    filteredBehaviour[key]?.let { put(key, it) }
                }
                filteredBehaviour.forEach { (key, value) ->
                    if (!containsKey(key)) put(key, value)
                }
            }
            appendJsonObjectMarkdown(sb, JsonObject(ordered))
            sb.appendLine()
        }

        attr.sigmaAnalysisStats?.let { s ->
            sb.appendLine("### Sigma Analysis Stats")
            sb.appendLine()
            sb.appendLine("- Critical: ${s.critical}, High: ${s.high}, Medium: ${s.medium}, Low: ${s.low}")
            sb.appendLine()
        }

        attr.crowdsourcedIdsStats?.let { s ->
            sb.appendLine("### Crowdsourced IDS Stats")
            sb.appendLine()
            sb.appendLine("- Critical: ${s.critical}, High: ${s.high}, Medium: ${s.medium}, Low: ${s.low}")
            sb.appendLine()
        }

        if (extraBehaviourAttrs.isNotEmpty()) {
            sb.appendLine("### Sigma & IDS Rule Matches")
            sb.appendLine()
            extraBehaviourAttrs.forEach { (key, value) ->
                val sanitized = sanitizeBehaviorElement(value)
                if (!isJsonEmpty(sanitized)) {
                    appendJsonNode(sb, "", prettifyKey(key), sanitized, indent = 0, depth = 0, rawKey = key)
                }
            }
            sb.appendLine()
        }
    }

    private fun extractSummaryVerdicts(el: JsonElement?): List<String> = when (el) {
        is JsonArray -> el.mapNotNull { (it as? JsonPrimitive)?.content?.let(::normalizeSandboxVerdict) }.distinct()
        is JsonPrimitive -> listOfNotNull(normalizeSandboxVerdict(el.content))
        else -> emptyList()
    }

    private fun normalizeSandboxVerdict(raw: String?): String? {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return when (text.lowercase(Locale.US)) {
            "malicious" -> "MALICIOUS"
            "suspicious" -> "SUSPICIOUS"
            "clean", "harmless", "undetected" -> "CLEAN"
            "unknown" -> null
            else -> text.uppercase(Locale.US)
        }
    }

    private fun extractMitreTechniques(el: JsonElement): List<MitreTechniqueExport> {
        val out = mutableListOf<MitreTechniqueExport>()
        collectMitreTechniques(el, out)
        return out
    }

    private fun collectMitreTechniques(el: JsonElement, out: MutableList<MitreTechniqueExport>) {
        when (el) {
            is JsonArray -> el.forEach { collectMitreTechniques(it, out) }
            is JsonObject -> {
                val id = listOf("id", "technique_id", "attack_id")
                    .firstNotNullOfOrNull { k -> el[k]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } }
                val techName = listOf("name", "technique_name")
                    .firstNotNullOfOrNull { k -> el[k]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } }
                val sigDesc = listOf("signature_description", "description")
                    .firstNotNullOfOrNull { k -> el[k]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } }
                val objSeverity = normalizeMitreSeverity(el["severity"]?.asDisplayString())

                val nestedSignatures = el["signatures"] as? JsonArray
                if (id != null && nestedSignatures != null && nestedSignatures.isNotEmpty()) {
                    nestedSignatures.forEach { sigEl ->
                        val sigObj = sigEl as? JsonObject
                        if (sigObj != null) {
                            val sSeverity = normalizeMitreSeverity(sigObj["severity"]?.asDisplayString())
                                ?: objSeverity
                                ?: "INFO"
                            val sDesc = listOf("signature_description", "description", "name")
                                .firstNotNullOfOrNull { k -> sigObj[k]?.asDisplayString()?.trim()?.takeIf { it.isNotBlank() } }
                                ?: sigDesc
                                ?: techName
                                ?: id
                            out += MitreTechniqueExport(id = id, severity = sSeverity, description = sDesc)
                        }
                    }
                    return
                }

                if (id != null && id.startsWith("T", ignoreCase = true) && id.drop(1).firstOrNull()?.isDigit() == true) {
                    val desc = sigDesc ?: techName ?: id
                    val sev = objSeverity ?: "INFO"
                    out += MitreTechniqueExport(id = id, severity = sev, description = desc)
                    return
                }

                // Tactic wrapper or nested map (e.g. tactics / techniques / sandbox key)
                val nestedTechniques = el["techniques"] as? JsonArray
                if (nestedTechniques != null) {
                    collectMitreTechniques(nestedTechniques, out)
                    return
                }
                val nestedTactics = el["tactics"] as? JsonArray
                if (nestedTactics != null) {
                    collectMitreTechniques(nestedTactics, out)
                    return
                }

                if (id != null) {
                    val desc = sigDesc ?: techName ?: id
                    val sev = objSeverity ?: "INFO"
                    out += MitreTechniqueExport(id = id, severity = sev, description = desc)
                } else {
                    el.entries.forEach { (k, v) ->
                        if (!isHiddenBehaviorKey(k)) {
                            collectMitreTechniques(v, out)
                        }
                    }
                }
            }
            is JsonPrimitive -> Unit
        }
    }

    private fun normalizeMitreSeverity(raw: String?): String? {
        val text = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val cleaned = text.uppercase(Locale.US)
            .removePrefix("IMPACT_SEVERITY_")
            .removePrefix("SEVERITY_")
            .trim()
        return when (cleaned) {
            "INFORMATIONAL", "INFO" -> "INFO"
            "LOW" -> "LOW"
            "MEDIUM", "MODERATE" -> "MEDIUM"
            "HIGH" -> "HIGH"
            "CRITICAL" -> "CRITICAL"
            else -> cleaned
        }
    }

    private fun isHiddenBehaviorKey(key: String): Boolean {
        val norm = normalizeKey(key)
        return norm in HIDDEN_BEHAVIOR_KEYS || norm.contains("signaturematch")
    }

    private fun sanitizeBehaviorElement(el: JsonElement): JsonElement = when (el) {
        is JsonObject -> {
            val cleaned = linkedMapOf<String, JsonElement>()
            el.entries.forEach { (key, value) ->
                if (isHiddenBehaviorKey(key)) return@forEach
                val sanitized = if (key.equals("severity", ignoreCase = true) && value is JsonPrimitive) {
                    JsonPrimitive(normalizeMitreSeverity(value.content) ?: value.content)
                } else {
                    sanitizeBehaviorElement(value)
                }
                if (!isJsonEmpty(sanitized)) {
                    cleaned[key] = sanitized
                }
            }
            JsonObject(cleaned)
        }
        is JsonArray -> JsonArray(el.map(::sanitizeBehaviorElement).filterNot(::isJsonEmpty))
        else -> el
    }

    private fun appendNetworkAnalysisSection(
        sb: StringBuilder,
        report: FileReportResponse,
        isUrl: Boolean
    ) {
        val attr = report.data.attributes
        val rawAttrs = report.data.attributesRaw
        val behaviour = report.data.behaviourSummary
        val relationships = report.data.relationships

        val netBehaviour = behaviour
            ?.filterKeys { it in NETWORK_BEHAVIOR_KEYS }
            ?.filterValues { !isJsonEmpty(it) }
            .orEmpty()
        val netRelations = relationships
            ?.filterKeys { it in NETWORK_RELATION_KEYS }
            ?.mapValues { (_, v) -> extractRelationItems(v) }
            ?.filterValues { it.isNotEmpty() }
            .orEmpty()
        val extraNetworkAttrs = NETWORK_ATTR_KEYS.mapNotNull { key ->
            rawAttrs[key]?.takeIf { !isJsonEmpty(it) }?.let { key to it }
        }

        val hasNetworkData = isUrl || netBehaviour.isNotEmpty() ||
            netRelations.isNotEmpty() || extraNetworkAttrs.isNotEmpty()

        if (!hasNetworkData) return

        sb.appendLine("## Network Analysis")
        sb.appendLine()

        if (isUrl) {
            attr.url?.let { sb.appendLine("- **URL:** `$it`") }
            attr.finalUrl?.takeIf { it != attr.url }?.let { sb.appendLine("- **Final URL:** `$it`") }
            attr.title?.takeIf { it.isNotBlank() }?.let { sb.appendLine("- **Page Title:** $it") }
            attr.lastHttpResponseCode?.let { sb.appendLine("- **HTTP Status:** $it") }
            attr.lastHttpResponseContentLength?.let {
                sb.appendLine("- **Content Length:** ${formatFileSize(it)}")
            }
            if (attr.categories.isNotEmpty()) {
                val detailedCategories = attr.categories.entries.joinToString(", ") { "${it.key}: ${it.value}" }
                sb.appendLine("- **Categories:** $detailedCategories")
            }
            if (attr.threatNames.isNotEmpty()) {
                sb.appendLine("- **Threat Names:** ${attr.threatNames.joinToString(", ")}")
            }
            if (attr.redirectionChain.isNotEmpty()) {
                sb.appendLine("- **Redirection Chain (${attr.redirectionChain.size}):**")
                attr.redirectionChain.forEach { link -> sb.appendLine("  - `$link`") }
            }
            if (attr.outgoingLinks.isNotEmpty()) {
                sb.appendLine("- **Outgoing Links (${attr.outgoingLinks.size}):**")
                attr.outgoingLinks.take(100).forEach { link -> sb.appendLine("  - `$link`") }
            }
        }

        extraNetworkAttrs.forEach { (key, value) ->
            appendJsonNode(sb, "", prettifyKey(key), value, indent = 0, depth = 0, rawKey = key)
        }

        if (netRelations.isNotEmpty()) {
            netRelations.forEach { (key, items) ->
                sb.appendLine("- **${prettifyKey(key)} (${items.size}):**")
                items.take(100).forEach { entry -> sb.appendLine("  - $entry") }
                if (items.size > 100) {
                    sb.appendLine("  - … (+${items.size - 100} more)")
                }
            }
        }

        if (netBehaviour.isNotEmpty()) {
            appendJsonObjectMarkdown(sb, JsonObject(netBehaviour))
        }
        sb.appendLine()
    }

    private fun appendRelationsSection(sb: StringBuilder, relationships: JsonObject?) {
        if (relationships == null || relationships.isEmpty()) return
        val populated = relationships.entries
            .mapNotNull { (key, value) ->
                val items = extractRelationItems(value)
                if (items.isEmpty()) null else key to items
            }
        if (populated.isEmpty()) return

        sb.appendLine("## Relations")
        sb.appendLine()
        populated.forEach { (key, items) ->
            sb.appendLine("### ${prettifyKey(key)} (${items.size})")
            sb.appendLine()
            items.take(150).forEach { entry ->
                sb.appendLine("- $entry")
            }
            if (items.size > 150) {
                sb.appendLine("- … (+${items.size - 150} more)")
            }
            sb.appendLine()
        }
    }

    private fun extractRelationItems(relElement: JsonElement): List<String> {
        val obj = relElement as? JsonObject ?: return emptyList()
        val dataEl = obj["data"] ?: return emptyList()
        return when (dataEl) {
            is JsonArray -> dataEl.mapNotNull { formatRelationObject(it as? JsonObject) }
            is JsonObject -> listOfNotNull(formatRelationObject(dataEl))
            else -> emptyList()
        }
    }

    private fun formatRelationObject(item: JsonObject?): String? {
        if (item == null) return null
        val id = item["id"]?.asDisplayString()?.takeIf { it.isNotBlank() } ?: return null
        val type = item["type"]?.asDisplayString()?.takeIf { it.isNotBlank() }
        val attrs = item["attributes"] as? JsonObject
        val meaningfulName = attrs?.get("meaningful_name")?.asDisplayString()?.takeIf { it.isNotBlank() }
        val url = attrs?.get("url")?.asDisplayString()?.takeIf { it.isNotBlank() }
        val statsObj = attrs?.get("last_analysis_stats") as? JsonObject
        val malicious = (statsObj?.get("malicious") as? JsonPrimitive)?.content?.toIntOrNull()

        return buildString {
            append("`$id`")
            type?.let { append(" ($it)") }
            meaningfulName?.takeIf { it != id }?.let { append(" — $it") }
            url?.takeIf { it != id }?.let { append(" — `$it`") }
            if (malicious != null && malicious > 0) {
                append(" **[malicious: $malicious]**")
            }
        }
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

    private fun isDangerousPermission(perm: String, meta: JsonElement?): Boolean {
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

    private fun normalizeKey(key: String): String =
        key.lowercase(Locale.US).replace("_", "").replace("-", "").replace(" ", "")

    private fun stripNoiseKeys(map: Map<String, JsonElement>): JsonObject {
        val cleaned = linkedMapOf<String, JsonElement>()
        map.forEach { (key, value) ->
            if (normalizeKey(key) in NOISE_RAW_KEYS) return@forEach
            val stripped = stripNoiseElement(value)
            if (!isJsonEmpty(stripped)) {
                cleaned[key] = stripped
            }
        }
        return JsonObject(cleaned)
    }

    private fun stripNoiseElement(el: JsonElement): JsonElement = when (el) {
        is JsonObject -> stripNoiseKeys(el)
        is JsonArray -> JsonArray(el.map { stripNoiseElement(it) }.filterNot { isJsonEmpty(it) })
        else -> el
    }

    private fun formatReportEpochSeconds(seconds: Long?): String {
        if (seconds == null || seconds <= 0) return "—"
        return runCatching {
            Instant.ofEpochSecond(seconds)
                .atZone(ZoneId.systemDefault())
                .format(reportDateFormatter)
        }.getOrDefault("—")
    }

    private fun isTimestampKey(rawKey: String): Boolean {
        if (rawKey.isBlank()) return false
        val lower = rawKey.lowercase(Locale.US)
        if (lower.contains("size") || lower.contains("count") || lower.contains("version") ||
            lower.contains("port") || lower.contains("code") || lower.contains("length")
        ) {
            return false
        }
        return lower.endsWith("_date") || lower.endsWith("_time") || lower.endsWith("_at") ||
            lower.contains("timestamp") || lower.contains("datetime") ||
            lower == "date" || lower == "time" ||
            lower.contains("modified") || lower.contains("created") ||
            lower.contains("submitted") || lower.contains("first_seen") || lower.contains("last_seen")
    }

    private fun formatTimestampPrimitiveIfApplicable(rawKey: String, value: JsonPrimitive): String? {
        val text = value.content.trim()
        if (text.isEmpty()) return null

        val numeric = text.toLongOrNull()
        if (numeric != null && isTimestampKey(rawKey)) {
            val epochSeconds = when {
                numeric in 100_000_000L..9_999_999_999L -> numeric
                numeric in 100_000_000_000L..9_999_999_999_999L -> numeric / 1000L
                else -> null
            }
            if (epochSeconds != null) {
                return formatReportEpochSeconds(epochSeconds)
            }
        }

        if (isTimestampKey(rawKey)) {
            runCatching {
                return Instant.parse(text)
                    .atZone(ZoneId.systemDefault())
                    .format(reportDateFormatter)
            }
            val isoPrefix = Regex("""^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2})(:\d{2})?.*$""")
                .matchEntire(text)
            if (isoPrefix != null) {
                return "${isoPrefix.groupValues[1]} ${isoPrefix.groupValues[2]}"
            }
        }

        return null
    }

    private fun isJsonEmpty(el: JsonElement): Boolean = when (el) {
        is JsonNull -> true
        is JsonArray -> el.isEmpty()
        is JsonObject -> el.isEmpty()
        is JsonPrimitive -> el.content.isBlank()
    }

    private fun prettifyKey(key: String): String =
        key.replace('_', ' ').replaceFirstChar { it.uppercase() }

    private fun appendJsonObjectMarkdown(
        sb: StringBuilder,
        obj: JsonObject,
        indent: Int = 0,
        depth: Int = 0
    ) {
        val pad = "  ".repeat(indent)
        val maxKeys = 300
        obj.entries.take(maxKeys).forEach { (key, value) ->
            appendJsonNode(sb, pad, prettifyKey(key), value, indent, depth, rawKey = key)
        }
        if (obj.size > maxKeys) {
            sb.appendLine("$pad- … (+${obj.size - maxKeys} more fields)")
        }
    }

    private fun appendJsonNode(
        sb: StringBuilder,
        pad: String,
        label: String,
        value: JsonElement,
        indent: Int,
        depth: Int,
        rawKey: String = ""
    ) {
        when (value) {
            is JsonNull -> sb.appendLine("$pad- **$label:** —")
            is JsonPrimitive -> {
                val formatted = formatTimestampPrimitiveIfApplicable(rawKey, value)
                    ?: value.content.ifBlank { "—" }
                sb.appendLine("$pad- **$label:** $formatted")
            }
            is JsonArray -> {
                val primitives = value.mapNotNull { (it as? JsonPrimitive)?.content }
                when {
                    value.isEmpty() -> sb.appendLine("$pad- **$label:** —")
                    primitives.size == value.size -> {
                        val maxInline = 100
                        val joined = primitives.take(maxInline).joinToString(", ")
                        val suffix = if (primitives.size > maxInline) " … (+${primitives.size - maxInline})" else ""
                        sb.appendLine("$pad- **$label:** $joined$suffix")
                    }
                    depth < 6 -> {
                        sb.appendLine("$pad- **$label (${value.size}):**")
                        val childPad = "  ".repeat(indent + 1)
                        val maxItems = 300
                        value.take(maxItems).forEachIndexed { idx, el ->
                            appendJsonNode(sb, childPad, "#${idx + 1}", el, indent + 1, depth + 1, rawKey = rawKey)
                        }
                        if (value.size > maxItems) {
                            sb.appendLine("$childPad- … (+${value.size - maxItems} more)")
                        }
                    }
                    else -> sb.appendLine("$pad- **$label:** ${value.size} entries")
                }
            }
            is JsonObject -> {
                if (value.isEmpty()) {
                    sb.appendLine("$pad- **$label:** —")
                } else if (depth < 6) {
                    sb.appendLine("$pad- **$label:**")
                    appendJsonObjectMarkdown(sb, value, indent + 1, depth + 1)
                } else {
                    sb.appendLine("$pad- **$label:** ${value.size} fields")
                }
            }
        }
    }
}
