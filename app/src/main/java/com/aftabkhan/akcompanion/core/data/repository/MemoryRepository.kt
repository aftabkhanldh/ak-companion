package com.aftabkhan.akcompanion.core.data.repository

import com.aftabkhan.akcompanion.core.data.local.MemoryDao
import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.Locale

interface MemoryRepository {
    fun observeMemories(): Flow<List<MemoryEntity>>
    suspend fun getAll(): List<MemoryEntity>
    suspend fun getPinnedContext(limit: Int = 6): List<MemoryEntity>
    suspend fun getRelevantContext(query: String, limit: Int = 8): List<MemoryEntity>
    suspend fun addMemory(category: String, title: String, content: String, isPinned: Boolean = false)
    suspend fun insertAll(entities: List<MemoryEntity>)
    suspend fun updateMemory(entity: MemoryEntity, category: String, title: String, content: String, isPinned: Boolean)
    suspend fun deleteMemory(id: String)
    suspend fun togglePin(id: String)
}

class LocalMemoryRepository(
    private val dao: MemoryDao
) : MemoryRepository {

    override fun observeMemories(): Flow<List<MemoryEntity>> = dao.observeAll()

    override suspend fun getAll(): List<MemoryEntity> = dao.observeAll().first()

    override suspend fun getPinnedContext(limit: Int): List<MemoryEntity> = dao.getPinned(limit)

    override suspend fun getRelevantContext(query: String, limit: Int): List<MemoryEntity> {
        val all = dao.observeAll().first()
        if (all.isEmpty()) return emptyList()
        val pinned = all.filter { it.isPinned }.take(limit)
        val tokens = query.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 }
            .toSet()
        if (tokens.isEmpty() || pinned.size >= limit) return pinned
        val pinnedIds = pinned.map { it.id }.toSet()
        val matched = all
            .filter { it.id !in pinnedIds }
            .mapNotNull { mem ->
                val hay = "${mem.category} ${mem.title} ${mem.content}".lowercase(Locale.ROOT)
                val hits = tokens.count { hay.contains(it) }
                if (hits > 0) mem to hits else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit - pinned.size)
        return pinned + matched
    }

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

    override suspend fun insertAll(entities: List<MemoryEntity>) {
        if (entities.isNotEmpty()) dao.insertAll(entities)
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
