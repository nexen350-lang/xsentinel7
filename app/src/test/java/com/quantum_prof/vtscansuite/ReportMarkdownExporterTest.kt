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
                  "crowdsourced_ai_results": [
                    {
                      "category": "code_insight",
                      "source": "VirusTotal Code Insight",
                      "analysis": "Reads contacts and exfiltrates device data."
                    }
                  ],
                  "popular_threat_classification": {
                    "suggested_threat_label": "trojan.androidos/sample"
                  },
                  "androguard": {
                    "Package": "com.example.sample",
                    "certificate": {
                      "Subject": {
                        "CN": "Sample Dev",
                        "O": "Example Org",
                        "C": "US"
                      },
                      "Issuer": {
                        "CN": "Sample CA",
                        "O": "Example CA",
                        "C": "US"
                      },
                      "validfrom": "2024-01-01 00:00:00",
                      "validto": "2049-01-01 00:00:00",
                      "thumbprint": "aabbccddeeff00112233445566778899aabbccdd"
                    },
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
                  "verdicts": ["MALICIOUS"],
                  "processes_created": ["/system/bin/sh -c id"],
                  "files_written": ["/data/local/tmp/payload.bin"],
                  "mitre_attack_techniques": [
                    {
                      "id": "T1406",
                      "severity": "IMPACT_SEVERITY_INFO",
                      "signature_description": "Uses obfuscated strings in DEX",
                      "refs": [{ "ref": "INTERNAL_REF", "value": "should_hide" }],
                      "signature_matches": [{ "match_data": "hidden_match" }]
                    }
                  ],
                  "signature_matches": [
                    { "id": "sig_1", "description": "internal signature match" }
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

        // Consistent Analyzed Engines = malicious(1) + suspicious(0) + harmless(0) + undetected(2) + unsupported(1) + timeout(1) = 5
        assertTrue(md.contains("- **Analyzed Engines:** 5"))
        assertTrue(md.contains("- **Unsupported:** 1"))
        assertTrue(md.contains("- **Timeout:** 1"))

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

        // 4. Key Findings + Code Insights + APK Certificate + Permissions (Dangerous & Normal)
        val verdictIdx = md.indexOf("## Overall Verdict & Detection Breakdown")
        val keyFindingsIdx = md.indexOf("## Key Findings")
        val threatIdx = md.indexOf("## Threat Classification")
        assertTrue(verdictIdx in 0 until keyFindingsIdx)
        assertTrue(keyFindingsIdx < threatIdx)
        assertTrue(md.contains("SYSTEM_ALERT_WINDOW"))
        assertTrue(md.contains("READ_CONTACTS"))

        assertTrue(md.contains("## Code Insights"))
        assertTrue(md.contains("Reads contacts and exfiltrates device data."))

        assertTrue(md.contains("## Android Analysis (Androguard)"))
        assertFalse(md.contains("Permission details"))
        assertTrue(md.contains("### APK Certificate"))
        assertTrue(md.contains("- **Subject:** CN=Sample Dev, O=Example Org, C=US"))
        assertTrue(md.contains("- **Issuer:** CN=Sample CA, O=Example CA, C=US"))
        assertTrue(md.contains("- **Valid From:** 2024-01-01 00:00"))
        assertTrue(md.contains("- **Valid To:** 2049-01-01 00:00"))
        assertTrue(md.contains("- **SHA-1 Thumbprint:** `aabbccddeeff00112233445566778899aabbccdd`"))

        assertTrue(md.contains("## Permissions"))
        assertTrue(md.contains("### Dangerous (3)") || md.contains("### Dangerous (2)"))
        assertTrue(md.contains("### Normal (3)"))
        assertTrue(md.contains("Unknown Android-reference permissions (2)"))
        assertTrue(md.contains("`com.example.CUSTOM_ONE`, `com.example.CUSTOM_TWO`"))
        assertFalse(md.contains("Unknown permission from android reference"))

        // 5. Behavior Analysis: Sandbox Verdicts & MITRE ATT&CK without Refs / signature_matches
        assertTrue(md.contains("### Sandbox Verdicts"))
        assertTrue(md.contains("- **Zenbox:** **MALICIOUS**"))
        assertTrue(md.contains("### MITRE ATT&CK Techniques (1)"))
        assertTrue(md.contains("- **T1406** [INFO] — Uses obfuscated strings in DEX"))
        assertFalse(md.contains("INTERNAL_REF"))
        assertFalse(md.contains("hidden_match"))
        assertFalse(md.contains("signature_matches", ignoreCase = true))

        // 6. Security Engine Results lists
        assertTrue(md.contains("Avast"))
        assertTrue(md.contains("Android:Evo-gen [Trj]"))
        assertTrue(md.contains("Summary of Remaining Engines (4)"))
        assertTrue(md.contains("**Timeout / Failure Engines:** ClamAV"))
        assertTrue(md.contains("**Type Unsupported Engines:** Symantec"))
        assertTrue(md.contains("**Undetected Engines:** BitDefender, ESET-NOD32"))
        assertFalse(md.contains("| BitDefender |"))
        assertTrue(ReportMarkdownExporter.suggestedFilename(roundTrip, "Sample App").startsWith("sentinel-report-"))
    }

    @Test
    fun fileWithoutSandboxWritesNotExecutedFallbackAndCleanBehaviourVerdictNormalized() {
        val rawNoSandbox = """
            {
              "data": {
                "id": "cafebabe0001",
                "type": "file",
                "attributes": {
                  "meaningful_name": "clean.bin",
                  "last_analysis_stats": {
                    "malicious": 0,
                    "suspicious": 0,
                    "harmless": 5,
                    "undetected": 60,
                    "type-unsupported": 3,
                    "timeout": 2
                  }
                }
              }
            }
        """.trimIndent()

        val report = json.decodeFromString<FileReportResponse>(rawNoSandbox)
        val md = ReportMarkdownExporter.buildMarkdown(report, "clean.bin", "")
        assertTrue(md.contains("- **Analyzed Engines:** 70"))
        assertTrue(md.contains("## Behavior Analysis"))
        assertTrue(md.contains("### Sandbox Verdicts"))
        assertTrue(md.contains("Not executed in sandbox"))

        val rawCleanSummary = """
            {
              "data": {
                "id": "cafebabe0002",
                "type": "file",
                "attributes": {
                  "meaningful_name": "app.apk",
                  "last_analysis_stats": { "malicious": 0, "undetected": 50 }
                },
                "behaviour_summary": {
                  "verdicts": ["harmless"]
                }
              }
            }
        """.trimIndent()
        val cleanReport = json.decodeFromString<FileReportResponse>(rawCleanSummary)
        val cleanMd = ReportMarkdownExporter.buildMarkdown(cleanReport, "app.apk", "")
        assertTrue(cleanMd.contains("- **Verdict:** **CLEAN**"))
        assertFalse(cleanMd.contains("Not executed in sandbox"))
    }

    @Test
    fun ipAndDomainReportsExportDedicatedIntelligenceWithoutSandboxNoise() {
        val rawIp = """
            {
              "data": {
                "id": "8.8.8.8",
                "type": "ip_address",
                "attributes": {
                  "asn": 15169,
                  "as_owner": "GOOGLE",
                  "country": "US",
                  "continent": "NA",
                  "network": "8.8.8.0/24",
                  "regional_internet_registry": "ARIN",
                  "last_analysis_stats": { "malicious": 0, "harmless": 70, "undetected": 15 }
                }
              }
            }
        """.trimIndent()
        val ipReport = json.decodeFromString<FileReportResponse>(rawIp)
        val ipMd = ReportMarkdownExporter.buildMarkdown(ipReport, "8.8.8.8", "")
        assertTrue(ipMd.contains("- **Item Type:** IP Address"))
        assertTrue(ipMd.contains("https://www.virustotal.com/gui/ip-address/8.8.8.8"))
        assertTrue(ipMd.contains("## IP Intelligence"))
        assertTrue(ipMd.contains("- **AS Owner:** GOOGLE"))
        assertTrue(ipMd.contains("- **ASN:** AS15169"))
        assertFalse(ipMd.contains("Not executed in sandbox"))
        assertFalse(ipMd.contains("## Static Analysis & File Identity"))

        val rawDomain = """
            {
              "data": {
                "id": "example.com",
                "type": "domain",
                "attributes": {
                  "registrar": "Example Registrar LLC",
                  "jarm": "2ad2ad0002ad2ad22c42d42d000000",
                  "last_dns_records": [
                    { "type": "A", "value": "93.184.216.34", "ttl": 300 }
                  ],
                  "last_analysis_stats": { "malicious": 0, "harmless": 80, "undetected": 5 }
                }
              }
            }
        """.trimIndent()
        val domainReport = json.decodeFromString<FileReportResponse>(rawDomain)
        val domainMd = ReportMarkdownExporter.buildMarkdown(domainReport, "example.com", "")
        assertTrue(domainMd.contains("- **Item Type:** Domain"))
        assertTrue(domainMd.contains("https://www.virustotal.com/gui/domain/example.com"))
        assertTrue(domainMd.contains("## Domain & DNS Intelligence"))
        assertTrue(domainMd.contains("- **Registrar:** Example Registrar LLC"))
        assertTrue(domainMd.contains("### DNS Records (1)"))
        assertTrue(domainMd.contains("| A | `93.184.216.34` | 300s |"))
    }
}
