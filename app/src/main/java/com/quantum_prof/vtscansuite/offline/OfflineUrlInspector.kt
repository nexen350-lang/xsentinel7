package com.quantum_prof.vtscansuite.offline

import com.quantum_prof.vtscansuite.scan.ScanTargetClassifier
import java.net.URI
import java.net.URLDecoder
import java.util.Base64
import java.util.Locale

enum class OfflineRiskLevel(val label: String) {
    LOW("Low risk"),
    MODERATE("Moderate risk"),
    HIGH("High risk")
}

data class UrlFinding(
    val title: String,
    val detail: String,
    val severity: OfflineRiskLevel
)

data class UrlInspectionResult(
    val original: String,
    val normalized: String,
    val cleanedUrl: String,
    val defangedUrl: String = "",
    val removedTrackers: List<String>,
    val scheme: String,
    val host: String,
    val port: Int?,
    val path: String,
    val fragment: String? = null,
    val decodedParams: List<Pair<String, String>>,
    val embeddedUrls: List<String> = emptyList(),
    val riskLevel: OfflineRiskLevel,
    val findings: List<UrlFinding>
)

/**
 * Pure JVM offline URL risk inspector, defanger/refanger, JWT decoder, and tracking-parameter cleaner.
 * Never opens network connections.
 */
object OfflineUrlInspector {

    private val TRACKING_PARAM_PREFIXES = listOf("utm_", "mc_", "oly_", "hsa_", "_hs", "pk_", "mtm_", "sc_")
    private val TRACKING_PARAMS = setOf(
        "fbclid", "gclid", "gbraid", "wbraid", "dclid", "yclid", "msclkid",
        "twclid", "ttclid", "li_fat_id", "igshid", "igsh", "si", "spm",
        "ref_src", "ref_url", "mkt_tok", "vero_id", "wickedid", "rb_clickid",
        "s_kwcid", "guccounter", "guce_referrer", "guce_referrer_sig", "scid",
        "icid", "trk", "tracking_id", "fb_action_ids", "fb_action_types",
        "feature", "share_id", "mibextid", "s", "t", "_r", "_t", "ref",
        "source", "srsltid", "ck_subscriber_id", "ml_subscriber"
    )
    private val AGGRESSIVE_REFERRAL_PARAMS = setOf(
        "tag", "aff", "affiliate", "campaign", "medium", "src", "origin", "from", "channel"
    )

