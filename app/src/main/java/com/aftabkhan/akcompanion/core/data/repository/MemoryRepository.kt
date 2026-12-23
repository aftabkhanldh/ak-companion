package com.aftabkhan.akcompanion.core.data.repository

import com.aftabkhan.akcompanion.core.data.local.MemoryDao
import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import kotlinx.coroutines.flow.Flow

interface MemoryRepository {
    fun observeMemories(): Flow<List<MemoryEntity>>
    suspend fun getPinnedContext(limit: Int = 6): List<MemoryEntity>
    suspend fun addMemory(category: String, title: String, content: String, isPinned: Boolean = false)
    suspend fun updateMemory(entity: MemoryEntity, category: String, title: String, content: String, isPinned: Boolean)
    suspend fun deleteMemory(id: String)
    suspend fun togglePin(id: String)
}

class LocalMemoryRepository(
    private val dao: MemoryDao
) : MemoryRepository {

    override fun observeMemories(): Flow<List<MemoryEntity>> = dao.observeAll()

    override suspend fun getPinnedContext(limit: Int): List<MemoryEntity> = dao.getPinned(limit)

    override suspend fun addMemory(category: String, title: String, content: String, isPinned: Boolean) {
        val now = System.currentTimeMillis()
        dao.insert(
            MemoryEntity(
                category = category,
                title = title.trim(),
                content = content.trim(),
                isPinned = isPinned,
                isSynced = false,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    override suspend fun updateMemory(
        entity: MemoryEntity,
        category: String,
        title: String,
        content: String,
        isPinned: Boolean
    ) {
        dao.update(
            entity.copy(
                category = category,
                title = title.trim(),
                content = content.trim(),
                isPinned = isPinned,
                isSynced = false,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteMemory(id: String) = dao.deleteById(id)

    override suspend fun togglePin(id: String) = dao.togglePin(id)
}
