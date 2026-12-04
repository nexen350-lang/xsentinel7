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
    fun markdownPrependsCustomPromptAndAppliesAllFormattingImprovements() {
        val raw = """
            {
              "data": {
                "id": "deadbeef1234",
                "type": "file",
                "attributes": {
                  "meaningful_name": "sample.apk",
                  "sha256": "deadbeef1234",
                  "first_submission_date": 1700000000,
                  "last_analysis_date": 1700003600,
                  "last_modification_date": 1700007200,
                  "filecondis": {
                    "dhash": "1234abcd",
                    "raw_md5": "001122334455"
                  },
                  "contenthash": "ffeeddccbbaa",
                  "packers": { "PEiD": "UPX" },
                  "bundle_info": {
                    "type": "APK",
                    "num_children": 120,
                    "uncompressed_size": 2048000,
                    "highest_datetime": "2025-05-01 14:30:59",
                    "lowest_datetime": 1700000000,
                    "file_types": { "XML": 95, "JS": 24 },
                    "extensions": {
                      "Eml 11a2e4f1844f158c": 50,
                      "Eml 9988776655443322": 45,
                      "Eml-js aabbccddeeff0011": 24,
                      "dex": 1
                    }
                  },
                  "last_analysis_stats": {
                    "malicious": 1,
                    "suspicious": 0,
                    "harmless": 0,
                    "undetected": 2,
                    "type-unsupported": 1,
                    "timeout": 1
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
                    },
                    "Symantec": {
                      "engine_name": "Symantec",
                      "category": "type-unsupported"
                    },
                    "ClamAV": {
                      "engine_name": "ClamAV",
                      "category": "timeout"
                    }
                  },
                  "sandbox_verdicts": {
                    "Zenbox": {
                      "sandbox_name": "Zenbox",
                      "category": "malicious",
                      "malware_names": ["Trojan.AndroidOS"]
                    }
                  },
                  "popular_threat_classification": {
                    "suggested_threat_label": "trojan.androidos/sample"
                  },
                  "androguard": {
                    "Package": "com.example.sample",
                    "RiskIndicator": {
                      "APK": { "DEX_CODE": 2 }
                    },
                    "intent_filters": {
                      "action": ["android.intent.action.BOOT_COMPLETED"]
                    },
                    "permission_details": {
                      "android.permission.CAMERA": {
                        "permission_type": "dangerous",
                        "short_description": "take pictures and videos"
                      }
                    },
                    "Permissions": {
                      "android.permission.SYSTEM_ALERT_WINDOW": {
                        "permission_type": "dangerous",
                        "short_description": "draw over other apps"
                      },
                      "android.permission.READ_CONTACTS": {
                        "permission_type": "dangerous",
                        "short_description": "read your contacts"
                      },
                      "android.permission.INTERNET": {
                        "permission_type": "normal",
                        "short_description": "full network access"
                      },
                      "com.example.CUSTOM_ONE": {
                        "permission_type": "normal",
                        "short_description": "Unknown permission from android reference"
                      },
                      "com.example.CUSTOM_TWO": {
                        "permission_type": "normal",
                        "short_description": "Unknown permission from android reference"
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

        // 1. Bundle Info grouping
        assertTrue(md.contains("### Bundle Info"))
        assertTrue(md.contains("**Eml:** 95 files"))
        assertTrue(md.contains("**Eml-js:** 24 files"))
        assertTrue(md.contains("**Dex:** 1 file"))
        assertFalse(md.contains("11a2e4f1844f158c"))

        // 2. Additional API Data timestamp conversion & noise stripping
        assertTrue(md.contains("## Additional API Data"))
        assertFalse(md.contains("1700007200"))
        assertFalse(md.contains("filecondis", ignoreCase = true))
        assertFalse(md.contains("raw_md5", ignoreCase = true))
        assertFalse(md.contains("dhash", ignoreCase = true))
        assertFalse(md.contains("contenthash", ignoreCase = true))

        // 3. Consistent yyyy-MM-dd HH:mm date format (no dd.MM.yyyy)
        assertFalse(md.contains(Regex("""\d{2}\.\d{2}\.\d{4}""")))
        assertTrue(md.contains("2025-05-01 14:30"))

        // 4. Key Findings + deduplicated Android section + Permission Analysis + collapsed unknown ref
        val verdictIdx = md.indexOf("## Overall Verdict & Detection Breakdown")
        val keyFindingsIdx = md.indexOf("## Key Findings")
        val threatIdx = md.indexOf("## Threat Classification")
        assertTrue(verdictIdx in 0 until keyFindingsIdx)
        assertTrue(keyFindingsIdx < threatIdx)
        assertTrue(md.contains("SYSTEM_ALERT_WINDOW"))
        assertTrue(md.contains("READ_CONTACTS"))

        assertTrue(md.contains("## Android Analysis (Androguard)"))
        assertFalse(md.contains("Permission details"))
        assertTrue(md.contains("## Permission Analysis"))
        assertTrue(md.contains("### High-Risk / Sensitive Permissions (2)"))
        assertTrue(md.contains("Unknown Android-reference permissions (2)"))
        assertTrue(md.contains("`com.example.CUSTOM_ONE`, `com.example.CUSTOM_TWO`"))
        assertFalse(md.contains("Unknown permission from android reference"))

        // 5. Security Engine Results lists
        assertTrue(md.contains("Avast"))
        assertTrue(md.contains("Android:Evo-gen [Trj]"))
        assertTrue(md.contains("Summary of Remaining Engines (4)"))
        assertTrue(md.contains("**Timeout / Failure Engines:** ClamAV"))
        assertTrue(md.contains("**Type Unsupported Engines:** Symantec"))
        assertTrue(md.contains("**Undetected Engines:** BitDefender, ESET-NOD32"))
        assertFalse(md.contains("| BitDefender |"))
        assertTrue(ReportMarkdownExporter.suggestedFilename(roundTrip, "Sample App").startsWith("sentinel-report-"))
    }
}
