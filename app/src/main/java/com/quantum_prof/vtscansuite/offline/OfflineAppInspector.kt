package com.quantum_prof.vtscansuite.offline

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.quantum_prof.vtscansuite.data.util.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

data class ApkTrackerReport(
    val targetName: String,
    val packageName: String?,
    val dexCount: Int,
    val skippedOversizedDex: Int,
    val scanDurationMs: Long,
    val matches: List<TrackerMatch>
)

enum class ComponentKind(val label: String) {
    ACTIVITY("Activity"),
    SERVICE("Service"),
    RECEIVER("Receiver"),
    PROVIDER("Provider")
}

data class ExportedComponentItem(
    val kind: ComponentKind,
    val fullName: String,
    val shortName: String,
    val permissionNote: String?,
    val isProtected: Boolean,
    val authority: String? = null,
    val riskLevel: OfflineRiskLevel = if (isProtected) OfflineRiskLevel.LOW else OfflineRiskLevel.MODERATE,
    val grantUriPermissions: Boolean = false,
    val enabled: Boolean = true,
    val processName: String? = null,
    val directBootAware: Boolean = false
)

data class ExportedComponentsReport(
    val targetName: String,
    val packageName: String?,
    val versionName: String?,
    val totalExported: Int,
    val unprotectedCount: Int,
    val activityCount: Int,
    val serviceCount: Int,
    val receiverCount: Int,
    val providerCount: Int,
    val components: List<ExportedComponentItem>
)

data class FileHashes(
    val md5: String,
    val sha1: String,
    val sha256: String
)

/**
 * On-device Android inspector for APK tracker scanning, exported component auditing,
 * and magic-byte file type detection with entropy, ZIP inspection, and streaming hashes.
 * Performs zero network access.
 */
object OfflineAppInspector {

    private const val MAX_ZIP_PEEK_ENTRIES = 120
    private const val HEADER_READ_BYTES = 512
    private const val ENTROPY_SAMPLE_BYTES = 128 * 1024
    private const val INSPECT_CACHE_DIR = "offline_inspect"

    suspend fun scanApkFileForTrackers(
        apkFile: File,
        displayName: String,
        packageName: String? = null,
        extraSplitFiles: List<File> = emptyList(),
        maxDexSizeMb: Int = 24
    ): Result<ApkTrackerReport> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val started = System.currentTimeMillis()
            val maxDexBytes = (maxDexSizeMb.coerceIn(8, 64)) * 1024 * 1024
            val matches = LinkedHashMap<String, Pair<String, MutableSet<String>>>()
            var dexCount = 0
            var skipped = 0

            val targets = buildList {
                add(apkFile to "")
                extraSplitFiles.forEach { split ->
                    if (split.exists() && split.canRead()) {
                        add(split to "${split.name}:")
                    }
                }
            }

            for ((file, sourcePrefix) in targets) {
                runCatching {
                    ZipFile(file).use { zip ->
                        val entries = zip.entries()
                        while (entries.hasMoreElements()) {
                            val entry = entries.nextElement()
                            if (!isDexEntry(entry.name)) continue
                            if (entry.size > maxDexBytes) {
                                skipped++
                                continue
                            }
                            val bytes = zip.getInputStream(entry).use { readBounded(it, maxDexBytes) }
                            if (bytes == null) {
                                skipped++
                                continue
                            }
                            dexCount++
                            OfflineTrackerDatabase.scanDexBytes(bytes, sourcePrefix + entry.name, matches)
                        }
                    }
                }
            }

