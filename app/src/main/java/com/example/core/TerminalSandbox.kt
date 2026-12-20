package com.example.core

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TerminalResult(
    val output: String,
    val newDir: File,
    val clearRequested: Boolean = false
)

/**
 * Sandboxed mobile terminal rooted strictly inside the app's private workspace directory.
 * No dynamic code loading or privileged shell access; supports practical project & file commands.
 */
class TerminalSandbox(private val context: Context) {
    val rootDir: File = File(context.filesDir, "workspace").apply { mkdirs() }

    private fun resolveSafe(cwd: File, rawPath: String): File? {
        val cleaned = rawPath.trim().trim('"', '\'')
        val candidate = when {
            cleaned.isEmpty() -> cwd
            cleaned == "/" || cleaned == "~" -> rootDir
            cleaned.startsWith("~/") -> File(rootDir, cleaned.removePrefix("~/"))
            cleaned.startsWith("/") -> File(rootDir, cleaned.removePrefix("/"))
            else -> File(cwd, cleaned)
        }.canonicalFile
        val rootCanonical = rootDir.canonicalPath
        return if (candidate.path == rootCanonical || candidate.path.startsWith("$rootCanonical/")) {
            candidate
        } else {
            null
        }
    }

    fun relativePath(dir: File): String {
        val rootPath = rootDir.canonicalPath
        val curPath = dir.canonicalPath
        return when {
            curPath == rootPath -> "~"
            curPath.startsWith("$rootPath/") -> "~/${curPath.removePrefix("$rootPath/")}"
            else -> "~"
        }
    }

    fun listFolders(): List<String> {
        return rootDir.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedBy { it.name.lowercase() }
            ?.map { it.name }
            .orEmpty()
    }

