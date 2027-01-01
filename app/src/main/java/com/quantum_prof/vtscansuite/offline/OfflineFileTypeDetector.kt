package com.quantum_prof.vtscansuite.offline

import java.util.Locale

enum class FileVerdict(val label: String) {
    MATCH("Matches extension"),
    NO_EXTENSION("No extension to compare"),
    MISMATCH("Extension mismatch"),
    SPOOFED("Possible disguised file")
}

data class DetectedFormat(
    val shortName: String,
    val description: String,
    val mimeType: String,
    val expectedExtensions: Set<String>,
    val category: String,
    val isExecutableOrRisky: Boolean = false
)

data class FileOpenGuide(
    val recommendedApps: List<String>,
    val howToOpen: String,
    val suggestedExtension: String?,
    val suggestedFileName: String?,
    val canOpenDirectly: Boolean,
    val safetyWarning: String? = null
)

data class FileTypeInspection(
    val fileName: String,
    val claimedExtension: String?,
    val fileSizeBytes: Long,
    val detected: DetectedFormat,
    val verdict: FileVerdict,
    val warnings: List<String>,
    val hexDump: String,
    val isZipContainer: Boolean,
    val entropyBitsPerByte: Double = 0.0,
    val zipEntryCount: Int = 0,
    val zipUncompressedBytes: Long = 0L,
    val zipSampleEntries: List<String> = emptyList(),
    val zipRiskyEntries: List<String> = emptyList(),
    val md5: String? = null,
    val sha1: String? = null,
    val sha256: String? = null
)

/**
 * Pure JVM magic-byte file type detector with ZIP subtype inspection (APK/JAR/Office/EPUB),
 * Shannon entropy analysis, extension mismatch warnings, double-extension detection,
 * and RTL/zero-width spoof checks.
 */
object OfflineFileTypeDetector {

    private val BIDI_AND_INVISIBLE_CHARS = setOf(
        '\u202A', '\u202B', '\u202C', '\u202D', '\u202E', // LRE, RLE, PDF, LRO, RLO
        '\u2066', '\u2067', '\u2068', '\u2069',           // isolates
        '\u200E', '\u200F',                               // LRM, RLM
        '\u200B', '\u200C', '\u200D', '\uFEFF'            // zero-width
    )

