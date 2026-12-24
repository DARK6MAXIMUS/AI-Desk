package com.adesk.app.feature.providers.data

import com.adesk.app.feature.providers.domain.ProvidersRepository
import com.adesk.app.shared.data.repository.ProviderRepository
import com.adesk.app.shared.domain.model.ProviderEntity
import kotlinx.coroutines.flow.Flow

class ProvidersRepositoryImpl(private val repo: ProviderRepository) : ProvidersRepository {
    override fun observeAll(): Flow<List<ProviderEntity>> = repo.observeAll()
    override fun modelsOf(provider: ProviderEntity): List<String> = repo.modelsOf(provider)
    override fun hasKey(id: Long): Boolean = repo.hasKey(id)
    override suspend fun getById(id: Long): ProviderEntity? = repo.getById(id)
    override suspend fun add(name: String, baseUrl: String, apiKey: String): Result<Long> = repo.add(name, baseUrl, apiKey)
    override suspend fun update(id: Long, name: String, baseUrl: String, newKey: String?): Result<Unit> =
        repo.update(id, name, baseUrl, newKey)
    override suspend fun delete(id: Long) = repo.delete(id)
    override suspend fun testConnection(id: Long): Result<Int> = repo.testConnection(id)
}
