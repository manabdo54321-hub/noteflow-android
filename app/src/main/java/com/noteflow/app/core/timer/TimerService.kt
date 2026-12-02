package com.noteflow.app.core.timer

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
 * خدمة أمامية بتخلي جلسة التركيز مكملة حتى لو المستخدم قفل الشاشة أو ساب التطبيق.
 * الإشعار بيعرض العد التنازلي بنفسه (chronometer)، ولما الوقت يخلص بتطلع
 * إشعار إنهاء. من غير الخدمة دي التايمر كان بيقف لو النظام قتل التطبيق.
 */
class TimerService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var endAt = 0L
    private val finishRunnable = Runnable { onTimerFinished() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTimer()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                endAt = intent.getLongExtra(EXTRA_END_AT, System.currentTimeMillis())
                startForegroundCompat(buildRunningNotification(endAt))
                handler.removeCallbacks(finishRunnable)
                val delay = (endAt - System.currentTimeMillis()).coerceAtLeast(0L)
                handler.postDelayed(finishRunnable, delay)
            }
            else -> stopTimer()
        }
        return START_NOT_STICKY
    }

    private fun startForegroundCompat(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildRunningNotification(endAtMillis: Long): android.app.Notification {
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

    private fun onTimerFinished() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val done = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_splash)
            .setContentTitle("خلصت الجلسة")
            .setContentText("افتح NoteFlow واختار اللي بعده")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openApp)
            .build()
        try {
            manager.notify(COMPLETION_ID, done)
        } catch (e: Exception) {
        }
        stopTimer()
    }

    private fun stopTimer() {
        handler.removeCallbacks(finishRunnable)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun createChannel() {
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
        }
    }

    companion object {
        const val ACTION_START = "com.noteflow.app.action.TIMER_START"
        const val ACTION_STOP = "com.noteflow.app.action.TIMER_STOP"
        private const val EXTRA_END_AT = "end_at"
        private const val CHANNEL_ID = "noteflow_timer"
        private const val NOTIFICATION_ID = 4101
        private const val COMPLETION_ID = 4102

        fun start(context: Context, endAtMillis: Long) {
            val intent = Intent(context, TimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_END_AT, endAtMillis)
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
