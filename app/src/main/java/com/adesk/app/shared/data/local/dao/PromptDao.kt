package com.adesk.app.shared.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.adesk.app.shared.domain.model.PromptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PromptDao {
    @Query("SELECT * FROM prompts ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<PromptEntity>>

    @Query("SELECT * FROM prompts ORDER BY sortOrder ASC, id ASC")
    suspend fun listAll(): List<PromptEntity>

    @Query("SELECT COUNT(*) FROM prompts")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), 0) + 1 FROM prompts")
    suspend fun nextSortOrder(): Int

    @Query("UPDATE prompts SET sortOrder = :order WHERE id = :id")
    suspend fun setSortOrder(id: Long, order: Int)

    @Query("SELECT * FROM prompts WHERE id = :id")
    suspend fun getById(id: Long): PromptEntity?

    @Query("SELECT * FROM prompts WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): PromptEntity?

    @Query("SELECT * FROM prompts WHERE isBuiltIn = 1 LIMIT 1")
    suspend fun getBuiltIn(): PromptEntity?

    @Insert
    suspend fun insert(prompt: PromptEntity): Long

    @Update
    suspend fun update(prompt: PromptEntity)

    @Delete
    suspend fun delete(prompt: PromptEntity)

    @Query("UPDATE prompts SET isActive = 0")
    suspend fun clearActive()

    @Query("UPDATE prompts SET isActive = 1 WHERE id = :id")
    suspend fun markActive(id: Long)
}
