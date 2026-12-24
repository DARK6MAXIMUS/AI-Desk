package com.adesk.app.feature.providers.domain

import com.adesk.app.shared.domain.model.ProviderEntity
import kotlinx.coroutines.flow.Flow

interface ProvidersRepository {
    fun observeAll(): Flow<List<ProviderEntity>>
    fun modelsOf(provider: ProviderEntity): List<String>
    fun hasKey(id: Long): Boolean
    suspend fun getById(id: Long): ProviderEntity?
    suspend fun add(name: String, baseUrl: String, apiKey: String): Result<Long>
    suspend fun update(id: Long, name: String, baseUrl: String, newKey: String?): Result<Unit>
    suspend fun delete(id: Long)
    suspend fun testConnection(id: Long): Result<Int>
}
