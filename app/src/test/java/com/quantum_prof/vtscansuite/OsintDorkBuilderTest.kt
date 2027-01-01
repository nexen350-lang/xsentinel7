package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.offline.DorkEngine
import com.quantum_prof.vtscansuite.offline.OsintDorkBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OsintDorkBuilderTest {

    @Test
    fun normalizeTargetStripsSchemePathAndPort() {
        assertEquals(
            "example.com",
            OsintDorkBuilder.normalizeTarget("https://example.com:8443/login?next=/admin", DorkEngine.GOOGLE)
        )
        assertEquals(
            "user@example.com",
            OsintDorkBuilder.normalizeTarget("  user@example.com  ", DorkEngine.PASTES)
        )
        assertEquals(
            "Acme Corp",
            OsintDorkBuilder.normalizeTarget("\"Acme Corp\"", DorkEngine.SHODAN)
        )
    }

    @Test
    fun buildQuerySupportsMultipleFileTypesOnGoogle() {
        val query = OsintDorkBuilder.buildQuery(
            templateId = "google_files",
            rawTarget = "https://example.com/home",
            extraKeyword = "budget",
            selectedFileTypes = linkedSetOf("pdf", "xls")
        )
        assertEquals("site:example.com (filetype:pdf OR filetype:xls) budget", query)
    }

    @Test
    fun buildQueryExcludesWwwForSubdomains() {
        val withExclude = OsintDorkBuilder.buildQuery(
            templateId = "google_subdomains",
            rawTarget = "example.com",
            excludeWww = true
        )
        assertTrue(withExclude.contains("-site:www.example.com"))

        val withoutExclude = OsintDorkBuilder.buildQuery(
            templateId = "google_subdomains",
            rawTarget = "example.com",
            excludeWww = false
        )
        assertFalse(withoutExclude.contains("-site:www.example.com"))
    }

    @Test
    fun generateForEngineCreatesEncodedSearchUrls() {
        val list = OsintDorkBuilder.generateForEngine(DorkEngine.GITHUB, "example.com")
        assertTrue(list.isNotEmpty())
        assertTrue(list.all { it.engine == DorkEngine.GITHUB })
        assertTrue(list.all { it.searchUrl.startsWith("https://github.com/search?type=code&q=") })
        assertFalse(list.first().searchUrl.contains(" "))
    }

    @Test
    fun buildCustomQueryHandlesEmptyAndPopulatedInputs() {
        val empty = OsintDorkBuilder.buildCustomQuery(
            engine = DorkEngine.GOOGLE,
            rawTarget = "",
            extraKeyword = "",
            selectedFileTypes = emptySet(),
            useExactMatch = false,
            excludeWww = true
        )
        assertEquals("", empty.query)
        assertEquals("", empty.searchUrl)

        val populated = OsintDorkBuilder.buildCustomQuery(
            engine = DorkEngine.SHODAN,
            rawTarget = "example.com",
            extraKeyword = "Apache",
            selectedFileTypes = emptySet(),
            useExactMatch = true,
            excludeWww = false
        )
        assertEquals("ssl:\"example.com\" \"Apache\"", populated.query)
    }

    @Test
    fun supportsRedditWaybackLinkedinAndMarkdownExport() {
        val wayback = OsintDorkBuilder.generateForEngine(DorkEngine.WAYBACK, "https://example.com/")
        assertTrue(wayback.isNotEmpty())
        assertEquals("https://web.archive.org/web/*/example.com/*", wayback.first().searchUrl)

        val reddit = OsintDorkBuilder.generateForEngine(DorkEngine.REDDIT, "Acme Corp")
        assertTrue(reddit.isNotEmpty())
        assertTrue(reddit.first().searchUrl.startsWith("https://www.reddit.com/search/?q="))

        val linkedin = OsintDorkBuilder.generateForEngine(DorkEngine.LINKEDIN, "Acme Corp")
        assertTrue(linkedin.isNotEmpty())
        assertTrue(linkedin.first().query.startsWith("site:linkedin.com/company"))

        val md = OsintDorkBuilder.exportPackMarkdown(DorkEngine.REDDIT, "Acme Corp", reddit)
        assertTrue(md.contains("# OSINT Query Pack"))
        assertTrue(md.contains("Acme Corp"))

        val bmMd = OsintDorkBuilder.exportBookmarksMarkdown(
            listOf(
                com.quantum_prof.vtscansuite.offline.DorkExportItem(
                    title = "Check",
                    engineLabel = "Google",
                    query = "site:example.com",
                    searchUrl = "https://www.google.com/search?q=site%3Aexample.com",
                    note = "Audit note"
                )
            )
        )
        assertTrue(bmMd.contains("Saved OSINT Bookmarks (1)"))
        assertTrue(bmMd.contains("Audit note"))
    }
}

