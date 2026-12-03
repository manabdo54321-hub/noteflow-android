package com.noteflow.app.features.tasks

import com.noteflow.app.features.tasks.domain.model.TaskSmartFilter
import com.noteflow.app.features.tasks.domain.model.TaskSmartFilterRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TaskSmartFilterTest {

    private fun at(y: Int, m: Int, d: Int, h: Int = 9): Long {
        val c = Calendar.getInstance()
        c.set(y, m - 1, d, h, 0, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private val now = at(2026, 12, 3, 12)

    @Test
    fun allMatchesEverything() {
        assertTrue(TaskSmartFilterRules.matches(null, TaskSmartFilter.ALL, now))
        assertTrue(TaskSmartFilterRules.matches(at(2026, 12, 3), TaskSmartFilter.ALL, now))
    }

    @Test
    fun todayOnlyTakesTasksDueToday() {
        assertTrue(TaskSmartFilterRules.matches(at(2026, 12, 3, 8), TaskSmartFilter.TODAY, now))
        assertFalse(TaskSmartFilterRules.matches(at(2026, 12, 4, 8), TaskSmartFilter.TODAY, now))
        assertFalse(TaskSmartFilterRules.matches(null, TaskSmartFilter.TODAY, now))
    }

    @Test
    fun tomorrowTakesOnlyTomorrow() {
        assertTrue(TaskSmartFilterRules.matches(at(2026, 12, 4, 8), TaskSmartFilter.TOMORROW, now))
        assertFalse(TaskSmartFilterRules.matches(at(2026, 12, 3, 8), TaskSmartFilter.TOMORROW, now))
    }

    @Test
    fun nextSevenDaysIncludesToday() {
        assertTrue(TaskSmartFilterRules.matches(at(2026, 12, 3, 8), TaskSmartFilter.NEXT_7_DAYS, now))
        assertTrue(TaskSmartFilterRules.matches(at(2026, 12, 8, 8), TaskSmartFilter.NEXT_7_DAYS, now))
        assertFalse(TaskSmartFilterRules.matches(at(2026, 12, 20, 8), TaskSmartFilter.NEXT_7_DAYS, now))
    }

    @Test
    fun scheduledAndUnscheduledSplitByDueDate() {
        assertTrue(TaskSmartFilterRules.matches(at(2026, 12, 20), TaskSmartFilter.SCHEDULED, now))
        assertFalse(TaskSmartFilterRules.matches(null, TaskSmartFilter.SCHEDULED, now))
        assertTrue(TaskSmartFilterRules.matches(null, TaskSmartFilter.UNSCHEDULED, now))
    }

    @Test
    fun labelsAreInArabic() {
        assertEquals("الكل", TaskSmartFilterRules.label(TaskSmartFilter.ALL))
        assertEquals("بكرة", TaskSmartFilterRules.label(TaskSmartFilter.TOMORROW))
    }
}
