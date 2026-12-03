package com.noteflow.app.features.notes.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * منطق ملاحظة اليوم: مفاتيح التواريخ، التسمية العربية، والتنقّل بين الأيام.
 * نقي من غير Android عشان يتغطى باختبارات unit.
 */
object DailyNoteDates {

    private val months = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val isoFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    /** مفتاح اليوم اللي بيتخزن في القاعدة، مثال: 2026-12-03 */
    fun keyOf(date: LocalDate): String = date.format(isoFormatter)

    fun todayKey(): String = keyOf(LocalDate.now())

    /** التاريخ بالعربي اللي بيتحط في عنوان الملاحظة ونص القالب. */
    fun labelOf(key: String): String {
        val date = LocalDate.parse(key, isoFormatter)
        return "${date.dayOfMonth} ${months[date.monthValue - 1]} ${date.year}"
    }

    /** عنوان ملاحظة اليوم — نفس نمط قالب «يوميات». */
    fun titleOf(key: String): String = "يوميات ${labelOf(key)}"

    /** يوم قبل أو بعد تاريخ معيّن. */
    fun shift(key: String, days: Long): String = keyOf(LocalDate.parse(key, isoFormatter).plusDays(days))

    /**
     * بيقرا تاريخ مكتوب بإيد المستخدم: 2026-12-03 أو 3/12/2026 أو 3-12-2026.
     * بيرجع مفتاح اليوم، أو null لو المدخل مش تاريخ صحيح.
     */
    fun parseInput(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val isoMatch = Regex("^(\\d{4})-(\\d{1,2})-(\\d{1,2})$").find(trimmed)
        if (isoMatch != null) {
            return buildKey(
                isoMatch.groupValues[1].toInt(),
                isoMatch.groupValues[2].toInt(),
                isoMatch.groupValues[3].toInt()
            )
        }
        val localMatch = Regex("^(\\d{1,2})[/-](\\d{1,2})[/-](\\d{2,4})$").find(trimmed)
        if (localMatch != null) {
            val year = localMatch.groupValues[3].toInt().let { if (it < 100) 2000 + it else it }
            return buildKey(year, localMatch.groupValues[2].toInt(), localMatch.groupValues[1].toInt())
        }
        return null
    }

    private fun buildKey(year: Int, month: Int, day: Int): String? = try {
        keyOf(LocalDate.of(year, month, day))
    } catch (e: java.time.DateTimeException) {
        null
    }
}
