package com.aftabkhan.akcompanion.core.ai

import android.util.Log
import com.aftabkhan.akcompanion.core.model.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ThirdPartyModelsResult(
    val models: List<String>,
    val resolvedBaseUrl: String
)

class ThirdPartyApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(32, TimeUnit.SECONDS)
        .build()
) {

    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<ThirdPartyModelsResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            val key = apiKey.trim()
            if (cleanBase.isEmpty()) error("Base URL is empty.")
            if (key.isEmpty()) error("API key is empty.")

            val attempt1 = executeModelsGet(cleanBase, key)
            if (attempt1.isSuccess) {
                return@runCatching ThirdPartyModelsResult(attempt1.getOrThrow(), cleanBase)
            }
            val ex = attempt1.exceptionOrNull()
            // Retry with /v1/models if 404 and URL does not already end with /v1
            if (ex is HttpCodeException && ex.code == 404 && !cleanBase.endsWith("/v1", ignoreCase = true)) {
                val withV1 = "$cleanBase/v1"
                val attempt2 = executeModelsGet(withV1, key)
                if (attempt2.isSuccess) {
                    return@runCatching ThirdPartyModelsResult(attempt2.getOrThrow(), withV1)
                }
                throw attempt2.exceptionOrNull() ?: ex
            }
            throw ex ?: IllegalStateException("Failed to fetch models.")
        }
    }

    private fun executeModelsGet(baseUrl: String, apiKey: String): Result<List<String>> = runCatching {
        val url = "$baseUrl/models"
        val req = buildBaseRequest(url, baseUrl, apiKey).get().build()
        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val detail = parseProviderError(body, resp.code)
                Log.w(TAG, "GET $url -> HTTP ${resp.code}: $detail")
                throw HttpCodeException(resp.code, detail)
            }
            val ids = parseModelsPayload(body)
            if (ids.isEmpty()) error("Provider returned zero chat models.")
            ids
        }
    }

    private fun parseModelsPayload(rawBody: String): List<String> {
        val trimmed = rawBody.trim()
        val arr: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            else -> {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("data") ?: obj.optJSONArray("models") ?: JSONArray()
            }
        }
        val ids = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val item = arr.opt(i)
            val id = when (item) {
                is JSONObject -> item.optString("id").ifBlank { item.optString("name") }
                is String -> item
                else -> ""
            }.trim()
            if (id.isNotEmpty() && !isExcludedNonChatModel(id)) ids.add(id)
        }
        return ids.distinct().sortedBy { it.lowercase() }
    }

    suspend fun testConnection(baseUrl: String, apiKey: String, model: String): ConnectionTestResult = withContext(Dispatchers.IO) {
        val cleanBase = normalizeBaseUrl(baseUrl)
        val key = apiKey.trim()
        val chosenModel = model.trim()
        if (cleanBase.isEmpty()) return@withContext ConnectionTestResult(false, 0L, chosenModel, "Base URL is empty.")
        if (key.isEmpty()) return@withContext ConnectionTestResult(false, 0L, chosenModel, "API key is empty.")

        val t0 = System.currentTimeMillis()
        val modelsRes = fetchModels(cleanBase, key)
        if (modelsRes.isSuccess) {
            val data = modelsRes.getOrThrow()
            val ms = System.currentTimeMillis() - t0
            val activeModel = chosenModel.ifBlank { data.models.firstOrNull().orEmpty() }
            val v1Note = if (data.resolvedBaseUrl != cleanBase) " • updated URL to ${data.resolvedBaseUrl}" else ""
            return@withContext ConnectionTestResult(
                ok = true,
                latencyMs = ms,
                modelUsed = activeModel,
                message = "Connected • ${data.models.size} live models (${ms}ms)$v1Note",
                discoveredModels = data.models,
                resolvedBaseUrl = data.resolvedBaseUrl
            )
        }

        // If /models isn't supported, fall back to minimal /chat/completions ping when model is supplied
        if (chosenModel.isNotBlank()) {
            val ping = runChatHttp(cleanBase, key, chosenModel, "Reply OK", emptyList(), "OK", 0.0, useJsonFormat = false, maxTokens = 8)
            val ms = System.currentTimeMillis() - t0
            if (ping.isSuccess) {
                return@withContext ConnectionTestResult(true, ms, chosenModel, "Connected to $chosenModel (${ms}ms)", resolvedBaseUrl = cleanBase)
            }
            return@withContext ConnectionTestResult(false, ms, chosenModel, ping.exceptionOrNull()?.message ?: "Connection failed.", resolvedBaseUrl = cleanBase)
        }

        val ms = System.currentTimeMillis() - t0
        ConnectionTestResult(false, ms, chosenModel, modelsRes.exceptionOrNull()?.message ?: "Connection failed.", resolvedBaseUrl = cleanBase)
    }

    suspend fun generate(
        baseUrl: String,
        apiKey: String,
        model: String,
        providerLabel: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double
    ): Result<AiGenerationResult> = withContext(Dispatchers.IO) {
        val cleanBase = normalizeBaseUrl(baseUrl)
        val cleanModel = model.trim()
        if (cleanBase.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Base URL is empty."))
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalArgumentException("3rd-party API key is empty."))
        if (cleanModel.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Select a model first."))

        val first = runChatHttp(cleanBase, apiKey.trim(), cleanModel, systemPrompt, history, userMessage, temperature, useJsonFormat = true)
        val ex = first.exceptionOrNull()
        val finalRes = if (first.isFailure && ex is HttpCodeException && (ex.code == 400 || ex.code == 422)) {
            // Safe retry without response_format for providers/models rejecting json_object mode
            runChatHttp(cleanBase, apiKey.trim(), cleanModel, systemPrompt, history, userMessage, temperature, useJsonFormat = false)
        } else first

        finalRes.map { raw ->
            AiGenerationResult(
                rawText = raw,
                modelUsed = cleanModel,
                providerLabel = providerLabel.ifBlank { "3rd-Party" },
                usedFallback = false
            )
        }
    }

    private fun runChatHttp(
        cleanBase: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        useJsonFormat: Boolean,
        maxTokens: Int = 520
    ): Result<String> = runCatching {
        val messages = JSONArray().apply {
            if (systemPrompt.isNotBlank()) put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(14).forEach { m ->
                put(JSONObject().put("role", if (m.fromUser) "user" else "assistant").put("content", m.text))
            }
            put(JSONObject().put("role", "user").put("content", userMessage))
        }

        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", temperature)
            put("max_tokens", maxTokens)
            if (useJsonFormat) {
                put("response_format", JSONObject().put("type", "json_object"))
            }
        }

        val url = "$cleanBase/chat/completions"
        val req = buildBaseRequest(url, cleanBase, apiKey)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val detail = parseProviderError(body, resp.code)
                Log.w(TAG, "POST $url -> HTTP ${resp.code}: $detail")
                throw HttpCodeException(resp.code, detail)
            }
            val content = extractAssistantContent(body)
            if (content.isBlank()) error("Empty response from provider.")
            content
        }
    }

    private fun extractAssistantContent(rawBody: String): String {
        val json = JSONObject(rawBody)
        val choice = json.optJSONArray("choices")?.optJSONObject(0) ?: return ""
        val msg = choice.optJSONObject("message")
        val contentAny = msg?.opt("content")
        val extracted = when (contentAny) {
            is String -> contentAny
            is JSONArray -> buildString {
                for (i in 0 until contentAny.length()) {
                    val part = contentAny.opt(i)
                    when (part) {
                        is JSONObject -> append(part.optString("text"))
                        is String -> append(part)
                    }
                }
            }
            else -> ""
        }.trim()
        val cleaned = extracted.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "").trim()
        if (cleaned.isNotBlank()) return cleaned
        val reasoning = msg?.optString("reasoning_content").orEmpty().trim()
        if (reasoning.isNotBlank()) return reasoning
        return choice.optString("text").trim()
    }

    private fun parseProviderError(rawBody: String, statusCode: Int): String {
        val detail = runCatching {
            val obj = JSONObject(rawBody)
            val errObj = obj.optJSONObject("error")
            val msg = errObj?.optString("message")?.ifBlank { null }
                ?: obj.optString("message").ifBlank { null }
                ?: obj.optString("detail").ifBlank { null }
            if (!msg.isNullOrBlank()) "HTTP $statusCode: ${msg.take(160)}" else null
        }.getOrNull()
        return detail ?: when (statusCode) {
            401, 403 -> "Invalid API key or unauthorized (HTTP $statusCode)."
            404 -> "Endpoint or model not found (HTTP 404)."
            422 -> "Unsupported parameter or model request (HTTP 422)."
            429 -> "Rate limit reached (HTTP 429)."
            else -> "Request failed (HTTP $statusCode)."
        }
    }

    private fun buildBaseRequest(url: String, cleanBase: String, apiKey: String): Request.Builder {
        val builder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
        if (cleanBase.contains("openrouter.ai", ignoreCase = true)) {
            builder.header("HTTP-Referer", "https://aftabkhan.dev")
            builder.header("X-Title", "RUAK")
        }
        return builder
    }

    private class HttpCodeException(val code: Int, message: String) : Exception(message)

    companion object {
        private const val TAG = "RUAK-3rdParty"
        private val EXCLUDED_KEYWORDS = listOf(
            "whisper", "tts", "embedding", "moderation", "dall-e", "flux", "stable-diffusion"
        )

        fun isExcludedNonChatModel(id: String): Boolean {
            val l = id.lowercase()
            return EXCLUDED_KEYWORDS.any { l.contains(it) }
        }

        fun normalizeBaseUrl(raw: String): String {
            var u = raw.trim().trimEnd('/')
            if (u.endsWith("/chat/completions", ignoreCase = true)) {
                u = u.dropLast("/chat/completions".length).trimEnd('/')
            }
            if (u.endsWith("/models", ignoreCase = true)) {
                u = u.dropLast("/models".length).trimEnd('/')
            }
            return u
        }
    }
}
