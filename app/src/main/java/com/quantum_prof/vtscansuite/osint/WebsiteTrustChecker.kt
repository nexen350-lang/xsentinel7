package com.quantum_prof.vtscansuite.osint

import com.quantum_prof.vtscansuite.data.util.runCatchingCancellable
import com.quantum_prof.vtscansuite.offline.OfflineUrlInspector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Live in-app Website & Domain Trust Check engine designed for NextDNS / link checking.
 * Uses free, zero-API-key public endpoints (DoH, RDAP, ipwho.is, Shodan InternetDB)
 * plus a direct TLS certificate check and OkHttp redirect-chain probe.
 */
object WebsiteTrustChecker {

    private const val USER_AGENT = "Sentinel-TrustCheck/1.0"
    private const val MAX_REDIRECT_HOPS = 6
    private const val MAX_HTML_PEEK_BYTES = 64 * 1024

    private val apiClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val probeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    suspend fun inspect(
        rawInput: String,
        onProgress: (String) -> Unit = {}
    ): Result<WebsiteTrustReport> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val started = System.currentTimeMillis()
            val cleanedInput = rawInput.trim()
            require(cleanedInput.isNotEmpty()) { "Enter a domain or URL to inspect." }

            val offline = OfflineUrlInspector.inspect(cleanedInput)
            val host = offline.host.trim().trimEnd('.').lowercase(Locale.US)
            require(host.isNotEmpty()) { "Could not extract a valid domain name from input." }
            require(!WebsiteTrustParser.isPrivateOrReservedHost(host)) {
                "Private or local addresses (like localhost / 192.168.x.x) cannot be checked externally."
            }

            val registrable = WebsiteTrustParser.extractRegistrableDomain(host)
            val notes = mutableListOf<String>()

            onProgress("Checking DNS, Domain Age, TLS & Redirects…")
            // Run independent network checks concurrently
            val (dns, rdap, tls, httpAudit) = coroutineScope {
                val dnsDef = async { runCatching { fetchDnsSummary(host, registrable) }.getOrNull() }
                val rdapDef = async {
                    if (WebsiteTrustParser.isIpv4(host)) {
                        null
                    } else {
                        runCatching { fetchRdapDomain(registrable) }.getOrNull()
                    }
                }
                val tlsDef = async { runCatching { inspectTlsCertificate(host) }.getOrNull() }
                val httpDef = async { runCatching { probeHttpRedirects(offline.cleanedUrl) }.getOrNull() }
                Quadruple(dnsDef.await(), rdapDef.await(), tlsDef.await(), httpDef.await())
            }

            if (dns == null) notes += "DNS lookup unavailable."
            if (!WebsiteTrustParser.isIpv4(host) && rdap == null) {
                notes += "RDAP registration data unavailable for this TLD."
            }

            // Pick primary IP for IP/ASN + Shodan InternetDB lookup
            val targetIp = when {
                WebsiteTrustParser.isIpv4(host) -> host
                dns?.aRecords?.isNotEmpty() == true -> dns.aRecords.first()
                else -> null
            }

            onProgress("Checking Hosting, Shodan & Security DNS…")
            val normalResolves = dns?.hasIp == true || dns?.cnameRecords?.isNotEmpty() == true
            val (ipIntel, internetDb, securityDnsChecks) = coroutineScope {
                val ipDef = async {
                    if (targetIp != null && !WebsiteTrustParser.isPrivateOrReservedHost(targetIp)) {
                        runCatching { fetchIpIntel(targetIp) }.getOrNull()
                    } else null
                }
                val dbDef = async {
                    if (targetIp != null && !WebsiteTrustParser.isPrivateOrReservedHost(targetIp)) {
                        runCatching { fetchInternetDb(targetIp) }.getOrNull()
                    } else null
                }
                val secDnsDef = async {
                    if (!WebsiteTrustParser.isIpv4(host)) {
                        fetchSecurityDnsConsensus(host, normalResolves)
                    } else emptyList()
                }
                Triple(ipDef.await(), dbDef.await(), secDnsDef.await())
            }

            if (targetIp != null && internetDb == null) {
                notes += "Shodan InternetDB has no passive snapshot for $targetIp."
            }

