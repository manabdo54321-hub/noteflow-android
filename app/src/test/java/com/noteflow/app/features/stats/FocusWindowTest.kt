package com.noteflow.app.features.stats

import com.noteflow.app.features.stats.domain.FocusWindow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class FocusWindowTest {

    private fun at(y: Int, m: Int, d: Int, h: Int = 12): Long {
        val c = Calendar.getInstance()
        c.set(y, m - 1, d, h, 0, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    @Test
    fun startOfDayIsMidnight() {
        val start = FocusWindow.startOfDay(at(2026, 12, 3, 18))
        val c = Calendar.getInstance()
        c.timeInMillis = start
        assertEquals(0, c.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, c.get(Calendar.MINUTE))
        assertEquals(3, c.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun lastSevenDaysStartsSixDaysAgo() {
        val now = at(2026, 12, 3, 18)
        val start = FocusWindow.startOfLastSevenDays(now)
        val diff = TimeUnit.MILLISECONDS.toDays(FocusWindow.startOfDay(now) - start)
        assertEquals(6L, diff)
    }

    @Test
    fun dayStartWalksBackwards() {
        val now = at(2026, 12, 3, 18)
        assertEquals(FocusWindow.startOfDay(now), FocusWindow.dayStart(0, now))
        assertEquals(1L, TimeUnit.MILLISECONDS.toDays(FocusWindow.startOfDay(now) - FocusWindow.dayStart(1, now)))
    }

    @Test
    fun formatsMinutes() {
        assertEquals("0 د", FocusWindow.formatMinutes(0))
        assertEquals("45 د", FocusWindow.formatMinutes(45))
        assertEquals("1 س", FocusWindow.formatMinutes(60))
        assertEquals("1 س 30 د", FocusWindow.formatMinutes(90))
    }
}
