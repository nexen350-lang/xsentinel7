package com.quantum_prof.vtscansuite.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.quantum_prof.vtscansuite.data.model.EngineResult
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object ReportMarkdownExporter {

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
    )

    private val exportDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z", Locale.US)

    fun buildMarkdown(
        report: FileReportResponse,
        label: String,
        aiPrompt: String
    ): String {
        val attr = report.data.attributes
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
        val exportedAt = Instant.now().atZone(ZoneId.systemDefault()).format(exportDateFormatter)

        val verdictLabel = when {
            stats.malicious > 0 -> "Threat detected (${stats.malicious} malicious)"
            stats.suspicious > 0 -> "Suspicious (${stats.suspicious} suspicious)"
            stats.total > 0 -> "No detections (0/${stats.total})"
            else -> "No verdict available"
        }

        val sb = StringBuilder()

        // 1. Editable AI Prompt at the top
        val effectivePrompt = aiPrompt.trim().ifEmpty { PrefsRepository.DEFAULT_AI_REPORT_PROMPT }
        sb.appendLine("## AI Analysis Prompt")
        sb.appendLine()
        sb.appendLine(effectivePrompt)
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()

        // 2. Report Overview
        sb.appendLine("# VirusTotal Scan Report")
        sb.appendLine()
        sb.appendLine("- **Target:** `$displayLabel`")
        sb.appendLine("- **Item Type:** ${if (isUrl) "URL" else if (attr.androguard != null) "Android APK / File" else "File"}")
        sb.appendLine("- **Report ID:** `${report.data.id}`")
        sb.appendLine("- **VirusTotal Link:** $vtGuiUrl")
        sb.appendLine("- **Exported At:** $exportedAt")
        sb.appendLine()

        // 3. Verdict & Detection Breakdown
        sb.appendLine("## Overall Verdict & Detection Breakdown")
        sb.appendLine()
        sb.appendLine("- **Verdict:** **$verdictLabel**")
        sb.appendLine("- **Analyzed Engines:** ${stats.total}")
        sb.appendLine("- **Malicious:** ${stats.malicious}")
        sb.appendLine("- **Suspicious:** ${stats.suspicious}")
        sb.appendLine("- **Harmless:** ${stats.harmless}")
        sb.appendLine("- **Undetected:** ${stats.undetected}")
        val unparsed = stats.typeUnsupported + stats.timeout + stats.confirmedTimeout + stats.failure
        if (unparsed > 0) {
            sb.appendLine(
                "- **Other Statuses:** Unsupported: ${stats.typeUnsupported}, " +
                    "Timeout: ${stats.timeout + stats.confirmedTimeout}, Failure: ${stats.failure}"
            )
        }
        sb.appendLine()

        // 4. Threat Classification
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

        // 5. URL Details OR File Identity
        if (isUrl) {
            sb.appendLine("## URL Details")
            sb.appendLine()
            attr.url?.let { sb.appendLine("- **URL:** `$it`") }
            attr.finalUrl?.takeIf { it != attr.url }?.let { sb.appendLine("- **Final URL:** `$it`") }
            attr.title?.takeIf { it.isNotBlank() }?.let { sb.appendLine("- **Page Title:** $it") }
            attr.lastHttpResponseCode?.let { sb.appendLine("- **HTTP Status:** $it") }
            attr.lastHttpResponseContentLength?.let {
                sb.appendLine("- **Content Length:** ${formatFileSize(it)}")
            }
            val categories = attr.categories.values.distinct()
            if (categories.isNotEmpty()) {
                sb.appendLine("- **Categories:** ${categories.joinToString(", ")}")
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
                attr.outgoingLinks.take(40).forEach { link -> sb.appendLine("  - `$link`") }
            }
            sb.appendLine()
        } else {
            sb.appendLine("## File Identity")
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
                attr.trid.take(5).forEach { t ->
                    sb.appendLine("  - ${t.fileType}: ${t.probability.toInt()}%")
                }
            }
            if (attr.names.size > 1) {
                sb.appendLine("- **Other Known Names (${attr.names.size}):**")
                attr.names.take(10).forEach { n -> sb.appendLine("  - `$n`") }
            }
            sb.appendLine()
        }

        // 6. Hashes & Signatures
        val hasHashes = listOf(
            attr.sha256, attr.sha1, attr.md5, attr.ssdeep,
            attr.tlsh, attr.vhash, attr.authentihash, attr.permhash
        ).any { !it.isNullOrBlank() }
        if (hasHashes) {
            sb.appendLine("## Hashes & Fingerprints")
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

        // 7. History & Community Reputation
        val hasHistory = attr.firstSubmissionDate != null || attr.lastSubmissionDate != null ||
            attr.lastAnalysisDate != null || attr.creationDate != null ||
            attr.timesSubmitted != null || attr.uniqueSources != null ||
            attr.reputation != null || attr.totalVotes != null
        if (hasHistory) {
            sb.appendLine("## History & Community Reputation")
            sb.appendLine()
            attr.firstSubmissionDate?.let { sb.appendLine("- **First Seen:** ${formatEpochSeconds(it)}") }
            attr.lastSubmissionDate?.let { sb.appendLine("- **Last Submitted:** ${formatEpochSeconds(it)}") }
            attr.lastAnalysisDate?.let { sb.appendLine("- **Last Analysis:** ${formatEpochSeconds(it)}") }
            attr.creationDate?.let { sb.appendLine("- **Creation Date:** ${formatEpochSeconds(it)}") }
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

        // 8. Android Application Info (Androguard)
        attr.androguard?.let { ag ->
            sb.appendLine("## Android Application Analysis (Androguard)")
            sb.appendLine()
            ag.packageName?.let { sb.appendLine("- **Package:** `$it`") }
            ag.mainActivity?.let { sb.appendLine("- **Main Activity:** `$it`") }
            ag.internalVersionCode.asDisplayString()?.let { sb.appendLine("- **Version Code:** $it") }
            ag.minSdkVersion.asDisplayString()?.let { sb.appendLine("- **Min SDK:** $it") }
            ag.targetSdkVersion.asDisplayString()?.let { sb.appendLine("- **Target SDK:** $it") }

            val perms = ag.permissions?.keys?.toList().orEmpty()
            if (perms.isNotEmpty()) {
                sb.appendLine("- **Permissions (${perms.size}):**")
                perms.forEach { perm ->
                    val sensitive = isDangerousPermission(perm)
                    val tag = if (sensitive) " **[Sensitive]**" else ""
                    sb.appendLine("  - `$perm`$tag")
                }
            }
            if (ag.activities.isNotEmpty()) {
                sb.appendLine("- **Activities (${ag.activities.size}):** ${ag.activities.take(25).joinToString(", ") { "`$it`" }}")
            }
            if (ag.services.isNotEmpty()) {
                sb.appendLine("- **Services (${ag.services.size}):** ${ag.services.take(25).joinToString(", ") { "`$it`" }}")
            }
            if (ag.receivers.isNotEmpty()) {
                sb.appendLine("- **Receivers (${ag.receivers.size}):** ${ag.receivers.take(25).joinToString(", ") { "`$it`" }}")
            }
            if (ag.providers.isNotEmpty()) {
                sb.appendLine("- **Providers (${ag.providers.size}):** ${ag.providers.take(25).joinToString(", ") { "`$it`" }}")
            }
            if (ag.libraries.isNotEmpty()) {
                sb.appendLine("- **Native Libraries (${ag.libraries.size}):** ${ag.libraries.take(25).joinToString(", ") { "`$it`" }}")
            }
            ag.certificate?.let { cert ->
                if (cert.isNotEmpty()) {
                    sb.appendLine("- **APK Certificate:**")
                    appendJsonObjectMarkdown(sb, cert, indent = 1)
                }
            }
            sb.appendLine()
        }

        // 9. Sandbox Verdicts, YARA, Sigma / IDS
        if (attr.sandboxVerdicts.isNotEmpty()) {
            sb.appendLine("## Sandbox Verdicts")
            sb.appendLine()
            attr.sandboxVerdicts.forEach { (key, v) ->
                val name = v.sandboxName ?: key
                val cat = v.category ?: "unknown"
                sb.append("- **$name** ($cat)")
                if (v.malwareNames.isNotEmpty()) {
                    sb.append(" — Malware: ${v.malwareNames.joinToString(", ")}")
                }
                if (v.malwareClassification.isNotEmpty()) {
                    sb.append(" — Classification: ${v.malwareClassification.joinToString(", ")}")
                }
                sb.appendLine()
            }
            sb.appendLine()
        }

        if (attr.crowdsourcedYaraResults.isNotEmpty()) {
            sb.appendLine("## Crowdsourced YARA Matches (${attr.crowdsourcedYaraResults.size})")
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

        attr.sigmaAnalysisStats?.let { s ->
            sb.appendLine("## Sigma Analysis Stats")
            sb.appendLine()
            sb.appendLine("- Critical: ${s.critical}, High: ${s.high}, Medium: ${s.medium}, Low: ${s.low}")
            sb.appendLine()
        }

        attr.crowdsourcedIdsStats?.let { s ->
            sb.appendLine("## Crowdsourced IDS Stats")
            sb.appendLine()
            sb.appendLine("- Critical: ${s.critical}, High: ${s.high}, Medium: ${s.medium}, Low: ${s.low}")
            sb.appendLine()
        }

        // 10. Signature Info, PE, ExifTool, Bundle, Additional Data
        attr.signatureInfo?.takeIf { it.isNotEmpty() }?.let { sig ->
            sb.appendLine("## Signature Info")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, sig)
            sb.appendLine()
        }

        attr.peInfo?.takeIf { it.isNotEmpty() }?.let { pe ->
            sb.appendLine("## PE File Structure")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, pe)
            sb.appendLine()
        }

        attr.exiftool?.takeIf { it.isNotEmpty() }?.let { ex ->
            sb.appendLine("## ExifTool Metadata")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, ex)
            sb.appendLine()
        }

        attr.bundleInfo?.takeIf { it.isNotEmpty() }?.let { b ->
            sb.appendLine("## Bundle Info")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, b)
            sb.appendLine()
        }

        val extraAttrs = JsonObject(report.data.attributesRaw.filterKeys { it !in HANDLED_ATTR_KEYS })
        if (extraAttrs.isNotEmpty()) {
            sb.appendLine("## Additional API Data")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, extraAttrs)
            sb.appendLine()
        }

        // 11. Engine Results (Flagged in detail + summary of the rest)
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
            val harmlessCount = remainingEngines.count { it.category == "harmless" }
            val undetectedCount = remainingEngines.count { it.category == "undetected" }
            val unsupportedCount = remainingEngines.count { it.category == "type-unsupported" }
            val otherCount = remainingEngines.size - harmlessCount - undetectedCount - unsupportedCount
            sb.appendLine("### Summary of Remaining Engines (${remainingEngines.size})")
            sb.appendLine()
            sb.appendLine("- **Harmless:** $harmlessCount")
            sb.appendLine("- **Undetected (Clean):** $undetectedCount")
            if (unsupportedCount > 0) sb.appendLine("- **Type Unsupported:** $unsupportedCount")
            if (otherCount > 0) sb.appendLine("- **Timeout / Failure / Other:** $otherCount")
            sb.appendLine()
        }

        return sb.toString()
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
        return "veto-report-$clean.md"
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
            putExtra(Intent.EXTRA_SUBJECT, "Veto Analysis Report: ${label.ifBlank { report.data.id }}")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Markdown report"))
    }

    private fun isDangerousPermission(perm: String): Boolean =
        perm.contains("SMS", true) || perm.contains("CALL", true) ||
            perm.contains("LOCATION", true) || perm.contains("CONTACTS", true) ||
            perm.contains("CAMERA", true) || perm.contains("RECORD_AUDIO", true) ||
            perm.contains("READ_PHONE", true) || perm.contains("STORAGE", true)

    private fun appendJsonObjectMarkdown(
        sb: StringBuilder,
        obj: JsonObject,
        indent: Int = 0,
        depth: Int = 0
    ) {
        val pad = "  ".repeat(indent)
        val maxKeys = 80
        obj.entries.take(maxKeys).forEach { (key, value) ->
            val label = key.replace('_', ' ').replaceFirstChar { it.uppercase() }
            appendJsonNode(sb, pad, label, value, indent, depth)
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
        depth: Int
    ) {
        when (value) {
            is JsonPrimitive -> {
                val text = value.content.ifBlank { "—" }
                sb.appendLine("$pad- **$label:** $text")
            }
            is JsonArray -> {
                val primitives = value.mapNotNull { (it as? JsonPrimitive)?.content }
                when {
                    value.isEmpty() -> sb.appendLine("$pad- **$label:** —")
                    primitives.size == value.size -> {
                        val joined = primitives.take(15).joinToString(", ")
                        val suffix = if (primitives.size > 15) " … (+${primitives.size - 15})" else ""
                        sb.appendLine("$pad- **$label:** $joined$suffix")
                    }
                    depth < 4 -> {
                        sb.appendLine("$pad- **$label (${value.size}):**")
                        val childPad = "  ".repeat(indent + 1)
                        value.take(25).forEachIndexed { idx, el ->
                            appendJsonNode(sb, childPad, "#${idx + 1}", el, indent + 1, depth + 1)
                        }
                        if (value.size > 25) {
                            sb.appendLine("$childPad- … (+${value.size - 25} more)")
                        }
                    }
                    else -> sb.appendLine("$pad- **$label:** ${value.size} entries")
                }
            }
            is JsonObject -> {
                if (value.isEmpty()) {
                    sb.appendLine("$pad- **$label:** —")
                } else if (depth < 4) {
                    sb.appendLine("$pad- **$label:**")
                    appendJsonObjectMarkdown(sb, value, indent + 1, depth + 1)
                } else {
                    sb.appendLine("$pad- **$label:** ${value.size} fields")
                }
            }
        }
    }
}
