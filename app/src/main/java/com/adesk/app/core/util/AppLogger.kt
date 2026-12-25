package com.adesk.app.core.util

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Текстовый журнал приложения: filesDir/logs/aidesk.log.
 * Пишем только события и ошибки, без ключей, паролей и текста переписки.
 */
object AppLogger {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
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
        synchronized(lock) {
            runCatching { file(context).writeText("") }
        }
    }

    private fun write(level: String, tag: String, message: String, throwable: Throwable?) {
        val target = logFile ?: return
        val suffix = throwable?.let { " (${it.javaClass.simpleName}: ${it.message.orEmpty().take(200)})" }.orEmpty()
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        scope.launch {
            synchronized(lock) {
                runCatching {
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
    }

    private const val MAX_BYTES = 512L * 1024
}
