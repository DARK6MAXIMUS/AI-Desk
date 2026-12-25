package com.adesk.app.shared.data.terminal

import android.content.Context
import com.adesk.app.shared.domain.model.TerminalCommandResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Постоянная оболочка /system/bin/sh с правами приложения (без root).
 * Процесс живёт между командами, поэтому cd, переменные окружения и функции
 * сохраняются. Команда передаётся через heredoc и eval, вывод объединяется (2>&1),
 * маркер в конце сообщает код возврата и текущую папку. По таймауту или остановке
 * оболочка перезапускается, папка восстанавливается. PTY нет: интерактивные
 * программы, которым нужен терминал (vi, top), не поддерживаются.
 */
class TerminalEngine(context: Context) {
    private val appContext = context.applicationContext
    private val workDir: File = File(appContext.filesDir, "terminal").apply { mkdirs() }
    private val mutex = Mutex()
    private val marker = "AI_DESK_END_" + UUID.randomUUID().toString().replace("-", "").take(12)

    @Volatile
    private var process: Process? = null

    @Volatile
    private var writer: BufferedWriter? = null

    @Volatile
    private var queue: LinkedBlockingQueue<String?>? = null

    @Volatile
    private var stopped: Boolean = false

    @Volatile
    var currentDir: String = workDir.absolutePath
        private set

    val homePath: String get() = workDir.absolutePath

    fun cancel() {
        stopped = true
        killShell()
    }

    suspend fun execute(command: String, timeoutMs: Long = DEFAULT_TIMEOUT_MS): TerminalCommandResult =
        mutex.withLock {
            val trimmed = command.trim()
            if (trimmed.isBlank()) {
                return@withLock TerminalCommandResult(
                    command = command,
                    stdout = "",
                    stderr = "Пустая команда",
                    exitCode = 1,
                    durationMs = 0,
                    workingDir = currentDir
                )
            }
            val start = System.currentTimeMillis()
            try {
                ensureShell()
                runInterruptible(Dispatchers.IO) { runCommand(trimmed, timeoutMs, start) }
            } catch (c: CancellationException) {
                killShell()
                throw c
            } catch (t: Throwable) {
                killShell()
                TerminalCommandResult(
                    command = trimmed,
                    stdout = "",
                    stderr = t.message ?: "Не удалось выполнить команду",
                    exitCode = 1,
                    durationMs = System.currentTimeMillis() - start,
                    workingDir = currentDir
                )
            }
        }

    private fun ensureShell() {
        val existing = process
        if (existing != null && existing.isAlive) return
        killShell()
        stopped = false
        val dir = File(currentDir).takeIf { it.isDirectory } ?: workDir
        val pb = ProcessBuilder("/system/bin/sh").directory(dir)
        val env = pb.environment()
        env["HOME"] = workDir.absolutePath
        env["PWD"] = dir.absolutePath
        env["TMPDIR"] = appContext.cacheDir.absolutePath
        env["TERM"] = "dumb"
        env["ENV"] = File(workDir, "env.sh").absolutePath
        val started = pb.start()
        val lines = LinkedBlockingQueue<String?>()
        Thread({
            try {
                BufferedReader(InputStreamReader(started.inputStream, Charsets.UTF_8)).use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        lines.offer(line)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                lines.offer(null)
            }
        }, "terminal-reader").apply {
            isDaemon = true
            start()
        }
        process = started
        writer = BufferedWriter(OutputStreamWriter(started.outputStream, Charsets.UTF_8))
        queue = lines
    }

    private fun killShell() {
        val p = process
        process = null
        writer = null
        queue?.offer(null)
        runCatching { p?.outputStream?.close() }
        runCatching { p?.destroyForcibly() }
    }

    private fun runCommand(command: String, timeoutMs: Long, start: Long): TerminalCommandResult {
        val w = writer ?: error("Оболочка не запущена")
        val q = queue ?: error("Оболочка не запущена")
        val script = buildString {
            append("__ai_cmd=$(cat <<'").append(marker).append("_CMD'\n")
            append(command).append('\n')
            append(marker).append("_CMD\n)\n")
            append("if [ -f \"\$HOME/env.sh\" ]; then . \"\$HOME/env.sh\" 2>/dev/null; fi\n")
            append("eval \"\$__ai_cmd\" 2>&1\n")
            append("__ai_ec=\$?\n")
            append("printf '\\n%s\\t%s\\t%s\\n' '").append(marker).append("' \"\$__ai_ec\" \"\$PWD\"\n")
            append("unset __ai_cmd __ai_ec\n")
        }
        w.write(script)
        w.flush()

        val output = StringBuilder()
        var truncated = false
        var exitCode = 1
        var cwd = currentDir
        var finished = false
        var timedOut = false
        var shellDied = false
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            val remaining = deadline - System.currentTimeMillis()
            if (remaining <= 0) {
                timedOut = true
                break
            }
            val line = q.poll(remaining, TimeUnit.MILLISECONDS)
            if (line == null) {
                if (System.currentTimeMillis() >= deadline) timedOut = true else shellDied = true
                break
            }
            if (line.startsWith(marker)) {
                val parts = line.split('\t')
                exitCode = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 1
                cwd = parts.getOrNull(2)?.trim().orEmpty().ifBlank { cwd }
                finished = true
                break
            }
            if (output.length + line.length + 1 <= MAX_OUTPUT_CHARS) {
                if (output.isNotEmpty()) output.append('\n')
                output.append(line)
            } else {
                truncated = true
            }
        }
        if (finished) {
            currentDir = cwd
            return TerminalCommandResult(
                command = command,
                stdout = output.toString().trimEnd('\n'),
                stderr = "",
                exitCode = exitCode,
                durationMs = System.currentTimeMillis() - start,
                truncated = truncated,
                workingDir = currentDir
            )
        }
        val wasStopped = stopped
        killShell()
        val message = when {
            timedOut -> "[команда остановлена по таймауту ${timeoutMs / 1000} с; оболочка перезапущена]"
            wasStopped -> "[команда остановлена пользователем; оболочка перезапущена]"
            shellDied -> "[оболочка завершилась (например, команда exit); сессия перезапущена]"
            else -> "[оболочка недоступна; сессия перезапущена]"
        }
        return TerminalCommandResult(
            command = command,
            stdout = output.toString().trimEnd('\n'),
            stderr = message,
            exitCode = if (timedOut) TIMEOUT_EXIT else STOPPED_EXIT,
            durationMs = System.currentTimeMillis() - start,
            timedOut = timedOut,
            truncated = truncated,
            workingDir = currentDir
        )
    }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 60_000L
        private const val MAX_OUTPUT_CHARS = 64 * 1024
        private const val TIMEOUT_EXIT = 124
        private const val STOPPED_EXIT = 130
    }
}
