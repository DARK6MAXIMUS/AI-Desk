package com.adesk.app.shared.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.adesk.app.shared.domain.model.ChatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chats WHERE isArchived = 0 ORDER BY isNote DESC, lastActivity DESC")
    fun observeActive(): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE isArchived = 1 ORDER BY archivedAt DESC")
    fun observeArchived(): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE id = :id")
    suspend fun getById(id: Long): ChatEntity?

    @Query("SELECT * FROM chats WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<ChatEntity>

    @Query("SELECT * FROM chats WHERE id = :id")
    fun observeById(id: Long): Flow<ChatEntity?>

    @Query("SELECT COUNT(*) FROM chats WHERE isArchived = 0")
    suspend fun countActive(): Int

    @Query("SELECT * FROM chats WHERE isArchived = 0 ORDER BY lastActivity ASC LIMIT 1")
    suspend fun oldestActive(): ChatEntity?

    @Query("SELECT * FROM chats WHERE isArchived = :archived AND title LIKE '%' || :query || '%' ORDER BY isNote DESC, lastActivity DESC")
    fun searchByTitle(query: String, archived: Boolean): Flow<List<ChatEntity>>

    @Query("SELECT COALESCE(SUM(tokensTotal), 0) FROM chats")
    fun observeTotalTokens(): Flow<Long>

    @Insert
    suspend fun insert(chat: ChatEntity): Long

    @Update
    suspend fun update(chat: ChatEntity)

    @Delete
    suspend fun delete(chat: ChatEntity)

    @Query("UPDATE chats SET isArchived = 1, archivedAt = :now WHERE id = :id")
    suspend fun archive(id: Long, now: Long)

    @Query("UPDATE chats SET isArchived = 0, archivedAt = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM chats WHERE isArchived = 1 AND archivedAt IS NOT NULL AND archivedAt < :cutoff")
    suspend fun deleteArchivedOlderThan(cutoff: Long): Int

    @Query("SELECT id FROM chats WHERE isArchived = 1 AND archivedAt IS NOT NULL AND archivedAt < :cutoff")
    suspend fun idsArchivedOlderThan(cutoff: Long): List<Long>

    @Query("UPDATE chats SET tokensTotal = tokensTotal + :delta WHERE id = :id")
    suspend fun addTokens(id: Long, delta: Long)

    @Query("UPDATE chats SET tokensTotal = :total WHERE id = :id")
    suspend fun setTokens(id: Long, total: Long)

    @Query("UPDATE chats SET tokenLimit = :limit WHERE id = :id")
    suspend fun setTokenLimit(id: Long, limit: Int?)

    @Query("UPDATE chats SET isNote = :isNote WHERE id = :id")
    suspend fun setNote(id: Long, isNote: Boolean)

    @Query("UPDATE chats SET draft = :draft WHERE id = :id")
    suspend fun saveDraft(id: Long, draft: String)

    @Query("UPDATE chats SET lastActivity = :now WHERE id = :id")
    suspend fun touch(id: Long, now: Long)
}
