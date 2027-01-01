package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.ui.util.formatEpochSeconds
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {

    @Test
    fun formatFileSizeUsesEnglishDecimalSeparator() {
        assertEquals("–", formatFileSize(null))
        assertEquals("–", formatFileSize(0))
        assertEquals("–", formatFileSize(-5))
        assertEquals("1.0 KB", formatFileSize(1024L))
        assertEquals("1.5 MB", formatFileSize(1536L * 1024L))
    }

    @Test
    fun formatEpochSecondsHandlesInvalidAndValidTimestamps() {
        assertEquals("–", formatEpochSeconds(null))
        assertEquals("–", formatEpochSeconds(0))
        val formatted = formatEpochSeconds(1_700_000_000L)
        assertTrue(formatted.contains("2023"))
        assertTrue(formatted.contains("·"))
    }
}
