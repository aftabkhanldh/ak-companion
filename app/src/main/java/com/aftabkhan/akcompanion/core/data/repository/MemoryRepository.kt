package com.aftabkhan.akcompanion.core.data.repository

import com.aftabkhan.akcompanion.core.data.local.MemoryDao
import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Clean repository abstraction so Phase 2 can layer Supabase remote sync
 * directly behind this interface without touching ViewModels or UI.
 */
interface MemoryRepository {
    fun observeMemories(): Flow<List<MemoryEntity>>
    suspend fun getPinnedContext(limit: Int = 6): List<MemoryEntity>
    suspend fun ensureSeeded()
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

    override suspend fun ensureSeeded() {
        if (dao.countAll() > 0) return
        val now = System.currentTimeMillis()
        dao.insertAll(
            listOf(
                MemoryEntity(
                    id = "mem_seed_identity",
                    category = "Core Identity",
                    title = "Architect Profile",
                    content = "Aftab Khan (AK) — Full-Stack Web & App Builder, Data Analyst, Systems Architect. Motto: MY LIFE — MY RULE.",
                    isPinned = true,
                    createdAt = now - 300_000,
                    updatedAt = now - 300_000
                ),
                MemoryEntity(
                    id = "mem_seed_projects",
                    category = "Active Projects",
                    title = "Core Ecosystem",
                    content = "The Aftab Archive (the-aftab-archive.vercel.app), Orbit-AI (active systems build), and Aftab Art Blog (aftab.art.blog).",
                    isPinned = true,
                    createdAt = now - 200_000,
                    updatedAt = now - 200_000
                ),
                MemoryEntity(
                    id = "mem_seed_pref",
                    category = "Routine & Preferences",
                    title = "Design & Dialogue Standard",
                    content = "Dark Hollywood noir default aesthetic. Seedha natural Hinglish tone — calm, grounded, sharp. Zero drama, zero fluff.",
                    isPinned = false,
                    createdAt = now - 100_000,
                    updatedAt = now - 100_000
                ),
                MemoryEntity(
                    id = "mem_seed_phase",
                    category = "Key Moments",
                    title = "Phase 1 Initialization",
                    content = "AK Companion dual-target architecture launched: native Android Jetpack Compose app + static web twin.",
                    isPinned = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
        )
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
