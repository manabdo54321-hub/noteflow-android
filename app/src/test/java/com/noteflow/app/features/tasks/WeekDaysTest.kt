package com.noteflow.app.features.tasks

import com.noteflow.app.features.tasks.domain.model.Recurrence
import com.noteflow.app.features.tasks.domain.model.RecurrencePlanner
import com.noteflow.app.features.tasks.domain.model.WeekDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * البند ١٠ من فيديو عبدو: «المفروض أنا أحدد أسبوع كام يوم».
 * الأسبوع عربي: bit0=السبت … bit6=الجمعة.
 */
class WeekDaysTest {

    private val day = TimeUnit.DAYS.toMillis(1)

    private fun at(y: Int, m: Int, d: Int, h: Int = 9): Long {
        val c = Calendar.getInstance()
        c.set(y, m - 1, d, h, 0, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun dayOfWeek(time: Long): Int = Calendar.getInstance().apply { timeInMillis = time }.get(Calendar.DAY_OF_WEEK)

    @Test
    fun saturdayIsTheFirstChip() {
        // 5 ديسمبر 2026 سبت.
        val sat = at(2026, 12, 5)
        assertEquals(Calendar.SATURDAY, dayOfWeek(sat))
        assertTrue(WeekDays.has(WeekDays.defaultMask(sat), 0))
        assertEquals("سبت", WeekDays.labels[0])
    }

    @Test
    fun labelsRunFromSaturdayToFriday() {
        assertEquals(listOf("سبت", "أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة"), WeekDays.labels)
    }

    @Test
    fun toggleAndCountWork() {
        var mask = 0
        assertEquals(0, WeekDays.count(mask))
        mask = WeekDays.toggle(mask, 0)          // سبت
        mask = WeekDays.toggle(mask, 2)          // اثنين
        mask = WeekDays.toggle(mask, 5)          // خميس
        assertEquals(3, WeekDays.count(mask))
        assertTrue(WeekDays.has(mask, 2))
        mask = WeekDays.toggle(mask, 2)          // إلغاء اثنين
        assertFalse(WeekDays.has(mask, 2))
        assertEquals(2, WeekDays.count(mask))
    }

    @Test
    fun summaryShowsCountAndNames() {
        val mask = WeekDays.toggle(WeekDays.toggle(WeekDays.toggle(0, 0), 2), 5)
        assertEquals("3 أيام: سبت، اثنين، خميس", WeekDays.summary(mask))
        assertNull(WeekDays.summary(0))
    }

    @Test
    fun weeklyWithChosenDaysJumpsToTheNextChosenDay() {
        // الميعاد الأربعاء 9 ديسمبر 2026، والأيام المختارة السبت والاثنين.
        val due = at(2026, 12, 9)
        val mask = WeekDays.toggle(WeekDays.toggle(0, 0), 2)
        val next = RecurrencePlanner.nextDueDate(due, Recurrence.WEEKLY, mask, due)
        assertEquals(Calendar.SATURDAY, dayOfWeek(next!!))
        assertEquals(day, (next - due) / day)     // السبت اللي بعد الأربعاء = 3 أيام
    }

    @Test
    fun weeklyWithNoChosenDaysKeepsOldBehaviour() {
        val due = at(2026, 12, 9)
        val next = RecurrencePlanner.nextDueDate(due, Recurrence.WEEKLY, 0, due)
        assertEquals(due + 7 * day, next)
    }

    @Test
    fun weeklySkipsPastDatesWhenTheTaskIsOld() {
        val due = at(2026, 11, 7)                 // سبت قديم
        val now = at(2026, 12, 9)
        val next = RecurrencePlanner.nextDueDate(due, Recurrence.WEEKLY, WeekDays.defaultMask(due), now)
        assertTrue(next!! > now)
        assertEquals(Calendar.SATURDAY, dayOfWeek(next))
    }

    @Test
    fun labelMentionsChosenDaysOnlyForWeekly() {
        val mask = WeekDays.toggle(WeekDays.toggle(0, 0), 2)
        assertEquals("كل أسبوع — 2 أيام: سبت، اثنين", RecurrencePlanner.label(Recurrence.WEEKLY, mask))
        assertEquals("كل أسبوع", RecurrencePlanner.label(Recurrence.WEEKLY, 0))
        assertEquals("كل يوم", RecurrencePlanner.label(Recurrence.DAILY, mask))
        assertEquals("بدون تكرار", RecurrencePlanner.label(Recurrence.NONE, mask))
    }

    @Test
    fun allSevenDaysMaskIsAccepted() {
        assertEquals(7, WeekDays.count(WeekDays.ALL))
        val next = WeekDays.nextAfter(at(2026, 12, 5), WeekDays.ALL)
        assertEquals(at(2026, 12, 5) + day, next)
    }
}
