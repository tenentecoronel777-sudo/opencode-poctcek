package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ChatMessageEntity
import com.example.data.ProviderEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "AiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class AssistantMode(
    val id: String,
    val label: String,
    val description: String,
    val systemPrompt: String
) {
    CODE(
        "code",
        "Código",
        "Engenheiro de software, arquitetura e arquivos",
        "Você é o OpenCode Pocket, um engenheiro de software sênior e assistente de código rodando como companheiro pessoal no Android. Responda em português claro e direto. Sempre que escrever código, use blocos Markdown com a linguagem (ex: ```kotlin, ```json, ```python) para o usuário copiar ou salvar no workspace. Seja prático, estruturado e foque em soluções reais."
    ),
    WORK(
        "work",
        "Trabalho",
        "Produtividade, e-mails, reuniões e projetos",
        "Você é o OpenCode Pocket em modo Trabalho. Ajude com organização de projetos, e-mails profissionais, resumos executivos, checklists, apresentações e produtividade. Responda em português com clareza e objetividade."
    ),
    PERSONAL(
        "personal",
        "Pessoal",
        "Rotina, organização diária, hábitos e dicas",
        "Você é o OpenCode Pocket em modo Vida Pessoal. Seja amigável, prático e empático ao ajudar com rotina, planejamento semanal, finanças pessoais, metas e estudos. Responda em português."
    ),
    LEISURE(
        "leisure",
        "Lazer",
        "Ideias criativas, jogos, filmes, viagens e receitas",
        "Você é o OpenCode Pocket em modo Lazer. Dê sugestões criativas de entretenimento, roteiros de viagem, jogos, séries, livros, culinária e hobbies. Responda em português de forma leve e inspiradora."
    ),
    RESEARCH(
        "research",
        "Pesquisa",
        "Explicações profundas, análises e comparações",
        "Você é o OpenCode Pocket em modo Pesquisa. Analise temas em profundidade, compare prós e contras, organize informações em tópicos estruturados e destaque pontos-chave. Responda em português."
    );

    companion object {
        fun fromId(id: String): AssistantMode = entries.firstOrNull { it.id == id } ?: CODE
    }
}

data class AgentPlanResult(
    val title: String,
    val targetUrl: String,
    val summary: String,
    val steps: List<AgentPlanStep>
)

data class AgentPlanStep(
    val label: String,
    val detail: String,
    val done: Boolean = false
)

data class GitHubRepoInfo(
    val name: String,
    val fullName: String,
    val description: String,
    val language: String,
    val stars: Int,
    val htmlUrl: String
)

