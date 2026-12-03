package com.noteflow.app.features.stats.domain

import java.util.Calendar
import java.util.TimeZone

/** حدود الفترات الزمنية لإحصائيات التركيز، من غير أي اعتماد على أندرويد. */
object FocusWindow {

    fun startOfDay(now: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = Calendar.getInstance(zone)
        calendar.timeInMillis = now
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    /** آخر ٧ أيام، شاملة النهارده. */
    fun startOfLastSevenDays(now: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = Calendar.getInstance(zone)
        calendar.timeInMillis = startOfDay(now, zone)
        calendar.add(Calendar.DAY_OF_YEAR, -6)
        return calendar.timeInMillis
    }

    /** بداية اليوم قبل [daysAgo] يوم. */
    fun dayStart(daysAgo: Int, now: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = Calendar.getInstance(zone)
        calendar.timeInMillis = startOfDay(now, zone)
        calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return calendar.timeInMillis
    }

    /** نص مختصر للدقايق: "٤٥ د" أو "١س ٣٠د". */
    fun formatMinutes(minutes: Int): String {
        if (minutes <= 0) return "0 د"
        val hours = minutes / 60
        val rest = minutes % 60
        return when {
            hours == 0 -> "$rest د"
            rest == 0 -> "$hours س"
            else -> "$hours س $rest د"
        }
    }
}
