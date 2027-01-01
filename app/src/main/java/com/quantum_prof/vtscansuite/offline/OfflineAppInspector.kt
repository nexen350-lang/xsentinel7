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
    val authority: String? = null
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

/**
 * On-device Android inspector for APK tracker scanning, exported component auditing,
 * and magic-byte file type detection. Performs zero network access.
 */
object OfflineAppInspector {

    private const val MAX_DEX_ENTRY_BYTES = 24 * 1024 * 1024
    private const val MAX_ZIP_PEEK_ENTRIES = 120
    private const val HEADER_READ_BYTES = 512
    private const val INSPECT_CACHE_DIR = "offline_inspect"

    suspend fun scanApkFileForTrackers(
        apkFile: File,
        displayName: String,
        packageName: String? = null
    ): Result<ApkTrackerReport> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val started = System.currentTimeMillis()
            val matches = LinkedHashMap<String, Pair<String, MutableSet<String>>>()
            var dexCount = 0
            var skipped = 0

            ZipFile(apkFile).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (!isDexEntry(entry.name)) continue
                    if (entry.size > MAX_DEX_ENTRY_BYTES) {
                        skipped++
                        continue
                    }
                    val bytes = zip.getInputStream(entry).use { readBounded(it, MAX_DEX_ENTRY_BYTES) }
                    if (bytes == null) {
                        skipped++
                        continue
                    }
                    dexCount++
                    OfflineTrackerDatabase.scanDexBytes(bytes, entry.name, matches)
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
        uri: Uri
    ): Result<ApkTrackerReport> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val started = System.currentTimeMillis()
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
                            val bytes = readBounded(zis, MAX_DEX_ENTRY_BYTES)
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
        uri: Uri
    ): Result<FileTypeInspection> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val meta = queryUriMeta(context, uri)
            val fileName = meta.displayName ?: "unknown"
            val header = context.contentResolver.openInputStream(uri)?.use { input ->
                readHeader(input, HEADER_READ_BYTES)
            } ?: throw IllegalStateException("Unable to read the selected file.")

            val isZipHeader = header.size >= 4 &&
                (header[0].toInt() and 0xFF) == 0x50 &&
                (header[1].toInt() and 0xFF) == 0x4B &&
                (header[2].toInt() and 0xFF) in setOf(0x03, 0x05, 0x07)

            val zipEntries = if (isZipHeader) {
                runCatchingCancellable { peekZipEntryNames(context, uri) }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            OfflineFileTypeDetector.detect(
                header = header,
                fileName = fileName,
                fileSizeBytes = meta.sizeBytes,
                zipEntryNames = zipEntries
            )
        }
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
                    isProtected = perm != null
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
                    isProtected = perm != null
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
                    isProtected = perm != null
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
                    authority = prv.authority
                )
            }
        }

        val sorted = items.sortedWith(
            compareBy<ExportedComponentItem> { it.isProtected }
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

    private fun peekZipEntryNames(context: Context, uri: Uri): List<String> {
        val names = mutableListOf<String>()
        val input = context.contentResolver.openInputStream(uri) ?: return emptyList()
        input.use { raw ->
            ZipInputStream(raw).use { zis ->
                var entry = zis.nextEntry
                while (entry != null && names.size < MAX_ZIP_PEEK_ENTRIES) {
                    names += entry.name
                    zis.closeEntry()
                    val lower = entry.name.lowercase(Locale.US)
                    if (lower == "androidmanifest.xml") break
                    entry = zis.nextEntry
                }
            }
        }
        return names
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
