package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalExtraColors

@Composable
fun EngineStatusBadge(
    label: String,
    isOnline: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extra = LocalExtraColors.current
    val dotColor by animateColorAsState(
        targetValue = if (isOnline) extra.statusOnline else extra.statusWarn,
        label = "status_dot"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

sealed interface MessageSegment {
    data class TextBlock(val text: String) : MessageSegment
    data class CodeBlock(val language: String, val code: String) : MessageSegment
}

fun parseMessageSegments(raw: String): List<MessageSegment> {
    val segments = mutableListOf<MessageSegment>()
    val regex = Regex("```([a-zA-Z0-9_+#-]*)[\\r\\n]+([\\s\\S]*?)```")
    var lastIndex = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > lastIndex) {
            val prose = raw.substring(lastIndex, match.range.first).trim('\n')
            if (prose.isNotBlank()) {
                segments.add(MessageSegment.TextBlock(prose))
            }
        }
        val lang = match.groupValues[1].ifBlank { "code" }
        val code = match.groupValues[2].trimEnd('\n')
        segments.add(MessageSegment.CodeBlock(lang, code))
        lastIndex = match.range.last + 1
    }
    if (lastIndex < raw.length) {
        val tail = raw.substring(lastIndex).trim('\n')
        if (tail.isNotBlank()) {
            segments.add(MessageSegment.TextBlock(tail))
        }
    }
    return if (segments.isEmpty()) listOf(MessageSegment.TextBlock(raw)) else segments
}

@Composable
fun MarkdownMessageContent(
    content: String,
    textColor: Color,
    useMono: Boolean = false,
    showLineNumbers: Boolean = true,
    onSaveCodeToWorkspace: ((String, String) -> Unit)? = null,
    onCopied: (() -> Unit)? = null
) {
    val segments = remember(content) { parseMessageSegments(content) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        segments.forEach { segment ->
            when (segment) {
                is MessageSegment.TextBlock -> {
                    SelectionContainer {
                        Text(
                            text = formatInlineMarkdown(segment.text, MaterialTheme.colorScheme.primary),
                            style = if (useMono) {
                                MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            color = textColor
                        )
                    }
                }
                is MessageSegment.CodeBlock -> {
                    CodeBlockCard(
                        language = segment.language,
                        code = segment.code,
                        showLineNumbers = showLineNumbers,
                        onSave = onSaveCodeToWorkspace?.let { cb -> { cb(segment.code, segment.language) } },
                        onCopied = onCopied
                    )
                }
            }
        }
    }
}

private fun formatInlineMarkdown(text: String, accent: Color): AnnotatedString {
    return buildAnnotatedString {
        val cleaned = text
        var i = 0
        while (i < cleaned.length) {
            if (cleaned.startsWith("**", i)) {
                val end = cleaned.indexOf("**", i + 2)
                if (end != -1) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(cleaned.substring(i + 2, end))
                    pop()
                    i = end + 2
                    continue
                }
            }
            if (cleaned[i] == '`') {
                val end = cleaned.indexOf('`', i + 1)
                if (end != -1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = accent,
                            background = accent.copy(alpha = 0.12f)
                        )
                    )
                    append(cleaned.substring(i + 1, end))
                    pop()
                    i = end + 1
                    continue
                }
            }
            append(cleaned[i])
            i++
        }
    }
}

@Composable
fun CodeBlockCard(
    language: String,
    code: String,
    showLineNumbers: Boolean = true,
    onSave: (() -> Unit)? = null,
    onCopied: (() -> Unit)? = null
) {
    val extra = LocalExtraColors.current
    val clipboard = LocalClipboardManager.current
    val lines = remember(code) { code.lines() }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = extra.codeBackground,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extra.codeHeader)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = language.lowercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFD4D4DC),
                    modifier = Modifier.weight(1f)
                )
                if (onSave != null) {
                    IconButton(
                        onClick = onSave,
                        modifier = Modifier.testTag("code_save_workspace_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = "Salvar no Workspace",
                            tint = Color(0xFFB4B4C2),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        onCopied?.invoke()
                    },
                    modifier = Modifier.testTag("code_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copiar código",
                        tint = Color(0xFFB4B4C2),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            SelectionContainer {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    if (showLineNumbers && lines.size > 1) {
                        Column(
                            modifier = Modifier.padding(end = 12.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            lines.forEachIndexed { idx, _ ->
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 19.sp
                                    ),
                                    color = Color(0xFF5D5D6E)
                                )
                            }
                        }
                    }
                    Text(
                        text = code,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp
                        ),
                        color = Color(0xFFECECF2)
                    )
                }
            }
        }
    }
}

data class DrawerMenuItem(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun OpenCodeDrawerContent(
    activeModel: String,
    activeProvider: String,
    totalTokens: Int,
    serverRunning: Boolean,
    selectedKey: String,
    onNewChat: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        DrawerMenuItem("tab_chat", "Conversa atual", Icons.Outlined.ChatBubbleOutline),
        DrawerMenuItem("tab_sessions", "Sessões salvas", Icons.Outlined.History),
        DrawerMenuItem("tool_image", "Gerar Imagem", Icons.Outlined.AutoAwesome),
        DrawerMenuItem("tool_day", "Meu Dia (Agenda)", Icons.Outlined.CalendarToday),
        DrawerMenuItem("tool_workspace", "Workspace & Arquivos", Icons.Outlined.FolderOpen),
        DrawerMenuItem("tool_agent", "Agent Actions", Icons.Outlined.SmartToy),
        DrawerMenuItem("tool_browser", "Navegador Interno", Icons.Outlined.Language),
        DrawerMenuItem("tool_providers", "Provedores & Modelos", Icons.Outlined.Hub),
        DrawerMenuItem("tool_server", "Servidor & Pareamento", Icons.Outlined.Dns),
        DrawerMenuItem("tab_settings", "Ajustes & Layout", Icons.Outlined.Settings)
    )

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.width(300.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = "OpenCode Pocket",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "OpenCode Pocket",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (serverRunning) "Motor + Servidor ativos" else "Motor local no celular",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onNewChat,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_new_chat_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Nova conversa")
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ATIVO AGORA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = activeModel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$activeProvider · ${totalTokens} tokens usados",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))

        items.forEach { item ->
            NavigationDrawerItem(
                label = { Text(item.label, style = MaterialTheme.typography.bodyMedium) },
                selected = selectedKey == item.id,
                onClick = { onNavigate(item.id) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
            )
        }
    }
}
