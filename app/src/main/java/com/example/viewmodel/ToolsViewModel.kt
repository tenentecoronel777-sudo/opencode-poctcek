package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiEngine
import com.example.ai.GitHubRepoInfo
import com.example.ai.ProviderPreset
import com.example.ai.SkillPreset
import com.example.core.AutomationScheduler
import com.example.core.LocalServerStatus
import com.example.core.LocalStatusServer
import com.example.core.NotificationHelper
import com.example.core.PreferencesManager
import com.example.core.TerminalSandbox
import com.example.data.AgentActionEntity
import com.example.data.AutomationEntity
import com.example.data.DayTaskEntity
import com.example.data.GeneratedImageEntity
import com.example.data.MemoryEntity
import com.example.data.NotePageEntity
import com.example.data.OpenCodeRepository
import com.example.data.ProviderEntity
import com.example.data.SkillEntity
import com.example.data.StorageItemEntity
import com.example.data.WorkspaceFileEntity
import com.example.data.WorkspaceProjectEntity
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "ToolsViewModel"

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

sealed interface AgentPlanUiState {
    data object Idle : AgentPlanUiState
    data object Loading : AgentPlanUiState
    data class Error(val message: String) : AgentPlanUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ToolsViewModel(
    private val appContext: Context,
    private val repository: OpenCodeRepository,
    private val aiEngine: AiEngine,
    private val prefs: PreferencesManager,
    private val localServer: LocalStatusServer,
    private val terminal: TerminalSandbox
) : ViewModel() {

    // Image Studio
    val generatedImages: StateFlow<List<GeneratedImageEntity>> = repository.generatedImages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    fun generateImage(prompt: String, style: String, aspectRatio: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            try {
                val bitmap = aiEngine.generateImage(clean, style, aspectRatio)
                repository.saveGeneratedImage(bitmap, clean, style, aspectRatio)
                _imageGenState.value = ImageGenUiState.Success(bitmap, clean)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _imageGenState.value = ImageGenUiState.Error("A geração excedeu 60 segundos. Tente novamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageGenState.value = ImageGenUiState.Error(
                    e.localizedMessage ?: "Falha ao gerar imagem. Verifique sua cota ou plano Firebase Blaze."
                )
            }
        }
    }

    fun deleteGeneratedImage(entity: GeneratedImageEntity) {
        viewModelScope.launch { repository.deleteGeneratedImage(entity) }
    }

