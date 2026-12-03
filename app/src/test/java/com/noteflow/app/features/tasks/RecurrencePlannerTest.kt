package com.noteflow.app.features.tasks

import com.noteflow.app.features.tasks.domain.model.Recurrence
import com.noteflow.app.features.tasks.domain.model.RecurrencePlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class RecurrencePlannerTest {

    private val day = TimeUnit.DAYS.toMillis(1)

    private fun at(y: Int, m: Int, d: Int, h: Int = 9): Long {
        val c = Calendar.getInstance()
        c.set(y, m - 1, d, h, 0, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    @Test
    fun noRecurrenceHasNoNextDate() {
        assertNull(RecurrencePlanner.nextDueDate(at(2026, 12, 3), Recurrence.NONE, at(2026, 12, 3, 12)))
    }

    @Test
    fun dailyMovesOneDayForward() {
        val due = at(2026, 12, 3)
        val now = at(2026, 12, 3, 12)
        val next = RecurrencePlanner.nextDueDate(due, Recurrence.DAILY, now)
        assertTrue("الميعاد الجاي لازم يكون في المستقبل", next!! > now)
        assertEquals(at(2026, 12, 4), next)
    }

    @Test
    fun weeklyMovesSevenDays() {
        val due = at(2026, 12, 3)
        val next = RecurrencePlanner.nextDueDate(due, Recurrence.WEEKLY, at(2026, 12, 3, 12))
        assertEquals(due + 7 * day, next)
    }

    @Test
    fun monthlyMovesOneMonth() {
        val due = at(2026, 12, 3)
        val next = RecurrencePlanner.nextDueDate(due, Recurrence.MONTHLY, at(2026, 12, 3, 12))
        assertEquals(at(2027, 1, 3), next)
    }

    @Test
    fun oldDueDateCatchesUpToTheFuture() {
        val due = at(2026, 10, 1)
        val now = at(2026, 12, 3, 12)
        val next = RecurrencePlanner.nextDueDate(due, Recurrence.DAILY, now)
        assertTrue("لازم يتقدّم لحد ما يبقى بعد النهارده", next!! > now)
        assertTrue(next - now <= day)
    }

    @Test
    fun missingDueDateFallsBackToNow() {
        val now = at(2026, 12, 3, 12)
        val next = RecurrencePlanner.nextDueDate(null, Recurrence.DAILY, now)
        assertTrue(next!! > now)
    }

    @Test
    fun labelsAreInArabic() {
        assertEquals("بدون تكرار", RecurrencePlanner.label(Recurrence.NONE))
        assertEquals("كل يوم", RecurrencePlanner.label(Recurrence.DAILY))
    }
}
