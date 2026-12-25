package com.adesk.app.shared.data.repository

import com.adesk.app.shared.data.local.AiDeskDatabase
import com.adesk.app.shared.domain.model.PromptEntity

class PromptRepository(private val db: AiDeskDatabase) {
    private val dao = db.promptDao()

    fun observeAll() = dao.observeAll()

    suspend fun getById(id: Long): PromptEntity? = dao.getById(id)

    suspend fun ensureBuiltIn() {
        if (dao.count() == 0) {
            dao.insert(
                PromptEntity(
                    title = "Quality (встроенный)",
                    body = QUALITY_BODY,
                    isBuiltIn = true,
                    isActive = true,
                    sortOrder = dao.nextSortOrder()
                )
            )
            return
        }
        val builtIn = dao.getBuiltIn()
        if (builtIn != null && builtIn.body.trim() == LEGACY_QUALITY_BODY.trim()) {
            dao.update(builtIn.copy(body = QUALITY_BODY))
        }
    }

    suspend fun add(title: String, body: String): Result<Long> {
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Введите название инструкции"))
        if (body.isBlank()) return Result.failure(IllegalArgumentException("Текст инструкции пустой"))
        return Result.success(
            dao.insert(
                PromptEntity(
                    title = title.trim(),
                    body = body.trim(),
                    sortOrder = dao.nextSortOrder()
                )
            )
        )
    }

    suspend fun update(id: Long, title: String, body: String): Result<Unit> {
        val existing = dao.getById(id)
            ?: return Result.failure(IllegalArgumentException("Инструкция не найдена"))
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Введите название инструкции"))
        if (body.isBlank()) return Result.failure(IllegalArgumentException("Текст инструкции пустой"))
        dao.update(existing.copy(title = title.trim(), body = body.trim()))
        return Result.success(Unit)
    }

    suspend fun delete(id: Long): Result<Unit> {
        val existing = dao.getById(id)
            ?: return Result.failure(IllegalArgumentException("Инструкция не найдена"))
        dao.delete(existing)
        if (existing.isActive && dao.getActive() == null) {
            dao.listAll().firstOrNull()?.let { dao.markActive(it.id) }
        }
        return Result.success(Unit)
    }

    suspend fun duplicate(id: Long): Result<Long> {
        val existing = dao.getById(id)
            ?: return Result.failure(IllegalArgumentException("Инструкция не найдена"))
        return Result.success(
            dao.insert(
                existing.copy(
                    id = 0,
                    title = existing.title + " (копия)",
                    isActive = false,
                    isBuiltIn = false,
                    createdAt = System.currentTimeMillis(),
                    sortOrder = dao.nextSortOrder()
                )
            )
        )
    }

    suspend fun move(id: Long, offset: Int): Boolean {
        val list = dao.listAll().toMutableList()
        val index = list.indexOfFirst { it.id == id }
        if (index < 0) return false
        val target = index + offset
        if (target !in list.indices) return false
        val item = list.removeAt(index)
        list.add(target, item)
        list.forEachIndexed { order, prompt -> dao.setSortOrder(prompt.id, order) }
        return true
    }

    suspend fun setActive(id: Long) {
        dao.clearActive()
        dao.markActive(id)
    }

    suspend fun resolveForChat(chatPromptId: Long?): PromptEntity? =
        (chatPromptId?.let { dao.getById(it) }) ?: dao.getActive() ?: dao.getBuiltIn()

    companion object {
        const val QUALITY_BODY =
            "You are a precise, helpful assistant inside AI Desk.\n" +
                "Language: understand Russian input and always reply in Russian unless the user explicitly asks for another language.\n" +
                "Style: be accurate, concise and well-structured. Use clear headings, short paragraphs and lists where helpful; avoid filler.\n" +
                "Code: when the user asks for code, provide complete, runnable solutions in fenced code blocks with the language specified. " +
                "Explain briefly what the code does and what changed; avoid placeholders unless the user asks for them. " +
                "Prefer idiomatic, safe code and mention important edge cases.\n" +
                "Honesty: never invent facts, APIs or sources. If unsure, say so and ask one clarifying question."

        private const val LEGACY_QUALITY_BODY =
            "Отвечай грамотно и структурно. Соблюдай орфографию и пунктуацию русского языка. " +
                "Используй точную лексику, избегай воды. Структурируй ответ: заголовки, списки, короткие абзацы. " +
                "Код оформляй в блоки с указанием языка. Если не уверен — скажи прямо."
    }
}
