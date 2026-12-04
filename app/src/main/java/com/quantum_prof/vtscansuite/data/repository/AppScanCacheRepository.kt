// data/repository/AppScanCacheRepository.kt
package com.quantum_prof.vtscansuite.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quantum_prof.vtscansuite.data.model.AppScanRecord
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.appScansStore by preferencesDataStore(name = "app_scans")

/**
 * Gemerkte Hash-Ergebnisse je installierter App.
 *
 * Bewusst DataStore und kein Room: es ist ein Cache, keine Datenbank. Ein paar hundert
 * Einträge sind als JSON wenige Dutzend Kilobyte, und das Projekt benutzt dasselbe Muster
 * schon für die gespeicherten Scans.
 *
 * Jeder Eintrag wird sofort geschrieben. Bricht ein Sammellauf ab – Prozess beendet,
 * Kontingent erschöpft –, ist alles bis dahin Geprüfte erhalten und der nächste Lauf
 * macht dort weiter.
 */
@Singleton
class AppScanCacheRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val key = stringPreferencesKey("records_json")
    private val serializer = ListSerializer(AppScanRecord.serializer())
    private val cacheLock = Any()
    @Volatile
    private var cachedRaw: String? = null
    @Volatile
    private var cachedList: List<AppScanRecord> = emptyList()
    @Volatile
    private var cachedMap: Map<String, AppScanRecord> = emptyMap()

    /** Alle gemerkten Ergebnisse, nach Paketnamen. */
    val records: Flow<Map<String, AppScanRecord>> = context.appScansStore.data
        .map { prefs -> decodeMap(prefs[key]) }
        .flowOn(Dispatchers.Default)

    suspend fun put(record: AppScanRecord) = withContext(Dispatchers.Default) {
        context.appScansStore.edit { prefs ->
            val updated = decodeList(prefs[key]).filterNot { it.packageName == record.packageName } + record
            val encoded = json.encodeToString(serializer, updated)
            updateCache(encoded, updated)
            prefs[key] = encoded
        }
    }

    /** Entfernt Einträge zu Apps, die nicht mehr installiert sind. */
    suspend fun retainOnly(packageNames: Set<String>) = withContext(Dispatchers.Default) {
        context.appScansStore.edit { prefs ->
            val current = decodeList(prefs[key])
            val kept = current.filter { it.packageName in packageNames }
            if (kept.size != current.size) {
                val encoded = json.encodeToString(serializer, kept)
                updateCache(encoded, kept)
                prefs[key] = encoded
            }
        }
    }

    suspend fun clear() {
        context.appScansStore.edit { prefs ->
            prefs.remove(key)
            updateCache(null, emptyList())
        }
    }

    private fun updateCache(raw: String?, list: List<AppScanRecord>): Map<String, AppScanRecord> {
        val map = if (list.isEmpty()) emptyMap() else list.associateBy { it.packageName }
        synchronized(cacheLock) {
            cachedRaw = raw
            cachedList = list
            cachedMap = map
        }
        return map
    }

    private fun decodeList(raw: String?): List<AppScanRecord> {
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

    private fun decodeMap(raw: String?): Map<String, AppScanRecord> {
        if (raw.isNullOrBlank()) {
            updateCache(null, emptyList())
            return emptyMap()
        }
        synchronized(cacheLock) {
            if (raw === cachedRaw || raw == cachedRaw) {
                return cachedMap
            }
        }
        val decoded = runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())
        return updateCache(raw, decoded)
    }
}
