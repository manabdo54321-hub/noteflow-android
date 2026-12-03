package com.noteflow.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.*
import com.noteflow.app.core.navigation.AppNavigation
import com.noteflow.app.ui.screens.CrashLogScreen
import dagger.hilt.android.AndroidEntryPoint
import java.io.File

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    companion object {
        /** اسم الـextra اللي بيحدد شاشة البداية (بيستخدم في اختبارات الـinstrumentation). */
        const val EXTRA_START_ROUTE = "noteflow.start"

        /** بيتحدد من StartRouteRule في الاختبارات قبل ما الـActivity تتفتح. */
        @Volatile
        var startRouteOverride: String? = null
    }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        CrashHandler.install(applicationContext)
        askForNotificationPermission()
        setContent {
            val hasCrash = remember { File(cacheDir, "crash_log.txt").exists() }
            if (hasCrash) {
                CrashLogScreen()
            } else {
                // الاختبارات بتفتح الشاشة المستهدفة على طول من غير ما تعدّي على الدرج.
                // الاستخدام العادي: مفيش extra، فبيبدأ من "home" زي الأول.
                val startRoute = intent?.getStringExtra(EXTRA_START_ROUTE)
                    ?: startRouteOverride
                    ?: "home"
                AppNavigation(isFirstTime = false, onOnboardingFinished = {}, startRoute = startRoute)
            }
        }
    }

    private fun askForNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
