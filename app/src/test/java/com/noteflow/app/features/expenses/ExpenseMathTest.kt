package com.noteflow.app.features.expenses

import com.noteflow.app.features.expenses.domain.ExpenseMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class ExpenseMathTest {

    @Test
    fun parsesWholeAndDecimalAmounts() {
        assertEquals(1200L, ExpenseMath.parseMinor("12"))
        assertEquals(1250L, ExpenseMath.parseMinor("12.5"))
        assertEquals(1205L, ExpenseMath.parseMinor("12.05"))
        assertEquals(1250L, ExpenseMath.parseMinor(" 12,50 "))
    }

    @Test
    fun parsesArabicIndicDigitsAndSeparators() {
        assertEquals(1250L, ExpenseMath.parseMinor("١٢٫٥"))
        assertEquals(10000L, ExpenseMath.parseMinor("١٠٠"))
    }

    @Test
    fun rejectsInvalidAmounts() {
        assertNull(ExpenseMath.parseMinor(""))
        assertNull(ExpenseMath.parseMinor("0"))
        assertNull(ExpenseMath.parseMinor("0.00"))
        assertNull(ExpenseMath.parseMinor("-5"))
        assertNull(ExpenseMath.parseMinor("abc"))
        assertNull(ExpenseMath.parseMinor("1.234"))
        assertNull(ExpenseMath.parseMinor("1.2.3"))
    }

    @Test
    fun formatsMinorUnits() {
        assertEquals("12", ExpenseMath.format(1200))
        assertEquals("12.50", ExpenseMath.format(1250))
        assertEquals("12.05", ExpenseMath.format(1205))
        assertEquals("0.99", ExpenseMath.format(99))
    }

    @Test
    fun blankCategoryFallsBackToDefault() {
        assertEquals(ExpenseMath.DEFAULT_CATEGORY, ExpenseMath.normalizeCategory("   "))
        assertEquals("أكل", ExpenseMath.normalizeCategory(" أكل "))
    }

    @Test
    fun firstDayKeyIsIsoDate() {
        assertEquals("2026-12-01", ExpenseMath.firstDayKey(YearMonth.of(2026, 12)))
        assertEquals("2027-01-01", ExpenseMath.firstDayKey(YearMonth.of(2026, 12).plusMonths(1)))
    }

    @Test
    fun summaryTotalsAndSortsCategories() {
        val summary = ExpenseMath.summarize(
            listOf("أكل" to 5000L, "مواصلات" to 2500L, "أكل" to 2500L)
        )
        assertEquals(10000L, summary.totalMinor)
        assertEquals(listOf("أكل", "مواصلات"), summary.categories.map { it.category })
        assertEquals(7500L, summary.categories[0].totalMinor)
        assertEquals(75, summary.categories[0].percent)
        assertEquals(25, summary.categories[1].percent)
    }

    @Test
    fun emptySummaryIsZero() {
        val summary = ExpenseMath.summarize(emptyList())
        assertEquals(0L, summary.totalMinor)
        assertEquals(0, summary.categories.size)
    }
}
