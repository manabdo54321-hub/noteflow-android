package com.noteflow.app

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import dagger.hilt.android.testing.HiltTestApplication

/**
 * رَنر الاختبارات: بيشغّل HiltTestApplication بدل التطبيق الحقيقي،
 * عشان الاختبارات تقدر تعمل inject للـ ViewModels والريبو في Test Lab.
 */
class HiltTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(cl, HiltTestApplication::class.java.name, context)
}
