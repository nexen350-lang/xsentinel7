package com.quantum_prof.vtscansuite.offline

import android.content.ContentValues
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.quantum_prof.vtscansuite.data.util.runCatchingCancellable
import com.quantum_prof.vtscansuite.domain.usecase.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.OutputStream
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

data class SigningCertInfo(
    val subject: String,
    val issuer: String,
    val sha256Fingerprint: String,
    val sha1Fingerprint: String,
    val signatureAlgorithm: String,
    val validFromMs: Long,
    val validUntilMs: Long,
    val isExpired: Boolean,
    val isDebugCert: Boolean,
    val signingSchemeLabel: String
)

data class ApkMetadata(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val apkFile: File,
    val apkSizeBytes: Long,
    val splitApkFiles: List<File>,
    val totalBundleSizeBytes: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val compileSdk: Int = 0,
    val firstInstallTimeMs: Long,
    val lastUpdateTimeMs: Long,
    val installerSource: String,
    val dataDir: String = "",
    val abis: List<String>,
    val isSystem: Boolean,
    val enabled: Boolean = true,
    val isDebuggable: Boolean,
    val allowBackup: Boolean = false,
    val isTestOnly: Boolean = false,
    val hasLargeHeap: Boolean = false,
    val permissionCount: Int,
    val signingCert: SigningCertInfo? = null
)

data class ExtractedApkResult(
    val fileName: String,
    val locationLabel: String,
    val sizeBytes: Long,
    val isBundle: Boolean = false
)

data class BatchExtractSummary(
    val succeeded: Int,
    val failed: Int,
    val totalBytes: Long,
    val folderLabel: String
)

/**
 * Offline APK inspector and extractor. Uses MediaStore (Downloads/<subfolder>) on Android 11+
 * and FileProvider cache sharing so zero storage permissions and zero network calls are needed.
 */
object ApkExtractorInspector {

    private const val SHARED_APK_DIR = "shared_apks"
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    private const val ZIP_MIME_TYPE = "application/zip"
    private const val SHARE_CACHE_MAX_AGE_MS = 30L * 60L * 1000L

    suspend fun inspectApk(context: Context, app: InstalledApp): Result<ApkMetadata> =
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val pm = context.packageManager
                val info = getPackageInfoCompat(pm, app.packageName)
                val appInfo = info.applicationInfo

                val splitFiles = appInfo?.splitSourceDirs
                    ?.mapNotNull { path -> File(path).takeIf { it.exists() && it.canRead() } }
                    .orEmpty()

                val baseSize = app.apkFile.length().coerceAtLeast(app.apkSize)
                val totalBundleSize = baseSize + splitFiles.sumOf { it.length() }

                val abis = LinkedHashSet<String>()
                collectAbisFromZip(app.apkFile, abis)
                splitFiles.forEach { split -> collectAbisFromZip(split, abis) }

                val installerPkg = runCatching {
                    pm.getInstallSourceInfo(app.packageName).installingPackageName
                }.getOrNull()

