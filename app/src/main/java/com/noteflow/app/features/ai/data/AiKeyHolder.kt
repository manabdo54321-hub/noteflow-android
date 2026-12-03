package com.noteflow.app.features.ai.data

import android.content.Context
import android.content.SharedPreferences

/**
 * مفتاح المساعد الذكي اللي المستخدم بيحطه من الإعدادات.
 *
 * بيتخزن في SharedPreferences خاص بالتطبيق (مش في الكود ومش في الواجهة)،
 * والقراءة بترجع نص فاضي لو لسه مفيش مفتاح.
 */
object AiKeyHolder {

    private const val PREFS = "noteflow_ai"
    private const val KEY = "groq_key"

    @Volatile
    private var prefs: SharedPreferences? = null

    /** بيتنادى مرة واحدة من Application.onCreate. */
    fun install(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    fun get(): String = prefs?.getString(KEY, "").orEmpty()

    fun has(): Boolean = get().isNotBlank()

    fun save(key: String) {
        prefs?.edit()?.putString(KEY, key.trim())?.apply()
    }

    fun clear() {
        prefs?.edit()?.remove(KEY)?.apply()
    }
}
