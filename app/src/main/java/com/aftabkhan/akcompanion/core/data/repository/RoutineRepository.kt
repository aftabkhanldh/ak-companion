package com.aftabkhan.akcompanion.core.data.repository

import com.aftabkhan.akcompanion.core.data.local.RoutineDao
import com.aftabkhan.akcompanion.core.data.local.RoutineEntity
import kotlinx.coroutines.flow.Flow

class RoutineRepository(private val dao: RoutineDao) {
    fun observeRoutines(): Flow<List<RoutineEntity>> = dao.observeAll()

    suspend fun addRoutine(title: String, timeLabel: String, actionHint: String) {
        if (title.isBlank()) return
        dao.insert(
            RoutineEntity(
                title = title.trim(),
                timeLabel = timeLabel.trim().ifEmpty { "Anytime" },
                actionHint = actionHint.trim().ifEmpty { "Reminder" }
            )
        )
    }

    suspend fun toggleEnabled(id: String) = dao.toggleEnabled(id)

    suspend fun deleteRoutine(id: String) = dao.deleteById(id)
}
