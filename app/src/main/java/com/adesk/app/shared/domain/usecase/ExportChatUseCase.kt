package com.adesk.app.shared.domain.usecase

import com.adesk.app.shared.data.repository.ChatRepository
import com.adesk.app.core.datastore.SettingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat { MD, TXT }

data class ExportFile(
    val fileName: String,
    val mimeType: String,
    val content: String
)

class ExportChatUseCase(
    private val chatRepo: ChatRepository,
    private val settingsRepo: SettingsDataStore
) {
    suspend fun build(chatId: Long, format: ExportFormat): Result<ExportFile> {
        val chat = chatRepo.observeChat(chatId).first()
            ?: return Result.failure(IllegalStateException("Чат не найден"))
        val messages = chatRepo.messagesOnce(chatId)
            .filter { it.status == "sent" && it.content.isNotBlank() }
        if (messages.isEmpty()) return Result.failure(IllegalStateException("Чат пуст — экспортировать нечего"))
        val settings = settingsRepo.settings.first()
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date(chat.createdAt))
        val human = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val safeTitle = chat.title
            .replace(Regex("[^a-zA-Zа-яА-ЯёЁ0-9 _-]"), "")
            .trim().replace(Regex("\\s+"), "_")
            .ifBlank { "chat" }.take(40)
        val ext = if (format == ExportFormat.MD) "md" else "txt"
        val mime = if (format == ExportFormat.MD) "text/markdown" else "text/plain"

        val content = withContext(Dispatchers.Default) {
            buildString {
            if (format == ExportFormat.MD) {
                append("# ").append(chat.title).append("\n\n")
                if (settings.exportMetadata) {
                    append("- Модель: ").append(chat.model).append('\n')
                    append("- Создан: ").append(human.format(Date(chat.createdAt))).append('\n')
                    append("- Токенов: ").append(chat.tokensTotal).append('\n')
                    append("- Сообщений: ").append(messages.size).append("\n\n")
                }
                messages.forEach { m ->
                    val who = if (m.role == "user") "**Вы**" else "**Ассистент**"
                    val meta = if (m.role == "assistant" && settings.exportMetadata)
                        " (${m.model ?: chat.model}, ${m.tokensIn + m.tokensOut} ток.)" else ""
                    append(who).append(meta).append(":\n\n")
                    append(m.content).append("\n\n---\n\n")
                }
            } else {
                append(chat.title).append('\n')
                if (settings.exportMetadata) {
                    append("Модель: ").append(chat.model).append('\n')
                    append("Создан: ").append(human.format(Date(chat.createdAt))).append('\n')
                    append("Токенов: ").append(chat.tokensTotal).append('\n')
                    append("Сообщений: ").append(messages.size).append('\n')
                }
                append('\n')
                messages.forEach { m ->
                    val who = if (m.role == "user") "Вы" else "Ассистент"
                    val meta = if (m.role == "assistant" && settings.exportMetadata)
                        " (${m.model ?: chat.model}, ${m.tokensIn + m.tokensOut} ток.)" else ""
                    append("[").append(human.format(Date(m.createdAt))).append("] ")
                    append(who).append(meta).append(":\n")
                    append(m.content).append("\n\n")
                }
            }
            }
        }
        return Result.success(ExportFile("chat_${safeTitle}_$stamp.$ext", mime, content))
    }
}