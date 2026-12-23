package com.aftabkhan.akcompanion.core.ai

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

class ThirdPartyApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(32, TimeUnit.SECONDS)
        .build()
) {

    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            val key = apiKey.trim()
            if (cleanBase.isEmpty()) error("Base URL is empty.")
            if (key.isEmpty()) error("API key is empty.")
            val req = buildBaseRequest("$cleanBase/models", cleanBase, key).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val hint = when (resp.code) {
                        401, 403 -> "Invalid API key or unauthorized (HTTP ${resp.code})."
                        404 -> "Models endpoint not found (HTTP 404)."
                        429 -> "Rate limit reached (HTTP 429)."
                        else -> "Failed to fetch models (HTTP ${resp.code})."
                    }
                    error(hint)
                }
                val json = JSONObject(body)
                val arr = json.optJSONArray("data") ?: json.optJSONArray("models") ?: JSONArray()
                val ids = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    val id = when (item) {
                        is JSONObject -> item.optString("id").ifBlank { item.optString("name") }
                        is String -> item
                        else -> ""
                    }.trim()
                    if (id.isNotEmpty()) ids.add(id)
                }
                if (ids.isEmpty()) error("Provider returned zero models.")
                ids.distinct().sortedBy { it.lowercase() }
            }
        }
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
            val list = modelsRes.getOrThrow()
            val ms = System.currentTimeMillis() - t0
            val activeModel = chosenModel.ifBlank { list.firstOrNull().orEmpty() }
            return@withContext ConnectionTestResult(
                ok = true,
                latencyMs = ms,
                modelUsed = activeModel,
                message = "Connected • ${list.size} live models (${ms}ms)",
                discoveredModels = list
            )
        }

        // If /models isn't supported (e.g., 404/405), fall back to minimal /chat/completions ping when a model is supplied
        if (chosenModel.isNotBlank()) {
            val ping = runChatHttp(cleanBase, key, chosenModel, "Reply OK", emptyList(), "OK", 0.0, useJsonFormat = false, maxTokens = 8)
            val ms = System.currentTimeMillis() - t0
            if (ping.isSuccess) {
                return@withContext ConnectionTestResult(true, ms, chosenModel, "Connected to $chosenModel (${ms}ms)")
            }
            return@withContext ConnectionTestResult(false, ms, chosenModel, ping.exceptionOrNull()?.message ?: "Connection failed.")
        }

        val ms = System.currentTimeMillis() - t0
        ConnectionTestResult(false, ms, chosenModel, modelsRes.exceptionOrNull()?.message ?: "Connection failed.")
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
        val finalRes = if (first.isFailure && ex is HttpCodeException && ex.code == 400) {
            // Safe retry without response_format for models that reject json_object mode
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
            put(JSONObject().put("role", "system").put("content", systemPrompt))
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

        val req = buildBaseRequest("$cleanBase/chat/completions", cleanBase, apiKey)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw HttpCodeException(resp.code, "HTTP ${resp.code}: ${body.take(150)}")
            }
            val json = JSONObject(body)
            val content = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()
            if (content.isNullOrBlank()) error("Empty response from provider.")
            content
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
