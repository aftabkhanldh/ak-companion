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

class GeminiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(24, TimeUnit.SECONDS)
        .build()
) {
    suspend fun generate(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        temperature: Double
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeModel = model.trim().ifBlank { "gemini-2.5-flash" }
            val encodedModel = URLEncoder.encode(safeModel, Charsets.UTF_8.name())
            val encodedKey = URLEncoder.encode(apiKey.trim(), Charsets.UTF_8.name())
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent?key=$encodedKey"

            val contents = JSONArray()
            history.takeLast(8).forEach { msg ->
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
                        put("maxOutputTokens", 280)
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
                    error("HTTP ${response.code}: ${body.take(120)}")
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
}
