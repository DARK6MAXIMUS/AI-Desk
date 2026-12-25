package com.adesk.app.shared.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Прокси-провайдер. API-ключа здесь НЕТ и не будет —
 * ключи хранятся только в шифрованном Keystore-хранилище.
 * modelsJson — кэш списка моделей, JSON-строка.
 */
@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseUrl: String,
    val modelsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis()
)
