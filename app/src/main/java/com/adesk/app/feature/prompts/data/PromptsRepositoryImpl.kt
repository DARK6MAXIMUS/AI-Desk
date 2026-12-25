package com.adesk.app.feature.prompts.data

import com.adesk.app.feature.prompts.domain.PromptsRepository
import com.adesk.app.shared.data.repository.PromptRepository
import com.adesk.app.shared.domain.model.PromptEntity
import kotlinx.coroutines.flow.Flow

class PromptsRepositoryImpl(private val repo: PromptRepository) : PromptsRepository {
    override fun observeAll(): Flow<List<PromptEntity>> = repo.observeAll()
    override suspend fun getById(id: Long): PromptEntity? = repo.getById(id)
    override suspend fun add(title: String, body: String): Result<Long> = repo.add(title, body)
    override suspend fun update(id: Long, title: String, body: String): Result<Unit> = repo.update(id, title, body)
    override suspend fun delete(id: Long): Result<Unit> = repo.delete(id)
    override suspend fun duplicate(id: Long): Result<Long> = repo.duplicate(id)
    override suspend fun moveUp(id: Long): Boolean = repo.move(id, -1)
    override suspend fun moveDown(id: Long): Boolean = repo.move(id, 1)
    override suspend fun setActive(id: Long) = repo.setActive(id)
}
