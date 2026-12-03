package com.noteflow.app.core.timer

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.noteflow.app.MainActivity
import com.noteflow.app.R

/**
 * خدمة أمامية بتخلي جلسة التركيز مكملة حتى لو المستخدم قفل الشاشة أو ساب
 * التطبيق. الإشعار بيعرض العد التنازلي بنفسه (chronometer)، ولما الوقت يخلص
 * بتطلع إشعار إنهاء بصوت.
 *
 * الإنتهاء محجوز بطريقتين: Handler (سريع وهو شغال) و AlarmManager دقيق
 * (بيصحّي الجهاز حتى في Doze). الحالة محفوظة في [TimerStateStore]، والخدمة
 * بترجع START_REDELIVER_INTENT عشان لو النظام قتلها ترجع بنفس الوقت.
 */
class TimerService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var endAt = 0L
    private var isForeground = false
    private var finished = false
    private val finishRunnable = Runnable { finishSession() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                endAt = intent.getLongExtra(EXTRA_END_AT, System.currentTimeMillis())
                val total = intent.getLongExtra(EXTRA_TOTAL, 0L)
                val isWork = intent.getBooleanExtra(EXTRA_WORK, true)
                finished = false
                TimerStateStore.save(this, endAt, total, isWork)
                startForegroundCompat(buildRunningNotification(endAt))
                scheduleFinish(endAt)
            }
            ACTION_FINISH -> {
                ensureForeground()
                finishSession()
            }
            else -> stopTimer()
        }
        return START_REDELIVER_INTENT
    }

    override fun onDestroy() {
        handler.removeCallbacks(finishRunnable)
        cancelAlarm()
        // الإيقاف المتعمد (pause / reset) بيمسح الحالة، لكن قتل النظام للعملية
        // مش بينادي onDestroy، فالجلسة بتفضل محفوظة وبتترجع لما التطبيق يفتح.
        TimerStateStore.clear(this)
        super.onDestroy()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        isForeground = true
    }

    private fun ensureForeground() {
        if (!isForeground) startForegroundCompat(buildRunningNotification(endAt))
    }

    private fun buildRunningNotification(endAtMillis: Long): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TimerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_splash)
            .setContentTitle("جلسة تركيز شغالة")
            .setContentText("التايمر شغال في الخلفية")
            .setWhen(endAtMillis)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openApp)
            .addAction(0, "إيقاف", stopIntent)
            .build()
    }

    private fun scheduleFinish(endAtMillis: Long) {
        handler.removeCallbacks(finishRunnable)
        val delay = (endAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        handler.postDelayed(finishRunnable, delay)
        // الـ Handler بيتأجل في Doze، فالمنبه الدقيق هو اللي بيضمن الإشعار في وقته
        try {
            val manager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pending = finishPendingIntent()
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
            if (canExact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMillis, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMillis, pending)
            }
        } catch (e: Exception) {
            // من غير منبه، الـ Handler لسه شغال وهو حي
        }
    }

    private fun finishPendingIntent(): PendingIntent {
        val intent = Intent(this, TimerService::class.java).apply { action = ACTION_FINISH }
        return PendingIntent.getForegroundService(
            this,
            REQUEST_FINISH,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun cancelAlarm() {
        try {
            val manager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            manager.cancel(finishPendingIntent())
        } catch (e: Exception) {
        }
    }

    private fun finishSession() {
        if (finished) return
        finished = true
        handler.removeCallbacks(finishRunnable)
        cancelAlarm()
        TimerStateStore.clear(this)
        notifyFinished()
        stopTimer()
    }

    private fun notifyFinished() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val done = NotificationCompat.Builder(this, CHANNEL_DONE_ID)
            .setSmallIcon(R.drawable.ic_splash)
            .setContentTitle("خلصت الجلسة")
            .setContentText("افتح NoteFlow واختار اللي بعده")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(openApp)
            .build()
        try {
            manager.notify(COMPLETION_ID, done)
        } catch (e: Exception) {
        }
    }

    private fun stopTimer() {
        handler.removeCallbacks(finishRunnable)
        cancelAlarm()
        TimerStateStore.clear(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        isForeground = false
        stopSelf()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تايمر التركيز",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "عد تنازلي لجلسة التركيز"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(CHANNEL_DONE_ID) == null) {
                val done = NotificationChannel(
                    CHANNEL_DONE_ID,
                    "انتهاء جلسة التركيز",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تنبيه بصوت لما وقت الجلسة يخلص"
                    enableVibration(true)
                }
                manager.createNotificationChannel(done)
            }
        }
    }

    companion object {
        const val ACTION_START = "com.noteflow.app.action.TIMER_START"
        const val ACTION_STOP = "com.noteflow.app.action.TIMER_STOP"
        const val ACTION_FINISH = "com.noteflow.app.action.TIMER_FINISH"
        private const val EXTRA_END_AT = "end_at"
        private const val EXTRA_TOTAL = "total_ms"
        private const val EXTRA_WORK = "is_work"
        private const val CHANNEL_ID = "noteflow_timer"
        private const val CHANNEL_DONE_ID = "noteflow_timer_done"
        private const val NOTIFICATION_ID = 4101
        private const val COMPLETION_ID = 4102
        private const val REQUEST_FINISH = 2

        fun start(context: Context, endAtMillis: Long, totalMs: Long, isWork: Boolean) {
            val intent = Intent(context, TimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_END_AT, endAtMillis)
                putExtra(EXTRA_TOTAL, totalMs)
                putExtra(EXTRA_WORK, isWork)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                // لو النظام رفض تشغيل الخدمة، التايمر بيكمل جوه التطبيق زي الأول
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, TimerService::class.java))
            } catch (e: Exception) {
            }
        }
    }
}
