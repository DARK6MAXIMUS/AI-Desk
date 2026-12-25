package com.adesk.app.shared.domain.usecase

import kotlin.math.max
import kotlin.math.roundToInt

enum class AttachmentKind { TEXT, PDF, DOCX, IMAGE }

/**
 * Чистая политика вложений: без Android, покрыта unit-тестами.
 */
object AttachmentPolicy {
    const val MAX_SIZE_BYTES = 20L * 1024 * 1024
    const val MAX_IMAGE_BYTES = 8L * 1024 * 1024
    const val MAX_TEXT_CHARS = 200_000
    const val READ_TIMEOUT_MS = 20_000L
    const val CONTEXT_WARN_CHARS = 12_000

    private const val DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    private val TEXT_EXT = setOf("txt", "md", "markdown", "text", "log")
    private val IMAGE_EXT = setOf("png", "jpg", "jpeg", "webp")

    fun kindOf(fileName: String, mime: String): AttachmentKind? {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val m = mime.lowercase()
        return when {
            m.startsWith("text/") || ext in TEXT_EXT -> AttachmentKind.TEXT
            m == "application/pdf" || ext == "pdf" -> AttachmentKind.PDF
            m == DOCX_MIME || ext == "docx" -> AttachmentKind.DOCX
            m.startsWith("image/") || ext in IMAGE_EXT -> AttachmentKind.IMAGE
            else -> null
        }
    }

    fun imageMime(fileName: String, mime: String): String {
        if (mime.startsWith("image/")) return mime.lowercase()
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            "jpg", "jpeg" -> "image/jpeg"
            else -> "image/jpeg"
        }
    }

    /** null = формат допустим; иначе текст явного отказа. */
    fun validate(fileName: String, mime: String, sizeBytes: Long): String? {
        val kind = kindOf(fileName, mime)
            ?: return "Этот формат не поддерживается. Выберите .txt, .md, PDF, DOCX или изображение PNG/JPEG/WebP."
        if (kind == AttachmentKind.IMAGE && sizeBytes > MAX_IMAGE_BYTES) {
            return "Изображение больше 8 МБ. Выберите файл поменьше."
        }
        if (kind != AttachmentKind.IMAGE && sizeBytes > MAX_SIZE_BYTES) {
            return "Файл больше 20 МБ. Выберите файл поменьше."
        }
        return null
    }

    fun estimateTokens(chars: Int): Int = max(1, (chars / 2.5).roundToInt())

    fun sizeWarning(chars: Int): String? =
        if (chars > CONTEXT_WARN_CHARS) "Файл большой: ИИ прочитает только первые $CONTEXT_WARN_CHARS символов." else null
}
