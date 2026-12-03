package com.noteflow.app.core.timer

import android.content.Context

/**
 * بيحفظ جلسة التركيز الشغالة في SharedPreferences.
 *
 * من غير الحفظ ده، لو النظام قتل التطبيق وهو في الخلفية التايمر بيضيع كأنه
 * ما كانش موجود. الخدمة بتكتب الحالة، والشاشة بتقراها لما ترجع تفتح.
 */
object TimerStateStore {

    private const val PREFS = "noteflow_timer_state"
    private const val KEY_END_AT = "end_at"
    private const val KEY_TOTAL = "total_ms"
    private const val KEY_WORK = "is_work"

    data class State(val endAt: Long, val totalMs: Long, val isWork: Boolean)

    fun save(context: Context, endAt: Long, totalMs: Long, isWork: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_END_AT, endAt)
            .putLong(KEY_TOTAL, totalMs)
            .putBoolean(KEY_WORK, isWork)
            .apply()
    }

    /** بترجع الجلسة المحفوظة، أو null لو مفيش جلسة. مش بتحكم على الوقت. */
    fun load(context: Context): State? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val endAt = prefs.getLong(KEY_END_AT, 0L)
        if (endAt <= 0L) return null
        return State(
            endAt = endAt,
            totalMs = prefs.getLong(KEY_TOTAL, 0L),
            isWork = prefs.getBoolean(KEY_WORK, true)
        )
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
