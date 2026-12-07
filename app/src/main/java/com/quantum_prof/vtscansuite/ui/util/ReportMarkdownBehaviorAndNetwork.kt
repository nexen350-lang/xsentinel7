package com.quantum_prof.vtscansuite.ui.util

import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.asDisplayString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val NETWORK_ATTR_KEYS = listOf(
    "last_http_response_headers", "last_serving_ip_address",
    "html_meta", "trackers", "network_location"
)

internal val BEHAVIOR_EXTRA_KEYS = listOf(
    "sigma_analysis_results", "crowdsourced_ids_results"
)

private val NETWORK_BEHAVIOR_KEYS = setOf(
    "dns_lookups", "http_conversations", "ip_traffic",
    "tls", "ja3_digests", "memory_pattern_urls", "memory_pattern_domains"
)

private val NETWORK_RELATION_KEYS = setOf(
    "contacted_domains", "contacted_ips", "contacted_urls"
)

private val NOISE_RAW_KEYS = setOf(
    "filecondis", "rawmd5", "dhash", "contenthash"
)

private val HIDDEN_BEHAVIOR_KEYS = setOf(
    "refs", "ref", "signaturematches", "#signaturematches"
)

private val reportDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

private data class MitreTechniqueExport(
    val id: String,
    val severity: String,
    val description: String
)

internal fun appendBehaviorAnalysisSection(
    sb: StringBuilder,
    report: FileReportResponse,
    isUrl: Boolean
) {
    val attr = report.data.attributes
    val rawAttrs = report.data.attributesRaw
    val behaviour = report.data.behaviourSummary

    val nonNetworkBehaviour = behaviour
        ?.filterKeys { it !in NETWORK_BEHAVIOR_KEYS }
        ?.filterValues { !isMarkdownJsonEmpty(it) }
        .orEmpty()
    val extraBehaviourAttrs = BEHAVIOR_EXTRA_KEYS.mapNotNull { key ->
        rawAttrs[key]?.takeIf { !isMarkdownJsonEmpty(it) }?.let { key to it }
    }

    val hasBehavior = attr.sandboxVerdicts.isNotEmpty() ||
        attr.sigmaAnalysisStats != null ||
        attr.crowdsourcedIdsStats != null ||
        extraBehaviourAttrs.isNotEmpty() ||
        nonNetworkBehaviour.isNotEmpty()

    if (isUrl && !hasBehavior) return

    sb.appendLine("## Behavior Analysis")
    sb.appendLine()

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

    val filteredBehaviour = nonNetworkBehaviour
        .filterKeys { key ->
            key != "verdicts" &&
                key != "mitre_attack_techniques" &&
                !isHiddenBehaviorKey(key)
        }
        .mapValues { (_, v) -> sanitizeBehaviorElement(v) }
        .filterValues { !isMarkdownJsonEmpty(it) }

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
            if (!isMarkdownJsonEmpty(sanitized)) {
                appendJsonNode(sb, "", prettifyMarkdownKey(key), sanitized, indent = 0, depth = 0, rawKey = key)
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
    val norm = normalizeMarkdownKey(key)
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
            if (!isMarkdownJsonEmpty(sanitized)) {
                cleaned[key] = sanitized
            }
        }
        JsonObject(cleaned)
    }
    is JsonArray -> JsonArray(el.map(::sanitizeBehaviorElement).filterNot(::isMarkdownJsonEmpty))
    else -> el
}

internal fun appendNetworkAnalysisSection(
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
        ?.filterValues { !isMarkdownJsonEmpty(it) }
        .orEmpty()
    val netRelations = relationships
        ?.filterKeys { it in NETWORK_RELATION_KEYS }
        ?.mapValues { (_, v) -> extractRelationItems(v) }
        ?.filterValues { it.isNotEmpty() }
        .orEmpty()
    val extraNetworkAttrs = NETWORK_ATTR_KEYS.mapNotNull { key ->
        rawAttrs[key]?.takeIf { !isMarkdownJsonEmpty(it) }?.let { key to it }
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
        appendJsonNode(sb, "", prettifyMarkdownKey(key), value, indent = 0, depth = 0, rawKey = key)
    }

    if (netRelations.isNotEmpty()) {
        netRelations.forEach { (key, items) ->
            sb.appendLine("- **${prettifyMarkdownKey(key)} (${items.size}):**")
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

internal fun appendRelationsSection(sb: StringBuilder, relationships: JsonObject?) {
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
        sb.appendLine("### ${prettifyMarkdownKey(key)} (${items.size})")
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

internal fun normalizeMarkdownKey(key: String): String =
    key.lowercase(Locale.US).replace("_", "").replace("-", "").replace(" ", "")

internal fun stripNoiseKeys(map: Map<String, JsonElement>): JsonObject {
    val cleaned = linkedMapOf<String, JsonElement>()
    map.forEach { (key, value) ->
        if (normalizeMarkdownKey(key) in NOISE_RAW_KEYS) return@forEach
        val stripped = stripNoiseElement(value)
        if (!isMarkdownJsonEmpty(stripped)) {
            cleaned[key] = stripped
        }
    }
    return JsonObject(cleaned)
}

private fun stripNoiseElement(el: JsonElement): JsonElement = when (el) {
    is JsonObject -> stripNoiseKeys(el)
    is JsonArray -> JsonArray(el.map { stripNoiseElement(it) }.filterNot { isMarkdownJsonEmpty(it) })
    else -> el
}

internal fun formatReportEpochSeconds(seconds: Long?): String {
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

internal fun formatTimestampPrimitiveIfApplicable(rawKey: String, value: JsonPrimitive): String? {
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

internal fun isMarkdownJsonEmpty(el: JsonElement): Boolean = when (el) {
    is JsonNull -> true
    is JsonArray -> el.isEmpty()
    is JsonObject -> el.isEmpty()
    is JsonPrimitive -> el.content.isBlank()
}

internal fun prettifyMarkdownKey(key: String): String =
    key.replace('_', ' ').replaceFirstChar { it.uppercase() }

internal fun appendJsonObjectMarkdown(
    sb: StringBuilder,
    obj: JsonObject,
    indent: Int = 0,
    depth: Int = 0
) {
    val pad = "  ".repeat(indent)
    val maxKeys = 300
    obj.entries.take(maxKeys).forEach { (key, value) ->
        appendJsonNode(sb, pad, prettifyMarkdownKey(key), value, indent, depth, rawKey = key)
    }
    if (obj.size > maxKeys) {
        sb.appendLine("$pad- … (+${obj.size - maxKeys} more fields)")
    }
}

internal fun appendJsonNode(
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
