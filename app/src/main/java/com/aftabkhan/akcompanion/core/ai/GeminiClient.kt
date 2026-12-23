package com.aftabkhan.akcompanion.core.ai

import android.util.Log
import com.aftabkhan.akcompanion.core.data.prefs.StoredGeminiKey
import com.aftabkhan.akcompanion.core.model.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class GeminiEndpoint(val label: String) {
    V1_BETA("generativelanguage/v1beta"),
    V1("generativelanguage/v1"),
    VERTEX_EXPRESS("aiplatform/v1/publishers/google");

    fun buildUrl(cleanModelId: String, encodedKey: String): String {
        val encodedModel = URLEncoder.encode(cleanModelId, Charsets.UTF_8.name())
        return when (this) {
            V1_BETA -> "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent?key=$encodedKey"
            V1 -> "https://generativelanguage.googleapis.com/v1/models/$encodedModel:generateContent?key=$encodedKey"
            VERTEX_EXPRESS -> "https://aiplatform.googleapis.com/v1/publishers/google/models/$encodedModel:generateContent?key=$encodedKey"
        }
    }

    fun redactedPath(cleanModelId: String): String = when (this) {
        V1_BETA -> "https://generativelanguage.googleapis.com/v1beta/models/$cleanModelId:generateContent?key=***"
        V1 -> "https://generativelanguage.googleapis.com/v1/models/$cleanModelId:generateContent?key=***"
        VERTEX_EXPRESS -> "https://aiplatform.googleapis.com/v1/publishers/google/models/$cleanModelId:generateContent?key=***"
    }
}

data class AiGenerationResult(
    val rawText: String,
    val modelUsed: String,
    val providerLabel: String,
    val activeKeyId: String? = null,
    val usedFallback: Boolean = false,
    val autoHealedModel: String? = null
)

data class ConnectionTestResult(
    val ok: Boolean,
    val latencyMs: Long,
    val modelUsed: String,
    val message: String,
    val discoveredModels: List<String> = emptyList(),
    val resolvedBaseUrl: String? = null
)

class AllRateLimitedException(message: String) : Exception(message)

class GeminiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(28, TimeUnit.SECONDS)
        .build()
) {
    private val cooldownUntilMap = ConcurrentHashMap<String, Long>()
    private val invalidKeyIds = ConcurrentHashMap.newKeySet<String>()
    private val preferredEndpointByKeyHash = ConcurrentHashMap<String, GeminiEndpoint>()

    @Volatile
    var lastActiveKeyId: String? = null
        private set

    fun markKeyActive(keyId: String?) {
        if (!keyId.isNullOrBlank()) {
            cooldownUntilMap.remove(keyId)
            invalidKeyIds.remove(keyId)
            lastActiveKeyId = keyId
        }
    }

    fun getCooldownSnapshot(): Map<String, Long> {
        val now = System.currentTimeMillis()
        cooldownUntilMap.entries.removeIf { it.value <= now }
        return cooldownUntilMap.toMap()
    }

    fun getInvalidSnapshot(): Set<String> = invalidKeyIds.toSet()

    fun clearHealthState() {
        cooldownUntilMap.clear()
        invalidKeyIds.clear()
        preferredEndpointByKeyHash.clear()
        lastActiveKeyId = null
    }

    fun clearHealthForKey(id: String) {
        cooldownUntilMap.remove(id)
        invalidKeyIds.remove(id)
    }

    suspend fun discoverModels(apiKey: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val safeKey = apiKey.trim()
            if (safeKey.isEmpty()) error("API key is empty.")
            val encodedKey = URLEncoder.encode(safeKey, Charsets.UTF_8.name())
            val url = "https://generativelanguage.googleapis.com/v1beta/models?key=$encodedKey"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val detail = parseGoogleError(body, resp.code)
                    Log.w(TAG, "GET /v1beta/models?key=*** -> HTTP ${resp.code}: $detail")
                    error(detail)
                }
                val json = JSONObject(body)
                val modelsArr = json.optJSONArray("models") ?: JSONArray()
                val found = mutableListOf<String>()
                for (i in 0 until modelsArr.length()) {
                    val m = modelsArr.optJSONObject(i) ?: continue
                    val methods = m.optJSONArray("supportedGenerationMethods")
                    var supportsGenerate = false
                    if (methods != null) {
                        for (j in 0 until methods.length()) {
                            if (methods.optString(j) == "generateContent") {
                                supportsGenerate = true
                                break
                            }
                        }
                    }
                    if (!supportsGenerate) continue
                    val clean = normalizeModelId(m.optString("name"))
                    if (clean.isBlank()) continue
                    if (isExcludedNonChatModel(clean)) continue
                    found.add(clean)
                }
                if (found.isEmpty()) error("No conversational Gemini models returned.")
                rankGeminiModels(found.distinct())
            }
        }
    }

    suspend fun generateMultiKey(
        keys: List<StoredGeminiKey>,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        smartFallback429: Boolean = true,
        cachedModels: List<String> = emptyList(),
        onModelAutoHealed: ((String) -> Unit)? = null
    ): Result<AiGenerationResult> = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext Result.failure(IllegalStateException("No Gemini API key configured."))
        var currentModel = normalizeModelId(model)
        var autoHealedTo: String? = null
        val now = System.currentTimeMillis()

        val healthy = keys.filter { it.id !in invalidKeyIds && (cooldownUntilMap[it.id] ?: 0L) <= now }
        val cooling = keys.filter { it.id !in invalidKeyIds && (cooldownUntilMap[it.id] ?: 0L) > now }
            .sortedBy { cooldownUntilMap[it.id] ?: 0L }
        val orderedKeys = if (healthy.isNotEmpty()) healthy else cooling.ifEmpty { keys }

        var sawRateLimit = false
        var lastErr: Throwable? = null

        for (slot in orderedKeys) {
            var attempt = runAcrossEndpoints(slot.apiKey, currentModel, systemPrompt, history, userMessage, temperature)

            // Auto-heal on 404 across endpoints: probe up to 3 top discovered chat models
            val ex404 = attempt.exceptionOrNull()
            if (attempt.isFailure && ex404 is GeminiHttpException && ex404.code == 404) {
                val discovered = discoverModels(slot.apiKey).getOrNull().orEmpty()
                val candidates = buildFallbackProbeList(currentModel, discovered, cachedModels)
                for (probeModel in candidates) {
                    val probeAttempt = runAcrossEndpoints(slot.apiKey, probeModel, systemPrompt, history, userMessage, temperature)
                    if (probeAttempt.isSuccess) {
                        currentModel = probeModel
                        autoHealedTo = probeModel
                        onModelAutoHealed?.invoke(probeModel)
                        attempt = probeAttempt
                        break
                    } else {
                        lastErr = probeAttempt.exceptionOrNull()
                        val pe = probeAttempt.exceptionOrNull()
                        if (pe is GeminiHttpException && pe.code != 404) {
                            attempt = probeAttempt
                            break
                        }
                    }
                }
            }

            if (attempt.isSuccess) {
                markKeyActive(slot.id)
                return@withContext Result.success(
                    AiGenerationResult(
                        rawText = attempt.getOrThrow(),
                        modelUsed = currentModel,
                        providerLabel = "Gemini",
                        activeKeyId = slot.id,
                        usedFallback = autoHealedTo != null,
                        autoHealedModel = autoHealedTo
                    )
                )
            }

            val err = attempt.exceptionOrNull()
            lastErr = err
            if (err is GeminiHttpException) {
                when (err.code) {
                    429 -> {
                        sawRateLimit = true
                        cooldownUntilMap[slot.id] = System.currentTimeMillis() + COOLDOWN_MS
                    }
                    400, 401, 403 -> {
                        if (err.isKeyAuthError) invalidKeyIds.add(slot.id)
                    }
                }
            }
        }

        // Phase 2: if all keys hit 429, try Flash-Lite fallback model
        if (sawRateLimit && smartFallback429) {
            val liteModel = (cachedModels + DEFAULT_LITE_CANDIDATES)
                .map { normalizeModelId(it) }
                .firstOrNull { !isExcludedNonChatModel(it) && it.contains("flash-lite", ignoreCase = true) && it != currentModel }
                ?: "gemini-2.5-flash-lite"

            for (slot in keys.filter { it.id !in invalidKeyIds }) {
                val res = runAcrossEndpoints(slot.apiKey, liteModel, systemPrompt, history, userMessage, temperature)
                if (res.isSuccess) {
                    markKeyActive(slot.id)
                    return@withContext Result.success(
                        AiGenerationResult(
                            rawText = res.getOrThrow(),
                            modelUsed = liteModel,
                            providerLabel = "Gemini",
                            activeKeyId = slot.id,
                            usedFallback = true,
                            autoHealedModel = autoHealedTo
                        )
                    )
                }
                val err = res.exceptionOrNull()
                if (err is GeminiHttpException && err.code == 429) {
                    cooldownUntilMap[slot.id] = System.currentTimeMillis() + COOLDOWN_MS
                }
                lastErr = err
            }
            return@withContext Result.failure(AllRateLimitedException("All Gemini keys reached quota limit (HTTP 429)."))
        }

        Result.failure(lastErr ?: IllegalStateException("Gemini request failed."))
    }

    suspend fun testConnection(apiKey: String, model: String, keyId: String? = null): ConnectionTestResult = withContext(Dispatchers.IO) {
        val safeKey = apiKey.trim()
        var safeModel = normalizeModelId(model)
        if (safeKey.isEmpty()) {
            return@withContext ConnectionTestResult(false, 0L, safeModel, "API key is empty.")
        }
        val t0 = System.currentTimeMillis()
        val discovered = discoverModels(safeKey).getOrNull().orEmpty()
        var attempt = runAcrossEndpoints(
            apiKey = safeKey,
            model = safeModel,
            systemPrompt = "Reply with OK.",
            history = emptyList(),
            userMessage = "OK",
            temperature = 0.0,
            useJsonMime = false,
            maxTokens = 8
        )
        var autoHealed = false
        if (attempt.isFailure && attempt.exceptionOrNull() is GeminiHttpException && (attempt.exceptionOrNull() as GeminiHttpException).code == 404) {
            val candidates = buildFallbackProbeList(safeModel, discovered, emptyList())
            for (probe in candidates) {
                val pRes = runAcrossEndpoints(safeKey, probe, "Reply with OK.", emptyList(), "OK", 0.0, useJsonMime = false, maxTokens = 8)
                if (pRes.isSuccess) {
                    safeModel = probe
                    attempt = pRes
                    autoHealed = true
                    break
                } else {
                    attempt = pRes
                    val pe = pRes.exceptionOrNull()
                    if (pe is GeminiHttpException && pe.code != 404) break
                }
            }
        }
        val ms = System.currentTimeMillis() - t0
        if (attempt.isSuccess) {
            markKeyActive(keyId)
            val epLabel = preferredEndpointByKeyHash[hashKey(safeKey)]?.label?.let { " via $it" }.orEmpty()
            val countNote = if (discovered.isNotEmpty()) " • ${discovered.size} live models" else ""
            val prefix = if (autoHealed) "Auto-switched to $safeModel" else "Connected to $safeModel"
            ConnectionTestResult(true, ms, safeModel, "$prefix (${ms}ms$countNote$epLabel)", discovered)
        } else {
            val ex = attempt.exceptionOrNull()
            if (ex is GeminiHttpException && ex.isKeyAuthError && !keyId.isNullOrBlank()) {
                invalidKeyIds.add(keyId)
            }
            val msg = ex?.message ?: "Connection failed."
            ConnectionTestResult(false, ms, safeModel, msg, discovered)
        }
    }

    private fun runAcrossEndpoints(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        useJsonMime: Boolean = true,
        maxTokens: Int = 520
    ): Result<String> {
        val cleanModel = normalizeModelId(model)
        val keyHash = hashKey(apiKey)
        val preferred = preferredEndpointByKeyHash[keyHash]
        val order = buildList {
            if (preferred != null) add(preferred)
            GeminiEndpoint.entries.forEach { if (it !in this) add(it) }
        }

        var lastRes: Result<String> = Result.failure(IllegalStateException("No endpoint attempted."))
        for (endpoint in order) {
            val res = runSingleWith400Fallback(
                endpoint = endpoint,
                apiKey = apiKey,
                cleanModel = cleanModel,
                systemPrompt = systemPrompt,
                history = history,
                userMessage = userMessage,
                temperature = temperature,
                useJsonMime = useJsonMime,
                maxTokens = maxTokens
            )
            if (res.isSuccess) {
                preferredEndpointByKeyHash[keyHash] = endpoint
                return res
            }
            lastRes = res
            val ex = res.exceptionOrNull()
            // Only fall through to alternate endpoint on HTTP 404 (or endpoint-specific 400 non-auth rejection)
            if (ex is GeminiHttpException) {
                if (ex.isKeyAuthError || ex.code == 429) return res
                if (ex.code != 404) return res
            } else {
                return res
            }
        }
        return lastRes
    }

    private fun runSingleWith400Fallback(
        endpoint: GeminiEndpoint,
        apiKey: String,
        cleanModel: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        useJsonMime: Boolean,
        maxTokens: Int
    ): Result<String> {
        val first = runHttp(endpoint, apiKey, cleanModel, systemPrompt, history, userMessage, temperature, useJsonMime, true, maxTokens)
        val ex1 = first.exceptionOrNull()
        if (first.isFailure && ex1 is GeminiHttpException && ex1.code == 400 && !ex1.isKeyAuthError) {
            // Retry 1: drop responseMimeType JSON
            val second = if (useJsonMime) {
                runHttp(endpoint, apiKey, cleanModel, systemPrompt, history, userMessage, temperature, false, true, maxTokens)
            } else first
            val ex2 = second.exceptionOrNull()
            if (second.isSuccess || (ex2 is GeminiHttpException && (ex2.code != 400 || ex2.isKeyAuthError))) {
                return second
            }
            // Retry 2: fold system_instruction into first user turn
            return runHttp(endpoint, apiKey, cleanModel, systemPrompt, history, userMessage, temperature, false, false, maxTokens)
        }
        return first
    }

    private fun runHttp(
        endpoint: GeminiEndpoint,
        apiKey: String,
        cleanModel: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        useJsonMime: Boolean,
        useSystemInstruction: Boolean,
        maxTokens: Int
    ): Result<String> = runCatching {
        val encodedKey = URLEncoder.encode(apiKey.trim(), Charsets.UTF_8.name())
        val url = endpoint.buildUrl(cleanModel, encodedKey)
        val redacted = endpoint.redactedPath(cleanModel)

        val contents = JSONArray()
        val trimmedHistory = history.takeLast(14)
        trimmedHistory.forEachIndexed { idx, msg ->
            val textVal = if (!useSystemInstruction && idx == 0 && msg.fromUser) {
                "Instructions:\n$systemPrompt\n\nUser:\n${msg.text}"
            } else msg.text
            contents.put(
                JSONObject().apply {
                    put("role", if (msg.fromUser) "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", textVal)))
                }
            )
        }
        val finalUserText = if (!useSystemInstruction && trimmedHistory.isEmpty()) {
            "Instructions:\n$systemPrompt\n\nUser:\n$userMessage"
        } else userMessage
        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", finalUserText)))
            }
        )

        val genCfg = JSONObject().apply {
            put("temperature", temperature)
            put("maxOutputTokens", maxTokens)
            if (useJsonMime) put("responseMimeType", "application/json")
        }

        val payload = JSONObject().apply {
            if (useSystemInstruction && systemPrompt.isNotBlank()) {
                put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            }
            put("contents", contents)
            put("generationConfig", genCfg)
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val parsedDetail = parseGoogleError(body, response.code)
                val isAuth = response.code in listOf(401, 403) ||
                    body.contains("API_KEY_INVALID", ignoreCase = true) ||
                    body.contains("api key not valid", ignoreCase = true)
                Log.w(TAG, "POST $redacted -> HTTP ${response.code}: $parsedDetail")
                throw GeminiHttpException(response.code, parsedDetail, isAuth)
            }
            val json = JSONObject(body)
            val text = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                ?.trim()
            if (text.isNullOrBlank()) error("Empty response from Gemini.")
            text
        }
    }

    private fun buildFallbackProbeList(
        failedModel: String,
        discovered: List<String>,
        cached: List<String>
    ): List<String> {
        val ordered = (listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-flash-lite-latest") + discovered + cached)
            .map { normalizeModelId(it) }
            .filter { it.isNotBlank() && it != failedModel && !isExcludedNonChatModel(it) }
            .distinct()
        return ordered.take(3)
    }

    private fun parseGoogleError(rawBody: String, statusCode: Int): String {
        val parsed = runCatching {
            val err = JSONObject(rawBody).optJSONObject("error") ?: return@runCatching null
            val status = err.optString("status").trim()
            val msg = err.optString("message").trim()
            when {
                status.isNotEmpty() && msg.isNotEmpty() -> "HTTP $statusCode ($status): ${msg.take(160)}"
                msg.isNotEmpty() -> "HTTP $statusCode: ${msg.take(160)}"
                status.isNotEmpty() -> "HTTP $statusCode ($status)"
                else -> null
            }
        }.getOrNull()
        return parsed ?: when (statusCode) {
            400, 401, 403 -> "Invalid API key or access denied (HTTP $statusCode)."
            404 -> "Model or endpoint not found (HTTP 404)."
            429 -> "Rate limit reached (HTTP 429)."
            else -> "Request failed (HTTP $statusCode)."
        }
    }

    private fun hashKey(key: String): String = runCatching {
        val bytes = MessageDigest.getInstance("SHA-256").digest(key.trim().toByteArray(Charsets.UTF_8))
        bytes.joinToString("") { "%02x".format(it) }.take(16)
    }.getOrDefault(key.hashCode().toString())

    private class GeminiHttpException(val code: Int, message: String, val isKeyAuthError: Boolean) : Exception(message)

    companion object {
        private const val TAG = "RUAK-Gemini"
        const val COOLDOWN_MS = 60_000L
        private val DEFAULT_LITE_CANDIDATES = listOf("gemini-2.5-flash-lite", "gemini-flash-lite-latest", "gemini-2.0-flash-lite")

        private val EXCLUDED_KEYWORDS = listOf(
            "-image", "imagen", "embedding", "veo", "lyria", "aqa", "tts", "robotics", "computer-use", "bison", "audio"
        )

        fun isExcludedNonChatModel(id: String): Boolean {
            val l = id.lowercase()
            return EXCLUDED_KEYWORDS.any { l.contains(it) }
        }

        fun normalizeModelId(raw: String?): String =
            raw.orEmpty()
                .trim()
                .replace(Regex("^(publishers/google/models/)+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("^(models/)+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("^(publishers/google/models/)+", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { "gemini-2.5-flash" }

        fun rankGeminiModels(models: List<String>): List<String> {
            fun score(id: String): Int {
                val l = id.lowercase()
                return when {
                    l == "gemini-2.5-flash" -> 0
                    l == "gemini-2.5-flash-lite" -> 1
                    l == "gemini-flash-lite-latest" -> 2
                    l == "gemini-2.0-flash" -> 3
                    l == "gemini-2.0-flash-lite" -> 4
                    l.startsWith("gemini-2.5-flash") -> 5
                    l.startsWith("gemini-2.0-flash") -> 6
                    l.startsWith("gemini-1.5-flash") -> 7
                    l.contains("flash-lite") -> 8
                    l.contains("flash") -> 9
                    l.contains("pro") -> 12
                    else -> 20
                }
            }
            return models.filterNot { isExcludedNonChatModel(it) }.sortedWith(compareBy({ score(it) }, { it }))
        }
    }
}
