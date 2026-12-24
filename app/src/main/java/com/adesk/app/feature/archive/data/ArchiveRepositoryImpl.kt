package com.adesk.app.feature.archive.data

import com.adesk.app.feature.archive.domain.ArchiveRepository
import com.adesk.app.shared.data.repository.ChatRepository
import com.adesk.app.shared.domain.model.ChatEntity
import kotlinx.coroutines.flow.Flow

class ArchiveRepositoryImpl(private val chats: ChatRepository) : ArchiveRepository {
    override fun observeArchived(): Flow<List<ChatEntity>> = chats.observeArchived()
    override fun searchArchived(query: String): Flow<List<ChatEntity>> = chats.searchArchived(query)
    override suspend fun restore(id: Long): Result<String?> = chats.restore(id)
    override suspend fun delete(id: Long) = chats.delete(id)
}
