package com.aftabkhan.akcompanion.core.data.repository

import com.aftabkhan.akcompanion.core.data.local.TaskNoteDao
import com.aftabkhan.akcompanion.core.data.local.TaskNoteEntity
import kotlinx.coroutines.flow.Flow

class TaskNoteRepository(private val dao: TaskNoteDao) {
    fun observeTasks(): Flow<List<TaskNoteEntity>> = dao.observeAll()

    suspend fun ensureSeeded() {
        if (dao.countAll() > 0) return
        dao.insertAll(
            listOf(
                TaskNoteEntity(id = "tsk_1", text = "Phase 1 Android APK device pe test karna"),
                TaskNoteEntity(id = "tsk_2", text = "Gemini key add karke Yaar aur Sukoon verify karna"),
                TaskNoteEntity(id = "tsk_3", text = "Phase 2 Supabase sync schema finalize karna")
            )
        )
    }

    suspend fun addTask(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        dao.insert(TaskNoteEntity(text = clean))
    }

    suspend fun toggleDone(id: String) = dao.toggleDone(id)

    suspend fun deleteTask(id: String) = dao.deleteById(id)
}
