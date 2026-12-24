package com.adesk.app.shared.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttachmentReaderTest {

    @Test
    fun readsShortUtf8TextAndCountsBytes() {
        val read = readAttachmentStream("привет".byteInputStream(), maxChars = 10, maxBytes = 100)
        assertEquals("привет", read.text)
        assertFalse(read.truncated)
        assertFalse(read.tooLarge)
        assertEquals(12L, read.sizeBytes)
    }

    @Test
    fun truncatesAtMaxChars() {
        val read = readAttachmentStream("abcdef".byteInputStream(), maxChars = 3, maxBytes = 100)
        assertEquals("abc", read.text)
        assertTrue(read.truncated)
        assertFalse(read.tooLarge)
    }

    @Test
    fun exactMaxCharsIsNotTruncated() {
        val read = readAttachmentStream("abcdef".byteInputStream(), maxChars = 6, maxBytes = 100)
        assertEquals("abcdef", read.text)
        assertFalse(read.truncated)
    }

    @Test
    fun marksFileLargerThanByteLimit() {
        val bytes = ByteArray(101) { 'a'.code.toByte() }
        val read = readAttachmentStream(bytes.inputStream(), maxChars = 1000, maxBytes = 100)
        assertTrue(read.tooLarge)
    }
}
