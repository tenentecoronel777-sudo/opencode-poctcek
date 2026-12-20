package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions ORDER BY isPinned DESC, updatedAt DESC")
    fun observeSessions(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: String): ChatSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ChatSessionEntity)

    @Update
    suspend fun updateSession(session: ChatSessionEntity)

    @Query("DELETE FROM chat_sessions WHERE id = :id")
    suspend fun deleteSession(id: String)

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    fun observeMessages(sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    suspend fun getMessagesForSession(sessionId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessageById(id: String)

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun clearMessages(sessionId: String)

    @Query("SELECT COALESCE(SUM(totalTokens), 0) FROM chat_sessions")
    fun observeTotalTokens(): Flow<Int>
}

@Dao
interface ProviderDao {
    @Query("SELECT * FROM providers ORDER BY isBuiltIn DESC, name ASC")
    fun observeProviders(): Flow<List<ProviderEntity>>

    @Query("SELECT * FROM providers WHERE id = :id LIMIT 1")
    suspend fun getProviderById(id: String): ProviderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProvider(provider: ProviderEntity)

    @Query("DELETE FROM providers WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteProvider(id: String)
}

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspace_projects ORDER BY createdAt DESC")
    fun observeProjects(): Flow<List<WorkspaceProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: WorkspaceProjectEntity)

    @Query("DELETE FROM workspace_projects WHERE id = :id")
    suspend fun deleteProject(id: String)

    @Query("SELECT * FROM workspace_files WHERE projectId = :projectId ORDER BY path ASC")
    fun observeFiles(projectId: String): Flow<List<WorkspaceFileEntity>>

    @Query("SELECT COUNT(*) FROM workspace_files")
    fun observeFileCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFile(file: WorkspaceFileEntity)

    @Query("DELETE FROM workspace_files WHERE id = :id")
    suspend fun deleteFile(id: String)
}

@Dao
interface DayTaskDao {
    @Query("SELECT * FROM day_tasks ORDER BY isDone ASC, createdAt DESC")
    fun observeTasks(): Flow<List<DayTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: DayTaskEntity)

    @Query("DELETE FROM day_tasks WHERE id = :id")
    suspend fun deleteTask(id: String)
}

@Dao
interface AgentActionDao {
    @Query("SELECT * FROM agent_actions ORDER BY createdAt DESC")
    fun observeActions(): Flow<List<AgentActionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAction(action: AgentActionEntity)

    @Query("DELETE FROM agent_actions WHERE id = :id")
    suspend fun deleteAction(id: String)
}

@Dao
interface GeneratedImageDao {
    @Query("SELECT * FROM generated_images ORDER BY createdAt DESC")
    fun observeImages(): Flow<List<GeneratedImageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImage(image: GeneratedImageEntity)

    @Query("DELETE FROM generated_images WHERE id = :id")
    suspend fun deleteImage(id: String)
}

@Dao
interface StorageDao {
    @Query("SELECT * FROM storage_items ORDER BY createdAt DESC")
    fun observeItems(): Flow<List<StorageItemEntity>>

    @Query("SELECT COUNT(*) FROM storage_items")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: StorageItemEntity)

    @Query("DELETE FROM storage_items WHERE id = :id")
    suspend fun deleteItem(id: String)
}

@Dao
interface NotePageDao {
    @Query("SELECT * FROM note_pages ORDER BY isPinned DESC, updatedAt DESC")
    fun observePages(): Flow<List<NotePageEntity>>

    @Query("SELECT * FROM note_pages WHERE id = :id LIMIT 1")
    suspend fun getPageById(id: String): NotePageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPage(page: NotePageEntity)

    @Query("DELETE FROM note_pages WHERE id = :id")
    suspend fun deletePage(id: String)
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automations ORDER BY hour ASC, minute ASC")
    fun observeAutomations(): Flow<List<AutomationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AutomationEntity)

    @Query("DELETE FROM automations WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface SkillDao {
    @Query("SELECT * FROM skills ORDER BY installedAt DESC")
    fun observeSkills(): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills WHERE enabled = 1")
    suspend fun getEnabledSkills(): List<SkillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(skill: SkillEntity)

    @Query("DELETE FROM skills WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY createdAt DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY createdAt DESC LIMIT 30")
    suspend fun getRecentMemories(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(memory: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun delete(id: String)
}