            ApkTrackerReport(
                targetName = displayName,
                packageName = packageName,
                dexCount = dexCount,
                skippedOversizedDex = skipped,
                scanDurationMs = (System.currentTimeMillis() - started).coerceAtLeast(1L),
                matches = OfflineTrackerDatabase.finalizeMatches(matches)
            )
        }
    }

    suspend fun scanApkUriForTrackers(
        context: Context,
        uri: Uri,
        maxDexSizeMb: Int = 24
    ): Result<ApkTrackerReport> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val started = System.currentTimeMillis()
            val maxDexBytes = (maxDexSizeMb.coerceIn(8, 64)) * 1024 * 1024
            val displayName = queryUriMeta(context, uri).displayName ?: "selected.apk"
            val matches = LinkedHashMap<String, Pair<String, MutableSet<String>>>()
            var dexCount = 0
            var skipped = 0

            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Unable to open the selected APK file.")
            input.use { raw ->
                ZipInputStream(raw).use { zis ->
                    var entry: ZipEntry? = zis.nextEntry
                    while (entry != null) {
                        if (isDexEntry(entry.name)) {
                            val bytes = readBounded(zis, maxDexBytes)
                            if (bytes == null) {
                                skipped++
                            } else {
                                dexCount++
                                OfflineTrackerDatabase.scanDexBytes(bytes, entry.name, matches)
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            ApkTrackerReport(
                targetName = displayName,
                packageName = null,
                dexCount = dexCount,
                skippedOversizedDex = skipped,
                scanDurationMs = (System.currentTimeMillis() - started).coerceAtLeast(1L),
                matches = OfflineTrackerDatabase.finalizeMatches(matches)
            )
        }
    }

    suspend fun inspectInstalledAppComponents(
        context: Context,
        packageName: String,
        displayName: String
    ): Result<ExportedComponentsReport> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val pm = context.packageManager
            val flags = PackageManager.GET_ACTIVITIES or
                PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS
            val info = getPackageInfoCompat(pm, packageName, flags)
            buildComponentsReport(info, displayName)
        }
    }

    suspend fun inspectApkUriComponents(
        context: Context,
        uri: Uri
    ): Result<ExportedComponentsReport> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val displayName = queryUriMeta(context, uri).displayName ?: "selected.apk"
            val dir = File(context.cacheDir, INSPECT_CACHE_DIR).apply { mkdirs() }
            val tempFile = File(dir, "inspect_${System.currentTimeMillis()}.apk")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("Unable to read the selected APK file.")

                val pm = context.packageManager
                val flags = PackageManager.GET_ACTIVITIES or
                    PackageManager.GET_SERVICES or
                    PackageManager.GET_RECEIVERS or
                    PackageManager.GET_PROVIDERS
                val info = getPackageArchiveInfoCompat(pm, tempFile.absolutePath, flags)
                    ?: throw IllegalStateException("Selected file does not appear to be a valid APK.")
                buildComponentsReport(info, displayName)
            } finally {
                runCatching { tempFile.delete() }
            }
        }
    }

    suspend fun inspectUriFileType(
        context: Context,
        uri: Uri,
        hexDumpBytes: Int = 96,
        maxZipPreviewEntries: Int = MAX_ZIP_PEEK_ENTRIES,
        computeHashes: Boolean = false
    ): Result<FileTypeInspection> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val meta = queryUriMeta(context, uri)
            val fileName = meta.displayName ?: "unknown"
            val sample = context.contentResolver.openInputStream(uri)?.use { input ->
                readHeader(input, ENTROPY_SAMPLE_BYTES)
            } ?: throw IllegalStateException("Unable to read the selected file.")
            val header = if (sample.size > HEADER_READ_BYTES) sample.copyOf(HEADER_READ_BYTES) else sample

            val isZipHeader = header.size >= 4 &&
                (header[0].toInt() and 0xFF) == 0x50 &&
                (header[1].toInt() and 0xFF) == 0x4B &&
                (header[2].toInt() and 0xFF) in setOf(0x03, 0x05, 0x07)

            val zipStats = if (isZipHeader) {
                runCatchingCancellable { peekZipStats(context, uri, maxZipPreviewEntries) }
                    .getOrDefault(ZipPeekStats(emptyList(), 0, 0L))
            } else {
                ZipPeekStats(emptyList(), 0, 0L)
            }

            val detected = OfflineFileTypeDetector.detect(
                header = header,
                fileName = fileName,
                fileSizeBytes = meta.sizeBytes,
                zipEntryNames = zipStats.names,
                hexDumpBytes = hexDumpBytes,
                entropySample = sample,
                zipEntryCount = zipStats.totalCount,
                zipUncompressedBytes = zipStats.totalUncompressedBytes
            )

            if (computeHashes) {
                val hashes = computeUriHashesInternal(context, uri)
                detected.copy(md5 = hashes.md5, sha1 = hashes.sha1, sha256 = hashes.sha256)
            } else {
                detected
            }
        }
    }

    suspend fun computeUriHashes(context: Context, uri: Uri): Result<FileHashes> =
        withContext(Dispatchers.IO) {
            runCatchingCancellable { computeUriHashesInternal(context, uri) }
        }

    private fun computeUriHashesInternal(context: Context, uri: Uri): FileHashes {
        val md5 = java.security.MessageDigest.getInstance("MD5")
        val sha1 = java.security.MessageDigest.getInstance("SHA-1")
        val sha256 = java.security.MessageDigest.getInstance("SHA-256")
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open file for hashing.")
        input.buffered(64 * 1024).use { stream ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                md5.update(buf, 0, read)
                sha1.update(buf, 0, read)
                sha256.update(buf, 0, read)
            }
        }
        return FileHashes(
            md5 = md5.digest().joinToString("") { "%02x".format(Locale.US, it) },
            sha1 = sha1.digest().joinToString("") { "%02x".format(Locale.US, it) },
            sha256 = sha256.digest().joinToString("") { "%02x".format(Locale.US, it) }
        )
    }

    private fun buildComponentsReport(
        info: PackageInfo,
        displayName: String
    ): ExportedComponentsReport {
        val pkg = info.packageName
        val items = mutableListOf<ExportedComponentItem>()

        info.activities?.forEach { act ->
            if (act.exported) {
                val perm = act.permission?.takeIf { it.isNotBlank() }
                items += ExportedComponentItem(
                    kind = ComponentKind.ACTIVITY,
                    fullName = act.name,
                    shortName = shortenComponentName(act.name, pkg),
                    permissionNote = perm,
                    isProtected = perm != null,
                    riskLevel = if (perm != null) OfflineRiskLevel.LOW else OfflineRiskLevel.MODERATE,
                    enabled = act.enabled,
                    processName = act.processName?.takeIf { it != pkg },
                    directBootAware = act.directBootAware
                )
            }
        }
        info.services?.forEach { svc ->
            if (svc.exported) {
                val perm = svc.permission?.takeIf { it.isNotBlank() }
                items += ExportedComponentItem(
                    kind = ComponentKind.SERVICE,
                    fullName = svc.name,
                    shortName = shortenComponentName(svc.name, pkg),
                    permissionNote = perm,
                    isProtected = perm != null,
                    riskLevel = if (perm != null) OfflineRiskLevel.LOW else OfflineRiskLevel.HIGH,
                    enabled = svc.enabled,
                    processName = svc.processName?.takeIf { it != pkg },
                    directBootAware = svc.directBootAware
                )
            }
        }
        info.receivers?.forEach { rcv ->
            if (rcv.exported) {
                val perm = rcv.permission?.takeIf { it.isNotBlank() }
                items += ExportedComponentItem(
                    kind = ComponentKind.RECEIVER,
                    fullName = rcv.name,
                    shortName = shortenComponentName(rcv.name, pkg),
                    permissionNote = perm,
                    isProtected = perm != null,
                    riskLevel = if (perm != null) OfflineRiskLevel.LOW else OfflineRiskLevel.MODERATE,
                    enabled = rcv.enabled,
                    processName = rcv.processName?.takeIf { it != pkg },
                    directBootAware = rcv.directBootAware
                )
            }
        }
        info.providers?.forEach { prv ->
            if (prv.exported) {
                val readPerm = prv.readPermission?.takeIf { it.isNotBlank() }
                val writePerm = prv.writePermission?.takeIf { it.isNotBlank() }
                val permNote = when {
                    readPerm != null && writePerm != null && readPerm == writePerm -> readPerm
                    readPerm != null && writePerm != null -> "R: $readPerm · W: $writePerm"
                    readPerm != null -> "R: $readPerm (write unprotected)"
                    writePerm != null -> "W: $writePerm (read unprotected)"
                    else -> null
                }
                val isFullyProtected = readPerm != null && writePerm != null
                items += ExportedComponentItem(
                    kind = ComponentKind.PROVIDER,
                    fullName = prv.name,
                    shortName = shortenComponentName(prv.name, pkg),
                    permissionNote = permNote,
                    isProtected = isFullyProtected,
                    authority = prv.authority,
                    riskLevel = when {
                        isFullyProtected && !prv.grantUriPermissions -> OfflineRiskLevel.LOW
                        isFullyProtected && prv.grantUriPermissions -> OfflineRiskLevel.MODERATE
                        else -> OfflineRiskLevel.HIGH
                    },
                    grantUriPermissions = prv.grantUriPermissions,
                    enabled = prv.enabled,
                    processName = prv.processName?.takeIf { it != pkg },
                    directBootAware = prv.directBootAware
                )
            }
        }

        val sorted = items.sortedWith(
            compareByDescending<ExportedComponentItem> { it.riskLevel.ordinal }
                .thenBy { it.isProtected }
                .thenBy { it.kind.ordinal }
                .thenBy { it.shortName.lowercase(Locale.US) }
        )

        return ExportedComponentsReport(
            targetName = displayName,
            packageName = pkg,
            versionName = info.versionName,
            totalExported = sorted.size,
            unprotectedCount = sorted.count { !it.isProtected },
            activityCount = sorted.count { it.kind == ComponentKind.ACTIVITY },
            serviceCount = sorted.count { it.kind == ComponentKind.SERVICE },
            receiverCount = sorted.count { it.kind == ComponentKind.RECEIVER },
            providerCount = sorted.count { it.kind == ComponentKind.PROVIDER },
            components = sorted
        )
    }

    private data class ZipPeekStats(
        val names: List<String>,
        val totalCount: Int,
        val totalUncompressedBytes: Long
    )

    private fun peekZipStats(context: Context, uri: Uri, maxNames: Int): ZipPeekStats {
        val names = mutableListOf<String>()
        var totalCount = 0
        var totalUncompressed = 0L
        val input = context.contentResolver.openInputStream(uri)
            ?: return ZipPeekStats(emptyList(), 0, 0L)
        input.use { raw ->
            ZipInputStream(raw).use { zis ->
                var entry = zis.nextEntry
                while (entry != null && totalCount < 2500) {
                    totalCount++
                    if (names.size < maxNames) {
                        names += entry.name
                    }
                    if (entry.size > 0) {
                        totalUncompressed += entry.size
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return ZipPeekStats(names, totalCount, totalUncompressed)
    }

    private fun shortenComponentName(fullName: String, packageName: String?): String {
        if (!packageName.isNullOrBlank() && fullName.startsWith("$packageName.")) {
            return fullName.removePrefix("$packageName.")
        }
        return fullName.substringAfterLast('.')
    }

    private fun isDexEntry(name: String): Boolean {
        val clean = name.lowercase(Locale.US)
        return !clean.contains('/') && clean.startsWith("classes") && clean.endsWith(".dex")
    }

    private fun readHeader(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArray(maxBytes)
        var total = 0
        while (total < maxBytes) {
            val read = input.read(out, total, maxBytes - total)
            if (read <= 0) break
            total += read
        }
        return if (total == maxBytes) out else out.copyOf(total)
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray? {
        val baos = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            baos.write(buffer, 0, read)
        }
        return baos.toByteArray()
    }

    private data class UriMeta(val displayName: String?, val sizeBytes: Long)

    private fun queryUriMeta(context: Context, uri: Uri): UriMeta {
        var name: String? = null
        var size = 0L
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx != -1 && !cursor.isNull(nameIdx)) {
                            name = cursor.getString(nameIdx)
                        }
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx != -1 && !cursor.isNull(sizeIdx)) {
                            size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                        }
                    }
                }
            }
        }
        return UriMeta(displayName = name ?: uri.lastPathSegment, sizeBytes = size)
    }

    @Suppress("DEPRECATION")
    private fun getPackageInfoCompat(pm: PackageManager, packageName: String, flags: Int): PackageInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageInfo(packageName, flags)
        }

    @Suppress("DEPRECATION")
    private fun getPackageArchiveInfoCompat(pm: PackageManager, apkPath: String, flags: Int): PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageArchiveInfo(apkPath, flags)
        }
}