    fun execute(commandLine: String, cwd: File): TerminalResult {
        val trimmed = commandLine.trim()
        if (trimmed.isEmpty()) return TerminalResult("", cwd)

        // Handle echo redirection: echo "texto" > arquivo.txt or >> arquivo.txt
        val redirectAppend = trimmed.contains(">>")
        val redirectWrite = !redirectAppend && trimmed.contains(">")
        if ((redirectAppend || redirectWrite) && trimmed.startsWith("echo ")) {
            val sep = if (redirectAppend) ">>" else ">"
            val parts = trimmed.removePrefix("echo ").split(sep, limit = 2)
            val text = parts[0].trim().trim('"', '\'').replace("\\n", "\n")
            val targetName = parts.getOrNull(1)?.trim().orEmpty()
            val target = resolveSafe(cwd, targetName)
                ?: return TerminalResult("erro: caminho fora do workspace", cwd)
            return try {
                target.parentFile?.mkdirs()
                if (redirectAppend) target.appendText(text + "\n") else target.writeText(text + "\n")
                TerminalResult("arquivo salvo: ${target.name} (${target.length()} B)", cwd)
            } catch (e: Exception) {
                TerminalResult("erro ao escrever: ${e.message}", cwd)
            }
        }

        val tokens = tokenize(trimmed)
        if (tokens.isEmpty()) return TerminalResult("", cwd)
        val cmd = tokens[0].lowercase()
        val args = tokens.drop(1)

        return when (cmd) {
            "clear", "cls" -> TerminalResult("", cwd, clearRequested = true)
            "help" -> TerminalResult(
                """
                Comandos disponíveis no opencode-poctek:
                • ls [-l]           lista arquivos e pastas
                • pwd               mostra a pasta atual
                • cd <pasta>        entra numa pasta (.. volta)
                • mkdir <nome>      cria pasta de projeto/automação
                • touch <arquivo>   cria arquivo vazio
                • cat <arquivo>     lê o conteúdo do arquivo
                • echo "txt" > f    grava texto em arquivo (>> anexa)
                • cp <ori> <dest>   copia arquivo ou pasta
                • mv <ori> <dest>   move ou renomeia
                • rm <nome>         remove arquivo ou pasta
                • grep <txt> <arq>  procura texto em arquivo
                • find [nome]       busca arquivos na pasta atual
                • tree              mostra estrutura em árvore
                • wc <arquivo>      conta linhas/palavras/bytes
                • date              data e hora atual
                • whoami / uname    info do aparelho
                • clear             limpa a tela
                """.trimIndent(),
                cwd
            )
            "pwd" -> TerminalResult(relativePath(cwd), cwd)
            "date" -> TerminalResult(
                SimpleDateFormat("EEE dd/MM/yyyy HH:mm:ss", Locale.forLanguageTag("pt-BR")).format(Date()),
                cwd
            )
            "whoami" -> TerminalResult("opencode-poctek", cwd)
            "uname" -> TerminalResult("Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) ${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}", cwd)
            "echo" -> TerminalResult(args.joinToString(" ").trim('"', '\''), cwd)
            "ls", "dir" -> {
                val showLong = args.contains("-l") || args.contains("-la")
                val targetArg = args.firstOrNull { !it.startsWith("-") }
                val target = if (targetArg != null) resolveSafe(cwd, targetArg) else cwd
                if (target == null || !target.exists()) {
                    TerminalResult("ls: pasta não encontrada", cwd)
                } else {
                    val entries = target.listFiles()?.sortedWith(
                        compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() }
                    ).orEmpty()
                    if (entries.isEmpty()) {
                        TerminalResult("(pasta vazia)", cwd)
                    } else {
                        val text = entries.joinToString("\n") { f ->
                            if (showLong) {
                                val kind = if (f.isDirectory) "d" else "-"
                                val size = if (f.isDirectory) "<DIR>" else "${f.length()}B"
                                "$kind  ${size.padEnd(8)} ${f.name}${if (f.isDirectory) "/" else ""}"
                            } else {
                                if (f.isDirectory) "📁 ${f.name}/" else "📄 ${f.name}"
                            }
                        }
                        TerminalResult(text, cwd)
                    }
                }
            }
            "cd" -> {
                val dest = args.firstOrNull() ?: "~"
                val target = resolveSafe(cwd, dest)
                    ?: return TerminalResult("cd: acesso restrito ao workspace", cwd)
                if (!target.exists() || !target.isDirectory) {
                    TerminalResult("cd: '$dest' não é uma pasta válida", cwd)
                } else {
                    TerminalResult("pasta: ${relativePath(target)}", target)
                }
            }
            "mkdir" -> {
                val name = args.filterNot { it.startsWith("-") }.firstOrNull()
                    ?: return TerminalResult("uso: mkdir <nome-da-pasta>", cwd)
                val target = resolveSafe(cwd, name)
                    ?: return TerminalResult("mkdir: caminho inválido", cwd)
                if (target.exists()) TerminalResult("mkdir: já existe '$name'", cwd)
                else if (target.mkdirs()) TerminalResult("pasta criada: $name/", cwd)
                else TerminalResult("mkdir: falha ao criar '$name'", cwd)
            }
            "touch" -> {
                val name = args.firstOrNull() ?: return TerminalResult("uso: touch <arquivo>", cwd)
                val target = resolveSafe(cwd, name) ?: return TerminalResult("touch: caminho inválido", cwd)
                try {
                    target.parentFile?.mkdirs()
                    if (!target.exists()) target.createNewFile()
                    else target.setLastModified(System.currentTimeMillis())
                    TerminalResult("ok: $name", cwd)
                } catch (e: Exception) {
                    TerminalResult("touch: ${e.message}", cwd)
                }
            }
            "cat" -> {
                val name = args.firstOrNull() ?: return TerminalResult("uso: cat <arquivo>", cwd)
                val target = resolveSafe(cwd, name) ?: return TerminalResult("cat: caminho inválido", cwd)
                if (!target.exists() || target.isDirectory) {
                    TerminalResult("cat: arquivo não encontrado", cwd)
                } else {
                    val content = try { target.readText().take(4000) } catch (e: Exception) { "erro: ${e.message}" }
                    TerminalResult(content.ifEmpty { "(arquivo vazio)" }, cwd)
                }
            }
            "head" -> {
                val name = args.firstOrNull() ?: return TerminalResult("uso: head <arquivo>", cwd)
                val target = resolveSafe(cwd, name) ?: return TerminalResult("head: caminho inválido", cwd)
                if (!target.isFile) TerminalResult("head: arquivo não encontrado", cwd)
                else TerminalResult(target.readLines().take(15).joinToString("\n"), cwd)
            }
            "tail" -> {
                val name = args.firstOrNull() ?: return TerminalResult("uso: tail <arquivo>", cwd)
                val target = resolveSafe(cwd, name) ?: return TerminalResult("tail: caminho inválido", cwd)
                if (!target.isFile) TerminalResult("tail: arquivo não encontrado", cwd)
                else TerminalResult(target.readLines().takeLast(15).joinToString("\n"), cwd)
            }
            "wc" -> {
                val name = args.firstOrNull() ?: return TerminalResult("uso: wc <arquivo>", cwd)
                val target = resolveSafe(cwd, name) ?: return TerminalResult("wc: caminho inválido", cwd)
                if (!target.isFile) TerminalResult("wc: arquivo não encontrado", cwd)
                else {
                    val text = target.readText()
                    val lines = text.lines().size
                    val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
                    TerminalResult("$lines linhas · $words palavras · ${target.length()} bytes", cwd)
                }
            }
            "grep" -> {
                val needle = args.getOrNull(0) ?: return TerminalResult("uso: grep <texto> <arquivo>", cwd)
                val name = args.getOrNull(1) ?: return TerminalResult("uso: grep <texto> <arquivo>", cwd)
                val target = resolveSafe(cwd, name) ?: return TerminalResult("grep: caminho inválido", cwd)
                if (!target.isFile) TerminalResult("grep: arquivo não encontrado", cwd)
                else {
                    val matches = target.readLines()
                        .mapIndexedNotNull { idx, line ->
                            if (line.contains(needle, ignoreCase = true)) "${idx + 1}: $line" else null
                        }
                    TerminalResult(
                        if (matches.isEmpty()) "(nenhuma ocorrência)" else matches.take(40).joinToString("\n"),
                        cwd
                    )
                }
            }
            "find" -> {
                val filter = args.firstOrNull().orEmpty()
                val found = cwd.walkTopDown()
                    .maxDepth(4)
                    .filter { it != cwd }
                    .filter { filter.isEmpty() || it.name.contains(filter, ignoreCase = true) }
                    .take(60)
                    .map { it.relativeTo(cwd).path }
                    .toList()
                TerminalResult(
                    if (found.isEmpty()) "(nada encontrado)" else found.joinToString("\n"),
                    cwd
                )
            }
            "tree" -> {
                val lines = mutableListOf(relativePath(cwd))
                buildTree(cwd, "", 0, lines)
                TerminalResult(lines.joinToString("\n"), cwd)
            }
            "cp" -> {
                val src = args.getOrNull(0)?.let { resolveSafe(cwd, it) }
                val dst = args.getOrNull(1)?.let { resolveSafe(cwd, it) }
                if (src == null || dst == null || !src.exists()) {
                    TerminalResult("uso: cp <origem> <destino>", cwd)
                } else {
                    try {
                        src.copyRecursively(dst, overwrite = true)
                        TerminalResult("copiado: ${src.name} -> ${dst.name}", cwd)
                    } catch (e: Exception) {
                        TerminalResult("cp: ${e.message}", cwd)
                    }
                }
            }
            "mv" -> {
                val src = args.getOrNull(0)?.let { resolveSafe(cwd, it) }
                val dst = args.getOrNull(1)?.let { resolveSafe(cwd, it) }
                if (src == null || dst == null || !src.exists()) {
                    TerminalResult("uso: mv <origem> <destino>", cwd)
                } else if (src.renameTo(dst)) {
                    TerminalResult("movido: ${src.name} -> ${dst.name}", cwd)
                } else {
                    TerminalResult("mv: não foi possível mover", cwd)
                }
            }
            "rm" -> {
                val name = args.filterNot { it.startsWith("-") }.firstOrNull()
                    ?: return TerminalResult("uso: rm <arquivo-ou-pasta>", cwd)
                val target = resolveSafe(cwd, name)
                    ?: return TerminalResult("rm: caminho inválido", cwd)
                if (target.canonicalPath == rootDir.canonicalPath) {
                    TerminalResult("rm: não é permitido apagar a raiz", cwd)
                } else if (!target.exists()) {
                    TerminalResult("rm: não encontrado '$name'", cwd)
                } else if (target.deleteRecursively()) {
                    TerminalResult("removido: $name", cwd)
                } else {
                    TerminalResult("rm: falha ao remover", cwd)
                }
            }
            else -> TerminalResult(
                "comando '$cmd' não suportado no sandbox local. Digite 'help' para ver os comandos disponíveis.",
                cwd
            )
        }
    }

    private fun buildTree(dir: File, prefix: String, depth: Int, out: MutableList<String>) {
        if (depth >= 3 || out.size > 60) return
        val items = dir.listFiles()?.sortedWith(
            compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() }
        ).orEmpty()
        items.forEachIndexed { idx, file ->
            val last = idx == items.lastIndex
            val branch = if (last) "└── " else "├── "
            out.add("$prefix$branch${file.name}${if (file.isDirectory) "/" else ""}")
            if (file.isDirectory) {
                buildTree(file, prefix + if (last) "    " else "│   ", depth + 1, out)
            }
        }
    }

    private fun tokenize(input: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var quote: Char? = null
        for (c in input) {
            when {
                quote != null -> if (c == quote) quote = null else cur.append(c)
                c == '"' || c == '\'' -> quote = c
                c.isWhitespace() -> if (cur.isNotEmpty()) {
                    result.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(c)
            }
        }
        if (cur.isNotEmpty()) result.add(cur.toString())
        return result
    }
}
