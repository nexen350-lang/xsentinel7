package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.offline.OfflineRiskLevel
import com.quantum_prof.vtscansuite.offline.OfflineUrlInspector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class OfflineUrlInspectorTest {

    @Test
    fun stripsTrackingParametersAndPreservesFunctionalOnes() {
        val raw = "https://example.com/article?id=42&utm_source=twitter&utm_medium=social&fbclid=abc123#top"
        val res = OfflineUrlInspector.inspect(raw)

        assertEquals("https://example.com/article?id=42#top", res.cleanedUrl)
        assertEquals(listOf("utm_source", "utm_medium", "fbclid"), res.removedTrackers)
        assertEquals(OfflineRiskLevel.LOW, res.riskLevel)
    }

    @Test
    fun detectsUserInfoAtTrickAndDirectIp() {
        val spoof = OfflineUrlInspector.inspect("https://paypal.com@evil.example/login")
        assertEquals(OfflineRiskLevel.HIGH, spoof.riskLevel)
        assertEquals("evil.example", spoof.host)
        assertTrue(spoof.findings.any { it.title.contains("authority trick") })

        val ip = OfflineUrlInspector.inspect("http://192.168.1.50:8080/verify")
        assertEquals(OfflineRiskLevel.HIGH, ip.riskLevel)
        assertTrue(ip.findings.any { it.title.contains("Direct IP") })
        assertTrue(ip.findings.any { it.title.contains("Unencrypted HTTP") })
        assertTrue(ip.findings.any { it.title.contains("Non-standard port") })
    }

    @Test
    fun detectsPunycodeAndMixedScriptHomographs() {
        val puny = OfflineUrlInspector.inspect("https://xn--pple-43d.com/")
        assertEquals(OfflineRiskLevel.HIGH, puny.riskLevel)
        assertTrue(puny.findings.any { it.title.contains("Punycode") })

        // Cyrillic 'а' (U+0430) mixed with Latin "pple.com"
        val homograph = OfflineUrlInspector.inspect("https://\u0430pple.com/")
        assertEquals(OfflineRiskLevel.HIGH, homograph.riskLevel)
        assertTrue(homograph.findings.any { it.title.contains("Mixed-script homograph") })
    }

    @Test
    fun detectsShortenerRiskyExtensionAndDoubleExtension() {
        val shortener = OfflineUrlInspector.inspect("https://bit.ly/3xyz")
        assertEquals(OfflineRiskLevel.MODERATE, shortener.riskLevel)
        assertTrue(shortener.findings.any { it.title.contains("Shortened link") })

        val dbl = OfflineUrlInspector.inspect("https://example.com/files/invoice.pdf.apk")
        assertEquals(OfflineRiskLevel.HIGH, dbl.riskLevel)
        assertTrue(dbl.findings.any { it.title.contains("Risky download extension") })
        assertTrue(dbl.findings.any { it.title.contains("Double extension") })
    }

    @Test
    fun detectsEmbeddedRedirectAndBase64Parameter() {
        val encoded = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("hello world secret payload".toByteArray(Charsets.UTF_8))
        val res = OfflineUrlInspector.inspect(
            "https://example.com/go?next=https%3A%2F%2Ftarget.example%2Fpage&data=$encoded"
        )

        assertEquals(OfflineRiskLevel.MODERATE, res.riskLevel)
        assertTrue(res.findings.any { it.title.contains("Embedded redirect URL") })
        assertTrue(res.findings.any { it.title.contains("Base64-encoded value") })
    }
}
