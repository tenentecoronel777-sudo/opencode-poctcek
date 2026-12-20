package com.example.ai

data class ProviderPreset(
    val id: String,
    val name: String,
    val badge: String,
    val type: String, // firebase_ai, openai_compat, ollama, termux_local
    val baseUrl: String,
    val defaultModel: String,
    val modelsCsv: String,
    val requiresApiKey: Boolean,
    val freeKeyUrl: String,
    val shortHint: String
)

object FreeProvidersCatalog {
    val presets: List<ProviderPreset> = listOf(
        ProviderPreset(
            id = "opencode_go",
            name = "OpenCode Go",
            badge = "Oficial Go",
            type = "openai_compat",
            baseUrl = "https://opencode.ai/zen/go/v1",
            defaultModel = "glm-5",
            modelsCsv = "glm-5,kimi-k2.5,minimax-m2.5",
            requiresApiKey = true,
            freeKeyUrl = "https://opencode.ai/console/models",
            shortHint = "Endpoint oficial OpenCode Go. Cole sua chave e toque em Atualizar."
        ),
        ProviderPreset(
            id = "termux_local",
            name = "OpenCode no celular",
            badge = "Sem conta",
            type = "termux_local",
            baseUrl = "http://127.0.0.1:4096/v1",
            defaultModel = "local-model",
            modelsCsv = "local-model",
            requiresApiKey = false,
            freeKeyUrl = "",
            shortHint = "Roda o OpenCode direto no celular via Termux, sem conta externa."
        ),
        ProviderPreset(
            id = "openrouter_free",
            name = "OpenRouter (:free)",
            badge = "Auto grátis",
            type = "openai_compat",
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "openrouter/free",
            modelsCsv = "openrouter/free,nvidia/nemotron-3-ultra-550b-a55b:free,google/gemma-4-31b-it:free,google/gemma-4-26b-a4b-it:free,z-ai/glm-5.3:free",
            requiresApiKey = true,
            freeKeyUrl = "https://openrouter.ai/keys",
            shortHint = "Use openrouter/free para escolher automaticamente um modelo grátis."
        ),
        ProviderPreset(
            id = "groq_free",
            name = "Groq",
            badge = "Ultra rápido",
            type = "openai_compat",
            baseUrl = "https://api.groq.com/openai/v1",
            defaultModel = "llama-3.3-70b-versatile",
            modelsCsv = "llama-3.3-70b-versatile,llama-3.1-8b-instant,gemma2-9b-it",
            requiresApiKey = true,
            freeKeyUrl = "https://console.groq.com/keys",
            shortHint = "Tier grátis super rápido com chave gratuita."
        ),
        ProviderPreset(
            id = "deepseek",
            name = "DeepSeek",
            badge = "Código",
            type = "openai_compat",
            baseUrl = "https://api.deepseek.com/v1",
            defaultModel = "deepseek-chat",
            modelsCsv = "deepseek-chat,deepseek-reasoner",
            requiresApiKey = true,
            freeKeyUrl = "https://platform.deepseek.com/api_keys",
            shortHint = "Excelente para programação e raciocínio."
        ),
        ProviderPreset(
            id = "mistral_free",
            name = "Mistral AI",
            badge = "Chave grátis",
            type = "openai_compat",
            baseUrl = "https://api.mistral.ai/v1",
            defaultModel = "mistral-small-latest",
            modelsCsv = "mistral-small-latest,codestral-latest,open-mistral-nemo",
            requiresApiKey = true,
            freeKeyUrl = "https://console.mistral.ai/api-keys/",
            shortHint = "Grátis para texto e código (Codestral)."
        ),
        ProviderPreset(
            id = "huggingface_free",
            name = "Hugging Face",
            badge = "Open Source",
            type = "openai_compat",
            baseUrl = "https://router.huggingface.co/v1",
            defaultModel = "Qwen/Qwen2.5-Coder-32B-Instruct",
            modelsCsv = "Qwen/Qwen2.5-Coder-32B-Instruct,meta-llama/Llama-3.3-70B-Instruct",
            requiresApiKey = true,
            freeKeyUrl = "https://huggingface.co/settings/tokens",
            shortHint = "Milhares de modelos open source com token grátis."
        ),
        ProviderPreset(
            id = "ollama_local",
            name = "Ollama Local",
            badge = "Sem conta",
            type = "ollama",
            baseUrl = "http://127.0.0.1:11434/v1",
            defaultModel = "qwen2.5-coder:7b",
            modelsCsv = "qwen2.5-coder:7b,llama3.2:3b,deepseek-r1:7b",
            requiresApiKey = false,
            freeKeyUrl = "https://ollama.com/library",
            shortHint = "Roda offline sem conta e sem chave."
        ),
        ProviderPreset(
            id = "lm_studio",
            name = "LM Studio",
            badge = "Sem conta",
            type = "ollama",
            baseUrl = "http://192.168.0.100:1234/v1",
            defaultModel = "local-model",
            modelsCsv = "local-model",
            requiresApiKey = false,
            freeKeyUrl = "https://lmstudio.ai",
            shortHint = "Conecta no LM Studio pela rede Wi-Fi."
        )
    )
}
