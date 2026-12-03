package com.noteflow.app.features.habits

import com.noteflow.app.features.habits.domain.HabitStats
import org.junit.Assert.assertEquals
import org.junit.Test

class HabitStatsTest {

    private val today = "2026-12-03"

    @Test
    fun streakCountsConsecutiveDaysEndingToday() {
        val done = setOf("2026-12-01", "2026-12-02", "2026-12-03")
        assertEquals(3, HabitStats.streak(done, today))
    }

    @Test
    fun streakAllowsTodayStillOpen() {
        val done = setOf("2026-12-01", "2026-12-02")
        assertEquals(2, HabitStats.streak(done, today))
    }

    @Test
    fun streakStopsAtGap() {
        val done = setOf("2026-11-28", "2026-12-02", "2026-12-03")
        assertEquals(2, HabitStats.streak(done, today))
    }

    @Test
    fun streakIsZeroWhenNothingDone() {
        assertEquals(0, HabitStats.streak(emptySet(), today))
    }

    @Test
    fun streakIsZeroWhenLastDoneWasTwoDaysAgo() {
        assertEquals(0, HabitStats.streak(setOf("2026-12-01"), today))
    }

    @Test
    fun weeklyRateCountsLastSevenDays() {
        val done = setOf("2026-12-03", "2026-12-01", "2026-11-28")
        assertEquals(42, HabitStats.weeklyRate(done, today))
    }

    @Test
    fun weeklyRateIgnoresOlderDays() {
        val done = setOf("2026-11-20", "2026-11-21")
        assertEquals(0, HabitStats.weeklyRate(done, today))
    }

    @Test
    fun weeklyRateIsHundredWhenWeekIsFull() {
        val done = (0..6).map { com.noteflow.app.features.notes.domain.DailyNoteDates.shift(today, -it.toLong()) }.toSet()
        assertEquals(100, HabitStats.weeklyRate(done, today))
    }
}
