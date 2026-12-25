package com.adesk.app.shared.data.terminal

import android.content.Context
import android.net.Uri
import com.adesk.app.core.network.createHttpClient
import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.model.TerminalExtensionIndex
import com.adesk.app.shared.domain.model.TerminalExtensionInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

/**
 * Менеджер расширений терминала: каталог AI Desk на GitHub, установка и удаление
 * скриптовых пакетов, сборка env.sh с функциями оболочки и команды pkg.
 * Файлы лежат в filesDir/terminal/packages/<id>/run.sh и запускаются через
 * /system/bin/sh, поэтому не требуют root и обхода ограничений Android.
 */
class TerminalExtensionManager(
    context: Context,
    private val json: Json,
    private val http: OkHttpClient = createHttpClient()
) {
    private val appContext = context.applicationContext
    private val rootDir = File(appContext.filesDir, "terminal").apply { mkdirs() }
    private val packagesDir = File(rootDir, "packages")
    private val envFile = File(rootDir, "env.sh")
    private val catalogMutex = Mutex()
    private val fileInstaller = TerminalExtensionFileInstaller(context, json, rootDir, ::installFiles)

    @Volatile
    private var cached: List<TerminalExtensionInfo>? = null

    fun envPath(): String = envFile.absolutePath

    suspend fun ensureEnv() {
        withContext(Dispatchers.IO) {
            runCatching { writeEnv(installedManifests()) }
        }
    }

    suspend fun catalog(forceRefresh: Boolean = false): Result<List<TerminalExtensionInfo>> =
        withContext(Dispatchers.IO) {
            catalogMutex.withLock {
                runCatching {
                    if (forceRefresh || cached == null) {
                        val index = json.decodeFromString(
                            TerminalExtensionIndex.serializer(),
                            fetch(INDEX_URL)
                        )
                        cached = index.packages.filter {
                            TerminalExtensionValidator.isValidId(it.id) && it.script.isNotBlank()
                        }
                    }
                    val installed = installedIds()
                    cached.orEmpty().map { it.copy(installed = it.id in installed) }
                }
            }
        }

    suspend fun installed(): List<TerminalExtensionInfo> = withContext(Dispatchers.IO) {
        installedManifests().map { it.copy(installed = true) }
    }

    suspend fun install(id: String): Result<TerminalExtensionInfo> = withContext(Dispatchers.IO) {
        runCatching {
            require(TerminalExtensionValidator.isValidId(id)) { "Недопустимый идентификатор расширения" }
            val info = catalog().getOrThrow().firstOrNull { it.id == id }
                ?: error("Расширение «$id» не найдено в каталоге")
            TerminalExtensionValidator.validateInfo(info)
            val scriptText = TerminalExtensionValidator.validateScriptText(fetch(BASE_URL + info.script))
            TerminalExtensionValidator.validateSyntax(rootDir, scriptText)
            installFiles(info, scriptText)
        }
    }

    suspend fun installFromUri(uri: Uri): Result<TerminalExtensionInfo> = fileInstaller.installFromUri(uri)

    suspend fun remove(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(TerminalExtensionValidator.isValidId(id)) { "Недопустимый идентификатор расширения" }
            File(packagesDir, id).deleteRecursively()
            writeEnv(installedManifests())
        }
    }

    /**
     * Обрабатывает команды вида `pkg ...` в терминале и у агента ИИ.
     * Возвращает null, если команда не относится к менеджеру расширений.
     */
    suspend fun executePkgCommand(command: String, workingDir: String): TerminalCommandResult? {
        val trimmed = command.trim()
        if (!PKG_REGEX.matches(trimmed)) return null
        val args = trimmed.split(Regex("\\s+")).drop(1)
        val start = System.currentTimeMillis()
        fun result(out: String = "", err: String = "", code: Int = 0) = TerminalCommandResult(
            command = trimmed,
            stdout = out.trimEnd(),
            stderr = err.trimEnd(),
            exitCode = code,
            durationMs = System.currentTimeMillis() - start,
            workingDir = workingDir
        )
        return when (args.firstOrNull()?.lowercase() ?: "help") {
            "help", "--help", "-h" -> result(HELP_TEXT)
            "list", "available" -> catalog(false).fold(
                onSuccess = { result(formatList(it)) },
                onFailure = { result(err = "Не удалось загрузить каталог: ${it.message}", code = 1) }
            )
            "installed" -> result(formatList(installed()))
            "search" -> handleSearch(args, ::result)
            "info" -> handleInfo(args, ::result)
            "install", "add" -> handleInstall(args, ::result)
            "remove", "uninstall", "delete" -> handleRemove(args, ::result)
            "update", "refresh" -> catalog(true).fold(
                onSuccess = { result("Каталог обновлён: доступно расширений — ${it.size}") },
                onFailure = { result(err = "Не удалось обновить каталог: ${it.message}", code = 1) }
            )
            else -> result(err = "Неизвестная команда pkg: ${args[0]}. Используйте: pkg help", code = 1)
        }
    }

    private suspend fun handleSearch(
        args: List<String>,
        result: (String, String, Int) -> TerminalCommandResult
    ): TerminalCommandResult {
        val query = args.drop(1).joinToString(" ").trim()
        if (query.isBlank()) return result("", "Укажите слово: pkg search <слово>", 1)
        return catalog(false).fold(
            onSuccess = { list ->
                val q = query.lowercase()
                result(
                    formatList(
                        list.filter {
                            it.name.lowercase().contains(q) || it.id.lowercase().contains(q) ||
                                it.description.lowercase().contains(q)
                        }
                    ),
                    "",
                    0
                )
            },
            onFailure = { result("", "Не удалось загрузить каталог: ${it.message}", 1) }
        )
    }

    private suspend fun handleInfo(
        args: List<String>,
        result: (String, String, Int) -> TerminalCommandResult
    ): TerminalCommandResult {
        val id = args.getOrNull(1).orEmpty()
        return catalog(false).fold(
            onSuccess = { list ->
                val item = list.firstOrNull { it.id == id }
                if (item == null) {
                    result("", "Расширение «$id» не найдено", 1)
                } else {
                    result(formatInfo(item), "", 0)
                }
            },
            onFailure = { result("", "Не удалось загрузить каталог: ${it.message}", 1) }
        )
    }

    private suspend fun handleInstall(
        args: List<String>,
        result: (String, String, Int) -> TerminalCommandResult
    ): TerminalCommandResult {
        val id = args.getOrNull(1).orEmpty()
        if (id.isBlank()) return result("", "Укажите имя расширения: pkg install <id>", 1)
        return install(id).fold(
            onSuccess = {
                result("Установлено расширение «${it.name}» (${it.id}). Команды: ${it.commands.joinToString(", ")}", "", 0)
            },
            onFailure = { result("", "Ошибка установки: ${it.message}", 1) }
        )
    }

    private suspend fun handleRemove(
        args: List<String>,
        result: (String, String, Int) -> TerminalCommandResult
    ): TerminalCommandResult {
        val id = args.getOrNull(1).orEmpty()
        if (id.isBlank()) return result("", "Укажите имя расширения: pkg remove <id>", 1)
        return remove(id).fold(
            onSuccess = { result("Расширение «$id» удалено", "", 0) },
            onFailure = { result("", "Ошибка удаления: ${it.message}", 1) }
        )
    }

    private fun installFiles(info: TerminalExtensionInfo, scriptText: String): TerminalExtensionInfo {
        val dir = File(packagesDir, info.id).apply { mkdirs() }
        File(dir, "run.sh").writeText(scriptText)
        val manifest = info.copy(installed = true, script = "run.sh")
        File(dir, TerminalExtensionValidator.MANIFEST)
            .writeText(json.encodeToString(TerminalExtensionInfo.serializer(), manifest))
        writeEnv(installedManifests())
        return manifest
    }

    private fun installedIds(): Set<String> = installedManifests().mapTo(HashSet()) { it.id }

    private fun installedManifests(): List<TerminalExtensionInfo> {
        val dirs = packagesDir.listFiles { file -> file.isDirectory } ?: return emptyList()
        return dirs.mapNotNull { dir ->
            runCatching {
                json.decodeFromString(
                    TerminalExtensionInfo.serializer(),
                    File(dir, TerminalExtensionValidator.MANIFEST).readText()
                )
            }.getOrNull()
        }.sortedBy { it.name.lowercase() }
    }

    private fun writeEnv(manifests: List<TerminalExtensionInfo>) {
        val content = buildString {
            append("# Расширения терминала AI Desk. Файл создаётся автоматически.\n")
            append("export DESK_EXT_DIR=\"\$HOME/packages\"\n")
            append(
                "_desk_request() { __cmd=\"\$1\"; shift; " +
                    "{ printf '%s\\n' \"\$__cmd\"; if [ \$# -gt 0 ]; then printf '%s\\n' \"\$@\"; fi; } " +
                    "> \"\$HOME/.pkg_request.tmp\" && mv \"\$HOME/.pkg_request.tmp\" \"\$HOME/.pkg_request\" && " +
                    "echo \"[AI Desk] Запрос отправлен…\"; }\n"
            )
            append("pkg() { _desk_request pkg \"\$@\"; }\n")
            append("netscan() { _desk_request netscan \"\$@\"; }\n")
            append("ssh() { _desk_request ssh \"\$@\"; }\n")
            manifests.forEach { ext ->
                val script = "\$HOME/packages/${ext.id}/run.sh"
                ext.commands.filter(TerminalExtensionValidator::isValidCommand).forEach { command ->
                    append(command).append("() { /system/bin/sh \"").append(script).append("\" \"\$@\"; }\n")
                }
            }
        }
        envFile.writeText(content)
    }

    private fun fetch(url: String): String {
        val request = Request.Builder().url(url).header("User-Agent", "AIDesk-Terminal").build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body?.string() ?: error("Пустой ответ")
            if (body.length > MAX_RESPONSE_CHARS) error("Слишком большой ответ")
            return body
        }
    }

    private fun formatList(list: List<TerminalExtensionInfo>): String =
        if (list.isEmpty()) {
            "Расширения не найдены."
        } else {
            list.joinToString("\n") { item ->
                val mark = if (item.installed) "[установлено]" else "[доступно]"
                "$mark ${item.id} — ${item.name} (${item.commands.joinToString(", ")})"
            }
        }

    private fun formatInfo(item: TerminalExtensionInfo): String = buildString {
        append("Расширение: ${item.name}\n")
        append("Идентификатор: ${item.id}\n")
        append("Версия: ${item.version}\n")
        append("Команды: ${item.commands.joinToString(", ")}\n")
        append("Состояние: ${if (item.installed) "установлено" else "не установлено"}\n")
        append(item.description)
    }

    companion object {
        private const val BASE_URL = "https://raw.githubusercontent.com/DARK6MAXIMUS/AI-Desk/main/terminal-extensions/"
        const val INDEX_URL = BASE_URL + "index.json"
        private const val MAX_RESPONSE_CHARS = 512 * 1024
        private val PKG_REGEX = Regex("^pkg(?:\\s+[^\\s;&|`<>]+)*\\s*$")
        private val HELP_TEXT = """
            pkg — расширения терминала AI Desk
            pkg list                доступные расширения
            pkg installed           установленные расширения
            pkg search <слово>      поиск по каталогу
            pkg info <id>           описание расширения
            pkg install <id>        установить расширение
            pkg remove <id>         удалить расширение
            pkg update              обновить каталог из сети
        """.trimIndent()
    }
}
