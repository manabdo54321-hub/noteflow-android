package com.noteflow.app.features.habits

import com.noteflow.app.features.habits.domain.HabitNoteBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitNoteBlockTest {

    @Test
    fun addsBlockToEmptyNote() {
        val result = HabitNoteBlock.render("", listOf("رياضة"), "3 ديسمبر 2026")
        assertTrue(result.contains(HabitNoteBlock.START))
        assertTrue(result.contains("عادات النهاردة (3 ديسمبر 2026)"))
        assertTrue(result.contains("✅ رياضة"))
    }

    @Test
    fun keepsUserTextUntouched() {
        val original = "كتبت كلامي بنفسي\n\nوسطر تاني"
        val result = HabitNoteBlock.render(original, listOf("رياضة", "قراءة"), "3 ديسمبر 2026")
        assertTrue(result.startsWith(original))
        assertTrue(result.contains("✅ رياضة، ✅ قراءة"))
    }

    @Test
    fun replacesExistingBlockInsteadOfDuplicating() {
        val once = HabitNoteBlock.render("نصي", listOf("رياضة"), "3 ديسمبر 2026")
        val twice = HabitNoteBlock.render(once, listOf("قراءة"), "3 ديسمبر 2026")
        assertEquals(1, Regex(HabitNoteBlock.START).findAll(twice).count())
        assertTrue(twice.contains("✅ قراءة"))
        assertFalse(twice.contains("✅ رياضة"))
        assertTrue(twice.startsWith("نصي"))
    }

    @Test
    fun removesBlockWhenNothingDone() {
        val withBlock = HabitNoteBlock.render("نصي", listOf("رياضة"), "3 ديسمبر 2026")
        val cleared = HabitNoteBlock.render(withBlock, emptyList(), "3 ديسمبر 2026")
        assertEquals("نصي", cleared)
    }

    @Test
    fun readsBackCompletedNames() {
        val content = HabitNoteBlock.render("نص", listOf("رياضة", "قراءة"), "3 ديسمبر 2026")
        assertEquals(listOf("رياضة", "قراءة"), HabitNoteBlock.completedNamesIn(content))
    }

    @Test
    fun noBlockMeansNoNames() {
        assertEquals(emptyList<String>(), HabitNoteBlock.completedNamesIn("ملاحظة عادية"))
    }
}
