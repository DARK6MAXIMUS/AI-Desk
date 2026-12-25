package com.adesk.app.shared.domain.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Вложение чата. status: reading | ready | sending | error.
 * Текст хранится в БД (персистентно), копия файла — в cacheDir для повтора.
 */
@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = ChatEntity::class,
            parentColumns = ["id"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("chatId")]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val name: String,
    val text: String,
    val tokensEst: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val status: String = "ready",
    val errorText: String? = null,
    val sizeBytes: Long = 0,
    val mime: String = "",
    val cachedPath: String = "",
    val sourceUri: String = ""
)

data class AttachmentMeta(
    val id: Long,
    val name: String,
    val tokensEst: Int,
    val status: String,
    val errorText: String?,
    val sizeBytes: Long,
    val sourceUri: String
)
