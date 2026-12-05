package com.noteflow.app.features.expenses.domain

import java.time.YearMonth

/** ملخص شهر: الإجمالي وتفصيل الفئات (الأكبر الأول) مع نسبة كل فئة. */
data class ExpenseSummary(
    val totalMinor: Long,
    val categories: List<CategoryShare>
)

data class CategoryShare(val category: String, val totalMinor: Long, val percent: Int)

/** حسابات المصاريف — منطق نقي من غير Android عشان يتغطى باختبارات unit. */
object ExpenseMath {

    const val DEFAULT_CATEGORY = "أخرى"

    val CATEGORIES = listOf("أكل", "مواصلات", "فواتير", "تسوق", "صحة", "ترفيه", DEFAULT_CATEGORY)

    private const val ARABIC_ZERO = '\u0660'

    /**
     * بيحوّل نص المبلغ لأصغر وحدة. بيقبل أرقام عربية وفاصلة «،» أو «,» أو «٫» أو «.»
     * كفاصلة عشرية، وبحد أقصى رقمين بعد الفاصلة. بيرجع null لو فاضي أو صفر أو شكله غلط.
     */
    fun parseMinor(text: String): Long? {
        val normalized = buildString {
            for (ch in text.trim()) {
                when {
                    ch in '\u0660'..'\u0669' -> append('0' + (ch - ARABIC_ZERO))
                    ch == ',' || ch == '\u066B' || ch == '\u060C' -> append('.')
                    else -> append(ch)
                }
            }
        }
        if (!Regex("^\\d{1,12}(\\.\\d{1,2})?$").matches(normalized)) return null
        val parts = normalized.split('.')
        val whole = parts[0].toLong()
        val fraction = if (parts.size == 2) parts[1].padEnd(2, '0').toLong() else 0L
        val minor = whole * 100 + fraction
        return if (minor > 0) minor else null
    }

    /** 1250 -> "12.50"، و1200 -> "12". */
    fun format(minor: Long): String {
        val whole = minor / 100
        val fraction = minor % 100
        return if (fraction == 0L) "$whole" else "$whole.${fraction.toString().padStart(2, '0')}"
    }

    fun normalizeCategory(category: String): String {
        val trimmed = category.trim()
        return if (trimmed.isEmpty()) DEFAULT_CATEGORY else trimmed
    }

    fun firstDayKey(month: YearMonth): String = month.atDay(1).toString()

    /** يعمل الملخص من (فئة، مبلغ) لكل مصروف. النسب بتتقرّب لأقرب رقم صحيح. */
    fun summarize(items: List<Pair<String, Long>>): ExpenseSummary {
        val total = items.sumOf { it.second }
        val categories = items
            .groupBy({ it.first }, { it.second })
            .map { (category, amounts) ->
                val sum = amounts.sum()
                val percent = if (total == 0L) 0 else ((sum * 100 + total / 2) / total).toInt()
                CategoryShare(category, sum, percent)
            }
            .sortedWith(compareByDescending<CategoryShare> { it.totalMinor }.thenBy { it.category })
        return ExpenseSummary(total, categories)
    }
}
