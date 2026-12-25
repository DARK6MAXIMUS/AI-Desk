package com.adesk.app.shared.data.usecase

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Xml
import com.adesk.app.core.util.AppLogger
import com.adesk.app.shared.data.repository.ChatRepository
import com.adesk.app.shared.domain.model.AttachmentEntity
import com.adesk.app.shared.domain.usecase.AttachmentKind
import com.adesk.app.shared.domain.usecase.AttachmentPolicy
import com.adesk.app.shared.domain.usecase.readAttachmentStream
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

data class ImportedAttachment(
    val attachment: AttachmentEntity,
    val warning: String?
)

/**
 * Сквозной импорт вложений: текст читается потоково, PDF извлекается PDFBox,
 * DOCX разбирается из word/document.xml, изображение готовится как Base64 data URI.
 */
class ImportAttachmentUseCase(
    private val context: Context,
    private val chatRepo: ChatRepository
) {
    private var pdfInitialized = false

    suspend operator fun invoke(
        chatId: Long,
        uri: Uri,
        placeholderId: Long? = null
    ): Result<ImportedAttachment> {
        val meta = withContext(Dispatchers.IO) { readMeta(uri) }
        val refusal = AttachmentPolicy.validate(meta.name, meta.mime, meta.size)
        if (refusal != null) return fail(placeholderId, refusal)
        val kind = AttachmentPolicy.kindOf(meta.name, meta.mime)
            ?: return fail(placeholderId, "Этот формат не поддерживается.")

        return try {
            val extracted = withTimeout(AttachmentPolicy.READ_TIMEOUT_MS) {
                withContext(Dispatchers.IO) { extract(uri, meta, kind) }
            }
            val text = extracted.text.trim()
            if (text.isBlank()) return fail(placeholderId, "В файле нет текста. Выберите другой файл.")

            val oldAttachment = placeholderId?.let { chatRepo.attachmentById(it) }
            if (placeholderId != null && oldAttachment == null) {
                return Result.failure(IllegalStateException("Вложение было удалено"))
            }
            val oldTokens = oldAttachment?.tokensEst ?: 0
            val entity = AttachmentEntity(
                id = placeholderId ?: 0,
                chatId = chatId,
                name = meta.name,
                text = text,
                tokensEst = extracted.tokensEst,
                status = "ready",
                sizeBytes = extracted.sizeBytes,
                mime = extracted.mime,
                cachedPath = "",
                sourceUri = uri.toString()
            )
            if (placeholderId != null) chatRepo.updateAttachment(entity) else chatRepo.addAttachment(entity)
            chatRepo.addTokens(chatId, (extracted.tokensEst - oldTokens).toLong())
            val warning = buildString {
                if (extracted.truncated) append("Текст обрезан до ${AttachmentPolicy.MAX_TEXT_CHARS} символов. ")
                if (kind != AttachmentKind.IMAGE) {
                    AttachmentPolicy.sizeWarning(text.length)?.let { append(it) }
                }
                extracted.warning?.let { append(it) }
            }
            Result.success(ImportedAttachment(entity, warning.trim().ifBlank { null }))
        } catch (t: TimeoutCancellationException) {
            AppLogger.info("Attachment", "Таймаут чтения файла")
            fail(placeholderId, "Файл обрабатывается слишком долго. Попробуйте ещё раз.")
        } catch (c: CancellationException) {
            throw c
        } catch (t: Exception) {
            AppLogger.error("Attachment", "Не удалось прочитать файл", t)
            fail(placeholderId, t.message ?: "Не удалось прочитать файл. Попробуйте ещё раз.")
        }
    }

    private fun extract(uri: Uri, meta: Meta, kind: AttachmentKind): Extracted = when (kind) {
        AttachmentKind.TEXT -> extractText(uri, meta)
        AttachmentKind.PDF -> extractPdf(uri, meta)
        AttachmentKind.DOCX -> extractDocx(uri, meta)
        AttachmentKind.IMAGE -> extractImage(uri, meta)
    }

    private fun extractText(uri: Uri, meta: Meta): Extracted {
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Не удалось открыть файл. Попробуйте выбрать его ещё раз.")
        input.use { stream ->
            val read = readAttachmentStream(
                input = stream,
                maxChars = AttachmentPolicy.MAX_TEXT_CHARS,
                maxBytes = AttachmentPolicy.MAX_SIZE_BYTES
            )
            if (read.tooLarge) error("Файл больше 20 МБ. Выберите файл поменьше.")
            return Extracted(
                text = read.text,
                tokensEst = AttachmentPolicy.estimateTokens(read.text.length),
                sizeBytes = meta.size.takeIf { it >= 0 } ?: read.sizeBytes,
                mime = meta.mime.ifBlank { "text/plain" },
                truncated = read.truncated,
                warning = null
            )
        }
    }

    private fun extractPdf(uri: Uri, meta: Meta): Extracted {
        if (!pdfInitialized) {
            PDFBoxResourceLoader.init(context.applicationContext)
            pdfInitialized = true
        }
        val input = context.contentResolver.openInputStream(uri) ?: error("Не удалось открыть PDF.")
        val raw = input.use { stream ->
            PDDocument.load(stream).use { doc -> PDFTextStripper().getText(doc) }
        }
        return textResult(raw, meta, meta.mime.ifBlank { "application/pdf" })
    }

    private fun extractDocx(uri: Uri, meta: Meta): Extracted {
        val input = context.contentResolver.openInputStream(uri) ?: error("Не удалось открыть DOCX.")
        val raw = input.use { stream -> parseDocx(stream) }
        return textResult(raw, meta, meta.mime)
    }

    private fun parseDocx(input: InputStream): String {
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null && entry.name != "word/document.xml") {
                zip.closeEntry()
                entry = zip.nextEntry
            }
            if (entry == null) error("В DOCX не найден основной текст.")
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(zip, "UTF-8")
            val text = StringBuilder()
            var truncated = false
            fun add(value: String) {
                if (truncated) return
                val room = AttachmentPolicy.MAX_TEXT_CHARS - text.length
                if (value.length > room) {
                    if (room > 0) text.append(value, 0, room)
                    truncated = true
                } else {
                    text.append(value)
                }
            }
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT && !truncated) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "w:t" -> add(parser.nextText())
                        "w:tab" -> add("\t")
                        "w:br", "w:cr", "w:tr" -> add("\n")
                    }
                } else if (event == XmlPullParser.END_TAG && parser.name == "w:p") {
                    add("\n")
                }
                event = parser.next()
            }
            return text.toString()
        }
    }

    private fun extractImage(uri: Uri, meta: Meta): Extracted {
        val input = context.contentResolver.openInputStream(uri) ?: error("Не удалось открыть изображение.")
        val bytes = input.use { readBytesLimited(it, AttachmentPolicy.MAX_IMAGE_BYTES) }
        if (bytes.size.toLong() > AttachmentPolicy.MAX_IMAGE_BYTES) {
            error("Изображение больше 8 МБ. Выберите файл поменьше.")
        }
        val mime = AttachmentPolicy.imageMime(meta.name, meta.mime)
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return Extracted(
            text = "data:$mime;base64,$base64",
            tokensEst = 0,
            sizeBytes = bytes.size.toLong(),
            mime = mime,
            truncated = false,
            warning = "Изображение отправляется только моделям с поддержкой зрения. "
        )
    }

    private fun readBytesLimited(input: InputStream, limit: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            out.write(buffer, 0, read)
            if (total > limit) break
        }
        return out.toByteArray()
    }

    private fun textResult(raw: String, meta: Meta, mime: String): Extracted {
        val truncated = raw.length > AttachmentPolicy.MAX_TEXT_CHARS
        val limited = if (truncated) raw.take(AttachmentPolicy.MAX_TEXT_CHARS) else raw
        return Extracted(
            text = limited,
            tokensEst = AttachmentPolicy.estimateTokens(limited.length),
            sizeBytes = meta.size.takeIf { it >= 0 } ?: 0L,
            mime = mime.ifBlank { "application/octet-stream" },
            truncated = truncated,
            warning = null
        )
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

    private data class Extracted(
        val text: String,
        val tokensEst: Int,
        val sizeBytes: Long,
        val mime: String,
        val truncated: Boolean,
        val warning: String?
    )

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
