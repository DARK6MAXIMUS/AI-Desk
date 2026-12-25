package com.adesk.app.shared.data.terminal

import android.content.Context
import com.adesk.app.shared.domain.model.TerminalCommandResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.concurrent.TimeUnit

/**
 * Оболочка Android для терминала и агента ИИ.
 * Команды выполняются через /system/bin/sh с правами приложения в отдельной
 * рабочей папке filesDir/terminal. Вывод ограничен по размеру, время — таймаутом.
 */
class TerminalEngine(context: Context) {
    private val appContext = context.applicationContext
    private val workDir: File = File(appContext.filesDir, "terminal").apply { mkdirs() }

    @Volatile
    private var current: Process? = null

    val homePath: String get() = workDir.absolutePath

    fun cancel() {
        current?.let { process -> runCatching { process.destroyForcibly() } }
    }

    suspend fun execute(command: String, timeoutMs: Long = DEFAULT_TIMEOUT_MS): TerminalCommandResult {
        val trimmed = command.trim()
        if (trimmed.isBlank()) {
            return TerminalCommandResult(command, "", "Пустая команда", 1, 0)
        }
        val start = System.currentTimeMillis()
        var process: Process? = null
        return try {
            runInterruptible(Dispatchers.IO) {
                val pb = ProcessBuilder("/system/bin/sh", "-c", trimmed)
                    .directory(workDir)
                    .redirectErrorStream(false)
                val env = pb.environment()
                env["HOME"] = workDir.absolutePath
                env["PWD"] = workDir.absolutePath
                env["TMPDIR"] = appContext.cacheDir.absolutePath
                env["TERM"] = "dumb"
                val started = pb.start()
                process = started
                current = started
                runCatching { started.outputStream.close() }
                val out = CappedBuffer(MAX_OUTPUT_BYTES)
                val err = CappedBuffer(MAX_OUTPUT_BYTES)
                val outThread = Thread { drain(started.inputStream, out) }.apply { isDaemon = true; start() }
                val errThread = Thread { drain(started.errorStream, err) }.apply { isDaemon = true; start() }
                val finished = started.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
                if (!finished) {
                    started.destroyForcibly()
                    started.waitFor(KILL_WAIT_MS, TimeUnit.MILLISECONDS)
                }
                outThread.join(JOIN_WAIT_MS)
                errThread.join(JOIN_WAIT_MS)
                val exit = if (finished) started.exitValue() else TIMEOUT_EXIT
                val stderr = buildString {
                    append(err.text())
                    if (!finished) {
                        if (isNotEmpty()) append('\n')
                        append("[команда остановлена по таймауту ${timeoutMs / 1000} с]")
                    }
                }
                TerminalCommandResult(
                    command = trimmed,
                    stdout = out.text(),
                    stderr = stderr,
                    exitCode = exit,
                    durationMs = System.currentTimeMillis() - start,
                    timedOut = !finished,
                    truncated = out.truncated || err.truncated
                )
            }
        } catch (t: Throwable) {
            runCatching { process?.destroyForcibly() }
            if (t is kotlinx.coroutines.CancellationException) throw t
            TerminalCommandResult(
                command = trimmed,
                stdout = "",
                stderr = t.message ?: "Не удалось выполнить команду",
                exitCode = 1,
                durationMs = System.currentTimeMillis() - start
            )
        } finally {
            if (current === process) current = null
        }
    }

    private fun drain(input: InputStream, buffer: CappedBuffer) {
        runCatching {
            input.use { stream ->
                val chunk = ByteArray(8 * 1024)
                while (true) {
                    val read = stream.read(chunk)
                    if (read < 0) break
                    buffer.write(chunk, read)
                }
            }
        }
    }

    private class CappedBuffer(private val maxBytes: Int) {
        private val out = ByteArrayOutputStream()
        @Volatile
        var truncated: Boolean = false
            private set

        fun write(buffer: ByteArray, length: Int) {
            synchronized(this) {
                val room = maxBytes - out.size()
                if (room > 0) out.write(buffer, 0, minOf(length, room))
                if (length > room) truncated = true
            }
        }

        fun text(): String = synchronized(this) {
            out.toByteArray().toString(Charsets.UTF_8).trimEnd()
        }
    }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 30_000L
        private const val MAX_OUTPUT_BYTES = 64 * 1024
        private const val KILL_WAIT_MS = 2_000L
        private const val JOIN_WAIT_MS = 1_500L
        private const val TIMEOUT_EXIT = 124
    }
}
