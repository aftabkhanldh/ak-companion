package com.aftabkhan.akcompanion.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskNoteDao {
    @Query("SELECT * FROM quick_tasks ORDER BY is_done ASC, created_at DESC")
    fun observeAll(): Flow<List<TaskNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TaskNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TaskNoteEntity>)

    @Query("SELECT COUNT(*) FROM quick_tasks")
    suspend fun countAll(): Int

    @Query("UPDATE quick_tasks SET is_done = NOT is_done WHERE id = :id")
    suspend fun toggleDone(id: String)

    @Query("DELETE FROM quick_tasks WHERE id = :id")
    suspend fun deleteById(id: String)
}
