package com.aftabkhan.akcompanion.core.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey
    val id: String = "rtn_${UUID.randomUUID()}",
    val title: String,
    @ColumnInfo(name = "time_label")
    val timeLabel: String,
    @ColumnInfo(name = "action_hint")
    val actionHint: String,
    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean = true,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
