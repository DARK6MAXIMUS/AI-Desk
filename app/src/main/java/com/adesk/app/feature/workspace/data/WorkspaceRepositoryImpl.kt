package com.adesk.app.feature.workspace.data

import com.adesk.app.feature.workspace.domain.WorkspaceRepository
import com.adesk.app.shared.data.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class WorkspaceRepositoryImpl(private val chats: ChatRepository) : WorkspaceRepository {
    override suspend fun latestActiveChatId(): Long? =
        chats.observeActive().first().firstOrNull()?.id

    override fun observeActiveChatIds(): Flow<List<Long>> =
        chats.observeActive().map { list -> list.map { it.id } }
}
