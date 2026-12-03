package com.noteflow.app.features.notes

import com.noteflow.app.features.notes.domain.DailyNoteDates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DailyNoteDatesTest {

    @Test
    fun keyUsesIsoFormat() {
        assertEquals("2026-12-03", DailyNoteDates.keyOf(LocalDate.of(2026, 12, 3)))
    }

    @Test
    fun labelIsArabicDate() {
        assertEquals("3 ديسمبر 2026", DailyNoteDates.labelOf("2026-12-03"))
    }

    @Test
    fun titleFollowsJournalTemplate() {
        assertEquals("يوميات 3 ديسمبر 2026", DailyNoteDates.titleOf("2026-12-03"))
    }

    @Test
    fun shiftGoesBackAndForward() {
        assertEquals("2026-12-02", DailyNoteDates.shift("2026-12-03", -1))
        assertEquals("2026-12-04", DailyNoteDates.shift("2026-12-03", 1))
    }

    @Test
    fun shiftCrossesMonthAndYear() {
        assertEquals("2027-01-01", DailyNoteDates.shift("2026-12-31", 1))
        assertEquals("2026-11-30", DailyNoteDates.shift("2026-12-01", -1))
    }

    @Test
    fun parseAcceptsIsoAndLocalFormats() {
        assertEquals("2026-12-03", DailyNoteDates.parseInput("2026-12-03"))
        assertEquals("2026-12-03", DailyNoteDates.parseInput("3/12/2026"))
        assertEquals("2026-12-03", DailyNoteDates.parseInput("3-12-2026"))
        assertEquals("2026-12-03", DailyNoteDates.parseInput("03/12/26"))
    }

    @Test
    fun parseRejectsInvalidInput() {
        assertNull(DailyNoteDates.parseInput(""))
        assertNull(DailyNoteDates.parseInput("بكرة"))
        assertNull(DailyNoteDates.parseInput("2026-13-40"))
        assertNull(DailyNoteDates.parseInput("31/2/2026"))
    }

    @Test
    fun labelAndTitleRoundTripThroughShift() {
        val key = DailyNoteDates.shift(DailyNoteDates.todayKey(), 0)
        assertEquals(DailyNoteDates.titleOf(key), "يوميات " + DailyNoteDates.labelOf(key))
    }
}
