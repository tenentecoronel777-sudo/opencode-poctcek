package com.example.data

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class OpenCodeRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    private val chatDao = db.chatDao()
    private val providerDao = db.providerDao()
    private val workspaceDao = db.workspaceDao()
    private val dayTaskDao = db.dayTaskDao()
    private val agentActionDao = db.agentActionDao()
    private val generatedImageDao = db.generatedImageDao()
    private val storageDao = db.storageDao()
    private val notePageDao = db.notePageDao()
    private val automationDao = db.automationDao()
    private val skillDao = db.skillDao()
    private val memoryDao = db.memoryDao()

    val sessions: Flow<List<ChatSessionEntity>> = chatDao.observeSessions()
    val totalTokens: Flow<Int> = chatDao.observeTotalTokens()
    val providers: Flow<List<ProviderEntity>> = providerDao.observeProviders()
    val projects: Flow<List<WorkspaceProjectEntity>> = workspaceDao.observeProjects()
    val fileCount: Flow<Int> = workspaceDao.observeFileCount()
    val tasks: Flow<List<DayTaskEntity>> = dayTaskDao.observeTasks()
    val agentActions: Flow<List<AgentActionEntity>> = agentActionDao.observeActions()
    val generatedImages: Flow<List<GeneratedImageEntity>> = generatedImageDao.observeImages()
    val storageItems: Flow<List<StorageItemEntity>> = storageDao.observeItems()
    val storageCount: Flow<Int> = storageDao.observeCount()
    val notePages: Flow<List<NotePageEntity>> = notePageDao.observePages()
    val automations: Flow<List<AutomationEntity>> = automationDao.observeAutomations()
    val skills: Flow<List<SkillEntity>> = skillDao.observeSkills()
    val memories: Flow<List<MemoryEntity>> = memoryDao.observeMemories()

    suspend fun ensureDefaultsSeeded() {
        val currentProviders = providerDao.observeProviders().first()
        if (currentProviders.none { it.id == "firebase_gemini" }) {
            providerDao.upsertProvider(
                ProviderEntity(
                    id = "firebase_gemini",
                    name = "Gemini (Grátis integrado)",
                    type = "firebase_ai",
                    baseUrl = "firebase://ai-logic",
                    defaultModel = "gemini-4-hydrogen",
                    modelsCsv = "gemini-4-hydrogen,gemini-3.5-flash-lite,gemini-3.8-flash",
                    isBuiltIn = true,
                    requiresApiKey = false,
                    lastHealthStatus = "Pronto para usar"
                )
            )
        }
        // Migrate legacy opencode_zen row to OpenCode Go
        val oldZen = currentProviders.firstOrNull { it.id == "opencode_zen" }
        if (oldZen != null) {
            providerDao.deleteProvider("opencode_zen")
            if (currentProviders.none { it.id == "opencode_go" }) {
                providerDao.upsertProvider(
                    ProviderEntity(
                        id = "opencode_go",
                        name = "OpenCode Go",
                        type = "openai_compat",
                        baseUrl = "https://opencode.ai/zen/go/v1",
                        defaultModel = "glm-5",
                        modelsCsv = "glm-5,kimi-k2.5,minimax-m2.5",
                        isBuiltIn = false,
                        requiresApiKey = true,
                        lastHealthStatus = "Falta chave"
                    )
                )
            }
        }
        // Ensure OpenRouter preset includes the auto-free router model
        val oldOr = currentProviders.firstOrNull { it.id == "openrouter_free" }
        if (oldOr != null && !oldOr.modelsCsv.contains("openrouter/free")) {
            val updatedCsv = "openrouter/free,${oldOr.modelsCsv}"
            providerDao.upsertProvider(
                oldOr.copy(
                    defaultModel = "openrouter/free",
                    modelsCsv = updatedCsv
                )
            )
        }
        val currentProjects = workspaceDao.observeProjects().first()
        if (currentProjects.isEmpty()) {
            val defaultProject = WorkspaceProjectEntity(
                id = "default-pocket",
                name = "meu-projeto-pocket",
                description = "Workspace local do OpenCode Pocket",
                language = "Kotlin / JSON"
            )
            workspaceDao.upsertProject(defaultProject)
            val configContent = """
                {
                  "app": "opencode-pocket",
                  "version": "1.0.0",
                  "runtime": "android-local",
                  "defaultModel": "gemini-4-hydrogen",
                  "server": {
                    "host": "127.0.0.1",
                    "port": 4096
                  },
                  "extensions": [
                    "workspace-fs",
                    "webview-agent",
                    "voice-tts",
                    "image-studio",
                    "local-calendar"
                  ]
                }
            """.trimIndent()
            val readmeContent = """
                # OpenCode Pocket Workspace

                Este diretório vive diretamente no armazenamento privado do aplicativo.
                Você pode criar, editar e enviar qualquer arquivo direto para o chat de IA.
            """.trimIndent()
            saveWorkspaceFile(defaultProject.id, "opencode.config.json", configContent, "json")
            saveWorkspaceFile(defaultProject.id, "README.md", readmeContent, "md")
        }
        val currentNotes = notePageDao.observePages().first()
        if (currentNotes.isEmpty()) {
            notePageDao.upsertPage(
                NotePageEntity(
                    id = "welcome-notion-page",
                    title = "Bem-vindo às suas Notas",
                    emoji = "✨",
                    tag = "Pessoal",
                    content = "Aqui funciona parecido com o Notion: organize ideias, listas de tarefas, destaques e blocos de código direto no celular.\n\nToque no botão de IA dentro da nota para resumir, corrigir ou transformar em checklist.",
                    callout = "Dica: tudo que você escreve fica salvo no aparelho e pode ser compartilhado ou enviado ao Chat.",
                    checklistJson = """[{"text":"Testar ditado por voz no Chat","done":false},{"text":"Adicionar um modelo grátis em Modelos de IA","done":false},{"text":"Conectar um app como WhatsApp ou GitHub","done":false}]""",
                    isPinned = true
                )
            )
        }
    }

    // Chat
    fun observeMessages(sessionId: String): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessages(sessionId)

    suspend fun getMessages(sessionId: String): List<ChatMessageEntity> =
        chatDao.getMessagesForSession(sessionId)

    suspend fun createSession(
        title: String,
        mode: String,
        modelId: String,
        providerId: String
    ): ChatSessionEntity {
        val now = System.currentTimeMillis()
        val session = ChatSessionEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            mode = mode,
            modelId = modelId,
            providerId = providerId,
            createdAt = now,
            updatedAt = now
        )
        chatDao.upsertSession(session)
        return session
    }

    suspend fun getSession(id: String): ChatSessionEntity? = chatDao.getSessionById(id)

    suspend fun updateSession(session: ChatSessionEntity) = chatDao.updateSession(session)

    suspend fun deleteSession(id: String) = chatDao.deleteSession(id)

    suspend fun duplicateSession(sourceId: String): ChatSessionEntity? {
        val src = chatDao.getSessionById(sourceId) ?: return null
        val newSession = createSession(
            title = "${src.title} (cópia)",
            mode = src.mode,
            modelId = src.modelId,
            providerId = src.providerId
        )
        val msgs = chatDao.getMessagesForSession(sourceId)
        msgs.forEach { msg ->
            chatDao.insertMessage(
                msg.copy(
                    id = UUID.randomUUID().toString(),
                    sessionId = newSession.id
                )
            )
        }
        chatDao.updateSession(
            newSession.copy(
                totalTokens = src.totalTokens,
                lastMessagePreview = src.lastMessagePreview
            )
        )
        return newSession
    }

    suspend fun addMessage(
        sessionId: String,
        role: String,
        content: String,
        modelUsed: String = "",
        hasImage: Boolean = false,
        isInterrupted: Boolean = false,
        thoughtTrace: String = "",
        attachmentCategory: String = "",
        attachmentName: String = ""
    ) {
        val estimated = (content.length / 4).coerceAtLeast(1)
        val now = System.currentTimeMillis()
        chatDao.insertMessage(
            ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                role = role,
                content = content,
                estimatedTokens = estimated,
                hasImageAttachment = hasImage,
                modelUsed = modelUsed,
                isInterrupted = isInterrupted,
                thoughtTrace = thoughtTrace,
                attachmentCategory = attachmentCategory,
                attachmentName = attachmentName,
                createdAt = now
            )
        )
        val session = chatDao.getSessionById(sessionId)
        if (session != null) {
            val newTitle = if (session.title == "Nova conversa" && role == "user") {
                content.trim().take(42).ifBlank { "Nova conversa" }
            } else {
                session.title
            }
            chatDao.updateSession(
                session.copy(
                    title = newTitle,
                    totalTokens = session.totalTokens + estimated,
                    lastMessagePreview = content.replace("\n", " ").take(90),
                    updatedAt = now
                )
            )
        }
    }

    suspend fun deleteMessageById(id: String) = chatDao.deleteMessageById(id)

    suspend fun clearSessionMessages(sessionId: String) {
        chatDao.clearMessages(sessionId)
        val s = chatDao.getSessionById(sessionId)
        if (s != null) {
            chatDao.updateSession(s.copy(lastMessagePreview = "", totalTokens = 0, updatedAt = System.currentTimeMillis()))
        }
    }

    // Providers
    suspend fun getProvider(id: String): ProviderEntity? = providerDao.getProviderById(id)
    suspend fun upsertProvider(provider: ProviderEntity) = providerDao.upsertProvider(provider)
    suspend fun deleteProvider(id: String) = providerDao.deleteProvider(id)

    // Workspace
    fun observeFiles(projectId: String): Flow<List<WorkspaceFileEntity>> =
        workspaceDao.observeFiles(projectId)

    suspend fun createProject(name: String, description: String, language: String): WorkspaceProjectEntity {
        val project = WorkspaceProjectEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            description = description.trim(),
            language = language.trim()
        )
        workspaceDao.upsertProject(project)
        saveWorkspaceFile(
            project.id,
            "README.md",
            "# ${project.name}\n\n${project.description}\n",
            "md"
        )
        return project
    }

    suspend fun deleteProject(id: String) {
        workspaceDao.deleteProject(id)
        withContext(Dispatchers.IO) {
            File(context.filesDir, "workspace/$id").deleteRecursively()
        }
    }

    suspend fun saveWorkspaceFile(
        projectId: String,
        path: String,
        content: String,
        language: String
    ): WorkspaceFileEntity {
        val cleanPath = path.trim().trimStart('/').replace("..", "")
        val existing = workspaceDao.observeFiles(projectId).first().firstOrNull { it.path == cleanPath }
        val fileEntity = WorkspaceFileEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            projectId = projectId,
            path = cleanPath,
            content = content,
            language = language.ifBlank { cleanPath.substringAfterLast('.', "txt") },
            updatedAt = System.currentTimeMillis()
        )
        workspaceDao.upsertFile(fileEntity)
        val writtenBytes = withContext(Dispatchers.IO) {
            val target = File(context.filesDir, "workspace/$projectId/$cleanPath")
            target.parentFile?.mkdirs()
            target.writeText(content)
            target.absolutePath to target.length()
        }
        storageDao.upsertItem(
            StorageItemEntity(
                id = "ws_${fileEntity.id}",
                name = cleanPath,
                category = "code",
                source = "workspace",
                mimeType = "text/plain",
                filePath = writtenBytes.first,
                sizeBytes = writtenBytes.second,
                summary = content.take(120)
            )
        )
        return fileEntity
    }

    suspend fun deleteWorkspaceFile(file: WorkspaceFileEntity) {
        workspaceDao.deleteFile(file.id)
        withContext(Dispatchers.IO) {
            File(context.filesDir, "workspace/${file.projectId}/${file.path}").delete()
        }
    }

    // Day Tasks
    suspend fun upsertTask(task: DayTaskEntity) = dayTaskDao.upsertTask(task)
    suspend fun deleteTask(id: String) = dayTaskDao.deleteTask(id)

    // Agent Actions
    suspend fun upsertAgentAction(action: AgentActionEntity) = agentActionDao.upsertAction(action)
    suspend fun deleteAgentAction(id: String) = agentActionDao.deleteAction(id)

    // Generated Images
    suspend fun saveGeneratedImage(
        bitmap: Bitmap,
        prompt: String,
        style: String,
        aspectRatio: String
    ): GeneratedImageEntity {
        val id = UUID.randomUUID().toString()
        val path = withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "generated_images").apply { mkdirs() }
            val file = File(dir, "$id.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            file.absolutePath
        }
        val entity = GeneratedImageEntity(
            id = id,
            prompt = prompt,
            style = style,
            aspectRatio = aspectRatio,
            filePath = path
        )
        generatedImageDao.insertImage(entity)
        storageDao.upsertItem(
            StorageItemEntity(
                id = "img_$id",
                name = "IA_${prompt.take(24).replace(Regex("[^a-zA-Z0-9_-]"), "_")}.png",
                category = "ai_image",
                source = "created_ai",
                mimeType = "image/png",
                filePath = path,
                sizeBytes = File(path).length(),
                summary = prompt
            )
        )
        return entity
    }

    suspend fun deleteGeneratedImage(entity: GeneratedImageEntity) {
        generatedImageDao.deleteImage(entity.id)
        storageDao.deleteItem("img_${entity.id}")
        withContext(Dispatchers.IO) {
            File(entity.filePath).delete()
        }
    }

    // Storage Hub helpers
    suspend fun saveChatPhotoToStorage(bitmap: Bitmap, label: String): StorageItemEntity {
        val id = UUID.randomUUID().toString()
        val path = withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "storage_files").apply { mkdirs() }
            val file = File(dir, "foto_$id.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            file.absolutePath
        }
        val item = StorageItemEntity(
            id = id,
            name = label.ifBlank { "Foto_chat_${id.take(5)}.jpg" },
            category = "photo",
            source = "sent_chat",
            mimeType = "image/jpeg",
            filePath = path,
            sizeBytes = File(path).length(),
            summary = "Foto enviada no chat"
        )
        storageDao.upsertItem(item)
        return item
    }

    suspend fun saveDocumentToStorage(
        bytes: ByteArray,
        displayName: String,
        mimeType: String,
        source: String = "sent_chat",
        summary: String = ""
    ): StorageItemEntity {
        val id = UUID.randomUUID().toString()
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "arquivo_$id" }
        val path = withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "storage_files").apply { mkdirs() }
            val file = File(dir, "${id.take(6)}_$safeName")
            file.writeBytes(bytes)
            file.absolutePath
        }
        val isPdf = mimeType.contains("pdf", ignoreCase = true) || safeName.endsWith(".pdf", true)
        val isImage = mimeType.startsWith("image/", ignoreCase = true)
        val isAudio = mimeType.startsWith("audio/", ignoreCase = true) ||
            safeName.endsWith(".mp3", true) || safeName.endsWith(".wav", true) || safeName.endsWith(".m4a", true) || safeName.endsWith(".ogg", true)
        val isApk = mimeType.contains("android.package-archive", ignoreCase = true) || safeName.endsWith(".apk", true)
        val category = when {
            isPdf -> "pdf"
            isImage -> "photo"
            isAudio -> "audio"
            isApk -> "apk"
            else -> "doc"
        }
        val item = StorageItemEntity(
            id = id,
            name = displayName.ifBlank { safeName },
            category = category,
            source = source,
            mimeType = mimeType.ifBlank { "application/octet-stream" },
            filePath = path,
            sizeBytes = bytes.size.toLong(),
            summary = summary.ifBlank { "Enviado no chat" }
        )
        storageDao.upsertItem(item)
        return item
    }

    suspend fun saveTextAsStorageItem(
        fileName: String,
        content: String,
        category: String = "doc",
        source: String = "notes"
    ): StorageItemEntity {
        val id = UUID.randomUUID().toString()
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "nota_$id.md" }
        val path = withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "storage_files").apply { mkdirs() }
            val file = File(dir, safeName)
            file.writeText(content)
            file.absolutePath
        }
        val item = StorageItemEntity(
            id = id,
            name = fileName.ifBlank { safeName },
            category = category,
            source = source,
            mimeType = "text/markdown",
            filePath = path,
            sizeBytes = content.toByteArray().size.toLong(),
            summary = content.take(120)
        )
        storageDao.upsertItem(item)
        return item
    }

    suspend fun deleteStorageItem(item: StorageItemEntity) {
        storageDao.deleteItem(item.id)
        withContext(Dispatchers.IO) {
            File(item.filePath).delete()
        }
    }

    // Notion-style Notes
    suspend fun upsertNotePage(page: NotePageEntity) =
        notePageDao.upsertPage(page.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteNotePage(id: String) = notePageDao.deletePage(id)

    // Daily Automations
    suspend fun upsertAutomation(item: AutomationEntity) = automationDao.upsert(item)
    suspend fun deleteAutomation(id: String) = automationDao.delete(id)

    // Skills / Plugins
    suspend fun getEnabledSkills(): List<SkillEntity> = skillDao.getEnabledSkills()
    suspend fun upsertSkill(skill: SkillEntity) = skillDao.upsert(skill)
    suspend fun deleteSkill(id: String) = skillDao.delete(id)

    // Personal Memory
    suspend fun getRecentMemories(): List<MemoryEntity> = memoryDao.getRecentMemories()
    suspend fun upsertMemory(memory: MemoryEntity) = memoryDao.upsert(memory)
    suspend fun deleteMemory(id: String) = memoryDao.delete(id)

    suspend fun exportSessionMarkdown(session: ChatSessionEntity): String {
        val msgs = chatDao.getMessagesForSession(session.id)
        return buildString {
            appendLine("# ${session.title}")
            appendLine("Modo: ${session.mode} | Modelo: ${session.modelId}")
            appendLine()
            msgs.forEach { m ->
                val who = if (m.role == "user") "Você" else "opencode-poctek"
                appendLine("### $who")
                appendLine(m.content)
                appendLine()
            }
        }
    }
}
