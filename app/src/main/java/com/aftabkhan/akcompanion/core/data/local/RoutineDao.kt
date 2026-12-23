package com.aftabkhan.akcompanion.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY is_enabled DESC, created_at DESC")
    fun observeAll(): Flow<List<RoutineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RoutineEntity)

    @Query("UPDATE routines SET is_enabled = NOT is_enabled WHERE id = :id")
    suspend fun toggleEnabled(id: String)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteById(id: String)
}
