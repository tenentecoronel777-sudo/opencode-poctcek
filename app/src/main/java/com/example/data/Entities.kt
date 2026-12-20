package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val mode: String, // code, work, personal, leisure, research
    val modelId: String,
    val providerId: String,
    val isPinned: Boolean = false,
    val totalTokens: Int = 0,
    val lastMessagePreview: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String, // user, model, system
    val content: String,
    val estimatedTokens: Int = 0,
    val hasImageAttachment: Boolean = false,
    val modelUsed: String = "",
    val isInterrupted: Boolean = false,
    val thoughtTrace: String = "",
    val attachmentCategory: String = "", // photo, doc, pdf, audio, apk, other
    val attachmentName: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // firebase_ai, openai_compat, ollama, termux_local
    val baseUrl: String,
    val defaultModel: String,
    val modelsCsv: String,
    val isBuiltIn: Boolean = false,
    val requiresApiKey: Boolean = true,
    val lastHealthStatus: String = "Não testado",
    val lastCheckedAt: Long = 0L
)

@Entity(tableName = "workspace_projects")
data class WorkspaceProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val language: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "workspace_files",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class WorkspaceFileEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val path: String,
    val content: String,
    val language: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "day_tasks")
data class DayTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String = "",
    val timeLabel: String = "Hoje",
    val category: String = "Pessoal", // Dev, Trabalho, Pessoal, Lazer
    val priority: String = "Normal", // Alta, Normal, Baixa
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "agent_actions")
data class AgentActionEntity(
    @PrimaryKey val id: String,
    val goal: String,
    val title: String,
    val targetUrl: String,
    val summary: String,
    val stepsJson: String, // JSON array of {label, detail, done}
    val status: String = "Pronto", // Pronto, Em execução, Concluído
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "generated_images")
data class GeneratedImageEntity(
    @PrimaryKey val id: String,
    val prompt: String,
    val style: String,
    val aspectRatio: String,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "storage_items")
data class StorageItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String, // photo, pdf, doc, ai_image, code
    val source: String, // sent_chat, created_ai, workspace, notes
    val mimeType: String,
    val filePath: String,
    val sizeBytes: Long = 0L,
    val summary: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "note_pages")
data class NotePageEntity(
    @PrimaryKey val id: String,
    val title: String,
    val emoji: String = "📝",
    val tag: String = "Pessoal", // Pessoal, Trabalho, Projetos, Estudos
    val content: String = "",
    val callout: String = "",
    val codeBlock: String = "",
    val checklistJson: String = "[]", // JSON array of {text, done}
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automations")
data class AutomationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val hour: Int = 8,
    val minute: Int = 0,
    val actionType: String = "notify", // notify, ai_prompt, terminal
    val promptText: String = "",
    val enabled: Boolean = true,
    val lastRunAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "skills")
data class SkillEntity(
    @PrimaryKey val id: String,
    val name: String,
    val repoUrl: String = "",
    val author: String = "",
    val description: String = "",
    val howToUse: String = "",
    val category: String = "Código",
    val instructions: String = "",
    val enabled: Boolean = true,
    val isVerified: Boolean = true,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val category: String = "Sobre mim", // Sobre mim, Preferência, Projeto, Rotina, Objetivo
    val content: String,
    val source: String = "manual", // manual, auto_chat
    val createdAt: Long = System.currentTimeMillis()
)
