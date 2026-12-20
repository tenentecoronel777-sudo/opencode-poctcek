package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.AssistantMode
import com.example.core.AppPreferencesState
import com.example.data.ChatMessageEntity
import com.example.ui.components.MarkdownMessageContent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LayoutDensity
import com.example.ui.theme.LocalExtraColors
import com.example.ui.theme.LocalLayoutDensity
import com.example.viewmodel.ChatStreamState
import kotlinx.coroutines.delay
import java.util.Locale

data class AttachedDoc(
    val name: String,
    val mimeType: String,
    val category: String, // pdf, doc, audio, apk, other
    val bytes: ByteArray,
    val textPreview: String?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    prefs: AppPreferencesState,
    providerDisplayName: String,
    messages: List<ChatMessageEntity>,
    streamState: ChatStreamState,
    initialDraft: String,
    onDraftConsumed: () -> Unit,
    onOpenDrawer: () -> Unit,
    onToggleAutoRoute: (Boolean) -> Unit,
    onNewChat: () -> Unit,
    onClearChat: () -> Unit,
    onSelectMode: (AssistantMode) -> Unit,
    onSendMessage: (
        prompt: String,
        image: Bitmap?,
        doc: AttachedDoc?,
        onFinished: ((String) -> Unit)?
    ) -> Unit,
    onRegenerateReply: (ChatMessageEntity) -> Unit,
    onStopStreaming: () -> Unit,
    onDismissError: () -> Unit,
    onSaveCodeSnippet: (String, String) -> Unit,
    onSaveReplyAsNote: (String) -> Unit,
    onUseBuiltInGemini: () -> Unit,
    onOpenTool: (String) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val density = LocalLayoutDensity.current
    val listState = rememberLazyListState()

    var draft by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedDoc by remember { mutableStateOf<AttachedDoc?>(null) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var pendingDocCategory by remember { mutableStateOf("doc") }
    var isListening by remember { mutableStateOf(false) }
    var partialVoiceText by remember { mutableStateOf("") }

    LaunchedEffect(initialDraft) {
        if (initialDraft.isNotBlank()) {
            draft = initialDraft
            onDraftConsumed()
        }
    }

    // Safe on-device TextToSpeech with readiness guard
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.forLanguageTag("pt-BR")
                ttsReady = true
            }
        }
        tts = engine
        onDispose {
            ttsReady = false
            engine.stop()
            engine.shutdown()
        }
    }

    fun speakText(text: String) {
        if (!ttsReady) {
            onShowSnackbar("Voz ainda inicializando...")
            return
        }
        val stripped = text.replace(Regex("```[\\s\\S]*?```"), " Bloco de código. ")
            .replace(Regex("[*`#]"), "")
            .take(1500)
        tts?.speak(stripped, TextToSpeech.QUEUE_FLUSH, null, "oc_reply")
    }

    val fallbackVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                draft = if (draft.isBlank()) spoken else "$draft $spoken"
            }
        }
    }

    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    DisposableEffect(context) {
        val recognizer = if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListening = true
                        partialVoiceText = "Ouvindo..."
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { isListening = false }
                    override fun onError(error: Int) {
                        isListening = false
                        partialVoiceText = ""
                        if (error == SpeechRecognizer.ERROR_NO_MATCH) {
                            onShowSnackbar("Não entendi o áudio. Tente falar novamente.")
                        } else if (error != SpeechRecognizer.ERROR_CLIENT) {
                            onShowSnackbar("Falha no microfone. Tente novamente.")
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        isListening = false
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty().trim()
                        partialVoiceText = ""
                        if (text.isNotEmpty()) {
                            draft = if (draft.isBlank()) text else "$draft $text"
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty()
                        if (partial.isNotBlank()) partialVoiceText = partial
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        } else null
        speechRecognizer = recognizer
        onDispose { recognizer?.destroy() }
    }

    fun startVoiceCapture() {
        val recognizer = speechRecognizer
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale sua mensagem")
        }
        if (recognizer != null) {
            try {
                recognizer.startListening(intent)
                isListening = true
            } catch (_: Exception) {
                isListening = false
                try {
                    fallbackVoiceLauncher.launch(intent)
                } catch (_: Exception) {
                    onShowSnackbar("Ditado por voz não disponível neste aparelho.")
                }
            }
        } else {
            try {
                fallbackVoiceLauncher.launch(intent)
            } catch (_: Exception) {
                onShowSnackbar("Ditado por voz não disponível neste aparelho.")
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceCapture()
        else onShowSnackbar("Permissão do microfone necessária para transcrever áudio.")
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = BitmapFactory.decodeStream(stream)
                    if (raw != null) {
                        val maxSide = 1024
                        val scale = minOf(maxSide.toFloat() / raw.width, maxSide.toFloat() / raw.height, 1f)
                        attachedBitmap = if (scale < 1f) {
                            Bitmap.createScaledBitmap(
                                raw,
                                (raw.width * scale).toInt().coerceAtLeast(1),
                                (raw.height * scale).toInt().coerceAtLeast(1),
                                true
                            )
                        } else raw
                    }
                }
            } catch (_: Exception) {
                onShowSnackbar("Não foi possível carregar a foto.")
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val resolver = context.contentResolver
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                var fileName = "arquivo"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) fileName = cursor.getString(idx) ?: fileName
                    }
                }
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    if (bytes.size > 25 * 1024 * 1024) {
                        onShowSnackbar("Arquivo muito grande (máximo 25 MB).")
                        return@rememberLauncherForActivityResult
                    }
                    val detectedCat = when {
                        pendingDocCategory == "apk" || fileName.endsWith(".apk", true) -> "apk"
                        pendingDocCategory == "audio" || mime.startsWith("audio/", true) -> "audio"
                        mime.contains("pdf", true) || fileName.endsWith(".pdf", true) -> "pdf"
                        pendingDocCategory == "other" -> "other"
                        else -> "doc"
                    }
                    val isTextLike = mime.startsWith("text/") ||
                        fileName.endsWith(".md", true) || fileName.endsWith(".txt", true) ||
                        fileName.endsWith(".json", true) || fileName.endsWith(".csv", true) ||
                        fileName.endsWith(".kt", true) || fileName.endsWith(".py", true) ||
                        fileName.endsWith(".js", true) || fileName.endsWith(".xml", true)
                    val preview = if (isTextLike) String(bytes, Charsets.UTF_8).take(4000) else null
                    attachedDoc = AttachedDoc(fileName, mime, detectedCat, bytes, preview)
                }
            } catch (_: Exception) {
                onShowSnackbar("Não foi possível ler o arquivo.")
            }
        }
    }

    LaunchedEffect(messages.size, streamState is ChatStreamState.Thinking, streamState is ChatStreamState.Streaming) {
        val target = messages.size + if (streamState is ChatStreamState.Streaming || streamState is ChatStreamState.Thinking) 1 else 0
        if (target > 0) listState.animateScrollToItem(target - 1)
    }
    LaunchedEffect((streamState as? ChatStreamState.Streaming)?.partialText?.length ?: 0) {
        if (streamState is ChatStreamState.Streaming) {
            val target = messages.size + 1
            if (target > 0) listState.scrollToItem(target - 1)
        }
    }

    val isBusy = streamState is ChatStreamState.Thinking || streamState is ChatStreamState.Streaming
    val activeMode = AssistantMode.fromId(prefs.activeMode)

    fun submitText(text: String, bitmap: Bitmap? = null, doc: AttachedDoc? = null) {
        onSendMessage(text, bitmap, doc) { reply ->
            if (prefs.autoReadTts && prefs.extVoiceTts) speakText(reply)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Brand Header with Auto-Router toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenDrawer() }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
                    .testTag("switch_model_chip")
            ) {
                Text(
                    text = "opencode-poctek",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (prefs.autoRouteModel) "IA Auto ativa · Melhor modelo"
                        else "$providerDisplayName · ${prefs.activeModelId.substringAfterLast("/")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Trocar modelo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Quick Auto-IA toggle chip
            FilterChip(
                selected = prefs.autoRouteModel,
                onClick = {
                    val next = !prefs.autoRouteModel
                    onToggleAutoRoute(next)
                    onShowSnackbar(
                        if (next) "IA Automática ativada!" else "Modo manual: usando modelo selecionado."
                    )
                },
                label = { Text("Auto", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                },
                modifier = Modifier.testTag("toggle_auto_route_chip")
            )

            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Limpar conversa",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            IconButton(
                onClick = onNewChat,
                modifier = Modifier.testTag("new_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Nova conversa",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Fixed, nicely styled Mode Switcher with icons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val modeIcons = mapOf(
                AssistantMode.CODE to Icons.Outlined.Code,
                AssistantMode.WORK to Icons.Outlined.Description,
                AssistantMode.PERSONAL to Icons.Outlined.Person,
                AssistantMode.LEISURE to Icons.Outlined.SportsEsports,
                AssistantMode.RESEARCH to Icons.Outlined.Search
            )
            AssistantMode.entries.forEach { mode ->
                val selected = mode.id == prefs.activeMode
                FilterChip(
                    selected = selected,
                    onClick = { onSelectMode(mode) },
                    leadingIcon = {
                        Icon(
                            imageVector = modeIcons[mode] ?: Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("mode_chip_${mode.id}")
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (messages.isEmpty() && streamState is ChatStreamState.Idle) {
                EmptyChatHome(
                    activeMode = activeMode,
                    userName = prefs.userName,
                    onOpenTool = onOpenTool,
                    onSendSuggestion = { prompt -> submitText(prompt) }
                )
            } else {
                val verticalGap = when (density) {
                    LayoutDensity.COMFORTABLE -> 12.dp
                    LayoutDensity.COMPACT -> 8.dp
                    LayoutDensity.TERMINAL -> 6.dp
                }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(verticalGap),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatMessageBubble(
                            msg = msg,
                            isStreaming = false,
                            liveSteps = emptyList(),
                            liveModelLabel = msg.modelUsed,
                            density = density,
                            showLineNumbers = prefs.showLineNumbers,
                            onCopy = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                clipboard.setText(AnnotatedString(msg.content))
                                onShowSnackbar("Texto copiado!")
                            },
                            onSpeak = { speakText(msg.content) },
                            onShare = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, msg.content)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Enviar para outro app"))
                            },
                            onSaveAsNote = { onSaveReplyAsNote(msg.content) },
                            onRegenerate = { onRegenerateReply(msg) },
                            onSaveCode = onSaveCodeSnippet,
                            onCopiedCode = { onShowSnackbar("Código copiado!") },
                            modifier = Modifier.animateItem()
                        )
                    }

                    if (streamState is ChatStreamState.Thinking) {
                        item(key = "thinking") {
                            ThinkingProcessBubble(
                                steps = streamState.steps,
                                density = density
                            )
                        }
                    }

                    if (streamState is ChatStreamState.Streaming) {
                        item(key = "streaming") {
                            ChatMessageBubble(
                                msg = ChatMessageEntity(
                                    id = "streaming_temp",
                                    sessionId = "",
                                    role = "model",
                                    content = streamState.partialText,
                                    thoughtTrace = streamState.steps.joinToString("\n"),
                                    modelUsed = streamState.modelLabel
                                ),
                                isStreaming = true,
                                liveSteps = streamState.steps,
                                liveModelLabel = streamState.modelLabel,
                                density = density,
                                showLineNumbers = prefs.showLineNumbers,
                                onCopy = {},
                                onSpeak = {},
                                onShare = {},
                                onSaveAsNote = {},
                                onRegenerate = {},
                                onSaveCode = onSaveCodeSnippet,
                                onCopiedCode = {}
                            )
                        }
                    }
                }
            }

            this@Column.AnimatedVisibility(
                visible = streamState is ChatStreamState.Error,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val errMsg = (streamState as? ChatStreamState.Error)?.message.orEmpty()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 6.dp, end = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = errMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissError) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Fechar aviso",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onOpenTool("tool_providers") }) {
                                Text("Provedores")
                            }
                            TextButton(onClick = {
                                onUseBuiltInGemini()
                                onShowSnackbar("Usando Gemini integrado grátis!")
                            }) {
                                Text("Usar Gemini grátis")
                            }
                        }
                    }
                }
            }
        }

        // Live voice listening indicator
        AnimatedVisibility(
            visible = isListening,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            val pulse by rememberInfiniteTransition(label = "mic_pulse").animateFloat(
                initialValue = 0.9f,
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
                label = "mic_scale"
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp).scale(pulse)
                    )
                    Text(
                        text = partialVoiceText.ifBlank { "Ouvindo sua voz..." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Attachment previews (Photo + categorized files)
        AnimatedVisibility(visible = attachedBitmap != null || attachedDoc != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                attachedBitmap?.let { bmp ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Foto anexada",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Foto anexada (salva em Arquivos)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { attachedBitmap = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remover foto", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                attachedDoc?.let { doc ->
                    val catLabel = when (doc.category) {
                        "pdf" -> "PDF"
                        "audio" -> "Áudio"
                        "apk" -> "APK (armazenado)"
                        "other" -> "Arquivo"
                        else -> "Documento"
                    }
                    val catIcon = when (doc.category) {
                        "audio" -> Icons.Outlined.AudioFile
                        "apk" -> Icons.Outlined.Android
                        else -> Icons.Outlined.Description
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(catIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "$catLabel · ${(doc.bytes.size / 1024).coerceAtLeast(1)} KB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { attachedDoc = null }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remover arquivo", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Composer bar with categorized Attach menu, Voice Mic, Send / Stop
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                IconButton(
                    onClick = { showAttachSheet = true },
                    modifier = Modifier.testTag("attach_category_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Enviar por categoria",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(23.dp)
                    )
                }

                Box(
                    modifier = Modifier.weight(1f).padding(vertical = 12.dp, horizontal = 2.dp)
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = "Fale ou escreva...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("chat_prompt_input")
                    )
                }

                IconButton(
                    onClick = {
                        if (isListening) {
                            speechRecognizer?.stopListening()
                            isListening = false
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) startVoiceCapture()
                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.testTag("voice_input_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Outlined.Mic,
                        contentDescription = if (isListening) "Parar gravação" else "Falar mensagem",
                        tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                if (isBusy) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStopStreaming()
                            onShowSnackbar("IA interrompida")
                        },
                        modifier = Modifier.testTag("stop_stream_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Interromper IA", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                } else {
                    val canSend = draft.isNotBlank() || attachedBitmap != null || attachedDoc != null
                    IconButton(
                        onClick = {
                            if (canSend) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val textToSend = draft
                                val bmpToSend = attachedBitmap
                                val docToSend = attachedDoc
                                draft = ""
                                attachedBitmap = null
                                attachedDoc = null
                                submitText(textToSend, bmpToSend, docToSend)
                            }
                        },
                        enabled = canSend,
                        modifier = Modifier.testTag("send_message_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Enviar",
                                    tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAttachSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Enviar por categoria",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tudo enviado fica salvo na aba Arquivos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AttachCategoryTile(
                        label = "Foto / Imagem",
                        icon = Icons.Outlined.Image,
                        onClick = {
                            showAttachSheet = false
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AttachCategoryTile(
                        label = "Documentos",
                        icon = Icons.Outlined.Description,
                        onClick = {
                            showAttachSheet = false
                            pendingDocCategory = "doc"
                            docPicker.launch(arrayOf("application/pdf", "text/*", "application/json", "application/msword"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AttachCategoryTile(
                        label = "Áudio",
                        icon = Icons.Outlined.AudioFile,
                        onClick = {
                            showAttachSheet = false
                            pendingDocCategory = "audio"
                            docPicker.launch(arrayOf("audio/*"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AttachCategoryTile(
                        label = "APK (salvar)",
                        icon = Icons.Outlined.Android,
                        onClick = {
                            showAttachSheet = false
                            pendingDocCategory = "apk"
                            docPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AttachCategoryTile(
                        label = "Outros",
                        icon = Icons.Outlined.FolderOpen,
                        onClick = {
                            showAttachSheet = false
                            pendingDocCategory = "other"
                            docPicker.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AttachCategoryTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyChatHome(
    activeMode: AssistantMode,
    userName: String,
    onOpenTool: (String) -> Unit,
    onSendSuggestion: (String) -> Unit
) {
    val greeting = if (userName.isNotBlank()) "Olá, $userName!" else "Como posso ajudar?"
    val suggestions = remember(activeMode) {
        when (activeMode) {
            AssistantMode.CODE -> listOf(
                "Crie uma tela simples em Kotlin Compose",
                "Revise uma ideia de arquitetura de app",
                "Me ajude a corrigir um erro no meu código"
            )
            AssistantMode.WORK -> listOf(
                "Escreva um e-mail curto e profissional",
                "Monte uma lista de tarefas para hoje",
                "Resuma uma ideia de projeto em tópicos"
            )
            AssistantMode.PERSONAL -> listOf(
                "Organize meu dia de forma leve",
                "Crie um plano simples de estudos",
                "Me ajude a economizar dinheiro no mês"
            )
            AssistantMode.LEISURE -> listOf(
                "Me dê 3 ideias legais para o fim de semana",
                "Indique um filme bom para hoje à noite",
                "Monte um roteiro rápido de viagem"
            )
            AssistantMode.RESEARCH -> listOf(
                "Compare duas tecnologias de forma simples",
                "Explique esse assunto passo a passo",
                "Resuma os prós e contras dessa ideia"
            )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Escreva, fale no microfone ou toque em + para enviar arquivos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SimpleShortcutPill("Terminal", Icons.Outlined.Terminal, { onOpenTool("tool_terminal") }, Modifier.weight(1f))
                SimpleShortcutPill("Skills", Icons.Outlined.Psychology, { onOpenTool("tool_skills") }, Modifier.weight(1f))
                SimpleShortcutPill("Notas", Icons.Outlined.StickyNote2, { onOpenTool("tool_notion") }, Modifier.weight(1f))
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Ideias rápidas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(suggestions) { suggestion ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().clickable { onSendSuggestion(suggestion) }
            ) {
                Text(
                    text = suggestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun SimpleShortcutPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@Composable
private fun ChatMessageBubble(
    msg: ChatMessageEntity,
    isStreaming: Boolean,
    liveSteps: List<String>,
    liveModelLabel: String,
    density: LayoutDensity,
    showLineNumbers: Boolean,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onShare: () -> Unit,
    onSaveAsNote: () -> Unit,
    onRegenerate: () -> Unit,
    onSaveCode: (String, String) -> Unit,
    onCopiedCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUser = msg.role == "user"
    val extra = LocalExtraColors.current
    val useMono = density == LayoutDensity.TERMINAL
    val padH = if (density == LayoutDensity.COMFORTABLE) 16.dp else 12.dp
    val padV = if (density == LayoutDensity.COMFORTABLE) 12.dp else 8.dp
    var copiedRecently by remember { mutableStateOf(false) }
    var showTrace by remember { mutableStateOf(isStreaming) }

    LaunchedEffect(copiedRecently) {
        if (copiedRecently) {
            delay(1500)
            copiedRecently = false
        }
    }

    val traceLines = remember(msg.thoughtTrace, liveSteps) {
        if (liveSteps.isNotEmpty()) liveSteps
        else msg.thoughtTrace.lines().filter { it.isNotBlank() }
    }

    val cursorBlink by rememberInfiniteTransition(label = "stream_cursor").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "cursor_alpha"
    )
    val displayText = when {
        isStreaming && msg.content.isEmpty() -> "▍"
        isStreaming && cursorBlink > 0.45f -> "${msg.content} ▍"
        else -> msg.content
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier
                .widthIn(max = 340.dp)
                .animateContentSize()
        ) {
            // Collapsible "Ver processo / pensamento" panel on AI messages
            if (!isUser && traceLines.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .clickable { showTrace = !showTrace }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isStreaming) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.6.dp)
                            } else {
                                Icon(
                                    Icons.Outlined.Psychology,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = if (isStreaming) "Trabalhando (${liveModelLabel.ifBlank { "IA" }})" else "Ver processo (${traceLines.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = if (showTrace) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        AnimatedVisibility(visible = showTrace, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Column(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                traceLines.forEach { step ->
                                    Text(
                                        text = "• $step",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = if (useMono) JetBrainsMonoFontFamily else MaterialTheme.typography.labelSmall.fontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 20.dp,
                    bottomStart = if (isUser) 20.dp else 6.dp,
                    bottomEnd = if (isUser) 6.dp else 20.dp
                ),
                color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = when {
                    msg.isInterrupted -> BorderStroke(1.2.dp, extra.statusWarn)
                    isUser -> null
                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                }
            ) {
                Column(modifier = Modifier.padding(horizontal = padH, vertical = padV)) {
                    // Interrupted visual banner with clear graphic badge
                    if (!isUser && msg.isInterrupted) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = extra.statusWarn.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PauseCircle,
                                    contentDescription = "Resposta interrompida",
                                    tint = extra.statusWarn,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "IA interrompida",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = extra.statusWarn
                                    )
                                    Text(
                                        text = "Você parou a resposta. Toque em Refazer para continuar.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // User attachment badge
                    if (isUser && (msg.hasImageAttachment || msg.attachmentName.isNotBlank())) {
                        val badgeText = when {
                            msg.attachmentName.isNotBlank() -> msg.attachmentName
                            msg.hasImageAttachment -> "Foto anexada"
                            else -> "Anexo"
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = when (msg.attachmentCategory) {
                                        "apk" -> Icons.Outlined.Android
                                        "audio" -> Icons.Outlined.AudioFile
                                        "photo" -> Icons.Outlined.Image
                                        else -> Icons.Outlined.AttachFile
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(badgeText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    MarkdownMessageContent(
                        content = displayText,
                        textColor = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        useMono = useMono,
                        showLineNumbers = showLineNumbers,
                        onSaveCodeToWorkspace = if (!isUser && !isStreaming) onSaveCode else null,
                        onCopied = onCopiedCode
                    )
                }
            }

            // Actions row for BOTH user messages (copy!) and AI messages (copy, regenerate, speak, note, share)
            if (isUser) {
                Row(
                    modifier = Modifier.padding(top = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        copiedRecently = true
                        onCopy()
                    }) {
                        Icon(
                            imageVector = if (copiedRecently) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = "Copiar minha mensagem",
                            tint = if (copiedRecently) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            } else if (!isStreaming) {
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        copiedRecently = true
                        onCopy()
                    }) {
                        Icon(
                            imageVector = if (copiedRecently) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = "Copiar",
                            tint = if (copiedRecently) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onRegenerate,
                        modifier = Modifier.testTag("regenerate_reply_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refazer resposta",
                            tint = if (msg.isInterrupted) extra.statusWarn else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = onSpeak) {
                        Icon(Icons.Outlined.VolumeUp, contentDescription = "Ouvir", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onSaveAsNote) {
                        Icon(Icons.Outlined.StickyNote2, contentDescription = "Salvar em Notas", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Outlined.Share, contentDescription = "Compartilhar", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingProcessBubble(
    steps: List<String>,
    density: LayoutDensity
) {
    var elapsedSec by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSec += 1
        }
    }
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val dots = listOf(0, 150, 300).map { d ->
        transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(450, delayMillis = d), RepeatMode.Reverse),
            label = "dot_$d"
        ).value
    }

    Surface(
        shape = RoundedCornerShape(if (density == LayoutDensity.TERMINAL) 10.dp else 18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier
            .widthIn(max = 320.dp)
            .animateContentSize()
            .testTag("thinking_bubble")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                dots.forEach { a ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .scale(0.8f + a * 0.3f)
                            .alpha(a)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Pensando e trabalhando · ${elapsedSec}s",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                steps.forEachIndexed { idx, step ->
                    val isLast = idx == steps.lastIndex
                    Text(
                        text = if (isLast) "▸ $step" else "✓ $step",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLast) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
