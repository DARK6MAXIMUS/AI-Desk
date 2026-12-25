package com.adesk.app.shared.data.usecase

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.adesk.app.core.util.AppLogger
import com.adesk.app.shared.domain.model.AttachmentEntity
import com.adesk.app.shared.data.repository.ChatRepository
import com.adesk.app.shared.domain.usecase.AttachmentPolicy
import com.adesk.app.shared.domain.usecase.readAttachmentStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

data class ImportedAttachment(
    val attachment: AttachmentEntity,
    val warning: String?
)

/**
 * Сквозной импорт txt/md. Если передан placeholderId — обновляет существующую
 * плашку (reading → ready/error), иначе создаёт новую. Отмена не глотается.
 */
class ImportAttachmentUseCase(
    private val context: Context,
    private val chatRepo: ChatRepository
) {
    suspend operator fun invoke(
        chatId: Long,
        uri: Uri,
        placeholderId: Long? = null
    ): Result<ImportedAttachment> {
        val meta = withContext(Dispatchers.IO) { readMeta(uri) }
        val refusal = AttachmentPolicy.validate(meta.name, meta.mime, meta.size)
        if (refusal != null) return fail(placeholderId, refusal)

        return try {
            val streamRead = withTimeout(AttachmentPolicy.READ_TIMEOUT_MS) {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        readAttachmentStream(
                            input = input,
                            maxChars = AttachmentPolicy.MAX_TEXT_CHARS,
                            maxBytes = AttachmentPolicy.MAX_SIZE_BYTES
                        )
                    } ?: error("Не удалось открыть файл. Попробуйте выбрать его ещё раз.")
                }
            }
            if (streamRead.tooLarge) {
                return fail(placeholderId, "Файл больше 20 МБ. Выберите файл поменьше.")
            }
            val text = streamRead.text.trim()
            if (text.isBlank()) return fail(placeholderId, "В файле нет текста. Выберите другой файл.")

            val oldAttachment = placeholderId?.let { chatRepo.attachmentById(it) }
            if (placeholderId != null && oldAttachment == null) {
                return Result.failure(IllegalStateException("Вложение было удалено"))
            }
            val oldTokens = oldAttachment?.tokensEst ?: 0
            val tokens = AttachmentPolicy.estimateTokens(text.length)
            val entity = AttachmentEntity(
                id = placeholderId ?: 0,
                chatId = chatId,
                name = meta.name,
                text = text,
                tokensEst = tokens,
                status = "ready",
                sizeBytes = meta.size.takeIf { it >= 0 } ?: streamRead.sizeBytes,
                mime = meta.mime,
                cachedPath = "",
                sourceUri = uri.toString()
            )
            if (placeholderId != null) chatRepo.updateAttachment(entity) else chatRepo.addAttachment(entity)
            chatRepo.addTokens(chatId, (tokens - oldTokens).toLong())
            val warning = buildString {
                if (streamRead.truncated) append("Текст обрезан до ${AttachmentPolicy.MAX_TEXT_CHARS} символов. ")
                AttachmentPolicy.sizeWarning(text.length)?.let { append(it) }
            }
            Result.success(ImportedAttachment(entity, warning.trim().ifBlank { null }))
        } catch (t: TimeoutCancellationException) {
            AppLogger.info("Attachment", "Таймаут чтения файла")
            fail(placeholderId, "Файл читается слишком долго. Попробуйте ещё раз.")
        } catch (c: CancellationException) {
            throw c
        } catch (t: Exception) {
            AppLogger.error("Attachment", "Не удалось прочитать файл", t)
            fail(placeholderId, t.message ?: "Не удалось прочитать файл. Попробуйте ещё раз.")
        }
    }

    private suspend fun fail(placeholderId: Long?, message: String): Result<ImportedAttachment> {
        if (placeholderId != null) {
            try {
                chatRepo.setAttachmentStatus(placeholderId, "error", message)
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
            }
        }
        return Result.failure(IllegalArgumentException(message))
    }

    private data class Meta(val name: String, val mime: String, val size: Long)

    private fun readMeta(uri: Uri): Meta {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "document"
        var size = -1L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) cursor.getString(nameIdx)?.let { name = it }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        val mime = context.contentResolver.getType(uri).orEmpty()
        return Meta(name, mime, size)
    }
}
