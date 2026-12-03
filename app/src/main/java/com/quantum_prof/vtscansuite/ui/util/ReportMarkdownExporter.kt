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
        "Permissions", "RiskIndicator", "certificate"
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
    ) + STATIC_EXTRA_KEYS + NETWORK_ATTR_KEYS + BEHAVIOR_EXTRA_KEYS

    private val exportDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z", Locale.US)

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

        val verdictLabel = when {
            stats.malicious > 0 -> "THREAT DETECTED (Malicious)"
            stats.suspicious > 0 -> "SUSPICIOUS"
            stats.total > 0 -> "NO DETECTIONS (Clean)"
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

        // 5. History & Community Reputation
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

        // 6. Static Analysis (Identity, Hashes, Signature, PE/ELF/Mach-O, ExifTool, Bundle, YARA)
        appendStaticAnalysisSection(sb, report, isUrl)

        // 7. Android Analysis & 8. Permission Analysis
        attr.androguard?.let { ag ->
            val rawAndroguard = rawAttrs["androguard"] as? JsonObject
            appendAndroidAnalysisSection(sb, ag, rawAndroguard)
            appendPermissionAnalysisSection(sb, ag)
        }

        // 9. Behavior Analysis
        appendBehaviorAnalysisSection(sb, report)

        // 10. Network Analysis
        appendNetworkAnalysisSection(sb, report, isUrl)

        // 11. Relations
        appendRelationsSection(sb, report.data.relationships)

        // 12. Remaining raw API attributes (so nothing returned by VirusTotal is ever lost)
        val extraAttrs = JsonObject(rawAttrs.filterKeys { it !in HANDLED_ATTR_KEYS })
        if (extraAttrs.isNotEmpty()) {
            sb.appendLine("## Additional API Data")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, extraAttrs)
            sb.appendLine()
        }

        // 13. Engine Results (Flagged in detail + summary of the rest)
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

        attr.bundleInfo?.takeIf { it.isNotEmpty() }?.let { b ->
            sb.appendLine("### Bundle Info")
            sb.appendLine()
            appendJsonObjectMarkdown(sb, b)
            sb.appendLine()
        }

        if (extraStatic.isNotEmpty()) {
            sb.appendLine("### Binary Format, Packers & Static Indicators")
            sb.appendLine()
            extraStatic.forEach { (key, value) ->
                appendJsonNode(sb, "", prettifyKey(key), value, indent = 0, depth = 0)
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

    private fun appendAndroidAnalysisSection(
        sb: StringBuilder,
        ag: AndroguardInfo,
        rawAndroguard: JsonObject?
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

        ag.certificate?.takeIf { it.isNotEmpty() }?.let { cert ->
            sb.appendLine("- **APK Certificate:**")
            appendJsonObjectMarkdown(sb, cert, indent = 1)
        }

        val extraAndroguard = rawAndroguard
            ?.filterKeys { it !in HANDLED_ANDROGUARD_KEYS }
            ?.filterValues { !isJsonEmpty(it) }
            .orEmpty()
        if (extraAndroguard.isNotEmpty()) {
            sb.appendLine("- **Additional Androguard Details:**")
            appendJsonObjectMarkdown(sb, JsonObject(extraAndroguard), indent = 1)
        }
        sb.appendLine()
    }

    private fun appendComponentList(sb: StringBuilder, label: String, items: List<String>) {
        if (items.isEmpty()) return
        val maxItems = 500
        val shown = items.take(maxItems).joinToString(", ") { "`$it`" }
        val extra = if (items.size > maxItems) " … (+${items.size - maxItems} more)" else ""
        sb.appendLine("- **$label (${items.size}):** $shown$extra")
    }

    private fun appendPermissionAnalysisSection(sb: StringBuilder, ag: AndroguardInfo) {
        val permsMap = ag.permissions?.takeIf { it.isNotEmpty() } ?: return
        val sortedKeys = permsMap.keys.sorted()
        val sensitive = sortedKeys.filter { key -> isDangerousPermission(key, permsMap[key]) }
        val normal = sortedKeys.filterNot { key -> isDangerousPermission(key, permsMap[key]) }

        sb.appendLine("## Permission Analysis")
        sb.appendLine()
        sb.appendLine("- **Total Permissions Requested:** ${sortedKeys.size}")
        sb.appendLine("- **High-Risk / Sensitive Permissions:** ${sensitive.size}")
        sb.appendLine("- **Standard / Other Permissions:** ${normal.size}")
        sb.appendLine()

        if (sensitive.isNotEmpty()) {
            sb.appendLine("### High-Risk / Sensitive Permissions (${sensitive.size})")
            sb.appendLine()
            sensitive.forEach { perm ->
                appendPermissionLine(sb, perm, permsMap[perm], flagged = true)
            }
            sb.appendLine()
        }

        if (normal.isNotEmpty()) {
            sb.appendLine("### Standard / Other Permissions (${normal.size})")
            sb.appendLine()
            normal.forEach { perm ->
                appendPermissionLine(sb, perm, permsMap[perm], flagged = false)
            }
            sb.appendLine()
        }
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
        val status = metaObj?.get("status")?.asDisplayString()?.takeIf { it.isNotBlank() }
        val shortDesc = metaObj?.get("short_description")?.asDisplayString()?.takeIf { it.isNotBlank() }
        val fullDesc = metaObj?.get("full_description")?.asDisplayString()?.takeIf { it.isNotBlank() }

        val badges = buildList {
            if (flagged) add("**[Sensitive]**")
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

    private fun appendBehaviorAnalysisSection(sb: StringBuilder, report: FileReportResponse) {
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

        if (!hasBehavior) return

        sb.appendLine("## Behavior Analysis")
        sb.appendLine()

        if (attr.sandboxVerdicts.isNotEmpty()) {
            sb.appendLine("### Sandbox Verdicts")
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

        if (nonNetworkBehaviour.isNotEmpty()) {
            sb.appendLine("### Observed Sandbox Behavior")
            sb.appendLine()
            val prioritizedKeys = listOf(
                "verdicts", "tags", "mitre_attack_techniques", "signature_matches",
                "processes_created", "processes_terminated", "processes_injected", "processes_tree",
                "command_executions", "files_written", "files_dropped", "files_deleted",
                "files_opened", "files_copied", "files_attribute_changed",
                "registry_keys_set", "registry_keys_opened", "registry_keys_deleted",
                "mutexes_created", "mutexes_opened", "services_created", "services_started",
                "modules_loaded"
            )
            val ordered = buildMap<String, JsonElement> {
                prioritizedKeys.forEach { key ->
                    nonNetworkBehaviour[key]?.let { put(key, it) }
                }
                nonNetworkBehaviour.forEach { (key, value) ->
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
                appendJsonNode(sb, "", prettifyKey(key), value, indent = 0, depth = 0)
            }
            sb.appendLine()
        }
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
            appendJsonNode(sb, "", prettifyKey(key), value, indent = 0, depth = 0)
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
            appendJsonNode(sb, pad, prettifyKey(key), value, indent, depth)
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
            is JsonNull -> sb.appendLine("$pad- **$label:** —")
            is JsonPrimitive -> {
                val text = value.content.ifBlank { "—" }
                sb.appendLine("$pad- **$label:** $text")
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
                            appendJsonNode(sb, childPad, "#${idx + 1}", el, indent + 1, depth + 1)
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