    // Day / Calendar Tasks
    val tasks: StateFlow<List<DayTaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addTask(title: String, notes: String, timeLabel: String, category: String, priority: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.upsertTask(
                DayTaskEntity(
                    id = UUID.randomUUID().toString(),
                    title = clean,
                    notes = notes.trim(),
                    timeLabel = timeLabel.ifBlank { "Hoje" },
                    category = category,
                    priority = priority
                )
            )
        }
    }

    fun toggleTask(task: DayTaskEntity) {
        viewModelScope.launch { repository.upsertTask(task.copy(isDone = !task.isDone)) }
    }

    fun deleteTask(task: DayTaskEntity) {
        viewModelScope.launch { repository.deleteTask(task.id) }
    }

    // Workspace & Projects
    val projects: StateFlow<List<WorkspaceProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fileCount: StateFlow<Int> = repository.fileCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _selectedProjectId = MutableStateFlow(prefs.state.value.activeProjectId)
    val selectedProjectId: StateFlow<String> = _selectedProjectId.asStateFlow()

    val workspaceFiles: StateFlow<List<WorkspaceFileEntity>> = _selectedProjectId
        .flatMapLatest { repository.observeFiles(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectProject(projectId: String) {
        _selectedProjectId.value = projectId
        prefs.setActiveProject(projectId)
    }

    fun createProject(name: String, description: String, language: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val proj = repository.createProject(name, description, language)
            selectProject(proj.id)
        }
    }

    fun deleteProject(project: WorkspaceProjectEntity) {
        viewModelScope.launch {
            repository.deleteProject(project.id)
            if (_selectedProjectId.value == project.id) {
                selectProject("default-pocket")
            }
        }
    }

    fun saveWorkspaceFile(path: String, content: String, language: String) {
        if (path.isBlank()) return
        viewModelScope.launch {
            repository.saveWorkspaceFile(_selectedProjectId.value, path, content, language)
        }
    }

    fun deleteWorkspaceFile(file: WorkspaceFileEntity) {
        viewModelScope.launch { repository.deleteWorkspaceFile(file) }
    }

    // Agent Actions
    val agentActions: StateFlow<List<AgentActionEntity>> = repository.agentActions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _agentPlanState = MutableStateFlow<AgentPlanUiState>(AgentPlanUiState.Idle)
    val agentPlanState: StateFlow<AgentPlanUiState> = _agentPlanState.asStateFlow()

    fun generateAgentAction(goal: String) {
        val clean = goal.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _agentPlanState.value = AgentPlanUiState.Loading
            try {
                val plan = aiEngine.planAgentAction(clean)
                val stepsJson = JSONArray().apply {
                    plan.steps.forEach { step ->
                        put(
                            JSONObject()
                                .put("label", step.label)
                                .put("detail", step.detail)
                                .put("done", false)
                        )
                    }
                }.toString()
                repository.upsertAgentAction(
                    AgentActionEntity(
                        id = UUID.randomUUID().toString(),
                        goal = clean,
                        title = plan.title,
                        targetUrl = plan.targetUrl,
                        summary = plan.summary,
                        stepsJson = stepsJson,
                        status = "Pronto"
                    )
                )
                _agentPlanState.value = AgentPlanUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Agent plan timed out", e)
                _agentPlanState.value = AgentPlanUiState.Error("Tempo esgotado ao planejar ação.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Agent plan failed", e)
                _agentPlanState.value = AgentPlanUiState.Error(
                    e.localizedMessage ?: "Falha ao planejar Agent Action."
                )
            }
        }
    }

    fun toggleAgentStep(action: AgentActionEntity, index: Int) {
        viewModelScope.launch {
            try {
                val arr = JSONArray(action.stepsJson)
                if (index in 0 until arr.length()) {
                    val item = arr.getJSONObject(index)
                    item.put("done", !item.optBoolean("done", false))
                }
                val allDone = (0 until arr.length()).all { arr.getJSONObject(it).optBoolean("done", false) }
                val anyDone = (0 until arr.length()).any { arr.getJSONObject(it).optBoolean("done", false) }
                val status = when {
                    allDone && arr.length() > 0 -> "Concluído"
                    anyDone -> "Em execução"
                    else -> "Pronto"
                }
                repository.upsertAgentAction(action.copy(stepsJson = arr.toString(), status = status))
            } catch (e: Exception) {
                Log.e(TAG, "Toggle step failed", e)
            }
        }
    }

    fun deleteAgentAction(action: AgentActionEntity) {
        viewModelScope.launch { repository.deleteAgentAction(action.id) }
    }

    // Providers & Models
    val providers: StateFlow<List<ProviderEntity>> = repository.providers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _testingProviderId = MutableStateFlow<String?>(null)
    val testingProviderId: StateFlow<String?> = _testingProviderId.asStateFlow()

    fun addOrUpdateProvider(
        id: String?,
        name: String,
        type: String,
        baseUrl: String,
        defaultModel: String,
        modelsCsv: String,
        apiKey: String
    ) {
        val pid = id ?: "custom_${System.currentTimeMillis()}"
        viewModelScope.launch {
            if (apiKey.isNotBlank()) {
                prefs.saveProviderApiKey(pid, apiKey)
            }
            val requiresKey = type != "termux_local" && type != "ollama"
            val hasKey = apiKey.isNotBlank() || prefs.hasProviderApiKey(pid)
            val entity = ProviderEntity(
                id = pid,
                name = name.trim(),
                type = type,
                baseUrl = baseUrl.trim(),
                defaultModel = defaultModel.trim(),
                modelsCsv = modelsCsv.ifBlank { defaultModel }.trim(),
                isBuiltIn = false,
                requiresApiKey = requiresKey,
                lastHealthStatus = if (requiresKey && !hasKey) "Falta chave" else "Pronto"
            )
            repository.upsertProvider(entity)
        }
    }

    fun deleteProvider(provider: ProviderEntity) {
        viewModelScope.launch {
            repository.deleteProvider(provider.id)
            prefs.deleteProviderApiKey(provider.id)
            if (prefs.state.value.activeProviderId == provider.id) {
                prefs.setActiveProviderAndModel("firebase_gemini", "gemini-4-hydrogen")
            }
        }
    }

    fun selectProviderModel(providerId: String, modelId: String) {
        prefs.setActiveProviderAndModel(providerId, modelId)
    }

    fun testProvider(provider: ProviderEntity) {
        viewModelScope.launch {
            _testingProviderId.value = provider.id
            val key = prefs.getProviderApiKey(provider.id)
            val result = aiEngine.testProviderHealth(provider, key)
            repository.upsertProvider(
                provider.copy(
                    lastHealthStatus = result,
                    lastCheckedAt = System.currentTimeMillis()
                )
            )
            _testingProviderId.value = null
        }
    }

    private val _syncingProviderId = MutableStateFlow<String?>(null)
    val syncingProviderId: StateFlow<String?> = _syncingProviderId.asStateFlow()

    fun syncProviderModels(
        provider: ProviderEntity,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            _syncingProviderId.value = provider.id
            try {
                val key = prefs.getProviderApiKey(provider.id)
                val liveModels = aiEngine.fetchAvailableModels(provider, key)
                if (liveModels.isEmpty()) {
                    onResult("Nenhum modelo listado por ${provider.name}.")
                } else {
                    val newDefault = if (liveModels.contains(provider.defaultModel)) {
                        provider.defaultModel
                    } else {
                        liveModels.first()
                    }
                    repository.upsertProvider(
                        provider.copy(
                            defaultModel = newDefault,
                            modelsCsv = liveModels.joinToString(","),
                            lastHealthStatus = "Online (${liveModels.size})",
                            lastCheckedAt = System.currentTimeMillis()
                        )
                    )
                    if (prefs.state.value.activeProviderId == provider.id) {
                        prefs.setActiveProviderAndModel(provider.id, newDefault)
                    }
                    onResult("${liveModels.size} modelos atualizados!")
                }
            } catch (e: Exception) {
                onResult(e.localizedMessage ?: "Erro ao atualizar modelos.")
            } finally {
                _syncingProviderId.value = null
            }
        }
    }

    // Local Status Server & Pairing
    val serverStatus: StateFlow<LocalServerStatus> = localServer.status

    fun toggleLocalServer(port: Int) {
        if (localServer.status.value.running) {
            localServer.stop()
        } else {
            prefs.setServerPort(port)
            localServer.start(
                port = port,
                pairingCode = prefs.state.value.pairingCode,
                activeModel = prefs.state.value.activeModelId
            )
        }
    }

    fun refreshLocalIp() = localServer.refreshIp()

    // One-tap Free Provider Preset
    fun addPresetProvider(preset: ProviderPreset, apiKey: String) {
        viewModelScope.launch {
            if (apiKey.isNotBlank()) {
                prefs.saveProviderApiKey(preset.id, apiKey)
            }
            val hasKey = apiKey.isNotBlank() || prefs.hasProviderApiKey(preset.id)
            val entity = ProviderEntity(
                id = preset.id,
                name = preset.name,
                type = preset.type,
                baseUrl = preset.baseUrl,
                defaultModel = preset.defaultModel,
                modelsCsv = preset.modelsCsv,
                isBuiltIn = false,
                requiresApiKey = preset.requiresApiKey,
                lastHealthStatus = if (preset.requiresApiKey && !hasKey) "Falta chave" else "Pronto"
            )
            repository.upsertProvider(entity)
            prefs.setActiveProviderAndModel(preset.id, preset.defaultModel)
        }
    }

    // Armazenamento (Storage Hub)
    val storageItems: StateFlow<List<StorageItemEntity>> = repository.storageItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storageCount: StateFlow<Int> = repository.storageCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun deleteStorageItem(item: StorageItemEntity) {
        viewModelScope.launch { repository.deleteStorageItem(item) }
    }

    fun saveNoteToStorage(page: NotePageEntity, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val md = buildString {
                appendLine("# ${page.emoji} ${page.title}")
                if (page.callout.isNotBlank()) {
                    appendLine("> ${page.callout}")
                    appendLine()
                }
                if (page.content.isNotBlank()) {
                    appendLine(page.content)
                    appendLine()
                }
                if (page.codeBlock.isNotBlank()) {
                    appendLine("```")
                    appendLine(page.codeBlock)
                    appendLine("```")
                }
            }
            val fileName = "${page.title.take(28).ifBlank { "nota" }}.md"
            repository.saveTextAsStorageItem(fileName, md, category = "doc", source = "notes")
            onDone(fileName)
        }
    }

    // Notion-style Notes
    val notePages: StateFlow<List<NotePageEntity>> = repository.notePages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _noteAiBusy = MutableStateFlow(false)
    val noteAiBusy: StateFlow<Boolean> = _noteAiBusy.asStateFlow()

    fun upsertNotePage(page: NotePageEntity) {
        viewModelScope.launch { repository.upsertNotePage(page) }
    }

    fun deleteNotePage(id: String) {
        viewModelScope.launch { repository.deleteNotePage(id) }
    }

    fun runNoteAi(instruction: String, sourceText: String, onResult: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _noteAiBusy.value = true
            try {
                val reply = aiEngine.runQuickAiHelper(instruction, sourceText)
                onResult(reply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Falha ao usar IA na nota.")
            } finally {
                _noteAiBusy.value = false
            }
        }
    }

    // GitHub real public API integration
    private val _githubRepos = MutableStateFlow<List<GitHubRepoInfo>>(emptyList())
    val githubRepos: StateFlow<List<GitHubRepoInfo>> = _githubRepos.asStateFlow()

    private val _githubLoading = MutableStateFlow(false)
    val githubLoading: StateFlow<Boolean> = _githubLoading.asStateFlow()

    private val _githubError = MutableStateFlow<String?>(null)
    val githubError: StateFlow<String?> = _githubError.asStateFlow()

    fun fetchGitHubRepos(username: String, token: String) {
        val clean = username.trim()
        if (clean.isEmpty()) {
            _githubError.value = "Digite seu usuário do GitHub."
            return
        }
        prefs.saveGithubUsername(clean)
        if (token.isNotBlank()) prefs.saveGithubToken(token)
        viewModelScope.launch {
            _githubLoading.value = true
            _githubError.value = null
            try {
                val effectiveToken = token.ifBlank { prefs.getGithubToken() }
                _githubRepos.value = aiEngine.fetchGitHubRepos(clean, effectiveToken)
            } catch (e: Exception) {
                _githubError.value = e.localizedMessage ?: "Erro ao conectar ao GitHub."
            } finally {
                _githubLoading.value = false
            }
        }
    }

    // Daily Automations
    val automations: StateFlow<List<AutomationEntity>> = repository.automations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addAutomation(title: String, description: String, hour: Int, minute: Int, actionType: String, promptText: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val id = UUID.randomUUID().toString()
        val item = AutomationEntity(
            id = id,
            title = clean,
            description = description.trim(),
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            actionType = actionType,
            promptText = promptText.trim(),
            enabled = true
        )
        viewModelScope.launch {
            repository.upsertAutomation(item)
            AutomationScheduler.scheduleDaily(
                appContext,
                item.id,
                item.hour,
                item.minute,
                item.title,
                item.description.ifBlank { item.promptText.ifBlank { "Sua automação diária disparou!" } }
            )
        }
    }

    fun toggleAutomation(item: AutomationEntity) {
        val updated = item.copy(enabled = !item.enabled)
        viewModelScope.launch {
            repository.upsertAutomation(updated)
            if (updated.enabled) {
                AutomationScheduler.scheduleDaily(
                    appContext,
                    updated.id,
                    updated.hour,
                    updated.minute,
                    updated.title,
                    updated.description.ifBlank { updated.promptText.ifBlank { "Sua automação diária disparou!" } }
                )
            } else {
                AutomationScheduler.cancel(appContext, updated.id)
            }
        }
    }

    fun testAutomationNow(item: AutomationEntity): Boolean {
        return NotificationHelper.sendNotification(
            appContext,
            item.title,
            item.description.ifBlank { item.promptText.ifBlank { "Automação executada agora!" } },
            item.id.hashCode()
        )
    }

    fun deleteAutomation(item: AutomationEntity) {
        viewModelScope.launch {
            AutomationScheduler.cancel(appContext, item.id)
            repository.deleteAutomation(item.id)
        }
    }

    // Skills / Plugins (GitHub & curated presets)
    val skills: StateFlow<List<SkillEntity>> = repository.skills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _installingSkillId = MutableStateFlow<String?>(null)
    val installingSkillId: StateFlow<String?> = _installingSkillId.asStateFlow()

    fun installPresetSkill(preset: SkillPreset, onDone: (SkillEntity) -> Unit) {
        viewModelScope.launch {
            _installingSkillId.value = preset.id
            kotlinx.coroutines.delay(450)
            val entity = SkillEntity(
                id = preset.id,
                name = preset.name,
                repoUrl = preset.repoUrl,
                author = preset.author,
                description = preset.description,
                howToUse = preset.howToUse,
                category = preset.category,
                instructions = preset.instructions,
                enabled = true,
                isVerified = true
            )
            repository.upsertSkill(entity)
            _installingSkillId.value = null
            onDone(entity)
        }
    }

    fun installSkillFromGitHub(
        repoOrUrl: String,
        onSuccess: (SkillEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val clean = repoOrUrl.trim()
        if (clean.isEmpty()) {
            onError("Cole um repositório (ex: usuario/repo).")
            return
        }
        viewModelScope.launch {
            _installingSkillId.value = "github_custom"
            try {
                val (resolvedUrl, content) = aiEngine.fetchGitHubSkillDoc(clean)
                val shortName = clean
                    .removePrefix("https://github.com/")
                    .removePrefix("http://github.com/")
                    .trimEnd('/')
                    .substringAfterLast("/")
                    .ifBlank { "Skill GitHub" }
                val firstDesc = content.lines()
                    .map { it.trim().removePrefix("#").trim() }
                    .firstOrNull { it.length > 15 && !it.startsWith("!") && !it.startsWith("[") }
                    .orEmpty()
                    .take(160)
                    .ifBlank { "Habilidade importada do GitHub." }
                val entity = SkillEntity(
                    id = "gh_${shortName}_${System.currentTimeMillis() % 10000}",
                    name = shortName,
                    repoUrl = resolvedUrl,
                    author = clean.removePrefix("https://github.com/").substringBefore("/").ifBlank { "GitHub" },
                    description = firstDesc,
                    howToUse = "Ative esta skill e mencione o assunto no Chat — ela entra automaticamente nas instruções da IA.",
                    category = "GitHub",
                    instructions = content.take(1800),
                    enabled = true,
                    isVerified = true
                )
                repository.upsertSkill(entity)
                onSuccess(entity)
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Falha ao instalar skill do GitHub.")
            } finally {
                _installingSkillId.value = null
            }
        }
    }

    fun toggleSkill(skill: SkillEntity) {
        viewModelScope.launch {
            repository.upsertSkill(skill.copy(enabled = !skill.enabled))
        }
    }

    fun deleteSkill(skill: SkillEntity) {
        viewModelScope.launch {
            repository.deleteSkill(skill.id)
        }
    }

    // Personal Memory
    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addMemory(category: String, content: String) {
        val clean = content.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.upsertMemory(
                MemoryEntity(
                    id = UUID.randomUUID().toString(),
                    category = category,
                    content = clean,
                    source = "manual"
                )
            )
        }
    }

    fun deleteMemory(memory: MemoryEntity) {
        viewModelScope.launch { repository.deleteMemory(memory.id) }
    }

    // Sandboxed Phone Terminal & Folders
    private var currentTerminalDir: File = terminal.rootDir

    private val _terminalPath = MutableStateFlow(terminal.relativePath(currentTerminalDir))
    val terminalPath: StateFlow<String> = _terminalPath.asStateFlow()

    private val _terminalFolders = MutableStateFlow(terminal.listFolders())
    val terminalFolders: StateFlow<List<String>> = _terminalFolders.asStateFlow()

    private val _terminalLog = MutableStateFlow(
        listOf(
            "Terminal opencode-poctek pronto (workspace seguro no celular).",
            "Digite 'help' para ver comandos ou peça para a IA usar o terminal."
        )
    )
    val terminalLog: StateFlow<List<String>> = _terminalLog.asStateFlow()

    private val _terminalAiBusy = MutableStateFlow(false)
    val terminalAiBusy: StateFlow<Boolean> = _terminalAiBusy.asStateFlow()

    fun refreshTerminalFolders() {
        _terminalFolders.value = terminal.listFolders()
        _terminalPath.value = terminal.relativePath(currentTerminalDir)
    }

    fun runTerminalCommand(cmd: String) {
        val clean = cmd.trim()
        if (clean.isEmpty()) return
        val res = terminal.execute(clean, currentTerminalDir)
        currentTerminalDir = res.newDir
        _terminalPath.value = terminal.relativePath(currentTerminalDir)
        _terminalFolders.value = terminal.listFolders()
        if (res.clearRequested) {
            _terminalLog.value = listOf("Terminal limpo.")
        } else {
            val next = _terminalLog.value + listOf("$ $clean") + if (res.output.isNotBlank()) listOf(res.output) else emptyList()
            _terminalLog.value = next.takeLast(120)
        }
    }

    fun openTerminalFolder(folderName: String) {
        runTerminalCommand(if (folderName == "~") "cd ~" else "cd $folderName")
    }

    fun createTerminalFolder(name: String) {
        val safe = name.trim().replace(Regex("[^a-zA-Z0-9_-]"), "-")
        if (safe.isNotEmpty()) runTerminalCommand("mkdir $safe")
    }

    fun askAiToUseTerminal(goal: String, onDone: (String) -> Unit) {
        val clean = goal.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _terminalAiBusy.value = true
            val listing = terminal.execute("ls", currentTerminalDir).output
            _terminalLog.value = (_terminalLog.value + "🤖 IA planejando: $clean").takeLast(120)
            try {
                val commands = aiEngine.planTerminalCommands(clean, terminal.relativePath(currentTerminalDir), listing)
                if (commands.isEmpty()) {
                    _terminalLog.value = (_terminalLog.value + "🤖 Nenhum comando seguro gerado.").takeLast(120)
                    onDone("Nenhum comando gerado")
                } else {
                    commands.forEach { cmd ->
                        runTerminalCommand(cmd)
                    }
                    onDone("${commands.size} comando(s) executado(s)!")
                }
            } catch (e: Exception) {
                _terminalLog.value = (_terminalLog.value + "erro IA: ${e.localizedMessage}").takeLast(120)
                onDone("Erro ao usar IA no terminal")
            } finally {
                _terminalAiBusy.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        localServer.stop()
    }

    companion object {
        fun provideFactory(
            appContext: Context,
            repository: OpenCodeRepository,
            aiEngine: AiEngine,
            prefs: PreferencesManager,
            localServer: LocalStatusServer,
            terminal: TerminalSandbox
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ToolsViewModel(appContext, repository, aiEngine, prefs, localServer, terminal) as T
            }
        }
    }
}
