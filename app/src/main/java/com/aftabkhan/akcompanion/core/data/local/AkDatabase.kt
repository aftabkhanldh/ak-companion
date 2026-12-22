package com.aftabkhan.akcompanion.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MemoryEntity::class, TaskNoteEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AkDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun taskNoteDao(): TaskNoteDao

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
