package com.noteflow.app.features.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ObsidianImportFormatTest {

    @Test
    fun `بيقرا العنوان والتاجات المكتوبة في سطر`() {
        val md = listOf(
            "---",
            "title: خطة الأسبوع",
            "created: 2026-11-01 09:30",
            "tags: [شغل, focus]",
            "---",
            "",
            "نص الملاحظة"
        ).joinToString("\n")

        val note = ObsidianImportFormat.parse(md, "ملف")!!
        assertEquals("خطة الأسبوع", note.title)
        assertEquals(listOf("شغل", "focus"), note.tags)
        assertTrue(note.content.contains("نص الملاحظة"))
        assertTrue(note.content.contains("#شغل"))
        assertFalse(note.content.contains("---"))
    }

    @Test
    fun `بيقرا التاجات المكتوبة كقائمة`() {
        val md = listOf(
            "---",
            "tags:",
            "  - مشروع",
            "  - note_2",
            "---",
            "محتوى"
        ).joinToString("\n")

        val note = ObsidianImportFormat.parse(md, "ملف")!!
        assertEquals(listOf("مشروع", "note_2"), note.tags)
    }

    @Test
    fun `من غير front matter بيعتمد على أول عنوان`() {
        val note = ObsidianImportFormat.parse("# عنوان من النص\n\nكلام", "اسم الملف")!!
        assertEquals("عنوان من النص", note.title)
    }

    @Test
    fun `من غير عنوان بيستخدم اسم الملف`() {
        val note = ObsidianImportFormat.parse("كلام بس", "اسم-الملف")!!
        assertEquals("اسم-الملف", note.title)
    }

    @Test
    fun `مش بيضيف تاج موجود أصلاً في النص`() {
        val md = listOf("---", "tags: [شغل]", "---", "شغل على #شغل").joinToString("\n")
        val note = ObsidianImportFormat.parse(md, "ملف")!!
        assertEquals(1, Regex("#شغل").findAll(note.content).count())
    }

    @Test
    fun `ملف فاضي بيرجع null`() {
        assertNull(ObsidianImportFormat.parse("   \n\n", "ملف"))
    }

    @Test
    fun `بيتجاهل مجلدات Obsidian المخفية`() {
        assertTrue(ObsidianImportFormat.shouldSkipPath(".obsidian/app.json"))
        assertTrue(ObsidianImportFormat.shouldSkipPath(".trash/قديم.md"))
        assertFalse(ObsidianImportFormat.shouldSkipPath("مشاريع/خطة.md"))
    }
}
