package com.noteflow.app.features.notes

import com.noteflow.app.features.notes.domain.NoteTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteTitleTest {

    @Test
    fun keepsExplicitTitle() {
        assertEquals("مشروع", NoteTitle.resolve("مشروع", "أي حاجة"))
    }

    @Test
    fun derivesTitleFromFirstContentLine() {
        assertEquals("اشتري لبن", NoteTitle.resolve("", "اشتري لبن\nوكمان عيش"))
    }

    @Test
    fun skipsEmptyLinesAndHeadings() {
        assertEquals("العنوان الحقيقي", NoteTitle.resolve("", "\n\n# \nالعنوان الحقيقي"))
    }

    @Test
    fun stripsMarkdownMarkers() {
        assertEquals("بند أول", NoteTitle.resolve("", "- بند أول"))
        assertEquals("اقتباس", NoteTitle.resolve("", "> اقتباس"))
        assertEquals("خطوة", NoteTitle.resolve("", "1. خطوة"))
    }

    @Test
    fun blankContentGivesBlankTitle() {
        assertEquals("", NoteTitle.resolve("", "   \n\n "))
    }

    @Test
    fun longTitleIsTruncated() {
        val long = "ا".repeat(200)
        assertEquals(NoteTitle.MAX_LENGTH, NoteTitle.resolve("", long).length)
    }

    @Test
    fun somethingToSaveRules() {
        assertFalse(NoteTitle.hasSomethingToSave("", "  \n "))
        assertTrue(NoteTitle.hasSomethingToSave("", "نص"))
        assertTrue(NoteTitle.hasSomethingToSave("عنوان", ""))
    }
}
