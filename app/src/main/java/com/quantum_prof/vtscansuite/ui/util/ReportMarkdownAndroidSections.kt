package com.quantum_prof.vtscansuite.ui.util

import com.quantum_prof.vtscansuite.data.model.AndroguardInfo
import com.quantum_prof.vtscansuite.data.model.asDisplayString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private val HANDLED_ANDROGUARD_KEYS = setOf(
    "Package", "main_activity", "internal_version", "MinSdkVersion", "TargetSdkVersion",
    "Activities", "Services", "Receivers", "Providers", "Libraries",
    "Permissions", "RiskIndicator", "certificate",
    "permission_details", "Permission_details", "PermissionDetails"
)

private const val UNKNOWN_ANDROID_REF_DESC = "Unknown permission from android reference"

internal fun appendAndroidAnalysisSection(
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
                !normalizeMarkdownKey(key).contains("permissiondetail")
        }
        ?.filterValues { !isMarkdownJsonEmpty(it) }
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
    val remainingCert = cert.filterKeys { normalizeMarkdownKey(it) !in handledNorm }
        .filterValues { !isMarkdownJsonEmpty(it) }
    if (remainingCert.isNotEmpty()) {
        appendJsonObjectMarkdown(sb, JsonObject(remainingCert))
    }
    sb.appendLine()
}

private fun findCaseInsensitive(obj: JsonObject, vararg candidates: String): JsonElement? {
    for (candidate in candidates) {
        obj[candidate]?.let { return it }
    }
    val normCandidates = candidates.map(::normalizeMarkdownKey).toSet()
    return obj.entries.firstOrNull { (k, _) -> normalizeMarkdownKey(k) in normCandidates }?.value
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

internal fun appendPermissionAnalysisSection(
    sb: StringBuilder,
    ag: AndroguardInfo,
    rawAndroguard: JsonObject?
) {
    val permsMap = ag.permissions.orEmpty()
    val detailFallback = rawAndroguard?.let(::findPermissionDetailsObject).orEmpty()
    val allKeys = (permsMap.keys + detailFallback.keys).distinct().sorted()
    if (allKeys.isEmpty()) return

    val metaFor: (String) -> JsonElement? = { key -> permsMap[key] ?: detailFallback[key] }

    val dangerous = allKeys.filter { key -> isDangerousMarkdownPermission(key, metaFor(key)) }
    val normal = allKeys.filterNot { key -> isDangerousMarkdownPermission(key, metaFor(key)) }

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

internal fun findPermissionDetailsObject(rawAndroguard: JsonObject): JsonObject? {
    return rawAndroguard.entries
        .firstOrNull { (k, v) -> normalizeMarkdownKey(k) == "permissiondetails" && v is JsonObject }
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

internal fun isDangerousMarkdownPermission(perm: String, meta: JsonElement?): Boolean {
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
