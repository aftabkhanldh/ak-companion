package com.aftabkhan.akcompanion.core.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "quick_tasks")
data class TaskNoteEntity(
    @PrimaryKey
    val id: String = "tsk_${UUID.randomUUID()}",
    val text: String,
    @ColumnInfo(name = "is_done")
    val isDone: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
