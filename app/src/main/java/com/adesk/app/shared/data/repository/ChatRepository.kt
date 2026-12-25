package com.adesk.app.shared.data.repository

import android.content.Context
import com.adesk.app.core.datastore.SettingsDataStore
import com.adesk.app.shared.data.local.AiDeskDatabase
import com.adesk.app.shared.data.media.BackgroundStore
import com.adesk.app.shared.domain.model.AttachmentEntity
import com.adesk.app.shared.domain.model.AttachmentMeta
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.CreateChatResult
import com.adesk.app.shared.domain.model.MessageEntity
import com.adesk.app.shared.domain.usecase.StaleStateSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File

class ChatRepository(
    private val db: AiDeskDatabase,
    private val settings: SettingsDataStore,
    private val context: Context
) : StaleStateSource {
    private val chatDao = db.chatDao()
    private val messageDao = db.messageDao()
    private val attachmentDao = db.attachmentDao()

    fun observeActive(): Flow<List<ChatEntity>> = chatDao.observeActive()
    fun observeArchived(): Flow<List<ChatEntity>> = chatDao.observeArchived()
    fun observeChat(id: Long): Flow<ChatEntity?> = chatDao.observeById(id)
    fun observeMessages(chatId: Long): Flow<List<MessageEntity>> = messageDao.observeByChat(chatId)
    fun observeRecentMessages(chatId: Long, limit: Int): Flow<List<MessageEntity>> =
        messageDao.observeRecent(chatId, limit).map { it.asReversed() }
    fun observeMessageCount(chatId: Long): Flow<Int> = messageDao.observeCount(chatId)
    fun observeTotalTokens(): Flow<Long> = chatDao.observeTotalTokens()
    fun observeAttachments(chatId: Long): Flow<List<AttachmentMeta>> = attachmentDao.observeByChatMeta(chatId)

    suspend fun attachmentsOnce(chatId: Long): List<AttachmentEntity> = attachmentDao.listByChat(chatId)
    suspend fun attachmentById(id: Long): AttachmentEntity? = attachmentDao.getById(id)
    suspend fun addAttachment(attachment: AttachmentEntity): Long = attachmentDao.insert(attachment)
    suspend fun updateAttachment(attachment: AttachmentEntity) = attachmentDao.update(attachment)
    suspend fun deleteAttachment(id: Long) {
        deleteCached(attachmentDao.cachedPathOf(id))
        attachmentDao.deleteById(id)
    }
    suspend fun setAttachmentStatus(id: Long, status: String, errorText: String?) =
        attachmentDao.setStatus(id, status, errorText)
    suspend fun markAttachmentsSending(chatId: Long) = attachmentDao.markSendingByChat(chatId)
    suspend fun markAttachmentsReady(chatId: Long) = attachmentDao.markReadyByChat(chatId)

    override suspend fun recoverStaleMessages(): Int =
        messageDao.recoverStaleSending("Прервано перезапуском приложения")

    override suspend fun recoverStaleAttachments(): Int =
        attachmentDao.recoverStaleSending("Прервано перезапуском приложения")

    fun searchActive(query: String): Flow<List<ChatEntity>> {
        val fts = ftsQuery(query)
        if (fts.isBlank()) return chatDao.searchByTitle(query, false)
        return combine(
            chatDao.searchByTitle(query, false),
            messageDao.searchFullTextChatIds(fts, false)
        ) { byTitle, byText ->
            val extra = if (byText.isEmpty()) emptyList() else chatDao.getByIds(byText)
            (byTitle + extra).distinctBy { it.id }
                .sortedWith(compareByDescending<ChatEntity> { it.isNote }.thenByDescending { it.lastActivity })
        }
    }

    fun searchArchived(query: String): Flow<List<ChatEntity>> = chatDao.searchByTitle(query, true)

    suspend fun messagesOnce(chatId: Long): List<MessageEntity> = messageDao.listByChat(chatId)

    suspend fun messageCount(chatId: Long): Int = messageDao.countByChat(chatId)

    suspend fun messageCounts(chatId: Long): Pair<Int, Int> =
        messageDao.countUser(chatId) to messageDao.countAssistant(chatId)

    suspend fun create(title: String, providerId: Long?, model: String): Result<CreateChatResult> =
        runCatchingCancellable {
            val rotated = rotateIfNeeded()
            val now = System.currentTimeMillis()
            val id = chatDao.insert(
                ChatEntity(
                    title = title.ifBlank { "Новый чат" },
                    providerId = providerId,
                    model = model,
                    createdAt = now,
                    lastActivity = now
                )
            )
            CreateChatResult(id, rotated)
        }

    suspend fun rename(id: Long, title: String) {
        chatDao.getById(id)?.let { chatDao.update(it.copy(title = title)) }
    }

    suspend fun setNote(id: Long, isNote: Boolean) = chatDao.setNote(id, isNote)

    suspend fun updateConfig(id: Long, providerId: Long?, model: String, promptId: Long?) {
        chatDao.getById(id)?.let {
            chatDao.update(it.copy(providerId = providerId, model = model, promptId = promptId))
        }
    }

    suspend fun delete(id: Long) {
        attachmentDao.cachedPathsByChat(id).forEach { deleteCached(it) }
        BackgroundStore.deleteAll(context, id)
        chatDao.getById(id)?.let { chatDao.delete(it) }
    }

    suspend fun duplicate(id: Long): Result<Long> = runCatchingCancellable {
        val source = requireNotNull(chatDao.getById(id)) { "Чат не найден" }
        rotateIfNeeded()
        val now = System.currentTimeMillis()
        val newId = chatDao.insert(
            source.copy(
                id = 0,
                title = source.title + " (копия)",
                createdAt = now,
                lastActivity = now,
                isArchived = false,
                archivedAt = null,
                backgroundUri = null,
                isNote = false
            )
        )
        source.backgroundUri?.let { oldPath ->
            val oldFile = File(oldPath)
            if (oldFile.exists()) {
                val newFile = File(oldFile.parentFile, "chat_${newId}_${System.currentTimeMillis()}.jpg")
                if (runCatching { oldFile.copyTo(newFile, overwrite = true) }.isSuccess) {
                    chatDao.getById(newId)?.let { chatDao.update(it.copy(backgroundUri = newFile.absolutePath)) }
                }
            }
        }
        messagesOnce(id).forEach { messageDao.insert(it.copy(id = 0, chatId = newId)) }
        attachmentsOnce(id).forEach { attachmentDao.insert(it.copy(id = 0, chatId = newId)) }
        newId
    }

    suspend fun archive(id: Long) {
        chatDao.archive(id, System.currentTimeMillis())
    }

    suspend fun restore(id: Long): Result<String?> = runCatchingCancellable {
        val rotated = rotateIfNeeded()
        chatDao.restore(id)
        chatDao.touch(id, System.currentTimeMillis())
        rotated
    }

    suspend fun cleanupArchive(): Int {
        val cutoff = System.currentTimeMillis() - ARCHIVE_DAYS * DAY_MS
        chatDao.idsArchivedOlderThan(cutoff).forEach { id ->
            attachmentDao.cachedPathsByChat(id).forEach { deleteCached(it) }
            BackgroundStore.deleteAll(context, id)
        }
        return chatDao.deleteArchivedOlderThan(cutoff)
    }

    private fun deleteCached(path: String?) {
        if (!path.isNullOrBlank()) File(path).delete()
    }

    private suspend fun <T> runCatchingCancellable(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            Result.failure(t)
        }

    suspend fun saveDraft(id: Long, draft: String) = chatDao.saveDraft(id, draft)

    suspend fun saveScroll(id: Long, index: Int) {
        chatDao.getById(id)?.let { chatDao.update(it.copy(scrollIndex = index)) }
    }

    suspend fun addTokens(id: Long, delta: Long) = chatDao.addTokens(id, delta)

    suspend fun setTokenLimit(id: Long, limit: Int?) = chatDao.setTokenLimit(id, limit)

    suspend fun touch(id: Long) = chatDao.touch(id, System.currentTimeMillis())

    suspend fun setModel(id: Long, model: String) {
        chatDao.getById(id)?.let { chatDao.update(it.copy(model = model)) }
    }

    suspend fun setPrompt(id: Long, promptId: Long?) {
        chatDao.getById(id)?.let { chatDao.update(it.copy(promptId = promptId)) }
    }

    suspend fun setProvider(id: Long, providerId: Long?) {
        chatDao.getById(id)?.let { chatDao.update(it.copy(providerId = providerId)) }
    }

    suspend fun setBackground(id: Long, path: String?) {
        chatDao.getById(id)?.let { chatDao.update(it.copy(backgroundUri = path)) }
    }

    suspend fun addMessage(message: MessageEntity): Long = messageDao.insert(message)

    suspend fun updateMessage(message: MessageEntity) = messageDao.update(message)

    suspend fun deleteMessage(id: Long) = messageDao.deleteById(id)

    suspend fun recalculateTokens(chatId: Long) {
        val messages = messageDao.sumTokensByChat(chatId)
        val attachments = attachmentDao.sumTokensByChat(chatId)
        chatDao.setTokens(chatId, (messages + attachments).toLong())
    }

    private suspend fun rotateIfNeeded(): String? {
        if (chatDao.countActive() < MAX_ACTIVE) return null
        if (!settings.settings.first().autoArchive) {
            throw IllegalStateException("Лимит 20 чатов достигнут, автоархивация выключена. Удалите или архивируйте чат вручную, либо включите автоархивацию в настройках.")
        }
        val oldest = chatDao.oldestActive() ?: return null
        chatDao.archive(oldest.id, System.currentTimeMillis())
        return oldest.title
    }

    private fun ftsQuery(q: String): String =
        q.trim().split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { "\"" + it.replace("\"", "") + "\"*" }

    companion object {
        const val MAX_ACTIVE = 20
        const val ARCHIVE_DAYS = 180L
        private const val DAY_MS = 86_400_000L
    }
}
