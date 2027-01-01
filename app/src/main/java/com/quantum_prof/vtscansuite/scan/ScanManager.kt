// scan/ScanManager.kt
package com.quantum_prof.vtscansuite.scan

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.data.model.savedScanFrom
import com.quantum_prof.vtscansuite.data.remote.RateLimitException
import com.quantum_prof.vtscansuite.data.repository.PrefsRepository
import com.quantum_prof.vtscansuite.data.repository.SavedScansRepository
import com.quantum_prof.vtscansuite.data.util.runCatchingCancellable
import com.quantum_prof.vtscansuite.domain.repository.ProgressCallback
import com.quantum_prof.vtscansuite.domain.repository.ScanPhase
import com.quantum_prof.vtscansuite.domain.repository.VirusTotalRepository
import com.quantum_prof.vtscansuite.domain.usecase.HashFileUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Zustand eines Scans – wird app-weit geteilt und überlebt die Activity. */
sealed interface ScanState {
    data object Idle : ScanState
    data class Running(
        val phase: ScanPhase,
        val progress: Float?,
        val startedAt: Long,
        val label: String
    ) : ScanState
    data class Success(val report: FileReportResponse, val label: String) : ScanState
    data class Error(val message: String, val label: String, val isRateLimit: Boolean = false) : ScanState

    /**
     * VirusTotal kennt die Datei nicht – für eine Analyse müsste sie vollständig hochgeladen
     * werden. Der Scan wartet in diesem Zustand auf die Entscheidung des Nutzers
     * ([ScanManager.confirmUpload] / [ScanManager.declineUpload]); ohne Zustimmung verlässt
     * kein Byte das Gerät.
     */
    data class UploadConsent(
        val label: String,
        val sizeBytes: Long,
        val subject: UploadSubject
    ) : ScanState

    /**
     * A saved report for this exact file/app/URL already exists in local history.
     * Pauses before making any VirusTotal API request so the user can open it offline
     * (0 requests) or choose to rescan live (1 request).
     */
    data class CachedMatch(
        val cached: SavedScan,
        val label: String
    ) : ScanState
}

enum class CachedScanChoice {
    OPEN_SAVED,
    RESCAN_LIVE,
    CANCEL
}

/**
 * Führt Scans in einem App-weiten Scope aus (überlebt das Schließen der Activity).
 * Zusammen mit [ScanService] (Foreground-Service) läuft der Scan auch weiter,
 * wenn die App in den Hintergrund geht oder geschlossen wird.
 */