                val flags = appInfo?.flags ?: 0
                val compileSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appInfo?.compileSdkVersion ?: 0
                } else {
                    0
                }

                ApkMetadata(
                    appName = app.name,
                    packageName = app.packageName,
                    versionName = info.versionName ?: app.versionName ?: "—",
                    versionCode = info.longVersionCode,
                    apkFile = app.apkFile,
                    apkSizeBytes = baseSize,
                    splitApkFiles = splitFiles,
                    totalBundleSizeBytes = totalBundleSize,
                    minSdk = appInfo?.minSdkVersion ?: 0,
                    targetSdk = appInfo?.targetSdkVersion ?: 0,
                    compileSdk = compileSdk,
                    firstInstallTimeMs = info.firstInstallTime,
                    lastUpdateTimeMs = info.lastUpdateTime,
                    installerSource = friendlyInstallerName(installerPkg, app.isSystem),
                    dataDir = appInfo?.dataDir.orEmpty(),
                    abis = abis.toList().sorted(),
                    isSystem = app.isSystem,
                    enabled = appInfo?.enabled ?: true,
                    isDebuggable = (flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
                    allowBackup = (flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0,
                    isTestOnly = (flags and ApplicationInfo.FLAG_TEST_ONLY) != 0,
                    hasLargeHeap = (flags and ApplicationInfo.FLAG_LARGE_HEAP) != 0,
                    permissionCount = info.requestedPermissions?.size ?: 0,
                    signingCert = extractSigningCert(info)
                )
            }
        }

    suspend fun computeMultiHashes(apkFile: File): Result<FileHashes> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val md5 = MessageDigest.getInstance("MD5")
            val sha1 = MessageDigest.getInstance("SHA-1")
            val sha256 = MessageDigest.getInstance("SHA-256")
            apkFile.inputStream().buffered(64 * 1024).use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    md5.update(buffer, 0, read)
                    sha1.update(buffer, 0, read)
                    sha256.update(buffer, 0, read)
                }
            }
            FileHashes(
                md5 = md5.digest().toHexPlain(),
                sha1 = sha1.digest().toHexPlain(),
                sha256 = sha256.digest().toHexPlain()
            )
        }
    }

    suspend fun saveApkToDownloads(
        context: Context,
        metadata: ApkMetadata,
        settings: ApkExtractorSettings = ApkExtractorSettings(),
        asBundle: Boolean = settings.exportSplitsAsBundle && metadata.splitApkFiles.isNotEmpty()
    ): Result<ExtractedApkResult> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            if (!metadata.apkFile.exists() || !metadata.apkFile.canRead()) {
                throw IllegalStateException("Base APK file is not readable on this device.")
            }

            val writeBundle = asBundle && metadata.splitApkFiles.isNotEmpty()
            val extension = if (writeBundle) "apks" else "apk"
            val mimeType = if (writeBundle) ZIP_MIME_TYPE else APK_MIME_TYPE
            val fileName = buildOutputFileName(metadata, settings.fileNameTemplate, extension)
            val subfolder = sanitizeSubfolder(settings.subfolderName)
            val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$subfolder"

            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create destination file in Downloads.")

            try {
                var writtenBytes = metadata.apkSizeBytes
                resolver.openOutputStream(itemUri)?.use { output ->
                    writtenBytes = if (writeBundle) {
                        writeSplitBundleZip(metadata, output)
                    } else {
                        copyFileToStream(metadata.apkFile, output)
                    }
                } ?: throw IllegalStateException("Could not open output stream for Downloads.")

                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                    put(MediaStore.Downloads.SIZE, writtenBytes)
                }
                resolver.update(itemUri, doneValues, null, null)

                ExtractedApkResult(
                    fileName = fileName,
                    locationLabel = "Downloads/$subfolder/$fileName",
                    sizeBytes = writtenBytes,
                    isBundle = writeBundle
                )
            } catch (t: Throwable) {
                runCatching { resolver.delete(itemUri, null, null) }
                throw t
            }
        }
    }

    suspend fun batchSaveApksToDownloads(
        context: Context,
        apps: List<InstalledApp>,
        settings: ApkExtractorSettings,
        onProgress: (completed: Int, total: Int, currentName: String) -> Unit
    ): BatchExtractSummary = withContext(Dispatchers.IO) {
        val subfolder = sanitizeSubfolder(settings.subfolderName)
        var ok = 0
        var fail = 0
        var bytes = 0L

        apps.forEachIndexed { index, app ->
            withContext(Dispatchers.Main) {
                onProgress(index, apps.size, app.name)
            }
            val inspected = inspectApk(context, app).getOrNull()
            if (inspected == null) {
                fail++
            } else {
                val res = saveApkToDownloads(context, inspected, settings)
                res.onSuccess {
                    ok++
                    bytes += it.sizeBytes
                }.onFailure {
                    fail++
                }
            }
        }
        withContext(Dispatchers.Main) {
            onProgress(apps.size, apps.size, "Done")
        }
        BatchExtractSummary(
            succeeded = ok,
            failed = fail,
            totalBytes = bytes,
            folderLabel = "Downloads/$subfolder"
        )
    }

    suspend fun prepareShareApkUri(
        context: Context,
        metadata: ApkMetadata,
        settings: ApkExtractorSettings = ApkExtractorSettings(),
        asBundle: Boolean = settings.exportSplitsAsBundle && metadata.splitApkFiles.isNotEmpty()
    ): Result<Triple<Uri, String, String>> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            if (!metadata.apkFile.exists() || !metadata.apkFile.canRead()) {
                throw IllegalStateException("Base APK file is not readable on this device.")
            }

            val shareDir = File(context.cacheDir, SHARED_APK_DIR).apply { mkdirs() }
            cleanupOldCachedApks(shareDir)

            val writeBundle = asBundle && metadata.splitApkFiles.isNotEmpty()
            val extension = if (writeBundle) "apks" else "apk"
            val mimeType = if (writeBundle) ZIP_MIME_TYPE else APK_MIME_TYPE
            val fileName = buildOutputFileName(metadata, settings.fileNameTemplate, extension)
            val dest = File(shareDir, fileName)

            dest.outputStream().buffered(64 * 1024).use { output ->
                if (writeBundle) {
                    writeSplitBundleZip(metadata, output)
                } else {
                    copyFileToStream(metadata.apkFile, output)
                }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                dest
            )
            Triple(uri, fileName, mimeType)
        }
    }

    fun buildOutputFileName(
        metadata: ApkMetadata,
        template: ApkFileNameTemplate = ApkFileNameTemplate.NAME_VERSION,
        extension: String = "apk"
    ): String {
        val safeName = sanitizeSegment(metadata.appName).ifBlank { sanitizeSegment(metadata.packageName) }
        val safePkg = sanitizeSegment(metadata.packageName).ifBlank { "app" }
        val safeVersion = sanitizeSegment(metadata.versionName.takeIf { it != "—" }.orEmpty())
            .ifBlank { metadata.versionCode.toString() }
        val safeExt = sanitizeSegment(extension).ifBlank { "apk" }

        val stem = when (template) {
            ApkFileNameTemplate.NAME_VERSION -> "${safeName}_v$safeVersion"
            ApkFileNameTemplate.PACKAGE_VERSION -> "${safePkg}_v$safeVersion"
            ApkFileNameTemplate.NAME_CODE -> "${safeName}_${metadata.versionCode}"
            ApkFileNameTemplate.NAME_ONLY -> safeName
        }
        return "$stem.$safeExt"
    }

    private fun copyFileToStream(source: File, output: OutputStream): Long {
        var total = 0L
        source.inputStream().buffered(64 * 1024).use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                output.write(buf, 0, read)
                total += read
            }
        }
        return total
    }

    private fun writeSplitBundleZip(metadata: ApkMetadata, output: OutputStream): Long {
        var totalInputBytes = 0L
        val usedNames = HashSet<String>()
        ZipOutputStream(output.buffered(64 * 1024)).use { zos ->
            // Base APK stored uncompressed (STORED) or fast DEFLATE; default level 1 keeps large bundles snappy.
            zos.setLevel(1)
            val entries = buildList {
                add("base.apk" to metadata.apkFile)
                metadata.splitApkFiles.forEachIndexed { idx, file ->
                    val raw = sanitizeSegment(file.nameWithoutExtension).ifBlank { "split_$idx" }
                    var candidate = if (raw.endsWith(".apk", ignoreCase = true)) raw else "$raw.apk"
                    var suffix = 1
                    while (candidate in usedNames || candidate == "base.apk") {
                        candidate = "${raw}_$suffix.apk"
                        suffix++
                    }
                    add(candidate to file)
                }
            }
            entries.forEach { (entryName, file) ->
                if (!file.exists() || !file.canRead()) return@forEach
                usedNames += entryName
                val entry = ZipEntry(entryName).apply {
                    time = file.lastModified()
                }
                zos.putNextEntry(entry)
                totalInputBytes += copyFileToStream(file, zos)
                zos.closeEntry()
            }
            zos.finish()
        }
        return totalInputBytes
    }

    private fun extractSigningCert(info: PackageInfo): SigningCertInfo? = runCatching {
        val signingInfo = info.signingInfo ?: return null
        val signers = if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo.signingCertificateHistory
        }
        val firstSig = signers?.firstOrNull() ?: return null
        val certFactory = CertificateFactory.getInstance("X.509")
        val cert = certFactory.generateCertificate(ByteArrayInputStream(firstSig.toByteArray())) as? X509Certificate
            ?: return null

        val encoded = cert.encoded
        val sha256 = MessageDigest.getInstance("SHA-256").digest(encoded).toHexColon()
        val sha1 = MessageDigest.getInstance("SHA-1").digest(encoded).toHexColon()
        val subject = cert.subjectX500Principal?.name.orEmpty().ifBlank { "Unknown" }
        val issuer = cert.issuerX500Principal?.name.orEmpty().ifBlank { "Unknown" }
        val validFrom = cert.notBefore?.time ?: 0L
        val validUntil = cert.notAfter?.time ?: 0L
        val isExpired = validUntil > 0L && System.currentTimeMillis() > validUntil
        val isDebug = subject.contains("CN=Android Debug", ignoreCase = true) ||
            issuer.contains("CN=Android Debug", ignoreCase = true)
        val schemeLabel = when {
            signingInfo.hasMultipleSigners() -> "Multiple Signers (${signers.size})"
            (signers.size > 1) -> "Key Rotation (${signers.size} certs)"
            else -> "Single Signer (v2/v3+)"
        }

        SigningCertInfo(
            subject = subject,
            issuer = issuer,
            sha256Fingerprint = sha256,
            sha1Fingerprint = sha1,
            signatureAlgorithm = cert.sigAlgName ?: "Unknown",
            validFromMs = validFrom,
            validUntilMs = validUntil,
            isExpired = isExpired,
            isDebugCert = isDebug,
            signingSchemeLabel = schemeLabel
        )
    }.getOrNull()

    private fun ByteArray.toHexPlain(): String =
        joinToString("") { "%02x".format(Locale.US, it) }

    private fun ByteArray.toHexColon(): String =
        joinToString(":") { "%02X".format(Locale.US, it) }

    private fun sanitizeSubfolder(raw: String): String = raw
        .replace(Regex("[^A-Za-z0-9_-]"), "")
        .take(32)
        .ifBlank { "Sentinel" }

    private fun sanitizeSegment(raw: String): String = raw
        .replace(Regex("[^A-Za-z0-9._-]+"), "_")
        .trim('_', '.', '-')
        .take(48)

    private fun cleanupOldCachedApks(dir: File) {
        val cutoff = System.currentTimeMillis() - SHARE_CACHE_MAX_AGE_MS
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    private fun collectAbisFromZip(file: File, target: MutableSet<String>) {
        runCatching {
            ZipFile(file).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val name = entries.nextElement().name
                    if (name.startsWith("lib/") && name.endsWith(".so")) {
                        val abi = name.removePrefix("lib/").substringBefore('/')
                        if (abi.isNotBlank() && !abi.contains('/')) {
                            target += abi
                        }
                    }
                }
            }
        }
    }

    private fun friendlyInstallerName(installerPackage: String?, isSystem: Boolean): String =
        when (installerPackage) {
            "com.android.vending" -> "Google Play"
            "com.sec.android.app.samsungapps" -> "Galaxy Store"
            "com.amazon.venezia" -> "Amazon Appstore"
            "org.fdroid.fdroid" -> "F-Droid"
            "com.aurora.store" -> "Aurora Store"
            "com.google.android.packageinstaller",
            "com.android.packageinstaller" -> "Package Installer (Sideloaded)"
            null -> if (isSystem) "System Image" else "Unknown / Sideloaded"
            else -> installerPackage
        }

    @Suppress("DEPRECATION")
    private fun getPackageInfoCompat(pm: PackageManager, packageName: String): PackageInfo {
        val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageInfo(packageName, flags)
        }
    }
}
