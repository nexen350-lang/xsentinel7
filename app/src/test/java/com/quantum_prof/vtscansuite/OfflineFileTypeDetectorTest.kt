package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.offline.FileVerdict
import com.quantum_prof.vtscansuite.offline.OfflineFileTypeDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFileTypeDetectorTest {

    @Test
    fun detectsMatchingPngAndPdfMagicBytes() {
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D)
        val png = OfflineFileTypeDetector.detect(pngHeader, "photo.png", 1024L)
        assertEquals("PNG", png.detected.shortName)
        assertEquals(FileVerdict.MATCH, png.verdict)
        assertTrue(png.warnings.isEmpty())

        val pdfHeader = "%PDF-1.7\n".toByteArray(Charsets.US_ASCII)
        val pdf = OfflineFileTypeDetector.detect(pdfHeader, "report.pdf", 2048L)
        assertEquals("PDF", pdf.detected.shortName)
        assertEquals(FileVerdict.MATCH, pdf.verdict)
    }

    @Test
    fun detectsDisguisedExecutableAndMismatch() {
        val peHeader = byteArrayOf(0x4D, 0x5A, 0x90.toByte(), 0x00, 0x03, 0x00)
        val spoofed = OfflineFileTypeDetector.detect(peHeader, "invoice.pdf", 4096L)
        assertEquals("PE/EXE", spoofed.detected.shortName)
        assertEquals(FileVerdict.SPOOFED, spoofed.verdict)
        assertTrue(spoofed.warnings.isNotEmpty())

        val elfHeader = byteArrayOf(0x7F, 0x45, 0x4C, 0x46, 0x02, 0x01)
        val elf = OfflineFileTypeDetector.detect(elfHeader, "libnative.jpg", 8192L)
        assertEquals("ELF", elf.detected.shortName)
        assertEquals(FileVerdict.SPOOFED, elf.verdict)
    }

    @Test
    fun detectsDoubleExtensionAndRtlOverrideSpoofing() {
        val peHeader = byteArrayOf(0x4D, 0x5A, 0x90.toByte(), 0x00)
        val doubleExt = OfflineFileTypeDetector.detect(peHeader, "invoice.pdf.exe", 4096L)
        assertEquals(FileVerdict.SPOOFED, doubleExt.verdict)
        assertTrue(doubleExt.warnings.any { it.contains("Double extension") })

        val pdfHeader = "%PDF-1.5".toByteArray(Charsets.US_ASCII)
        val rtlName = "doc\u202Efdp.exe"
        val rtl = OfflineFileTypeDetector.detect(pdfHeader, rtlName, 1024L)
        assertEquals(FileVerdict.SPOOFED, rtl.verdict)
        assertTrue(rtl.warnings.any { it.contains("U+202E") })
    }

    @Test
    fun refinesZipSubtypesCorrectly() {
        val zipHeader = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00)

        val apk = OfflineFileTypeDetector.detect(
            header = zipHeader,
            fileName = "app.apk",
            fileSizeBytes = 10_000L,
            zipEntryNames = listOf("classes.dex", "AndroidManifest.xml")
        )
        assertEquals("APK", apk.detected.shortName)
        assertEquals(FileVerdict.MATCH, apk.verdict)
        assertTrue(apk.isZipContainer)

        val disguisedApk = OfflineFileTypeDetector.detect(
            header = zipHeader,
            fileName = "photo.jpg",
            fileSizeBytes = 10_000L,
            zipEntryNames = listOf("AndroidManifest.xml")
        )
        assertEquals("APK", disguisedApk.detected.shortName)
        assertEquals(FileVerdict.SPOOFED, disguisedApk.verdict)

        val docx = OfflineFileTypeDetector.detect(
            header = zipHeader,
            fileName = "notes.docx",
            fileSizeBytes = 5_000L,
            zipEntryNames = listOf("[Content_Types].xml", "word/document.xml")
        )
        assertEquals("DOCX", docx.detected.shortName)
        assertEquals(FileVerdict.MATCH, docx.verdict)

        val jar = OfflineFileTypeDetector.detect(
            header = zipHeader,
            fileName = "tool.jar",
            fileSizeBytes = 5_000L,
            zipEntryNames = listOf("META-INF/MANIFEST.MF", "com/example/Main.class")
        )
        assertEquals("JAR", jar.detected.shortName)
        assertEquals(FileVerdict.MATCH, jar.verdict)
    }

    @Test
    fun handlesNoExtensionAndFormatsHexDump() {
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val noExt = OfflineFileTypeDetector.detect(pngHeader, "blob", 8L)
        assertEquals(FileVerdict.NO_EXTENSION, noExt.verdict)
        assertFalse(noExt.isZipContainer)

        val dump = OfflineFileTypeDetector.formatHexDump(pngHeader)
        assertTrue(dump.startsWith("00  89 50 4E 47 0D 0A 1A 0A"))
        assertTrue(dump.contains(".PNG"))
        assertEquals("(empty file)", OfflineFileTypeDetector.formatHexDump(ByteArray(0)))
    }

    @Test
    fun calculatesEntropyAndFlagsRiskyZipEntries() {
        val zeros = ByteArray(1024) { 0 }
        assertEquals(0.0, OfflineFileTypeDetector.calculateEntropy(zeros), 0.001)

        val uniform = ByteArray(256) { it.toByte() }
        assertEquals(8.0, OfflineFileTypeDetector.calculateEntropy(uniform), 0.001)

        val zipHeader = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00)
        val zipWithExe = OfflineFileTypeDetector.detect(
            header = zipHeader,
            fileName = "bundle.zip",
            fileSizeBytes = 2048L,
            zipEntryNames = listOf("readme.txt", "dropper.exe")
        )
        assertEquals("ZIP", zipWithExe.detected.shortName)
        assertTrue(zipWithExe.zipRiskyEntries.contains("dropper.exe"))
        assertTrue(zipWithExe.warnings.any { it.contains("executable/package") })

        val pemHeader = "-----BEGIN CERTIFICATE-----\nMII".toByteArray(Charsets.US_ASCII)
        val pem = OfflineFileTypeDetector.detect(pemHeader, "cert.pem", 512L)
        assertEquals("PEM", pem.detected.shortName)
        assertEquals(FileVerdict.MATCH, pem.verdict)

        val zstdHeader = byteArrayOf(0x28, 0xB5.toByte(), 0x2F, 0xFD.toByte(), 0x00, 0x00)
        val zstd = OfflineFileTypeDetector.detect(zstdHeader, "archive.zst", 512L)
        assertEquals("ZSTD", zstd.detected.shortName)
        assertEquals(FileVerdict.MATCH, zstd.verdict)
    }

    @Test
    fun suggestsRenamedFilenamesForMissingAndWeirdExtensions() {
        val pdfHeader = "%PDF-1.7\n".toByteArray(Charsets.US_ASCII)
        val noExtPdf = OfflineFileTypeDetector.detect(pdfHeader, "mystery", 1024L)
        assertEquals("mystery.pdf", OfflineFileTypeDetector.suggestRenamedFileName("mystery", noExtPdf.detected))
        assertEquals("mystery.pdf", OfflineFileTypeDetector.suggestRenamedFileName("mystery.", noExtPdf.detected))
        assertNull(OfflineFileTypeDetector.suggestRenamedFileName("report.pdf", noExtPdf.detected))
        assertNull(OfflineFileTypeDetector.suggestRenamedFileName("REPORT.PDF", noExtPdf.detected))

        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val weirdExtPng = OfflineFileTypeDetector.detect(pngHeader, "scan.xyz", 512L)
        assertEquals("scan.png", OfflineFileTypeDetector.suggestRenamedFileName("scan.xyz", weirdExtPng.detected))
        assertEquals(FileVerdict.MISMATCH, weirdExtPng.verdict)

        val unknown = OfflineFileTypeDetector.detect(byteArrayOf(0x01, 0x02, 0x03, 0x04), "blob", 4L)
        assertNull(OfflineFileTypeDetector.suggestRenamedFileName("blob", unknown.detected))
    }

    @Test
    fun buildsOpenGuidesAndBlocksRiskyOrSpoofedFiles() {
        val pdfHeader = "%PDF-1.7\n".toByteArray(Charsets.US_ASCII)
        val safePdf = OfflineFileTypeDetector.detect(pdfHeader, "doc_no_ext", 2048L)
        val pdfGuide = OfflineFileTypeDetector.buildOpenGuide(safePdf)
        assertTrue(pdfGuide.canOpenDirectly)
        assertNull(pdfGuide.safetyWarning)
        assertEquals("pdf", pdfGuide.suggestedExtension)
        assertEquals("doc_no_ext.pdf", pdfGuide.suggestedFileName)
        assertTrue(pdfGuide.recommendedApps.isNotEmpty())
        assertTrue(pdfGuide.howToOpen.isNotBlank())

        val jpegHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        val weirdJpg = OfflineFileTypeDetector.detect(jpegHeader, "photo.bin", 4096L)
        val jpgGuide = OfflineFileTypeDetector.buildOpenGuide(weirdJpg)
        assertTrue(jpgGuide.canOpenDirectly)
        assertEquals("photo.jpg", jpgGuide.suggestedFileName)

        val peHeader = byteArrayOf(0x4D, 0x5A, 0x90.toByte(), 0x00, 0x03, 0x00)
        val spoofedExe = OfflineFileTypeDetector.detect(peHeader, "invoice.pdf", 4096L)
        val exeGuide = OfflineFileTypeDetector.buildOpenGuide(spoofedExe)
        assertFalse(exeGuide.canOpenDirectly)
        assertNull(exeGuide.suggestedFileName)
        assertNotNull(exeGuide.safetyWarning)

        val zipHeader = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00)
        val apk = OfflineFileTypeDetector.detect(
            header = zipHeader,
            fileName = "unknown_file",
            fileSizeBytes = 10_000L,
            zipEntryNames = listOf("AndroidManifest.xml")
        )
        val apkGuide = OfflineFileTypeDetector.buildOpenGuide(apk)
        assertFalse(apkGuide.canOpenDirectly)
        assertNull(apkGuide.suggestedFileName)
        assertNotNull(apkGuide.safetyWarning)

        val zipWithExe = OfflineFileTypeDetector.detect(
            header = zipHeader,
            fileName = "bundle.zip",
            fileSizeBytes = 2048L,
            zipEntryNames = listOf("readme.txt", "dropper.exe")
        )
        val zipGuide = OfflineFileTypeDetector.buildOpenGuide(zipWithExe)
        assertTrue(zipGuide.canOpenDirectly)
        assertNotNull(zipGuide.safetyWarning)

        val rtlPdf = OfflineFileTypeDetector.detect(pdfHeader, "note\u202Efdp.exe", 512L)
        val rtlGuide = OfflineFileTypeDetector.buildOpenGuide(rtlPdf)
        assertFalse(rtlGuide.canOpenDirectly)
        assertNotNull(rtlGuide.safetyWarning)
        assertEquals("notefdp.pdf", rtlGuide.suggestedFileName)

        val unknown = OfflineFileTypeDetector.detect(byteArrayOf(0x01, 0x02, 0x03, 0x04), "mystery", 4L)
        val unknownGuide = OfflineFileTypeDetector.buildOpenGuide(unknown)
        assertFalse(unknownGuide.canOpenDirectly)
        assertNull(unknownGuide.suggestedExtension)
        assertNull(unknownGuide.suggestedFileName)
    }
}

