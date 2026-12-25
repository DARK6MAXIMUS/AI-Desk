package com.adesk.app.shared.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttachmentPolicyTest {

    @Test
    fun txtAccepted() {
        assertNull(AttachmentPolicy.validate("notes.txt", "text/plain", 1024))
    }

    @Test
    fun mdAccepted() {
        assertNull(AttachmentPolicy.validate("readme.md", "text/markdown", 2048))
    }

    @Test
    fun cyrillicAndSpacesAccepted() {
        assertNull(AttachmentPolicy.validate("Мой документ с пробелами.txt", "text/plain", 10))
    }

    @Test
    fun uppercaseExtensionAccepted() {
        assertNull(AttachmentPolicy.validate("REPORT.TXT", "text/plain", 10))
    }

    @Test
    fun pdfAccepted() {
        assertNull(AttachmentPolicy.validate("book.pdf", "application/pdf", 10))
    }

    @Test
    fun docxAccepted() {
        assertNull(AttachmentPolicy.validate("file.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", 10))
    }

    @Test
    fun imageAccepted() {
        assertNull(AttachmentPolicy.validate("photo.png", "image/png", 10))
    }

    @Test
    fun imageOversizeRefused() {
        assertNotNull(AttachmentPolicy.validate("photo.png", "image/png", AttachmentPolicy.MAX_IMAGE_BYTES + 1))
    }

    @Test
    fun unknownFormatRefused() {
        assertNotNull(AttachmentPolicy.validate("archive.zip", "application/zip", 10))
    }

    @Test
    fun oversizeRefused() {
        assertNotNull(AttachmentPolicy.validate("big.txt", "text/plain", AttachmentPolicy.MAX_SIZE_BYTES + 1))
    }

    @Test
    fun textMimeWithoutExtensionAccepted() {
        assertNull(AttachmentPolicy.validate("README", "text/plain", 10))
    }

    @Test
    fun tokensPositive() {
        assertTrue(AttachmentPolicy.estimateTokens(0) >= 1)
        assertTrue(AttachmentPolicy.estimateTokens(2500) > 500)
    }

    @Test
    fun sizeWarningAppears() {
        assertNotNull(AttachmentPolicy.sizeWarning(AttachmentPolicy.CONTEXT_WARN_CHARS + 1))
        assertNull(AttachmentPolicy.sizeWarning(100))
    }
}