package com.quantum_prof.vtscansuite

import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import com.quantum_prof.vtscansuite.ui.util.ReportMarkdownExporter
import kotlinx.serialization.encodeToString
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
    fun markdownPrependsCustomPromptAndIncludesAllAnalysisSections() {
        val raw = """
            {
              "data": {
                "id": "deadbeef1234",
                "type": "file",
                "attributes": {
                  "meaningful_name": "sample.apk",
                  "sha256": "deadbeef1234",
                  "packers": { "PEiD": "UPX" },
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
                  "sandbox_verdicts": {
                    "Zenbox": {
                      "sandbox_name": "Zenbox",
                      "category": "malicious",
                      "malware_names": ["Trojan.AndroidOS"]
                    }
                  },
                  "androguard": {
                    "Package": "com.example.sample",
                    "RiskIndicator": {
                      "APK": { "DEX_CODE": 2 }
                    },
                    "intent_filters": {
                      "action": ["android.intent.action.BOOT_COMPLETED"]
                    },
                    "Permissions": {
                      "android.permission.READ_SMS": {
                        "permission_type": "dangerous",
                        "short_description": "read SMS messages"
                      },
                      "android.permission.INTERNET": {
                        "permission_type": "normal",
                        "short_description": "full network access"
                      }
                    }
                  }
                },
                "relationships": {
                  "contacted_domains": {
                    "data": [{ "id": "evil.example.com", "type": "domain" }]
                  },
                  "contacted_ips": {
                    "data": [{ "id": "198.51.100.7", "type": "ip_address" }]
                  },
                  "dropped_files": {
                    "data": [{ "id": "abcd9999", "type": "file" }]
                  }
                },
                "behaviour_summary": {
                  "processes_created": ["/system/bin/sh -c id"],
                  "files_written": ["/data/local/tmp/payload.bin"],
                  "mitre_attack_techniques": [
                    { "id": "T1412", "name": "Capture SMS Messages" }
                  ],
                  "dns_lookups": [
                    { "hostname": "evil.example.com", "resolved_ips": ["198.51.100.7"] }
                  ],
                  "http_conversations": [
                    { "request_method": "POST", "url": "http://evil.example.com/gate" }
                  ],
                  "ip_traffic": [
                    { "destination_ip": "198.51.100.7", "destination_port": 443, "transport_layer_protocol": "tcp" }
                  ]
                }
              }
            }
        """.trimIndent()

        val report = json.decodeFromString<FileReportResponse>(raw)
        val roundTrip = json.decodeFromString<FileReportResponse>(json.encodeToString(report))
        val prompt = "Custom AI prompt: explain everything in Arabic."
        val md = ReportMarkdownExporter.buildMarkdown(roundTrip, "Sample App", prompt)

        assertTrue(md.indexOf(prompt) < md.indexOf("# VirusTotal Scan Report"))
        assertTrue(md.contains("## Static Analysis"))
        assertTrue(md.contains("UPX"))
        assertTrue(md.contains("## Android Analysis (Androguard)"))
        assertTrue(md.contains("com.example.sample"))
        assertTrue(md.contains("Risk Indicators"))
        assertTrue(md.contains("intent_filters".replace('_', ' ').replaceFirstChar { it.uppercase() }))
        assertTrue(md.contains("## Permission Analysis"))
        assertTrue(md.contains("High-Risk / Sensitive Permissions (1)"))
        assertTrue(md.contains("read SMS messages"))
        assertTrue(md.contains("## Behavior Analysis"))
        assertTrue(md.contains("/system/bin/sh -c id"))
        assertTrue(md.contains("Capture SMS Messages"))
        assertTrue(md.contains("## Network Analysis"))
        assertTrue(md.contains("evil.example.com"))
        assertTrue(md.contains("198.51.100.7"))
        assertTrue(md.contains("## Relations"))
        assertTrue(md.contains("abcd9999"))
        assertTrue(md.contains("Avast"))
        assertTrue(md.contains("Android:Evo-gen [Trj]"))
        assertTrue(md.contains("Summary of Remaining Engines (2)"))
        assertFalse(md.contains("| BitDefender |"))
    }
}
