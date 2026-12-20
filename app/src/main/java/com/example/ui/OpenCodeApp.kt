package com.example.ui

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.NotificationHelper
import com.example.core.PreferencesManager
import com.example.ui.screens.AgentActionsScreen
import com.example.ui.screens.AutomationsScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DayScreen
import com.example.ui.screens.ImageGenScreen
import com.example.ui.screens.IntegrationsScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.NotionNotesScreen
import com.example.ui.screens.ProvidersScreen
import com.example.ui.screens.ServerPairingScreen
import com.example.ui.screens.SessionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SkillsScreen
import com.example.ui.screens.StorageScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.ChatViewModel
import com.example.viewmodel.ToolsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class BottomTab(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomTab("tab_chat", "Chat", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_tab_chat"),
    BottomTab("tab_sessions", "Conversas", Icons.Filled.Forum, Icons.Outlined.Forum, "nav_tab_sessions"),
    BottomTab("tab_storage", "Arquivos", Icons.Filled.Folder, Icons.Outlined.FolderOpen, "nav_tab_storage"),
    BottomTab("tab_tools", "Extras", Icons.Filled.Apps, Icons.Outlined.Apps, "nav_tab_tools"),
    BottomTab("tab_settings", "Ajustes", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_tab_settings")
)

private data class PopupBannerData(val title: String, val message: String)

@Composable
fun OpenCodeApp(
    prefsManager: PreferencesManager,
    chatViewModel: ChatViewModel,
    toolsViewModel: ToolsViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Animated loading / splash screen shown on every launch
    var showSplash by remember { mutableStateOf(true) }
    var popupBanner by remember { mutableStateOf<PopupBannerData?>(null) }

    LaunchedEffect(Unit) {
        delay(1350)
        showSplash = false
    }
    LaunchedEffect(popupBanner) {
        if (popupBanner != null) {
            delay(3000)
            popupBanner = null
        }
    }

    val prefs by prefsManager.state.collectAsStateWithLifecycle()
    val sessions by chatViewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by chatViewModel.activeSessionId.collectAsStateWithLifecycle()
    val messages by chatViewModel.messages.collectAsStateWithLifecycle()
    val streamState by chatViewModel.streamState.collectAsStateWithLifecycle()

    val generatedImages by toolsViewModel.generatedImages.collectAsStateWithLifecycle()
    val imageGenState by toolsViewModel.imageGenState.collectAsStateWithLifecycle()
    val tasks by toolsViewModel.tasks.collectAsStateWithLifecycle()
    val projects by toolsViewModel.projects.collectAsStateWithLifecycle()
    val selectedProjectId by toolsViewModel.selectedProjectId.collectAsStateWithLifecycle()
    val workspaceFiles by toolsViewModel.workspaceFiles.collectAsStateWithLifecycle()
    val fileCount by toolsViewModel.fileCount.collectAsStateWithLifecycle()
    val agentActions by toolsViewModel.agentActions.collectAsStateWithLifecycle()
    val agentPlanState by toolsViewModel.agentPlanState.collectAsStateWithLifecycle()
    val providers by toolsViewModel.providers.collectAsStateWithLifecycle()
    val testingProviderId by toolsViewModel.testingProviderId.collectAsStateWithLifecycle()
    val syncingProviderId by toolsViewModel.syncingProviderId.collectAsStateWithLifecycle()
    val serverStatus by toolsViewModel.serverStatus.collectAsStateWithLifecycle()
    val storageItems by toolsViewModel.storageItems.collectAsStateWithLifecycle()
    val notePages by toolsViewModel.notePages.collectAsStateWithLifecycle()
    val noteAiBusy by toolsViewModel.noteAiBusy.collectAsStateWithLifecycle()
    val githubRepos by toolsViewModel.githubRepos.collectAsStateWithLifecycle()
    val githubLoading by toolsViewModel.githubLoading.collectAsStateWithLifecycle()
    val githubError by toolsViewModel.githubError.collectAsStateWithLifecycle()
    val automations by toolsViewModel.automations.collectAsStateWithLifecycle()
    val skills by toolsViewModel.skills.collectAsStateWithLifecycle()
    val installingSkillId by toolsViewModel.installingSkillId.collectAsStateWithLifecycle()
    val memories by toolsViewModel.memories.collectAsStateWithLifecycle()
    val terminalPath by toolsViewModel.terminalPath.collectAsStateWithLifecycle()
    val terminalFolders by toolsViewModel.terminalFolders.collectAsStateWithLifecycle()
    val terminalLog by toolsViewModel.terminalLog.collectAsStateWithLifecycle()
    val terminalAiBusy by toolsViewModel.terminalAiBusy.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf("tab_chat") }
    var activeTool by remember { mutableStateOf<String?>(null) }
    var browserUrl by remember { mutableStateOf("https://kotlinlang.org/docs/home.html") }
    var chatDraft by remember { mutableStateOf("") }

    fun showSnackbar(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun showPopup(title: String, message: String) {
        popupBanner = PopupBannerData(title, message)
    }

    val activeProviderName = remember(providers, prefs.activeProviderId) {
        providers.firstOrNull { it.id == prefs.activeProviderId }?.name ?: "Gemini"
    }

    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.systemBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (activeTool == null && !isImeVisible) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        bottomTabs.forEach { tab ->
                            val selected = currentTab == tab.id
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab.id },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                val routeKey = activeTool ?: currentTab
                AnimatedContent(
                    targetState = routeKey,
                    transitionSpec = {
                        val enteringTool = targetState.startsWith("tool_")
                        if (enteringTool) {
                            (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(tween(200)) { -it / 6 } + fadeOut(tween(150)))
                        } else {
                            (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { -it / 10 }) togetherWith
                                (fadeOut(tween(160)) + slideOutHorizontally(tween(180)) { it / 10 })
                        }
                    },
                    label = "screen_route"
                ) { route ->
                    when (route) {
                        "tab_chat" -> ChatScreen(
                            prefs = prefs,
                            providerDisplayName = activeProviderName,
                            messages = messages,
                            streamState = streamState,
                            initialDraft = chatDraft,
                            onDraftConsumed = { chatDraft = "" },
                            onOpenDrawer = { activeTool = "tool_providers" },
                            onToggleAutoRoute = prefsManager::setAutoRouteModel,
                            onNewChat = { chatViewModel.startNewSession() },
                            onClearChat = {
                                chatViewModel.clearActiveSession()
                                showSnackbar("Conversa limpa")
                            },
                            onSelectMode = { chatViewModel.setMode(it) },
                            onSendMessage = { text, bitmap, doc, onFinished ->
                                chatViewModel.sendMessage(
                                    prompt = text,
                                    attachedImage = bitmap,
                                    attachedDocName = doc?.name,
                                    attachedDocBytes = doc?.bytes,
                                    attachedDocMime = doc?.mimeType,
                                    attachedDocCategory = doc?.category.orEmpty(),
                                    attachedDocTextPreview = doc?.textPreview,
                                    onReplyFinished = { reply ->
                                        onFinished?.invoke(reply)
                                        if (prefs.notificationsEnabled) {
                                            NotificationHelper.sendNotification(
                                                context,
                                                "opencode-poctek respondeu",
                                                reply.replace(Regex("[#*`]"), "").take(110),
                                                id = 1099
                                            )
                                        }
                                    },
                                    onMemoryLearned = { fact ->
                                        showPopup("Memória atualizada", "Aprendi: $fact")
                                    }
                                )
                            },
                            onRegenerateReply = { msg ->
                                chatViewModel.regenerateReply(msg) {
                                    showPopup("Resposta refeita", "Gerei uma nova versão para você.")
                                }
                            },
                            onStopStreaming = { chatViewModel.stopStreaming() },
                            onDismissError = { chatViewModel.dismissError() },
                            onSaveCodeSnippet = { code, lang ->
                                chatViewModel.saveCodeSnippetToWorkspace(code, lang) { fileName ->
                                    showPopup("Salvo em Projetos", fileName)
                                }
                            },
                            onSaveReplyAsNote = { content ->
                                chatViewModel.saveReplyAsNote(content) { title ->
                                    showPopup("Salvo em Notas", title)
                                }
                            },
                            onUseBuiltInGemini = { chatViewModel.switchToBuiltInGemini() },
                            onOpenTool = { toolId -> activeTool = toolId },
                            onShowSnackbar = ::showSnackbar
                        )

                        "tab_sessions" -> SessionsScreen(
                            sessions = sessions,
                            activeSessionId = activeSessionId,
                            onOpenSession = { session ->
                                chatViewModel.selectSession(session.id)
                                currentTab = "tab_chat"
                            },
                            onNewSession = {
                                chatViewModel.startNewSession()
                                currentTab = "tab_chat"
                            },
                            onTogglePin = { chatViewModel.togglePin(it) },
                            onPinSelected = { ids, pin ->
                                chatViewModel.pinSelectedSessions(ids, pin)
                                showPopup(
                                    if (pin) "Conversas fixadas" else "Desafixadas",
                                    "${ids.size} conversa(s) atualizada(s)."
                                )
                            },
                            onDeleteSelected = { ids ->
                                chatViewModel.deleteSelectedSessions(ids)
                                showSnackbar("${ids.size} conversa(s) excluída(s)")
                            },
                            onRename = { session, title -> chatViewModel.renameSession(session, title) },
                            onDuplicate = {
                                chatViewModel.duplicateSession(it)
                                showSnackbar("Conversa duplicada")
                            },
                            onExport = { session ->
                                scope.launch {
                                    val md = chatViewModel.exportMarkdown(session)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/markdown"
                                        putExtra(Intent.EXTRA_SUBJECT, session.title)
                                        putExtra(Intent.EXTRA_TEXT, md)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Compartilhar conversa"))
                                }
                            },
                            onDelete = {
                                chatViewModel.deleteSession(it)
                                showSnackbar("Conversa apagada")
                            }
                        )

                        "tab_storage" -> StorageScreen(
                            items = storageItems,
                            onDeleteItem = toolsViewModel::deleteStorageItem,
                            onShowSnackbar = ::showSnackbar
                        )

                        "tab_tools" -> ToolsHubScreen(
                            fileCount = fileCount,
                            pendingTaskCount = tasks.count { !it.isDone },
                            providerCount = providers.size,
                            imageCount = generatedImages.size,
                            actionCount = agentActions.size,
                            noteCount = notePages.size,
                            automationCount = automations.count { it.enabled },
                            skillCount = skills.count { it.enabled },
                            memoryCount = memories.size,
                            serverRunning = serverStatus.running,
                            serverPort = serverStatus.port,
                            onOpenTool = { toolId -> activeTool = toolId }
                        )

                        "tab_settings" -> SettingsScreen(
                            prefs = prefs,
                            sessions = sessions,
                            fileCount = fileCount,
                            providerCount = providers.size,
                            serverRunning = serverStatus.running,
                            serverPort = serverStatus.port,
                            onSetThemeMode = prefsManager::setThemeMode,
                            onSetAccentPreset = prefsManager::setAccentPreset,
                            onSetLayoutDensity = prefsManager::setLayoutDensity,
                            onSetFontScale = prefsManager::setFontScale,
                            onSetShowLineNumbers = prefsManager::setShowLineNumbers,
                            onSetAutoReadTts = prefsManager::setAutoReadTts,
                            onSetNotificationsEnabled = prefsManager::setNotificationsEnabled,
                            onSetAutoRouteModel = prefsManager::setAutoRouteModel,
                            onSetMemoryAutoLearn = prefsManager::setMemoryAutoLearn,
                            onShowSnackbar = ::showSnackbar
                        )

                        "tool_automations" -> AutomationsScreen(
                            automations = automations,
                            onBack = { activeTool = null },
                            onAddAutomation = toolsViewModel::addAutomation,
                            onToggleAutomation = toolsViewModel::toggleAutomation,
                            onTestAutomation = toolsViewModel::testAutomationNow,
                            onDeleteAutomation = toolsViewModel::deleteAutomation,
                            onRunPromptInChat = { prompt ->
                                chatDraft = prompt
                                activeTool = null
                                currentTab = "tab_chat"
                            },
                            onShowSnackbar = ::showSnackbar
                        )

                        "tool_terminal" -> TerminalScreen(
                            currentPath = terminalPath,
                            folders = terminalFolders,
                            logLines = terminalLog,
                            aiBusy = terminalAiBusy,
                            onBack = { activeTool = null },
                            onRunCommand = toolsViewModel::runTerminalCommand,
                            onOpenFolder = toolsViewModel::openTerminalFolder,
                            onCreateFolder = toolsViewModel::createTerminalFolder,
                            onAskAi = { goal ->
                                toolsViewModel.askAiToUseTerminal(goal) { msg ->
                                    showPopup("Terminal IA", msg)
                                }
                            }
                        )

                        "tool_skills" -> SkillsScreen(
                            installedSkills = skills,
                            installingSkillId = installingSkillId,
                            onBack = { activeTool = null },
                            onInstallPreset = toolsViewModel::installPresetSkill,
                            onInstallFromGitHub = toolsViewModel::installSkillFromGitHub,
                            onToggleSkill = toolsViewModel::toggleSkill,
                            onDeleteSkill = toolsViewModel::deleteSkill,
                            onTestInChat = { prompt ->
                                chatDraft = prompt
                                activeTool = null
                                currentTab = "tab_chat"
                            },
                            onShowSnackbar = ::showSnackbar
                        )

                        "tool_memory" -> MemoryScreen(
                            userName = prefs.userName,
                            autoLearn = prefs.memoryAutoLearn,
                            memories = memories,
                            onBack = { activeTool = null },
                            onSaveUserName = prefsManager::setUserName,
                            onToggleAutoLearn = prefsManager::setMemoryAutoLearn,
                            onAddMemory = toolsViewModel::addMemory,
                            onDeleteMemory = toolsViewModel::deleteMemory,
                            onShowSnackbar = ::showSnackbar
                        )

                        "tool_notion" -> NotionNotesScreen(
                            pages = notePages,
                            aiBusy = noteAiBusy,
                            onBack = { activeTool = null },
                            onSavePage = toolsViewModel::upsertNotePage,
                            onDeletePage = toolsViewModel::deleteNotePage,
                            onSaveToStorage = { page ->
                                toolsViewModel.saveNoteToStorage(page) { name ->
                                    showSnackbar("Nota salva em Arquivos: $name")
                                }
                            },
                            onRunAi = toolsViewModel::runNoteAi,
                            onSendToChat = { text ->
                                chatDraft = text
                                activeTool = null
                                currentTab = "tab_chat"
                            },
                            onShowSnackbar = ::showSnackbar
                        )

                        "tool_integrations" -> IntegrationsScreen(
                            initialGithubUser = prefsManager.getGithubUsername(),
                            githubRepos = githubRepos,
                            githubLoading = githubLoading,
                            githubError = githubError,
                            onBack = { activeTool = null },
                            onFetchGitHub = toolsViewModel::fetchGitHubRepos,
                            onSendToChat = { text ->
                                chatDraft = text
                                activeTool = null
                                currentTab = "tab_chat"
                            },
                            onShowSnackbar = ::showSnackbar
                        )

                        "tool_image" -> ImageGenScreen(
                            uiState = imageGenState,
                            gallery = generatedImages,
                            onBack = { activeTool = null },
                            onGenerate = toolsViewModel::generateImage,
                            onDeleteImage = toolsViewModel::deleteGeneratedImage
                        )

                        "tool_day" -> DayScreen(
                            tasks = tasks,
                            onBack = { activeTool = null },
                            onAddTask = toolsViewModel::addTask,
                            onToggleTask = toolsViewModel::toggleTask,
                            onDeleteTask = toolsViewModel::deleteTask,
                            onShowSnackbar = ::showSnackbar
                        )

                        "tool_workspace" -> WorkspaceScreen(
                            projects = projects,
                            selectedProjectId = selectedProjectId,
                            files = workspaceFiles,
                            showLineNumbers = prefs.showLineNumbers,
                            onBack = { activeTool = null },
                            onSelectProject = toolsViewModel::selectProject,
                            onCreateProject = toolsViewModel::createProject,
                            onSaveFile = toolsViewModel::saveWorkspaceFile,
                            onDeleteFile = toolsViewModel::deleteWorkspaceFile,
                            onSendFileToChat = { file ->
                                chatDraft = "Analise o arquivo `${file.path}`:\n```${file.language}\n${file.content}\n```"
                                activeTool = null
                                currentTab = "tab_chat"
                                showSnackbar("Arquivo enviado ao Chat")
                            },
                            onShowSnackbar = ::showSnackbar
                        )

                        "tool_agent" -> AgentActionsScreen(
                            actions = agentActions,
                            planState = agentPlanState,
                            onBack = { activeTool = null },
                            onCreatePlan = toolsViewModel::generateAgentAction,
                            onToggleStep = toolsViewModel::toggleAgentStep,
                            onDeleteAction = toolsViewModel::deleteAgentAction,
                            onOpenUrlInBrowser = { url ->
                                browserUrl = url
                                activeTool = "tool_browser"
                            }
                        )

                        "tool_browser" -> BrowserScreen(
                            initialUrl = browserUrl,
                            onBack = { activeTool = null }
                        )

                        "tool_providers" -> ProvidersScreen(
                            providers = providers,
                            activeProviderId = prefs.activeProviderId,
                            activeModelId = prefs.activeModelId,
                            testingProviderId = testingProviderId,
                            syncingProviderId = syncingProviderId,
                            hasApiKeyFor = prefsManager::hasProviderApiKey,
                            onBack = { activeTool = null },
                            onSelectModel = toolsViewModel::selectProviderModel,
                            onTestProvider = toolsViewModel::testProvider,
                            onSyncModels = { provider ->
                                toolsViewModel.syncProviderModels(provider) { msg ->
                                    showSnackbar(msg)
                                }
                            },
                            onAddPreset = toolsViewModel::addPresetProvider,
                            onSaveProvider = toolsViewModel::addOrUpdateProvider,
                            onDeleteProvider = toolsViewModel::deleteProvider,
                            onShowSnackbar = ::showSnackbar
                        )

                        "tool_server" -> ServerPairingScreen(
                            prefs = prefs,
                            serverStatus = serverStatus,
                            onBack = { activeTool = null },
                            onToggleServer = toolsViewModel::toggleLocalServer,
                            onRefreshIp = toolsViewModel::refreshLocalIp,
                            onRegeneratePairingCode = prefsManager::regeneratePairingCode,
                            onToggleExtension = prefsManager::setExtensionEnabled,
                            onShowSnackbar = ::showSnackbar
                        )
                    }
                }

                // Animated in-app popup notification banner
                AnimatedVisibility(
                    visible = popupBanner != null,
                    enter = slideInVertically { -it } + fadeIn(tween(240)),
                    exit = slideOutVertically { -it } + fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    popupBanner?.let { banner ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            shadowElevation = 6.dp,
                            onClick = { popupBanner = null }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(banner.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                    Text(banner.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Animated Splash / Loading screen on every launch
        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(380))
        ) {
            LaunchSplashScreen()
        }
    }
}

@Composable
private fun LaunchSplashScreen() {
    val pulse by rememberInfiniteTransition(label = "splash_pulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse),
        label = "logo_scale"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 10.dp,
                modifier = Modifier.size(82.dp).scale(pulse)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = "opencode-poctek",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            Text(
                text = "opencode-poctek",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Carregando IA, memória e workspace...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(180.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }
    }
}
