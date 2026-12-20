package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NotePageEntity
import com.example.ui.theme.JetBrainsMonoFontFamily
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private data class CheckBlock(val text: String, val done: Boolean)

private fun parseChecklist(json: String): List<CheckBlock> {
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            CheckBlock(o.optString("text"), o.optBoolean("done", false))
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun encodeChecklist(items: List<CheckBlock>): String {
    val arr = JSONArray()
    items.forEach {
        arr.put(JSONObject().put("text", it.text).put("done", it.done))
    }
    return arr.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotionNotesScreen(
    pages: List<NotePageEntity>,
    aiBusy: Boolean,
    onBack: () -> Unit,
    onSavePage: (NotePageEntity) -> Unit,
    onDeletePage: (String) -> Unit,
    onSaveToStorage: (NotePageEntity) -> Unit,
    onRunAi: (instruction: String, text: String, onResult: (String) -> Unit, onError: (String) -> Unit) -> Unit,
    onSendToChat: (String) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    var editingPage by remember { mutableStateOf<NotePageEntity?>(null) }
    var search by remember { mutableStateOf("") }
    var tagFilter by remember { mutableStateOf("Todas") }
    var showTemplates by remember { mutableStateOf(false) }

    val tags = listOf("Todas", "Pessoal", "Trabalho", "Projetos", "Estudos")

    BackHandler(enabled = true) {
        if (editingPage != null) {
            editingPage = null
        } else {
            onBack()
        }
    }

    val currentPage = editingPage
    if (currentPage != null) {
        NotionPageEditor(
            initial = currentPage,
            aiBusy = aiBusy,
            onBack = { editingPage = null },
            onSave = { updated ->
                onSavePage(updated)
                editingPage = updated
                onShowSnackbar("Nota salva")
            },
            onDelete = {
                onDeletePage(currentPage.id)
                editingPage = null
                onShowSnackbar("Nota excluída")
            },
            onSaveToStorage = { onSaveToStorage(it) },
            onRunAi = onRunAi,
            onSendToChat = onSendToChat,
            onShowSnackbar = onShowSnackbar
        )
        return
    }

    val filtered = remember(pages, search, tagFilter) {
        pages.filter { p ->
            val matchTag = tagFilter == "Todas" || p.tag == tagFilter
            val matchSearch = search.isBlank() ||
                p.title.contains(search, true) ||
                p.content.contains(search, true)
            matchTag && matchSearch
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Notas (estilo Notion)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Buscar páginas...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tags.forEach { tag ->
                        FilterChip(
                            selected = tagFilter == tag,
                            onClick = { tagFilter = tag },
                            label = { Text(tag) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.StickyNote2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Text("Nenhuma nota aqui ainda", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Toque no + para criar com um modelo pronto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { page ->
                        val checks = remember(page.checklistJson) { parseChecklist(page.checklistJson) }
                        val doneCount = checks.count { it.done }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .clickable { editingPage = page }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(page.emoji, fontSize = 20.sp)
                                    Text(
                                        text = page.title.ifBlank { "Sem título" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (page.isPinned) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Fixada",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (page.content.isNotBlank()) {
                                    Text(
                                        text = page.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (checks.isNotEmpty()) {
                                    LinearProgressIndicator(
                                        progress = { doneCount.toFloat() / checks.size },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = page.tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (checks.isNotEmpty()) {
                                        Text(
                                            text = "$doneCount/${checks.size} tarefas",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showTemplates = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_notion_page_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Nova página")
        }
    }

    if (showTemplates) {
        val templates = listOf(
            NotePageEntity(UUID.randomUUID().toString(), "Nova página", "📄", "Pessoal"),
            NotePageEntity(
                UUID.randomUUID().toString(),
                "Lista de tarefas",
                "✅",
                "Pessoal",
                checklistJson = """[{"text":"Primeira tarefa","done":false},{"text":"Segunda tarefa","done":false}]"""
            ),
            NotePageEntity(
                UUID.randomUUID().toString(),
                "Anotação de reunião",
                "🗓️",
                "Trabalho",
                content = "Participantes:\n\nPrincipais pontos:\n-\n",
                callout = "Resumo / Próximo passo:",
                checklistJson = """[{"text":"Enviar resumo","done":false}]"""
            ),
            NotePageEntity(
                UUID.randomUUID().toString(),
                "Ideia de projeto",
                "🚀",
                "Projetos",
                content = "Problema que resolve:\n\nComo funciona:\n",
                callout = "MVP: fazer a versão mais simples primeiro."
            ),
            NotePageEntity(
                UUID.randomUUID().toString(),
                "Resumo de estudo",
                "📚",
                "Estudos",
                content = "Tema:\n\nO que aprendi:\n-"
            )
        )
        AlertDialog(
            onDismissRequest = { showTemplates = false },
            title = { Text("Escolher modelo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    templates.forEach { tpl ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showTemplates = false
                                    onSavePage(tpl)
                                    editingPage = tpl
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tpl.emoji, fontSize = 20.sp)
                                Column {
                                    Text(tpl.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        tpl.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplates = false }) { Text("Fechar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotionPageEditor(
    initial: NotePageEntity,
    aiBusy: Boolean,
    onBack: () -> Unit,
    onSave: (NotePageEntity) -> Unit,
    onDelete: () -> Unit,
    onSaveToStorage: (NotePageEntity) -> Unit,
    onRunAi: (String, String, (String) -> Unit, (String) -> Unit) -> Unit,
    onSendToChat: (String) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val context = LocalContext.current
    val emojis = listOf("📝", "✨", "🚀", "✅", "📚", "💡", "🗓️", "💻", "🎯", "🔥")
    val tags = listOf("Pessoal", "Trabalho", "Projetos", "Estudos")

    var title by remember(initial.id) { mutableStateOf(initial.title) }
    var emoji by remember(initial.id) { mutableStateOf(initial.emoji) }
    var tag by remember(initial.id) { mutableStateOf(initial.tag) }
    var content by remember(initial.id) { mutableStateOf(initial.content) }
    var callout by remember(initial.id) { mutableStateOf(initial.callout) }
    var codeBlock by remember(initial.id) { mutableStateOf(initial.codeBlock) }
    var isPinned by remember(initial.id) { mutableStateOf(initial.isPinned) }
    val checklist = remember(initial.id) {
        mutableStateListOf<CheckBlock>().apply { addAll(parseChecklist(initial.checklistJson)) }
    }
    var newCheckText by remember { mutableStateOf("") }

    fun buildCurrent() = initial.copy(
        title = title.ifBlank { "Sem título" },
        emoji = emoji,
        tag = tag,
        content = content,
        callout = callout,
        codeBlock = codeBlock,
        isPinned = isPinned,
        checklistJson = encodeChecklist(checklist)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Editar nota", maxLines = 1) },
            navigationIcon = {
                IconButton(onClick = {
                    onSave(buildCurrent())
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Salvar e voltar")
                }
            },
            actions = {
                IconButton(onClick = { isPinned = !isPinned }) {
                    Icon(
                        imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = "Fixar nota",
                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onSave(buildCurrent()) }) {
                    Icon(Icons.Outlined.Save, contentDescription = "Salvar")
                }
                IconButton(onClick = {
                    val shareText = "${emoji} $title\n\n$content"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Compartilhar nota"))
                }) {
                    Icon(Icons.Outlined.Share, contentDescription = "Compartilhar")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Emoji + Tag row
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    emojis.forEach { e ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (emoji == e) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.clickable { emoji = e }
                        ) {
                            Text(e, fontSize = 18.sp, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título da página") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tags.forEach { t ->
                        FilterChip(
                            selected = tag == t,
                            onClick = { tag = t },
                            label = { Text(t) }
                        )
                    }
                }
            }

            // AI Helper Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (aiBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                    AssistChip(
                        onClick = {
                            onRunAi(
                                "Resuma de forma curta e clara em tópicos.",
                                content.ifBlank { title },
                                { res ->
                                    callout = res
                                    onShowSnackbar("Resumo criado no destaque!")
                                },
                                { onShowSnackbar(it) }
                            )
                        },
                        enabled = !aiBusy,
                        leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp)) },
                        label = { Text("IA: Resumir") }
                    )
                    AssistChip(
                        onClick = {
                            onRunAi(
                                "Melhore e corrija o português mantendo o sentido.",
                                content.ifBlank { title },
                                { res ->
                                    content = res
                                    onShowSnackbar("Texto melhorado!")
                                },
                                { onShowSnackbar(it) }
                            )
                        },
                        enabled = !aiBusy,
                        label = { Text("IA: Melhorar") }
                    )
                    AssistChip(
                        onClick = {
                            onRunAi(
                                "Crie apenas 4 itens curtos de tarefa (um por linha, sem marcadores).",
                                content.ifBlank { title },
                                { res ->
                                    res.lines()
                                        .map { it.trim().trimStart('-', '*', '•', ' ') }
                                        .filter { it.isNotBlank() }
                                        .take(6)
                                        .forEach { checklist.add(CheckBlock(it, false)) }
                                    onShowSnackbar("Tarefas adicionadas!")
                                },
                                { onShowSnackbar(it) }
                            )
                        },
                        enabled = !aiBusy,
                        label = { Text("IA: Virar tarefas") }
                    )
                    AssistChip(
                        onClick = { onSaveToStorage(buildCurrent()) },
                        label = { Text("Salvar arquivo") }
                    )
                    AssistChip(
                        onClick = { onSendToChat("Sobre minha nota '$title':\n$content") },
                        label = { Text("Enviar ao Chat") }
                    )
                }
            }

            // Callout block
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = callout,
                        onValueChange = { callout = it },
                        label = { Text("Destaque (Callout)") },
                        placeholder = { Text("Uma ideia importante ou resumo...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    )
                }
            }

            // Checklist block
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Checklist", style = MaterialTheme.typography.titleSmall)
                        checklist.forEachIndexed { idx, block ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = block.done,
                                    onCheckedChange = { checklist[idx] = block.copy(done = it) }
                                )
                                Text(
                                    text = block.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (block.done) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (block.done) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { checklist.removeAt(idx) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remover", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newCheckText,
                                onValueChange = { newCheckText = it },
                                placeholder = { Text("Novo item...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                if (newCheckText.isNotBlank()) {
                                    checklist.add(CheckBlock(newCheckText.trim(), false))
                                    newCheckText = ""
                                }
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Adicionar item")
                            }
                        }
                    }
                }
            }

            // Main content block
            item {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Conteúdo da página") },
                    placeholder = { Text("Escreva livremente suas ideias, planos ou anotações...") },
                    minLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Optional Code block
            item {
                OutlinedTextField(
                    value = codeBlock,
                    onValueChange = { codeBlock = it },
                    label = { Text("Bloco de código (opcional)") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
