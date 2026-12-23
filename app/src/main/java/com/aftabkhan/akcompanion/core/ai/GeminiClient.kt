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
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class GeminiGenerationResult(
    val text: String,
    val modelUsed: String,
    val usedFallback: Boolean = false
)

data class ConnectionTestResult(
    val ok: Boolean,
    val latencyMs: Long,
    val modelUsed: String,
    val message: String
)

class GeminiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(28, TimeUnit.SECONDS)
        .build()
) {
    private val fallbackModel = "gemini-2.5-flash-lite"

    suspend fun generate(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double,
        smartFallback429: Boolean = true
    ): Result<GeminiGenerationResult> = withContext(Dispatchers.IO) {
        val primary = model.trim().ifBlank { "gemini-2.5-flash" }
        val first = runSingle(apiKey, primary, systemPrompt, history, userMessage, temperature)
        val firstEx = first.exceptionOrNull()
        val isRateLimit = firstEx?.message?.contains("HTTP 429") == true
        if (first.isFailure && isRateLimit && smartFallback429 && primary != fallbackModel) {
            val second = runSingle(apiKey, fallbackModel, systemPrompt, history, userMessage, temperature)
            second.map { GeminiGenerationResult(text = it, modelUsed = fallbackModel, usedFallback = true) }
        } else {
            first.map { GeminiGenerationResult(text = it, modelUsed = primary, usedFallback = false) }
        }
    }

    suspend fun testConnection(apiKey: String, model: String): ConnectionTestResult = withContext(Dispatchers.IO) {
        val safeKey = apiKey.trim()
        val safeModel = model.trim().ifBlank { "gemini-2.5-flash" }
        if (safeKey.isEmpty()) {
            return@withContext ConnectionTestResult(false, 0L, safeModel, "API key is empty.")
        }
        val t0 = System.currentTimeMillis()
        val res = runCatching {
            val encodedModel = URLEncoder.encode(safeModel, Charsets.UTF_8.name())
            val encodedKey = URLEncoder.encode(safeKey, Charsets.UTF_8.name())
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent?key=$encodedKey"
            val payload = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", "Reply with OK")))
                }))
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.0)
                    put("maxOutputTokens", 8)
                })
            }
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val hint = when (response.code) {
                        400, 401, 403 -> "Invalid API key or access denied (HTTP ${response.code})."
                        404 -> "Model not found: $safeModel (HTTP 404)."
                        429 -> "Rate limit reached (HTTP 429)."
                        else -> "Request failed (HTTP ${response.code})."
                    }
                    error(hint)
                }
                if (body.isBlank()) error("Empty response.")
            }
        }
        val ms = System.currentTimeMillis() - t0
        if (res.isSuccess) {
            ConnectionTestResult(true, ms, safeModel, "Connected to $safeModel (${ms}ms)")
        } else {
            ConnectionTestResult(false, ms, safeModel, res.exceptionOrNull()?.message ?: "Connection failed.")
        }
    }

    private fun runSingle(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double
    ): Result<String> = runCatching {
        val encodedModel = URLEncoder.encode(model, Charsets.UTF_8.name())
        val encodedKey = URLEncoder.encode(apiKey.trim(), Charsets.UTF_8.name())
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent?key=$encodedKey"

        // Sliding-window trimming: last 14 turns for stable long sessions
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

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", temperature)
                    put("maxOutputTokens", 360)
                }
            )
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("HTTP ${response.code}: ${body.take(140)}")
            }
            val json = JSONObject(body)
            val text = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                ?.trim()
            if (text.isNullOrBlank()) error("Empty response from Gemini")
            text
        }
    }
}
