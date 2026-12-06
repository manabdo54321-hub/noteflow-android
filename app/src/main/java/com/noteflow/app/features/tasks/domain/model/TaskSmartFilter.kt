package com.noteflow.app.features.tasks.domain.model

import java.util.Calendar
import java.util.TimeZone

/** عروض ذكية لقائمة المهام حسب تاريخ الاستحقاق. */
enum class TaskSmartFilter { ALL, TODAY, TOMORROW, NEXT_7_DAYS, SCHEDULED, UNSCHEDULED }

object TaskSmartFilterRules {

    fun label(filter: TaskSmartFilter): String = when (filter) {
        TaskSmartFilter.ALL -> "الكل"
        TaskSmartFilter.TODAY -> "النهارده"
        TaskSmartFilter.TOMORROW -> "بكرة"
        TaskSmartFilter.NEXT_7_DAYS -> "7 أيام"
        TaskSmartFilter.SCHEDULED -> "مخطط"
        TaskSmartFilter.UNSCHEDULED -> "بدون تاريخ"
    }

    /** هل المهمة بتظهر في العرض الذكي ده؟ */
    fun matches(dueDate: Long?, filter: TaskSmartFilter, now: Long, zone: TimeZone = TimeZone.getDefault()): Boolean {
        if (filter == TaskSmartFilter.ALL) return true
        if (filter == TaskSmartFilter.SCHEDULED) return dueDate != null
        if (filter == TaskSmartFilter.UNSCHEDULED) return dueDate == null
        if (dueDate == null) return false
        val todayStart = startOfDay(now, zone)
        val tomorrowStart = addDays(todayStart, 1, zone)
        val afterTomorrow = addDays(todayStart, 2, zone)
        val weekEnd = addDays(todayStart, 7, zone)
        return when (filter) {
            TaskSmartFilter.TODAY -> dueDate < tomorrowStart
            TaskSmartFilter.TOMORROW -> dueDate >= tomorrowStart && dueDate < afterTomorrow
            TaskSmartFilter.NEXT_7_DAYS -> dueDate < weekEnd
            else -> true
        }
    }

    fun startOfDay(time: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = Calendar.getInstance(zone)
        calendar.timeInMillis = time
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun addDays(time: Long, days: Int, zone: TimeZone): Long {
        val calendar = Calendar.getInstance(zone)
        calendar.timeInMillis = time
        calendar.add(Calendar.DAY_OF_YEAR, days)
        return calendar.timeInMillis
    }
}
