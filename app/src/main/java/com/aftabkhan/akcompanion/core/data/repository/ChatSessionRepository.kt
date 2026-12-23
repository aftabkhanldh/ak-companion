package com.aftabkhan.akcompanion.core.data.repository

import com.aftabkhan.akcompanion.core.data.local.ChatSessionDao
import com.aftabkhan.akcompanion.core.data.local.ChatSessionEntity
import com.aftabkhan.akcompanion.core.model.ChatMessage
import com.aftabkhan.akcompanion.core.model.CompanionMode
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class ChatSessionRepository(private val dao: ChatSessionDao) {

    fun observeSessions(): Flow<List<ChatSessionEntity>> = dao.observeAll()

    suspend fun saveSession(
        sessionId: String,
        mode: CompanionMode,
        messages: List<ChatMessage>,
        createdAt: Long
    ) {
        if (messages.isEmpty()) return
        val title = messages.firstOrNull { it.fromUser }?.text?.take(64)
            ?: messages.first().text.take(64)
        dao.upsert(
            ChatSessionEntity(
                id = sessionId,
                title = title,
                mode = mode.name,
                messagesJson = encodeMessages(messages),
                messageCount = messages.size,
                createdAt = createdAt,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSession(id: String) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()

    companion object {
        fun encodeMessages(messages: List<ChatMessage>): String {
            val arr = JSONArray()
            messages.forEach { m ->
                arr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("fromUser", m.fromUser)
                        put("text", m.text)
                        put("mode", m.mode.name)
                        put("timestamp", m.timestamp)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeMessages(json: String): List<ChatMessage> {
            return runCatching {
                val arr = JSONArray(json)
                val out = mutableListOf<ChatMessage>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val mode = o.optString("mode", "COMPANION").let {
                        runCatching { CompanionMode.valueOf(it) }.getOrDefault(CompanionMode.COMPANION)
                    }
                    out.add(
                        ChatMessage(
                            id = o.optString("id"),
                            fromUser = o.optBoolean("fromUser"),
                            text = o.optString("text"),
                            mode = mode,
                            timestamp = o.optString("timestamp")
                        )
                    )
                }
                out
            }.getOrDefault(emptyList())
        }
    }
}
