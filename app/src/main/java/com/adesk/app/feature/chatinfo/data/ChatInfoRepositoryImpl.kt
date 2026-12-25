package com.adesk.app.feature.chatinfo.data

import com.adesk.app.core.datastore.SettingsDataStore
import com.adesk.app.feature.chatinfo.domain.ChatInfoRepository
import com.adesk.app.shared.data.repository.ChatRepository
import com.adesk.app.shared.data.repository.PromptRepository
import com.adesk.app.shared.data.repository.ProviderRepository
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.PromptEntity
import com.adesk.app.shared.domain.model.ProviderEntity
import com.adesk.app.shared.domain.usecase.ExportChatUseCase
import com.adesk.app.shared.domain.usecase.ExportFile
import com.adesk.app.shared.domain.usecase.ExportFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ChatInfoRepositoryImpl(
    private val chats: ChatRepository,
    private val providers: ProviderRepository,
    private val prompts: PromptRepository,
    private val exportUseCase: ExportChatUseCase,
    private val settings: SettingsDataStore
) : ChatInfoRepository {
    override fun observeChat(id: Long): Flow<ChatEntity?> = chats.observeChat(id)
    override fun observeTokenLimit(): Flow<Long> = settings.settings.map { it.chatTokenLimit.toLong() }
    override suspend fun getChat(id: Long): ChatEntity? = chats.observeChat(id).first()
    override suspend fun messageCounts(id: Long): Pair<Int, Int> = chats.messageCounts(id)
    override suspend fun provider(id: Long): ProviderEntity? = providers.getById(id)
    override suspend fun promptForChat(promptId: Long?): PromptEntity? = prompts.resolveForChat(promptId)
    override suspend fun rename(id: Long, title: String) = chats.rename(id, title)
    override suspend fun duplicate(id: Long): Result<Long> = chats.duplicate(id)
    override suspend fun delete(id: Long) = chats.delete(id)
    override suspend fun archive(id: Long) = chats.archive(id)
    override suspend fun export(chatId: Long, format: ExportFormat): Result<ExportFile> = exportUseCase.build(chatId, format)
}
