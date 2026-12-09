package com.quantum_prof.vtscansuite.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScanTargetClassifierTest {

    @Test
    fun classifiesHashes() {
        val md5 = "44d88612fea8a8f36de82e1278abb02f"
        val sha1 = "3395856ce81f2b7382dee72602f798b642f14140"
        val sha256 = "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f"

        assertEquals(ClassifiedTarget(ScanTargetType.HASH, md5), ScanTargetClassifier.classify(md5))
        assertEquals(ClassifiedTarget(ScanTargetType.HASH, sha1), ScanTargetClassifier.classify("  $sha1  "))
        assertEquals(
            ClassifiedTarget(ScanTargetType.HASH, sha256),
            ScanTargetClassifier.classify(sha256.uppercase())
        )
    }

    @Test
    fun classifiesIpAddresses() {
        assertEquals(ClassifiedTarget(ScanTargetType.IP, "8.8.8.8"), ScanTargetClassifier.classify("8.8.8.8"))
        assertEquals(
            ClassifiedTarget(ScanTargetType.IP, "2001:4860:4860::8888"),
            ScanTargetClassifier.classify("2001:4860:4860::8888")
        )
    }

    @Test
    fun classifiesDomainsAndUrls() {
        assertEquals(
            ClassifiedTarget(ScanTargetType.DOMAIN, "example.com"),
            ScanTargetClassifier.classify("EXAMPLE.COM")
        )
        assertEquals(
            ClassifiedTarget(ScanTargetType.URL, "https://example.com/path"),
            ScanTargetClassifier.classify("https://example.com/path")
        )
        assertEquals(
            ClassifiedTarget(ScanTargetType.URL, "999.999.999.999"),
            ScanTargetClassifier.classify("999.999.999.999")
        )
        assertNull(ScanTargetClassifier.classify("   "))
    }

    @Test
    fun detectsExternalTargetsSafely() {
        assertEquals(
            ClassifiedTarget(ScanTargetType.URL, "https://example.org/login?a=1"),
            ScanTargetClassifier.detectExternalTarget("Check this link: https://example.org/login?a=1).")
        )
        assertEquals(
            ClassifiedTarget(ScanTargetType.IP, "1.1.1.1"),
            ScanTargetClassifier.detectExternalTarget(" 1.1.1.1 ")
        )
        assertEquals(
            ClassifiedTarget(ScanTargetType.DOMAIN, "sub.example.net"),
            ScanTargetClassifier.detectExternalTarget("sub.example.net")
        )
        assertNull(ScanTargetClassifier.detectExternalTarget("Just a normal clipboard note"))
    }

    @Test
    fun buildsVtGuiUrlAndNormalizesUrls() {
        assertEquals(
            "https://www.virustotal.com/gui/ip-address/8.8.8.8",
            ScanTargetClassifier.vtGuiUrl("ip_address", "8.8.8.8")
        )
        assertEquals(
            "https://www.virustotal.com/gui/domain/example.com",
            ScanTargetClassifier.vtGuiUrl("domain", "example.com")
        )
        assertEquals("https://example.com/Path", ScanTargetClassifier.normalizeUrl("HTTPS://example.com/Path"))
        assertEquals(listOf("https://example.com", "http://example.com"), ScanTargetClassifier.urlVariants("example.com"))
    }
}
