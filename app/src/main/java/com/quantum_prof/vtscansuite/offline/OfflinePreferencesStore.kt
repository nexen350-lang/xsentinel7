package com.quantum_prof.vtscansuite.offline

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedDorkBookmark(
    val id: String,
    val title: String,
    val engine: String,
    val query: String,
    val searchUrl: String,
    val note: String = "",
    val savedAtMs: Long = System.currentTimeMillis()
)

enum class ApkFileNameTemplate(val label: String, val example: String) {
    NAME_VERSION("Name + Version", "AppName_v1.2.3"),
    PACKAGE_VERSION("Package + Version", "com.example.app_v1.2.3"),
    NAME_CODE("Name + Code", "AppName_1203"),
    NAME_ONLY("App Name Only", "AppName")
}

data class TrackerToolSettings(
    val includeSystemApps: Boolean = false,
    val maxDexSizeMb: Int = 24,
    val scanSplitApks: Boolean = true
)

data class ExportedToolSettings(
    val includeSystemApps: Boolean = false,
    val defaultUnprotectedOnly: Boolean = false,
    val hideDisabledComponents: Boolean = false
)

data class UrlToolSettings(
    val autoAnalyzeOnPaste: Boolean = true,
    val aggressiveClean: Boolean = false,
    val customTrackingParams: String = ""
)

data class FileTypeToolSettings(
    val autoComputeHashes: Boolean = true,
    val hexDumpBytes: Int = 96,
    val maxZipPreviewEntries: Int = 120
)

data class DorkToolSettings(
    val defaultExcludeWww: Boolean = true,
    val defaultExactMatch: Boolean = false
)

data class ApkExtractorSettings(
    val includeSystemApps: Boolean = false,
    val fileNameTemplate: ApkFileNameTemplate = ApkFileNameTemplate.NAME_VERSION,
    val subfolderName: String = "Sentinel",
    val autoComputeHashes: Boolean = false,
    val exportSplitsAsBundle: Boolean = true
)

/**
 * Lightweight local SharedPreferences store for all offline tool settings,
 * recent items, and saved OSINT dork bookmarks. 100% offline.
 */
object OfflinePreferencesStore {

    private const val PREFS_NAME = "sentinel_offline_tools_prefs"

    private const val MAX_RECENT_ITEMS = 10
    private const val MAX_BOOKMARKS = 60

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ---- Tracker Detector ----
    fun loadTrackerSettings(context: Context): TrackerToolSettings {
        val p = prefs(context)
        return TrackerToolSettings(
            includeSystemApps = p.getBoolean("tracker_include_system", false),
            maxDexSizeMb = p.getInt("tracker_max_dex_mb", 24).coerceIn(8, 64),
            scanSplitApks = p.getBoolean("tracker_scan_splits", true)
        )
    }

    fun saveTrackerSettings(context: Context, settings: TrackerToolSettings) {
        prefs(context).edit()
            .putBoolean("tracker_include_system", settings.includeSystemApps)
            .putInt("tracker_max_dex_mb", settings.maxDexSizeMb.coerceIn(8, 64))
            .putBoolean("tracker_scan_splits", settings.scanSplitApks)
            .apply()
    }

    // ---- Exported Components ----
    fun loadExportedSettings(context: Context): ExportedToolSettings {
        val p = prefs(context)
        return ExportedToolSettings(
            includeSystemApps = p.getBoolean("exp_include_system", false),
            defaultUnprotectedOnly = p.getBoolean("exp_default_unprotected", false),
            hideDisabledComponents = p.getBoolean("exp_hide_disabled", false)
        )
    }

    fun saveExportedSettings(context: Context, settings: ExportedToolSettings) {
        prefs(context).edit()
            .putBoolean("exp_include_system", settings.includeSystemApps)
            .putBoolean("exp_default_unprotected", settings.defaultUnprotectedOnly)
            .putBoolean("exp_hide_disabled", settings.hideDisabledComponents)
            .apply()
    }

    // ---- URL Inspector ----
    fun loadUrlSettings(context: Context): UrlToolSettings {
        val p = prefs(context)
        return UrlToolSettings(
            autoAnalyzeOnPaste = p.getBoolean("url_auto_paste", true),
            aggressiveClean = p.getBoolean("url_aggressive_clean", false),
            customTrackingParams = p.getString("url_custom_params", "") ?: ""
        )
    }

    fun saveUrlSettings(context: Context, settings: UrlToolSettings) {
        prefs(context).edit()
            .putBoolean("url_auto_paste", settings.autoAnalyzeOnPaste)
            .putBoolean("url_aggressive_clean", settings.aggressiveClean)
            .putString("url_custom_params", settings.customTrackingParams.trim())
            .apply()
    }

    fun loadRecentUrls(context: Context): List<String> =
        readStringList(context, "url_recents")

    fun pushRecentUrl(context: Context, url: String): List<String> =
        pushStringList(context, "url_recents", url.trim(), MAX_RECENT_ITEMS)

    fun clearRecentUrls(context: Context) {
        prefs(context).edit().remove("url_recents").apply()
    }

    // ---- Website Trust Check ----
    fun loadRecentTrustDomains(context: Context): List<String> =
        readStringList(context, "trust_recent_domains")

    fun pushRecentTrustDomain(context: Context, domainOrUrl: String): List<String> =
        pushStringList(context, "trust_recent_domains", domainOrUrl.trim(), 12)

    fun clearRecentTrustDomains(context: Context) {
        prefs(context).edit().remove("trust_recent_domains").apply()
    }

