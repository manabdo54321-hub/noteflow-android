package com.noteflow.app.features.ai.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * مفتاح المساعد الذكي اللي المستخدم بيحطه من الإعدادات.
 *
 * بيتخزن مشفّر في EncryptedSharedPreferences (AES256-GCM، والمفتاح جوه Android Keystore).
 * لو التشفير مش متاح على الجهاز لأي سبب، بيرجع لتخزين عادي بدل ما التطبيق يقع.
 * أي مفتاح قديم متخزن نص صريح بيتنقل تلقائيًا للتخزين المشفّر وبعدين يتمسح.
 */
object AiKeyHolder {

    private const val PREFS = "noteflow_ai"
    private const val PREFS_SECURE = "noteflow_ai_secure"
    private const val KEY = "groq_key"

    @Volatile
    private var prefs: SharedPreferences? = null

    @Volatile
    private var encrypted: Boolean = false

    /** بيتنادى مرة واحدة من Application.onCreate. */
    fun install(context: Context) {
        val ctx = context.applicationContext
        val plain = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val secure = try {
            openEncrypted(ctx)
        } catch (t: Throwable) {
            null
        }
        if (secure != null) {
            prefs = secure
            encrypted = true
            migrateFromPlain(plain, secure)
        } else {
            prefs = plain
            encrypted = false
        }
    }

    private fun openEncrypted(ctx: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(ctx)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            ctx,
            PREFS_SECURE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private fun migrateFromPlain(plain: SharedPreferences, secure: SharedPreferences) {
        val legacy = try {
            plain.getString(KEY, "").orEmpty()
        } catch (t: Throwable) {
            ""
        }
        if (legacy.isBlank()) return
        val current = try {
            secure.getString(KEY, "").orEmpty()
        } catch (t: Throwable) {
            ""
        }
        if (current.isBlank()) secure.edit().putString(KEY, legacy.trim()).apply()
        plain.edit().remove(KEY).apply()
    }

    /** هل التخزين الحالي مشفّر فعلًا (بيتعرض في الإعدادات). */
    fun isEncrypted(): Boolean = encrypted

    fun get(): String {
        val p = prefs ?: return ""
        return try {
            p.getString(KEY, "").orEmpty()
        } catch (t: Throwable) {
            ""
        }
    }

    fun has(): Boolean = get().isNotBlank()

    fun save(key: String) {
        prefs?.edit()?.putString(KEY, key.trim())?.apply()
    }

    fun clear() {
        prefs?.edit()?.remove(KEY)?.apply()
    }
}
