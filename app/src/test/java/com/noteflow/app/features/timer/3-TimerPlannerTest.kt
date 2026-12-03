package com.noteflow.app.features.timer

import com.noteflow.app.features.timer.domain.TimerConfig
import com.noteflow.app.features.timer.domain.TimerPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerPlannerTest {

    private val cfg = TimerConfig()

    @Test
    fun defaults_match_the_old_fixed_durations() {
        assertEquals(25 * 60_000L, TimerPlanner.durationMs(true, 0, cfg))
        assertEquals(5 * 60_000L, TimerPlanner.durationMs(false, 1, cfg))
        assertEquals(15 * 60_000L, TimerPlanner.durationMs(false, 4, cfg))
    }

    @Test
    fun long_break_comes_every_n_sessions() {
        val c = cfg.copy(longBreakEvery = 3)
        assertFalse(TimerPlanner.isLongBreak(0, c))
        assertFalse(TimerPlanner.isLongBreak(2, c))
        assertTrue(TimerPlanner.isLongBreak(3, c))
        assertTrue(TimerPlanner.isLongBreak(6, c))
    }

    @Test
    fun custom_durations_are_used() {
        val c = TimerConfig(workMin = 50, shortBreakMin = 10, longBreakMin = 30, longBreakEvery = 2)
        assertEquals(50 * 60_000L, TimerPlanner.durationMs(true, 0, c))
        assertEquals(10 * 60_000L, TimerPlanner.durationMs(false, 1, c))
        assertEquals(30 * 60_000L, TimerPlanner.durationMs(false, 2, c))
        assertEquals(30, TimerPlanner.minutes(false, 2, c))
    }

    @Test
    fun values_are_clamped_to_sane_limits() {
        val c = TimerConfig(workMin = 0, shortBreakMin = 999, longBreakMin = -4, longBreakEvery = 1).coerced()
        assertEquals(1, c.workMin)
        assertEquals(60, c.shortBreakMin)
        assertEquals(1, c.longBreakMin)
        assertEquals(2, c.longBreakEvery)
    }
}