@Singleton
class ScanManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: VirusTotalRepository,
    private val hashFileUseCase: HashFileUseCase,
    private val prefs: PrefsRepository,
    private val savedScansRepository: SavedScansRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state: StateFlow<ScanState> = _state.asStateFlow()

    @Volatile
    var currentLabel: String = ""
        private set

    private var job: Job? = null

    val isRunning: Boolean
        get() = job?.isActive == true

    /** Offene Upload-Rückfrage; wird von der UI mit true/false beantwortet. */
    @Volatile
    private var uploadDecision: CompletableDeferred<Boolean>? = null

    /** Pending smart-cache confirmation before making any API call. */
    @Volatile
    private var cachedDecision: CompletableDeferred<CachedScanChoice>? = null

    init {
        // Kopien ausgewählter Dateien werden nach jedem Scan gelöscht. Stirbt der Prozess
        // mitten im Scan, bleiben sie liegen – beim Start aufräumen (hier läuft noch kein Scan).
        scope.launch {
            runCatching {
                File(context.cacheDir, CACHE_DIR).listFiles()?.forEach { it.delete() }
            }
        }
    }

    /**
     * Checks local SavedScans for a matching file SHA-256 directly from a ContentResolver stream,
     * consuming 0 API requests and creating no temp file.
     */
    suspend fun findSavedByUri(uri: Uri): SavedScan? {
        val hash = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                hashFileUseCase(stream)
            }
        }.getOrNull() ?: return null
        return runCatching { savedScansRepository.findById(hash) }
            .getOrNull()
            ?.takeIf { !it.isUrl && hasReportData(it) }
    }

    /**
     * Checks local SavedScans for a matching normalized URL in memory with 0 API requests.
     */
    fun findSavedForUrl(savedScans: List<SavedScan>, rawUrl: String): SavedScan? {
        if (rawUrl.isBlank()) return null
        val variants = ScanTargetClassifier.urlVariants(rawUrl)
        val urlIds = variants.map { ScanTargetClassifier.vtUrlId(it) }.toSet()
        return savedScans.firstOrNull { saved ->
            saved.isUrl &&
                hasReportData(saved) &&
                (
                    saved.id in urlIds ||
                        variants.any { v ->
                            saved.label.trim().equals(v, ignoreCase = true) ||
                                saved.report.data.attributes.url?.trim()?.equals(v, ignoreCase = true) == true
                        }
                    )
        }
    }

    fun scanTarget(raw: String): Boolean {
        val classified = ScanTargetClassifier.classify(raw) ?: return false
        return when (classified.type) {
            ScanTargetType.HASH -> scanHash(classified.normalized)
            ScanTargetType.IP -> scanIp(classified.normalized)
            ScanTargetType.DOMAIN -> scanDomain(classified.normalized)
            ScanTargetType.URL -> scanUrl(classified.normalized)
        }
    }

    fun scanHash(hash: String): Boolean = start(hash.trim()) { onProgress, requireKey ->
        val normalized = hash.trim().lowercase()
        executeWithCacheCheck(
            displayLabel = normalized,
            findCached = { savedScansRepository.findById(normalized)?.takeIf { !it.isUrl } },
            onProgress = onProgress
        ) {
            onProgress(ScanPhase.CHECKING, null)
            repository.getFileReport(requireKey(), normalized)
        }
    }

    fun scanIp(ip: String): Boolean = start(ip.trim()) { onProgress, requireKey ->
        val normalized = ip.trim()
        executeWithCacheCheck(
            displayLabel = normalized,
            findCached = { savedScansRepository.findById(normalized) },
            onProgress = onProgress
        ) {
            onProgress(ScanPhase.CHECKING, null)
            repository.getIpReport(requireKey(), normalized)
        }
    }

    fun scanDomain(domain: String): Boolean = start(domain.trim()) { onProgress, requireKey ->
        val normalized = domain.trim().lowercase()
        executeWithCacheCheck(
            displayLabel = normalized,
            findCached = { savedScansRepository.findById(normalized) },
            onProgress = onProgress
        ) {
            onProgress(ScanPhase.CHECKING, null)
            repository.getDomainReport(requireKey(), normalized)
        }
    }

    fun scanUrl(url: String): Boolean = start(url.trim()) { onProgress, requireKey ->
        val trimmed = url.trim()
        val variants = ScanTargetClassifier.urlVariants(trimmed)
        executeWithCacheCheck(
            displayLabel = trimmed,
            findCached = {
                variants.firstNotNullOfOrNull { variant ->
                    savedScansRepository.findUrl(variant, ScanTargetClassifier.vtUrlId(variant))
                }
            },
            onProgress = onProgress
        ) {
            repository.scanUrl(requireKey(), url, onProgress)
        }
    }

    private suspend fun executeWithCacheCheck(
        displayLabel: String,
        findCached: suspend () -> SavedScan?,
        onProgress: ProgressCallback,
        runLive: suspend () -> Result<FileReportResponse>
    ): Result<ScanOutcome> {
        val cached = runCatchingCancellable { findCached() }.getOrNull()
        if (cached != null && hasReportData(cached)) {
            when (awaitCachedChoice(cached, displayLabel)) {
                CachedScanChoice.OPEN_SAVED ->
                    return Result.success(ScanOutcome(cached.report, fromCache = true))
                CachedScanChoice.RESCAN_LIVE ->
                    onProgress(ScanPhase.CHECKING, null)
                CachedScanChoice.CANCEL ->
                    return Result.failure(ScanCancelledException())
            }
        }
        return runLive().map { ScanOutcome(it, fromCache = false) }
    }

    private fun hasReportData(saved: SavedScan): Boolean {
        val attrs = saved.report.data.attributes
        return attrs.lastAnalysisResults.isNotEmpty() || attrs.lastAnalysisStats.total > 0
    }

    fun scanApp(apkFile: File, name: String, isSystemApp: Boolean = false): Boolean = start(name) { onProgress, requireKey ->
        val subject = if (isSystemApp) UploadSubject.SYSTEM_APP else UploadSubject.INSTALLED_APP
        analyzeFile(apkFile, subject, onProgress, requireKey = requireKey)
    }

    fun scanUri(uri: Uri): Boolean {
        val meta = queryUriMetadata(uri)
        val name = meta.displayName ?: "file"
        return start(name) { onProgress, requireKey ->
            analyzeUri(uri, name, meta.sizeBytes, onProgress, requireKey)
        }
    }

    /** Der Nutzer hat dem Upload dieser einen Datei zugestimmt. */
    fun confirmUpload() {
        uploadDecision?.complete(true)
    }

    /** Der Nutzer will diese Datei nicht hochladen – der Scan endet ohne Upload. */
    fun declineUpload() {
        uploadDecision?.complete(false)
    }

    fun chooseCachedOpen() {
        cachedDecision?.complete(CachedScanChoice.OPEN_SAVED)
    }

    fun chooseCachedRescan() {
        cachedDecision?.complete(CachedScanChoice.RESCAN_LIVE)
    }

    fun cancelCachedChoice() {
        cachedDecision?.complete(CachedScanChoice.CANCEL)
    }

    /**
     * Opens a saved scan directly from local history with zero API calls so quota is preserved.
     */
    fun openSaved(saved: SavedScan) {
        if (job?.isActive == true) return
        currentLabel = saved.label
        _state.value = ScanState.Success(saved.report, saved.label)
    }

    /**
     * Explicitly refreshes an existing report from VirusTotal (including Relations and Behavior)
     * when the user manually requests a fresh lookup.
     */
    fun refreshReport(report: FileReportResponse, label: String) {
        val type = report.data.type.ifBlank {
            if (report.data.attributes.url != null) "url" else "file"
        }
        val display = label.ifBlank {
            report.data.attributes.meaningfulName
                ?: report.data.attributes.url
                ?: report.data.id
        }
        start(display) { onProgress, requireKey ->
            val key = requireKey()
            onProgress(ScanPhase.FETCHING, null)
            repository.getReportByType(key, report.data.id, type)
                .map { ScanOutcome(it, fromCache = false) }
        }
    }

    /**
     * Checks local SavedScans first, then VirusTotal by SHA-256 hash.
     * Picked URIs are hashed directly from ContentResolver and only copied to cache if an upload
     * is actually required and approved.
     */
    private suspend fun analyzeUri(
        uri: Uri,
        displayName: String,
        sizeBytes: Long,
        onProgress: ProgressCallback,
        requireKey: suspend () -> String
    ): Result<ScanOutcome> {
        onProgress(ScanPhase.CHECKING, null)
        val hash = context.contentResolver.openInputStream(uri)?.use { stream ->
            hashFileUseCase(stream)
        } ?: return Result.failure(IllegalStateException("Unable to read the selected file."))

        return lookupAndMaybeUpload(
            hash = hash,
            displayLabel = currentLabel.ifBlank { displayName },
            sizeBytes = sizeBytes,
            subject = UploadSubject.PICKED_FILE,
            onProgress = onProgress,
            requireKey = requireKey,
            provideFileForUpload = { copyToCache(uri, displayName) },
            deleteProvidedFile = true
        )
    }

    private suspend fun analyzeFile(
        file: File,
        subject: UploadSubject,
        onProgress: ProgressCallback,
        requireKey: suspend () -> String
    ): Result<ScanOutcome> {
        onProgress(ScanPhase.CHECKING, null)
        val hash = hashFileUseCase(file)
        return lookupAndMaybeUpload(
            hash = hash,
            displayLabel = currentLabel.ifBlank { file.name },
            sizeBytes = file.length(),
            subject = subject,
            onProgress = onProgress,
            requireKey = requireKey,
            provideFileForUpload = { file },
            deleteProvidedFile = false
        )
    }

    private suspend fun lookupAndMaybeUpload(
        hash: String,
        displayLabel: String,
        sizeBytes: Long,
        subject: UploadSubject,
        onProgress: ProgressCallback,
        requireKey: suspend () -> String,
        provideFileForUpload: () -> File,
        deleteProvidedFile: Boolean
    ): Result<ScanOutcome> {
        val cached = runCatchingCancellable { savedScansRepository.findById(hash) }.getOrNull()
        if (cached != null && !cached.isUrl && hasReportData(cached)) {
            when (awaitCachedChoice(cached, displayLabel.ifBlank { cached.label })) {
                CachedScanChoice.OPEN_SAVED ->
                    return Result.success(ScanOutcome(cached.report, fromCache = true))
                CachedScanChoice.CANCEL ->
                    return Result.failure(ScanCancelledException())
                CachedScanChoice.RESCAN_LIVE -> Unit
            }
        }

        val key = requireKey()
        val lookup = repository.getFileReport(key, hash)
        val known = lookup.getOrNull()
        val error = lookup.exceptionOrNull()
        return when {
            known != null && known.data.attributes.lastAnalysisResults.isNotEmpty() ->
                Result.success(ScanOutcome(known, fromCache = false))

            error != null && !UploadGate.isVerifiedUnknown(error) ->
                Result.failure(lookupFailure(error))

            subject == UploadSubject.SYSTEM_APP ->
                Result.failure(SystemAppUploadRefusedException())

            else -> {
                val mustAsk = prefs.askBeforeUploadFlow.first()
                if (mustAsk && !awaitUploadConsent(displayLabel, sizeBytes, subject)) {
                    Result.failure(UploadDeclinedException())
                } else {
                    val fileToUpload = provideFileForUpload()
                    try {
                        repository.uploadFile(key, fileToUpload, knownHash = hash, onProgress = onProgress)
                            .map { ScanOutcome(it, fromCache = false) }
                    } finally {
                        if (deleteProvidedFile) runCatching { fileToUpload.delete() }
                    }
                }
            }
        }
    }

    /** Macht aus einem fehlgeschlagenen Lookup eine Meldung, die klarstellt: nichts ging raus. */
    private fun lookupFailure(error: Throwable): Throwable = when (error) {
        is RateLimitException -> error
        else -> Exception(
            (error.localizedMessage ?: "The hash lookup failed.") + " Nothing was uploaded."
        )
    }

    /**
     * Pauses the scan and asks for upload consent for this specific file.
     */
    private suspend fun awaitUploadConsent(
        label: String,
        sizeBytes: Long,
        subject: UploadSubject
    ): Boolean {
        val decision = CompletableDeferred<Boolean>()
        uploadDecision = decision
        _state.value = ScanState.UploadConsent(
            label = label,
            sizeBytes = sizeBytes,
            subject = subject
        )
        return try {
            val granted = decision.await()
            if (granted) {
                _state.value = ScanState.Running(
                    ScanPhase.UPLOADING, 0f, System.currentTimeMillis(), currentLabel
                )
            }
            granted
        } finally {
            uploadDecision = null
        }
    }

    private suspend fun awaitCachedChoice(
        cached: SavedScan,
        displayLabel: String
    ): CachedScanChoice {
        val decision = CompletableDeferred<CachedScanChoice>()
        cachedDecision = decision
        _state.value = ScanState.CachedMatch(
            cached = cached,
            label = displayLabel.ifBlank { cached.label }
        )
        return try {
            val choice = decision.await()
            if (choice == CachedScanChoice.RESCAN_LIVE) {
                _state.value = ScanState.Running(
                    ScanPhase.CHECKING, null, System.currentTimeMillis(), currentLabel
                )
            }
            choice
        } finally {
            cachedDecision = null
        }
    }

    private fun start(
        label: String,
        block: suspend (onProgress: ProgressCallback, requireKey: suspend () -> String) -> Result<ScanOutcome>
    ): Boolean {
        if (job?.isActive == true) return false // immer nur ein Scan gleichzeitig
        currentLabel = label
        job = scope.launch {
            _state.value = ScanState.Running(ScanPhase.CHECKING, null, System.currentTimeMillis(), label)
            var resolvedKey: String? = null
            val requireKey: suspend () -> String = {
                resolvedKey ?: run {
                    val key = prefs.apiKeyFlow.first()?.takeIf { it.isNotBlank() }
                        ?: throw MissingApiKeyException()
                    resolvedKey = key
                    startService()
                    key
                }
            }

            val onProgress: ProgressCallback = { phase, progress ->
                val started = (_state.value as? ScanState.Running)?.startedAt ?: System.currentTimeMillis()
                _state.value = ScanState.Running(phase, progress, started, label)
            }

            val result = runCatchingCancellable { block(onProgress, requireKey) }.getOrElse { Result.failure(it) }
            _state.value = result.fold(
                onSuccess = { outcome ->
                    if (outcome.fromCache) {
                        ScanState.Success(outcome.report, label)
                    } else {
                        val key = resolvedKey
                        val enriched = if (!key.isNullOrBlank()) {
                            onProgress(ScanPhase.FETCHING, null)
                            runCatchingCancellable { repository.enrichReport(key, outcome.report) }.getOrDefault(outcome.report)
                        } else {
                            outcome.report
                        }
                        if (enriched.data.attributes.lastAnalysisResults.isNotEmpty() ||
                            enriched.data.attributes.lastAnalysisStats.total > 0
                        ) {
                            runCatching {
                                savedScansRepository.invalidateAiCache(enriched.data.id)
                                savedScansRepository.upsert(
                                    savedScanFrom(enriched, labelOverride = label),
                                    preserveAiCache = false
                                )
                            }
                        }
                        ScanState.Success(enriched, label)
                    }
                },
                onFailure = {
                    // Eine abgelehnte Upload-Rückfrage oder abgebrochene Cache-Auswahl ist kein Fehler.
                    if (it is UploadDeclinedException || it is ScanCancelledException) ScanState.Idle
                    else ScanState.Error(
                        message = it.localizedMessage ?: "Scan failed.",
                        label = label,
                        isRateLimit = it is RateLimitException
                    )
                }
            )
        }
        return true
    }

    private data class ScanOutcome(val report: FileReportResponse, val fromCache: Boolean)

    private class MissingApiKeyException : Exception("Your API key is missing or invalid.")

    /** Ergebnis als gesehen markieren (nur wenn gerade kein Scan läuft). */
    fun acknowledge() {
        // Wird die Upload-Rückfrage weggetippt, gilt das als Ablehnung – sonst würde der
        // wartende Scan für immer hängen.
        if (_state.value is ScanState.UploadConsent) {
            declineUpload()
            return
        }
        if (_state.value is ScanState.CachedMatch) {
            cancelCachedChoice()
            return
        }
        if (_state.value !is ScanState.Running) _state.value = ScanState.Idle
    }

    private fun startService() {
        runCatching {
            ContextCompat.startForegroundService(context, Intent(context, ScanService::class.java))
        }
    }

    private data class UriMetadata(val displayName: String?, val sizeBytes: Long)

    // -------- File helper functions --------
    private fun queryUriMetadata(uri: Uri): UriMetadata {
        var name: String? = null
        var sizeBytes = 0L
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
                            sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                        }
                    }
                }
            }
        }
        return UriMetadata(displayName = name ?: uri.lastPathSegment, sizeBytes = sizeBytes)
    }

    /**
     * Kopiert die gewählte Datei in ein eigenes Unterverzeichnis des Caches.
     * Der Dateiname stammt aus einem fremden ContentProvider und wird deshalb
     * bereinigt – sonst könnte ein Name wie "../databases/x" ausserhalb des
     * Cache-Verzeichnisses landen.
     */
    private fun copyToCache(uri: Uri, name: String): File {
        val dir = File(context.cacheDir, CACHE_DIR).apply { mkdirs() }
        val tempFile = File(dir, sanitizeFileName(name))
        context.contentResolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Unable to read the selected file.")
        return tempFile
    }

    /** Entfernt Pfadanteile und Sonderzeichen aus einem vom Nutzer/Provider gelieferten Namen. */
    private fun sanitizeFileName(name: String): String {
        val base = name.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trimStart('.')
            .take(120)
        return base.ifBlank { "upload" }
    }

    private companion object {
        /** Unterverzeichnis im Cache für die temporären Kopien ausgewählter Dateien. */
        const val CACHE_DIR = "scan_uploads"
    }
}
