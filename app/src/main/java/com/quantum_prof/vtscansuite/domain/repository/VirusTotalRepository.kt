// domain/repository/VirusTotalRepository.kt
package com.quantum_prof.vtscansuite.domain.repository

import com.quantum_prof.vtscansuite.data.model.FileReportResponse
import java.io.File

/** Phasen eines Scan-Vorgangs – treiben die Fortschrittsanzeige in der UI. */
enum class ScanPhase {
    CHECKING,    // Bekannten Hash/URL abfragen
    UPLOADING,   // Datei wird hochgeladen (determinierter Fortschritt)
    SUBMITTING,  // URL wird eingereicht
    ANALYZING,   // VirusTotal analysiert
    FETCHING     // Endgültigen Bericht abrufen
}

/** progress == null bedeutet "unbestimmt". */
typealias ProgressCallback = (phase: ScanPhase, progress: Float?) -> Unit

interface VirusTotalRepository {
    suspend fun getFileReport(apiKey: String, hash: String): Result<FileReportResponse>

    suspend fun getIpReport(apiKey: String, ip: String): Result<FileReportResponse> =
        Result.failure(UnsupportedOperationException("IP lookup not implemented"))

    suspend fun getDomainReport(apiKey: String, domain: String): Result<FileReportResponse> =
        Result.failure(UnsupportedOperationException("Domain lookup not implemented"))

    /** Lädt einen vorhandenen Bericht (Datei oder URL) anhand seiner ID neu. */
    suspend fun getReport(apiKey: String, id: String, isUrl: Boolean): Result<FileReportResponse>

    suspend fun getReportByType(apiKey: String, id: String, type: String): Result<FileReportResponse> =
        when (type.lowercase()) {
            "ip_address" -> getIpReport(apiKey, id)
            "domain" -> getDomainReport(apiKey, id)
            "url" -> getReport(apiKey, id, isUrl = true)
            else -> getReport(apiKey, id, isUrl = false)
        }

    /**
     * [knownHash] spart das zweite vollständige Lesen der Datei: der Aufrufer hat den
     * SHA-256 für den Lookup meist schon berechnet.
     */
    suspend fun uploadFile(
        apiKey: String,
        file: File,
        knownHash: String? = null,
        onProgress: ProgressCallback = { _, _ -> }
    ): Result<FileReportResponse>

    suspend fun scanUrl(
        apiKey: String,
        url: String,
        onProgress: ProgressCallback = { _, _ -> }
    ): Result<FileReportResponse>

    /**
     * Best-effort enrichment of a fetched report with VirusTotal relationships
     * (contacted domains/IPs/URLs, dropped/bundled files, etc.) and sandbox
     * behaviour/network summary (/files/{id}/behaviour_summary). Never fails the scan.
     */
    suspend fun enrichReport(apiKey: String, report: FileReportResponse): FileReportResponse = report
}
