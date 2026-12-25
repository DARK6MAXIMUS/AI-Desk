package com.adesk.app.shared.data.terminal

import com.adesk.app.shared.domain.model.TerminalExtensionInfo
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * Обязательная проверка расширений терминала перед установкой:
 * размер, кодировка UTF-8, отсутствие двоичных символов, безопасные имена
 * и пути, корректный manifest.json и синтаксис скрипта через `sh -n`
 * (без выполнения). Используется и для каталога, и для файлов пользователя.
 */
object TerminalExtensionValidator {
    const val MANIFEST = "manifest.json"
    private const val MAX_PACKAGE_BYTES = 256 * 1024
    private const val MAX_UNPACKED_BYTES = 256 * 1024
    private const val MAX_SCRIPT_CHARS = 64 * 1024
    private const val MAX_ZIP_ENTRIES = 16
    private val ID_REGEX = Regex("[a-z0-9][a-z0-9_-]{0,40}")
    private val COMMAND_REGEX = Regex("[a-z][a-z0-9_]{0,30}")
    private val SCRIPT_PATH_REGEX = Regex("[A-Za-z0-9_./-]{1,120}")
    private val RESERVED_COMMANDS = setOf(
        "pkg", "sh", "ls", "cd", "cp", "mv", "rm", "cat", "echo", "exit",
        "true", "false", "read", "set", "export", "unset", "env", "source"
    )

    data class ParsedExtension(val info: TerminalExtensionInfo, val scriptText: String)

    fun isValidId(id: String): Boolean = ID_REGEX.matches(id)

    fun isValidCommand(command: String): Boolean = COMMAND_REGEX.matches(command)

    fun validateInfo(info: TerminalExtensionInfo) {
        require(isValidId(info.id)) { "Недопустимый id (разрешены латиница a-z, цифры, _ и -)" }
        require(info.name.isNotBlank() && info.name.length <= 80) { "Некорректное имя расширения" }
        require(info.commands.isNotEmpty()) { "Не указаны команды расширения" }
        info.commands.forEach { command ->
            require(isValidCommand(command)) { "Недопустимая команда «$command» (a-z, цифры, _; начинается с буквы)" }
            require(command !in RESERVED_COMMANDS) { "Команда «$command» зарезервирована оболочкой" }
        }
        require(isValidScriptPath(info.script)) { "Недопустимый путь скрипта в manifest.json" }
    }

    fun decodeUtf8(bytes: ByteArray): String =
        try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (_: CharacterCodingException) {
            error("Файл не в кодировке UTF-8")
        }

    fun validateScriptText(text: String): String {
        require(text.isNotBlank()) { "Скрипт пустой" }
        require(text.length <= MAX_SCRIPT_CHARS) { "Скрипт слишком большой (максимум 64 КБ)" }
        text.forEach { ch ->
            val code = ch.code
            require(code != 0 && (code >= 32 || ch == '\n' || ch == '\r' || ch == '\t')) {
                "Скрипт содержит двоичные или недопустимые символы"
            }
        }
        return text.replace("\r\n", "\n")
    }

    fun validateSyntax(rootDir: File, scriptText: String) {
        val tmpDir = File(rootDir, "tmp").apply { mkdirs() }
        val file = File(tmpDir, "validate_${System.nanoTime()}.sh")
        try {
            file.writeText(scriptText)
            val process = ProcessBuilder("/system/bin/sh", "-n", file.absolutePath)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val finished = process.waitFor(5, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                error("Проверка синтаксиса не завершилась за 5 секунд")
            }
            require(process.exitValue() == 0) {
                "Проверка синтаксиса не пройдена: ${output.trim().take(300)}"
            }
        } finally {
            file.delete()
        }
    }

    fun parseZip(json: Json, bytes: ByteArray, rootDir: File): ParsedExtension {
        val entries = readZipEntries(bytes)
        val manifestEntry = entries.entries.firstOrNull { it.key == MANIFEST || it.key.endsWith("/$MANIFEST") }
            ?.value ?: error("В архиве нет manifest.json")
        val info = runCatching {
            json.decodeFromString(TerminalExtensionInfo.serializer(), decodeUtf8(manifestEntry))
        }.getOrElse { error("Некорректный manifest.json: ${it.message}") }
        validateInfo(info)
        val scriptName = info.script
        val scriptEntry = entries.entries.firstOrNull { it.key == scriptName || it.key.endsWith("/$scriptName") }
            ?.value ?: error("В архиве нет файла скрипта $scriptName")
        val scriptText = validateScriptText(decodeUtf8(scriptEntry))
        validateSyntax(rootDir, scriptText)
        return ParsedExtension(info, scriptText)
    }

    fun parseScriptFile(bytes: ByteArray, fileName: String, rootDir: File): ParsedExtension {
        val scriptText = validateScriptText(decodeUtf8(bytes))
        validateSyntax(rootDir, scriptText)
        val base = fileName.substringBeforeLast('.').ifBlank { "extension" }
        val command = sanitizeCommand(base)
        require(command !in RESERVED_COMMANDS) { "Имя команды «$command» зарезервировано оболочкой" }
        val info = TerminalExtensionInfo(
            id = command,
            name = base.take(80),
            version = "1.0",
            description = "Локальное расширение из файла",
            script = "run.sh",
            commands = listOf(command),
            installed = true
        )
        validateInfo(info)
        return ParsedExtension(info, scriptText)
    }

    fun maxPackageBytes(): Int = MAX_PACKAGE_BYTES

    private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val entries = LinkedHashMap<String, ByteArray>()
        var total = 0
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    if (entries.size >= MAX_ZIP_ENTRIES) {
                        error("Слишком много файлов в архиве (максимум $MAX_ZIP_ENTRIES)")
                    }
                    val name = entry.name.replace('\\', '/')
                    if (name.startsWith("/") || name.contains("..") || name.contains(":")) {
                        error("Недопустимый путь в архиве: $name")
                    }
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(4 * 1024)
                    var read = zip.read(buffer)
                    while (read >= 0) {
                        total += read
                        if (total > MAX_UNPACKED_BYTES) error("Распакованный архив слишком большой")
                        out.write(buffer, 0, read)
                        read = zip.read(buffer)
                    }
                    entries[name] = out.toByteArray()
                }
                entry = zip.nextEntry
            }
        }
        return entries
    }

    private fun isValidScriptPath(path: String): Boolean =
        path.isNotBlank() && !path.startsWith("/") && !path.contains("..") && !path.contains('\\') &&
            SCRIPT_PATH_REGEX.matches(path)

    private fun sanitizeCommand(raw: String): String {
        val cleaned = raw.lowercase().map { if (it in 'a'..'z' || it in '0'..'9' || it == '_') it else '_' }
            .joinToString("")
            .trim('_')
            .take(30)
        val withPrefix = if (cleaned.firstOrNull() in 'a'..'z') cleaned else "ext_$cleaned"
        return withPrefix.ifBlank { "extension" }
    }
}
