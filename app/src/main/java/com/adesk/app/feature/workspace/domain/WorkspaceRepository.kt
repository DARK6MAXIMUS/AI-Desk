package com.adesk.app.feature.workspace.domain

import kotlinx.coroutines.flow.Flow

interface WorkspaceRepository {
    suspend fun latestActiveChatId(): Long?
    fun observeActiveChatIds(): Flow<List<Long>>
}
