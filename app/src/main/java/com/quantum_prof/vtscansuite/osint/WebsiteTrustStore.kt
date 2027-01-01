package com.quantum_prof.vtscansuite.osint

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class NextDnsDecision(val label: String) {
    ALLOW("Allow"),
    BLOCK("Block"),
    MONITOR("Monitor")
}

data class NextDnsDomainNote(
    val domain: String,
    val decision: NextDnsDecision,
    val note: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class TrustHistoryEntry(
    val host: String,
    val score: Int,
    val verdict: TrustVerdict,
    val role: DomainRoleHint,
    val ageDays: Long? = null,
    val advice: String = "",
    val blockedBy: List<String> = emptyList(),
    val checkedAtMs: Long = System.currentTimeMillis()
)

/**
 * Local SharedPreferences store for Website Trust Check summary history
 * and personal NextDNS allow/block/monitor decision notes.
 */
object WebsiteTrustStore {

    private const val PREFS_NAME = "sentinel_website_trust_prefs"
    private const val KEY_HISTORY = "trust_history_json"
    private const val KEY_NOTES = "nextdns_notes_json"
    private const val MAX_HISTORY = 25
    private const val MAX_NOTES = 200

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadHistory(context: Context): List<TrustHistoryEntry> {
        val raw = prefs(context).getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val host = o.optString("host").trim()
                    if (host.isEmpty()) continue
                    val verdict = TrustVerdict.entries.firstOrNull { it.name == o.optString("verdict") }
                        ?: TrustVerdict.CAUTION
                    val role = DomainRoleHint.entries.firstOrNull { it.name == o.optString("role") }
                        ?: DomainRoleHint.NORMAL
                    val ageDays = if (o.has("ageDays") && !o.isNull("ageDays")) o.optLong("ageDays") else null
                    val blockedArr = o.optJSONArray("blockedBy")
                    val blocked = buildList {
                        if (blockedArr != null) {
                            for (j in 0 until blockedArr.length()) {
                                blockedArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                    }
                    add(
                        TrustHistoryEntry(
                            host = host,
                            score = o.optInt("score", 50).coerceIn(0, 100),
                            verdict = verdict,
                            role = role,
                            ageDays = ageDays,
                            advice = o.optString("advice", ""),
                            blockedBy = blocked,
                            checkedAtMs = o.optLong("checkedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistoryFromReport(context: Context, report: WebsiteTrustReport): List<TrustHistoryEntry> {
        val entry = TrustHistoryEntry(
            host = report.queryHost,
            score = report.trustScore,
            verdict = report.verdict,
            role = report.domainRole,
            ageDays = report.rdap?.ageDays,
            advice = report.nextDnsAdvice,
            blockedBy = report.securityDnsChecks
                .filter { it.status == SecurityDnsStatus.BLOCKED }
                .map { it.provider },
            checkedAtMs = report.checkedAtMs
        )
        val existing = loadHistory(context).filterNot { it.host.equals(entry.host, ignoreCase = true) }
        val updated = (listOf(entry) + existing).take(MAX_HISTORY)
        val arr = JSONArray()
        updated.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("host", item.host)
                    put("score", item.score)
                    put("verdict", item.verdict.name)
                    put("role", item.role.name)
                    if (item.ageDays != null) put("ageDays", item.ageDays)
                    put("advice", item.advice)
                    put("blockedBy", JSONArray().apply { item.blockedBy.forEach(::put) })
                    put("checkedAtMs", item.checkedAtMs)
                }
            )
        }
        prefs(context).edit().putString(KEY_HISTORY, arr.toString()).apply()
        return updated
    }

    fun clearHistory(context: Context) {
        prefs(context).edit().remove(KEY_HISTORY).apply()
    }

    fun loadNotes(context: Context): List<NextDnsDomainNote> {
        val raw = prefs(context).getString(KEY_NOTES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val domain = o.optString("domain").trim()
                    if (domain.isEmpty()) continue
                    val decision = NextDnsDecision.entries.firstOrNull { it.name == o.optString("decision") }
                        ?: NextDnsDecision.MONITOR
                    add(
                        NextDnsDomainNote(
                            domain = domain,
                            decision = decision,
                            note = o.optString("note", ""),
                            updatedAtMs = o.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun upsertNote(
        context: Context,
        domain: String,
        decision: NextDnsDecision,
        note: String
    ): List<NextDnsDomainNote> {
        val cleanDomain = domain.trim().lowercase()
        if (cleanDomain.isEmpty()) return loadNotes(context)
        val existing = loadNotes(context).filterNot { it.domain.equals(cleanDomain, ignoreCase = true) }
        val updated = (listOf(NextDnsDomainNote(cleanDomain, decision, note.trim())) + existing).take(MAX_NOTES)
        persistNotes(context, updated)
        return updated
    }

    fun deleteNote(context: Context, domain: String): List<NextDnsDomainNote> {
        val updated = loadNotes(context).filterNot { it.domain.equals(domain.trim(), ignoreCase = true) }
        persistNotes(context, updated)
        return updated
    }

    private fun persistNotes(context: Context, list: List<NextDnsDomainNote>) {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("domain", n.domain)
                    put("decision", n.decision.name)
                    put("note", n.note)
                    put("updatedAtMs", n.updatedAtMs)
                }
            )
        }
        prefs(context).edit().putString(KEY_NOTES, arr.toString()).apply()
    }

    fun exportNotesMarkdown(notes: List<NextDnsDomainNote>): String = buildString {
        appendLine("# My NextDNS Domain Decisions")
        appendLine()
        NextDnsDecision.entries.forEach { dec ->
            val group = notes.filter { it.decision == dec }
            if (group.isNotEmpty()) {
                appendLine("## ${dec.label} (${group.size})")
                group.forEach { n ->
                    val noteSuffix = if (n.note.isNotBlank()) " — ${n.note}" else ""
                    appendLine("- `${n.domain}`$noteSuffix")
                }
                appendLine()
            }
        }
    }.trim()
}
