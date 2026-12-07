package com.quantum_prof.vtscansuite.data.remote

import com.quantum_prof.vtscansuite.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeminiReportAnalyzer @Inject constructor(
    private val json: Json
) {
    private val client: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.HEADERS
                redactHeader("x-goog-api-key")
            }
            builder.addInterceptor(logging)
        }
        builder.build()
    }

    suspend fun analyze(apiKey: String, markdownReport: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmedKey = apiKey.trim()
                require(trimmedKey.isNotEmpty()) {
                    "Add your Gemini API key in Settings to run in-app AI analysis."
                }

                // Truncate extremely large reports to stay well within token limits while keeping key findings & engines.
                val boundedReport = if (markdownReport.length > MAX_REPORT_CHARS) {
                    markdownReport.take(MAX_REPORT_CHARS) + "\n\n[Report truncated for length]"
                } else {
                    markdownReport
                }

                val payload = buildJsonObject {
                    put("contents", buildJsonArray {
                        add(buildJsonObject {
                            put("parts", buildJsonArray {
                                add(buildJsonObject {
                                    put("text", boundedReport)
                                })
                            })
                        })
                    })
                }.toString()

                val request = Request.Builder()
                    .url(GEMINI_ENDPOINT)
                    .header("x-goog-api-key", trimmedKey)
                    .header("Content-Type", "application/json")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()

                client.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val apiMessage = extractErrorMessage(rawBody)
                        error(apiMessage ?: "Gemini API error (HTTP ${response.code})")
                    }
                    val parsed = json.parseToJsonElement(rawBody) as? JsonObject
                        ?: error("Unexpected response from Gemini API.")
                    val text = extractCandidateText(parsed)
                    if (text.isNullOrBlank()) {
                        error("Gemini returned an empty response.")
                    }
                    text.trim()
                }
            }
        }

    private fun extractCandidateText(root: JsonObject): String? {
        val candidates = root["candidates"] as? JsonArray ?: return null
        val first = candidates.firstOrNull() as? JsonObject ?: return null
        val content = first["content"] as? JsonObject ?: return null
        val parts = content["parts"] as? JsonArray ?: return null
        return parts.mapNotNull { part ->
            ((part as? JsonObject)?.get("text") as? JsonPrimitive)?.content
        }.joinToString("\n").takeIf { it.isNotBlank() }
    }

    private fun extractErrorMessage(rawBody: String): String? = runCatching {
        val obj = json.parseToJsonElement(rawBody) as? JsonObject ?: return null
        val err = obj["error"] as? JsonObject ?: return null
        (err["message"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
    }.getOrNull()

    companion object {
        private const val GEMINI_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"
        private const val MAX_REPORT_CHARS = 90_000
    }
}
