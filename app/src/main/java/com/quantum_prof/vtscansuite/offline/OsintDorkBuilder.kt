package com.quantum_prof.vtscansuite.offline

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

enum class DorkEngine(
    val label: String,
    val subtitle: String,
    val baseSearchUrl: String
) {
    GOOGLE(
        label = "Google",
        subtitle = "Web pages, files & public exposure",
        baseSearchUrl = "https://www.google.com/search?q="
    ),
    GITHUB(
        label = "GitHub",
        subtitle = "Public repositories, configs & code",
        baseSearchUrl = "https://github.com/search?type=code&q="
    ),
    SHODAN(
        label = "Shodan",
        subtitle = "Exposed services, SSL certs & ports",
        baseSearchUrl = "https://www.shodan.io/search?query="
    ),
    CENSYS(
        label = "Censys",
        subtitle = "Host metadata & TLS certificates",
        baseSearchUrl = "https://search.censys.io/search?resource=hosts&q="
    ),
    PASTES(
        label = "Pastes",
        subtitle = "Paste sites & public text mentions",
        baseSearchUrl = "https://www.google.com/search?q="
    ),
    REDDIT(
        label = "Reddit",
        subtitle = "Community posts, discussions & mentions",
        baseSearchUrl = "https://www.reddit.com/search/?q="
    ),
    WAYBACK(
        label = "Wayback",
        subtitle = "Archived snapshots & historical URLs",
        baseSearchUrl = "https://web.archive.org/web/*/"
    ),
    LINKEDIN(
        label = "LinkedIn",
        subtitle = "Public company pages, roles & people",
        baseSearchUrl = "https://www.google.com/search?q="
    )
}

data class DorkTemplate(
    val id: String,
    val engine: DorkEngine,
    val title: String,
    val description: String,
    val targetPlaceholder: String = "example.com"
)

data class GeneratedDork(
    val id: String,
    val engine: DorkEngine,
    val title: String,
    val description: String,
    val query: String,
    val searchUrl: String
)

data class DorkExportItem(
    val title: String,
    val engineLabel: String,
    val query: String,
    val searchUrl: String,
    val note: String = ""
)

/**
 * Pure-JVM OSINT dork query builder for public-data research and defensive asset auditing.
 * Performs zero network calls; generating, copying, and organizing queries works 100% offline.
 */
object OsintDorkBuilder {

    val fileTypeOptions: List<String> = listOf(
        "pdf", "doc", "docx", "xls", "xlsx", "csv", "txt", "json", "xml", "sql", "env", "log", "bak"
    )

    val quickOperators: List<String> = listOf(
        "intitle:",
        "inurl:",
        "inanchor:",
        "cache:",
        "-site:",
        "after:2024",
        "before:2026",
        "port:443",
        "http.title:",
        "country:US",
        "filename:",
        "language:kotlin"
    )

