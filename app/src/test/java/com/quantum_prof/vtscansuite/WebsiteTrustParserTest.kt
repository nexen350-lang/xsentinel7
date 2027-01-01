package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.offline.OfflineUrlInspector
import com.quantum_prof.vtscansuite.osint.DnsSummary
import com.quantum_prof.vtscansuite.osint.DomainRoleHint
import com.quantum_prof.vtscansuite.osint.HttpHeaderAudit
import com.quantum_prof.vtscansuite.osint.InternetDbSummary
import com.quantum_prof.vtscansuite.osint.RdapInfo
import com.quantum_prof.vtscansuite.osint.TlsCertInfo
import com.quantum_prof.vtscansuite.osint.TrustVerdict
import com.quantum_prof.vtscansuite.osint.WebsiteTrustParser
import com.quantum_prof.vtscansuite.osint.WebsiteTrustReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebsiteTrustParserTest {

    @Test
    fun extractsRegistrableDomainAcrossPublicSuffixes() {
        assertEquals("example.com", WebsiteTrustParser.extractRegistrableDomain("a.b.example.com"))
        assertEquals("bbc.co.uk", WebsiteTrustParser.extractRegistrableDomain("news.bbc.co.uk"))
        assertEquals("site.com.eg", WebsiteTrustParser.extractRegistrableDomain("api.sub.site.com.eg"))
        assertEquals("1.1.1.1", WebsiteTrustParser.extractRegistrableDomain("1.1.1.1"))
    }

    @Test
    fun rejectsPrivateAndLocalAddresses() {
        assertTrue(WebsiteTrustParser.isPrivateOrReservedHost("localhost"))
        assertTrue(WebsiteTrustParser.isPrivateOrReservedHost("127.0.0.1"))
        assertTrue(WebsiteTrustParser.isPrivateOrReservedHost("192.168.1.10"))
        assertTrue(WebsiteTrustParser.isPrivateOrReservedHost("10.0.0.5"))
        assertTrue(WebsiteTrustParser.isPrivateOrReservedHost("172.16.0.1"))
        assertTrue(WebsiteTrustParser.isPrivateOrReservedHost("::1"))
        assertFalse(WebsiteTrustParser.isPrivateOrReservedHost("8.8.8.8"))
        assertFalse(WebsiteTrustParser.isPrivateOrReservedHost("example.com"))
    }

    @Test
    fun classifiesNextDnsDomainRoles() {
        assertEquals(
            DomainRoleHint.TRACKER,
            WebsiteTrustParser.classifyDomainRole("telemetry.example.com", emptyList()).first
        )
        assertEquals(
            DomainRoleHint.AD_NETWORK,
            WebsiteTrustParser.classifyDomainRole("ads.example.com", emptyList()).first
        )
        assertEquals(
            DomainRoleHint.PUSH_CRASH,
            WebsiteTrustParser.classifyDomainRole("crashlytics.example.com", emptyList()).first
        )
        assertEquals(
            DomainRoleHint.CDN_INFRA,
            WebsiteTrustParser.classifyDomainRole("static.example.com", listOf("d123.cloudfront.net")).first
        )
        assertEquals(
            DomainRoleHint.NORMAL,
            WebsiteTrustParser.classifyDomainRole("wikipedia.org", emptyList()).first
        )
    }

    @Test
    fun extractsAndDecodesHtmlTitle() {
        val html = "<html><head><title>  News &amp; Updates\n  — Site &quot;One&quot; </title></head></html>"
        assertEquals("News & Updates — Site \"One\"", WebsiteTrustParser.extractHtmlTitle(html))
    }

    @Test
    fun parsesIsoDatesAndFormatsAge() {
        assertNotNull(WebsiteTrustParser.parseIsoDateToEpochMs("2020-05-12T10:15:30Z"))
        assertNotNull(WebsiteTrustParser.parseIsoDateToEpochMs("2021-01-01"))
        assertEquals("Registered today", WebsiteTrustParser.formatAge(0))
        assertEquals("1 day old", WebsiteTrustParser.formatAge(1))
        assertEquals("14 days old", WebsiteTrustParser.formatAge(14))
        assertTrue(WebsiteTrustParser.formatAge(400).contains("1 yr"))
    }

    @Test
    fun scoresEstablishedSiteTrustedAndSuspiciousSiteBlocked() {
        val offlineSafe = OfflineUrlInspector.inspect("https://example.com")
        val establishedRdap = RdapInfo(
            registrableDomain = "example.com",
            registrar = "Example Registrar",
            createdDateIso = "2010-01-01",
            ageDays = 5000L
        )
        val validTls = TlsCertInfo(
            commonName = "example.com",
            issuer = "Let's Encrypt",
            protocol = "TLSv1.3",
            cipherSuite = "TLS_AES_256_GCM_SHA384",
            daysRemaining = 60L,
            isChainTrusted = true
        )
        val goodDns = DnsSummary(
            aRecords = listOf("93.184.216.34"),
            spfRecord = "v=spf1 -all",
            dmarcRecord = "v=DMARC1; p=reject"
        )
        val goodHttp = HttpHeaderAudit(
            finalUrl = "https://example.com/",
            statusCode = 200,
            hasHsts = true,
            hasCsp = true,
            hasXFrameOptions = true
        )

        val (safeScore, safeVerdict, _) = WebsiteTrustParser.evaluateTrust(
            offlineInspection = offlineSafe,
            dns = goodDns,
            rdap = establishedRdap,
            internetDb = null,
            tls = validTls,
            httpAudit = goodHttp,
            domainRole = DomainRoleHint.NORMAL
        )
        assertEquals(TrustVerdict.TRUSTED, safeVerdict)
        assertTrue(safeScore >= 90)
        assertTrue(
            WebsiteTrustParser.buildNextDnsAdvice(safeVerdict, DomainRoleHint.NORMAL, establishedRdap)
                .contains("safe to allow", ignoreCase = true)
        )

        val newRdap = RdapInfo(registrableDomain = "paypa1-login.xyz", ageDays = 3L)
        val expiredTls = TlsCertInfo(
            commonName = "other.com",
            issuer = "Self",
            protocol = "TLSv1.2",
            cipherSuite = "TLS_RSA",
            daysRemaining = -5L,
            isChainTrusted = false,
            isExpired = true
        )
        val riskyDb = InternetDbSummary(ip = "198.51.100.1", tags = listOf("malware"), vulns = listOf("CVE-2023-0001"))
        val (badScore, badVerdict, _) = WebsiteTrustParser.evaluateTrust(
            offlineInspection = OfflineUrlInspector.inspect("https://paypa1-login.xyz/login"),
            dns = DnsSummary(aRecords = listOf("198.51.100.1")),
            rdap = newRdap,
            internetDb = riskyDb,
            tls = expiredTls,
            httpAudit = null,
            domainRole = DomainRoleHint.NORMAL
        )
        assertEquals(TrustVerdict.SUSPICIOUS, badVerdict)
        assertTrue(badScore < 45)
        assertTrue(
            WebsiteTrustParser.buildNextDnsAdvice(badVerdict, DomainRoleHint.NORMAL, newRdap)
                .contains("Keep blocked", ignoreCase = true)
        )

        val trackerAdvice = WebsiteTrustParser.buildNextDnsAdvice(TrustVerdict.TRUSTED, DomainRoleHint.TRACKER, establishedRdap)
        assertTrue(trackerAdvice.contains("block", ignoreCase = true))

        val report = WebsiteTrustReport(
            input = "example.com",
            queryHost = "example.com",
            registrableDomain = "example.com",
            trustScore = safeScore,
            verdict = safeVerdict,
            domainRole = DomainRoleHint.NORMAL,
            domainRoleReason = "No tracker",
            nextDnsAdvice = "Safe",
            signals = emptyList(),
            offlineInspection = offlineSafe,
            dns = goodDns,
            rdap = establishedRdap,
            ipIntel = null,
            internetDb = null,
            tls = validTls,
            httpAudit = goodHttp,
            partialNotes = emptyList(),
            checkedAtMs = 1L,
            durationMs = 100L
        )
        val md = WebsiteTrustParser.formatMarkdownReport(report)
        assertTrue(md.contains("# Website Trust Check — example.com"))
        assertTrue(md.contains("**Trust Score:**"))
    }
}
