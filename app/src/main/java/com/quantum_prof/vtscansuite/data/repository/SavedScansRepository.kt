// data/repository/SavedScansRepository.kt
package com.quantum_prof.vtscansuite.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quantum_prof.vtscansuite.data.model.SavedScan
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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

    val savedScans: Flow<List<SavedScan>> = context.savedScansStore.data.map { prefs ->
        decode(prefs[key])
    }

    /** Fügt einen Scan hinzu oder aktualisiert ihn und setzt ihn an den Anfang der Liste. */
    suspend fun upsert(scan: SavedScan) {
        context.savedScansStore.edit { prefs ->
            val current = decode(prefs[key])
            val updated = listOf(scan) + current.filterNot { it.id == scan.id }
            prefs[key] = json.encodeToString(serializer, updated.take(maxEntries))
        }
    }

    suspend fun findById(id: String): SavedScan? {
        val current = decode(context.savedScansStore.data.first()[key])
        return current.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }

    suspend fun findUrl(normalizedUrl: String, urlId: String): SavedScan? {
        val current = decode(context.savedScansStore.data.first()[key])
        return current.firstOrNull { saved ->
            saved.isUrl && (
                saved.id == urlId ||
                    saved.label.trim().equals(normalizedUrl, ignoreCase = true) ||
                    saved.report.data.attributes.url?.trim()?.equals(normalizedUrl, ignoreCase = true) == true
                )
        }
    }

    suspend fun remove(id: String) {
        context.savedScansStore.edit { prefs ->
            val current = decode(prefs[key])
            prefs[key] = json.encodeToString(serializer, current.filterNot { it.id == id })
        }
    }

    suspend fun clearAll() {
        context.savedScansStore.edit { prefs ->
            prefs.remove(key)
        }
    }

    private fun decode(raw: String?): List<SavedScan> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())
    }
}
