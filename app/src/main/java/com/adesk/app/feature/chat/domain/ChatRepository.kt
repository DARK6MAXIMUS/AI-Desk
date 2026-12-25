package com.adesk.app.feature.chat.domain

import android.net.Uri
import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.shared.data.usecase.ImportedAttachment
import com.adesk.app.shared.domain.model.AttachmentEntity
import com.adesk.app.shared.domain.model.AttachmentMeta
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.MessageEntity
import com.adesk.app.shared.domain.model.ProviderEntity
import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.usecase.SearchMatch
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeChat(id: Long): Flow<ChatEntity?>
    fun observeRecentMessages(chatId: Long, limit: Int): Flow<List<MessageEntity>>
    fun observeMessageCount(chatId: Long): Flow<Int>
    fun observeAttachments(chatId: Long): Flow<List<AttachmentMeta>>
    fun observeTokenLimit(): Flow<Long>
    fun observeChatTokenLimit(chatId: Long): Flow<Long>
    fun observeAgentMode(): Flow<AgentMode>
    suspend fun setAgentMode(mode: AgentMode)
    suspend fun setNote(chatId: Long, isNote: Boolean)
    suspend fun getChat(id: Long): ChatEntity?
    suspend fun messageCount(chatId: Long): Int
    suspend fun messagesOnce(chatId: Long): List<MessageEntity>
    suspend fun saveDraft(id: Long, draft: String)
    suspend fun saveScroll(id: Long, index: Int)
    suspend fun setModel(id: Long, model: String)
    suspend fun setBackground(id: Long, path: String?)
    suspend fun updateMessage(message: MessageEntity)
    suspend fun addMessage(message: MessageEntity): Long
    suspend fun deleteMessage(id: Long)
    suspend fun recalculateTokens(chatId: Long)
    suspend fun runTerminalCommands(commands: List<String>, approval: String): List<TerminalCommandResult>
    fun recordBlockedCommand(command: String, reason: String): TerminalCommandResult
    fun cancelTerminalCommands()
    suspend fun addAttachment(attachment: AttachmentEntity): Long
    suspend fun setAttachmentStatus(id: Long, status: String, error: String?)
    suspend fun deleteAttachment(id: Long)
    suspend fun sendMessage(chatId: Long, text: String, insertUser: Boolean): Result<Unit>
    suspend fun importAttachment(chatId: Long, uri: Uri, placeholderId: Long): Result<ImportedAttachment>
    suspend fun searchInChat(chatId: Long, query: String): List<SearchMatch>
    suspend fun importBackground(chatId: Long, uri: Uri, screenW: Int, screenH: Int): Result<String>
    suspend fun deleteBackgroundFiles(chatId: Long)
    suspend fun deleteBackgroundExcept(chatId: Long, keepPath: String)
    suspend fun provider(id: Long): ProviderEntity?
    fun modelsOf(provider: ProviderEntity): List<String>
}
