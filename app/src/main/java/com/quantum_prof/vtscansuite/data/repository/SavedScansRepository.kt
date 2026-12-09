// data/repository/SavedScansRepository.kt
package com.quantum_prof.vtscansuite.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quantum_prof.vtscansuite.data.model.SavedScan
import com.quantum_prof.vtscansuite.data.model.withAiAnalysis
import com.quantum_prof.vtscansuite.scan.ScanTargetClassifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

private val Context.legacySavedScansStore by preferencesDataStore(name = "saved_scans")

data class CachedAiAnalysis(
    val analysis: String,
    val modelUsed: String,
    val analyzedAt: Long
)

@Singleton
class SavedScansRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val legacyKey = stringPreferencesKey("scans_json")
    private val legacyListSerializer = ListSerializer(SavedScan.serializer())
    private val singleSerializer = SavedScan.serializer()
    private val maxEntries = 100

    private val scansDir: File by lazy { File(context.filesDir, "saved_scans") }
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    @Volatile
    private var initialized = false

    private val _savedScans = MutableStateFlow<List<SavedScan>>(emptyList())
    val savedScans: Flow<List<SavedScan>> = _savedScans.asStateFlow()

    private val aiCacheByReportId = ConcurrentHashMap<String, CachedAiAnalysis>()

    init {
        repoScope.launch {
            ensureInitialized()
        }
    }

    private suspend fun ensureInitialized() {
        if (initialized) return
        mutex.withLock {
            if (!initialized) {
                loadAndMigrateLocked()
                initialized = true
            }
        }
    }

    private suspend fun loadAndMigrateLocked() {
        scansDir.mkdirs()

        // Clean up any leftover temp files from interrupted writes
        scansDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".tmp")) {
                runCatching { file.delete() }
            }
        }

        // One-time migration from legacy single-key DataStore to per-scan JSON files
        val legacyRaw = runCatching {
            context.legacySavedScansStore.data.first()[legacyKey]
        }.getOrNull()

        if (!legacyRaw.isNullOrBlank()) {
            val legacyScans = runCatching {
                json.decodeFromString(legacyListSerializer, legacyRaw)
            }.getOrDefault(emptyList())

            legacyScans.take(maxEntries).forEach { scan ->
                val target = fileForId(scan.id)
                if (!target.exists()) {
                    runCatching { writeScanFile(scan) }
                }
            }

            runCatching {
                context.legacySavedScansStore.edit { prefs ->
                    prefs.remove(legacyKey)
                }
            }
        }

        val loaded = scansDir.listFiles()
            ?.asSequence()
            ?.filter { it.isFile && it.name.endsWith(".json") }
            ?.mapNotNull { file ->
                runCatching {
                    json.decodeFromString(singleSerializer, file.readText(Charsets.UTF_8))
                }.getOrNull()
            }
            ?.sortedByDescending { it.savedAt }
            ?.toList()
            .orEmpty()

        val kept = loaded.take(maxEntries)
        if (loaded.size > maxEntries) {
            val keptIds = kept.mapTo(HashSet(kept.size)) { it.id }
            loaded.drop(maxEntries).forEach { excess ->
                if (excess.id !in keptIds) {
                    runCatching { fileForId(excess.id).delete() }
                }
            }
        }

        kept.forEach { scan ->
            val analysis = scan.aiAnalysis?.takeIf { it.isNotBlank() }
            if (analysis != null) {
                aiCacheByReportId[cacheKey(scan.id)] = CachedAiAnalysis(
                    analysis = analysis,
                    modelUsed = scan.aiModelUsed.orEmpty(),
                    analyzedAt = scan.aiAnalyzedAt ?: scan.savedAt
                )
            }
        }

        _savedScans.value = kept
    }

    /** Adds or updates a scan in its own JSON file and places it at the top of the list. */
    suspend fun upsert(scan: SavedScan, preserveAiCache: Boolean = true) = withContext(Dispatchers.IO) {
        ensureInitialized()
        mutex.withLock {
            val current = _savedScans.value
            val existing = current.firstOrNull { sameReportId(it, scan.id) }
            val cachedAi = if (preserveAiCache) aiCacheByReportId[cacheKey(scan.id)] else null

            val merged = when {
                !scan.aiAnalysis.isNullOrBlank() -> scan
                !preserveAiCache -> scan
                existing != null && !existing.aiAnalysis.isNullOrBlank() -> scan.copy(
                    aiAnalysis = existing.aiAnalysis,
                    aiModelUsed = existing.aiModelUsed,
                    aiAnalyzedAt = existing.aiAnalyzedAt
                )
                cachedAi != null -> scan.withAiAnalysis(
                    analysis = cachedAi.analysis,
                    modelUsed = cachedAi.modelUsed,
                    analyzedAt = cachedAi.analyzedAt
                )
                else -> scan
            }

            if (existing != null && existing.id != merged.id) {
                runCatching { fileForId(existing.id).delete() }
            }

            writeScanFile(merged)

            val combined = (listOf(merged) + current.filterNot { sameReportId(it, merged.id) })
                .sortedByDescending { it.savedAt }
            val updated = combined.take(maxEntries)
            if (combined.size > maxEntries) {
                val keptIds = updated.mapTo(HashSet(updated.size)) { it.id }
                combined.drop(maxEntries).forEach { excess ->
                    if (excess.id !in keptIds) {
                        runCatching { fileForId(excess.id).delete() }
                    }
                }
            }
            _savedScans.value = updated
        }
    }

    suspend fun findById(id: String): SavedScan? = withContext(Dispatchers.IO) {
        ensureInitialized()
        _savedScans.value.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }

    suspend fun findUrl(normalizedUrl: String, urlId: String): SavedScan? = withContext(Dispatchers.IO) {
        ensureInitialized()
        val variants = ScanTargetClassifier.urlVariants(normalizedUrl)
        val candidateIds = (variants.map { ScanTargetClassifier.vtUrlId(it) } + urlId).toSet()
        _savedScans.value.firstOrNull { saved ->
            saved.isUrl && (
                saved.id in candidateIds ||
                    variants.any { variant ->
                        saved.label.trim().equals(variant, ignoreCase = true) ||
                            saved.report.data.attributes.url?.trim()?.equals(variant, ignoreCase = true) == true
                    }
                )
        }
    }

    suspend fun getCachedAiAnalysis(reportId: String): CachedAiAnalysis? = withContext(Dispatchers.IO) {
        ensureInitialized()
        aiCacheByReportId[cacheKey(reportId)]?.let { return@withContext it }
        val saved = _savedScans.value.firstOrNull { sameReportId(it, reportId) }
        val analysis = saved?.aiAnalysis?.takeIf { it.isNotBlank() } ?: return@withContext null
        val entry = CachedAiAnalysis(
            analysis = analysis,
            modelUsed = saved.aiModelUsed.orEmpty(),
            analyzedAt = saved.aiAnalyzedAt ?: saved.savedAt
        )
        aiCacheByReportId[cacheKey(reportId)] = entry
        entry
    }

    suspend fun saveAiAnalysis(
        reportId: String,
        analysis: String,
        modelUsed: String,
        analyzedAt: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        ensureInitialized()
        aiCacheByReportId[cacheKey(reportId)] = CachedAiAnalysis(
            analysis = analysis,
            modelUsed = modelUsed,
            analyzedAt = analyzedAt
        )
        mutex.withLock {
            val current = _savedScans.value
            val existing = current.firstOrNull { sameReportId(it, reportId) } ?: return@withLock
            val updatedItem = existing.withAiAnalysis(
                analysis = analysis,
                modelUsed = modelUsed,
                analyzedAt = analyzedAt
            )
            writeScanFile(updatedItem)
            _savedScans.value = current.map { item ->
                if (item.id == existing.id) updatedItem else item
            }
        }
    }

    fun invalidateAiCache(reportId: String) {
        aiCacheByReportId.remove(cacheKey(reportId))
    }

    suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        ensureInitialized()
        mutex.withLock {
            val current = _savedScans.value
            val target = current.firstOrNull { sameReportId(it, id) }
            runCatching { fileForId(target?.id ?: id).delete() }
            _savedScans.value = current.filterNot { sameReportId(it, id) }
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        ensureInitialized()
        mutex.withLock {
            aiCacheByReportId.clear()
            scansDir.listFiles()?.forEach { file ->
                runCatching { file.delete() }
            }
            _savedScans.value = emptyList()
        }
    }

    private fun sameReportId(scan: SavedScan, candidateId: String): Boolean =
        if (scan.isUrl) scan.id == candidateId else scan.id.equals(candidateId, ignoreCase = true)

    private fun cacheKey(id: String): String = id.trim()

    private fun writeScanFile(scan: SavedScan) {
        scansDir.mkdirs()
        val target = fileForId(scan.id)
        val tmp = File(scansDir, "${target.name}.tmp")
        tmp.writeText(json.encodeToString(singleSerializer, scan), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    private fun fileForId(id: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(id.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return File(scansDir, "$digest.json")
    }
}
