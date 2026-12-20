package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.SkillPreset
import com.example.ai.SkillsCatalog
import com.example.data.SkillEntity
import com.example.ui.theme.LocalExtraColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillsScreen(
    installedSkills: List<SkillEntity>,
    installingSkillId: String?,
    onBack: () -> Unit,
    onInstallPreset: (SkillPreset, (SkillEntity) -> Unit) -> Unit,
    onInstallFromGitHub: (String, (SkillEntity) -> Unit, (String) -> Unit) -> Unit,
    onToggleSkill: (SkillEntity) -> Unit,
    onDeleteSkill: (SkillEntity) -> Unit,
    onTestInChat: (String) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val extra = LocalExtraColors.current
    var githubInput by remember { mutableStateOf("") }
    var verifiedPopup by remember { mutableStateOf<SkillEntity?>(null) }

    val installedIds = remember(installedSkills) { installedSkills.map { it.id }.toSet() }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Skills & Plugins") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Install from GitHub URL / owner/repo
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Instalar do GitHub", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = "Cole um repositório (ex: usuario/repo). O app busca SKILL.md ou README.md, revisa e ativa com segurança.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = githubInput,
                                onValueChange = { githubInput = it },
                                placeholder = { Text("usuario/repositorio") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("skill_github_input")
                            )
                            Button(
                                onClick = {
                                    onInstallFromGitHub(
                                        githubInput,
                                        { skill ->
                                            githubInput = ""
                                            verifiedPopup = skill
                                        },
                                        { err -> onShowSnackbar(err) }
                                    )
                                },
                                enabled = installingSkillId == null && githubInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("skill_github_install_button")
                            ) {
                                if (installingSkillId == "github_custom") {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Text("Instalar")
                                }
                            }
                        }
                    }
                }
            }

            if (installedSkills.isNotEmpty()) {
                item {
                    Text(
                        text = "INSTALADAS (${installedSkills.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }
                items(installedSkills, key = { it.id }) { skill ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (skill.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().animateContentSize().animateItem()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(skill.name, style = MaterialTheme.typography.titleSmall)
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = "Verificada", tint = extra.statusOnline, modifier = Modifier.size(15.dp))
                                    }
                                    Text(
                                        "${skill.author} · ${skill.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = skill.enabled, onCheckedChange = { onToggleSkill(skill) })
                            }
                            Text(skill.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (skill.howToUse.isNotBlank()) {
                                Text(
                                    "Como usar: ${skill.howToUse}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { onTestInChat("Use a skill '${skill.name}' e me dê um exemplo prático de como ela me ajuda.") },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Testar no Chat")
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { onDeleteSkill(skill) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remover", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "SKILLS POPULARES DO GITHUB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }

            items(SkillsCatalog.presets, key = { it.id }) { preset ->
                val isInstalled = preset.id in installedIds
                val isInstalling = installingSkillId == preset.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("${preset.author} · ${preset.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isInstalled) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = extra.statusOnline.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        "Instalada ✓",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extra.statusOnline,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Button(
                                    onClick = {
                                        onInstallPreset(preset) { skill ->
                                            verifiedPopup = skill
                                        }
                                    },
                                    enabled = installingSkillId == null,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("install_${preset.id}")
                                ) {
                                    if (isInstalling) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    } else {
                                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Instalar")
                                    }
                                }
                            }
                        }
                        Text(preset.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Como usar: ${preset.howToUse}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    verifiedPopup?.let { skill ->
        AlertDialog(
            onDismissRequest = { verifiedPopup = null },
            icon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = extra.statusOnline, modifier = Modifier.size(34.dp)) },
            title = { Text("Skill instalada e revisada!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${skill.name} passou na verificação e já está funcionando no seu Chat.", style = MaterialTheme.typography.bodyMedium)
                    Text("Como usar: ${skill.howToUse}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val prompt = "Use a skill '${skill.name}' e me mostre um exemplo rápido."
                    verifiedPopup = null
                    onTestInChat(prompt)
                }) { Text("Testar agora") }
            },
            dismissButton = {
                TextButton(onClick = { verifiedPopup = null }) { Text("Fechar") }
            }
        )
    }
}
