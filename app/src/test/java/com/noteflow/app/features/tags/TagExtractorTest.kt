package com.noteflow.app.features.tags

import com.noteflow.app.features.tags.domain.TagExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TagExtractorTest {

    @Test
    fun `بيستخرج تاجات إنجليزي وعربي`() {
        val tags = TagExtractor.extractTags("شغل على #مشروع مع #android و #Kotlin")
        assertEquals(listOf("مشروع", "android", "kotlin"), tags)
    }

    @Test
    fun `بيشيل التكرار`() {
        val tags = TagExtractor.extractTags("#focus ثم #Focus وبعدين #focus")
        assertEquals(listOf("focus"), tags)
    }

    @Test
    fun `بيقبل أرقام وشرطة سفلية`() {
        val tags = TagExtractor.extractTags("#note_2 و #2026")
        assertEquals(listOf("note_2", "2026"), tags)
    }

    @Test
    fun `نص من غير تاجات بيرجع فاضي`() {
        assertTrue(TagExtractor.extractTags("ملاحظة عادية من غير أي تاج").isEmpty())
    }

    @Test
    fun `علامة المربع لوحدها مش تاج`() {
        assertTrue(TagExtractor.extractTags("سعر # ثم مسافة").isEmpty())
    }

    @Test
    fun `normalize بيوحّد الحروف والمسافات`() {
        assertEquals("focus", TagExtractor.normalize("  Focus  "))
    }
}
