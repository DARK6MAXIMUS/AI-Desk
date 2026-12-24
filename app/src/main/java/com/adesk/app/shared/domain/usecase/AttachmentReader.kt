package com.adesk.app.shared.domain.usecase

import java.io.BufferedReader
import java.io.FilterInputStream
import java.io.InputStream
import java.io.InputStreamReader

internal data class AttachmentRead(
    val text: String,
    val truncated: Boolean,
    val sizeBytes: Long,
    val tooLarge: Boolean
)

internal fun readAttachmentStream(input: InputStream, maxChars: Int, maxBytes: Long): AttachmentRead {
    val counting = CountingInputStream(input)
    val reader = BufferedReader(InputStreamReader(counting, Charsets.UTF_8))
    val buffer = CharArray(8192)
    val text = StringBuilder()
    var truncated = false
    try {
        while (text.length < maxChars) {
            val request = minOf(buffer.size, maxChars - text.length)
            val read = reader.read(buffer, 0, request)
            if (read <= 0) break
            text.append(buffer, 0, read)
        }
        if (text.length >= maxChars) {
            truncated = reader.read() >= 0
        }
        val drain = ByteArray(8192)
        while (counting.count <= maxBytes) {
            val read = counting.read(drain)
            if (read < 0) break
        }
        return AttachmentRead(
            text = text.toString(),
            truncated = truncated,
            sizeBytes = counting.count,
            tooLarge = counting.count > maxBytes
        )
    } finally {
        reader.close()
    }
}

private class CountingInputStream(input: InputStream) : FilterInputStream(input) {
    var count: Long = 0L
        private set

    override fun read(): Int {
        val b = super.read()
        if (b >= 0) count++
        return b
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val n = super.read(b, off, len)
        if (n > 0) count += n
        return n
    }
}
