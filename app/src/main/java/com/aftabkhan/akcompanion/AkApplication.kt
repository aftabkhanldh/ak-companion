package com.aftabkhan.akcompanion

import android.app.Application
import com.aftabkhan.akcompanion.core.data.local.AkDatabase
import com.aftabkhan.akcompanion.core.data.prefs.AkPreferences
import com.aftabkhan.akcompanion.core.data.prefs.SecureKeyStore
import com.aftabkhan.akcompanion.core.data.repository.ChatSessionRepository
import com.aftabkhan.akcompanion.core.data.repository.LocalMemoryRepository
import com.aftabkhan.akcompanion.core.data.repository.MemoryRepository
import com.aftabkhan.akcompanion.core.data.repository.RoutineRepository
import com.aftabkhan.akcompanion.core.data.repository.TaskNoteRepository
import com.aftabkhan.akcompanion.core.tasks.TaskExecutor

class AkApplication : Application() {
    val database: AkDatabase by lazy { AkDatabase.getInstance(this) }
    val memoryRepository: MemoryRepository by lazy { LocalMemoryRepository(database.memoryDao()) }
    val taskNoteRepository: TaskNoteRepository by lazy { TaskNoteRepository(database.taskNoteDao()) }
    val routineRepository: RoutineRepository by lazy { RoutineRepository(database.routineDao()) }
    val chatSessionRepository: ChatSessionRepository by lazy { ChatSessionRepository(database.chatSessionDao()) }
    val preferences: AkPreferences by lazy { AkPreferences(this) }
    val secureKeyStore: SecureKeyStore by lazy { SecureKeyStore(this) }
    val taskExecutor: TaskExecutor by lazy { TaskExecutor(this) }
}
