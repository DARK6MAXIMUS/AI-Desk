package com.adesk.app.feature.home.data

import com.adesk.app.core.datastore.SettingsDataStore
import com.adesk.app.feature.home.domain.HomeRepository
import com.adesk.app.shared.data.repository.ChatRepository
import com.adesk.app.shared.data.repository.ProviderRepository
import com.adesk.app.shared.data.update.UpdateRepository
import com.adesk.app.shared.data.update.UpdateState
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.CreateChatResult
import com.adesk.app.shared.domain.model.ProviderEntity
import com.adesk.app.shared.domain.usecase.ExportChatUseCase
import com.adesk.app.shared.domain.usecase.ExportFile
import com.adesk.app.shared.domain.usecase.ExportFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

class HomeRepositoryImpl(
    private val chats: ChatRepository,
    private val providers: ProviderRepository,
    private val exportUseCase: ExportChatUseCase,
    private val updates: UpdateRepository,
    private val settings: SettingsDataStore
) : HomeRepository {
    override val updateState: StateFlow<UpdateState> = updates.state
    override fun observeActiveChats(): Flow<List<ChatEntity>> = chats.observeActive()
    override fun searchActiveChats(query: String): Flow<List<ChatEntity>> = chats.searchActive(query)
    override fun observeProviders(): Flow<List<ProviderEntity>> = providers.observeAll()
    override fun observeTokenLimit(): Flow<Long> = settings.settings.map { it.chatTokenLimit.toLong() }
    override fun modelsOf(provider: ProviderEntity): List<String> = providers.modelsOf(provider)
    override suspend fun create(title: String, providerId: Long?, model: String): Result<CreateChatResult> =
        chats.create(title, providerId, model)
    override suspend fun rename(id: Long, title: String) = chats.rename(id, title)
    override suspend fun delete(id: Long) = chats.delete(id)
    override suspend fun duplicate(id: Long): Result<Long> = chats.duplicate(id)
    override suspend fun archive(id: Long) = chats.archive(id)
    override suspend fun export(chatId: Long, format: ExportFormat): Result<ExportFile> =
        exportUseCase.build(chatId, format)
}
