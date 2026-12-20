package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiEngine
import com.example.ai.AssistantMode
import com.example.ai.AutoModelRouter
import com.example.core.PreferencesManager
import com.example.data.ChatMessageEntity
import com.example.data.ChatSessionEntity
import com.example.data.MemoryEntity
import com.example.data.OpenCodeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "ChatViewModel"

sealed interface ChatStreamState {
    data object Idle : ChatStreamState
    data class Thinking(val steps: List<String>) : ChatStreamState
    data class Streaming(val partialText: String, val steps: List<String>, val modelLabel: String = "") : ChatStreamState
    data class Error(val message: String) : ChatStreamState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    private val repository: OpenCodeRepository,
    private val aiEngine: AiEngine,
    private val prefs: PreferencesManager
) : ViewModel() {

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    val sessions: StateFlow<List<ChatSessionEntity>> = repository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalTokens: StateFlow<Int> = repository.totalTokens
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val messages: StateFlow<List<ChatMessageEntity>> = _activeSessionId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _streamState = MutableStateFlow<ChatStreamState>(ChatStreamState.Idle)
    val streamState: StateFlow<ChatStreamState> = _streamState.asStateFlow()

    private var streamJob: Job? = null
    private var lastPartialText: String = ""
    private var lastThoughtSteps: List<String> = emptyList()
    private var lastUsedModelLabel: String = ""
    private var lastStreamSessionId: String? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
        }
    }

    fun selectSession(sessionId: String) {
        _activeSessionId.value = sessionId
        _streamState.value = ChatStreamState.Idle
        viewModelScope.launch {
            val session = repository.getSession(sessionId)
            if (session != null) {
                prefs.setActiveMode(session.mode)
            }
        }
    }

    fun startNewSession() {
        _activeSessionId.value = null
        _streamState.value = ChatStreamState.Idle
    }

    fun setMode(mode: AssistantMode) {
        prefs.setActiveMode(mode.id)
        val sid = _activeSessionId.value ?: return
        viewModelScope.launch {
            val s = repository.getSession(sid) ?: return@launch
            repository.updateSession(s.copy(mode = mode.id, updatedAt = System.currentTimeMillis()))
        }
    }

    fun sendMessage(
        prompt: String,
        attachedImage: Bitmap? = null,
        attachedDocName: String? = null,
        attachedDocBytes: ByteArray? = null,
        attachedDocMime: String? = null,
        attachedDocCategory: String = "",
        attachedDocTextPreview: String? = null,
        onReplyFinished: ((String) -> Unit)? = null,
        onMemoryLearned: ((String) -> Unit)? = null
    ) {
        val clean = prompt.trim()
        if (clean.isEmpty() && attachedImage == null && attachedDocBytes == null) return
        if (_streamState.value is ChatStreamState.Thinking || _streamState.value is ChatStreamState.Streaming) return

        val category = when {
            attachedImage != null -> "photo"
            attachedDocCategory.isNotBlank() -> attachedDocCategory
            attachedDocName?.endsWith(".pdf", true) == true -> "pdf"
            attachedDocName?.endsWith(".apk", true) == true -> "apk"
            attachedDocMime?.startsWith("audio/", true) == true -> "audio"
            attachedDocName != null -> "doc"
            else -> ""
        }
        val basePrompt = when {
            clean.isNotEmpty() -> clean
            category == "apk" -> "Recebi o arquivo APK: ${attachedDocName ?: "app.apk"}. Explique com segurança o que verificar antes de instalar um APK no Android."
            category == "audio" -> "Anexei o áudio: ${attachedDocName ?: "audio"}. Como posso trabalhar com ele?"
            attachedDocName != null -> "Analise este arquivo ($attachedDocName)."
            else -> "Analise esta imagem em detalhes."
        }
        val effectivePrompt = if (!attachedDocTextPreview.isNullOrBlank()) {
            "$basePrompt\n\n[Arquivo anexado: ${attachedDocName ?: "documento"}]\n${attachedDocTextPreview.take(4000)}"
        } else if (attachedDocName != null) {
            "$basePrompt\n\n[Arquivo anexado ($category): $attachedDocName]"
        } else {
            basePrompt
        }

        val userDisplayContent = if (attachedDocName != null && clean.isNotEmpty()) {
            clean
        } else {
            basePrompt
        }

        executePromptFlow(
            saveUserMessage = true,
            userDisplayContent = userDisplayContent,
            effectivePrompt = effectivePrompt,
            attachedImage = attachedImage,
            attachedDocName = attachedDocName,
            attachedDocBytes = attachedDocBytes,
            attachedDocMime = attachedDocMime,
            attachmentCategory = category,
            onReplyFinished = onReplyFinished,
            onMemoryLearned = onMemoryLearned
        )
    }

    fun regenerateReply(
        targetMessage: ChatMessageEntity,
        onReplyFinished: ((String) -> Unit)? = null
    ) {
        if (_streamState.value is ChatStreamState.Thinking || _streamState.value is ChatStreamState.Streaming) return
        val sid = _activeSessionId.value ?: return
        viewModelScope.launch {
            val all = repository.getMessages(sid)
            val idx = all.indexOfFirst { it.id == targetMessage.id }
            val previousUser = if (idx > 0) {
                all.subList(0, idx).lastOrNull { it.role == "user" }
            } else {
                all.lastOrNull { it.role == "user" }
            } ?: return@launch

            repository.deleteMessageById(targetMessage.id)
            executePromptFlow(
                saveUserMessage = false,
                userDisplayContent = previousUser.content,
                effectivePrompt = previousUser.content,
                attachedImage = null,
                attachedDocName = null,
                attachedDocBytes = null,
                attachedDocMime = null,
                attachmentCategory = "",
                onReplyFinished = onReplyFinished,
                onMemoryLearned = null
            )
        }
    }

    private fun executePromptFlow(
        saveUserMessage: Boolean,
        userDisplayContent: String,
        effectivePrompt: String,
        attachedImage: Bitmap?,
        attachedDocName: String?,
        attachedDocBytes: ByteArray?,
        attachedDocMime: String?,
        attachmentCategory: String,
        onReplyFinished: ((String) -> Unit)?,
        onMemoryLearned: ((String) -> Unit)?
    ) {
        val prefState = prefs.state.value
        val mode = AssistantMode.fromId(prefState.activeMode)

        lastPartialText = ""
        lastThoughtSteps = listOf("Lendo sua mensagem...")
        lastUsedModelLabel = ""
        _streamState.value = ChatStreamState.Thinking(lastThoughtSteps)

        streamJob = viewModelScope.launch {
            try {
                if (attachedImage != null) {
                    repository.saveChatPhotoToStorage(attachedImage, "Foto_${System.currentTimeMillis() % 10000}.jpg")
                }
                if (attachedDocBytes != null && attachedDocName != null) {
                    repository.saveDocumentToStorage(
                        bytes = attachedDocBytes,
                        displayName = attachedDocName,
                        mimeType = attachedDocMime ?: "application/octet-stream",
                        source = "sent_chat",
                        summary = userDisplayContent.take(80).ifBlank { "Enviado no chat" }
                    )
                }

                val sid = _activeSessionId.value ?: repository.createSession(
                    title = "Nova conversa",
                    mode = mode.id,
                    modelId = prefState.activeModelId,
                    providerId = prefState.activeProviderId
                ).id.also { _activeSessionId.value = it }
                lastStreamSessionId = sid

                val historyBefore = repository.getMessages(sid)
                if (saveUserMessage) {
                    repository.addMessage(
                        sessionId = sid,
                        role = "user",
                        content = userDisplayContent,
                        hasImage = attachedImage != null,
                        attachmentCategory = attachmentCategory,
                        attachmentName = attachedDocName.orEmpty()
                    )
                }

                val steps = mutableListOf("Lendo sua mensagem (${mode.label})...")

                // Build Memory + Skills context
                val memories = repository.getRecentMemories()
                val enabledSkills = repository.getEnabledSkills()
                val extraContext = buildString {
                    if (prefState.userName.isNotBlank()) {
                        appendLine("O nome do usuário é ${prefState.userName}.")
                    }
                    if (memories.isNotEmpty()) {
                        appendLine("Memória sobre o usuário:")
                        memories.take(15).forEach { m ->
                            appendLine("- [${m.category}] ${m.content}")
                        }
                    }
                    if (enabledSkills.isNotEmpty()) {
                        appendLine("\nHabilidades/Skills ativas:")
                        enabledSkills.forEach { s ->
                            appendLine("- ${s.name}: ${s.instructions.take(600)}")
                        }
                    }
                }
                if (memories.isNotEmpty() || prefState.userName.isNotBlank()) {
                    steps.add("Consultando memória (${memories.size} lembrança${if (memories.size == 1) "" else "s"})...")
                }
                if (enabledSkills.isNotEmpty()) {
                    steps.add("Usando ${enabledSkills.size} skill(s) ativa(s)...")
                }

                // Auto-route best AI model if enabled
                val allProviders = repository.providers.first()
                val chosenProviderId: String
                val chosenModelId: String
                val modelLabel: String
                if (prefState.autoRouteModel) {
                    val decision = AutoModelRouter.chooseBestModel(
                        prompt = effectivePrompt,
                        mode = mode,
                        hasImage = attachedImage != null,
                        hasDoc = attachedDocName != null,
                        currentProviderId = prefState.activeProviderId,
                        currentModelId = prefState.activeModelId,
                        providers = allProviders,
                        hasApiKeyFor = prefs::hasProviderApiKey
                    )
                    chosenProviderId = decision.providerId
                    chosenModelId = decision.modelId
                    modelLabel = decision.displayLabel
                    steps.add("IA Auto: ${decision.displayLabel} — ${decision.reason}")
                } else {
                    chosenProviderId = prefState.activeProviderId
                    chosenModelId = prefState.activeModelId
                    val pName = allProviders.firstOrNull { it.id == chosenProviderId }?.name ?: "Gemini"
                    modelLabel = "$pName · ${chosenModelId.substringAfterLast("/")}"
                    steps.add("Usando modelo escolhido: $modelLabel")
                }

                steps.add("Conectando e pensando na resposta...")
                lastThoughtSteps = steps.toList()
                lastUsedModelLabel = modelLabel
                _streamState.value = ChatStreamState.Thinking(lastThoughtSteps)

                // Lightweight local auto-memory extraction
                if (saveUserMessage && prefState.memoryAutoLearn) {
                    val learned = tryExtractMemory(userDisplayContent)
                    if (learned != null) {
                        val exists = memories.any { it.content.equals(learned.second, ignoreCase = true) }
                        if (!exists) {
                            repository.upsertMemory(
                                MemoryEntity(
                                    id = UUID.randomUUID().toString(),
                                    category = learned.first,
                                    content = learned.second,
                                    source = "auto_chat"
                                )
                            )
                            onMemoryLearned?.invoke(learned.second)
                        }
                    }
                }

                val provider = repository.getProvider(chosenProviderId)
                val customKey = prefs.getProviderApiKey(chosenProviderId)

                val (fullReply, usedModel) = aiEngine.streamChat(
                    mode = mode,
                    selectedModelId = chosenModelId,
                    provider = provider,
                    customApiKey = customKey,
                    history = historyBefore,
                    userPrompt = effectivePrompt,
                    attachedImage = attachedImage,
                    extraSystemContext = extraContext,
                    onDelta = { partial ->
                        lastPartialText = partial
                        _streamState.value = ChatStreamState.Streaming(
                            partialText = partial,
                            steps = lastThoughtSteps,
                            modelLabel = modelLabel
                        )
                    }
                )

                val finalSteps = (steps + "Resposta concluída ✓").joinToString("\n")
                if (fullReply.isNotBlank()) {
                    repository.addMessage(
                        sessionId = sid,
                        role = "model",
                        content = fullReply,
                        modelUsed = usedModel,
                        thoughtTrace = finalSteps
                    )
                    lastPartialText = ""
                    _streamState.value = ChatStreamState.Idle
                    onReplyFinished?.invoke(fullReply)
                } else {
                    _streamState.value = ChatStreamState.Error("O modelo retornou uma resposta vazia.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _streamState.value = ChatStreamState.Error("Tempo esgotado. Tente novamente.")
            } catch (e: CancellationException) {
                // Save partial interrupted reply cleanly so user sees the interrupted visual badge
                val sid = lastStreamSessionId
                val partial = lastPartialText.trim()
                if (sid != null) {
                    val savedText = if (partial.isNotEmpty()) partial else "Resposta interrompida antes de começar."
                    val trace = (lastThoughtSteps + "Interrompida pelo usuário").joinToString("\n")
                    kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                        repository.addMessage(
                            sessionId = sid,
                            role = "model",
                            content = savedText,
                            modelUsed = lastUsedModelLabel,
                            isInterrupted = true,
                            thoughtTrace = trace
                        )
                    }
                }
                lastPartialText = ""
                _streamState.value = ChatStreamState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _streamState.value = ChatStreamState.Error(
                    e.localizedMessage ?: "Falha ao gerar resposta."
                )
            }
        }
    }

    private fun tryExtractMemory(text: String): Pair<String, String>? {
        val patterns = listOf(
            Regex("""(?:meu nome é|me chamo|pode me chamar de)\s+([A-Za-zÀ-ÿ0-9\s]{2,30})""", RegexOption.IGNORE_CASE) to "Sobre mim",
            Regex("""(?:eu gosto de|adoro|prefiro)\s+([A-Za-zÀ-ÿ0-9,\s]{3,45})""", RegexOption.IGNORE_CASE) to "Preferência",
            Regex("""(?:estou criando|meu projeto é|estou fazendo um)\s+([A-Za-zÀ-ÿ0-9\s-]{3,50})""", RegexOption.IGNORE_CASE) to "Projeto",
            Regex("""(?:trabalho com|sou)\s+([A-Za-zÀ-ÿ0-9\s]{3,40})""", RegexOption.IGNORE_CASE) to "Sobre mim"
        )
        for ((regex, cat) in patterns) {
            val match = regex.find(text)
            if (match != null) {
                val value = match.groupValues.getOrNull(1)?.trim()?.trimEnd('.', ',', '!', '?').orEmpty()
                if (value.length >= 3) {
                    if (cat == "Sobre mim" && text.contains("nome", true)) {
                        prefs.setUserName(value.split(" ").first())
                    }
                    return cat to match.value.trim().trimEnd('.', ',', '!', '?').replaceFirstChar { it.uppercase() }
                }
            }
        }
        return null
    }

    fun stopStreaming() {
        streamJob?.cancel()
        streamJob = null
    }

    fun dismissError() {
        if (_streamState.value is ChatStreamState.Error) {
            _streamState.value = ChatStreamState.Idle
        }
    }

    fun togglePin(session: ChatSessionEntity) {
        viewModelScope.launch {
            repository.updateSession(session.copy(isPinned = !session.isPinned))
        }
    }

    fun pinSelectedSessions(ids: Set<String>, pin: Boolean) {
        viewModelScope.launch {
            sessions.value.filter { it.id in ids }.forEach { s ->
                repository.updateSession(s.copy(isPinned = pin))
            }
        }
    }

    fun deleteSelectedSessions(ids: Set<String>) {
        viewModelScope.launch {
            ids.forEach { id ->
                repository.deleteSession(id)
                if (_activeSessionId.value == id) _activeSessionId.value = null
            }
        }
    }

    fun renameSession(session: ChatSessionEntity, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updateSession(session.copy(title = clean, updatedAt = System.currentTimeMillis()))
        }
    }

    fun duplicateSession(session: ChatSessionEntity) {
        viewModelScope.launch {
            repository.duplicateSession(session.id)
        }
    }

    fun deleteSession(session: ChatSessionEntity) {
        viewModelScope.launch {
            repository.deleteSession(session.id)
            if (_activeSessionId.value == session.id) {
                _activeSessionId.value = null
            }
        }
    }

    fun clearActiveSession() {
        val sid = _activeSessionId.value ?: return
        viewModelScope.launch {
            repository.clearSessionMessages(sid)
        }
    }

    suspend fun exportMarkdown(session: ChatSessionEntity): String =
        repository.exportSessionMarkdown(session)

    fun saveCodeSnippetToWorkspace(code: String, language: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val ext = when (language.lowercase()) {
                "kotlin", "kt" -> "kt"
                "json" -> "json"
                "python", "py" -> "py"
                "javascript", "js" -> "js"
                "typescript", "ts" -> "ts"
                "html" -> "html"
                "css" -> "css"
                "xml" -> "xml"
                "bash", "sh" -> "sh"
                "markdown", "md" -> "md"
                else -> "txt"
            }
            val fileName = "snippet_${System.currentTimeMillis() % 10000}.$ext"
            repository.saveWorkspaceFile(
                projectId = prefs.state.value.activeProjectId,
                path = fileName,
                content = code,
                language = ext
            )
            onDone(fileName)
        }
    }

    fun switchToBuiltInGemini() {
        prefs.setActiveProviderAndModel("firebase_gemini", "gemini-4-hydrogen")
        dismissError()
    }

    fun saveReplyAsNote(content: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val title = content.lines()
                .firstOrNull { it.isNotBlank() }
                ?.replace(Regex("[#*`]"), "")
                ?.trim()
                ?.take(36)
                .orEmpty()
                .ifBlank { "Nota do Chat" }
            repository.upsertNotePage(
                com.example.data.NotePageEntity(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    emoji = "💬",
                    tag = "Pessoal",
                    content = content
                )
            )
            onDone(title)
        }
    }

    override fun onCleared() {
        super.onCleared()
        streamJob?.cancel()
    }

    companion object {
        fun provideFactory(
            repository: OpenCodeRepository,
            aiEngine: AiEngine,
            prefs: PreferencesManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ChatViewModel(repository, aiEngine, prefs) as T
            }
        }
    }
}
