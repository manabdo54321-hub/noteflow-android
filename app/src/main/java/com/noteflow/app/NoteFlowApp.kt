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
    }
}
