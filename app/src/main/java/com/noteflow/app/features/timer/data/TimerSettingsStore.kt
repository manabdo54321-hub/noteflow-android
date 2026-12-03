package com.noteflow.app.features.timer.data

import android.content.Context
import com.noteflow.app.features.timer.domain.TimerConfig

/** بيحفظ إعدادات التايمر محليًا (من غير أي مزامنة). */
class TimerSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("timer_settings", Context.MODE_PRIVATE)

    fun load(): TimerConfig {
        val d = TimerConfig()
        return TimerConfig(
            workMin = prefs.getInt("work", d.workMin),
            shortBreakMin = prefs.getInt("short", d.shortBreakMin),
            longBreakMin = prefs.getInt("long", d.longBreakMin),
            longBreakEvery = prefs.getInt("every", d.longBreakEvery),
            autoStartNext = prefs.getBoolean("auto", d.autoStartNext)
        ).coerced()
    }

    fun save(config: TimerConfig) {
        val c = config.coerced()
        prefs.edit()
            .putInt("work", c.workMin).putInt("short", c.shortBreakMin)
            .putInt("long", c.longBreakMin).putInt("every", c.longBreakEvery)
            .putBoolean("auto", c.autoStartNext).apply()
    }
}
