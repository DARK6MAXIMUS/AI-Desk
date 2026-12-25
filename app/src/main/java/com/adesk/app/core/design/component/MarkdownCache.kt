package com.adesk.app.core.design.component

import android.util.LruCache

/**
 * Кэш разобранного Markdown: прокрутка не перепарсивает сообщения заново.
 */
object MarkdownCache {
    private const val MAX_CACHED_CHARS = 256 * 1024
    private const val MAX_ENTRY_CHARS = 32 * 1024

    private val cache = object : LruCache<String, List<MdBlock>>(MAX_CACHED_CHARS) {
        override fun sizeOf(key: String, value: List<MdBlock>): Int = key.length.coerceAtLeast(1)
    }

    fun blocks(text: String): List<MdBlock> {
        if (text.length > MAX_ENTRY_CHARS) return parseMarkdown(text)
        cache.get(text)?.let { return it }
        val parsed = parseMarkdown(text)
        cache.put(text, parsed)
        return parsed
    }

    fun prewarm(text: String) {
        if (text.isNotBlank() && text.length <= MAX_ENTRY_CHARS && cache.get(text) == null) {
            cache.put(text, parseMarkdown(text))
        }
    }
}