    private val SHORTENER_HOSTS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly",
        "cutt.ly", "rb.gy", "shorturl.at", "rebrand.ly", "lnkd.in", "s.id",
        "t.ly", "tiny.cc", "bl.ink", "v.gd", "adf.ly", "shorte.st"
    )

    private val RISKY_EXTENSIONS = setOf(
        "apk", "xapk", "apks", "exe", "msi", "bat", "cmd", "ps1", "vbs",
        "scr", "pif", "com", "jar", "dex", "sh", "dmg", "pkg", "deb", "hta"
    )

    private val PHISHING_KEYWORDS = setOf(
        "login", "signin", "verify", "verification", "secure", "account",
        "update", "password", "wallet", "suspend", "confirm", "unlock", "bonus"
    )

    private val IPV4_REGEX = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")
    private val BASE64_CANDIDATE_REGEX = Regex("^[A-Za-z0-9+/=_-]{16,}$")

    fun refang(raw: String): String = raw.trim()
        .replace("hxxps://", "https://", ignoreCase = true)
        .replace("hxxp://", "http://", ignoreCase = true)
        .replace("fxp://", "ftp://", ignoreCase = true)
        .replace("[.]", ".")
        .replace("(.)", ".")
        .replace("[:]", ":")
        .replace("[dot]", ".", ignoreCase = true)

    fun defang(url: String): String {
        val trimmed = url.trim()
        val withScheme = trimmed
            .replaceFirst(Regex("^https://", RegexOption.IGNORE_CASE), "hxxps://")
            .replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "hxxp://")
        val schemeSplit = withScheme.indexOf("://")
        return if (schemeSplit >= 0) {
            val prefix = withScheme.substring(0, schemeSplit + 3)
            val rest = withScheme.substring(schemeSplit + 3)
            val hostEnd = rest.indexOfAny(charArrayOf('/', '?', '#')).let { if (it < 0) rest.length else it }
            val host = rest.substring(0, hostEnd).replace(".", "[.]")
            prefix + host + rest.substring(hostEnd)
        } else {
            withScheme.replace(".", "[.]")
        }
    }

    fun inspect(
        rawInput: String,
        extraTrackingParams: Set<String> = emptySet(),
        aggressiveClean: Boolean = false
    ): UrlInspectionResult {
        val original = rawInput.trim()
        val refanged = refang(original)
        val normalized = ScanTargetClassifier.normalizeUrl(refanged)
        val findings = mutableListOf<UrlFinding>()
        if (refanged != original) {
            findings += UrlFinding(
                title = "Refanged defanged URL",
                detail = "Input used defanged notation (e.g. hxxps / [.]) and was restored for inspection.",
                severity = OfflineRiskLevel.LOW
            )
        }

        val parsed = runCatching { URI(normalized) }.getOrNull()
        val rawAuthority = extractRawAuthority(normalized)
        val hasUserInfoAt = rawAuthority.contains('@')
        val scheme = (parsed?.scheme ?: normalized.substringBefore("://", "https")).lowercase(Locale.US)
        val host = (parsed?.host ?: rawAuthority.substringAfterLast('@').substringBefore(':'))
            .trim()
            .trimStart('[')
            .trimEnd(']')
            .lowercase(Locale.US)
        val port = parsed?.port?.takeIf { it > 0 } ?: extractRawPort(rawAuthority)
        val path = parsed?.rawPath ?: normalized.substringAfter("://", "")
            .substringAfter('/', missingDelimiterValue = "")
            .substringBefore('?')
            .substringBefore('#')
            .let { if (it.isEmpty()) "/" else "/$it" }
        val rawQuery = parsed?.rawQuery ?: normalized.substringAfter('?', missingDelimiterValue = "")
            .substringBefore('#')
            .takeIf { it.isNotEmpty() }
        val rawFragment = parsed?.rawFragment ?: normalized.substringAfter('#', missingDelimiterValue = "")
            .takeIf { it.isNotEmpty() }

        // 1. Userinfo '@' authority trick
        if (hasUserInfoAt) {
            val fakePart = rawAuthority.substringBeforeLast('@')
            findings += UrlFinding(
                title = "Deceptive '@' authority trick",
                detail = "Text before '@' (\"$fakePart\") is ignored by browsers; real destination is \"$host\".",
                severity = OfflineRiskLevel.HIGH
            )
        }

        // 2. Punycode / IDN homograph checks
        if (host.contains("xn--")) {
            findings += UrlFinding(
                title = "Punycode / IDN domain detected",
                detail = "Host \"$host\" uses encoded international characters, sometimes used to imitate trusted domains.",
                severity = OfflineRiskLevel.HIGH
            )
        }
        if (host.any { it.code > 127 }) {
            val hasLatin = host.any { it in 'a'..'z' }
            val hasCyrillic = host.any { it.code in 0x0400..0x04FF }
            val hasGreek = host.any { it.code in 0x0370..0x03FF }
            if (hasLatin && (hasCyrillic || hasGreek)) {
                findings += UrlFinding(
                    title = "Mixed-script homograph spoofing",
                    detail = "Host mixes Latin with Cyrillic or Greek characters that look identical to normal letters.",
                    severity = OfflineRiskLevel.HIGH
                )
            } else {
                findings += UrlFinding(
                    title = "Non-ASCII characters in host",
                    detail = "Verify the internationalized domain spelling carefully before opening.",
                    severity = OfflineRiskLevel.MODERATE
                )
            }
        }

        // 3. Direct IP address host
        if (isDirectIpHost(host)) {
            findings += UrlFinding(
                title = "Direct IP address host",
                detail = "Links pointing directly to an IP ($host) instead of a domain are common in phishing and malware staging.",
                severity = OfflineRiskLevel.HIGH
            )
        }

        // 4. Insecure HTTP scheme
        if (scheme == "http") {
            findings += UrlFinding(
                title = "Unencrypted HTTP connection",
                detail = "Traffic over http:// is not encrypted and can be intercepted or modified in transit.",
                severity = OfflineRiskLevel.MODERATE
            )
        } else if (scheme != "https") {
            findings += UrlFinding(
                title = "Unusual URL scheme ($scheme:)",
                detail = "Scheme \"$scheme\" is not standard HTTPS web traffic.",
                severity = OfflineRiskLevel.MODERATE
            )
        }

        // 5. Unusual port
        if (port != null && port != 80 && port != 443) {
            findings += UrlFinding(
                title = "Non-standard port ($port)",
                detail = "Standard web sites use port 80 or 443. Custom ports may indicate temporary or staging servers.",
                severity = OfflineRiskLevel.MODERATE
            )
        }

        // 6. URL shortener
        val cleanHost = host.removePrefix("www.")
        if (cleanHost in SHORTENER_HOSTS) {
            findings += UrlFinding(
                title = "Shortened link",
                detail = "\"$cleanHost\" hides the final destination until followed. Avoid opening blindly.",
                severity = OfflineRiskLevel.MODERATE
            )
        }

        // 7. Excessive subdomains
        val labelCount = host.split('.').count { it.isNotEmpty() }
        if (!isDirectIpHost(host) && labelCount >= 5) {
            findings += UrlFinding(
                title = "Deeply nested subdomains ($labelCount labels)",
                detail = "Attackers often stack subdomains (e.g. paypal.com.verify.evil.xyz) to disguise the root domain.",
                severity = OfflineRiskLevel.MODERATE
            )
        }

        // 8. Risky file extension & double extension in path
        val fileSegment = path.substringAfterLast('/').substringBefore(';')
        val ext = fileSegment.substringAfterLast('.', missingDelimiterValue = "").lowercase(Locale.US)
        if (ext in RISKY_EXTENSIONS) {
            findings += UrlFinding(
                title = "Risky download extension (.$ext)",
                detail = "The link path ends with an executable or script file (\"$fileSegment\").",
                severity = OfflineRiskLevel.HIGH
            )
            val beforeExt = fileSegment.substringBeforeLast('.')
            if (beforeExt.contains('.')) {
                findings += UrlFinding(
                    title = "Double extension in link path",
                    detail = "\"$fileSegment\" may disguise an executable as a harmless document or image.",
                    severity = OfflineRiskLevel.HIGH
                )
            }
        }

        // 9. Phishing keyword heuristic (when paired with subdomains/HTTP/IP/non-standard port)
        val combinedLower = (host + path).lowercase(Locale.US)
        val matchedKeywords = PHISHING_KEYWORDS.filter { combinedLower.contains(it) }
        if (matchedKeywords.isNotEmpty() &&
            (scheme == "http" || isDirectIpHost(host) || labelCount >= 4 || hasUserInfoAt || host.contains("xn--"))
        ) {
            findings += UrlFinding(
                title = "Sensitive credential keywords",
                detail = "Combined with unusual URL traits, keywords (${matchedKeywords.take(3).joinToString(", ")}) often indicate phishing.",
                severity = OfflineRiskLevel.MODERATE
            )
        }

        // 10. Query parsing: clean tracking parameters + inspect encoded/Base64/JWT values
        val removedTrackers = mutableListOf<String>()
        val keptQueryParts = mutableListOf<String>()
        val decodedParams = mutableListOf<Pair<String, String>>()
        val embeddedUrls = mutableListOf<String>()

        if (!rawQuery.isNullOrBlank()) {
            val parts = rawQuery.split('&').filter { it.isNotEmpty() }
            for (part in parts) {
                val rawKey = part.substringBefore('=')
                val rawVal = if (part.contains('=')) part.substringAfter('=') else ""
                val keyDecoded = safeUrlDecode(rawKey)
                val valDecoded = safeUrlDecode(rawVal)
                decodedParams += keyDecoded to valDecoded

                if (isTrackingParam(keyDecoded, extraTrackingParams, aggressiveClean)) {
                    removedTrackers += keyDecoded
                } else {
                    keptQueryParts += part
                }

                // Check for nested redirect URL, JWT, or Base64 payload
                if (valDecoded.startsWith("http://", ignoreCase = true) ||
                    valDecoded.startsWith("https://", ignoreCase = true)
                ) {
                    embeddedUrls += valDecoded
                    findings += UrlFinding(
                        title = "Embedded redirect URL in parameter \"$keyDecoded\"",
                        detail = valDecoded.take(120),
                        severity = OfflineRiskLevel.MODERATE
                    )
                } else {
                    val jwtSummary = tryDecodeJwt(valDecoded)
                    if (jwtSummary != null) {
                        findings += UrlFinding(
                            title = "JWT token found in parameter \"$keyDecoded\"",
                            detail = jwtSummary,
                            severity = OfflineRiskLevel.MODERATE
                        )
                    } else {
                        tryDecodeBase64Text(valDecoded)?.let { decodedB64 ->
                            findings += UrlFinding(
                                title = "Base64-encoded value in \"$keyDecoded\"",
                                detail = "Decodes to: \"${decodedB64.take(100)}\"",
                                severity = OfflineRiskLevel.LOW
                            )
                        }
                    }
                }
            }
        }

        if (removedTrackers.isNotEmpty()) {
            findings += UrlFinding(
                title = "Removed ${removedTrackers.size} tracking parameter(s)",
                detail = removedTrackers.distinct().joinToString(", "),
                severity = OfflineRiskLevel.LOW
            )
        }

        val cleanedUrl = buildCleanedUrl(normalized, keptQueryParts, rawFragment)
        val riskLevel = when {
            findings.any { it.severity == OfflineRiskLevel.HIGH } -> OfflineRiskLevel.HIGH
            findings.any { it.severity == OfflineRiskLevel.MODERATE } -> OfflineRiskLevel.MODERATE
            else -> OfflineRiskLevel.LOW
        }

        return UrlInspectionResult(
            original = original,
            normalized = normalized,
            cleanedUrl = cleanedUrl,
            defangedUrl = defang(cleanedUrl),
            removedTrackers = removedTrackers.distinct(),
            scheme = scheme,
            host = host,
            port = port,
            path = path,
            fragment = rawFragment,
            decodedParams = decodedParams,
            embeddedUrls = embeddedUrls.distinct(),
            riskLevel = riskLevel,
            findings = findings.sortedByDescending { it.severity.ordinal }
        )
    }

    private fun isTrackingParam(
        key: String,
        extraTrackingParams: Set<String> = emptySet(),
        aggressiveClean: Boolean = false
    ): Boolean {
        val lower = key.lowercase(Locale.US)
        return lower in TRACKING_PARAMS ||
            lower in extraTrackingParams ||
            (aggressiveClean && lower in AGGRESSIVE_REFERRAL_PARAMS) ||
            TRACKING_PARAM_PREFIXES.any { lower.startsWith(it) }
    }

    private fun tryDecodeJwt(value: String): String? {
        val segments = value.split('.')
        if (segments.size != 3) return null
        if (segments[0].length < 4 || segments[1].length < 4) return null
        if (!segments[0].startsWith("eyJ")) return null
        if (!segments[2].all { it.isLetterOrDigit() || it == '-' || it == '_' || it == '=' }) return null
        val header = decodeBase64UrlJson(segments[0]) ?: return null
        val payload = decodeBase64UrlJson(segments[1]) ?: return null
        if (!header.startsWith("{") || !payload.startsWith("{")) return null
        return "Header: ${header.take(80)} · Payload: ${payload.take(140)}"
    }

    private fun decodeBase64UrlJson(segment: String): String? {
        val std = segment.replace('-', '+').replace('_', '/')
        val padded = when (std.length % 4) {
            2 -> "$std=="
            3 -> "$std="
            else -> std
        }
        val bytes = runCatching { Base64.getDecoder().decode(padded) }.getOrNull() ?: return null
        return String(bytes, Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
    }

    private fun isDirectIpHost(host: String): Boolean {
        if (host.contains(':') && host.all { it.isDigit() || it in 'a'..'f' || it == ':' }) return true
        val match = IPV4_REGEX.matchEntire(host) ?: return false
        return match.groupValues.drop(1).all { part ->
            part.toIntOrNull()?.let { it in 0..255 } == true
        }
    }

    private fun extractRawAuthority(normalized: String): String {
        val afterScheme = normalized.substringAfter("://", normalized)
        return afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
    }

    private fun extractRawPort(authority: String): Int? {
        val hostPort = authority.substringAfterLast('@')
        if (hostPort.startsWith('[')) {
            val afterBracket = hostPort.substringAfter(']', "")
            return afterBracket.removePrefix(":").toIntOrNull()?.takeIf { it in 1..65535 }
        }
        if (!hostPort.contains(':')) return null
        return hostPort.substringAfterLast(':').toIntOrNull()?.takeIf { it in 1..65535 }
    }

    private fun safeUrlDecode(raw: String): String =
        runCatching { URLDecoder.decode(raw, Charsets.UTF_8.name()) }.getOrDefault(raw)

    private fun tryDecodeBase64Text(value: String): String? {
        if (value.length < 16 || !BASE64_CANDIDATE_REGEX.matches(value)) return null
        val normalized = value.replace('-', '+').replace('_', '/')
        val padded = when (normalized.length % 4) {
            2 -> "$normalized=="
            3 -> "$normalized="
            else -> normalized
        }
        val decoded = runCatching { Base64.getDecoder().decode(padded) }.getOrNull() ?: return null
        if (decoded.size < 8) return null
        val printableCount = decoded.count { b ->
            val c = b.toInt() and 0xFF
            c in 32..126 || c == 9 || c == 10 || c == 13
        }
        if (printableCount.toFloat() / decoded.size < 0.9f) return null
        return String(decoded, Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
    }

    private fun buildCleanedUrl(
        normalized: String,
        keptQueryParts: List<String>,
        rawFragment: String?
    ): String {
        val base = normalized.substringBefore('?').substringBefore('#')
        val sb = StringBuilder(base)
        if (keptQueryParts.isNotEmpty()) {
            sb.append('?').append(keptQueryParts.joinToString("&"))
        }
        if (!rawFragment.isNullOrEmpty()) {
            sb.append('#').append(rawFragment)
        }
        return sb.toString()
    }
}
