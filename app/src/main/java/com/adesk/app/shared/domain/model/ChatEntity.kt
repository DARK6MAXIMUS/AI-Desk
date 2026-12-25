package com.adesk.app.shared.domain.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Чат. providerId без внешнего ключа намеренно:
 * провайдер удалён — чат и история живут, UI покажет «недоступен».
 * draft и scrollIndex — переживают смерть процесса.
 */
@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val providerId: Long? = null,
    val model: String = "",
    val promptId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastActivity: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val tokensTotal: Long = 0,
    val draft: String = "",
    val scrollIndex: Int = 0,
    val backgroundUri: String? = null,
    val tokenLimit: Int? = null,
    @ColumnInfo(defaultValue = "0") val isNote: Boolean = false
)
