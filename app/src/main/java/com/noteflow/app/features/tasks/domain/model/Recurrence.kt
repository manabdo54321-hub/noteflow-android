package com.noteflow.app.features.tasks.domain.model

import java.util.Calendar
import java.util.TimeZone

/** تكرار المهمة. NONE = مهمة عادية. */
enum class Recurrence { NONE, DAILY, WEEKLY, MONTHLY }

/** حساب الميعاد الجاي للمهمة المتكررة، من غير أي اعتماد على أندرويد. */
object RecurrencePlanner {

    /**
     * الميعاد الجاي بعد ما المهمة تتأكد. لو مفيش تكرار بيرجع null.
     * [weekDaysMask] بتتستخدم مع التكرار الأسبوعي لما المستخدم يختار أيام محددة (البند ١٠).
     */
    fun nextDueDate(
        dueDate: Long?,
        recurrence: Recurrence,
        weekDaysMask: Int = 0,
        now: Long = System.currentTimeMillis()
    ): Long? {
        if (recurrence == Recurrence.NONE) return null
        val base = dueDate ?: now
        if (recurrence == Recurrence.WEEKLY && weekDaysMask and WeekDays.ALL != 0) {
            var selected = WeekDays.nextAfter(base, weekDaysMask) ?: return null
            var guard = 0
            while (selected <= now && guard < 400) {
                selected = WeekDays.nextAfter(selected, weekDaysMask) ?: return null
                guard++
            }
            return selected
        }
        var next = add(base, recurrence)
        // لو الميعاد اللي فات قديم، بنقدّم لحد ما يبقى في المستقبل.
        var guard = 0
        while (next <= now && guard < 400) {
            next = add(next, recurrence)
            guard++
        }
        return next
    }

    private fun add(time: Long, recurrence: Recurrence): Long {
        val calendar = Calendar.getInstance(TimeZone.getDefault())
        calendar.timeInMillis = time
        when (recurrence) {
            Recurrence.DAILY -> calendar.add(Calendar.DAY_OF_YEAR, 1)
            Recurrence.WEEKLY -> calendar.add(Calendar.WEEK_OF_YEAR, 1)
            Recurrence.MONTHLY -> calendar.add(Calendar.MONTH, 1)
            Recurrence.NONE -> Unit
        }
        return calendar.timeInMillis
    }

    fun label(recurrence: Recurrence): String = when (recurrence) {
        Recurrence.NONE -> "بدون تكرار"
        Recurrence.DAILY -> "كل يوم"
        Recurrence.WEEKLY -> "كل أسبوع"
        Recurrence.MONTHLY -> "كل شهر"
    }

    /** نفس [label] بس بتحط أيام الأسبوع المختارة جنب «كل أسبوع». */
    fun label(recurrence: Recurrence, weekDaysMask: Int): String {
        val days = WeekDays.summary(weekDaysMask)
        return if (recurrence == Recurrence.WEEKLY && days != null) "كل أسبوع — $days" else label(recurrence)
    }
}

/**
 * أيام التكرار الأسبوعي (البند ١٠). الأسبوع عربي: bit0=السبت … bit6=الجمعة.
 * mask = 0 معناها «كل أسبوع» بالسلوك القديم: نفس اليوم كل ٧ أيام.
 */
object WeekDays {

    /** كل الأيام السبعة محددة. */
    const val ALL = 0x7F

    /** أسماء الأيام بالترتيب اللي بيظهر في الشرائح. */
    val labels: List<String> = listOf("سبت", "أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة")

    private val calendarDays = intArrayOf(
        Calendar.SATURDAY, Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY,
        Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY
    )

    private fun indexOfDay(time: Long): Int {
        val calendar = Calendar.getInstance(TimeZone.getDefault())
        calendar.timeInMillis = time
        return calendarDays.indexOf(calendar.get(Calendar.DAY_OF_WEEK))
    }

    /** bit اليوم اللي التاريخ واقع فيه. */
    fun bitOf(time: Long): Int {
        val index = indexOfDay(time)
        return if (index < 0) 0 else 1 shl index
    }

    /** الافتراضي لما المستخدم يختار «كل أسبوع»: يوم الاستحقاق، أو يوم إنشاء المهمة. */
    fun defaultMask(time: Long?): Int = bitOf(time ?: System.currentTimeMillis())

    fun has(mask: Int, index: Int): Boolean = mask and (1 shl index) != 0

    fun toggle(mask: Int, index: Int): Int = mask xor (1 shl index)

    fun count(mask: Int): Int = Integer.bitCount(mask and ALL)

    fun selectedLabels(mask: Int): List<String> = (0..6).filter { has(mask, it) }.map { labels[it] }

    /** «3 أيام: سبت، اثنين، خميس» — أو null لو مفيش أيام مختارة. */
    fun summary(mask: Int): String? {
        val chosen = selectedLabels(mask)
        if (chosen.isEmpty()) return null
        return "${chosen.size} أيام: ${chosen.joinToString("، ")}"
    }

    /** أقرب يوم مختار بعد [after] (مش شامل اليوم نفسه). */
    fun nextAfter(after: Long, mask: Int): Long? {
        if (mask and ALL == 0) return null
        val calendar = Calendar.getInstance(TimeZone.getDefault())
        calendar.timeInMillis = after
        repeat(8) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            val index = calendarDays.indexOf(calendar.get(Calendar.DAY_OF_WEEK))
            if (index >= 0 && has(mask, index)) return calendar.timeInMillis
        }
        return null
    }
}
