package com.aftabkhan.akcompanion.core.ai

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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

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
    val discoveredModels: List<String> = emptyList()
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
    @Volatile
    var lastActiveKeyId: String? = null
        private set

    fun getCooldownSnapshot(): Map<String, Long> {
        val now = System.currentTimeMillis()
        cooldownUntilMap.entries.removeIf { it.value <= now }
        return cooldownUntilMap.toMap()
    }

    fun getInvalidSnapshot(): Set<String> = invalidKeyIds.toSet()

    fun clearHealthState() {
        cooldownUntilMap.clear()
        invalidKeyIds.clear()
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
                    error("Model discovery failed (HTTP ${resp.code}).")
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
                    if (clean.contains("embedding") || clean.contains("imagen") || clean.contains("tts") || clean.contains("audio")) continue
                    found.add(clean)
                }
                if (found.isEmpty()) error("No chat-capable Gemini models returned.")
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
        var didAutoHeal = false
        val now = System.currentTimeMillis()

        // Order: healthy non-cooldown keys first, then expired-cooldown, then invalid last
        val healthy = keys.filter { it.id !in invalidKeyIds && (cooldownUntilMap[it.id] ?: 0L) <= now }
        val cooling = keys.filter { it.id !in invalidKeyIds && (cooldownUntilMap[it.id] ?: 0L) > now }
            .sortedBy { cooldownUntilMap[it.id] ?: 0L }
        val orderedKeys = if (healthy.isNotEmpty()) healthy else cooling.ifEmpty { keys }

        var sawRateLimit = false
        var lastErr: Throwable? = null

        // Phase 1: rotate across healthy keys on primary model (<50ms failover on 429)
        for (slot in orderedKeys) {
            var attempt = runSingle(slot.apiKey, currentModel, systemPrompt, history, userMessage, temperature, useJsonMime = true)

            // Auto-heal once on HTTP 404 (model not found)
            val ex404 = attempt.exceptionOrNull()
            if (attempt.isFailure && ex404 is GeminiHttpException && ex404.code == 404 && !didAutoHeal) {
                didAutoHeal = true
                val discovered = discoverModels(slot.apiKey).getOrNull().orEmpty()
                val replacement = discovered.firstOrNull { it != currentModel }
                    ?: cachedModels.firstOrNull { it != currentModel }
                if (!replacement.isNullOrBlank()) {
                    currentModel = replacement
                    autoHealedTo = replacement
                    onModelAutoHealed?.invoke(replacement)
                    attempt = runSingle(slot.apiKey, currentModel, systemPrompt, history, userMessage, temperature, useJsonMime = true)
                }
            }

            if (attempt.isSuccess) {
                cooldownUntilMap.remove(slot.id)
                invalidKeyIds.remove(slot.id)
                lastActiveKeyId = slot.id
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
                .firstOrNull { it.contains("flash-lite", ignoreCase = true) && it != currentModel }
                ?: "gemini-2.5-flash-lite"

            for (slot in keys.filter { it.id !in invalidKeyIds }) {
                val res = runSingle(slot.apiKey, liteModel, systemPrompt, history, userMessage, temperature, useJsonMime = true)
                if (res.isSuccess) {
                    lastActiveKeyId = slot.id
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

    suspend fun testConnection(apiKey: String, model: String): ConnectionTestResult = withContext(Dispatchers.IO) {
        val safeKey = apiKey.trim()
        var safeModel = normalizeModelId(model)
        if (safeKey.isEmpty()) {
            return@withContext ConnectionTestResult(false, 0L, safeModel, "API key is empty.")
        }
        val t0 = System.currentTimeMillis()
        val discovered = discoverModels(safeKey).getOrNull().orEmpty()
        var attempt = runSingle(
            apiKey = safeKey,
            model = safeModel,
            systemPrompt = "Reply with OK.",
            history = emptyList(),
            userMessage = "OK",
            temperature = 0.0,
            useJsonMime = false,
            maxTokens = 8
        )
        if (attempt.isFailure && attempt.exceptionOrNull() is GeminiHttpException && (attempt.exceptionOrNull() as GeminiHttpException).code == 404) {
            val replacement = discovered.firstOrNull { it != safeModel }
            if (!replacement.isNullOrBlank()) {
                safeModel = replacement
                attempt = runSingle(safeKey, safeModel, "Reply with OK.", emptyList(), "OK", 0.0, useJsonMime = false, maxTokens = 8)
            }
        }
        val ms = System.currentTimeMillis() - t0
        if (attempt.isSuccess) {
            val countNote = if (discovered.isNotEmpty()) " • ${discovered.size} live models" else ""
            ConnectionTestResult(true, ms, safeModel, "Connected to $safeModel (${ms}ms$countNote)", discovered)
        } else {
            val ex = attempt.exceptionOrNull()
            val msg = when {
                ex is GeminiHttpException && ex.code in listOf(400, 401, 403) -> "Invalid API key or access denied (HTTP ${ex.code})."
                ex is GeminiHttpException && ex.code == 404 -> "Model not found: $safeModel (HTTP 404)."
                ex is GeminiHttpException && ex.code == 429 -> "Rate limit reached (HTTP 429)."
                else -> ex?.message ?: "Connection failed."
            }
            ConnectionTestResult(false, ms, safeModel, msg, discovered)
        }
    }

    private fun runSingle(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        useJsonMime: Boolean,
        maxTokens: Int = 520
    ): Result<String> {
        val first = runHttp(apiKey, model, systemPrompt, history, userMessage, temperature, useJsonMime, maxTokens)
        val ex = first.exceptionOrNull()
        // If model rejects responseMimeType JSON with HTTP 400, retry cleanly without it
        if (first.isFailure && useJsonMime && ex is GeminiHttpException && ex.code == 400 && !ex.isKeyAuthError) {
            return runHttp(apiKey, model, systemPrompt, history, userMessage, temperature, false, maxTokens)
        }
        return first
    }

    private fun runHttp(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        useJsonMime: Boolean,
        maxTokens: Int
    ): Result<String> = runCatching {
        val cleanModel = normalizeModelId(model)
        val encodedModel = URLEncoder.encode(cleanModel, Charsets.UTF_8.name())
        val encodedKey = URLEncoder.encode(apiKey.trim(), Charsets.UTF_8.name())
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent?key=$encodedKey"

        val contents = JSONArray()
        history.takeLast(14).forEach { msg ->
            contents.put(
                JSONObject().apply {
                    put("role", if (msg.fromUser) "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                }
            )
        }
        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
            }
        )

        val genCfg = JSONObject().apply {
            put("temperature", temperature)
            put("maxOutputTokens", maxTokens)
            if (useJsonMime) put("responseMimeType", "application/json")
        }

        val payload = JSONObject().apply {
            put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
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
                val isAuth = response.code in listOf(401, 403) ||
                    body.contains("API_KEY_INVALID", ignoreCase = true) ||
                    body.contains("api key not valid", ignoreCase = true)
                throw GeminiHttpException(response.code, "HTTP ${response.code}: ${body.take(140)}", isAuth)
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

    private class GeminiHttpException(val code: Int, message: String, val isKeyAuthError: Boolean) : Exception(message)

    companion object {
        const val COOLDOWN_MS = 60_000L
        private val DEFAULT_LITE_CANDIDATES = listOf("gemini-2.5-flash-lite", "gemini-2.0-flash-lite")

        fun normalizeModelId(raw: String?): String =
            raw.orEmpty().trim().replace(Regex("^(models/)+"), "").trim().ifBlank { "gemini-2.5-flash" }

        fun rankGeminiModels(models: List<String>): List<String> {
            fun score(id: String): Int {
                val l = id.lowercase()
                return when {
                    l == "gemini-2.5-flash" -> 0
                    l == "gemini-2.5-flash-lite" -> 1
                    l == "gemini-2.0-flash" -> 2
                    l == "gemini-2.0-flash-lite" -> 3
                    l.startsWith("gemini-2.5-flash") -> 4
                    l.startsWith("gemini-2.0-flash") -> 5
                    l.startsWith("gemini-1.5-flash") -> 6
                    l.contains("flash-lite") -> 7
                    l.contains("flash") -> 8
                    l.contains("pro") -> 12
                    else -> 20
                }
            }
            return models.sortedWith(compareBy({ score(it) }, { it }))
        }
    }
}
