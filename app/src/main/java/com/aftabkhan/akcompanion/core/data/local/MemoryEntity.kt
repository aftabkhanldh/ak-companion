package com.aftabkhan.akcompanion.core.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Local-first Room schema designed for drop-in Phase 2 Supabase sync.
 */
@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey
    val id: String = "mem_${UUID.randomUUID()}",

    @ColumnInfo(name = "remote_id")
    val remoteId: String? = null,

    val category: String,
    val title: String,
    val content: String,

    @ColumnInfo(name = "is_pinned")
    val isPinned: Boolean = false,

    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false,

    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
