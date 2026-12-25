package com.adesk.app.feature.chat

import android.net.Uri
import com.adesk.app.shared.domain.model.AttachmentEntity
import com.adesk.app.shared.domain.model.AttachmentMeta
import com.adesk.app.core.util.AppLogger
import com.adesk.app.feature.chat.domain.ChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class ChatAttachmentController(
    private val chatId: Long,
    private val chatRepo: ChatRepository,
    private val scope: CoroutineScope,
    private val updateUi: ((ChatUiState) -> ChatUiState) -> Unit
) {
    private var importJob: Job? = null

    fun attachDocument(uri: Uri) {
        importJob?.cancel()
        importJob = scope.launch {
            val placeholderId = chatRepo.addAttachment(
                AttachmentEntity(
                    chatId = chatId,
                    name = "Чтение…",
                    text = "",
                    tokensEst = 0,
                    status = "reading",
                    sourceUri = uri.toString()
                )
            )
            runImport(uri, placeholderId)
        }
    }

    fun retryAttach(attachment: AttachmentMeta) {
        val uri = Uri.parse(attachment.sourceUri)
        importJob?.cancel()
        importJob = scope.launch {
            chatRepo.setAttachmentStatus(attachment.id, "reading", null)
            runImport(uri, attachment.id)
        }
    }

    fun cancelAttach(attachment: AttachmentMeta) {
        importJob?.cancel()
        scope.launch {
            chatRepo.setAttachmentStatus(attachment.id, "error", "Вы остановили чтение файла")
        }
    }

    private suspend fun runImport(uri: Uri, placeholderId: Long) {
        chatRepo.importAttachment(chatId, uri, placeholderId).fold(
            onSuccess = { result ->
                updateUi {
                    it.copy(
                        message = result.warning
                            ?: "Файл «${result.attachment.name}» добавлен. Примерно ${result.attachment.tokensEst} токенов."
                    )
                }
            },
            onFailure = { error ->
                AppLogger.error("Attachment", "Ошибка импорта вложения", error)
                updateUi { it.copy(message = error.message ?: "Не удалось прочитать файл. Попробуйте ещё раз.") }
            }
        )
    }

    fun removeAttachment(attachment: AttachmentMeta) {
        scope.launch {
            chatRepo.deleteAttachment(attachment.id)
            chatRepo.recalculateTokens(chatId)
            updateUi { it.copy(message = "Файл удалён. Место в чате освобождено.") }
        }
    }

    fun applyBackground(uri: Uri, screenW: Int, screenH: Int) {
        scope.launch {
            chatRepo.importBackground(chatId, uri, screenW, screenH).fold(
                onSuccess = { path ->
                    chatRepo.setBackground(chatId, path)
                    chatRepo.deleteBackgroundExcept(chatId, path)
                    updateUi { it.copy(showBackgroundMenu = false, message = "Фон установлен") }
                },
                onFailure = { error ->
                    updateUi {
                        it.copy(
                            showBackgroundMenu = false,
                            message = error.message ?: "Не удалось установить фон. Попробуйте другую картинку."
                        )
                    }
                }
            )
        }
    }

    fun removeBackground() {
        scope.launch {
            chatRepo.setBackground(chatId, null)
            chatRepo.deleteBackgroundFiles(chatId)
            updateUi { it.copy(showBackgroundMenu = false, message = "Фон убран") }
        }
    }
}