            val (role, roleReason) = WebsiteTrustParser.classifyDomainRole(
                host = host,
                cnames = dns?.cnameRecords.orEmpty()
            )
            val (score, verdict, signals) = WebsiteTrustParser.evaluateTrust(
                offlineInspection = offline,
                dns = dns,
                rdap = rdap,
                internetDb = internetDb,
                tls = tls,
                httpAudit = httpAudit,
                domainRole = role,
                securityDnsChecks = securityDnsChecks
            )
            val advice = WebsiteTrustParser.buildNextDnsAdvice(verdict, role, rdap, securityDnsChecks)

            WebsiteTrustReport(
                input = cleanedInput,
                queryHost = host,
                registrableDomain = registrable,
                trustScore = score,
                verdict = verdict,
                domainRole = role,
                domainRoleReason = roleReason,
                nextDnsAdvice = advice,
                signals = signals,
                offlineInspection = offline,
                dns = dns,
                rdap = rdap,
                ipIntel = ipIntel,
                internetDb = internetDb,
                tls = tls,
                httpAudit = httpAudit,
                securityDnsChecks = securityDnsChecks,
                partialNotes = notes,
                checkedAtMs = System.currentTimeMillis(),
                durationMs = (System.currentTimeMillis() - started).coerceAtLeast(1L)
            )
        }
    }

    private data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    // =========================================================================
    // 1. DNS-over-HTTPS (Google DoH with Cloudflare fallback)
    // =========================================================================
    private suspend fun fetchDnsSummary(host: String, registrable: String): DnsSummary = coroutineScope {
        val aDef = async { queryDoh(host, "A") }
        val aaaaDef = async { queryDoh(host, "AAAA") }
        val cnameDef = async { queryDoh(host, "CNAME") }
        val mxDef = async { queryDoh(registrable, "MX") }
        val nsDef = async { queryDoh(registrable, "NS") }
        val txtDef = async { queryDoh(registrable, "TXT") }
        val dmarcDef = async { queryDoh("_dmarc.$registrable", "TXT") }

        val txtRecords = txtDef.await().map { it.trim().trim('"') }
        val dmarcRecords = dmarcDef.await().map { it.trim().trim('"') }

        DnsSummary(
            aRecords = aDef.await().filter { WebsiteTrustParser.isIpv4(it) }.distinct(),
            aaaaRecords = aaaaDef.await().filter { it.contains(':') }.distinct(),
            cnameRecords = cnameDef.await().map { it.trimEnd('.') }.distinct(),
            mxRecords = mxDef.await().map { it.trimEnd('.') }.distinct(),
            nsRecords = nsDef.await().map { it.trimEnd('.') }.distinct(),
            txtRecords = txtRecords.take(8),
            spfRecord = txtRecords.firstOrNull { it.startsWith("v=spf1", ignoreCase = true) },
            dmarcRecord = dmarcRecords.firstOrNull { it.startsWith("v=DMARC1", ignoreCase = true) }
        )
    }

    private fun queryDoh(name: String, type: String): List<String> {
        val encodedName = URLEncoder.encode(name, StandardCharsets.UTF_8.name())
        val urls = listOf(
            "https://dns.google/resolve?name=$encodedName&type=$type",
            "https://cloudflare-dns.com/dns-query?name=$encodedName&type=$type"
        )
        for (url in urls) {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/dns-json")
                .header("User-Agent", USER_AGENT)
                .build()
            val body = runCatching {
                apiClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    resp.body?.string()
                }
            }.getOrNull() ?: continue

            val parsed = runCatching {
                val obj = JSONObject(body)
                val answers = obj.optJSONArray("Answer") ?: return@runCatching emptyList<String>()
                val expectedType = when (type) {
                    "A" -> 1
                    "NS" -> 2
                    "CNAME" -> 5
                    "MX" -> 15
                    "TXT" -> 16
                    "AAAA" -> 28
                    else -> -1
                }
                buildList {
                    for (i in 0 until answers.length()) {
                        val ans = answers.optJSONObject(i) ?: continue
                        val ansType = ans.optInt("type", -1)
                        if (expectedType == -1 || ansType == expectedType) {
                            val data = ans.optString("data").trim()
                            if (data.isNotEmpty()) add(data)
                        }
                    }
                }
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return emptyList()
    }

    // =========================================================================
    // 1b. Security DNS Consensus (Quad9, Cloudflare Security, AdGuard DNS)
    // =========================================================================
    private suspend fun fetchSecurityDnsConsensus(
        host: String,
        normalResolves: Boolean
    ): List<SecurityDnsCheck> = coroutineScope {
        val encoded = URLEncoder.encode(host, StandardCharsets.UTF_8.name())
        val specs = listOf(
            SecurityResolverSpec(
                provider = "Quad9",
                category = "Malware & Phishing",
                url = "https://dns.quad9.net/dns-query?name=$encoded&type=A",
                isMalwareFilter = true
            ),
            SecurityResolverSpec(
                provider = "Cloudflare Security",
                category = "Malware & Phishing",
                url = "https://security.cloudflare-dns.com/dns-query?name=$encoded&type=A",
                isMalwareFilter = true
            ),
            SecurityResolverSpec(
                provider = "AdGuard DNS",
                category = "Ads & Trackers",
                url = "https://dns.adguard-dns.com/dns-query?name=$encoded&type=A",
                isMalwareFilter = false
            )
        )
        specs.map { spec ->
            async { querySecurityResolver(spec, normalResolves) }
        }.map { it.await() }
    }

    private data class SecurityResolverSpec(
        val provider: String,
        val category: String,
        val url: String,
        val isMalwareFilter: Boolean
    )

    private fun querySecurityResolver(
        spec: SecurityResolverSpec,
        normalResolves: Boolean
    ): SecurityDnsCheck {
        val req = Request.Builder()
            .url(spec.url)
            .header("Accept", "application/dns-json")
            .header("User-Agent", USER_AGENT)
            .build()
        val parsed = runCatching {
            apiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                val obj = JSONObject(body)
                val status = obj.optInt("Status", -1).takeIf { it >= 0 }
                val comment = obj.optString("Comment", "")
                val answers = obj.optJSONArray("Answer")
                val ips = buildList {
                    if (answers != null) {
                        for (i in 0 until answers.length()) {
                            val ans = answers.optJSONObject(i) ?: continue
                            val data = ans.optString("data").trim()
                            if (data.isNotEmpty()) add(data)
                        }
                    }
                }
                WebsiteTrustParser.classifySecurityDnsStatus(
                    provider = spec.provider,
                    category = spec.category,
                    isMalwareFilter = spec.isMalwareFilter,
                    normalResolves = normalResolves,
                    dohStatusCode = status,
                    answerIps = ips,
                    comment = comment
                )
            }
        }.getOrNull()
        return parsed ?: WebsiteTrustParser.classifySecurityDnsStatus(
            provider = spec.provider,
            category = spec.category,
            isMalwareFilter = spec.isMalwareFilter,
            normalResolves = normalResolves,
            dohStatusCode = null,
            answerIps = emptyList()
        )
    }

    // =========================================================================
    // 2. RDAP Domain Registration
    // =========================================================================
    private fun fetchRdapDomain(registrable: String): RdapInfo? {
        val encoded = URLEncoder.encode(registrable, StandardCharsets.UTF_8.name())
        val req = Request.Builder()
            .url("https://rdap.org/domain/$encoded")
            .header("Accept", "application/rdap+json, application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        val body = apiClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string() ?: return null
        }
        val obj = JSONObject(body)
        val nowMs = System.currentTimeMillis()

        var createdIso: String? = null
        var expiresIso: String? = null
        var updatedIso: String? = null
        val events = obj.optJSONArray("events")
        if (events != null) {
            for (i in 0 until events.length()) {
                val ev = events.optJSONObject(i) ?: continue
                val action = ev.optString("eventAction").lowercase(Locale.US)
                val date = ev.optString("eventDate").takeIf { it.isNotBlank() }
                when (action) {
                    "registration" -> createdIso = date
                    "expiration" -> expiresIso = date
                    "last changed", "last update of rdap database" -> if (updatedIso == null) updatedIso = date
                }
            }
        }

        val statuses = obj.optJSONArray("status")?.toStringList().orEmpty().take(6)
        val nameservers = buildList {
            val arr = obj.optJSONArray("nameservers") ?: return@buildList
            for (i in 0 until arr.length()) {
                val ns = arr.optJSONObject(i)?.optString("ldhName")?.trim()?.trimEnd('.')
                if (!ns.isNullOrBlank()) add(ns.lowercase(Locale.US))
            }
        }.distinct().take(6)

        var registrar: String? = null
        var abuseEmail: String? = null
        val entities = obj.optJSONArray("entities")
        if (entities != null) {
            extractEntities(entities) { role, fn, email ->
                if (role == "registrar" && registrar == null && !fn.isNullOrBlank()) {
                    registrar = fn
                }
                if (role == "abuse" && abuseEmail == null && !email.isNullOrBlank()) {
                    abuseEmail = email
                }
            }
        }

        val createdMs = WebsiteTrustParser.parseIsoDateToEpochMs(createdIso)
        val expiresMs = WebsiteTrustParser.parseIsoDateToEpochMs(expiresIso)
        return RdapInfo(
            registrableDomain = registrable,
            registrar = registrar,
            createdDateIso = createdIso?.take(10),
            expiresDateIso = expiresIso?.take(10),
            updatedDateIso = updatedIso?.take(10),
            ageDays = createdMs?.let { WebsiteTrustParser.daysBetween(it, nowMs).coerceAtLeast(0L) },
            daysUntilExpiry = expiresMs?.let { WebsiteTrustParser.daysBetween(nowMs, it) },
            statuses = statuses,
            abuseEmail = abuseEmail,
            nameservers = nameservers
        )
    }

    private fun extractEntities(
        entities: JSONArray,
        onFound: (role: String, fn: String?, email: String?) -> Unit
    ) {
        for (i in 0 until entities.length()) {
            val ent = entities.optJSONObject(i) ?: continue
            val roles = ent.optJSONArray("roles")?.toStringList()?.map { it.lowercase(Locale.US) }.orEmpty()
            val vcard = ent.optJSONArray("vcardArray")?.optJSONArray(1)
            var fn: String? = null
            var email: String? = null
            if (vcard != null) {
                for (j in 0 until vcard.length()) {
                    val prop = vcard.optJSONArray(j) ?: continue
                    val key = prop.optString(0).lowercase(Locale.US)
                    val value = prop.optString(3).takeIf { it.isNotBlank() }
                    if (key == "fn" && fn == null) fn = value
                    if (key == "email" && email == null) email = value
                }
            }
            roles.forEach { role -> onFound(role, fn, email) }
            val nested = ent.optJSONArray("entities")
            if (nested != null) extractEntities(nested, onFound)
        }
    }

    // =========================================================================
    // 3. IP Intel (ipwho.is with RDAP IP fallback)
    // =========================================================================
    private fun fetchIpIntel(ip: String): IpIntelInfo? {
        val req = Request.Builder()
            .url("https://ipwho.is/$ip")
            .header("User-Agent", USER_AGENT)
            .build()
        val fromWhois = runCatching {
            apiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                val obj = JSONObject(body)
                if (!obj.optBoolean("success", true)) return@use null
                val conn = obj.optJSONObject("connection")
                val asnNum = conn?.optInt("asn", 0)?.takeIf { it > 0 }?.let { "AS$it" }
                IpIntelInfo(
                    ip = ip,
                    org = conn?.optString("org")?.takeIf { it.isNotBlank() },
                    isp = conn?.optString("isp")?.takeIf { it.isNotBlank() },
                    asn = asnNum,
                    country = obj.optString("country").takeIf { it.isNotBlank() },
                    countryCode = obj.optString("country_code").takeIf { it.isNotBlank() },
                    city = obj.optString("city").takeIf { it.isNotBlank() },
                    sourceLabel = "ipwho.is"
                )
            }
        }.getOrNull()
        if (fromWhois != null) return fromWhois
        return fetchIpRdapFallback(ip)
    }

    private fun fetchIpRdapFallback(ip: String): IpIntelInfo? {
        val req = Request.Builder()
            .url("https://rdap.org/ip/$ip")
            .header("Accept", "application/rdap+json, application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        return apiClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val obj = JSONObject(body)
            IpIntelInfo(
                ip = ip,
                org = obj.optString("name").takeIf { it.isNotBlank() },
                countryCode = obj.optString("country").takeIf { it.isNotBlank() },
                sourceLabel = "RDAP"
            )
        }
    }

    // =========================================================================
    // 4. Shodan InternetDB (passive ports / hostnames / CPEs / tags / CVEs)
    // =========================================================================
    private fun fetchInternetDb(ip: String): InternetDbSummary? {
        val req = Request.Builder()
            .url("https://internetdb.shodan.io/$ip")
            .header("User-Agent", USER_AGENT)
            .build()
        return apiClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val obj = JSONObject(body)
            InternetDbSummary(
                ip = obj.optString("ip", ip),
                ports = obj.optJSONArray("ports")?.toIntList().orEmpty().sorted(),
                hostnames = obj.optJSONArray("hostnames")?.toStringList().orEmpty().take(10),
                cpes = obj.optJSONArray("cpes")?.toStringList().orEmpty().take(10),
                tags = obj.optJSONArray("tags")?.toStringList().orEmpty().take(10),
                vulns = obj.optJSONArray("vulns")?.toStringList().orEmpty().sorted().take(15)
            )
        }
    }

    // =========================================================================
    // 5. Direct TLS Certificate Diagnostic (scoped TrustManager, never global)
    // =========================================================================
    private fun inspectTlsCertificate(host: String): TlsCertInfo? {
        var chainError: Throwable? = null
        val defaultTmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply {
            init(null as java.security.KeyStore?)
        }
        val systemTrust = defaultTmf.trustManagers.firstOrNull { it is X509TrustManager } as? X509TrustManager

        val diagnosticTrust = arrayOf<TrustManager>(
            object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                    try {
                        systemTrust?.checkServerTrusted(chain, authType)
                    } catch (e: CertificateException) {
                        chainError = e
                    }
                }
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
        )

        val ctx = SSLContext.getInstance("TLS").apply {
            init(null, diagnosticTrust, null)
        }

        return (ctx.socketFactory.createSocket() as SSLSocket).use { socket ->
            socket.connect(InetSocketAddress(host, 443), 5000)
            socket.soTimeout = 5000
            val params = socket.sslParameters
            params.serverNames = listOf(SNIHostName(host))
            socket.sslParameters = params
            socket.startHandshake()

            val session = socket.session
            val cert = session.peerCertificates.firstOrNull() as? X509Certificate ?: return null
            val nowMs = System.currentTimeMillis()
            val fromMs = cert.notBefore?.time ?: 0L
            val untilMs = cert.notAfter?.time ?: 0L
            val daysLeft = WebsiteTrustParser.daysBetween(nowMs, untilMs)
            val expired = untilMs > 0L && nowMs > untilMs
            val selfSigned = cert.subjectX500Principal == cert.issuerX500Principal
            val hostnameOk = runCatching {
                HttpsURLConnection.getDefaultHostnameVerifier().verify(host, session)
            }.getOrDefault(false)

            val cn = extractRdnValue(cert.subjectX500Principal?.name.orEmpty(), "CN")
                ?: cert.subjectX500Principal?.name.orEmpty().ifBlank { host }
            val issuer = extractRdnValue(cert.issuerX500Principal?.name.orEmpty(), "O")
                ?: extractRdnValue(cert.issuerX500Principal?.name.orEmpty(), "CN")
                ?: cert.issuerX500Principal?.name.orEmpty().ifBlank { "Unknown" }

            val sans = runCatching {
                cert.subjectAlternativeNames
                    ?.mapNotNull { entry -> if (entry.size >= 2) entry[1]?.toString() else null }
                    ?.distinct()
                    ?.take(20)
                    .orEmpty()
            }.getOrDefault(emptyList())

            TlsCertInfo(
                commonName = cn,
                issuer = issuer,
                protocol = session.protocol ?: "TLS",
                cipherSuite = session.cipherSuite ?: "Unknown",
                sans = sans,
                validFromMs = fromMs,
                validUntilMs = untilMs,
                daysRemaining = daysLeft,
                isChainTrusted = chainError == null,
                isExpired = expired,
                isSelfSigned = selfSigned,
                isHostnameMismatch = !hostnameOk,
                verificationNote = chainError?.message
            )
        }
    }

    // =========================================================================
    // 6. Safe HTTP Redirect Chain & Security Headers Probe
    // =========================================================================
    private fun probeHttpRedirects(startUrl: String): HttpHeaderAudit {
        val hops = mutableListOf<RedirectHop>()
        var currentUrl = if (startUrl.startsWith("http://", ignoreCase = true)) {
            "https://" + startUrl.substring(7)
        } else {
            startUrl
        }
        var cleartextBlocked = false
        var finalStatus = 0
        var server: String? = null
        var title: String? = null
        var hsts = false
        var csp = false
        var xfo = false
        var xcto = false
        var refPol = false

        val visited = HashSet<String>()
        for (hopIndex in 0 until MAX_REDIRECT_HOPS) {
            if (!visited.add(currentUrl)) break
            if (currentUrl.startsWith("http://", ignoreCase = true)) {
                cleartextBlocked = true
                hops += RedirectHop(
                    url = currentUrl,
                    statusCode = 0,
                    note = "Insecure http:// redirect skipped (app enforces HTTPS)."
                )
                break
            }
            val parsedHost = runCatching { java.net.URI(currentUrl).host }.getOrNull().orEmpty()
            if (parsedHost.isEmpty() || WebsiteTrustParser.isPrivateOrReservedHost(parsedHost)) {
                hops += RedirectHop(url = currentUrl, statusCode = 0, note = "Redirect to private/invalid host stopped.")
                break
            }

            val req = Request.Builder()
                .url(currentUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
                .build()

            val outcome = runCatching {
                probeClient.newCall(req).execute().use { resp ->
                    val code = resp.code
                    val location = resp.header("Location")
                    hops += RedirectHop(url = currentUrl, statusCode = code, location = location)
                    finalStatus = code
                    server = resp.header("Server")
                    hsts = !resp.header("Strict-Transport-Security").isNullOrBlank()
                    csp = !resp.header("Content-Security-Policy").isNullOrBlank()
                    xfo = !resp.header("X-Frame-Options").isNullOrBlank()
                    xcto = resp.header("X-Content-Type-Options").equals("nosniff", ignoreCase = true)
                    refPol = !resp.header("Referrer-Policy").isNullOrBlank()

                    if (code in 300..399 && !location.isNullOrBlank()) {
                        val nextUrl = resp.request.url.resolve(location)?.toString()
                        Pair(true, nextUrl)
                    } else {
                        val cType = resp.header("Content-Type").orEmpty()
                        if (cType.contains("html", ignoreCase = true)) {
                            val snippet = readBoundedUtf8(resp.body?.byteStream(), MAX_HTML_PEEK_BYTES)
                            title = WebsiteTrustParser.extractHtmlTitle(snippet)
                        }
                        Pair(false, null)
                    }
                }
            }.getOrElse { err ->
                hops += RedirectHop(url = currentUrl, statusCode = 0, note = err.message?.take(80))
                Pair(false, null)
            }

            val nextUrl = outcome.second
            if (!outcome.first || nextUrl.isNullOrBlank()) break
            currentUrl = nextUrl
        }

        return HttpHeaderAudit(
            finalUrl = currentUrl,
            statusCode = finalStatus,
            server = server,
            pageTitle = title,
            hasHsts = hsts,
            hasCsp = csp,
            hasXFrameOptions = xfo,
            hasXContentTypeOptions = xcto,
            hasReferrerPolicy = refPol,
            redirectChain = hops,
            cleartextBlocked = cleartextBlocked
        )
    }

    private fun readBoundedUtf8(stream: java.io.InputStream?, maxBytes: Int): String {
        if (stream == null) return ""
        return stream.use { input ->
            val baos = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (total < maxBytes) {
                val read = input.read(buf, 0, minOf(buf.size, maxBytes - total))
                if (read <= 0) break
                baos.write(buf, 0, read)
                total += read
            }
            baos.toString(StandardCharsets.UTF_8.name())
        }
    }

    private fun extractRdnValue(dn: String, key: String): String? {
        val regex = Regex("(?:^|,)\\s*$key=(\"([^\"]+)\"|([^,]+))", RegexOption.IGNORE_CASE)
        val match = regex.find(dn) ?: return null
        return (match.groupValues[2].ifEmpty { match.groupValues[3] }).trim().takeIf { it.isNotEmpty() }
    }

    private fun JSONArray.toStringList(): List<String> = buildList {
        for (i in 0 until length()) {
            val s = optString(i).trim()
            if (s.isNotEmpty()) add(s)
        }
    }

    private fun JSONArray.toIntList(): List<Int> = buildList {
        for (i in 0 until length()) {
            val v = optInt(i, -1)
            if (v > 0) add(v)
        }
    }
}
