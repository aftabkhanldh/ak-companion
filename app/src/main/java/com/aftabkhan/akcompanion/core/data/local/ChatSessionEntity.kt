package com.aftabkhan.akcompanion.core.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey
    val id: String = "ses_${UUID.randomUUID()}",

    val title: String,
    val mode: String,

    @ColumnInfo(name = "messages_json")
    val messagesJson: String,

    @ColumnInfo(name = "message_count")
    val messageCount: Int,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
