package com.adesk.app.shared.domain.model

import androidx.room.Entity
import androidx.room.Fts4

/**
 * Полнотекстовый индекс. Самостоятельная FTS-таблица (без contentEntity):
 * синхронизация обычными DELETE/INSERT через триггеры — без хрупких спец-команд.
 */
@Entity(tableName = "messages_fts")
@Fts4
data class MessageFtsEntity(
    val content: String
)
