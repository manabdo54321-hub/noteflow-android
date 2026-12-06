package com.noteflow.app.core.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * البند ١٧ من فيديو عبدو: الأرقام كانت مخلوطة (٥ ديسمبر ٢٠٢٦ جنب 5 ديسمبر 2026، وتايمر ٢٥:٠٠).
 * القاعدة: أرقام لاتينية في كل حاجة، وأسماء الشهور عربي.
 */
class NfFormatTest {

    private val arabicIndic = '\u0660'..'\u0669'

    private fun hasArabicDigits(text: String) = text.any { it in arabicIndic }

    private fun date(y: Int, m: Int, d: Int, h: Int = 9): Long {
        val c = Calendar.getInstance()
        c.set(y, m - 1, d, h, 30, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    @Test
    fun datesUseLatinDigitsAndArabicMonthNames() {
        val text = NfFormat.date("d MMMM yyyy", date(2026, 12, 5))
        assertFalse("مفيش أرقام عربية في التاريخ: $text", hasArabicDigits(text))
        assertTrue("الشهر لازم يفضل عربي: $text", text.contains("ديسمبر"))
        assertTrue("اليوم لازم يبقى 5: $text", text.startsWith("5 "))
        assertTrue("السنة لازم تبقى 2026: $text", text.contains("2026"))
    }

    @Test
    fun timerPatternsUseLatinDigits() {
        assertEquals("25:00", NfFormat.format("%02d:%02d", 25, 0))
        assertEquals("05", NfFormat.format("%02d", 5))
        assertEquals("01:02:03", NfFormat.format("%02d:%02d:%02d", 1, 2, 3))
    }

    @Test
    fun arabicDigitsAreConvertedToLatin() {
        assertEquals("2026-12-05", NfFormat.latinDigits("٢٠٢٦-١٢-٠٥"))
        assertEquals("7 أيام", NfFormat.latinDigits("٧ أيام"))
        assertEquals("مفيش أرقام هنا", NfFormat.latinDigits("مفيش أرقام هنا"))
    }
}
