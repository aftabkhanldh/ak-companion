package com.aftabkhan.akcompanion.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MemoryEntity::class, TaskNoteEntity::class, RoutineEntity::class, ChatSessionEntity::class],
    version = 3,
    exportSchema = true
)
abstract class AkDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun taskNoteDao(): TaskNoteDao
    abstract fun routineDao(): RoutineDao
    abstract fun chatSessionDao(): ChatSessionDao

    companion object {
        @Volatile
        private var instance: AkDatabase? = null

        fun getInstance(context: Context): AkDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AkDatabase::class.java,
                    "ak_companion.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
        }
    }
}
