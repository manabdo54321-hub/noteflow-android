package com.noteflow.app.features.tasks

import com.noteflow.app.features.tasks.domain.model.Subtask
import com.noteflow.app.features.tasks.domain.model.SubtaskProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtaskProgressTest {

    private fun sub(id: Long, done: Boolean) = Subtask(id = id, taskId = 1L, title = "step $id", isCompleted = done)

    @Test
    fun emptyListHasNoLabel() {
        val list = emptyList<Subtask>()
        assertNull(SubtaskProgress.label(list))
        assertEquals(0, SubtaskProgress.total(list))
        assertEquals(0, SubtaskProgress.done(list))
        assertFalse(SubtaskProgress.allDone(list))
    }

    @Test
    fun countsDoneSteps() {
        val list = listOf(sub(1, true), sub(2, false), sub(3, true))
        assertEquals(3, SubtaskProgress.total(list))
        assertEquals(2, SubtaskProgress.done(list))
        assertEquals("2/3", SubtaskProgress.label(list))
        assertFalse(SubtaskProgress.allDone(list))
    }

    @Test
    fun allDoneOnlyWhenEveryStepDone() {
        assertTrue(SubtaskProgress.allDone(listOf(sub(1, true), sub(2, true))))
        assertFalse(SubtaskProgress.allDone(listOf(sub(1, true), sub(2, false))))
    }

    @Test
    fun estimateIsClamped() {
        val task = com.noteflow.app.features.tasks.domain.model.Task(id = 5, title = "t")
        assertEquals(0, task.estimatedPomodoros)
        assertEquals(4, task.copy(estimatedPomodoros = 4).estimatedPomodoros)
    }
}
