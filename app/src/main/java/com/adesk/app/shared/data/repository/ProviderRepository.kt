package com.adesk.app.shared.data.repository

import com.adesk.app.shared.data.local.AiDeskDatabase
import com.adesk.app.shared.data.remote.AiApi
import com.adesk.app.shared.data.security.KeyVault
import com.adesk.app.shared.domain.model.ProviderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

class ProviderRepository(
    private val db: AiDeskDatabase,
    private val vault: KeyVault,
    private val api: AiApi,
    private val json: Json
) {
    private val dao = db.providerDao()
    private val modelsCache = ConcurrentHashMap<Long, Pair<String, List<String>>>()

    fun observeAll(): Flow<List<ProviderEntity>> = dao.observeAll()

    fun modelsOf(provider: ProviderEntity): List<String> {
        modelsCache[provider.id]?.let { (json, cached) ->
            if (json == provider.modelsJson) return cached
        }
        val parsed = runCatching {
            json.decodeFromString(ListSerializer(String.serializer()), provider.modelsJson)
        }.getOrDefault(emptyList())
        modelsCache[provider.id] = provider.modelsJson to parsed
        return parsed
    }

    suspend fun getById(id: Long): ProviderEntity? = dao.getById(id)

    suspend fun getKey(id: Long): String? = withContext(Dispatchers.IO) {
        vault.getSecret(secretName(id))
    }

    fun hasKey(id: Long): Boolean = vault.hasSecret(secretName(id))

    suspend fun add(name: String, baseUrl: String, apiKey: String): Result<Long> =
        withContext(Dispatchers.IO) {
            val n = name.trim()
            val u = baseUrl.trim()
            val k = apiKey.trim()
            if (n.isBlank()) return@withContext Result.failure(IllegalArgumentException("Введите название сервиса"))
            if (!URL_PATTERN.matches(u)) return@withContext Result.failure(IllegalArgumentException("Адрес должен начинаться с http:// или https://. Например: https://api.example.com/v1"))
            if (k.isBlank()) return@withContext Result.failure(IllegalArgumentException("Введите ключ доступа (API-ключ)"))
            val id = dao.insert(ProviderEntity(name = n, baseUrl = u.trimEnd('/')))
            if (!vault.putSecret(secretName(id), k)) {
                dao.getById(id)?.let { dao.delete(it) }
                return@withContext Result.failure(IllegalArgumentException("Не удалось сохранить ключ доступа. Попробуйте ещё раз."))
            }
            Result.success(id)
        }

    suspend fun update(id: Long, name: String, baseUrl: String, newKey: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            val existing = dao.getById(id)
                ?: return@withContext Result.failure(IllegalArgumentException("Сервис ИИ не найден"))
            val n = name.trim()
            val u = baseUrl.trim()
            if (n.isBlank()) return@withContext Result.failure(IllegalArgumentException("Введите название сервиса"))
            if (!URL_PATTERN.matches(u)) return@withContext Result.failure(IllegalArgumentException("Адрес должен начинаться с http:// или https://. Например: https://api.example.com/v1"))
            dao.update(existing.copy(name = n, baseUrl = u.trimEnd('/')))
            if (!newKey.isNullOrBlank()) vault.putSecret(secretName(id), newKey.trim())
            Result.success(Unit)
        }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        dao.getById(id)?.let { dao.delete(it) }
        vault.removeSecret(secretName(id))
        modelsCache.remove(id)
        Unit
    }

    suspend fun refreshModels(id: Long): Result<List<String>> {
        val provider = dao.getById(id)
            ?: return Result.failure(IllegalArgumentException("Сервис ИИ не найден"))
        val key = getKey(id)
            ?: return Result.failure(IllegalArgumentException("Ключ доступа не найден. Добавьте его в разделе «Сервисы ИИ»."))
        return api.fetchModels(provider.baseUrl, key).onSuccess { models ->
            dao.update(provider.copy(modelsJson = json.encodeToString(ListSerializer(String.serializer()), models)))
        }
    }

    suspend fun testConnection(id: Long): Result<Int> = refreshModels(id).map { it.size }

    companion object {
        private val URL_PATTERN = Regex("^https?://[^\\s]+$")
        fun secretName(id: Long): String = "provider_$id"
    }
}
