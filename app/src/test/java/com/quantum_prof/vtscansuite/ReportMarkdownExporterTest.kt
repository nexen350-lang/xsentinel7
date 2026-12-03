package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.util.ReportMarkdownExporter
import kotlinx.serialization.json.Json
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportMarkdownExporterTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        explicitNulls = false
    }

    @Test
    fun markdownPrependsCustomPromptAndFormatsFlaggedPlusSummary() {
        val raw = """
            {
              "data": {
                "id": "deadbeef1234",
                "type": "file",
                "attributes": {
                  "meaningful_name": "sample.apk",
                  "sha256": "deadbeef1234",
                  "last_analysis_stats": {
                    "malicious": 1,
                    "suspicious": 0,
                    "harmless": 0,
                    "undetected": 2
                  },
                  "last_analysis_results": {
                    "Avast": {
                      "engine_name": "Avast",
                      "category": "malicious",
                      "result": "Android:Evo-gen [Trj]",
                      "engine_version": "24.1"
                    },
                    "BitDefender": {
                      "engine_name": "BitDefender",
                      "category": "undetected"
                    },
                    "ESET": {
                      "engine_name": "ESET-NOD32",
                      "category": "undetected"
                    }
                  },
                  "androguard": {
                    "Package": "com.example.sample",
                    "Permissions": {
                      "android.permission.READ_SMS": {}
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val report = json.decodeFromString<FileReportResponse>(raw)
        val prompt = "Custom AI prompt: explain everything in Arabic."
        val md = ReportMarkdownExporter.buildMarkdown(report, "Sample App", prompt)

        assertTrue(md.indexOf(prompt) < md.indexOf("# VirusTotal Scan Report"))
        assertTrue(md.contains("Avast"))
        assertTrue(md.contains("Android:Evo-gen [Trj]"))
        assertTrue(md.contains("Summary of Remaining Engines (2)"))
        assertFalse(md.contains("| BitDefender |"))
        assertTrue(md.contains("com.example.sample"))
        assertTrue(md.contains("android.permission.READ_SMS"))
    }
}
