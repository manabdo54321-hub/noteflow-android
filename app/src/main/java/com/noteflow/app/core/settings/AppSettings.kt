package com.noteflow.app.core.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * إعدادات الكتابة والعرض اللي المستخدم بيغيّرها من شاشة الإعدادات.
 *
 * بتتخزن على الجهاز (SharedPreferences) وبتتقرأ منها الواجهات مباشرة،
 * فأي تغيير بيلزم على طول من غير ما يحتاج إعادة تشغيل.
 */
object AppSettings {

    private const val PREFS = "noteflow_settings"
    private const val KEY_FONT = "editor_font_sp"

    const val DEFAULT_FONT_SP = 15f
    val FONT_CHOICES = listOf(13f, 15f, 18f, 21f)

    private var prefs: SharedPreferences? = null

    private val _fontSp = MutableStateFlow(DEFAULT_FONT_SP)

    /** حجم خط المحرر بالنقطة (sp). */
    val fontSp: StateFlow<Float> = _fontSp.asStateFlow()

    /** بيتنادى مرة واحدة من Application.onCreate. */
    fun install(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        _fontSp.value = p.getFloat(KEY_FONT, DEFAULT_FONT_SP)
    }

    fun setFontSp(value: Float) {
        _fontSp.value = value
        prefs?.edit()?.putFloat(KEY_FONT, value)?.apply()
    }

    /** وصف عربي للحجم عشان يظهر في شاشة الإعدادات. */
    fun fontLabel(value: Float): String = when {
        value <= 13f -> "صغير"
        value <= 15f -> "متوسط"
        value <= 18f -> "كبير"
        else -> "كبير جدًا"
    }
}
