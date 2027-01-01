package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.offline.OfflineTrackerDatabase
import com.quantum_prof.vtscansuite.offline.TrackerCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineTrackerDatabaseTest {

    @Test
    fun detectsKnownSdkSignaturesInDexBytes() {
        val sample = "prefix Lcom/google/android/gms/ads/AdView; middle Lcom/appsflyer/AppsFlyerLib; suffix"
            .toByteArray(Charsets.US_ASCII)

        val matches = OfflineTrackerDatabase.scanSingleBuffer(sample, "classes.dex")
        val ids = matches.map { it.signature.id }.toSet()

        assertTrue(ids.contains("admob"))
        assertTrue(ids.contains("appsflyer"))
        assertEquals(TrackerCategory.ADS, matches.first { it.signature.id == "admob" }.signature.category)
        assertEquals(listOf("classes.dex"), matches.first { it.signature.id == "admob" }.sources)
    }

    @Test
    fun mergesMatchesAcrossMultipleDexFilesWithoutDuplicates() {
        val matches = LinkedHashMap<String, Pair<String, MutableSet<String>>>()
        val dex1 = "Lcom/mixpanel/android/mpmetrics/MixpanelAPI;".toByteArray(Charsets.US_ASCII)
        val dex2 = "Lcom/mixpanel/android/mpmetrics/Tweaks; Lcom/onesignal/OneSignal;".toByteArray(Charsets.US_ASCII)

        OfflineTrackerDatabase.scanDexBytes(dex1, "classes.dex", matches)
        OfflineTrackerDatabase.scanDexBytes(dex2, "classes2.dex", matches)

        val finalized = OfflineTrackerDatabase.finalizeMatches(matches)
        val mixpanel = finalized.first { it.signature.id == "mixpanel" }

        assertEquals(listOf("classes.dex", "classes2.dex"), mixpanel.sources)
        assertTrue(finalized.any { it.signature.id == "onesignal" })
    }

    @Test
    fun returnsEmptyForUnrelatedBytes() {
        val clean = "Lcom/example/app/MainActivity; hello world".toByteArray(Charsets.US_ASCII)
        val matches = OfflineTrackerDatabase.scanSingleBuffer(clean)
        assertTrue(matches.isEmpty())
    }

    @Test
    fun containsAsciiHandlesBoundariesAndMissingNeedles() {
        val haystack = "abcdef".toByteArray(Charsets.US_ASCII)
        assertTrue(OfflineTrackerDatabase.containsAscii(haystack, "abc".toByteArray(Charsets.US_ASCII)))
        assertTrue(OfflineTrackerDatabase.containsAscii(haystack, "def".toByteArray(Charsets.US_ASCII)))
        assertTrue(OfflineTrackerDatabase.containsAscii(haystack, ByteArray(0)))
        assertFalse(OfflineTrackerDatabase.containsAscii(haystack, "defg".toByteArray(Charsets.US_ASCII)))
        assertFalse(OfflineTrackerDatabase.containsAscii(haystack, "xyz".toByteArray(Charsets.US_ASCII)))
    }

    @Test
    fun detectsExpandedSignaturesAndComputesPrivacyScore() {
        val cleanScore = OfflineTrackerDatabase.computePrivacyScore(emptyList())
        assertEquals(100, cleanScore)
        assertEquals("Very Clean", OfflineTrackerDatabase.privacyLabel(cleanScore))

        val sample = "Lcom/fullstory/FS; Lcom/criteo/publisher/Criteo; Lco/ab180/airbridge/Airbridge;"
            .toByteArray(Charsets.US_ASCII)
        val matches = OfflineTrackerDatabase.scanSingleBuffer(sample, "classes.dex")
        val ids = matches.map { it.signature.id }.toSet()

        assertTrue(ids.contains("fullstory"))
        assertTrue(ids.contains("criteo"))
        assertTrue(ids.contains("airbridge"))

        val score = OfflineTrackerDatabase.computePrivacyScore(matches)
        assertEquals(48, score)
        assertEquals("Heavy Tracking", OfflineTrackerDatabase.privacyLabel(score))
    }
}