    val templates: List<DorkTemplate> = listOf(
        // Google
        DorkTemplate(
            id = "google_files",
            engine = DorkEngine.GOOGLE,
            title = "Public documents",
            description = "Find indexed PDF, Office, or data files on the domain"
        ),
        DorkTemplate(
            id = "google_subdomains",
            engine = DorkEngine.GOOGLE,
            title = "Indexed subdomains",
            description = "Discover subdomains excluding the main www host"
        ),
        DorkTemplate(
            id = "google_config_audit",
            engine = DorkEngine.GOOGLE,
            title = "Exposed config & backups",
            description = "Defensive check for leaked env, log, sql, or bak files"
        ),
        DorkTemplate(
            id = "google_directory",
            engine = DorkEngine.GOOGLE,
            title = "Open directory listings",
            description = "Spot misconfigured web folders with index pages"
        ),
        DorkTemplate(
            id = "google_login_portals",
            engine = DorkEngine.GOOGLE,
            title = "Login & admin portals",
            description = "Locate public sign-in or dashboard entry points"
        ),
        DorkTemplate(
            id = "google_mentions",
            engine = DorkEngine.GOOGLE,
            title = "External mentions",
            description = "Search exact mentions outside the target's own site"
        ),
        DorkTemplate(
            id = "google_api_docs",
            engine = DorkEngine.GOOGLE,
            title = "Public API & Swagger docs",
            description = "Find indexed OpenAPI, Swagger, or developer documentation"
        ),

        // GitHub
        DorkTemplate(
            id = "github_secrets",
            engine = DorkEngine.GITHUB,
            title = "Credential references",
            description = "Audit public code for accidental keys, tokens, or passwords"
        ),
        DorkTemplate(
            id = "github_env",
            engine = DorkEngine.GITHUB,
            title = "Config & env files",
            description = "Look for committed .env, yaml, or properties files"
        ),
        DorkTemplate(
            id = "github_endpoints",
            engine = DorkEngine.GITHUB,
            title = "API endpoints & paths",
            description = "Find public API references linked to the domain"
        ),
        DorkTemplate(
            id = "github_internal_urls",
            engine = DorkEngine.GITHUB,
            title = "Staging & internal hosts",
            description = "Locate staging, dev, or test hostnames referenced in code"
        ),

        // Shodan
        DorkTemplate(
            id = "shodan_ssl",
            engine = DorkEngine.SHODAN,
            title = "TLS certificate hosts",
            description = "Hosts presenting an SSL cert for the target domain"
        ),
        DorkTemplate(
            id = "shodan_hostname",
            engine = DorkEngine.SHODAN,
            title = "Hostname & web titles",
            description = "Services matching hostname with optional title filter"
        ),
        DorkTemplate(
            id = "shodan_org",
            engine = DorkEngine.SHODAN,
            title = "Organization assets",
            description = "Search exposed ports and services by org name",
            targetPlaceholder = "Example Corp"
        ),
        DorkTemplate(
            id = "shodan_dashboards",
            engine = DorkEngine.SHODAN,
            title = "Public panels & dashboards",
            description = "Check for exposed admin or monitoring web titles"
        ),
        DorkTemplate(
            id = "shodan_nonstandard_ports",
            engine = DorkEngine.SHODAN,
            title = "Non-standard web ports",
            description = "Spot services exposed outside ports 80 and 443"
        ),

        // Censys
        DorkTemplate(
            id = "censys_tls",
            engine = DorkEngine.CENSYS,
            title = "Certificates & SANs",
            description = "Match hosts with TLS certs covering this domain"
        ),
        DorkTemplate(
            id = "censys_http",
            engine = DorkEngine.CENSYS,
            title = "HTTP headers & body",
            description = "Find services referencing the domain in HTTP responses"
        ),
        DorkTemplate(
            id = "censys_asn",
            engine = DorkEngine.CENSYS,
            title = "ASN & organization hosts",
            description = "Map public hosts by organization description",
            targetPlaceholder = "Example Corp"
        ),

        // Pastes & forums
        DorkTemplate(
            id = "paste_sites",
            engine = DorkEngine.PASTES,
            title = "Paste websites",
            description = "Mentions of an email, domain, or handle on paste sites",
            targetPlaceholder = "name@example.com"
        ),
        DorkTemplate(
            id = "paste_dev_forums",
            engine = DorkEngine.PASTES,
            title = "Code & Q&A forums",
            description = "Mentions across GitHub Gist, StackOverflow, and Reddit"
        ),
        DorkTemplate(
            id = "paste_docs_boards",
            engine = DorkEngine.PASTES,
            title = "Public cloud docs",
            description = "Find shared references on Trello, Notion, or Docs"
        ),

        // Reddit
        DorkTemplate(
            id = "reddit_mentions",
            engine = DorkEngine.REDDIT,
            title = "Brand & domain mentions",
            description = "Search exact mentions across Reddit posts and comments",
            targetPlaceholder = "Example Corp"
        ),
        DorkTemplate(
            id = "reddit_security_reviews",
            engine = DorkEngine.REDDIT,
            title = "Security & outage reports",
            description = "Look for community reports about breaches or phishing",
            targetPlaceholder = "example.com"
        ),
        DorkTemplate(
            id = "reddit_support",
            engine = DorkEngine.REDDIT,
            title = "User issues & scam reports",
            description = "Surface customer complaints, scams, or impersonation posts",
            targetPlaceholder = "Example Corp"
        ),

        // Wayback Machine
        DorkTemplate(
            id = "wayback_wildcard",
            engine = DorkEngine.WAYBACK,
            title = "All archived paths",
            description = "Browse every captured URL under the domain wildcard"
        ),
        DorkTemplate(
            id = "wayback_subdomains",
            engine = DorkEngine.WAYBACK,
            title = "Subdomain history",
            description = "Explore historical snapshots across subdomains"
        ),
        DorkTemplate(
            id = "wayback_robots",
            engine = DorkEngine.WAYBACK,
            title = "Archived robots.txt",
            description = "Inspect previously published crawler rules & paths"
        ),
        DorkTemplate(
            id = "wayback_sitemap",
            engine = DorkEngine.WAYBACK,
            title = "Archived sitemap.xml",
            description = "Review older site structure and retired public pages"
        ),

        // LinkedIn (via Google index)
        DorkTemplate(
            id = "linkedin_company",
            engine = DorkEngine.LINKEDIN,
            title = "Company profiles",
            description = "Find official and related LinkedIn company pages",
            targetPlaceholder = "Example Corp"
        ),
        DorkTemplate(
            id = "linkedin_security_roles",
            engine = DorkEngine.LINKEDIN,
            title = "Engineering & security roles",
            description = "Identify public job posts or team roles referencing tech stack",
            targetPlaceholder = "Example Corp"
        ),
        DorkTemplate(
            id = "linkedin_posts",
            engine = DorkEngine.LINKEDIN,
            title = "Public posts & announcements",
            description = "Discover indexed articles, releases, and announcements",
            targetPlaceholder = "Example Corp"
        )
    )

