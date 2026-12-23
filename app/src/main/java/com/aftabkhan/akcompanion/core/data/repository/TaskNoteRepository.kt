package com.aftabkhan.akcompanion.core.data.repository

import com.aftabkhan.akcompanion.core.data.local.TaskNoteDao
import com.aftabkhan.akcompanion.core.data.local.TaskNoteEntity
import kotlinx.coroutines.flow.Flow

class TaskNoteRepository(private val dao: TaskNoteDao) {
    fun observeTasks(): Flow<List<TaskNoteEntity>> = dao.observeAll()

    suspend fun addTask(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        dao.insert(TaskNoteEntity(text = clean))
    }

    suspend fun updateTask(id: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        dao.updateText(id, clean)
    }

    suspend fun toggleDone(id: String) = dao.toggleDone(id)

    suspend fun deleteTask(id: String) = dao.deleteById(id)
}
