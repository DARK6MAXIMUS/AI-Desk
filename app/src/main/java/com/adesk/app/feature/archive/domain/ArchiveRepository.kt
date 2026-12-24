package com.adesk.app.feature.archive.domain

import com.adesk.app.shared.domain.model.ChatEntity
import kotlinx.coroutines.flow.Flow

interface ArchiveRepository {
    fun observeArchived(): Flow<List<ChatEntity>>
    fun searchArchived(query: String): Flow<List<ChatEntity>>
    suspend fun restore(id: Long): Result<String?>
    suspend fun delete(id: Long)
}
