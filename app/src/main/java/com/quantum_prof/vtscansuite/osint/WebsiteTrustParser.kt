package com.quantum_prof.vtscansuite.osint

import com.quantum_prof.vtscansuite.offline.OfflineRiskLevel
import com.quantum_prof.vtscansuite.offline.UrlInspectionResult
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class TrustVerdict(val label: String) {
    TRUSTED("Likely Safe"),
    CAUTION("Use Caution"),
    SUSPICIOUS("Suspicious"),
    UNREACHABLE("Unreachable")
}

enum class DomainRoleHint(val label: String) {
    NORMAL("General Website"),
    TRACKER("Tracking / Telemetry"),
    AD_NETWORK("Ads / Marketing"),
    PUSH_CRASH("Analytics / Crash SDK"),
    CDN_INFRA("CDN / Cloud Infrastructure"),
    EMAIL_INFRA("Mail Infrastructure")
}

data class RedirectHop(
    val url: String,
    val statusCode: Int,
    val location: String? = null,
    val note: String? = null
)

data class RdapInfo(
    val registrableDomain: String,
    val registrar: String? = null,
    val createdDateIso: String? = null,
    val expiresDateIso: String? = null,
    val updatedDateIso: String? = null,
    val ageDays: Long? = null,
    val daysUntilExpiry: Long? = null,
    val statuses: List<String> = emptyList(),
    val abuseEmail: String? = null,
    val nameservers: List<String> = emptyList()
)

data class DnsSummary(
    val aRecords: List<String> = emptyList(),
    val aaaaRecords: List<String> = emptyList(),
    val cnameRecords: List<String> = emptyList(),
    val mxRecords: List<String> = emptyList(),
    val nsRecords: List<String> = emptyList(),
    val txtRecords: List<String> = emptyList(),
    val spfRecord: String? = null,
    val dmarcRecord: String? = null
) {
    val hasIp: Boolean get() = aRecords.isNotEmpty() || aaaaRecords.isNotEmpty()
    val hasEmailAuth: Boolean get() = !spfRecord.isNullOrBlank() || !dmarcRecord.isNullOrBlank()
}

enum class SecurityDnsStatus(val label: String) {
    ALLOWED("Allowed"),
    BLOCKED("Blocked"),
    UNAVAILABLE("No data")
}

data class SecurityDnsCheck(
    val provider: String,
    val category: String,
    val status: SecurityDnsStatus,
    val detail: String = "",
    val isMalwareFilter: Boolean = true
)

data class IpIntelInfo(
    val ip: String,
    val org: String? = null,
    val isp: String? = null,
    val asn: String? = null,
    val country: String? = null,
    val countryCode: String? = null,
    val city: String? = null,
    val sourceLabel: String = ""
)

data class InternetDbSummary(
    val ip: String,
    val ports: List<Int> = emptyList(),
    val hostnames: List<String> = emptyList(),
    val cpes: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val vulns: List<String> = emptyList()
)

data class TlsCertInfo(
    val commonName: String,
    val issuer: String,
    val protocol: String,
    val cipherSuite: String,
    val sans: List<String> = emptyList(),
    val validFromMs: Long = 0L,
    val validUntilMs: Long = 0L,
    val daysRemaining: Long = 0L,
    val isChainTrusted: Boolean = true,
    val isExpired: Boolean = false,
    val isSelfSigned: Boolean = false,
    val isHostnameMismatch: Boolean = false,
    val verificationNote: String? = null
)

data class HttpHeaderAudit(
    val finalUrl: String,
    val statusCode: Int,
    val server: String? = null,
    val pageTitle: String? = null,
    val hasHsts: Boolean = false,
    val hasCsp: Boolean = false,
    val hasXFrameOptions: Boolean = false,
    val hasXContentTypeOptions: Boolean = false,
    val hasReferrerPolicy: Boolean = false,
    val redirectChain: List<RedirectHop> = emptyList(),
    val cleartextBlocked: Boolean = false
) {
    val securityHeaderCount: Int
        get() = listOf(hasHsts, hasCsp, hasXFrameOptions, hasXContentTypeOptions, hasReferrerPolicy).count { it }
}

data class TrustSignal(
    val title: String,
    val detail: String,
    val severity: OfflineRiskLevel,
    val scoreDelta: Int = 0
)

