package com.adesk.app.shared.domain.usecase

import com.adesk.app.shared.data.repository.ChatRepository
import com.adesk.app.shared.domain.model.MessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SearchMatch(val messageId: Long, val position: Int)

/**
 * Поиск по чату: регистронезависимо, по текстовым сообщениям.
 * Чистое ядро findMatches покрыто unit-тестами.
 */
class SearchInChatUseCase(private val chatRepo: ChatRepository) {
    suspend operator fun invoke(chatId: Long, query: String): List<SearchMatch> =
        withContext(Dispatchers.Default) {
            findMatches(chatRepo.messagesOnce(chatId), query)
        }

    companion object {
        fun findMatches(messages: List<MessageEntity>, query: String): List<SearchMatch> {
            val q = query.trim()
            if (q.isBlank()) return emptyList()
            return messages.mapIndexedNotNull { index, m ->
                if (m.content.contains(q, ignoreCase = true)) SearchMatch(m.id, index) else null
            }
        }
    }
}
