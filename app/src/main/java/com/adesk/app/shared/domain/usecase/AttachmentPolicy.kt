package com.adesk.app.shared.domain.usecase

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Чистая политика вложений: без Android, покрыта unit-тестами.
 */
object AttachmentPolicy {
    const val MAX_SIZE_BYTES = 20L * 1024 * 1024
    const val MAX_TEXT_CHARS = 200_000
    const val READ_TIMEOUT_MS = 15_000L
    const val CONTEXT_WARN_CHARS = 12_000

    private val SUPPORTED_EXT = setOf("txt", "md", "markdown", "text", "log")

    /** null = формат допустим; иначе текст явного отказа. */
    fun validate(fileName: String, mime: String, sizeBytes: Long): String? {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val extOk = ext in SUPPORTED_EXT
        val mimeTextOk = mime.startsWith("text/") && ext.isBlank()
        if (!extOk && !mimeTextOk) return "Этот формат пока не поддерживается. Выберите текстовый файл .txt или .md."
        if (sizeBytes > MAX_SIZE_BYTES) return "Файл больше 20 МБ. Выберите файл поменьше."
        return null
    }

    fun estimateTokens(chars: Int): Int = max(1, (chars / 2.5).roundToInt())

    fun sizeWarning(chars: Int): String? =
        if (chars > CONTEXT_WARN_CHARS) "Файл большой: ИИ прочитает только первые $CONTEXT_WARN_CHARS символов." else null
}