package com.noteflow.app.features.ai

import com.noteflow.app.features.ai.data.AiAction
import com.noteflow.app.features.ai.domain.LocalCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalCommandParserTest {

    @Test
    fun `adds a task with the rest of the sentence as title`() {
        val action = LocalCommandParser.parse("أضف مهمة أشتري لبن")
        assertEquals(AiAction.AddTask("أشتري لبن"), action)
    }

    @Test
    fun `deletes a task by name`() {
        assertEquals(AiAction.DeleteTask("تقرير"), LocalCommandParser.parse("احذف مهمة تقرير"))
    }

    @Test
    fun `starts the timer with the given minutes`() {
        assertEquals(AiAction.StartTimer(25), LocalCommandParser.parse("ابدأ تايمر 25 دقيقة"))
    }

    @Test
    fun `defaults to 25 minutes when no number is given`() {
        assertEquals(AiAction.StartTimer(25), LocalCommandParser.parse("شغل التايمر"))
    }

    @Test
    fun `stops the timer`() {
        assertEquals(AiAction.StopTimer(), LocalCommandParser.parse("وقّف التايمر"))
    }

    @Test
    fun `free chat is not treated as a command`() {
        assertNull(LocalCommandParser.parse("إيه أهم حاجة عملتها النهاردة؟"))
    }

    @Test
    fun `normalize removes diacritics and unifies letters`() {
        val normalized = LocalCommandParser.normalize("أَضِف مَهَمّة")
        assertTrue(normalized, normalized.contains("اضف"))
        assertTrue(normalized, normalized.contains("مهمه"))
    }
}
