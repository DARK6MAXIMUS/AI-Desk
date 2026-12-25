package com.adesk.app.feature.chat.data

import android.net.Uri
import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.datastore.SettingsDataStore
import com.adesk.app.feature.chat.domain.ChatRepository
import com.adesk.app.shared.data.media.BackgroundStore
import com.adesk.app.shared.data.repository.ProviderRepository
import com.adesk.app.shared.data.usecase.ImportAttachmentUseCase
import com.adesk.app.shared.data.usecase.ImportedAttachment
import com.adesk.app.shared.domain.model.AttachmentEntity
import com.adesk.app.shared.domain.model.AttachmentMeta
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.MessageEntity
import com.adesk.app.shared.domain.model.ProviderEntity
import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.usecase.AgentCommandRunner
import com.adesk.app.shared.domain.usecase.SearchInChatUseCase
import com.adesk.app.shared.domain.usecase.SearchMatch
import com.adesk.app.shared.domain.usecase.SendMessageUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.adesk.app.shared.data.repository.ChatRepository as SharedChatRepository

class ChatRepositoryImpl(
    private val chats: SharedChatRepository,
    private val providers: ProviderRepository,
    private val sendMessageUseCase: SendMessageUseCase,
    private val importAttachmentUseCase: ImportAttachmentUseCase,
    private val searchInChatUseCase: SearchInChatUseCase,
    private val backgroundStore: BackgroundStore,
    private val settings: SettingsDataStore,
    private val agentCommands: AgentCommandRunner
) : ChatRepository {
    override fun observeChat(id: Long): Flow<ChatEntity?> = chats.observeChat(id)
    override fun observeRecentMessages(chatId: Long, limit: Int): Flow<List<MessageEntity>> =
        chats.observeRecentMessages(chatId, limit)
    override fun observeMessageCount(chatId: Long): Flow<Int> = chats.observeMessageCount(chatId)
    override fun observeAttachments(chatId: Long): Flow<List<AttachmentMeta>> = chats.observeAttachments(chatId)
    override fun observeTokenLimit(): Flow<Long> = settings.settings.map { it.chatTokenLimit.toLong() }
    override fun observeChatTokenLimit(chatId: Long): Flow<Long> =
        combine(settings.settings, chats.observeChat(chatId)) { s, c ->
            (c?.tokenLimit ?: s.chatTokenLimit).toLong()
        }
    override fun observeAgentMode(): Flow<AgentMode> = settings.settings.map { it.agentMode }
    override suspend fun setAgentMode(mode: AgentMode) = settings.setAgentMode(mode)
    override suspend fun setNote(chatId: Long, isNote: Boolean) = chats.setNote(chatId, isNote)
    override suspend fun getChat(id: Long): ChatEntity? = chats.observeChat(id).first()
    override suspend fun messageCount(chatId: Long): Int = chats.messageCount(chatId)
    override suspend fun messagesOnce(chatId: Long): List<MessageEntity> = chats.messagesOnce(chatId)
    override suspend fun saveDraft(id: Long, draft: String) = chats.saveDraft(id, draft)
    override suspend fun saveScroll(id: Long, index: Int) = chats.saveScroll(id, index)
    override suspend fun setModel(id: Long, model: String) = chats.setModel(id, model)
    override suspend fun setBackground(id: Long, path: String?) = chats.setBackground(id, path)
    override suspend fun updateMessage(message: MessageEntity) = chats.updateMessage(message)
    override suspend fun addMessage(message: MessageEntity): Long = chats.addMessage(message)
    override suspend fun deleteMessage(id: Long) = chats.deleteMessage(id)
    override suspend fun recalculateTokens(chatId: Long) = chats.recalculateTokens(chatId)
    override suspend fun runTerminalCommands(commands: List<String>, approval: String): List<TerminalCommandResult> =
        agentCommands.run(commands, approval, "agent")
    override fun recordBlockedCommand(command: String, reason: String): TerminalCommandResult =
        agentCommands.recordBlocked(command, reason)
    override fun cancelTerminalCommands() = agentCommands.cancel()
    override suspend fun addAttachment(attachment: AttachmentEntity): Long = chats.addAttachment(attachment)
    override suspend fun setAttachmentStatus(id: Long, status: String, error: String?) =
        chats.setAttachmentStatus(id, status, error)
    override suspend fun deleteAttachment(id: Long) = chats.deleteAttachment(id)
    override suspend fun sendMessage(chatId: Long, text: String, insertUser: Boolean): Result<Unit> =
        sendMessageUseCase(chatId, text, insertUser)
    override suspend fun importAttachment(chatId: Long, uri: Uri, placeholderId: Long): Result<ImportedAttachment> =
        importAttachmentUseCase(chatId, uri, placeholderId)
    override suspend fun searchInChat(chatId: Long, query: String): List<SearchMatch> =
        searchInChatUseCase(chatId, query)
    override suspend fun importBackground(chatId: Long, uri: Uri, screenW: Int, screenH: Int): Result<String> =
        backgroundStore.importAndCrop(chatId, uri, screenW, screenH)
    override suspend fun deleteBackgroundFiles(chatId: Long) = backgroundStore.delete(chatId)
    override suspend fun deleteBackgroundExcept(chatId: Long, keepPath: String) =
        backgroundStore.deleteAllExcept(chatId, keepPath)
    override suspend fun provider(id: Long): ProviderEntity? = providers.getById(id)
    override fun modelsOf(provider: ProviderEntity): List<String> = providers.modelsOf(provider)
}
