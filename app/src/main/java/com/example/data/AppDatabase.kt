package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        ProviderEntity::class,
        WorkspaceProjectEntity::class,
        WorkspaceFileEntity::class,
        DayTaskEntity::class,
        AgentActionEntity::class,
        GeneratedImageEntity::class,
        StorageItemEntity::class,
        NotePageEntity::class,
        AutomationEntity::class,
        SkillEntity::class,
        MemoryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun providerDao(): ProviderDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun dayTaskDao(): DayTaskDao
    abstract fun agentActionDao(): AgentActionDao
    abstract fun generatedImageDao(): GeneratedImageDao
    abstract fun storageDao(): StorageDao
    abstract fun notePageDao(): NotePageDao
    abstract fun automationDao(): AutomationDao
    abstract fun skillDao(): SkillDao
    abstract fun memoryDao(): MemoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "opencode_pocket.db"
                ).fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
