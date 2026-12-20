package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.GitHubRepoInfo
import java.net.URLEncoder

private fun safeLaunch(context: Context, intent: Intent, fallbackUrl: String?, onError: (String) -> Unit) {
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        if (!fallbackUrl.isNullOrBlank()) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)))
            } catch (_: Exception) {
                onError("App não encontrado no celular.")
            }
        } else {
            onError("App não encontrado no celular.")
        }
    }
}

private data class AppConnector(
    val id: String,
    val name: String,
    val subtitle: String,
    val icon: ImageVector,
    val action: (Context, String, (String) -> Unit) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntegrationsScreen(
    initialGithubUser: String,
    githubRepos: List<GitHubRepoInfo>,
    githubLoading: Boolean,
    githubError: String?,
    onBack: () -> Unit,
    onFetchGitHub: (String, String) -> Unit,
    onSendToChat: (String) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var quickMessage by remember { mutableStateOf("") }
    var githubUser by remember { mutableStateOf(initialGithubUser) }

    val connectors = remember {
        listOf(
            AppConnector(
                id = "whatsapp",
                name = "WhatsApp",
                subtitle = "Enviar texto pronto",
                icon = Icons.Outlined.Chat
            ) { ctx, msg, err ->
                val encoded = URLEncoder.encode(msg.ifBlank { "Olá!" }, "UTF-8")
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    setPackage("com.whatsapp")
                    putExtra(Intent.EXTRA_TEXT, msg.ifBlank { "Olá!" })
                }
                safeLaunch(ctx, intent, "https://wa.me/?text=$encoded", err)
            },
            AppConnector(
                id = "gmail",
                name = "Gmail",
                subtitle = "Criar e-mail",
                icon = Icons.Outlined.Email
            ) { ctx, msg, err ->
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:")
                    putExtra(Intent.EXTRA_SUBJECT, "Mensagem do OpenCode")
                    putExtra(Intent.EXTRA_TEXT, msg)
                }
                safeLaunch(ctx, intent, "https://mail.google.com", err)
            },
            AppConnector(
                id = "instagram",
                name = "Instagram",
                subtitle = "Abrir ou compartilhar",
                icon = Icons.Outlined.PhotoCamera
            ) { ctx, msg, err ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    setPackage("com.instagram.android")
                    putExtra(Intent.EXTRA_TEXT, msg)
                }
                safeLaunch(ctx, intent, "https://www.instagram.com/", err)
            },
            AppConnector(
                id = "telegram",
                name = "Telegram",
                subtitle = "Enviar mensagem",
                icon = Icons.Outlined.Send
            ) { ctx, msg, err ->
                val encoded = URLEncoder.encode(msg.ifBlank { "Olá!" }, "UTF-8")
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    setPackage("org.telegram.messenger")
                    putExtra(Intent.EXTRA_TEXT, msg.ifBlank { "Olá!" })
                }
                safeLaunch(ctx, intent, "https://t.me/share/url?text=$encoded", err)
            },
            AppConnector(
                id = "twitter",
                name = "X / Twitter",
                subtitle = "Publicar post",
                icon = Icons.Outlined.Public
            ) { ctx, msg, err ->
                val encoded = URLEncoder.encode(msg, "UTF-8")
                safeLaunch(
                    ctx,
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://twitter.com/intent/tweet?text=$encoded")),
                    null,
                    err
                )
            },
            AppConnector(
                id = "calendar",
                name = "Agenda",
                subtitle = "Novo evento",
                icon = Icons.Outlined.CalendarToday
            ) { ctx, msg, err ->
                val intent = Intent(Intent.ACTION_INSERT).apply {
                    data = CalendarContract.Events.CONTENT_URI
                    putExtra(CalendarContract.Events.TITLE, msg.ifBlank { "Compromisso" })
                }
                safeLaunch(ctx, intent, null, err)
            },
            AppConnector(
                id = "drive",
                name = "Google Drive",
                subtitle = "Abrir arquivos",
                icon = Icons.Outlined.FolderOpen
            ) { ctx, _, err ->
                safeLaunch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://drive.google.com")), null, err)
            },
            AppConnector(
                id = "youtube",
                name = "YouTube",
                subtitle = "Buscar vídeos",
                icon = Icons.Outlined.PlayArrow
            ) { ctx, msg, err ->
                val q = URLEncoder.encode(msg, "UTF-8")
                val url = if (msg.isBlank()) "https://www.youtube.com" else "https://www.youtube.com/results?search_query=$q"
                safeLaunch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)), null, err)
            },
            AppConnector(
                id = "maps",
                name = "Google Maps",
                subtitle = "Buscar lugar",
                icon = Icons.Outlined.Map
            ) { ctx, msg, err ->
                val q = URLEncoder.encode(msg, "UTF-8")
                val url = if (msg.isBlank()) "https://maps.google.com" else "https://www.google.com/maps/search/?api=1&query=$q"
                safeLaunch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)), null, err)
            },
            AppConnector(
                id = "spotify",
                name = "Spotify",
                subtitle = "Abrir música",
                icon = Icons.Outlined.MusicNote
            ) { ctx, _, err ->
                safeLaunch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com")), null, err)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Apps Conectados") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick text/message box
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Texto rápido para enviar",
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedTextField(
                            value = quickMessage,
                            onValueChange = { quickMessage = it },
                            placeholder = { Text("Digite a mensagem, e-mail ou busca...") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("integration_message_input")
                        )
                    }
                }
            }

            // Grid of app connectors
            connectors.chunked(2).forEach { pair ->
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { app ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { app.action(context, quickMessage, onShowSnackbar) }
                                    .testTag("connector_${app.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = app.icon,
                                                contentDescription = app.name,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Real GitHub Repositories Integration
            item {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("GitHub (repositórios reais)", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = githubUser,
                                onValueChange = { githubUser = it },
                                placeholder = { Text("seu-usuario") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("github_username_input")
                            )
                            Button(
                                onClick = { onFetchGitHub(githubUser, "") },
                                enabled = !githubLoading,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("github_fetch_button")
                            ) {
                                if (githubLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Buscar")
                                }
                            }
                        }
                        githubError?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            items(githubRepos, key = { it.fullName }) { repo ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = repo.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Star, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                Text(repo.stars.toString(), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (repo.description.isNotBlank()) {
                            Text(
                                text = repo.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    safeLaunch(
                                        context,
                                        Intent(Intent.ACTION_VIEW, Uri.parse(repo.htmlUrl)),
                                        null,
                                        onShowSnackbar
                                    )
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Abrir")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSendToChat("Analise o repositório GitHub ${repo.fullName} (${repo.htmlUrl}): ${repo.description}")
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Usar no Chat")
                            }
                        }
                    }
                }
            }
        }
    }
}
