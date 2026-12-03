package com.noteflow.app.features.habits.domain

import com.noteflow.app.features.notes.domain.DailyNoteDates

/** حسابات بسيطة للسلسلة ونسبة الأسبوع — منطق نقي بيتغطى باختبارات unit. */
object HabitStats {

    /**
     * عدد الأيام المتتابعة اللي اتعملت فيها العادة، وآخرها النهاردة أو إمبارح.
     * لو النهاردة لسه ما اتعملتش، السلسلة بتتحسب من إمبارح (اليوم لسه ما خلصش).
     */
    fun streak(doneDates: Set<String>, todayKey: String): Int {
        var cursor = if (doneDates.contains(todayKey)) todayKey else DailyNoteDates.shift(todayKey, -1)
        var count = 0
        while (doneDates.contains(cursor)) {
            count++
            cursor = DailyNoteDates.shift(cursor, -1)
        }
        return count
    }

    /** نسبة الإنجاز في آخر ٧ أيام (٠-١٠٠). */
    fun weeklyRate(doneDates: Set<String>, todayKey: String): Int {
        var done = 0
        for (offset in 0..6) {
            if (doneDates.contains(DailyNoteDates.shift(todayKey, -offset.toLong()))) done++
        }
        return done * 100 / 7
    }
}
