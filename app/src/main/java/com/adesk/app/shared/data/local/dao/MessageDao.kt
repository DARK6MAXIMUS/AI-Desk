package com.adesk.app.shared.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.adesk.app.shared.domain.model.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY id ASC")
    fun observeByChat(chatId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY id ASC")
    suspend fun listByChat(chatId: Long): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY id DESC LIMIT :limit")
    fun observeRecent(chatId: Long, limit: Int): Flow<List<MessageEntity>>

    @Query("SELECT COUNT(*) FROM messages WHERE chatId = :chatId")
    fun observeCount(chatId: Long): Flow<Int>

    @Query("SELECT COALESCE(SUM(tokensIn + tokensOut), 0) FROM messages WHERE chatId = :chatId")
    suspend fun sumTokensByChat(chatId: Long): Int

    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun getById(id: Long): MessageEntity?

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Update
    suspend fun update(message: MessageEntity)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun deleteByChat(chatId: Long)

    @Query("SELECT COUNT(*) FROM messages WHERE chatId = :chatId")
    suspend fun countByChat(chatId: Long): Int

    @Query("SELECT COUNT(*) FROM messages WHERE chatId = :chatId AND role = 'user'")
    suspend fun countUser(chatId: Long): Int

    @Query("SELECT COUNT(*) FROM messages WHERE chatId = :chatId AND role = 'assistant'")
    suspend fun countAssistant(chatId: Long): Int

    @Query(
        "SELECT m.chatId FROM messages m " +
                "JOIN messages_fts f ON m.id = f.rowid " +
                "WHERE messages_fts MATCH :query " +
                "AND m.chatId IN (SELECT id FROM chats WHERE isArchived = :archived) " +
                "GROUP BY m.chatId ORDER BY MAX(m.id) DESC LIMIT 200"
    )
    fun searchFullTextChatIds(query: String, archived: Boolean): Flow<List<Long>>

    @Query("UPDATE messages SET status = 'error', errorText = :reason WHERE status = 'sending'")
    suspend fun recoverStaleSending(reason: String): Int
}