data class WebsiteTrustReport(
    val input: String,
    val queryHost: String,
    val registrableDomain: String,
    val trustScore: Int,
    val verdict: TrustVerdict,
    val domainRole: DomainRoleHint,
    val domainRoleReason: String,
    val nextDnsAdvice: String,
    val signals: List<TrustSignal>,
    val offlineInspection: UrlInspectionResult,
    val dns: DnsSummary?,
    val rdap: RdapInfo?,
    val ipIntel: IpIntelInfo?,
    val internetDb: InternetDbSummary?,
    val tls: TlsCertInfo?,
    val httpAudit: HttpHeaderAudit?,
    val securityDnsChecks: List<SecurityDnsCheck> = emptyList(),
    val partialNotes: List<String>,
    val checkedAtMs: Long,
    val durationMs: Long
)

/**
 * Pure-JVM helpers for Website Trust Check: registrable domain parsing, NextDNS role
 * classification, safe IP checks, HTML title extraction, transparent trust scoring,
 * and Markdown report export. Zero Android dependencies.
 */
object WebsiteTrustParser {

    private val MULTI_PART_PUBLIC_SUFFIXES = setOf(
        "co.uk", "org.uk", "ac.uk", "gov.uk", "net.uk",
        "com.eg", "edu.eg", "gov.eg", "net.eg", "org.eg",
        "com.sa", "net.sa", "org.sa", "edu.sa", "gov.sa",
        "com.ae", "net.ae", "org.ae", "co.ae",
        "com.au", "net.au", "org.au", "edu.au", "gov.au",
        "co.jp", "ne.jp", "or.jp", "ac.jp",
        "com.br", "net.br", "org.br",
        "co.in", "net.in", "org.in", "gov.in",
        "co.nz", "co.za", "com.mx", "com.tr", "com.sg", "com.hk", "com.cn"
    )

    private val TRACKER_SUBDOMAIN_TOKENS = listOf(
        "telemetry", "metrics", "tracking", "tracker", "track", "beacon",
        "events", "event", "collector", "collect", "stats", "stat",
        "logger", "logging", "logs", "log", "ping", "pixel", "report",
        "diagnostics", "diag", "measurement", "app-measurement", "graph",
        "t.", "tr.", "m.", "b."
    )

    private val AD_SUBDOMAIN_TOKENS = listOf(
        "ads", "adservice", "adserver", "adtech", "doubleclick", "googlesyndication",
        "admob", "adsense", "pubads", "pagead", "bid", "rtb", "ssp", "dsp",
        "marketing", "promo", "affiliate", "taboola", "outbrain", "criteo",
        "applovin", "ironsrc", "unityads", "vungle", "mopub", "mintegral"
    )

    private val ANALYTICS_CRASH_TOKENS = listOf(
        "analytics", "crashlytics", "sentry", "bugsnag", "datadog", "mixpanel",
        "amplitude", "segment", "branch", "appsflyer", "adjust", "braze",
        "onesignal", "firebase", "flurry", "hotjar", "fullstory", "clarity",
        "newrelic", "dynatrace", "umami", "plausible", "matomo"
    )

    private val CDN_INFRA_TOKENS = listOf(
        "cloudflare", "cloudfront", "fastly", "akamai", "akamaiedge", "edgesuite",
        "edgekey", "azureedge", "azurefd", "googleusercontent", "gstatic",
        "jsdelivr", "unpkg", "cdnjs", "bunnycdn", "b-cdn", "vercel", "netlify",
        "shopify", "amazonaws", "digitaloceanspaces", "nextdns"
    )

    private val EMAIL_TOKENS = listOf(
        "mail.", "smtp.", "imap.", "pop.", "mx.", "webmail.", "sendgrid",
        "mailgun", "mandrill", "sparkpost", "postmark", "amazonses"
    )

    private val IPV4_REGEX = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")
    private val TITLE_REGEX = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    fun extractRegistrableDomain(rawHost: String): String {
        val host = rawHost.trim().trimEnd('.').lowercase(Locale.US)
        if (host.isEmpty() || isIpv4(host) || host.contains(':')) return host
        val labels = host.split('.').filter { it.isNotEmpty() }
        if (labels.size <= 2) return labels.joinToString(".")
        val lastTwo = "${labels[labels.size - 2]}.${labels.last()}"
        return if (lastTwo in MULTI_PART_PUBLIC_SUFFIXES && labels.size >= 3) {
            "${labels[labels.size - 3]}.$lastTwo"
        } else {
            lastTwo
        }
    }

