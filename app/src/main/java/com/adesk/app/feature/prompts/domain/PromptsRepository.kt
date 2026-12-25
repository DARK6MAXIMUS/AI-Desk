package com.adesk.app.feature.prompts.domain

import com.adesk.app.shared.domain.model.PromptEntity
import kotlinx.coroutines.flow.Flow

interface PromptsRepository {
    fun observeAll(): Flow<List<PromptEntity>>
    suspend fun getById(id: Long): PromptEntity?
    suspend fun add(title: String, body: String): Result<Long>
    suspend fun update(id: Long, title: String, body: String): Result<Unit>
    suspend fun delete(id: Long): Result<Unit>
    suspend fun duplicate(id: Long): Result<Long>
    suspend fun moveUp(id: Long): Boolean
    suspend fun moveDown(id: Long): Boolean
    suspend fun setActive(id: Long)
}
