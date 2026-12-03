package com.noteflow.app.core.crash

import android.content.Context
import android.content.Intent
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * مسكة الكراش.
 *
 * أي استثناء مش متوقع بيتكتب في ملف دائم (مش الكاش)، وبعدين بنسيب النظام
 * يكمل شغله زي ما كان. الملف بيتقري في التشغيل اللي بعده ويطلع للمستخدم
 * زرار يبعته بواتساب، فبدل «التطبيق وقع ومعرفش ليه» يبقى عندنا stack trace كامل.
 */
object CrashReporter {

    private const val DIR = "crash_reports"
    private const val FILE = "last_crash.txt"

    fun reportFile(context: Context): File = File(File(context.filesDir, DIR), FILE)

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { write(context, thread, throwable) }
            // بنسيب الهاندلر القديم (النظام) يكمل، عشان السلوك المعتاد ميتغيرش.
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun write(context: Context, thread: Thread, throwable: Throwable) {
        val file = reportFile(context)
        file.parentFile?.mkdirs()
        val header = buildString {
            appendLine("NoteFlow crash report")
            appendLine("time: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
            appendLine("thread: " + thread.name)
            appendLine("device: " + Build.MANUFACTURER + " " + Build.MODEL + " / Android " + Build.VERSION.SDK_INT)
            appendLine("app: " + appVersion(context))
            appendLine("---")
        }
        file.writeText(header + throwable.stackTraceToString())
    }

    private fun appVersion(context: Context): String = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        // longVersionCode اتضاف في API 28، فبنستخدمه بس لما يكون متاح (lint: NewApi).
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        info.versionName + " (" + code + ")"
    }.getOrDefault("?")

    fun read(context: Context): String? {
        val file = reportFile(context)
        if (!file.exists()) return null
        return runCatching { file.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun clear(context: Context) {
        runCatching { reportFile(context).delete() }
    }

    /** Intent جاهز للمشاركة (واتساب أو أي تطبيق تاني). */
    fun shareIntent(context: Context, text: String): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "تقرير كراش NoteFlow")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return Intent.createChooser(send, "ابعت تقرير الكراش")
    }
}
