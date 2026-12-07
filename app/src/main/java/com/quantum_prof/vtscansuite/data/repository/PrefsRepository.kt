// data/repository/PrefsRepository.kt
package com.quantum_prof.vtscansuite.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quantum_prof.vtscansuite.data.security.ApiKeyCipher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "settings")

@Singleton
class PrefsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cipher: ApiKeyCipher
) {
    /** Alter Klartext-Schlüssel – wird nur noch gelesen, um einmalig zu migrieren. */
    private val legacyApiKey = stringPreferencesKey("api_key")

    /** Keystore-verschlüsselter API-Key (Base64). */
    private val encryptedApiKey = stringPreferencesKey("api_key_enc")

    /** Keystore-verschlüsselter Gemini API-Key (Base64, optional). */
    private val encryptedGeminiApiKey = stringPreferencesKey("gemini_api_key_enc")

    private val showHelp = booleanPreferencesKey("show_help_icons")

    private val askBeforeUpload = booleanPreferencesKey("ask_before_upload")

    private val showSystemApps = booleanPreferencesKey("show_system_apps")

    private val hideWebApks = booleanPreferencesKey("hide_web_apks")

    private val aiPrompt = stringPreferencesKey("ai_report_prompt")

    private val geminiModel = stringPreferencesKey("gemini_model")

    /**
     * Liefert den API-Key im Klartext (nur im Speicher). Solange [migrateLegacyKey] noch
     * nicht gelaufen ist, wird ersatzweise der alte Klartext-Wert gelesen, damit ein
     * Update niemals den Key des Nutzers verliert.
     */
    val apiKeyFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[encryptedApiKey]?.let { cipher.decrypt(it) } ?: preferences[legacyApiKey]
    }

    val geminiApiKeyFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[encryptedGeminiApiKey]?.let { cipher.decrypt(it) }
    }

    val geminiModelFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[geminiModel]?.takeIf { it.isNotBlank() } ?: DEFAULT_GEMINI_MODEL
    }

    /** Ob auf der Ergebnisseite die Hilfe-Icons angezeigt werden (Default: an). */
    val showHelpFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[showHelp] ?: true
    }

    /**
     * Ob vor jedem Upload einer unbekannten Datei zurückgefragt wird (Default: an).
     *
     * Aus heißt: eine Datei, die VirusTotal nachweislich nicht kennt, wird direkt
     * hochgeladen. Die Einstellung liegt im "settings"-DataStore und ist damit aus Backups
     * und der Geräteübertragung ausgenommen – auf einem neuen Gerät wird also wieder gefragt.
     */
    val askBeforeUploadFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[askBeforeUpload] ?: true
    }

    /**
     * Ob System- und vorinstallierte Apps in der App-Liste auftauchen (Default: aus).
     * Sie sind nur zum Ansehen: am Sammelcheck nehmen sie nie teil.
     */
    val showSystemAppsFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[showSystemApps] ?: false
    }

    suspend fun setShowSystemApps(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[showSystemApps] = enabled
        }
    }

    /**
     * Ob Chromes Webseiten-Verknüpfungen (WebAPKs) aus der App-Liste fliegen (Default: ja).
     * Es sind keine echten Apps, VirusTotal kennt sie nicht, und sie verstopfen die Liste.
     */
    val hideWebApksFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[hideWebApks] ?: true
    }

    suspend fun setHideWebApks(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[hideWebApks] = enabled
        }
    }

    suspend fun setAskBeforeUpload(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[askBeforeUpload] = enabled
        }
    }

    suspend fun saveApiKey(key: String) {
        val trimmed = key.trim()
        val encrypted = cipher.encrypt(trimmed)
        context.dataStore.edit { preferences ->
            preferences.remove(legacyApiKey)
            if (encrypted != null) {
                preferences[encryptedApiKey] = encrypted
            } else {
                // Keystore nicht verfügbar: lieber nichts persistieren als im Klartext.
                preferences.remove(encryptedApiKey)
            }
        }
    }

    suspend fun clearApiKey() {
        context.dataStore.edit { preferences ->
            preferences.remove(legacyApiKey)
            preferences.remove(encryptedApiKey)
        }
    }

    suspend fun saveGeminiApiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            clearGeminiApiKey()
            return
        }
        val encrypted = cipher.encrypt(trimmed)
        context.dataStore.edit { preferences ->
            if (encrypted != null) {
                preferences[encryptedGeminiApiKey] = encrypted
            } else {
                preferences.remove(encryptedGeminiApiKey)
            }
        }
    }

    suspend fun clearGeminiApiKey() {
        context.dataStore.edit { preferences ->
            preferences.remove(encryptedGeminiApiKey)
        }
    }

    suspend fun setGeminiModel(modelId: String) {
        val normalized = modelId.trim().removePrefix("models/")
        context.dataStore.edit { preferences ->
            if (normalized.isEmpty()) {
                preferences.remove(geminiModel)
            } else {
                preferences[geminiModel] = normalized
            }
        }
    }

    suspend fun setShowHelp(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[showHelp] = enabled
        }
    }

    /** Custom AI prompt prepended to exported/shared Markdown reports. */
    val aiPromptFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[aiPrompt]?.takeIf { it.isNotBlank() } ?: DEFAULT_AI_REPORT_PROMPT
    }

    suspend fun setAiPrompt(prompt: String) {
        val trimmed = prompt.trim()
        context.dataStore.edit { preferences ->
            if (trimmed.isEmpty()) {
                preferences.remove(aiPrompt)
            } else {
                preferences[aiPrompt] = trimmed
            }
        }
    }

    suspend fun resetAiPrompt() {
        context.dataStore.edit { preferences ->
            preferences.remove(aiPrompt)
        }
    }

    /**
     * Überführt einen noch im Klartext gespeicherten Key (Versionen <= 2.2) in die
     * verschlüsselte Form und entfernt das Klartext-Feld. Wird einmalig beim App-Start
     * aufgerufen; danach ist im DataStore nur noch der Chiffretext enthalten.
     */
    suspend fun migrateLegacyKey() {
        val plain = context.dataStore.data.first()[legacyApiKey] ?: return
        val encrypted = cipher.encrypt(plain)
        context.dataStore.edit { preferences ->
            // Ein bereits verschlüsselt gespeicherter Wert hat Vorrang.
            if (encrypted != null && preferences[encryptedApiKey] == null) {
                preferences[encryptedApiKey] = encrypted
            }
            // Klartext verschwindet in jedem Fall – auch wenn kein Keystore verfügbar ist.
            preferences.remove(legacyApiKey)
        }
    }

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
        const val DEFAULT_AI_REPORT_PROMPT =
            "You are a senior cybersecurity and malware analyst. Carefully review the structured VirusTotal scan report below, explain the findings in clear, simple terms, evaluate whether any detections look like real threats or potential false positives, highlight notable file/URL/Android permission indicators, and give your overall security verdict and practical recommendation. Please write your entire response in Arabic."
    }
}
