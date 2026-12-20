package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.FreeProvidersCatalog
import com.example.ai.ProviderPreset
import com.example.data.ProviderEntity
import com.example.ui.components.EngineStatusBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalExtraColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersScreen(
    providers: List<ProviderEntity>,
    activeProviderId: String,
    activeModelId: String,
    testingProviderId: String?,
    syncingProviderId: String?,
    hasApiKeyFor: (String) -> Boolean,
    onBack: () -> Unit,
    onSelectModel: (String, String) -> Unit,
    onTestProvider: (ProviderEntity) -> Unit,
    onSyncModels: (ProviderEntity) -> Unit,
    onAddPreset: (ProviderPreset, String) -> Unit,
    onSaveProvider: (
        id: String?,
        name: String,
        type: String,
        baseUrl: String,
        defaultModel: String,
        modelsCsv: String,
        apiKey: String
    ) -> Unit,
    onDeleteProvider: (ProviderEntity) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var showEditor by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<ProviderEntity?>(null) }
    var quickPreset by remember { mutableStateOf<ProviderPreset?>(null) }

    val addedIds = remember(providers) { providers.map { it.id }.toSet() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Modelos de IA (Grátis)") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("providers_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // One-tap Free Providers Catalog
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Adicionar em 1 toque (grátis)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "Use Gemini grátis, OpenCode no celular (sem conta), OpenCode Go, OpenRouter, DeepSeek, Groq e mais.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FreeProvidersCatalog.presets.forEach { preset ->
                                val alreadyAdded = addedIds.contains(preset.id)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (alreadyAdded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (alreadyAdded) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .width(172.dp)
                                        .clickable {
                                            if (preset.requiresApiKey) {
                                                quickPreset = preset
                                            } else {
                                                onAddPreset(preset, "")
                                                onShowSnackbar("${preset.name} ativado!")
                                            }
                                        }
                                        .testTag("preset_${preset.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    text = if (alreadyAdded) "Adicionado" else preset.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = preset.shortHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "SEUS PROVEDORES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                items(providers, key = { it.id }) { provider ->
                    ProviderCard(
                        provider = provider,
                        isActiveProvider = provider.id == activeProviderId,
                        activeModelId = activeModelId,
                        isTesting = testingProviderId == provider.id,
                        isSyncing = syncingProviderId == provider.id,
                        hasApiKey = hasApiKeyFor(provider.id),
                        onSelectModel = { model ->
                            onSelectModel(provider.id, model)
                            onShowSnackbar("Usando $model")
                        },
                        onTest = { onTestProvider(provider) },
                        onSyncModels = { onSyncModels(provider) },
                        onEdit = {
                            editingProvider = provider
                            showEditor = true
                        },
                        onDelete = {
                            onDeleteProvider(provider)
                            onShowSnackbar("Provedor removido")
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingProvider = null
                showEditor = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_provider_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Adicionar manual")
        }
    }

    quickPreset?.let { preset ->
        var keyInput by remember(preset.id) { mutableStateOf("") }
        var showKey by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { quickPreset = null },
            title = { Text("Ativar ${preset.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Cole sua chave grátis de ${preset.name}. Ela fica salva só no seu celular.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("Chave (API Key)") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Mostrar chave"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (preset.freeKeyUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(preset.freeKeyUrl)))
                                } catch (_: Exception) {
                                    onShowSnackbar("Não foi possível abrir o link")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pegar chave grátis")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddPreset(preset, keyInput)
                        quickPreset = null
                        onShowSnackbar(
                            if (keyInput.isNotBlank()) "${preset.name} ativado!"
                            else "${preset.name} salvo — adicione a chave depois"
                        )
                    }
                ) {
                    Text("Ativar")
                }
            },
            dismissButton = {
                TextButton(onClick = { quickPreset = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showEditor) {
        ProviderEditorDialog(
            existing = editingProvider,
            onDismiss = { showEditor = false },
            onSave = { name, type, baseUrl, defaultModel, modelsCsv, apiKey ->
                onSaveProvider(editingProvider?.id, name, type, baseUrl, defaultModel, modelsCsv, apiKey)
                showEditor = false
                onShowSnackbar(if (editingProvider == null) "Provedor salvo" else "Atualizado")
            },
            onOpenUrl = { url ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (_: Exception) {
                    onShowSnackbar("Não foi possível abrir o link")
                }
            }
        )
    }
}

@Composable
private fun ProviderCard(
    provider: ProviderEntity,
    isActiveProvider: Boolean,
    activeModelId: String,
    isTesting: Boolean,
    isSyncing: Boolean,
    hasApiKey: Boolean,
    onSelectModel: (String) -> Unit,
    onTest: () -> Unit,
    onSyncModels: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalExtraColors.current
    val models = remember(provider.modelsCsv, provider.defaultModel) {
        provider.modelsCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(provider.defaultModel) }
    }
    val isHealthy = provider.lastHealthStatus.contains("Online", true) ||
        provider.lastHealthStatus.contains("Pronto", true) ||
        provider.lastHealthStatus.contains("Integrado", true)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActiveProvider) 1.5.dp else 1.dp,
            color = if (isActiveProvider) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("provider_card_${provider.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isActiveProvider) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Ativo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                EngineStatusBadge(
                    label = if (provider.isBuiltIn) "Integrado" else provider.lastHealthStatus.take(14),
                    isOnline = isHealthy || provider.isBuiltIn
                )
            }

            if (provider.requiresApiKey && !provider.isBuiltIn) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = null,
                        tint = if (hasApiKey) extra.statusOnline else extra.statusWarn,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (hasApiKey) "Chave salva" else "Toque no lápis para colar a chave",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasApiKey) extra.statusOnline else extra.statusWarn
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                models.forEach { model ->
                    val selected = isActiveProvider && activeModelId == model
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectModel(model) },
                        label = {
                            Text(
                                text = model.substringAfterLast("/"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("model_chip_$model")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onTest,
                    enabled = !isTesting && !isSyncing,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("test_provider_${provider.id}")
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.HealthAndSafety, contentDescription = null, modifier = Modifier.size(15.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Testar", maxLines = 1)
                }

                if (!provider.isBuiltIn) {
                    OutlinedButton(
                        onClick = onSyncModels,
                        enabled = !isSyncing && !isTesting,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("sync_provider_${provider.id}")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("Atualizar", maxLines = 1)
                    }
                }

                Spacer(Modifier.weight(1f))

                if (!provider.isBuiltIn) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remover",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderEditorDialog(
    existing: ProviderEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val types = listOf(
        "openai_compat" to "API",
        "ollama" to "Ollama",
        "termux_local" to "Termux"
    )
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: "openai_compat") }
    var baseUrl by remember { mutableStateOf(existing?.baseUrl ?: "https://opencode.ai/zen/go/v1") }
    var defaultModel by remember { mutableStateOf(existing?.defaultModel ?: "") }
    var modelsCsv by remember { mutableStateOf(existing?.modelsCsv ?: "") }
    var apiKey by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }

    val matchingPreset = remember(existing?.id, baseUrl) {
        FreeProvidersCatalog.presets.firstOrNull {
            (existing != null && it.id == existing.id) ||
                it.baseUrl.equals(baseUrl.trim().trimEnd('/'), ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Adicionar provedor" else "Editar provedor") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    types.forEach { (id, label) ->
                        FilterChip(
                            selected = type == id,
                            onClick = {
                                type = id
                                if (existing == null) {
                                    baseUrl = when (id) {
                                        "ollama" -> "http://127.0.0.1:11434/v1"
                                        "termux_local" -> "http://127.0.0.1:4096/v1"
                                        else -> "https://openrouter.ai/api/v1"
                                    }
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Endereço (URL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = defaultModel,
                    onValueChange = { defaultModel = it },
                    label = { Text("Modelo principal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = modelsCsv,
                    onValueChange = { modelsCsv = it },
                    label = { Text("Outros modelos (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (type == "openai_compat") {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("Chave (API Key)") },
                        placeholder = { Text(if (existing != null) "Deixe vazio para manter a atual" else "Cole sua chave") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Mostrar chave"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    matchingPreset?.freeKeyUrl?.takeIf { it.isNotBlank() }?.let { keyUrl ->
                        OutlinedButton(
                            onClick = { onOpenUrl(keyUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pegar chave grátis")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeName = name.ifBlank { "Meu provedor" }
                    val safeModel = defaultModel.ifBlank { "local-model" }
                    onSave(safeName, type, baseUrl, safeModel, modelsCsv.ifBlank { safeModel }, apiKey)
                },
                enabled = baseUrl.isNotBlank()
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
