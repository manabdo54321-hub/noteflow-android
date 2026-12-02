package com.noteflow.app.features.backup

import com.noteflow.app.features.notes.domain.model.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownBackupFormatTest {

    @Test
    fun safeFileName_removesIllegalCharacters() {
        val name = MarkdownBackupFormat.safeFileName("خطة/المشروع: النسخة \"الأولى\"")
        assertTrue(name.isNotEmpty())
        listOf('/', '\\', ':', '*', '?', '"', '<', '>', '|').forEach {
            assertTrue("الرمز $it لسه موجود", !name.contains(it))
        }
    }

    @Test
    fun safeFileName_fallsBackWhenEmpty() {
        assertEquals("ملاحظة", MarkdownBackupFormat.safeFileName("   "))
    }

    @Test
    fun uniqueFileName_addsCounter() {
        val used = mutableSetOf<String>()
        assertEquals("ملاحظة", MarkdownBackupFormat.uniqueFileName("ملاحظة", used))
        assertEquals("ملاحظة (2)", MarkdownBackupFormat.uniqueFileName("ملاحظة", used))
        assertEquals("ملاحظة (3)", MarkdownBackupFormat.uniqueFileName("ملاحظة", used))
    }

    @Test
    fun markdownRoundTrip_keepsTitleAndContent() {
        val original = Note(
            id = 7,
            title = "أفكار",
            content = "# عنوان\n\n- نقطة أولى\n- نقطة تانية",
            createdAt = 1_700_000_000_000,
            updatedAt = 1_700_000_100_000
        )
        val markdown = MarkdownBackupFormat.toMarkdown(original)
        val parsed = MarkdownBackupFormat.parse(markdown, "ملف")
        assertNotNull(parsed)
        assertEquals("أفكار", parsed!!.title)
        assertEquals(original.content, parsed.content)
        assertEquals(original.createdAt, parsed.createdAt)
    }

    @Test
    fun parse_usesFallbackTitleWithoutFrontMatter() {
        val parsed = MarkdownBackupFormat.parse("محتوى عادي", "عنوان-الملف")
        assertNotNull(parsed)
        assertEquals("عنوان-الملف", parsed!!.title)
        assertEquals("محتوى عادي", parsed.content)
    }

    @Test
    fun parse_emptyFileReturnsNull() {
        assertEquals(null, MarkdownBackupFormat.parse("", ""))
    }
}