    // ---- File Type Detector ----
    fun loadFileTypeSettings(context: Context): FileTypeToolSettings {
        val p = prefs(context)
        return FileTypeToolSettings(
            autoComputeHashes = p.getBoolean("ft_auto_hash", true),
            hexDumpBytes = p.getInt("ft_hex_bytes", 96).coerceIn(48, 256),
            maxZipPreviewEntries = p.getInt("ft_zip_entries", 120).coerceIn(30, 500)
        )
    }

    fun saveFileTypeSettings(context: Context, settings: FileTypeToolSettings) {
        prefs(context).edit()
            .putBoolean("ft_auto_hash", settings.autoComputeHashes)
            .putInt("ft_hex_bytes", settings.hexDumpBytes.coerceIn(48, 256))
            .putInt("ft_zip_entries", settings.maxZipPreviewEntries.coerceIn(30, 500))
            .apply()
    }

    // ---- OSINT Dork Builder ----
    fun loadDorkSettings(context: Context): DorkToolSettings {
        val p = prefs(context)
        return DorkToolSettings(
            defaultExcludeWww = p.getBoolean("dork_exclude_www", true),
            defaultExactMatch = p.getBoolean("dork_exact_match", false)
        )
    }

    fun saveDorkSettings(context: Context, settings: DorkToolSettings) {
        prefs(context).edit()
            .putBoolean("dork_exclude_www", settings.defaultExcludeWww)
            .putBoolean("dork_exact_match", settings.defaultExactMatch)
            .apply()
    }

    fun loadRecentDorkTargets(context: Context): List<String> =
        readStringList(context, "dork_recent_targets")

    fun pushRecentDorkTarget(context: Context, target: String): List<String> =
        pushStringList(context, "dork_recent_targets", target.trim(), MAX_RECENT_ITEMS)

    fun clearRecentDorkTargets(context: Context) {
        prefs(context).edit().remove("dork_recent_targets").apply()
    }

    fun loadDorkBookmarks(context: Context): List<SavedDorkBookmark> {
        val raw = prefs(context).getString("dork_bookmarks_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val query = obj.optString("query").trim()
                    if (query.isEmpty()) continue
                    add(
                        SavedDorkBookmark(
                            id = obj.optString("id", "bm_$i"),
                            title = obj.optString("title", "Saved query"),
                            engine = obj.optString("engine", "GOOGLE"),
                            query = query,
                            searchUrl = obj.optString("searchUrl", ""),
                            note = obj.optString("note", ""),
                            savedAtMs = obj.optLong("savedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveDorkBookmark(context: Context, bookmark: SavedDorkBookmark): List<SavedDorkBookmark> {
        val existing = loadDorkBookmarks(context).filterNot {
            it.query.equals(bookmark.query, ignoreCase = true) && it.engine == bookmark.engine
        }
        val updated = (listOf(bookmark) + existing).take(MAX_BOOKMARKS)
        persistBookmarks(context, updated)
        return updated
    }

    fun deleteDorkBookmark(context: Context, id: String): List<SavedDorkBookmark> {
        val updated = loadDorkBookmarks(context).filterNot { it.id == id }
        persistBookmarks(context, updated)
        return updated
    }

    fun clearDorkBookmarks(context: Context) {
        prefs(context).edit().remove("dork_bookmarks_json").apply()
    }

    private fun persistBookmarks(context: Context, list: List<SavedDorkBookmark>) {
        val arr = JSONArray()
        list.forEach { bm ->
            arr.put(
                JSONObject().apply {
                    put("id", bm.id)
                    put("title", bm.title)
                    put("engine", bm.engine)
                    put("query", bm.query)
                    put("searchUrl", bm.searchUrl)
                    put("note", bm.note)
                    put("savedAtMs", bm.savedAtMs)
                }
            )
        }
        prefs(context).edit().putString("dork_bookmarks_json", arr.toString()).apply()
    }

    // ---- APK Extractor ----
    fun loadApkExtractorSettings(context: Context): ApkExtractorSettings {
        val p = prefs(context)
        val tplName = p.getString("apk_name_template", ApkFileNameTemplate.NAME_VERSION.name)
        val tpl = ApkFileNameTemplate.entries.firstOrNull { it.name == tplName }
            ?: ApkFileNameTemplate.NAME_VERSION
        val folder = (p.getString("apk_subfolder", "Sentinel") ?: "Sentinel")
            .replace(Regex("[^A-Za-z0-9_-]"), "")
            .ifBlank { "Sentinel" }
        return ApkExtractorSettings(
            includeSystemApps = p.getBoolean("apk_include_system", false),
            fileNameTemplate = tpl,
            subfolderName = folder,
            autoComputeHashes = p.getBoolean("apk_auto_hash", false),
            exportSplitsAsBundle = p.getBoolean("apk_export_bundle", true)
        )
    }

    fun saveApkExtractorSettings(context: Context, settings: ApkExtractorSettings) {
        val safeFolder = settings.subfolderName
            .replace(Regex("[^A-Za-z0-9_-]"), "")
            .ifBlank { "Sentinel" }
        prefs(context).edit()
            .putBoolean("apk_include_system", settings.includeSystemApps)
            .putString("apk_name_template", settings.fileNameTemplate.name)
            .putString("apk_subfolder", safeFolder)
            .putBoolean("apk_auto_hash", settings.autoComputeHashes)
            .putBoolean("apk_export_bundle", settings.exportSplitsAsBundle)
            .apply()
    }

    // ---- Internal helpers ----
    private fun readStringList(context: Context, key: String): List<String> {
        val raw = prefs(context).getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun pushStringList(context: Context, key: String, value: String, maxItems: Int): List<String> {
        if (value.isBlank()) return readStringList(context, key)
        val existing = readStringList(context, key).filterNot { it.equals(value, ignoreCase = true) }
        val updated = (listOf(value) + existing).take(maxItems)
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        prefs(context).edit().putString(key, arr.toString()).apply()
        return updated
    }
}
