package com.quantum_prof.vtscansuite.scan

import java.util.Base64
import java.util.Locale

enum class ScanTargetType {
    HASH,
    IP,
    DOMAIN,
    URL
}

data class ClassifiedTarget(
    val type: ScanTargetType,
    val normalized: String
)

object ScanTargetClassifier {
    private val HASH_REGEX = Regex("^[0-9a-fA-F]{32}$|^[0-9a-fA-F]{40}$|^[0-9a-fA-F]{64}$")
    private val IPV4_REGEX = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")
    private val IPV6_REGEX = Regex("^[0-9a-fA-F:]+$")
    private val DOMAIN_REGEX = Regex("^(?=.{1,253}$)(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}$")
    private val EXPLICIT_URL_REGEX = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)
    private val BARE_URL_REGEX = Regex("""^(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,63}(?::\d{1,5})?(?:/[^\s]*)?$""")

    fun classify(raw: String): ClassifiedTarget? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        if (HASH_REGEX.matches(trimmed)) {
            return ClassifiedTarget(ScanTargetType.HASH, trimmed.lowercase(Locale.US))
        }

        val ipv4Match = IPV4_REGEX.matchEntire(trimmed)
        if (ipv4Match != null) {
            val validOctets = ipv4Match.groupValues.drop(1).all { part ->
                part.toIntOrNull()?.let { it in 0..255 } == true
            }
            if (validOctets) {
                return ClassifiedTarget(ScanTargetType.IP, trimmed)
            }
        }

        if (!trimmed.contains("://") && trimmed.contains(':') &&
            !trimmed.contains('/') && IPV6_REGEX.matches(trimmed) &&
            trimmed.count { it == ':' } >= 2
        ) {
            return ClassifiedTarget(ScanTargetType.IP, trimmed.lowercase(Locale.US))
        }

        if (!trimmed.contains("://") && !trimmed.contains('/') &&
            !trimmed.contains(' ') && DOMAIN_REGEX.matches(trimmed)
        ) {
            return ClassifiedTarget(ScanTargetType.DOMAIN, trimmed.lowercase(Locale.US))
        }

        return ClassifiedTarget(ScanTargetType.URL, trimmed)
    }

    /**
     * Detects a scannable IOC (hash, IP, domain, or URL) from clipboard or shared text
     * without treating arbitrary plain-text sentences as URLs.
     */
    fun detectExternalTarget(raw: String?): ClassifiedTarget? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (HASH_REGEX.matches(trimmed) ||
            isValidIpv4(trimmed) ||
            (!trimmed.contains("://") && trimmed.contains(':') && !trimmed.contains('/') &&
                IPV6_REGEX.matches(trimmed) && trimmed.count { it == ':' } >= 2) ||
            (!trimmed.contains("://") && !trimmed.contains('/') && !trimmed.contains(' ') &&
                DOMAIN_REGEX.matches(trimmed))
        ) {
            return classify(trimmed)
        }

        EXPLICIT_URL_REGEX.find(trimmed)?.value?.let { found ->
            val cleaned = found.trimEnd('.', ',', ';', ')', ']', '>')
            return ClassifiedTarget(ScanTargetType.URL, cleaned)
        }

        if (!trimmed.contains(' ') && BARE_URL_REGEX.matches(trimmed)) {
            return ClassifiedTarget(ScanTargetType.URL, trimmed)
        }

        return null
    }

    private fun isValidIpv4(value: String): Boolean {
        val match = IPV4_REGEX.matchEntire(value) ?: return false
        return match.groupValues.drop(1).all { part ->
            part.toIntOrNull()?.let { it in 0..255 } == true
        }
    }

    fun normalizeUrl(url: String): String {
        val trimmed = url.trim()
        return when {
            trimmed.startsWith("https://", ignoreCase = true) ->
                "https://" + trimmed.substring(8)
            trimmed.startsWith("http://", ignoreCase = true) ->
                "http://" + trimmed.substring(7)
            else -> "https://$trimmed"
        }
    }

    fun urlVariants(rawUrl: String): List<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return emptyList()
        val primary = normalizeUrl(trimmed)
        val hasScheme = trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        return if (hasScheme) {
            listOf(primary)
        } else {
            listOf(primary, "http://$trimmed")
        }
    }

    fun vtUrlId(url: String): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(url.toByteArray(Charsets.UTF_8))

    fun vtGuiUrl(type: String, id: String): String {
        val segment = when (type.lowercase(Locale.US)) {
            "ip_address", "ip-address", "ip" -> "ip-address"
            "domain" -> "domain"
            "url" -> "url"
            else -> "file"
        }
        return "https://www.virustotal.com/gui/$segment/$id"
    }
}
