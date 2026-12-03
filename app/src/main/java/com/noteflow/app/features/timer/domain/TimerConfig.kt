package com.noteflow.app.features.timer.domain

/** إعدادات جلسات التركيز. القيم بالدقايق، وبتتقصّ على حدود معقولة. */
data class TimerConfig(
    val workMin: Int = 25,
    val shortBreakMin: Int = 5,
    val longBreakMin: Int = 15,
    val longBreakEvery: Int = 4,
    val autoStartNext: Boolean = false
) {
    fun coerced() = copy(
        workMin = workMin.coerceIn(1, 600),
        shortBreakMin = shortBreakMin.coerceIn(1, 60),
        longBreakMin = longBreakMin.coerceIn(1, 120),
        longBreakEvery = longBreakEvery.coerceIn(2, 12)
    )

    val workMs get() = workMin * 60_000L
}

object TimerPlanner {

    /** هل الاستراحة اللي بعد جلسة التركيز رقم [completedWork] استراحة طويلة؟ */
    fun isLongBreak(completedWork: Int, config: TimerConfig): Boolean =
        completedWork > 0 && completedWork % config.longBreakEvery == 0

    /** مدة الجلسة الجاية بالمللي ثانية. */
    fun durationMs(isWork: Boolean, completedWork: Int, config: TimerConfig): Long = when {
        isWork -> config.workMs
        isLongBreak(completedWork, config) -> config.longBreakMin * 60_000L
        else -> config.shortBreakMin * 60_000L
    }

    /** مدة الجلسة بالدقايق، للتسجيل في السجل. */
    fun minutes(isWork: Boolean, completedWork: Int, config: TimerConfig): Int =
        (durationMs(isWork, completedWork, config) / 60_000L).toInt()
}
