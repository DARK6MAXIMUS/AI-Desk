package com.adesk.app.feature.home.domain

import com.adesk.app.shared.data.update.UpdateState
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.CreateChatResult
import com.adesk.app.shared.domain.model.ProviderEntity
import com.adesk.app.shared.domain.usecase.ExportFile
import com.adesk.app.shared.domain.usecase.ExportFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface HomeRepository {
    val updateState: StateFlow<UpdateState>
    fun observeActiveChats(): Flow<List<ChatEntity>>
    fun searchActiveChats(query: String): Flow<List<ChatEntity>>
    fun observeProviders(): Flow<List<ProviderEntity>>
    fun observeTokenLimit(): Flow<Long>
    fun modelsOf(provider: ProviderEntity): List<String>
    suspend fun create(title: String, providerId: Long?, model: String): Result<CreateChatResult>
    suspend fun rename(id: Long, title: String)
    suspend fun delete(id: Long)
    suspend fun duplicate(id: Long): Result<Long>
    suspend fun archive(id: Long)
    suspend fun export(chatId: Long, format: ExportFormat): Result<ExportFile>
}
