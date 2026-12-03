package com.noteflow.app.features.tasks.domain.model

import java.util.Calendar
import java.util.TimeZone

/** تكرار المهمة. NONE = مهمة عادية. */
enum class Recurrence { NONE, DAILY, WEEKLY, MONTHLY }

/** حساب الميعاد الجاي للمهمة المتكررة، من غير أي اعتماد على أندرويد. */
object RecurrencePlanner {

    /** الميعاد الجاي بعد ما المهمة تتأكد. لو مفيش تكرار بيرجع null. */
    fun nextDueDate(dueDate: Long?, recurrence: Recurrence, now: Long = System.currentTimeMillis()): Long? {
        if (recurrence == Recurrence.NONE) return null
        val base = dueDate ?: now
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
}
