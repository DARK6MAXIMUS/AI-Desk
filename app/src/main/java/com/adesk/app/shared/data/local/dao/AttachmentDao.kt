package com.adesk.app.shared.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.adesk.app.shared.domain.model.AttachmentEntity
import com.adesk.app.shared.domain.model.AttachmentMeta
import kotlinx.coroutines.flow.Flow

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE chatId = :chatId ORDER BY id ASC")
    fun observeByChat(chatId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE chatId = :chatId ORDER BY id ASC")
    suspend fun listByChat(chatId: Long): List<AttachmentEntity>

    @Query("SELECT id, name, tokensEst, status, errorText, sizeBytes, sourceUri FROM attachments WHERE chatId = :chatId ORDER BY id ASC")
    fun observeByChatMeta(chatId: Long): Flow<List<AttachmentMeta>>

    @Query("SELECT * FROM attachments WHERE id = :id")
    suspend fun getById(id: Long): AttachmentEntity?

    @Insert
    suspend fun insert(attachment: AttachmentEntity): Long

    @Update
    suspend fun update(attachment: AttachmentEntity)

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT cachedPath FROM attachments WHERE id = :id")
    suspend fun cachedPathOf(id: Long): String?

    @Query("SELECT cachedPath FROM attachments WHERE chatId = :chatId")
    suspend fun cachedPathsByChat(chatId: Long): List<String>

    @Query("UPDATE attachments SET status = :status, errorText = :errorText WHERE id = :id")
    suspend fun setStatus(id: Long, status: String, errorText: String?)

    @Query("UPDATE attachments SET status = 'sending', errorText = NULL WHERE chatId = :chatId AND status = 'ready'")
    suspend fun markSendingByChat(chatId: Long): Int

    @Query("UPDATE attachments SET status = 'ready', errorText = NULL WHERE chatId = :chatId AND status = 'sending'")
    suspend fun markReadyByChat(chatId: Long): Int

    @Query("UPDATE attachments SET status = 'error', errorText = :reason WHERE status IN ('sending', 'reading')")
    suspend fun recoverStaleSending(reason: String): Int

    @Query("SELECT COALESCE(SUM(tokensEst), 0) FROM attachments WHERE chatId = :chatId")
    suspend fun sumTokensByChat(chatId: Long): Int
}
