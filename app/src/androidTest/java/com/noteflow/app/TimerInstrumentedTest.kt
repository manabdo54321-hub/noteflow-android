package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * التايمر: بيتفتح على طول براوت "timer".
 * الحالة بتتقري من testTag بتاع زر الإيقاف (timer_stop) اللي بيظهر بس وإحنا شغالين.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TimerInstrumentedTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("timer")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun timerScreenOpensWithIdleState() {
        hilt.inject()
        awaitTrue(25_000) { compose.tagExists("timer_toggle") }
    }

    @Test
    fun startThenPauseThenStopKeepsStateVisible() {
        hilt.inject()
        awaitTrue(25_000) { compose.tagExists("timer_toggle") }

        compose.clickTag("timer_toggle")
        awaitTrue(10_000) { compose.tagExists("timer_stop") }

        compose.clickTag("timer_toggle")
        awaitTrue(10_000) { !compose.tagExists("timer_stop") }

        compose.clickTag("timer_toggle")
        awaitTrue(10_000) { compose.tagExists("timer_stop") }

        // زرار الإيقاف بيفتح تأكيد؛ الجلسة مبتتوقفش غير بعد الضغط على "إيقاف" في الديالوج.
        compose.clickTag("timer_stop")
        awaitTrue(10_000) { compose.tagExists("timer_confirm_ok") }
        compose.clickTag("timer_confirm_ok")
        awaitTrue(15_000) { !compose.tagExists("timer_stop") }
        awaitTrue(10_000) { compose.tagExists("timer_toggle") }
    }
}