    fun isIpv4(host: String): Boolean {
        val m = IPV4_REGEX.matchEntire(host.trim()) ?: return false
        return m.groupValues.drop(1).all { part -> part.toIntOrNull()?.let { it in 0..255 } == true }
    }

    fun isPrivateOrReservedHost(rawHost: String): Boolean {
        val host = rawHost.trim().trimStart('[').trimEnd(']').lowercase(Locale.US)
        if (host.isEmpty()) return true
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return true
        if (host == "::1" || host == "::" || host.startsWith("fe80:") || host.startsWith("fc") || host.startsWith("fd")) {
            return true
        }
        val m = IPV4_REGEX.matchEntire(host) ?: return false
        val octets = m.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
        if (octets.size != 4 || octets.any { it !in 0..255 }) return true
        val (a, b) = octets[0] to octets[1]
        return a == 0 ||
            a == 10 ||
            a == 127 ||
            (a == 169 && b == 254) ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168) ||
            (a == 100 && b in 64..127)
    }

    fun classifyDomainRole(
        host: String,
        cnames: List<String>
    ): Pair<DomainRoleHint, String> {
        val lowerHost = host.lowercase(Locale.US)
        val combined = (listOf(lowerHost) + cnames.map { it.lowercase(Locale.US) })
        val labelTokens = combined.flatMap { it.split('.', '-', '_') }
            .filter { it.isNotEmpty() }
            .toSet()

        fun matchesList(tokens: List<String>): String? {
            for (t in tokens) {
                if (t.endsWith('.')) {
                    if (combined.any { it.startsWith(t) }) return t.trimEnd('.')
                } else if (t in labelTokens || combined.any { it.contains(t) && t.length >= 5 }) {
                    return t
                }
            }
            return null
        }

        matchesList(AD_SUBDOMAIN_TOKENS)?.let { hit ->
            return DomainRoleHint.AD_NETWORK to "Matched advertising pattern \"$hit\""
        }
        matchesList(TRACKER_SUBDOMAIN_TOKENS)?.let { hit ->
            return DomainRoleHint.TRACKER to "Matched telemetry/tracking pattern \"$hit\""
        }
        matchesList(ANALYTICS_CRASH_TOKENS)?.let { hit ->
            return DomainRoleHint.PUSH_CRASH to "Matched analytics/crash SDK \"$hit\""
        }
        matchesList(EMAIL_TOKENS)?.let { hit ->
            return DomainRoleHint.EMAIL_INFRA to "Matched mail infrastructure \"$hit\""
        }
        matchesList(CDN_INFRA_TOKENS)?.let { hit ->
            return DomainRoleHint.CDN_INFRA to "Hosted behind or aliased to \"$hit\""
        }
        return DomainRoleHint.NORMAL to "No tracker, ad, or telemetry pattern detected"
    }

    fun parseIsoDateToEpochMs(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val text = raw.trim()
        return runCatching { Instant.parse(text).toEpochMilli() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(text).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching {
                LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE)
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
    }

    fun formatAge(ageDays: Long?): String {
        if (ageDays == null || ageDays < 0) return "Unknown"
        return when {
            ageDays == 0L -> "Registered today"
            ageDays == 1L -> "1 day old"
            ageDays < 60L -> "$ageDays days old"
            ageDays < 365L -> {
                val months = ageDays / 30L
                "$months mo old ($ageDays days)"
            }
            else -> {
                val years = ageDays / 365L
                val months = (ageDays % 365L) / 30L
                if (months > 0) "$years yr $months mo old" else "$years yr old"
            }
        }
    }

    fun daysBetween(fromMs: Long, toMs: Long): Long =
        ChronoUnit.DAYS.between(Instant.ofEpochMilli(fromMs), Instant.ofEpochMilli(toMs))

    fun extractHtmlTitle(htmlSnippet: String): String? {
        if (htmlSnippet.isBlank()) return null
        val match = TITLE_REGEX.find(htmlSnippet) ?: return null
        val raw = match.groupValues[1]
            .replace(Regex("\\s+"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .trim()
        return raw.takeIf { it.isNotEmpty() }?.take(120)
    }

    fun evaluateTrust(
        offlineInspection: UrlInspectionResult,
        dns: DnsSummary?,
        rdap: RdapInfo?,
        internetDb: InternetDbSummary?,
        tls: TlsCertInfo?,
        httpAudit: HttpHeaderAudit?,
        domainRole: DomainRoleHint,
        securityDnsChecks: List<SecurityDnsCheck> = emptyList()
    ): Triple<Int, TrustVerdict, List<TrustSignal>> {
        var score = 75
        val signals = mutableListOf<TrustSignal>()

        // 1. Offline URL heuristics
        for (f in offlineInspection.findings) {
            val delta = when (f.severity) {
                OfflineRiskLevel.HIGH -> -25
                OfflineRiskLevel.MODERATE -> -10
                OfflineRiskLevel.LOW -> 0
            }
            if (delta != 0) {
                score += delta
                signals += TrustSignal(
                    title = f.title,
                    detail = f.detail,
                    severity = f.severity,
                    scoreDelta = delta
                )
            }
        }

        // 2. Domain age via RDAP
        val age = rdap?.ageDays
        if (age != null) {
            when {
                age < 7 -> {
                    score -= 35
                    signals += TrustSignal(
                        title = "Brand-new domain (${formatAge(age)})",
                        detail = "Very newly registered domains are frequently used for scams and phishing.",
                        severity = OfflineRiskLevel.HIGH,
                        scoreDelta = -35
                    )
                }
                age < 30 -> {
                    score -= 22
                    signals += TrustSignal(
                        title = "Newly registered domain (${formatAge(age)})",
                        detail = "Registered less than a month ago — verify carefully before trusting.",
                        severity = OfflineRiskLevel.HIGH,
                        scoreDelta = -22
                    )
                }
                age < 180 -> {
                    score -= 8
                    signals += TrustSignal(
                        title = "Young domain (${formatAge(age)})",
                        detail = "Registered less than 6 months ago.",
                        severity = OfflineRiskLevel.MODERATE,
                        scoreDelta = -8
                    )
                }
                age >= 365 * 3L -> {
                    score += 15
                    signals += TrustSignal(
                        title = "Established domain (${formatAge(age)})",
                        detail = "Active registration for over 3 years is a strong positive signal.",
                        severity = OfflineRiskLevel.LOW,
                        scoreDelta = +15
                    )
                }
                age >= 365L -> {
                    score += 8
                    signals += TrustSignal(
                        title = "Established domain (${formatAge(age)})",
                        detail = "Registered for over a year.",
                        severity = OfflineRiskLevel.LOW,
                        scoreDelta = +8
                    )
                }
            }
        }

        // 3. TLS certificate signals
        if (tls != null) {
            when {
                tls.isExpired -> {
                    score -= 28
                    signals += TrustSignal(
                        title = "SSL/TLS certificate expired",
                        detail = "Certificate expired ${kotlin.math.abs(tls.daysRemaining)} day(s) ago.",
                        severity = OfflineRiskLevel.HIGH,
                        scoreDelta = -28
                    )
                }
                tls.isSelfSigned -> {
                    score -= 25
                    signals += TrustSignal(
                        title = "Self-signed SSL certificate",
                        detail = "Not signed by a publicly trusted Certificate Authority.",
                        severity = OfflineRiskLevel.HIGH,
                        scoreDelta = -25
                    )
                }
                tls.isHostnameMismatch -> {
                    score -= 28
                    signals += TrustSignal(
                        title = "SSL hostname mismatch",
                        detail = "Certificate does not match \"${offlineInspection.host}\".",
                        severity = OfflineRiskLevel.HIGH,
                        scoreDelta = -28
                    )
                }
                !tls.isChainTrusted -> {
                    score -= 18
                    signals += TrustSignal(
                        title = "Untrusted certificate chain",
                        detail = tls.verificationNote ?: "Could not verify trust chain.",
                        severity = OfflineRiskLevel.MODERATE,
                        scoreDelta = -18
                    )
                }
                else -> {
                    score += 10
                    signals += TrustSignal(
                        title = "Valid HTTPS certificate (${tls.protocol})",
                        detail = "Issued by ${tls.issuer} · ${tls.daysRemaining} day(s) remaining.",
                        severity = OfflineRiskLevel.LOW,
                        scoreDelta = +10
                    )
                }
            }
        } else if (dns?.hasIp == true && httpAudit?.cleartextBlocked == true) {
            score -= 15
            signals += TrustSignal(
                title = "No HTTPS / cleartext only",
                detail = "Site redirected to or only answered on unencrypted HTTP.",
                severity = OfflineRiskLevel.MODERATE,
                scoreDelta = -15
            )
        }

        // 4. Shodan InternetDB passive findings
        if (internetDb != null) {
            if (internetDb.vulns.isNotEmpty()) {
                val penalty = if (internetDb.vulns.size >= 5) -18 else -10
                score += penalty
                signals += TrustSignal(
                    title = "${internetDb.vulns.size} known CVE(s) on host IP",
                    detail = internetDb.vulns.take(5).joinToString(", "),
                    severity = OfflineRiskLevel.MODERATE,
                    scoreDelta = penalty
                )
            }
            val riskyTags = internetDb.tags.filter {
                it.lowercase(Locale.US) in setOf("compromised", "malware", "c2", "phishing", "botnet", "scanner", "honeypot")
            }
            if (riskyTags.isNotEmpty()) {
                score -= 25
                signals += TrustSignal(
                    title = "Host IP flagged by Shodan (${riskyTags.joinToString(", ")})",
                    detail = "Passive scan tags indicate suspicious or compromised host history.",
                    severity = OfflineRiskLevel.HIGH,
                    scoreDelta = -25
                )
            }
        }

        // 5. DNS / Email posture
        if (dns != null) {
            if (!dns.hasIp && dns.cnameRecords.isEmpty()) {
                score -= 10
                signals += TrustSignal(
                    title = "No active IP address (NXDOMAIN / unresolvable)",
                    detail = "Domain does not currently point to a public server.",
                    severity = OfflineRiskLevel.MODERATE,
                    scoreDelta = -10
                )
            }
            if (dns.hasEmailAuth) {
                score += 5
                signals += TrustSignal(
                    title = "Email authentication configured",
                    detail = buildList {
                        if (!dns.spfRecord.isNullOrBlank()) add("SPF")
                        if (!dns.dmarcRecord.isNullOrBlank()) add("DMARC")
                    }.joinToString(" + ") + " found on domain.",
                    severity = OfflineRiskLevel.LOW,
                    scoreDelta = +5
                )
            }
        }

        // 6. HTTP Security Headers
        if (httpAudit != null) {
            if (httpAudit.redirectChain.size >= 4) {
                score -= 8
                signals += TrustSignal(
                    title = "Long redirect chain (${httpAudit.redirectChain.size} hops)",
                    detail = "Multiple redirects can hide the real landing page.",
                    severity = OfflineRiskLevel.MODERATE,
                    scoreDelta = -8
                )
            }
            if (httpAudit.securityHeaderCount >= 3) {
                score += 5
                signals += TrustSignal(
                    title = "Strong security headers (${httpAudit.securityHeaderCount}/5)",
                    detail = "Server sends modern browser protection headers.",
                    severity = OfflineRiskLevel.LOW,
                    scoreDelta = +5
                )
            }
        }

        // 7. Security DNS Consensus (Quad9 / Cloudflare Security / AdGuard DNS)
        val malwareBlockers = securityDnsChecks.filter {
            it.isMalwareFilter && it.status == SecurityDnsStatus.BLOCKED
        }
        if (malwareBlockers.isNotEmpty()) {
            val penalty = if (malwareBlockers.size >= 2) -40 else -28
            score += penalty
            signals += TrustSignal(
                title = "Blocked by security DNS (${malwareBlockers.joinToString(", ") { it.provider }})",
                detail = "Flagged by public threat-blocking resolvers as potentially malicious or phishing.",
                severity = OfflineRiskLevel.HIGH,
                scoreDelta = penalty
            )
        }
        val adBlockers = securityDnsChecks.filter {
            !it.isMalwareFilter && it.status == SecurityDnsStatus.BLOCKED
        }
        if (adBlockers.isNotEmpty()) {
            signals += TrustSignal(
                title = "Blocked by ad/tracker filter (${adBlockers.joinToString(", ") { it.provider }})",
                detail = "Identified on common advertising or tracking blocklists — usually safe to block in NextDNS.",
                severity = OfflineRiskLevel.LOW,
                scoreDelta = 0
            )
        }

        // 8. NextDNS tracking hint
        if (domainRole == DomainRoleHint.AD_NETWORK || domainRole == DomainRoleHint.TRACKER) {
            signals += TrustSignal(
                title = domainRole.label,
                detail = "Commonly safe to block in NextDNS unless an app stops working.",
                severity = OfflineRiskLevel.LOW,
                scoreDelta = 0
            )
        }

        val finalScore = score.coerceIn(0, 100)
        val verdict = when {
            dns != null && !dns.hasIp && dns.cnameRecords.isEmpty() && tls == null && httpAudit == null &&
                securityDnsChecks.none { it.status == SecurityDnsStatus.BLOCKED } ->
                TrustVerdict.UNREACHABLE
            finalScore >= 75 -> TrustVerdict.TRUSTED
            finalScore >= 45 -> TrustVerdict.CAUTION
            else -> TrustVerdict.SUSPICIOUS
        }
        val sortedSignals = signals.sortedWith(
            compareByDescending<TrustSignal> { it.severity.ordinal }
                .thenBy { it.scoreDelta }
        )
        return Triple(finalScore, verdict, sortedSignals)
    }

    fun classifySecurityDnsStatus(
        provider: String,
        category: String,
        isMalwareFilter: Boolean,
        normalResolves: Boolean,
        dohStatusCode: Int?,
        answerIps: List<String>,
        comment: String = ""
    ): SecurityDnsCheck {
        if (dohStatusCode == null) {
            return SecurityDnsCheck(
                provider = provider,
                category = category,
                status = SecurityDnsStatus.UNAVAILABLE,
                detail = "Resolver did not answer",
                isMalwareFilter = isMalwareFilter
            )
        }
        val lowerComment = comment.lowercase(Locale.US)
        val sinkholeIps = setOf("0.0.0.0", "::", "127.0.0.1", "::1")
        val hasSinkhole = answerIps.any { it.trim() in sinkholeIps }
        val commentBlocked = lowerComment.contains("blocked") ||
            lowerComment.contains("malware") ||
            lowerComment.contains("phishing") ||
            lowerComment.contains("filtered")
        val isBlocked = hasSinkhole || commentBlocked || (normalResolves && dohStatusCode == 3)
        return when {
            isBlocked -> SecurityDnsCheck(
                provider = provider,
                category = category,
                status = SecurityDnsStatus.BLOCKED,
                detail = when {
                    hasSinkhole -> "Sinkholed (${answerIps.firstOrNull { it.trim() in sinkholeIps }.orEmpty()})"
                    commentBlocked -> "Filtered by resolver policy"
                    else -> "NXDOMAIN while normal DNS resolves"
                },
                isMalwareFilter = isMalwareFilter
            )
            dohStatusCode == 0 && answerIps.isNotEmpty() -> SecurityDnsCheck(
                provider = provider,
                category = category,
                status = SecurityDnsStatus.ALLOWED,
                detail = "Resolves normally",
                isMalwareFilter = isMalwareFilter
            )
            !normalResolves && dohStatusCode == 3 -> SecurityDnsCheck(
                provider = provider,
                category = category,
                status = SecurityDnsStatus.UNAVAILABLE,
                detail = "Domain does not exist",
                isMalwareFilter = isMalwareFilter
            )
            else -> SecurityDnsCheck(
                provider = provider,
                category = category,
                status = SecurityDnsStatus.ALLOWED,
                detail = "Not flagged",
                isMalwareFilter = isMalwareFilter
            )
        }
    }

    fun buildNextDnsAdvice(
        verdict: TrustVerdict,
        role: DomainRoleHint,
        rdap: RdapInfo?,
        securityDnsChecks: List<SecurityDnsCheck> = emptyList()
    ): String {
        val malwareBlocked = securityDnsChecks.any { it.isMalwareFilter && it.status == SecurityDnsStatus.BLOCKED }
        val adBlocked = securityDnsChecks.any { !it.isMalwareFilter && it.status == SecurityDnsStatus.BLOCKED }
        return when {
            malwareBlocked ->
                "Keep blocked in NextDNS. Threat-blocking DNS resolver(s) actively block this domain."
            verdict == TrustVerdict.SUSPICIOUS ->
                "Keep blocked in NextDNS. Multiple trust or safety warnings were found."
            role == DomainRoleHint.AD_NETWORK || adBlocked ->
                "Advertising or tracking domain — usually safe to block in NextDNS."
            role == DomainRoleHint.TRACKER ->
                "Tracking/telemetry subdomain — usually safe to block unless a feature breaks."
            role == DomainRoleHint.PUSH_CRASH ->
                "Analytics or crash-reporting endpoint — optional to block for extra privacy."
            verdict == TrustVerdict.CAUTION && rdap?.ageDays != null && rdap.ageDays < 90 ->
                "Review carefully before allowing — this domain is relatively new."
            verdict == TrustVerdict.UNREACHABLE ->
                "Domain does not currently resolve. Safe to leave blocked if unused."
            verdict == TrustVerdict.CAUTION ->
                "Some checks raised warnings — allow only if you recognize the service."
            else ->
                "Looks legitimate and established — generally safe to allow in NextDNS."
        }
    }

    fun formatMarkdownReport(report: WebsiteTrustReport): String = buildString {
        appendLine("# Website Trust Check — ${report.queryHost}")
        appendLine("**Trust Score:** ${report.trustScore}/100 (${report.verdict.label})")
        appendLine("**Role:** ${report.domainRole.label} — ${report.domainRoleReason}")
        appendLine("**NextDNS Advice:** ${report.nextDnsAdvice}")
        appendLine()
        report.rdap?.let { r ->
            appendLine("## Registration (RDAP)")
            appendLine("- Registrable domain: `${r.registrableDomain}`")
            r.registrar?.let { appendLine("- Registrar: $it") }
            r.createdDateIso?.let { appendLine("- Created: $it (${formatAge(r.ageDays)})") }
            r.expiresDateIso?.let { appendLine("- Expires: $it") }
            r.abuseEmail?.let { appendLine("- Abuse: $it") }
            appendLine()
        }
        report.ipIntel?.let { ip ->
            appendLine("## Hosting & IP")
            appendLine("- IP: `${ip.ip}`")
            ip.org?.let { appendLine("- Org: $it") }
            ip.asn?.let { appendLine("- ASN: $it") }
            val loc = listOfNotNull(ip.city, ip.country).joinToString(", ")
            if (loc.isNotBlank()) appendLine("- Location: $loc")
            appendLine()
        }
        report.internetDb?.let { db ->
            if (db.ports.isNotEmpty() || db.vulns.isNotEmpty() || db.tags.isNotEmpty()) {
                appendLine("## Shodan InternetDB")
                if (db.ports.isNotEmpty()) appendLine("- Ports: ${db.ports.joinToString(", ")}")
                if (db.tags.isNotEmpty()) appendLine("- Tags: ${db.tags.joinToString(", ")}")
                if (db.vulns.isNotEmpty()) appendLine("- CVEs: ${db.vulns.take(10).joinToString(", ")}")
                appendLine()
            }
        }
        report.tls?.let { t ->
            appendLine("## SSL/TLS Certificate")
            appendLine("- CN: `${t.commonName}` | Issuer: ${t.issuer}")
            appendLine("- Protocol: ${t.protocol} | Days left: ${t.daysRemaining}")
            appendLine("- Trusted: ${t.isChainTrusted && !t.isExpired && !t.isHostnameMismatch}")
            appendLine()
        }
        report.httpAudit?.let { h ->
            appendLine("## HTTP & Redirects")
            appendLine("- Final URL: `${h.finalUrl}` (HTTP ${h.statusCode})")
            h.pageTitle?.let { appendLine("- Title: $it") }
            h.server?.let { appendLine("- Server: $it") }
            appendLine("- Security headers: ${h.securityHeaderCount}/5")
            appendLine()
        }
        if (report.securityDnsChecks.isNotEmpty()) {
            appendLine("## Security DNS Consensus")
            report.securityDnsChecks.forEach { chk ->
                val detailSuffix = if (chk.detail.isNotBlank()) " — ${chk.detail}" else ""
                appendLine("- **${chk.provider}** (${chk.category}): ${chk.status.label}$detailSuffix")
            }
            appendLine()
        }
        if (report.signals.isNotEmpty()) {
            appendLine("## Signals")
            report.signals.forEach { s ->
                val d = when {
                    s.scoreDelta > 0 -> "(+${s.scoreDelta}) "
                    s.scoreDelta < 0 -> "(${s.scoreDelta}) "
                    else -> ""
                }
                appendLine("- [${s.severity.label}] $d**${s.title}**: ${s.detail}")
            }
        }
    }.trim()
}
