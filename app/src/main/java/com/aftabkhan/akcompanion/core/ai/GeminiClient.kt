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

data class GeminiDiscoveryResult(
    val chatModels: List<String>,
    val ttsModels: List<String>
)

data class StudioAudioResult(
    val base64Pcm: String,
    val mimeType: String,
    val modelUsed: String,
    val voiceName: String,
    val keyId: String? = null
)

data class ConnectionTestResult(
    val ok: Boolean,
    val latencyMs: Long,
    val modelUsed: String,
    val message: String,
    val discoveredModels: List<String> = emptyList(),
    val discoveredTtsModels: List<String> = emptyList(),
    val resolvedBaseUrl: String? = null
)

class AllRateLimitedException(message: String) : Exception(message)

/**
 * Strictly uses Google AI Studio v1beta endpoint (generativelanguage.googleapis.com) ONLY.
 * NEVER routes to aiplatform.googleapis.com (prevents HTTP 403 Agent Platform API errors).
 * Shares a 10-key rotation pool across both Chat and Gemini Studio Voice TTS.
 * Marks a key INVALID strictly on genuine HTTP 401 / API_KEY_INVALID (never on 404/429/503).
 */
class GeminiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(32, TimeUnit.SECONDS)
        .build()
) {
    private val cooldownUntilMap = ConcurrentHashMap<String, Long>()
    private val invalidKeyIds = ConcurrentHashMap.newKeySet<String>()
    private val deadModelIds = ConcurrentHashMap.newKeySet<String>()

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

    fun getDeadModelsSnapshot(): Set<String> = deadModelIds.toSet()

    fun clearHealthState() {
        cooldownUntilMap.clear()
        invalidKeyIds.clear()
        deadModelIds.clear()
        lastActiveKeyId = null
    }

    fun clearHealthForKey(id: String) {
        cooldownUntilMap.remove(id)
        invalidKeyIds.remove(id)
    }

    suspend fun discoverModelsWithTts(apiKey: String): Result<GeminiDiscoveryResult> = withContext(Dispatchers.IO) {
        runCatching {
            val safeKey = apiKey.trim()
            if (safeKey.isEmpty()) error("API key is empty.")
            val url = "$BASE_V1BETA/models"
            val req = Request.Builder()
                .url(url)
                .header("x-goog-api-key", safeKey)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val detail = parseGoogleError(body, resp.code)
                    Log.w(TAG, "GET /v1beta/models -> $detail")
                    error(detail)
                }
                val json = JSONObject(body)
                val modelsArr = json.optJSONArray("models") ?: JSONArray()
                val chatFound = mutableListOf<String>()
                val ttsFound = mutableListOf<String>()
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
                    if (clean.lowercase().contains("-tts")) {
                        ttsFound.add(clean)
                        continue
                    }
                    if (isExcludedOrDeadChatModel(clean) || clean in deadModelIds) continue
                    chatFound.add(clean)
                }
                if (chatFound.isEmpty()) error("No active chat Gemini models returned.")
                GeminiDiscoveryResult(
                    chatModels = rankGeminiModels(chatFound.distinct()),
                    ttsModels = rankTtsModels(ttsFound.distinct())
                )
            }
        }
    }

    suspend fun discoverModels(apiKey: String): Result<List<String>> =
        discoverModelsWithTts(apiKey).map { it.chatModels }

    suspend fun generateMultiKey(
        keys: List<StoredGeminiKey>,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        smartFallback429: Boolean = true,
        cachedModels: List<String> = emptyList(),
        onModelAutoHealed: ((String) -> Unit)? = null,
        onModelPruned: ((String) -> Unit)? = null
    ): Result<AiGenerationResult> = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext Result.failure(IllegalStateException("No Gemini API key configured."))

        val primary = normalizeModelId(model).let { if (isExcludedOrDeadChatModel(it)) DEFAULT_CHAT_MODEL else it }
        val modelChain = buildChatFallbackChain(primary, cachedModels, deadModelIds)
        val now = System.currentTimeMillis()
        var sawRateLimit = false
        var lastErr: Throwable? = null
        var autoHealedTo: String? = null

        for (candidateModel in modelChain) {
            if (candidateModel in deadModelIds) continue

            val healthy = keys.filter { it.id !in invalidKeyIds && (cooldownUntilMap[it.id] ?: 0L) <= now }
            val cooling = keys.filter { it.id !in invalidKeyIds && (cooldownUntilMap[it.id] ?: 0L) > now }
                .sortedBy { cooldownUntilMap[it.id] ?: 0L }
            val orderedKeys = if (healthy.isNotEmpty()) healthy else cooling.ifEmpty { keys.filter { it.id !in invalidKeyIds } }
            if (orderedKeys.isEmpty()) break

            var model404Count = 0
            var model503 = false

            for (slot in orderedKeys) {
                val res = runSingleWith400Fallback(slot.apiKey, candidateModel, systemPrompt, history, userMessage, temperature, useJsonMime = true)
                if (res.isSuccess) {
                    markKeyActive(slot.id)
                    if (candidateModel != primary) {
                        autoHealedTo = candidateModel
                        onModelAutoHealed?.invoke(candidateModel)
                    }
                    return@withContext Result.success(
                        AiGenerationResult(
                            rawText = res.getOrThrow(),
                            modelUsed = candidateModel,
                            providerLabel = "Gemini",
                            activeKeyId = slot.id,
                            usedFallback = candidateModel != primary,
                            autoHealedModel = autoHealedTo
                        )
                    )
                }

                val err = res.exceptionOrNull()
                lastErr = err
                if (err is GeminiHttpException) {
                    when {
                        err.isGenuineInvalidKey -> invalidKeyIds.add(slot.id)
                        err.code == 429 -> {
                            sawRateLimit = true
                            cooldownUntilMap[slot.id] = System.currentTimeMillis() + COOLDOWN_MS
                            // immediately rotate to next key (<50ms failover)
                        }
                        err.code == 404 -> {
                            // NEVER mark key invalid on 404 — prune dead model and advance model chain
                            model404Count++
                            deadModelIds.add(candidateModel)
                            onModelPruned?.invoke(candidateModel)
                            break
                        }
                        err.code == 503 -> {
                            // NEVER mark key invalid on 503 — retry same turn on next healthy model
                            model503 = true
                            break
                        }
                    }
                }
            }

            if (model404Count > 0 || model503) continue
            if (!smartFallback429 && sawRateLimit) break
        }

        if (sawRateLimit) {
            return@withContext Result.failure(AllRateLimitedException("All Gemini keys reached quota limit (HTTP 429)."))
        }
        Result.failure(lastErr ?: IllegalStateException("Gemini request failed."))
    }

    suspend fun synthesizeSpeech(
        keys: List<StoredGeminiKey>,
        ttsModel: String,
        cachedTtsModels: List<String>,
        textToSpeak: String,
        voiceName: String
    ): Result<StudioAudioResult> = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext Result.failure(IllegalStateException("No Gemini key configured for Studio Voice."))
        val cleanText = AiResponseParser.stripForSpeech(textToSpeak)
        if (cleanText.isBlank()) return@withContext Result.failure(IllegalArgumentException("Empty speech text."))

        val modelChain = (listOf(ttsModel) + cachedTtsModels + DEFAULT_TTS_CANDIDATES)
            .map { normalizeModelId(it) }
            .filter { it.isNotBlank() && it !in deadModelIds }
            .distinct()

        val deliveryPrompt = buildString {
            append("Speak the following line naturally like a close, warm, relaxed Indian friend talking in everyday Hindi-Hinglish. ")
            append("Use smooth cadence, subtle natural breathing pauses, zero robotic or newsreader tone. ")
            append("Read ONLY the line below verbatim:\n")
            append(cleanText)
        }

        val now = System.currentTimeMillis()
        var lastErr: Throwable? = null

        for (candidateModel in modelChain) {
            val healthy = keys.filter { it.id !in invalidKeyIds && (cooldownUntilMap[it.id] ?: 0L) <= now }
            val orderedKeys = healthy.ifEmpty { keys.filter { it.id !in invalidKeyIds } }
            if (orderedKeys.isEmpty()) break

            for (slot in orderedKeys) {
                val res = runTtsHttp(slot.apiKey, candidateModel, deliveryPrompt, voiceName)
                if (res.isSuccess) {
                    val (b64, mime) = res.getOrThrow()
                    markKeyActive(slot.id)
                    return@withContext Result.success(
                        StudioAudioResult(
                            base64Pcm = b64,
                            mimeType = mime,
                            modelUsed = candidateModel,
                            voiceName = voiceName,
                            keyId = slot.id
                        )
                    )
                }
                val err = res.exceptionOrNull()
                lastErr = err
                if (err is GeminiHttpException) {
                    when {
                        err.isGenuineInvalidKey -> invalidKeyIds.add(slot.id)
                        err.code == 429 -> cooldownUntilMap[slot.id] = System.currentTimeMillis() + COOLDOWN_MS
                        err.code == 404 -> {
                            deadModelIds.add(candidateModel)
                            break
                        }
                        err.code == 503 -> break
                    }
                }
            }
        }
        Result.failure(lastErr ?: IllegalStateException("Gemini Studio Voice unavailable."))
    }

    suspend fun testConnection(apiKey: String, model: String, keyId: String? = null): ConnectionTestResult = withContext(Dispatchers.IO) {
        val safeKey = apiKey.trim()
        if (safeKey.isEmpty()) {
            return@withContext ConnectionTestResult(false, 0L, model, "API key is empty.")
        }
        val t0 = System.currentTimeMillis()
        val discRes = discoverModelsWithTts(safeKey).getOrNull()
        val discChat = discRes?.chatModels.orEmpty()
        val discTts = discRes?.ttsModels.orEmpty()

        val initial = normalizeModelId(model).let { if (isExcludedOrDeadChatModel(it)) DEFAULT_CHAT_MODEL else it }
        val chain = buildChatFallbackChain(initial, discChat, deadModelIds)
        var lastErr: Throwable? = null

        for (probe in chain) {
            val attempt = runSingleWith400Fallback(
                apiKey = safeKey,
                cleanModel = probe,
                systemPrompt = "Reply OK.",
                history = emptyList(),
                userMessage = "OK",
                temperature = 0.0,
                useJsonMime = false,
                maxTokens = 8
            )
            if (attempt.isSuccess) {
                markKeyActive(keyId)
                val ms = System.currentTimeMillis() - t0
                val countNote = if (discChat.isNotEmpty()) " • ${discChat.size} chat models" else ""
                val ttsNote = if (discTts.isNotEmpty()) " • ${discTts.size} voice model" else ""
                val prefix = if (probe != initial) "Auto-switched to $probe" else "Connected to $probe"
                return@withContext ConnectionTestResult(
                    ok = true,
                    latencyMs = ms,
                    modelUsed = probe,
                    message = "$prefix (${ms}ms$countNote$ttsNote)",
                    discoveredModels = discChat,
                    discoveredTtsModels = discTts
                )
            }
            val ex = attempt.exceptionOrNull()
            lastErr = ex
            if (ex is GeminiHttpException) {
                if (ex.isGenuineInvalidKey) {
                    if (!keyId.isNullOrBlank()) invalidKeyIds.add(keyId)
                    break
                }
                if (ex.code == 404) {
                    deadModelIds.add(probe)
                    continue
                }
                if (ex.code == 503) continue
                break
            }
        }
        val ms = System.currentTimeMillis() - t0
        ConnectionTestResult(
            ok = false,
            latencyMs = ms,
            modelUsed = initial,
            message = lastErr?.message ?: "Connection failed.",
            discoveredModels = discChat,
            discoveredTtsModels = discTts
        )
    }

    private fun runSingleWith400Fallback(
        apiKey: String,
        cleanModel: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        useJsonMime: Boolean,
        maxTokens: Int = 520
    ): Result<String> {
        val first = runHttp(apiKey, cleanModel, systemPrompt, history, userMessage, temperature, useJsonMime, true, maxTokens)
        val ex1 = first.exceptionOrNull()
        if (first.isFailure && ex1 is GeminiHttpException && ex1.code == 400 && !ex1.isGenuineInvalidKey) {
            val second = if (useJsonMime) {
                runHttp(apiKey, cleanModel, systemPrompt, history, userMessage, temperature, false, true, maxTokens)
            } else first
            val ex2 = second.exceptionOrNull()
            if (second.isSuccess || (ex2 is GeminiHttpException && (ex2.code != 400 || ex2.isGenuineInvalidKey))) {
                return second
            }
            return runHttp(apiKey, cleanModel, systemPrompt, history, userMessage, temperature, false, false, maxTokens)
        }
        return first
    }

    private fun runHttp(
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
        val encodedModel = URLEncoder.encode(cleanModel, Charsets.UTF_8.name())
        val url = "$BASE_V1BETA/models/$encodedModel:generateContent"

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
            .header("x-goog-api-key", apiKey.trim())
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val parsedDetail = parseGoogleError(body, response.code)
                val genuineInvalid = isGenuineInvalidKey(response.code, body)
                Log.w(TAG, "POST /v1beta/models/$cleanModel:generateContent -> $parsedDetail")
                throw GeminiHttpException(response.code, parsedDetail, genuineInvalid)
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

    private fun runTtsHttp(
        apiKey: String,
        ttsModel: String,
        prompt: String,
        voiceName: String
    ): Result<Pair<String, String>> = runCatching {
        val cleanModel = normalizeModelId(ttsModel)
        val encodedModel = URLEncoder.encode(cleanModel, Charsets.UTF_8.name())
        val url = "$BASE_V1BETA/models/$encodedModel:generateContent"

        val payload = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            }))
            put("generationConfig", JSONObject().apply {
                put("responseModalities", JSONArray().put("AUDIO"))
                put("speechConfig", JSONObject().apply {
                    put("voiceConfig", JSONObject().apply {
                        put("prebuiltVoiceConfig", JSONObject().put("voiceName", voiceName))
                    })
                })
            })
        }

        val req = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey.trim())
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val parsedDetail = parseGoogleError(body, resp.code)
                val genuineInvalid = isGenuineInvalidKey(resp.code, body)
                Log.w(TAG, "POST TTS /v1beta/models/$cleanModel -> $parsedDetail")
                throw GeminiHttpException(resp.code, parsedDetail, genuineInvalid)
            }
            val inline = JSONObject(body)
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optJSONObject("inlineData")
            val b64 = inline?.optString("data").orEmpty()
            val mime = inline?.optString("mimeType").orEmpty().ifBlank { "audio/L16;codec=pcm;rate=24000" }
            if (b64.isBlank()) error("No audio payload returned.")
            b64 to mime
        }
    }

    private fun isGenuineInvalidKey(code: Int, body: String): Boolean {
        if (code == 404 || code == 429 || code == 503) return false
        return code == 401 ||
            body.contains("API_KEY_INVALID", ignoreCase = true) ||
            body.contains("api key not valid", ignoreCase = true)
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
            401 -> "Invalid API key (HTTP 401)."
            403 -> "Access denied (HTTP 403)."
            404 -> "Model not found (HTTP 404)."
            429 -> "Rate limit reached (HTTP 429)."
            503 -> "High demand / overloaded (HTTP 503)."
            else -> "Request failed (HTTP $statusCode)."
        }
    }

    private class GeminiHttpException(val code: Int, message: String, val isGenuineInvalidKey: Boolean) : Exception(message)

    companion object {
        private const val TAG = "RUAK-Gemini"
        private const val BASE_V1BETA = "https://generativelanguage.googleapis.com/v1beta"
        const val COOLDOWN_MS = 60_000L
        const val DEFAULT_CHAT_MODEL = "gemini-3.1-flash-lite"
        const val DEFAULT_TTS_MODEL = "gemini-2.5-flash-preview-tts"

        val FALLBACK_CHAIN = listOf(
            "gemini-3.1-flash-lite",
            "gemini-flash-lite-latest",
            "gemini-3.5-flash-lite",
            "gemini-3-flash-preview",
            "gemini-2.5-flash-lite"
        )

        val DEFAULT_TTS_CANDIDATES = listOf(
            "gemini-2.5-flash-preview-tts",
            "gemini-2.5-pro-preview-tts"
        )

        private val EXCLUDED_CHAT_KEYWORDS = listOf(
            "-image", "imagen", "embedding", "veo", "lyria", "tts", "native-audio", "audio",
            "aqa", "robotics", "computer-use", "bison", "learnlm", "vision", "nano", "gemma-2b", "deep-research"
        )

        private val DEAD_EXACT_MODELS = setOf(
            "gemini-2.5-flash",
            "gemini-2.5-flash-preview-04-17",
            "gemini-2.5-flash-preview-05-20"
        )

        fun isExcludedOrDeadChatModel(id: String): Boolean {
            val l = normalizeModelId(id).lowercase()
            if (l in DEAD_EXACT_MODELS) return true
            if (l.startsWith("gemini-2.0-") || l.startsWith("gemini-1.5-") || l.startsWith("gemini-1.0-")) return true
            return EXCLUDED_CHAT_KEYWORDS.any { l.contains(it) }
        }

        fun normalizeModelId(raw: String?): String =
            raw.orEmpty()
                .trim()
                .replace(Regex("^(publishers/google/models/)+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("^(models/)+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("^(publishers/google/models/)+", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { DEFAULT_CHAT_MODEL }

        fun rankGeminiModels(models: List<String>): List<String> {
            fun score(id: String): Int {
                val l = id.lowercase()
                val idx = FALLBACK_CHAIN.indexOf(l)
                if (idx >= 0) return idx
                return when {
                    l.contains("flash-lite") -> 8
                    l.contains("flash") -> 10
                    l.contains("pro") -> 14
                    else -> 20
                }
            }
            return models.filterNot { isExcludedOrDeadChatModel(it) }.sortedWith(compareBy({ score(it) }, { it }))
        }

        fun rankTtsModels(models: List<String>): List<String> =
            models.sortedWith(
                compareBy(
                    {
                        val l = it.lowercase()
                        when {
                            l == "gemini-2.5-flash-preview-tts" -> 0
                            l.contains("flash") -> 1
                            else -> 5
                        }
                    },
                    { it }
                )
            )

        fun buildChatFallbackChain(primary: String, discoveredOrCached: List<String>, pruned: Set<String>): List<String> {
            return (listOf(primary) + FALLBACK_CHAIN + discoveredOrCached)
                .map { normalizeModelId(it) }
                .filter { it.isNotBlank() && !isExcludedOrDeadChatModel(it) && it !in pruned }
                .distinct()
        }
    }
}
