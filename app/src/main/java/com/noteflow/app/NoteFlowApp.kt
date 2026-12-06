package com.noteflow.app

import android.app.Application
import com.noteflow.app.core.crash.CrashReporter
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NoteFlowApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // بيكتب الملف الدائم ويسيب النظام يكمل بعده.
        CrashReporter.install(this)
        // مفتاح المساعد الذكي (لو المستخدم حطه من الإعدادات).
        com.noteflow.app.features.ai.data.AiKeyHolder.install(this)
        // إعدادات الكتابة (حجم الخط) اللي المستخدم بيغيّرها من الإعدادات.
        com.noteflow.app.core.settings.AppSettings.install(this)
    }
}
