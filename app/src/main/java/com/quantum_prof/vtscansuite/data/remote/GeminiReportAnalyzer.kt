package com.quantum_prof.vtscansuite.data.remote

import com.quantum_prof.vtscansuite.BuildConfig
import com.quantum_prof.vtscansuite.data.util.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class GeminiModelInfo(
    val id: String,
    val displayName: String,
    val description: String = "",
    val isRecommended: Boolean = false
)

data class GeminiAnalysisResult(
    val text: String,
    val modelUsed: String,
    val fallbackFrom: String? = null
)

data class GeminiTestResult(
    val success: Boolean,
    val modelUsed: String,
    val latencyMs: Long,
    val message: String,
    val fallbackFrom: String? = null,
    val availableModels: List<GeminiModelInfo> = emptyList()
)

@Singleton
class GeminiReportAnalyzer @Inject constructor(
    private val json: Json
) {
    @Volatile
    private var cachedModels: List<GeminiModelInfo> = DEFAULT_MODELS

    private val client: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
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

    fun defaultModels(): List<GeminiModelInfo> = cachedModels

    suspend fun fetchAvailableModels(apiKey: String): Result<List<GeminiModelInfo>> =
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val trimmedKey = apiKey.trim()
                require(trimmedKey.isNotEmpty()) {
                    "Enter or save your Gemini API key first."
                }
                fetchModelsBlocking(trimmedKey)
            }
        }

    suspend fun testConnection(
        apiKey: String,
        preferredModel: String = DEFAULT_MODEL,
        onStatusUpdate: (String) -> Unit = {}
    ): GeminiTestResult = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return@withContext GeminiTestResult(
                success = false,
                modelUsed = preferredModel.ifBlank { DEFAULT_MODEL },
                latencyMs = 0L,
                message = "Enter or save a Gemini API key first."
            )
        }

        val startMs = System.currentTimeMillis()
        val generationResult = runCatchingCancellable {
            generateWithRetryAndFallback(
                apiKey = trimmedKey,
                promptText = "Reply with exactly: OK",
                preferredModel = preferredModel,
                maxOutputTokens = 16,
                onStatusUpdate = onStatusUpdate
            )
        }

        val models = runCatchingCancellable { fetchModelsBlocking(trimmedKey) }
            .getOrElse { cachedModels }

        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)

        generationResult.fold(
            onSuccess = { res ->
                val note = if (res.fallbackFrom != null) {
                    "Connected via ${res.modelUsed} (${elapsed}ms) after ${res.fallbackFrom} was busy/unavailable."
                } else {
                    "Connected to ${res.modelUsed} (${elapsed}ms)."
                }
                GeminiTestResult(
                    success = true,
                    modelUsed = res.modelUsed,
                    latencyMs = elapsed,
                    message = note,
                    fallbackFrom = res.fallbackFrom,
                    availableModels = models
                )
            },
            onFailure = { err ->
                GeminiTestResult(
                    success = false,
                    modelUsed = preferredModel.ifBlank { DEFAULT_MODEL },
                    latencyMs = elapsed,
                    message = err.message ?: "Gemini API test failed.",
                    availableModels = models
                )
            }
        )
    }

    suspend fun analyze(
        apiKey: String,
        markdownReport: String,
        preferredModel: String = DEFAULT_MODEL,
        onStatusUpdate: (String) -> Unit = {}
    ): Result<GeminiAnalysisResult> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val trimmedKey = apiKey.trim()
            require(trimmedKey.isNotEmpty()) {
                "Add your Gemini API key in Settings to run in-app AI analysis."
            }

            val boundedReport = boundMarkdownForGemini(markdownReport)

            generateWithRetryAndFallback(
                apiKey = trimmedKey,
                promptText = boundedReport,
                preferredModel = preferredModel,
                maxOutputTokens = null,
                onStatusUpdate = onStatusUpdate
            )
        }
    }

    private fun boundMarkdownForGemini(markdownReport: String): String {
        if (markdownReport.length <= MAX_REPORT_CHARS) return markdownReport

        val enginesMarker = "\n## Security Engine Results"
        val enginesIdx = markdownReport.indexOf(enginesMarker)
        val additionalMarker = "\n## Additional API Data"
        val additionalIdx = markdownReport.indexOf(additionalMarker)

        // If Security Engine Results exists, preserve it alongside the top report sections
        // by trimming verbose Additional API Data / middle sections first.
        if (enginesIdx > 0) {
            val engineSection = markdownReport.substring(enginesIdx)
            val trimmedEngines = if (engineSection.length > MAX_REPORT_CHARS / 2) {
                val undetectedMarker = "- **Undetected Engines:**"
                val uIdx = engineSection.indexOf(undetectedMarker)
                if (uIdx > 0 && uIdx < MAX_REPORT_CHARS / 2) {
                    engineSection.substring(0, uIdx) + "\n- *(Undetected engines list omitted for length)*\n"
                } else {
                    engineSection.take(MAX_REPORT_CHARS / 2) + "\n*(Engine tail truncated)*\n"
                }
            } else {
                engineSection
            }

            val headLimit = (MAX_REPORT_CHARS - trimmedEngines.length - 120).coerceAtLeast(10_000)
            val headSource = if (additionalIdx in 1 until enginesIdx) {
                markdownReport.substring(0, additionalIdx)
            } else {
                markdownReport.substring(0, enginesIdx)
            }
            val boundedHead = if (headSource.length > headLimit) {
                headSource.take(headLimit) + "\n\n[Middle sections truncated for length]"
            } else {
                headSource
            }
            return boundedHead + "\n" + trimmedEngines
        }

        return markdownReport.take(MAX_REPORT_CHARS) + "\n\n[Report truncated for length]"
    }

    private suspend fun generateWithRetryAndFallback(
        apiKey: String,
        promptText: String,
        preferredModel: String,
        maxOutputTokens: Int?,
        onStatusUpdate: (String) -> Unit
    ): GeminiAnalysisResult {
        val primary = normalizeModelId(preferredModel).ifBlank { DEFAULT_MODEL }
        val triedModels = LinkedHashSet<String>()
        val candidates = ArrayDeque<String>()

        candidates.addLast(primary)
        buildFallbackQueue(exclude = primary, fromModels = cachedModels).forEach {
            if (it !in candidates) candidates.addLast(it)
        }

        var fetchedLiveCandidates = false
        var lastError: Throwable? = null
        var modelsAttempted = 0

        while (candidates.isNotEmpty() && modelsAttempted < MAX_MODELS_TO_TRY) {
            val modelId = candidates.removeFirst()
            if (!triedModels.add(modelId)) continue
            modelsAttempted++

            val isPrimary = modelId == primary
            val maxAttemptsForModel = if (isPrimary) MAX_ATTEMPTS_PRIMARY else MAX_ATTEMPTS_FALLBACK

            if (!isPrimary) {
                onStatusUpdate("Switching to suitable model $modelId…")
            } else {
                onStatusUpdate("Contacting $modelId…")
            }

            var attempt = 0
            while (attempt < maxAttemptsForModel) {
                attempt++
                when (val outcome = executeSingleGenerate(apiKey, modelId, promptText, maxOutputTokens)) {
                    is CallOutcome.Success -> {
                        return GeminiAnalysisResult(
                            text = outcome.text,
                            modelUsed = modelId,
                            fallbackFrom = if (isPrimary) null else primary
                        )
                    }

                    is CallOutcome.Failure -> {
                        lastError = IllegalStateException(outcome.message)

                        if (outcome.isAuthError) {
                            throw IllegalStateException(outcome.message)
                        }

                        if (outcome.isModelUnsupported) {
                            // Skip further retries on this model and try live/fallback models
                            break
                        }

                        if (outcome.isRetryable && attempt < maxAttemptsForModel) {
                            val waitMs = outcome.retryDelayMs ?: (BASE_RETRY_DELAY_MS * attempt)
                            onStatusUpdate(
                                "$modelId is busy — retrying (${attempt + 1}/$maxAttemptsForModel)…"
                            )
                            delay(waitMs)
                            continue
                        }
                        break
                    }
                }
            }

            // If primary failed and we haven't checked the live model list yet, fetch it so
            // we can fall back to whatever models are currently active for this API key.
            if (!fetchedLiveCandidates) {
                fetchedLiveCandidates = true
                val liveModels = runCatchingCancellable { fetchModelsBlocking(apiKey) }.getOrNull()
                if (!liveModels.isNullOrEmpty()) {
                    buildFallbackQueue(exclude = primary, fromModels = liveModels).forEach { id ->
                        if (id !in triedModels && id !in candidates) {
                            candidates.addLast(id)
                        }
                    }
                }
            }
        }

        throw (lastError ?: IllegalStateException("All available Gemini models failed or were busy."))
    }

    private fun executeSingleGenerate(
        apiKey: String,
        modelId: String,
        promptText: String,
        maxOutputTokens: Int?
    ): CallOutcome {
        val payload = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject {
                            put("text", promptText)
                        })
                    })
                })
            })
            if (maxOutputTokens != null) {
                put("generationConfig", buildJsonObject {
                    put("maxOutputTokens", maxOutputTokens)
                })
            }
        }.toString()

        val request = Request.Builder()
            .url("$BASE_URL/models/$modelId:generateContent")
            .header("x-goog-api-key", apiKey)
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMessage = extractErrorMessage(rawBody)
                        ?: "Gemini API error (HTTP ${response.code})"
                    val lower = apiMessage.lowercase(Locale.US)
                    val retryAfterMs = response.header("Retry-After")
                        ?.toLongOrNull()
                        ?.let { (it * 1000L).coerceIn(500L, 5000L) }

                    val isAuth = response.code == 401 ||
                        response.code == 403 ||
                        (response.code == 400 && (
                            lower.contains("api key") ||
                                lower.contains("api_key") ||
                                lower.contains("permission") ||
                                lower.contains("unauthenticated")
                            ))

                    val isUnsupported = response.code == 404 ||
                        (response.code == 400 && (
                            lower.contains("not found") ||
                                lower.contains("not supported") ||
                                lower.contains("deprecated") ||
                                lower.contains("invalid model")
                            ))

                    val isBusy = response.code in BUSY_HTTP_CODES ||
                        BUSY_KEYWORDS.any { lower.contains(it) }

                    return CallOutcome.Failure(
                        message = apiMessage,
                        isAuthError = isAuth,
                        isModelUnsupported = isUnsupported,
                        isRetryable = isBusy,
                        retryDelayMs = retryAfterMs
                    )
                }

                val parsed = json.parseToJsonElement(rawBody) as? JsonObject
                    ?: return CallOutcome.Failure(
                        message = "Unexpected response from Gemini API.",
                        isRetryable = true
                    )

                val text = extractCandidateText(parsed)
                if (text.isNullOrBlank()) {
                    return CallOutcome.Failure(
                        message = "Gemini returned an empty response.",
                        isRetryable = true
                    )
                }
                CallOutcome.Success(text.trim())
            }
        } catch (e: IOException) {
            CallOutcome.Failure(
                message = e.message ?: "Network error contacting Gemini.",
                isRetryable = true
            )
        }
    }

    private fun fetchModelsBlocking(apiKey: String): List<GeminiModelInfo> {
        val request = Request.Builder()
            .url("$BASE_URL/models?pageSize=100")
            .header("x-goog-api-key", apiKey)
            .get()
            .build()

        val parsedList = client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = extractErrorMessage(rawBody)
                    ?: "Failed to load models (HTTP ${response.code})"
                error(errMsg)
            }
            val root = json.parseToJsonElement(rawBody) as? JsonObject
                ?: error("Unexpected models list format.")
            val modelsArr = root["models"] as? JsonArray ?: JsonArray(emptyList())

            modelsArr.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val rawName = (obj["name"] as? JsonPrimitive)?.content ?: return@mapNotNull null
                val id = normalizeModelId(rawName)
                if (!isSuitableTextAnalysisModel(id)) return@mapNotNull null

                val methods = (obj["supportedGenerationMethods"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.content }
                    .orEmpty()
                if ("generateContent" !in methods) return@mapNotNull null

                val display = (obj["displayName"] as? JsonPrimitive)?.content
                    ?.takeIf { it.isNotBlank() } ?: id
                val desc = (obj["description"] as? JsonPrimitive)?.content.orEmpty()

                GeminiModelInfo(
                    id = id,
                    displayName = display,
                    description = desc,
                    isRecommended = id in RECOMMENDED_MODEL_IDS
                )
            }
        }

        val sorted = sortModels(parsedList.distinctBy { it.id })
        if (sorted.isNotEmpty()) {
            cachedModels = sorted
        }
        return if (sorted.isNotEmpty()) sorted else cachedModels
    }

    private fun buildFallbackQueue(
        exclude: String,
        fromModels: List<GeminiModelInfo>
    ): List<String> {
        val result = ArrayList<String>()
        // Prioritize known reliable fast fallback order first
        FALLBACK_PRIORITY.forEach { candidate ->
            if (candidate != exclude && fromModels.any { it.id == candidate }) {
                result.add(candidate)
            }
        }
        // Add any remaining live models from the fetched list
        fromModels.forEach { info ->
            if (info.id != exclude && info.id !in result) {
                result.add(info.id)
            }
        }
        // Finally ensure static fallbacks are present even if not in cached list
        FALLBACK_PRIORITY.forEach { candidate ->
            if (candidate != exclude && candidate !in result) {
                result.add(candidate)
            }
        }
        return result
    }

    private fun sortModels(models: List<GeminiModelInfo>): List<GeminiModelInfo> {
        val rankMap = MODEL_SORT_ORDER.withIndex().associate { (idx, id) -> id to idx }
        return models.sortedWith(
            compareBy<GeminiModelInfo> { rankMap[it.id] ?: Int.MAX_VALUE }
                .thenByDescending { it.id.contains("2.5") || it.id.contains("3") }
                .thenByDescending { it.id.contains("flash") }
                .thenBy { it.id }
        )
    }

    private fun isSuitableTextAnalysisModel(id: String): Boolean {
        val lower = id.lowercase(Locale.US)
        if (!lower.startsWith("gemini-")) return false
        return EXCLUDED_MODEL_TOKENS.none { lower.contains(it) }
    }

    private fun normalizeModelId(raw: String): String =
        raw.trim().removePrefix("models/")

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

    private sealed interface CallOutcome {
        data class Success(val text: String) : CallOutcome
        data class Failure(
            val message: String,
            val isAuthError: Boolean = false,
            val isModelUnsupported: Boolean = false,
            val isRetryable: Boolean = false,
            val retryDelayMs: Long? = null
        ) : CallOutcome
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val MAX_REPORT_CHARS = 90_000
        private const val MAX_ATTEMPTS_PRIMARY = 3
        private const val MAX_ATTEMPTS_FALLBACK = 2
        private const val MAX_MODELS_TO_TRY = 4
        private const val BASE_RETRY_DELAY_MS = 1400L

        private val BUSY_HTTP_CODES = setOf(408, 429, 500, 502, 503, 504)
        private val BUSY_KEYWORDS = listOf(
            "busy",
            "overloaded",
            "resource_exhausted",
            "rate limit",
            "quota",
            "high demand",
            "unavailable",
            "try again",
            "temporarily"
        )

        private val EXCLUDED_MODEL_TOKENS = listOf(
            "embedding",
            "imagen",
            "veo",
            "lyria",
            "aqa",
            "tts",
            "audio",
            "robotics",
            "computer-use",
            "deep-research",
            "-image"
        )

        private val RECOMMENDED_MODEL_IDS = setOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.5-flash-lite"
        )

        private val MODEL_SORT_ORDER = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.5-pro",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite"
        )

        private val FALLBACK_PRIORITY = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite",
            "gemini-2.5-pro"
        )

        val DEFAULT_MODELS = listOf(
            GeminiModelInfo(
                id = "gemini-2.5-flash",
                displayName = "Gemini 2.5 Flash",
                description = "Fast, balanced reasoning (Default)",
                isRecommended = true
            ),
            GeminiModelInfo(
                id = "gemini-2.5-flash-lite",
                displayName = "Gemini 2.5 Flash-Lite",
                description = "Ultra-fast & high availability",
                isRecommended = true
            ),
            GeminiModelInfo(
                id = "gemini-2.5-pro",
                displayName = "Gemini 2.5 Pro",
                description = "Deepest threat analysis",
                isRecommended = true
            ),
            GeminiModelInfo(
                id = "gemini-2.0-flash",
                displayName = "Gemini 2.0 Flash",
                description = "Reliable fallback generation"
            ),
            GeminiModelInfo(
                id = "gemini-2.0-flash-lite",
                displayName = "Gemini 2.0 Flash-Lite",
                description = "Lightweight fallback model"
            )
        )
    }
}
