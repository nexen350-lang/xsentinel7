// data/repository/SavedScansRepository.kt
package com.quantum_prof.vtscansuite.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quantum_prof.vtscansuite.data.model.SavedScan
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.savedScansStore by preferencesDataStore(name = "saved_scans")

@Singleton
class SavedScansRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val key = stringPreferencesKey("scans_json")
    private val serializer = ListSerializer(SavedScan.serializer())
    private val maxEntries = 100
    private val cacheLock = Any()
    @Volatile
    private var cachedRaw: String? = null
    @Volatile
    private var cachedList: List<SavedScan> = emptyList()

    val savedScans: Flow<List<SavedScan>> = context.savedScansStore.data
        .map { prefs -> decode(prefs[key]) }
        .flowOn(Dispatchers.Default)

    /** Fügt einen Scan hinzu oder aktualisiert ihn und setzt ihn an den Anfang der Liste. */
    suspend fun upsert(scan: SavedScan) = withContext(Dispatchers.Default) {
        context.savedScansStore.edit { prefs ->
            val current = decode(prefs[key])
            val updated = (listOf(scan) + current.filterNot { it.id == scan.id }).take(maxEntries)
            val encoded = json.encodeToString(serializer, updated)
            updateCache(encoded, updated)
            prefs[key] = encoded
        }
    }

    suspend fun findById(id: String): SavedScan? = withContext(Dispatchers.Default) {
        val current = decode(context.savedScansStore.data.first()[key])
        current.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }

    suspend fun findUrl(normalizedUrl: String, urlId: String): SavedScan? = withContext(Dispatchers.Default) {
        val current = decode(context.savedScansStore.data.first()[key])
        current.firstOrNull { saved ->
            saved.isUrl && (
                saved.id == urlId ||
                    saved.label.trim().equals(normalizedUrl, ignoreCase = true) ||
                    saved.report.data.attributes.url?.trim()?.equals(normalizedUrl, ignoreCase = true) == true
                )
        }
    }

    suspend fun remove(id: String) = withContext(Dispatchers.Default) {
        context.savedScansStore.edit { prefs ->
            val current = decode(prefs[key])
            val updated = current.filterNot { it.id == id }
            val encoded = json.encodeToString(serializer, updated)
            updateCache(encoded, updated)
            prefs[key] = encoded
        }
    }

    suspend fun clearAll() {
        context.savedScansStore.edit { prefs ->
            prefs.remove(key)
            updateCache(null, emptyList())
        }
    }

    private fun updateCache(raw: String?, list: List<SavedScan>) {
        synchronized(cacheLock) {
            cachedRaw = raw
            cachedList = list
        }
    }

    private fun decode(raw: String?): List<SavedScan> {
        if (raw.isNullOrBlank()) {
            updateCache(null, emptyList())
            return emptyList()
        }
        synchronized(cacheLock) {
            if (raw === cachedRaw || raw == cachedRaw) {
                return cachedList
            }
        }
        val decoded = runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())
        updateCache(raw, decoded)
        return decoded
    }
}
