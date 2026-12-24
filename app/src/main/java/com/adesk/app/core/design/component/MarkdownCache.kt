package com.adesk.app.core.design.component

import android.util.LruCache

/**
 * Кэш разобранного Markdown: прокрутка не перепарсивает сообщения заново.
 */
object MarkdownCache {
    private val cache = LruCache<String, List<MdBlock>>(64)

    fun blocks(text: String): List<MdBlock> =
        cache.get(text) ?: parseMarkdown(text).also { cache.put(text, it) }

    fun prewarm(text: String) {
        if (text.isNotBlank() && cache.get(text) == null) {
            cache.put(text, parseMarkdown(text))
        }
    }
}