class AiEngine {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: String
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemInstruction) }
        )
    }

    suspend fun streamChat(
        mode: AssistantMode,
        selectedModelId: String,
        provider: ProviderEntity?,
        customApiKey: String,
        history: List<ChatMessageEntity>,
        userPrompt: String,
        attachedImage: Bitmap? = null,
        extraSystemContext: String = "",
        onDelta: (String) -> Unit
    ): Pair<String, String> {
        val fullSystemPrompt = buildString {
            append(mode.systemPrompt)
            if (extraSystemContext.isNotBlank()) {
                append("\n\n")
                append(extraSystemContext.trim())
            }
        }
        // Custom OpenAI-compatible / OpenCode Go / Termux / Ollama endpoint path
        if (provider != null && provider.type != "firebase_ai") {
            val activeModel = selectedModelId.ifBlank { provider.defaultModel }
            val reply = callOpenAiCompatible(
                provider = provider,
                apiKey = customApiKey,
                modelId = activeModel,
                systemPrompt = fullSystemPrompt,
                history = history,
                userPrompt = if (attachedImage != null) {
                    "$userPrompt\n\n(Imagem enviada — use o modo IA Auto ou Gemini integrado para análise visual.)"
                } else {
                    userPrompt
                },
                onDelta = onDelta
            )
            return reply to activeModel
        }

        // Built-in Firebase AI Logic (Gemini) streaming path with split-timeout failover
        val primaryName = when (selectedModelId) {
            "gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-4-hydrogen" -> selectedModelId
            else -> "gemini-4-hydrogen"
        }
        val primaryLevel = if (primaryName == "gemini-3.5-flash-lite") {
            ThinkingLevel.MINIMAL
        } else {
            ThinkingLevel.LOW
        }
        val primaryModel = buildChatModel(primaryName, primaryLevel, fullSystemPrompt)
        val fallbackModel = buildChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, fullSystemPrompt)

        val chatHistory: List<Content> = history
            .filter { it.role == "user" || it.role == "model" }
            .takeLast(20)
            .map { msg ->
                content(msg.role) { text(msg.content) }
            }

        val promptContent = content {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(userPrompt)
        }

        var usedModel = primaryName
        val fullText = try {
            runWithFallback(primaryModel, fallbackModel) { model ->
                usedModel = if (model === fallbackModel) "gemini-3.5-flash-lite" else primaryName
                val chat = model.startChat(history = chatHistory)
                val acc = StringBuilder()
                chat.sendMessageStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        onDelta(acc.toString())
                    }
                }
                acc.toString()
            }
        } catch (e: CancellationException) {
            throw e
        }
        return fullText to usedModel
    }

    private suspend fun callOpenAiCompatible(
        provider: ProviderEntity,
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        history: List<ChatMessageEntity>,
        userPrompt: String,
        onDelta: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val isOpenCodeGo = provider.id == "opencode_go" || provider.id == "opencode_zen" || provider.baseUrl.contains("opencode.ai", true)
        if (provider.requiresApiKey && apiKey.isBlank()) {
            val where = if (isOpenCodeGo) {
                "Pegue sua chave OpenCode Go em opencode.ai/console/models ou use o Gemini/Termux sem conta"
            } else {
                "Cole sua API key no lápis do provedor"
            }
            throw IllegalStateException("Falta a chave de ${provider.name}. $where.")
        }

        val cleanBase = provider.baseUrl.trim().trimEnd('/')
        val url = when {
            cleanBase.endsWith("/chat/completions") -> cleanBase
            cleanBase.endsWith("/v1") -> "$cleanBase/chat/completions"
            else -> "$cleanBase/v1/chat/completions"
        }

        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(16).forEach { msg ->
                val role = if (msg.role == "model") "assistant" else "user"
                put(JSONObject().put("role", role).put("content", msg.content))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val payload = JSONObject()
            .put("model", modelId)
            .put("messages", messages)
            .put("stream", true)
            .toString()

        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Accept", "text/event-stream, application/json")
            .addHeader("User-Agent", "OpenCode-Pocket-Android/1.0")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
        if (apiKey.isNotBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer ${apiKey.trim()}")
        }
        if (cleanBase.contains("openrouter.ai", ignoreCase = true)) {
            reqBuilder.addHeader("HTTP-Referer", "https://opencode.pocket.app")
            reqBuilder.addHeader("X-Title", "OpenCode Pocket")
        }

        httpClient.newCall(reqBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                val detail = try {
                    val j = JSONObject(errBody)
                    j.optJSONObject("error")?.optString("message").orEmpty()
                        .ifBlank { j.optString("message").orEmpty() }
                } catch (_: Exception) {
                    errBody.take(140)
                }
                val friendly = when (response.code) {
                    401, 403 -> if (isOpenCodeGo) {
                        "Chave do OpenCode Go recusada (plano Go necessário para a API). Use o Gemini integrado ou OpenCode no celular (Termux) sem conta."
                    } else {
                        "Chave inválida ou sem permissão em ${provider.name}. Confira sua API key."
                    }
                    402 -> "Sem crédito em ${provider.name}. Escolha um modelo grátis (:free) ou toque em Usar Gemini."
                    404 -> "Modelo '$modelId' não encontrado em ${provider.name}. Toque em 'Atualizar' para ver os ativos."
                    429 -> "Limite temporário em ${provider.name}. Aguarde alguns segundos ou troque de modelo."
                    503, 504 -> "${provider.name} está sobrecarregado agora. Tente outro modelo."
                    else -> "Erro ${response.code} em ${provider.name}${if (detail.isNotBlank()) ": $detail" else ""}"
                }
                throw IllegalStateException(friendly)
            }

            val body = response.body ?: throw IllegalStateException("Resposta vazia de ${provider.name}")
            val contentType = response.header("Content-Type").orEmpty()
            val accumulated = StringBuilder()
            val reasoningFallback = StringBuilder()

            if (contentType.contains("event-stream", ignoreCase = true)) {
                body.charStream().buffered().useLines { lines ->
                    for (rawLine in lines) {
                        currentCoroutineContext().ensureActive()
                        val line = rawLine.trim()
                        if (!line.startsWith("data:")) continue
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        try {
                            val obj = JSONObject(data)
                            val choice = obj.optJSONArray("choices")?.optJSONObject(0) ?: continue
                            val deltaObj = choice.optJSONObject("delta")
                            val piece = extractMessageContent(deltaObj?.opt("content"))
                                .ifEmpty {
                                    extractMessageContent(choice.optJSONObject("message")?.opt("content"))
                                }
                            if (piece.isNotEmpty()) {
                                accumulated.append(piece)
                                onDelta(accumulated.toString())
                            } else {
                                val rPiece = deltaObj?.optString("reasoning_content").orEmpty()
                                if (rPiece.isNotEmpty() && rPiece != "null") {
                                    reasoningFallback.append(rPiece)
                                }
                            }
                        } catch (_: Exception) {
                            // Ignore keep-alive or malformed SSE chunk
                        }
                    }
                }
            } else {
                val raw = body.string().trim()
                if (raw.startsWith("data:")) {
                    raw.lineSequence().forEach { rawLine ->
                        val line = rawLine.trim()
                        if (!line.startsWith("data:")) return@forEach
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") return@forEach
                        try {
                            val obj = JSONObject(data)
                            val choice = obj.optJSONArray("choices")?.optJSONObject(0) ?: return@forEach
                            val deltaObj = choice.optJSONObject("delta")
                            val piece = extractMessageContent(deltaObj?.opt("content"))
                                .ifEmpty { extractMessageContent(choice.optJSONObject("message")?.opt("content")) }
                            if (piece.isNotEmpty()) {
                                accumulated.append(piece)
                                onDelta(accumulated.toString())
                            }
                        } catch (_: Exception) {
                        }
                    }
                } else {
                    val json = JSONObject(raw)
                    val choice = json.optJSONArray("choices")?.optJSONObject(0)
                    val msgObj = choice?.optJSONObject("message")
                    val text = extractMessageContent(msgObj?.opt("content"))
                        .ifBlank { msgObj?.optString("reasoning_content").orEmpty().takeIf { it != "null" }.orEmpty() }
                    if (text.isNotBlank()) {
                        accumulated.append(text)
                        onDelta(text)
                    }
                }
            }

            val finalReply = accumulated.toString().trim()
                .ifBlank { reasoningFallback.toString().trim() }
            if (finalReply.isBlank()) {
                throw IllegalStateException("Resposta vazia de ${provider.name}. Toque em 'Atualizar' nos provedores.")
            }
            finalReply
        }
    }

    private fun extractMessageContent(raw: Any?): String {
        return when (raw) {
            is String -> raw
            is JSONArray -> buildString {
                for (i in 0 until raw.length()) {
                    val part = raw.optJSONObject(i)
                    val txt = part?.optString("text").orEmpty()
                    if (txt.isNotEmpty()) append(txt)
                }
            }
            else -> ""
        }
    }

    suspend fun fetchAvailableModels(provider: ProviderEntity, apiKey: String): List<String> =
        withContext(Dispatchers.IO) {
            if (provider.type == "firebase_ai") {
                return@withContext listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "gemini-3.8-flash")
            }
            val base = provider.baseUrl.trim().trimEnd('/')
            val root = if (base.endsWith("/chat/completions")) base.removeSuffix("/chat/completions") else base
            val url = when {
                root.endsWith("/models") -> root
                root.endsWith("/v1") -> "$root/models"
                else -> "$root/v1/models"
            }

            val reqBuilder = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "OpenCode-Pocket-Android/1.0")
                .get()
            if (apiKey.isNotBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer ${apiKey.trim()}")
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException(
                        when (resp.code) {
                            401, 403 -> "Chave inválida ou ausente. Não foi possível listar os modelos."
                            else -> "Erro ${resp.code} ao buscar modelos."
                        }
                    )
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("data") ?: JSONArray()
                val ids = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.optString("id")?.takeIf { it.isNotBlank() }
                }
                // Put free models first so the user sees them immediately
                val isOpenRouter = base.contains("openrouter.ai", true)
                val isOpenCode = base.contains("opencode.ai", true)
                val sorted = when {
                    isOpenRouter -> {
                        val free = ids.filter { it == "openrouter/free" || it.endsWith(":free") }
                        if (free.isNotEmpty()) free.take(25) else ids.take(25)
                    }
                    isOpenCode -> {
                        val free = ids.filter { it.contains("free", true) || it.contains("pickle", true) }
                        (free + (ids - free.toSet())).take(25)
                    }
                    else -> ids.take(25)
                }
                sorted
            }
        }

    suspend fun testProviderHealth(provider: ProviderEntity, apiKey: String): String =
        withContext(Dispatchers.IO) {
            if (provider.type == "firebase_ai") {
                return@withContext "Pronto para usar"
            }
            if (provider.requiresApiKey && apiKey.isBlank()) {
                return@withContext "Falta chave"
            }
            val base = provider.baseUrl.trim().trimEnd('/')
            val url = when {
                provider.type == "termux_local" -> {
                    val root = if (base.endsWith("/v1")) base.removeSuffix("/v1") else base
                    "$root/health"
                }
                base.endsWith("/models") -> base
                base.endsWith("/v1") -> "$base/models"
                else -> "$base/v1/models"
            }
            try {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .addHeader("User-Agent", "OpenCode-Pocket-Android/1.0")
                    .get()
                if (apiKey.isNotBlank()) {
                    reqBuilder.addHeader("Authorization", "Bearer ${apiKey.trim()}")
                }
                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    when {
                        resp.isSuccessful -> "Online"
                        resp.code == 401 || resp.code == 403 -> "Chave inválida"
                        else -> "Erro HTTP ${resp.code}"
                    }
                }
            } catch (_: Exception) {
                "Sem conexão"
            }
        }

    suspend fun runQuickAiHelper(instruction: String, sourceText: String): String {
        val primary = buildChatModel(
            "gemini-4-hydrogen",
            ThinkingLevel.LOW,
            "Você é um assistente de notas estilo Notion. Responda sempre em português de forma clara, direta e útil."
        )
        val fallback = buildChatModel(
            "gemini-3.5-flash-lite",
            ThinkingLevel.MINIMAL,
            "Você é um assistente de notas estilo Notion. Responda sempre em português de forma clara, direta e útil."
        )
        val prompt = "$instruction\n\nTexto da nota:\n$sourceText"
        return runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString().trim()
        }
    }

    suspend fun planTerminalCommands(
        goal: String,
        currentFolder: String,
        folderListing: String
    ): List<String> {
        val system = """
            Você controla um terminal sandbox seguro no celular (opencode-poctek).
            Comandos permitidos APENAS: ls, pwd, cd, mkdir, touch, cat, echo "texto" > arquivo, cp, mv, rm, grep, find, tree, wc, head, tail, date, whoami, uname.
            Responda SOMENTE com 1 a 5 comandos, um por linha, sem Markdown, sem ``` e sem explicações.
        """.trimIndent()
        val primary = buildChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, system)
        val fallback = buildChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, system)
        val prompt = "Pasta atual: $currentFolder\nConteúdo atual:\n$folderListing\n\nObjetivo do usuário: $goal"
        val raw = runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        return raw.lines()
            .map { it.trim().removePrefix("$").removePrefix(">").trim() }
            .filter { it.isNotEmpty() && !it.startsWith("```") && !it.startsWith("#") }
            .take(6)
    }

    suspend fun fetchGitHubSkillDoc(input: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val trimmed = input.trim()
        val cleanRepo = trimmed
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .trimEnd('/')
        val candidates = if (trimmed.startsWith("https://raw.githubusercontent.com/")) {
            listOf(trimmed)
        } else {
            listOf(
                "https://raw.githubusercontent.com/$cleanRepo/main/SKILL.md",
                "https://raw.githubusercontent.com/$cleanRepo/master/SKILL.md",
                "https://raw.githubusercontent.com/$cleanRepo/main/README.md",
                "https://raw.githubusercontent.com/$cleanRepo/master/README.md"
            )
        }
        for (url in candidates) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .addHeader("User-Agent", "opencode-poctek-Android/1.0")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty().trim()
                        if (body.length >= 20) {
                            return@withContext url to body.take(3000)
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        throw IllegalStateException("Não encontrei SKILL.md ou README.md em '$cleanRepo'. Confira o link (ex: usuario/repositorio).")
    }

    suspend fun fetchGitHubRepos(username: String, token: String): List<GitHubRepoInfo> =
        withContext(Dispatchers.IO) {
            val clean = username.trim().removePrefix("@")
            if (clean.isEmpty()) return@withContext emptyList()
            val url = "https://api.github.com/users/$clean/repos?sort=updated&per_page=15"
            val req = Request.Builder()
                .url(url)
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("User-Agent", "OpenCode-Pocket-Android")
                .apply {
                    if (token.isNotBlank()) {
                        addHeader("Authorization", "Bearer $token")
                    }
                }
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException(
                        if (resp.code == 404) "Usuário '$clean' não encontrado no GitHub."
                        else "Erro ${resp.code} ao buscar repositórios."
                    )
                }
                val arr = JSONArray(resp.body?.string().orEmpty())
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    GitHubRepoInfo(
                        name = o.optString("name"),
                        fullName = o.optString("full_name"),
                        description = o.optString("description").takeIf { it != "null" }.orEmpty(),
                        language = o.optString("language").takeIf { it != "null" }.orEmpty(),
                        stars = o.optInt("stargazers_count", 0),
                        htmlUrl = o.optString("html_url")
                    )
                }
            }
        }

    // Image Generation using gemini-nano-banana-2.1
    suspend fun generateImage(
        prompt: String,
        style: String,
        aspectRatioLabel: String
    ): Bitmap {
        val ratio = when (aspectRatioLabel) {
            "16:9" -> AspectRatio.LANDSCAPE_16x9
            "9:16" -> AspectRatio.PORTRAIT_9x16
            else -> AspectRatio.SQUARE_1x1
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(ratio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        val model = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
        val styledPrompt = "$prompt. Estilo visual: $style. Alta qualidade, composição limpa."
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(styledPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
                ?: throw IllegalStateException("O modelo não retornou nenhuma imagem.")
        }
    }

    // Structured JSON Agent Actions planner
    private val agentPlanSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Título curto da ação"),
                "targetUrl" to Schema.string(description = "URL HTTPS sugerida para executar a ação"),
                "summary" to Schema.string(description = "Resumo objetivo em 1-2 frases"),
                "steps" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "label" to Schema.string(description = "Nome do passo"),
                            "detail" to Schema.string(description = "Instrução prática ou dado a preencher")
                        )
                    ),
                    description = "Lista sequencial de 3 a 6 passos executáveis"
                )
            )
        )
    }

    private fun agentPlanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = agentPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAgentModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = agentPlanConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackAgentModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = agentPlanConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun planAgentAction(goal: String): AgentPlanResult {
        val prompt = """
            Crie um plano prático de Agent Action em português para o usuário executar no navegador ou app:
            Objetivo: "$goal"
            Forneça um título curto, a URL HTTPS oficial mais relevante (ou https://www.google.com se genérico), um resumo e de 3 a 6 passos objetivos.
        """.trimIndent()

        val rawJson = runWithFallback(primaryAgentModel, fallbackAgentModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (rawJson.isBlank()) {
            throw IllegalStateException("O modelo retornou um plano vazio.")
        }
        val obj = JSONObject(rawJson)
        val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until stepsArr.length()).map { i ->
            val s = stepsArr.getJSONObject(i)
            AgentPlanStep(
                label = s.optString("label", "Passo ${i + 1}"),
                detail = s.optString("detail", "")
            )
        }
        return AgentPlanResult(
            title = obj.optString("title", goal.take(40)),
            targetUrl = obj.optString("targetUrl", "https://www.google.com"),
            summary = obj.optString("summary", ""),
            steps = steps
        )
    }
}