    fun normalizeTarget(raw: String, engine: DorkEngine): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.contains('@') || trimmed.contains(' ')) {
            return trimmed.replace("\"", "")
        }
        val withoutScheme = trimmed
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("HTTPS://")
            .removePrefix("HTTP://")
        val stripped = when (engine) {
            DorkEngine.GOOGLE,
            DorkEngine.SHODAN,
            DorkEngine.CENSYS,
            DorkEngine.GITHUB,
            DorkEngine.REDDIT,
            DorkEngine.LINKEDIN ->
                withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
            DorkEngine.PASTES, DorkEngine.WAYBACK ->
                withoutScheme.substringBefore('?').substringBefore('#').trimEnd('/')
        }
        val hostOnly = if (stripped.contains(':') && !stripped.contains('[')) {
            val maybePort = stripped.substringAfterLast(':')
            if (maybePort.all { it.isDigit() }) stripped.substringBeforeLast(':') else stripped
        } else {
            stripped
        }
        return hostOnly.replace("\"", "").trim()
    }

    fun buildQuery(
        templateId: String,
        rawTarget: String,
        extraKeyword: String = "",
        selectedFileTypes: Set<String> = setOf("pdf"),
        excludeWww: Boolean = true
    ): String {
        val template = templates.firstOrNull { it.id == templateId } ?: return ""
        val target = normalizeTarget(rawTarget, template.engine).ifBlank { template.targetPlaceholder }
        val keyword = extraKeyword.trim().replace("\"", "")
        val keywordPart = if (keyword.isNotEmpty()) " ${quoteIfNeeded(keyword)}" else ""
        val fileClause = buildFileTypeClause(selectedFileTypes)
        val wwwPart = if (excludeWww && !target.startsWith("www.", ignoreCase = true) && !target.contains(' ')) {
            " -site:www.$target"
        } else {
            ""
        }
        val waybackHost = target.substringBefore('/').removePrefix("*.")

        return when (templateId) {
            // Google
            "google_files" -> "site:$target $fileClause$keywordPart"
            "google_subdomains" -> "site:*.$target$wwwPart$keywordPart"
            "google_config_audit" -> "site:$target (ext:env OR ext:log OR ext:sql OR ext:bak OR ext:ini OR ext:conf)$keywordPart"
            "google_directory" -> "site:$target intitle:\"index of\"$keywordPart"
            "google_login_portals" -> "site:$target (inurl:login OR inurl:signin OR inurl:admin OR intitle:\"dashboard\")$keywordPart"
            "google_mentions" -> "${quoteAlways(target)} -site:$target$keywordPart"
            "google_api_docs" -> "site:$target (inurl:swagger OR inurl:openapi OR inurl:api-docs OR intitle:\"Swagger UI\")$keywordPart"

            // GitHub
            "github_secrets" -> "${quoteAlways(target)} (api_key OR secret OR token OR password)$keywordPart"
            "github_env" -> "${quoteAlways(target)} (filename:.env OR filename:config OR extension:yml OR extension:properties)$keywordPart"
            "github_endpoints" -> "${quoteAlways(target)} (\"/api/\" OR \"graphql\" OR \"webhook\")$keywordPart"
            "github_internal_urls" -> "${quoteAlways(target)} (staging OR internal OR dev OR sandbox)$keywordPart"

            // Shodan
            "shodan_ssl" -> "ssl:${quoteAlways(target)}$keywordPart"
            "shodan_hostname" -> {
                val titleFilter = if (keyword.isNotEmpty()) " http.title:${quoteAlways(keyword)}" else ""
                "hostname:${quoteAlways(target)}$titleFilter"
            }
            "shodan_org" -> "org:${quoteAlways(target)}$keywordPart"
            "shodan_dashboards" -> "ssl:${quoteAlways(target)} (http.title:\"Dashboard\" OR http.title:\"Admin\" OR http.title:\"Login\")$keywordPart"
            "shodan_nonstandard_ports" -> "ssl:${quoteAlways(target)} -port:80 -port:443$keywordPart"

            // Censys
            "censys_tls" -> "services.tls.certificates.leaf_data.names: ${quoteAlways(target)}$keywordPart"
            "censys_http" -> "(services.http.response.html_title: ${quoteAlways(target)} OR dns.names: ${quoteAlways(target)})$keywordPart"
            "censys_asn" -> "autonomous_system.description: ${quoteAlways(target)}$keywordPart"

            // Pastes
            "paste_sites" -> "${quoteAlways(target)} (site:pastebin.com OR site:ghostbin.com OR site:controlc.com OR site:dpaste.org)$keywordPart"
            "paste_dev_forums" -> "${quoteAlways(target)} (site:gist.github.com OR site:stackoverflow.com OR site:reddit.com)$keywordPart"
            "paste_docs_boards" -> "${quoteAlways(target)} (site:trello.com OR site:notion.site OR site:docs.google.com)$keywordPart"

            // Reddit
            "reddit_mentions" -> "${quoteAlways(target)}$keywordPart"
            "reddit_security_reviews" -> "${quoteAlways(target)} (breach OR phishing OR leak OR outage OR security)$keywordPart"
            "reddit_support" -> "${quoteAlways(target)} (scam OR fake OR support OR compromised)$keywordPart"

            // Wayback
            "wayback_wildcard" -> "$waybackHost/*"
            "wayback_subdomains" -> "*.$waybackHost/*"
            "wayback_robots" -> "$waybackHost/robots.txt"
            "wayback_sitemap" -> "$waybackHost/sitemap.xml"

            // LinkedIn
            "linkedin_company" -> "site:linkedin.com/company ${quoteAlways(target)}$keywordPart"
            "linkedin_security_roles" -> "site:linkedin.com/in ${quoteAlways(target)} (engineer OR security OR devops OR cloud)$keywordPart"
            "linkedin_posts" -> "site:linkedin.com/posts ${quoteAlways(target)}$keywordPart"

            else -> "${quoteIfNeeded(target)}$keywordPart"
        }.trim()
    }

    fun generateForEngine(
        engine: DorkEngine,
        rawTarget: String,
        extraKeyword: String = "",
        selectedFileTypes: Set<String> = setOf("pdf"),
        excludeWww: Boolean = true
    ): List<GeneratedDork> {
        return templates
            .filter { it.engine == engine }
            .map { tpl ->
                val q = buildQuery(
                    templateId = tpl.id,
                    rawTarget = rawTarget,
                    extraKeyword = extraKeyword,
                    selectedFileTypes = selectedFileTypes,
                    excludeWww = excludeWww
                )
                GeneratedDork(
                    id = tpl.id,
                    engine = tpl.engine,
                    title = tpl.title,
                    description = tpl.description,
                    query = q,
                    searchUrl = buildSearchUrl(tpl.engine, q)
                )
            }
    }

    fun buildCustomQuery(
        engine: DorkEngine,
        rawTarget: String,
        extraKeyword: String,
        selectedFileTypes: Set<String>,
        useExactMatch: Boolean,
        excludeWww: Boolean
    ): GeneratedDork {
        val target = normalizeTarget(rawTarget, engine)
        val keyword = extraKeyword.trim().replace("\"", "")

        if (engine == DorkEngine.WAYBACK) {
            val baseHost = target.ifBlank { "" }
            val query = when {
                baseHost.isEmpty() -> ""
                keyword.isNotEmpty() -> "${baseHost.trimEnd('/')}/${keyword.trimStart('/')}"
                else -> "${baseHost.trimEnd('/')}/*"
            }
            return GeneratedDork(
                id = "custom_wayback",
                engine = engine,
                title = "Custom Wayback snapshot",
                description = "Live archive URL pattern from your active inputs",
                query = query,
                searchUrl = if (query.isNotEmpty()) buildSearchUrl(engine, query) else ""
            )
        }

        val parts = mutableListOf<String>()

        if (target.isNotEmpty()) {
            val formatted = when (engine) {
                DorkEngine.GOOGLE -> if (useExactMatch || target.contains('@') || target.contains(' ')) {
                    quoteAlways(target)
                } else {
                    "site:$target" + if (excludeWww && !target.startsWith("www.", ignoreCase = true)) " -site:www.$target" else ""
                }
                DorkEngine.GITHUB -> quoteAlways(target)
                DorkEngine.SHODAN -> if (target.contains(' ')) "org:${quoteAlways(target)}" else "ssl:${quoteAlways(target)}"
                DorkEngine.CENSYS -> "services.tls.certificates.leaf_data.names: ${quoteAlways(target)}"
                DorkEngine.PASTES -> "${quoteAlways(target)} (site:pastebin.com OR site:gist.github.com OR site:dpaste.org)"
                DorkEngine.REDDIT -> quoteAlways(target)
                DorkEngine.LINKEDIN -> "site:linkedin.com ${quoteAlways(target)}"
                DorkEngine.WAYBACK -> target
            }
            parts += formatted
        }

        if (keyword.isNotEmpty()) {
            parts += if (useExactMatch) quoteAlways(keyword) else quoteIfNeeded(keyword)
        }

        if (engine == DorkEngine.GOOGLE && selectedFileTypes.isNotEmpty()) {
            parts += buildFileTypeClause(selectedFileTypes)
        }

        val query = parts.joinToString(" ").trim()
        return GeneratedDork(
            id = "custom_${engine.name.lowercase(Locale.US)}",
            engine = engine,
            title = "Custom ${engine.label} query",
            description = "Live query from your active filters",
            query = query,
            searchUrl = if (query.isNotEmpty()) buildSearchUrl(engine, query) else ""
        )
    }

    fun buildSearchUrl(engine: DorkEngine, query: String): String {
        val trimmed = query.trim()
        if (engine == DorkEngine.WAYBACK) {
            return engine.baseSearchUrl + trimmed.removePrefix("https://").removePrefix("http://")
        }
        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        return engine.baseSearchUrl + encoded
    }

    fun exportPackMarkdown(
        engine: DorkEngine,
        target: String,
        dorks: List<GeneratedDork>
    ): String {
        val labelTarget = target.trim().ifBlank { "default target" }
        return buildString {
            appendLine("# OSINT Query Pack — ${engine.label}")
            appendLine("**Target:** `$labelTarget`")
            appendLine("**Queries:** ${dorks.size}")
            appendLine()
            dorks.forEachIndexed { idx, d ->
                appendLine("## ${idx + 1}. ${d.title}")
                appendLine(d.description)
                appendLine("```")
                appendLine(d.query)
                appendLine("```")
                if (d.searchUrl.isNotBlank()) {
                    appendLine("[Open in ${d.engine.label}](${d.searchUrl})")
                }
                appendLine()
            }
        }.trim()
    }

    fun exportBookmarksMarkdown(bookmarks: List<DorkExportItem>): String {
        if (bookmarks.isEmpty()) return "# Saved OSINT Bookmarks\n\nNo saved queries."
        return buildString {
            appendLine("# Saved OSINT Bookmarks (${bookmarks.size})")
            appendLine()
            bookmarks.forEachIndexed { idx, item ->
                appendLine("## ${idx + 1}. ${item.title} (${item.engineLabel})")
                if (item.note.isNotBlank()) {
                    appendLine("> ${item.note}")
                }
                appendLine("```")
                appendLine(item.query)
                appendLine("```")
                if (item.searchUrl.isNotBlank()) {
                    appendLine("[Open search](${item.searchUrl})")
                }
                appendLine()
            }
        }.trim()
    }

    private fun buildFileTypeClause(selected: Set<String>): String {
        val clean = selected
            .map { it.trim().lowercase(Locale.US).removePrefix(".") }
            .filter { it.isNotEmpty() && it.all { ch -> ch.isLetterOrDigit() } }
            .distinct()
        return when (clean.size) {
            0 -> "filetype:pdf"
            1 -> "filetype:${clean.first()}"
            else -> clean.joinToString(prefix = "(", separator = " OR ", postfix = ")") { "filetype:$it" }
        }
    }

    private fun quoteAlways(value: String): String {
        val clean = value.replace("\"", "")
        return "\"$clean\""
    }

    private fun quoteIfNeeded(value: String): String =
        if (value.any { it.isWhitespace() || it == ':' }) quoteAlways(value) else value
}
