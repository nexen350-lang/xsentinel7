package com.quantum_prof.vtscansuite.scan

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
}
