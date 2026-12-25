package com.adesk.app.shared.domain.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Сообщение. role: user | assistant.
 * status: sending | sent | error | cancelled.
 * model — бейдж «какая модель ответила».
 * isEstimated — токены посчитаны оценочно (прокси не вернул usage).
 */
@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatEntity::class,
            parentColumns = ["id"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("chatId"), Index("chatId", "id")]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val role: String,
    val content: String,
    val model: String? = null,
    val tokensIn: Int = 0,
    val tokensOut: Int = 0,
    val isEstimated: Boolean = false,
    val status: String = "sent",
    val errorText: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
