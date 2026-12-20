package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.NotificationHelper
import com.example.data.AutomationEntity
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationsScreen(
    automations: List<AutomationEntity>,
    onBack: () -> Unit,
    onAddAutomation: (title: String, desc: String, hour: Int, minute: Int, actionType: String, prompt: String) -> Unit,
    onToggleAutomation: (AutomationEntity) -> Unit,
    onTestAutomation: (AutomationEntity) -> Boolean,
    onDeleteAutomation: (AutomationEntity) -> Unit,
    onRunPromptInChat: (String) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showCreator by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onShowSnackbar("Notificações ativadas!")
        else onShowSnackbar("Ative notificações para receber os horários.")
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Automações Diárias") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Todo dia no horário certo", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Receba notificações automáticas ou rode prompts prontos todo dia.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Quick templates
                item {
                    Text(
                        text = "ATALHOS RÁPIDOS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(context)) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onAddAutomation(
                                    "Resumo da Manhã",
                                    "Hora de revisar suas tarefas e ideias do dia!",
                                    8, 0, "ai_prompt",
                                    "Monte um resumo motivador e prático para organizar meu dia hoje."
                                )
                                onShowSnackbar("Automação das 08:00 criada!")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("08:00 Dia", maxLines = 1) }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(context)) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onAddAutomation(
                                    "Revisão da Noite",
                                    "Anote o que avançou nos seus projetos hoje.",
                                    21, 0, "notify", ""
                                )
                                onShowSnackbar("Automação das 21:00 criada!")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("21:00 Revisão", maxLines = 1) }
                    }
                }

                if (automations.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nenhuma automação criada ainda. Toque em + para agendar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(automations, key = { it.id }) { item ->
                        val timeStr = String.format(Locale.getDefault(), "%02d:%02d", item.hour, item.minute)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().animateContentSize().animateItem()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = timeStr,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                                        if (item.description.isNotBlank()) {
                                            Text(
                                                item.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = item.enabled,
                                        onCheckedChange = { onToggleAutomation(item) }
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(context)) {
                                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                val ok = onTestAutomation(item)
                                                onShowSnackbar(if (ok) "Notificação enviada!" else "Permita notificações nas configurações.")
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Testar")
                                    }
                                    if (item.promptText.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { onRunPromptInChat(item.promptText) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Rodar no Chat")
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteAutomation(item) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remover", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreator = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("add_automation_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Nova automação")
        }
    }

    if (showCreator) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var hour by remember { mutableIntStateOf(9) }
        var minute by remember { mutableIntStateOf(0) }
        var actionType by remember { mutableStateOf("notify") }
        var prompt by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreator = false },
            title = { Text("Nova automação diária") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Nome") },
                        placeholder = { Text("Ex: Revisar projetos") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Mensagem da notificação") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Hora:", style = MaterialTheme.typography.labelLarge)
                        OutlinedButton(onClick = { hour = (hour + 23) % 24 }, contentPadding = PaddingValues(0.dp)) { Text("-") }
                        Text(String.format(Locale.getDefault(), "%02d", hour), style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = { hour = (hour + 1) % 24 }, contentPadding = PaddingValues(0.dp)) { Text("+") }
                        Text(":")
                        OutlinedButton(onClick = { minute = (minute + 45) % 60 }, contentPadding = PaddingValues(0.dp)) { Text("-") }
                        Text(String.format(Locale.getDefault(), "%02d", minute), style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = { minute = (minute + 15) % 60 }, contentPadding = PaddingValues(0.dp)) { Text("+") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = actionType == "notify", onClick = { actionType = "notify" }, label = { Text("Aviso") })
                        FilterChip(selected = actionType == "ai_prompt", onClick = { actionType = "ai_prompt" }, label = { Text("Prompt IA") })
                    }
                    if (actionType == "ai_prompt") {
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            label = { Text("O que a IA deve fazer") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(context)) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onAddAutomation(title.ifBlank { "Automação diária" }, desc, hour, minute, actionType, prompt)
                        showCreator = false
                        onShowSnackbar("Automação agendada todo dia às ${String.format(Locale.getDefault(), "%02d:%02d", hour, minute)}!")
                    }
                ) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { showCreator = false }) { Text("Cancelar") }
            }
        )
    }
}