    private val HARMLESS_DOC_IMAGE_EXTS = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf",
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "mp3", "mp4", "mov"
    )

    private val RISKY_EXTS = setOf(
        "exe", "dll", "apk", "xapk", "dex", "so", "elf", "msi", "bat",
        "cmd", "ps1", "vbs", "scr", "jar", "sh", "dmg", "pkg"
    )

    fun detect(
        header: ByteArray,
        fileName: String,
        fileSizeBytes: Long,
        zipEntryNames: List<String> = emptyList(),
        hexDumpBytes: Int = 48,
        entropySample: ByteArray = header,
        zipEntryCount: Int = zipEntryNames.size,
        zipUncompressedBytes: Long = 0L
    ): FileTypeInspection {
        val claimedExt = extractExtension(fileName)
        val isZipHeader = startsWith(header, 0x50, 0x4B, 0x03, 0x04) ||
            startsWith(header, 0x50, 0x4B, 0x05, 0x06) ||
            startsWith(header, 0x50, 0x4B, 0x07, 0x08)

        val detected = when {
            isZipHeader -> refineZipFormat(zipEntryNames, claimedExt)
            else -> matchMagic(header)
        }

        val warnings = mutableListOf<String>()

        // 1. RTL override / invisible Unicode spoofing
        val spoofChars = fileName.filter { it in BIDI_AND_INVISIBLE_CHARS }.toSet()
        if (spoofChars.isNotEmpty()) {
            val codes = spoofChars.joinToString(", ") { String.format(Locale.US, "U+%04X", it.code) }
            warnings += "Filename contains hidden/direction-override Unicode characters ($codes) often used to disguise extensions."
        }

        // 2. Double extension check
        val baseWithoutLast = fileName.substringBeforeLast('.', missingDelimiterValue = "")
        val previousExt = extractExtension(baseWithoutLast)
        val hasDoubleExtension = claimedExt != null && previousExt != null &&
            previousExt in HARMLESS_DOC_IMAGE_EXTS && claimedExt in RISKY_EXTS
        if (hasDoubleExtension) {
            warnings += "Double extension detected (\".$previousExt.$claimedExt\"): executable or package disguised behind a harmless extension."
        }

        // 3. Nested risky entries inside generic ZIP containers
        val zipRisky = if (isZipHeader && detected.shortName == "ZIP") {
            zipEntryNames.filter { name ->
                val entryExt = extractExtension(name)
                entryExt != null && entryExt in RISKY_EXTS
            }.take(12)
        } else {
            emptyList()
        }
        if (zipRisky.isNotEmpty()) {
            warnings += "Archive contains ${zipRisky.size} executable/package entry(s), e.g. \"${zipRisky.first()}\"."
        }

        // 4. High entropy note (possible encryption or packing)
        val entropy = calculateEntropy(entropySample)
        if (entropySample.size >= 256 && entropy >= 7.75 &&
            detected.category !in setOf("Archive", "Media", "Image") &&
            detected.shortName !in setOf("APK", "DOCX", "XLSX", "PPTX", "EPUB", "PDF")
        ) {
            warnings += String.format(
                Locale.US,
                "Very high entropy (%.2f bits/byte): content appears compressed, encrypted, or packed.",
                entropy
            )
        }

        // 5. Extension vs. true magic-byte verdict
        val verdict = when {
            spoofChars.isNotEmpty() || hasDoubleExtension -> FileVerdict.SPOOFED
            claimedExt == null -> FileVerdict.NO_EXTENSION
            detected.shortName == "Unknown" -> FileVerdict.NO_EXTENSION
            claimedExt in detected.expectedExtensions -> FileVerdict.MATCH
            detected.isExecutableOrRisky && claimedExt in HARMLESS_DOC_IMAGE_EXTS -> {
                warnings += "File claims to be \".$claimedExt\", but its header identifies it as ${detected.shortName} (${detected.description})."
                FileVerdict.SPOOFED
            }
            detected.shortName == "ZIP" && claimedExt in setOf("apk", "xapk", "apks", "jar", "docx", "xlsx", "pptx", "epub", "odt", "ods") ->
                FileVerdict.MATCH
            else -> {
                warnings += "Extension \".$claimedExt\" does not match detected format ${detected.shortName}."
                FileVerdict.MISMATCH
            }
        }

        return FileTypeInspection(
            fileName = fileName,
            claimedExtension = claimedExt,
            fileSizeBytes = fileSizeBytes,
            detected = detected,
            verdict = verdict,
            warnings = warnings,
            hexDump = formatHexDump(header, maxBytes = hexDumpBytes),
            isZipContainer = isZipHeader,
            entropyBitsPerByte = entropy,
            zipEntryCount = zipEntryCount,
            zipUncompressedBytes = zipUncompressedBytes,
            zipSampleEntries = zipEntryNames.take(30),
            zipRiskyEntries = zipRisky
        )
    }

    fun calculateEntropy(bytes: ByteArray): Double {
        if (bytes.isEmpty()) return 0.0
        val counts = IntArray(256)
        for (b in bytes) {
            counts[b.toInt() and 0xFF]++
        }
        val total = bytes.size.toDouble()
        var entropy = 0.0
        for (c in counts) {
            if (c > 0) {
                val p = c / total
                entropy -= p * (kotlin.math.ln(p) / kotlin.math.ln(2.0))
            }
        }
        return entropy
    }

    private fun refineZipFormat(entries: List<String>, claimedExt: String?): DetectedFormat {
        val lower = entries.map { it.lowercase(Locale.US) }
        return when {
            lower.any { it == "androidmanifest.xml" } -> DetectedFormat(
                shortName = "APK",
                description = "Android Application Package",
                mimeType = "application/vnd.android.package-archive",
                expectedExtensions = setOf("apk", "xapk", "apks"),
                category = "Package",
                isExecutableOrRisky = true
            )
            lower.any { it.startsWith("word/") } -> DetectedFormat(
                shortName = "DOCX",
                description = "Microsoft Word Document",
                mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                expectedExtensions = setOf("docx", "docm", "dotx"),
                category = "Document"
            )
            lower.any { it.startsWith("xl/") } -> DetectedFormat(
                shortName = "XLSX",
                description = "Microsoft Excel Spreadsheet",
                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                expectedExtensions = setOf("xlsx", "xlsm", "xltx"),
                category = "Document"
            )
            lower.any { it.startsWith("ppt/") } -> DetectedFormat(
                shortName = "PPTX",
                description = "Microsoft PowerPoint Presentation",
                mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                expectedExtensions = setOf("pptx", "pptm", "potx"),
                category = "Document"
            )
            lower.any { it == "meta-inf/manifest.mf" } && lower.any { it.endsWith(".class") } -> DetectedFormat(
                shortName = "JAR",
                description = "Java Archive",
                mimeType = "application/java-archive",
                expectedExtensions = setOf("jar", "war", "ear"),
                category = "Package",
                isExecutableOrRisky = true
            )
            lower.any { it == "mimetype" } && (claimedExt == "epub" || lower.any { it.startsWith("oebps/") || it.endsWith(".xhtml") }) -> DetectedFormat(
                shortName = "EPUB",
                description = "Electronic Publication Book",
                mimeType = "application/epub+zip",
                expectedExtensions = setOf("epub"),
                category = "Document"
            )
            else -> DetectedFormat(
                shortName = "ZIP",
                description = "ZIP Compressed Archive",
                mimeType = "application/zip",
                expectedExtensions = setOf("zip", "cbz", "whl", "aar", "jar", "apk", "xapk", "apks", "docx", "xlsx", "pptx", "epub", "odt", "ods"),
                category = "Archive"
            )
        }
    }

    private fun matchMagic(b: ByteArray): DetectedFormat = when {
        // Executables & binaries
        startsWith(b, 0x7F, 0x45, 0x4C, 0x46) -> DetectedFormat(
            "ELF", "Linux / Android Native Binary", "application/x-elf",
            setOf("elf", "so", "bin", "o", ""), "Executable", isExecutableOrRisky = true
        )
        startsWith(b, 0x64, 0x65, 0x78, 0x0A) -> DetectedFormat(
            "DEX", "Dalvik Executable (Android bytecode)", "application/octet-stream",
            setOf("dex"), "Executable", isExecutableOrRisky = true
        )
        startsWith(b, 0x64, 0x65, 0x79, 0x0A) -> DetectedFormat(
            "ODEX", "Optimized Dalvik Executable", "application/octet-stream",
            setOf("odex", "dey"), "Executable", isExecutableOrRisky = true
        )
        startsWith(b, 0x4D, 0x5A) -> DetectedFormat(
            "PE/EXE", "Windows Executable / DLL", "application/vnd.microsoft.portable-executable",
            setOf("exe", "dll", "sys", "scr", "ocx", "com"), "Executable", isExecutableOrRisky = true
        )
        startsWith(b, 0xCA, 0xFE, 0xBA, 0xBE) -> DetectedFormat(
            "CLASS", "Java Class / Fat Mach-O Binary", "application/java-vm",
            setOf("class", "dylib"), "Executable", isExecutableOrRisky = true
        )
        startsWith(b, 0xFE, 0xED, 0xFA, 0xCE) || startsWith(b, 0xFE, 0xED, 0xFA, 0xCF) ||
            startsWith(b, 0xCE, 0xFA, 0xED, 0xFE) || startsWith(b, 0xCF, 0xFA, 0xED, 0xFE) -> DetectedFormat(
            "Mach-O", "macOS / iOS Native Binary", "application/x-mach-binary",
            setOf("dylib", "so", "o", "bin"), "Executable", isExecutableOrRisky = true
        )
        startsWith(b, 0x00, 0x61, 0x73, 0x6D) -> DetectedFormat(
            "WASM", "WebAssembly Binary", "application/wasm",
            setOf("wasm"), "Executable", isExecutableOrRisky = true
        )
        startsWith(b, 0x23, 0x21) -> DetectedFormat(
            "Script", "Unix Shell / Shebang Script", "text/x-shellscript",
            setOf("sh", "bash", "py", "pl", "rb", "command"), "Script", isExecutableOrRisky = true
        )

        // Documents & databases
        startsWith(b, 0x25, 0x50, 0x44, 0x46, 0x2D) -> DetectedFormat(
            "PDF", "Portable Document Format", "application/pdf",
            setOf("pdf"), "Document"
        )
        startsWith(b, 0x7B, 0x5C, 0x72, 0x74, 0x66) -> DetectedFormat(
            "RTF", "Rich Text Format", "application/rtf",
            setOf("rtf"), "Document"
        )
        startsWith(b, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1) -> DetectedFormat(
            "OLE2", "Legacy Microsoft Office Document (DOC/XLS/PPT)", "application/x-ole-storage",
            setOf("doc", "xls", "ppt", "msi", "msg"), "Document"
        )
        startsWithAscii(b, "SQLite format 3") -> DetectedFormat(
            "SQLite", "SQLite 3 Database", "application/x-sqlite3",
            setOf("db", "sqlite", "sqlite3"), "Database"
        )

        // Images
        startsWith(b, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) -> DetectedFormat(
            "PNG", "PNG Image", "image/png",
            setOf("png"), "Image"
        )
        startsWith(b, 0xFF, 0xD8, 0xFF) -> DetectedFormat(
            "JPEG", "JPEG Image", "image/jpeg",
            setOf("jpg", "jpeg", "jpe", "jfif"), "Image"
        )
        startsWithAscii(b, "GIF87a") || startsWithAscii(b, "GIF89a") -> DetectedFormat(
            "GIF", "GIF Animated/Static Image", "image/gif",
            setOf("gif"), "Image"
        )
        startsWithAscii(b, "RIFF") && matchesAsciiAt(b, 8, "WEBP") -> DetectedFormat(
            "WEBP", "WebP Image", "image/webp",
            setOf("webp"), "Image"
        )
        startsWith(b, 0x42, 0x4D) && b.size >= 14 -> DetectedFormat(
            "BMP", "Windows Bitmap Image", "image/bmp",
            setOf("bmp", "dib"), "Image"
        )
        startsWith(b, 0x00, 0x00, 0x01, 0x00) -> DetectedFormat(
            "ICO", "Icon Image", "image/x-icon",
            setOf("ico"), "Image"
        )
        startsWith(b, 0x49, 0x49, 0x2A, 0x00) || startsWith(b, 0x4D, 0x4D, 0x00, 0x2A) -> DetectedFormat(
            "TIFF", "TIFF Image", "image/tiff",
            setOf("tif", "tiff"), "Image"
        )
        startsWithAscii(b, "8BPS") -> DetectedFormat(
            "PSD", "Adobe Photoshop Document", "image/vnd.adobe.photoshop",
            setOf("psd"), "Image"
        )

        // Archives
        startsWith(b, 0x52, 0x61, 0x72, 0x21, 0x1A, 0x07) -> DetectedFormat(
            "RAR", "RAR Compressed Archive", "application/vnd.rar",
            setOf("rar", "cbr"), "Archive"
        )
        startsWith(b, 0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C) -> DetectedFormat(
            "7z", "7-Zip Compressed Archive", "application/x-7z-compressed",
            setOf("7z"), "Archive"
        )
        startsWith(b, 0x1F, 0x8B) -> DetectedFormat(
            "GZIP", "GZIP Compressed Stream", "application/gzip",
            setOf("gz", "tgz", "gzip"), "Archive"
        )
        startsWith(b, 0x42, 0x5A, 0x68) -> DetectedFormat(
            "BZIP2", "BZIP2 Compressed Stream", "application/x-bzip2",
            setOf("bz2", "tbz2"), "Archive"
        )
        startsWith(b, 0xFD, 0x37, 0x7A, 0x58, 0x5A, 0x00) -> DetectedFormat(
            "XZ", "XZ Compressed Stream", "application/x-xz",
            setOf("xz", "txz"), "Archive"
        )
        startsWith(b, 0x28, 0xB5, 0x2F, 0xFD) -> DetectedFormat(
            "ZSTD", "Zstandard Compressed Archive", "application/zstd",
            setOf("zst", "tzst"), "Archive"
        )
        startsWith(b, 0x04, 0x22, 0x4D, 0x18) -> DetectedFormat(
            "LZ4", "LZ4 Compressed Frame", "application/x-lz4",
            setOf("lz4"), "Archive"
        )
        startsWithAscii(b, "MSCF") -> DetectedFormat(
            "CAB", "Windows Cabinet Archive", "application/vnd.ms-cab-compressed",
            setOf("cab"), "Archive"
        )
        b.size > 262 && matchesAsciiAt(b, 257, "ustar") -> DetectedFormat(
            "TAR", "POSIX TAR Archive", "application/x-tar",
            setOf("tar"), "Archive"
        )

        // Forensic, network capture & shortcut formats
        startsWith(b, 0x0A, 0x0D, 0x0D, 0x0A) -> DetectedFormat(
            "PCAPNG", "Next-Gen Packet Capture", "application/x-pcapng",
            setOf("pcapng", "pcap"), "Network"
        )
        startsWith(b, 0xD4, 0xC3, 0xB2, 0xA1) || startsWith(b, 0xA1, 0xB2, 0xC3, 0xD4) -> DetectedFormat(
            "PCAP", "Packet Capture File", "application/vnd.tcpdump.pcap",
            setOf("pcap", "cap"), "Network"
        )
        startsWith(b, 0x4C, 0x00, 0x00, 0x00, 0x01, 0x14, 0x02, 0x00) -> DetectedFormat(
            "LNK", "Windows Shell Shortcut", "application/x-ms-shortcut",
            setOf("lnk"), "Executable", isExecutableOrRisky = true
        )
        startsWithAscii(b, "d8:announce") || startsWithAscii(b, "d13:announce") -> DetectedFormat(
            "TORRENT", "BitTorrent Metadata File", "application/x-bittorrent",
            setOf("torrent"), "Metadata"
        )
        startsWithAscii(b, "-----BEGIN ") -> DetectedFormat(
            "PEM", "PEM Certificate / Key Block", "application/x-pem-file",
            setOf("pem", "crt", "cer", "key", "csr", "pub"), "Certificate"
        )
        startsWith(b, 0xEF, 0xBB, 0xBF) -> DetectedFormat(
            "UTF-8 BOM", "UTF-8 Text with Byte Order Mark", "text/plain",
            setOf("txt", "csv", "json", "xml", "log", "ps1", "bat"), "Text / Markup"
        )

        // Media
        matchesAsciiAt(b, 4, "ftyp") -> refineFtyp(b)
        startsWith(b, 0x1A, 0x45, 0xDF, 0xA3) -> DetectedFormat(
            "MKV/WebM", "Matroska / WebM Media", "video/x-matroska",
            setOf("mkv", "webm", "mka"), "Media"
        )
        startsWithAscii(b, "RIFF") && matchesAsciiAt(b, 8, "AVI ") -> DetectedFormat(
            "AVI", "AVI Video Container", "video/x-msvideo",
            setOf("avi"), "Media"
        )
        startsWithAscii(b, "RIFF") && matchesAsciiAt(b, 8, "WAVE") -> DetectedFormat(
            "WAV", "WAV Audio", "audio/wav",
            setOf("wav", "wave"), "Media"
        )
        startsWithAscii(b, "ID3") || (b.size >= 2 && (b[0].toInt() and 0xFF) == 0xFF && (b[1].toInt() and 0xE0) == 0xE0) -> DetectedFormat(
            "MP3", "MP3 Audio", "audio/mpeg",
            setOf("mp3"), "Media"
        )
        startsWithAscii(b, "OggS") -> DetectedFormat(
            "OGG", "Ogg Media Container", "audio/ogg",
            setOf("ogg", "oga", "ogv", "opus"), "Media"
        )
        startsWithAscii(b, "fLaC") -> DetectedFormat(
            "FLAC", "FLAC Lossless Audio", "audio/flac",
            setOf("flac"), "Media"
        )

        // Structured text / markup
        looksLikeText(b) -> classifyText(b)

        else -> DetectedFormat(
            "Unknown", "Unrecognized Binary Format", "application/octet-stream",
            emptySet(), "Other"
        )
    }

    private fun refineFtyp(b: ByteArray): DetectedFormat {
        val brand = if (b.size >= 12) String(b, 8, 4, Charsets.US_ASCII).lowercase(Locale.US) else ""
        return when {
            brand.startsWith("heic") || brand.startsWith("heix") || brand.startsWith("mif1") -> DetectedFormat(
                "HEIC", "HEIF / HEIC Image", "image/heic",
                setOf("heic", "heif"), "Image"
            )
            brand.startsWith("avif") -> DetectedFormat(
                "AVIF", "AVIF Image", "image/avif",
                setOf("avif"), "Image"
            )
            brand.startsWith("m4a") -> DetectedFormat(
                "M4A", "MPEG-4 Audio", "audio/mp4",
                setOf("m4a", "mp4"), "Media"
            )
            brand.startsWith("qt") -> DetectedFormat(
                "MOV", "QuickTime Video", "video/quicktime",
                setOf("mov", "qt"), "Media"
            )
            else -> DetectedFormat(
                "MP4", "MPEG-4 Media Container", "video/mp4",
                setOf("mp4", "m4v", "m4a", "3gp", "mov"), "Media"
            )
        }
    }

    private fun classifyText(b: ByteArray): DetectedFormat {
        val sample = String(b, 0, b.size.coerceAtMost(256), Charsets.UTF_8).trimStart().lowercase(Locale.US)
        return when {
            sample.startsWith("<!doctype html") || sample.startsWith("<html") -> DetectedFormat(
                "HTML", "HTML Web Page", "text/html",
                setOf("html", "htm"), "Text / Markup"
            )
            sample.contains("<svg") -> DetectedFormat(
                "SVG", "Scalable Vector Graphics", "image/svg+xml",
                setOf("svg"), "Image"
            )
            sample.startsWith("<?xml") -> DetectedFormat(
                "XML", "XML Document", "application/xml",
                setOf("xml", "plist", "xsd", "svg", "kml"), "Text / Markup"
            )
            sample.startsWith("{") || sample.startsWith("[") -> DetectedFormat(
                "JSON", "JSON Data", "application/json",
                setOf("json", "geojson", "har"), "Text / Markup"
            )
            else -> DetectedFormat(
                "Text", "Plain Text File", "text/plain",
                setOf("txt", "log", "md", "csv", "ini", "cfg", "conf", "yaml", "yml", "kt", "java", "py", "js", "ts", "css", "html", "xml", "json"),
                "Text / Markup"
            )
        }
    }

    private fun looksLikeText(b: ByteArray): Boolean {
        if (b.isEmpty()) return false
        val limit = b.size.coerceAtMost(256)
        var printable = 0
        for (i in 0 until limit) {
            val v = b[i].toInt() and 0xFF
            if (v == 0) return false
            if (v in 32..126 || v == 9 || v == 10 || v == 13 || v >= 160) printable++
        }
        return printable.toFloat() / limit >= 0.88f
    }

    private fun extractExtension(name: String): String? {
        val clean = name.substringAfterLast('/').substringAfterLast('\\')
        val dot = clean.lastIndexOf('.')
        if (dot <= 0 || dot == clean.length - 1) return null
        return clean.substring(dot + 1).lowercase(Locale.US)
    }

    private fun startsWith(data: ByteArray, vararg prefix: Int): Boolean {
        if (data.size < prefix.size) return false
        for (i in prefix.indices) {
            if ((data[i].toInt() and 0xFF) != prefix[i]) return false
        }
        return true
    }

    private fun startsWithAscii(data: ByteArray, text: String): Boolean =
        matchesAsciiAt(data, 0, text)

    private fun matchesAsciiAt(data: ByteArray, offset: Int, text: String): Boolean {
        if (data.size < offset + text.length) return false
        for (i in text.indices) {
            if ((data[offset + i].toInt() and 0xFF) != text[i].code) return false
        }
        return true
    }

    fun formatHexDump(bytes: ByteArray, maxBytes: Int = 48): String {
        val count = bytes.size.coerceAtMost(maxBytes)
        if (count == 0) return "(empty file)"
        val sb = StringBuilder()
        var offset = 0
        while (offset < count) {
            sb.append(String.format(Locale.US, "%02X  ", offset))
            val rowEnd = (offset + 8).coerceAtMost(count)
            for (i in offset until rowEnd) {
                sb.append(String.format(Locale.US, "%02X ", bytes[i].toInt() and 0xFF))
            }
            repeat(offset + 8 - rowEnd) { sb.append("   ") }
            sb.append(" ")
            for (i in offset until rowEnd) {
                val c = bytes[i].toInt() and 0xFF
                sb.append(if (c in 32..126) c.toChar() else '.')
            }
            if (rowEnd < count) sb.append('\n')
            offset += 8
        }
        return sb.toString()
    }

    fun suggestRenamedFileName(fileName: String, detected: DetectedFormat): String? {
        val primaryExt = detected.expectedExtensions.firstOrNull { it.isNotBlank() } ?: return null
        val cleanName = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .filter { it !in BIDI_AND_INVISIBLE_CHARS }
            .trim()
        val claimedExt = extractExtension(cleanName)
        if (claimedExt != null && claimedExt in detected.expectedExtensions && cleanName == fileName.substringAfterLast('/').substringAfterLast('\\').trim()) {
            return null
        }
        val base = when {
            claimedExt != null -> cleanName.substringBeforeLast('.')
            else -> cleanName.trimEnd('.')
        }.trim()
        val safeBase = if (base.isEmpty()) "file" else base
        return "$safeBase.$primaryExt"
    }

    fun buildOpenGuide(inspection: FileTypeInspection): FileOpenGuide {
        val detected = inspection.detected
        val isRisky = detected.isExecutableOrRisky
        val isSpoofed = inspection.verdict == FileVerdict.SPOOFED
        val primaryExt = detected.expectedExtensions.firstOrNull { it.isNotBlank() }
        val suggestedName = if (isRisky) null else suggestRenamedFileName(inspection.fileName, detected)

        val guidePair: Pair<List<String>, String> = when (detected.shortName) {
            // Executables, packages & scripts (analysis only)
            "APK" -> listOf("Sentinel APK Inspector", "ZArchiver (inspect)", "jadx (desktop)") to
                "This is an Android app package. Only install APKs from trusted sources; if you received it unexpectedly or without a proper .apk name, inspect its contents or scan it on VirusTotal first."
            "JAR" -> listOf("Java Runtime (desktop)", "7-Zip / ZArchiver (inspect)", "jadx") to
                "Java archives can run code on computers. Inspect it like a ZIP archive using ZArchiver or 7-Zip instead of launching it directly."
            "PE/EXE" -> listOf("VirusTotal Scan", "7-Zip (inspect)", "Windows (trusted only)") to
                "This is a Windows executable/DLL and cannot run on Android. Do not run it on a PC unless you trust the source—scan its hash on VirusTotal first."
            "ELF" -> listOf("VirusTotal Scan", "Hex Viewer", "readelf / Ghidra (desktop)") to
                "This is a Linux/Android native binary. It is not meant to be opened by normal user apps; inspect it safely with binary analysis tools or scan it first."
            "DEX", "ODEX" -> listOf("jadx (desktop)", "APKTool", "VirusTotal Scan") to
                "This is Android Dalvik bytecode extracted from an app package. Normal apps cannot open it; inspect it with jadx on a computer."
            "CLASS" -> listOf("jd-gui / jadx (desktop)", "CFR Decompiler", "Hex Viewer") to
                "This is compiled Java bytecode (or a fat macOS binary). Open it only inside a decompiler or binary analyzer."
            "Mach-O" -> listOf("VirusTotal Scan", "otool / Ghidra (desktop)", "Hex Viewer") to
                "This is a macOS/iOS native binary and cannot run on Android. Analyze it on a desktop or scan it on VirusTotal."
            "WASM" -> listOf("WebAssembly Studio", "wabt / wasm2wat (desktop)", "Hex Viewer") to
                "This is a compiled WebAssembly binary module. Inspect it using WebAssembly developer tools rather than opening it directly."
            "Script" -> listOf("QuickEdit (view as text)", "Acode", "Notepad++ / VS Code") to
                "This is an executable shell or scripting file. View it as plain text only—do not run it unless you understand and trust every line."
            "LNK" -> listOf("VirusTotal Scan", "Hex Viewer", "LECmd (desktop)") to
                "This is a Windows shortcut file, which can point to hidden commands on a PC. Do not double-click it on Windows; scan it first."

            // Documents & Databases
            "PDF" -> listOf("Google Drive PDF Viewer", "Adobe Acrobat", "MuPDF / Librera") to
                "Save a copy ending in .pdf or tap Open with… to view it in any PDF reader."
            "DOCX" -> listOf("Microsoft Word", "Google Docs", "Collabora Office") to
                "Save a copy ending in .docx or open it directly in Word, Google Docs, or LibreOffice."
            "XLSX" -> listOf("Microsoft Excel", "Google Sheets", "Collabora Office") to
                "Save a copy ending in .xlsx or open it directly in Excel, Google Sheets, or LibreOffice."
            "PPTX" -> listOf("Microsoft PowerPoint", "Google Slides", "Collabora Office") to
                "Save a copy ending in .pptx or open it directly in PowerPoint, Google Slides, or LibreOffice."
            "OLE2" -> listOf("Microsoft Office", "Google Docs/Sheets/Slides", "LibreOffice") to
                "This is a legacy Microsoft Office container (.doc, .xls, or .ppt). Try saving it as .doc first; if it fails, try .xls or .ppt in Office or LibreOffice."
            "RTF" -> listOf("Google Docs", "Microsoft Word", "QuickEdit") to
                "Save a copy ending in .rtf and open it in a document viewer or text editor."
            "EPUB" -> listOf("ReadEra", "Google Play Books", "Librera / Moon+ Reader") to
                "This is an e-book. Save a copy ending in .epub and open it in any e-book reader app."
            "SQLite" -> listOf("SQLite Viewer", "DB Browser for SQLite (desktop)", "aShell / Termux") to
                "This is a local SQLite database. Save a copy ending in .db and open it with a SQLite viewer app or DB Browser on a computer."

            // Images
            "PNG", "JPEG", "GIF", "WEBP", "BMP" -> listOf("Google Photos", "Gallery", "Fossify Gallery") to
                "Save a copy with the .$primaryExt extension so gallery apps index it, or tap Open with… to view it right away."
            "ICO" -> listOf("Google Photos", "Fossify Gallery", "IrfanView / GIMP (desktop)") to
                "This is an icon image. Save a copy ending in .ico and open it in a gallery viewer or image editor."
            "TIFF" -> listOf("Fossify Gallery", "Adobe Photoshop / Snapseed", "IrfanView (desktop)") to
                "TIFF is a high-detail image format. Save it as .tiff; some built-in galleries may need a dedicated viewer."
            "PSD" -> listOf("Photopea (web)", "Adobe Photoshop", "GIMP / Krita (desktop)") to
                "This is a layered Photoshop file. Save a copy ending in .psd and open it in Photopea, Photoshop, GIMP, or Krita."
            "HEIC", "AVIF" -> listOf("Google Photos", "Fossify Gallery", "VLC") to
                "This is a modern high-efficiency photo format. Save it as .$primaryExt and open it in Google Photos or an up-to-date gallery app."
            "SVG" -> listOf("Chrome / Firefox", "SVG Viewer", "Inkscape (desktop)") to
                "SVG is a vector image stored as XML text. Save it as .svg and open it in a browser or vector editor."

            // Archives
            "ZIP" -> listOf("ZArchiver", "RAR", "Files by Google / 7-Zip") to
                "Save a copy ending in .zip and extract or inspect it with ZArchiver, Files, or 7-Zip before opening anything inside."
            "RAR", "7z" -> listOf("ZArchiver", "RAR", "7-Zip (desktop)") to
                "Save a copy ending in .$primaryExt and extract it with ZArchiver, RAR, or 7-Zip."
            "GZIP", "BZIP2", "XZ", "ZSTD", "LZ4", "CAB", "TAR" -> listOf("ZArchiver", "7-Zip (desktop)", "Termux") to
                "This is a compressed archive/stream. Save a copy ending in .$primaryExt and open it with ZArchiver (Android) or 7-Zip (desktop)."

            // Network, Metadata & Certificates
            "PCAPNG", "PCAP" -> listOf("Wireshark (desktop)", "PCAPdroid", "tshark") to
                "This is a network packet capture file. Save it as .$primaryExt and analyze it in Wireshark on a computer or a PCAP viewer."
            "TORRENT" -> listOf("LibreTorrent", "Flud", "qBittorrent (desktop)") to
                "This is a BitTorrent metadata file (it does not contain the actual media). Save it as .torrent and open it in a torrent client."
            "PEM" -> listOf("QuickEdit / Notepad++", "OpenSSL (desktop)", "KeyStore Explorer") to
                "This is a text-encoded certificate or key block. Open it in a text editor or certificate tool to inspect—never share private key files."

            // Media
            "MP4", "MOV", "MKV/WebM", "AVI" -> listOf("VLC", "MX Player", "MPV") to
                "Save a copy ending in .$primaryExt and open it in VLC or another video player (VLC handles almost all codecs)."
            "WAV", "MP3", "OGG", "FLAC", "M4A" -> listOf("VLC", "Musicolet", "Google Files / MPV") to
                "Save a copy ending in .$primaryExt and play it with VLC or your music player."

            // Text & Markup
            "HTML" -> listOf("Chrome / Firefox", "QuickEdit", "VS Code") to
                "Save a copy ending in .html to view it in a browser, or inspect its source code safely in a text editor first."
            "XML", "JSON", "Text", "UTF-8 BOM" -> listOf("QuickEdit", "Acode", "VS Code / Notepad++") to
                "This is readable text/data. Save a copy ending in .$primaryExt and open it with any code or text editor."

            // Fallback
            else -> listOf("Hex Viewer", "VirusTotal Scan", "TrID / file (desktop)") to
                "The format could not be identified by its magic bytes. It may be encrypted, corrupted, or a proprietary app file—check the Hex Dump below or scan it on VirusTotal."
        }

        val safetyWarning = when {
            isSpoofed && isRisky ->
                "Direct open is blocked: this file is disguised as a harmless type, but its real signature is ${detected.shortName}. Do not open or rename it to run it—scan it on VirusTotal first."
            isSpoofed ->
                "Direct open is blocked: this filename contains suspicious spoofing characters or a double extension. Inspect the warnings below before opening."
            isRisky ->
                "Direct open is disabled for safety: ${detected.shortName} files can contain executable code or scripts. Only inspect with safe analysis tools."
            detected.shortName == "ZIP" && inspection.zipRiskyEntries.isNotEmpty() ->
                "This archive contains executable/package files (${inspection.zipRiskyEntries.joinToString(", ").take(80)}). Inspect the entries before extracting or opening anything."
            else -> null
        }

        val canOpenDirectly = !isRisky && !isSpoofed && detected.shortName != "Unknown"

        return FileOpenGuide(
            recommendedApps = guidePair.first,
            howToOpen = guidePair.second,
            suggestedExtension = primaryExt,
            suggestedFileName = suggestedName,
            canOpenDirectly = canOpenDirectly,
            safetyWarning = safetyWarning
        )
    }
}
