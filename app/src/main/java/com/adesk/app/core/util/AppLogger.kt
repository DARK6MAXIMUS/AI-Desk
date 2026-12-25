package com.adesk.app.core.util

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Текстовый журнал приложения: filesDir/logs/aidesk.log.
 * Пишем только события и ошибки, без ключей, паролей и текста переписки.
 * Запись идёт строго в одном фоновом потоке, чтобы не блокировать главный
 * поток и не плодить корутины на каждую строку.
 */
object AppLogger {
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "ai-desk-logger").apply { isDaemon = true }
    }
    private val scope = CoroutineScope(SupervisorJob() + executor.asCoroutineDispatcher())
    private var logFile: File? = null

    fun init(context: Context) {
        val dir = File(context.filesDir, "logs").apply { mkdirs() }
        logFile = File(dir, "aidesk.log")
    }

    fun info(tag: String, message: String) = write("I", tag, message, null)

    fun warn(tag: String, message: String) = write("W", tag, message, null)

    fun debug(tag: String, message: String) = write("D", tag, message, null)

    fun error(tag: String, message: String, throwable: Throwable? = null) =
        write("E", tag, message, throwable)

    fun file(context: Context): File = File(File(context.filesDir, "logs"), "aidesk.log")

    fun clear(context: Context) {
        val target = file(context)
        scope.launch {
            runCatching { target.writeText("") }
        }
    }

    private fun write(level: String, tag: String, message: String, throwable: Throwable?) {
        val target = logFile ?: return
        val suffix = throwable?.let { " (${it.javaClass.simpleName}: ${it.message.orEmpty().take(200)})" }.orEmpty()
        val now = Date()
        scope.launch {
            runCatching {
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(now)
                target.parentFile?.mkdirs()
                if (target.length() > MAX_BYTES) {
                    val old = File(target.parentFile, "aidesk.old.log")
                    old.delete()
                    target.renameTo(old)
                }
                target.appendText("$stamp $level/$tag $message$suffix\n")
            }
        }
    }

    private const val MAX_BYTES = 512L * 1024
}
