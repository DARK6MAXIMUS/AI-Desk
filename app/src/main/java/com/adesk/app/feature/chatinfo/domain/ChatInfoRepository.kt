package com.adesk.app.feature.chatinfo.domain

import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.PromptEntity
import com.adesk.app.shared.domain.model.ProviderEntity
import com.adesk.app.shared.domain.usecase.ExportFile
import com.adesk.app.shared.domain.usecase.ExportFormat
import kotlinx.coroutines.flow.Flow

interface ChatInfoRepository {
    fun observeChat(id: Long): Flow<ChatEntity?>
    fun observeTokenLimit(): Flow<Long>
    suspend fun getChat(id: Long): ChatEntity?
    suspend fun messageCounts(id: Long): Pair<Int, Int>
    suspend fun provider(id: Long): ProviderEntity?
    suspend fun promptForChat(promptId: Long?): PromptEntity?
    suspend fun rename(id: Long, title: String)
    suspend fun duplicate(id: Long): Result<Long>
    suspend fun delete(id: Long)
    suspend fun archive(id: Long)
    suspend fun export(chatId: Long, format: ExportFormat): Result<ExportFile>
}
