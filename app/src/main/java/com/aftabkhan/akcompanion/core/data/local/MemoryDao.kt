package com.aftabkhan.akcompanion.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query(
        """
        SELECT * FROM memories
        WHERE is_deleted = 0
        ORDER BY is_pinned DESC, updated_at DESC
        """
    )
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query(
        """
        SELECT * FROM memories
        WHERE is_deleted = 0 AND is_pinned = 1
        ORDER BY updated_at DESC
        LIMIT :limit
        """
    )
    suspend fun getPinned(limit: Int = 6): List<MemoryEntity>

    @Query("SELECT COUNT(*) FROM memories")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MemoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<MemoryEntity>)

    @Update
    suspend fun update(entity: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query(
        """
        UPDATE memories
        SET is_pinned = NOT is_pinned, updated_at = :now, is_synced = 0
        WHERE id = :id
        """
    )
    suspend fun togglePin(id: String, now: Long = System.currentTimeMillis())
}
