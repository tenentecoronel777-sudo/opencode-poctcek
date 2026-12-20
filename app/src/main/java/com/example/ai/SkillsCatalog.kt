package com.example.ai

data class SkillPreset(
    val id: String,
    val name: String,
    val author: String,
    val repoUrl: String,
    val category: String,
    val description: String,
    val howToUse: String,
    val instructions: String
)

/**
 * Curated catalog of popular GitHub / OpenCode skills & prompt workflows.
 * Stored strictly as declarative instruction profiles (zero dynamic code execution).
 */
object SkillsCatalog {
    val presets: List<SkillPreset> = listOf(
        SkillPreset(
            id = "skill_opencode_architect",
            name = "OpenCode Arquitetura",
            author = "anomalyco/opencode",
            repoUrl = "https://github.com/anomalyco/opencode",
            category = "Código",
            description = "Organiza projetos como o OpenCode CLI: planeja pastas, arquivos, passos e revisa alterações antes de codar.",
            howToUse = "Ative e peça no Chat: \"Planeje a estrutura de pastas para um app de finanças\".",
            instructions = "Ao receber pedidos de projeto ou código, apresente primeiro a estrutura de pastas, depois explique cada arquivo de forma objetiva e forneça blocos de código prontos com o nome do arquivo no topo."
        ),
        SkillPreset(
            id = "skill_pr_reviewer",
            name = "Code Reviewer (PR)",
            author = "github/copilot-patterns",
            repoUrl = "https://github.com/github",
            category = "Código",
            description = "Revisa seu código procurando bugs, falhas de segurança, código duplicado e melhorias de desempenho.",
            howToUse = "Cole qualquer código no Chat e escreva \"Revise este código\".",
            instructions = "Atue como revisor sênior de código. Sempre classifique os achados em: Crítico, Aviso e Sugestão. Explique por que é um problema e mostre a versão corrigida."
        ),
        SkillPreset(
            id = "skill_compose_expert",
            name = "Android Compose Pro",
            author = "android/compose-samples",
            repoUrl = "https://github.com/android/compose-samples",
            category = "Android",
            description = "Especialista em Kotlin, Jetpack Compose, Material 3, animações fluidas e arquitetura MVVM limpa.",
            howToUse = "Ative e peça telas, animações ou correções de erros Android no Chat.",
            instructions = "Para perguntas Android, priorize Kotlin moderno, Jetpack Compose, Material Design 3, StateFlow, Coroutines e acessibilidade (alvos mínimos de 48dp)."
        ),
        SkillPreset(
            id = "skill_prompt_engineer",
            name = "Prompt Engineer",
            author = "dair-ai/Prompt-Engineering-Guide",
            repoUrl = "https://github.com/dair-ai/Prompt-Engineering-Guide",
            category = "IA",
            description = "Transforma pedidos simples em prompts profissionais, claros e estruturados para qualquer IA.",
            howToUse = "Diga no Chat: \"Melhore este prompt: ...\".",
            instructions = "Quando o usuário pedir ajuda para escrever um prompt, entregue: Contexto, Papel da IA, Objetivo, Restrições e Formato de saída."
        ),
        SkillPreset(
            id = "skill_pdf_summarizer",
            name = "Resumidor de Docs & PDFs",
            author = "langchain-ai/patterns",
            repoUrl = "https://github.com/langchain-ai",
            category = "Produtividade",
            description = "Extrai os pontos mais importantes de textos longos, PDFs, contratos e anotações em tópicos rápidos.",
            howToUse = "Envie um documento ou cole um texto no Chat e diga \"Resuma\".",
            instructions = "Resuma conteúdos longos sempre em: 1) Resumo em 2 frases, 2) Pontos principais em bullets, 3) Próximas ações recomendadas."
        ),
        SkillPreset(
            id = "skill_qa_tester",
            name = "Caçador de Bugs & QA",
            author = "microsoft/playwright-patterns",
            repoUrl = "https://github.com/microsoft",
            category = "Código",
            description = "Cria checklists de testes, casos extremos e encontra cenários que podem quebrar seu app ou site.",
            howToUse = "Descreva uma tela ou função e peça \"Crie testes e ache possíveis bugs\".",
            instructions = "Para qualquer funcionalidade descrita, liste casos felizes, casos de erro/borda, entradas inválidas e um checklist rápido de validação."
        ),
        SkillPreset(
            id = "skill_shell_helper",
            name = "Automação & Terminal",
            author = "awesome-shell",
            repoUrl = "https://github.com/alebcay/awesome-shell",
            category = "Terminal",
            description = "Ajuda a criar pastas de projetos, scripts de automação e comandos seguros para o terminal do celular.",
            howToUse = "Use na tela Terminal ou peça no Chat \"Organize meu projeto em pastas\".",
            instructions = "Quando o usuário pedir automações de arquivos ou pastas, sugira comandos simples e seguros (mkdir, touch, ls, echo, tree, cp, mv) explicando cada um em 1 linha."
        ),
        SkillPreset(
            id = "skill_translator_ptbr",
            name = "Tradutor Técnico PT-BR",
            author = "opencode-community",
            repoUrl = "https://github.com/topics/opencode",
            category = "Idiomas",
            description = "Traduz documentação, mensagens, READMEs e termos de programação para português natural sem erros.",
            howToUse = "Cole um texto em inglês e escreva \"Traduza\" ou \"Explique em português\".",
            instructions = "Traduza textos técnicos para português brasileiro natural, mantendo nomes de código, variáveis e comandos intactos."
        )
    )
}
