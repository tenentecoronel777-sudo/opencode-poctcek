package com.example.ai

import com.example.data.ProviderEntity

data class RouteDecision(
    val providerId: String,
    val modelId: String,
    val displayLabel: String,
    val reason: String
)

object AutoModelRouter {
    private val codeKeywords = listOf(
        "código", "codigo", "kotlin", "python", "java", "javascript", "typescript",
        "html", "css", "sql", "json", "api", "bug", "erro", "stacktrace", "função",
        "funcao", "classe", "compose", "android", "terminal", "script", "bash",
        "git", "github", "regex", "algoritmo", "apk", "compile", "refator", "debug"
    )
    private val reasoningKeywords = listOf(
        "compare", "comparar", "analise", "análise", "arquitetura", "estratégia",
        "estrategia", "explique", "profund", "matemática", "matematica", "lógica",
        "logica", "planej", "prós e contras", "pros e contras", "por que", "porque"
    )
    private val quickKeywords = listOf(
        "oi", "olá", "ola", "bom dia", "boa tarde", "boa noite", "tudo bem",
        "obrigado", "valeu", "resuma em 1", "sim ou não", "traduz", "corrija"
    )

    fun chooseBestModel(
        prompt: String,
        mode: AssistantMode,
        hasImage: Boolean,
        hasDoc: Boolean,
        currentProviderId: String,
        currentModelId: String,
        providers: List<ProviderEntity>,
        hasApiKeyFor: (String) -> Boolean
    ): RouteDecision {
        val lower = prompt.lowercase().trim()
        val hasCode = codeKeywords.any { it in lower } || "```" in prompt || mode == AssistantMode.CODE
        val hasReasoning = reasoningKeywords.any { it in lower } || lower.length > 260 || mode == AssistantMode.RESEARCH
        val isQuick = lower.length < 48 && quickKeywords.any { lower.startsWith(it) || it == lower } && !hasImage && !hasDoc

        val deepSeekReady = providers.firstOrNull {
            it.id == "deepseek" && (!it.requiresApiKey || hasApiKeyFor(it.id))
        }
        val groqReady = providers.firstOrNull {
            it.id == "groq_free" && (!it.requiresApiKey || hasApiKeyFor(it.id))
        }
        val openCodeGoReady = providers.firstOrNull {
            it.id == "opencode_go" && (!it.requiresApiKey || hasApiKeyFor(it.id))
        }

        // Vision / image always routes to built-in Gemini (native multimodal support)
        if (hasImage) {
            return RouteDecision(
                providerId = "firebase_gemini",
                modelId = "gemini-4-hydrogen",
                displayLabel = "Gemini 4 Hydrogen",
                reason = "Melhor visão para analisar imagens e fotos"
            )
        }

        // Document / PDF analysis benefits from Gemini large context
        if (hasDoc) {
            return RouteDecision(
                providerId = "firebase_gemini",
                modelId = "gemini-4-hydrogen",
                displayLabel = "Gemini 4 Hydrogen",
                reason = "Contexto amplo ideal para ler documentos e PDFs"
            )
        }

        // Code questions: prefer OpenCode Go or DeepSeek if user configured them, else Gemini 4 Hydrogen
        if (hasCode) {
            if (openCodeGoReady != null) {
                return RouteDecision(
                    providerId = openCodeGoReady.id,
                    modelId = openCodeGoReady.defaultModel,
                    displayLabel = "OpenCode Go · ${openCodeGoReady.defaultModel}",
                    reason = "Especializado em programação (chave ativa)"
                )
            }
            if (deepSeekReady != null) {
                return RouteDecision(
                    providerId = deepSeekReady.id,
                    modelId = "deepseek-chat",
                    displayLabel = "DeepSeek Chat",
                    reason = "Forte em código e lógica (chave ativa)"
                )
            }
            return RouteDecision(
                providerId = "firebase_gemini",
                modelId = "gemini-4-hydrogen",
                displayLabel = "Gemini 4 Hydrogen",
                reason = "Melhor modelo integrado para código e projetos"
            )
        }

        // Deep reasoning / research
        if (hasReasoning) {
            if (deepSeekReady != null && deepSeekReady.modelsCsv.contains("deepseek-reasoner")) {
                return RouteDecision(
                    providerId = deepSeekReady.id,
                    modelId = "deepseek-reasoner",
                    displayLabel = "DeepSeek Reasoner",
                    reason = "Raciocínio passo a passo para análise profunda"
                )
            }
            return RouteDecision(
                providerId = "firebase_gemini",
                modelId = "gemini-4-hydrogen",
                displayLabel = "Gemini 4 Hydrogen",
                reason = "Alta capacidade para análises e explicações completas"
            )
        }

        // Fast greetings / quick translations
        if (isQuick) {
            if (groqReady != null) {
                return RouteDecision(
                    providerId = groqReady.id,
                    modelId = groqReady.defaultModel,
                    displayLabel = "Groq (${groqReady.defaultModel.substringBefore("-")})",
                    reason = "Resposta ultra rápida para mensagens curtas"
                )
            }
            return RouteDecision(
                providerId = "firebase_gemini",
                modelId = "gemini-3.5-flash-lite",
                displayLabel = "Gemini 3.5 Flash-Lite",
                reason = "Mais rápido e leve para respostas curtas"
            )
        }

        // Default: keep built-in Gemini 3.8 Flash for balanced everyday tasks
        val label = if (currentProviderId == "firebase_gemini") {
            "Gemini 3.8 Flash"
        } else {
            providers.firstOrNull { it.id == currentProviderId }?.name ?: currentModelId
        }
        return RouteDecision(
            providerId = if (currentProviderId == "firebase_gemini") "firebase_gemini" else currentProviderId,
            modelId = if (currentProviderId == "firebase_gemini") "gemini-3.8-flash" else currentModelId,
            displayLabel = label,
            reason = "Equilíbrio ideal entre qualidade e velocidade"
        )
    }
}
