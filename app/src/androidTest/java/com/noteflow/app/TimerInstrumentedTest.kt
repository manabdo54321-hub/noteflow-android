package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** التايمر: فتح، بدء، إيقاف مؤقت، وإيقاف — والحالة المعروضة في كل خطوة. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TimerInstrumentedTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openTimer() {
        compose.onNodeWithContentDescription("القائمة").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("التايمر").performClick()
        compose.waitForIdle()
    }

    @Test
    fun timerScreenOpensWithIdleState() {
        hilt.inject()
        openTimer()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("ابدأ التركيز").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun startThenPauseThenStopKeepsStateVisible() {
        hilt.inject()
        openTimer()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("ابدأ التركيز").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("ابدأ التركيز").performClick()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("إيقاف مؤقت").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("إيقاف مؤقت").performClick()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("استئناف").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("استئناف").performClick()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("إيقاف مؤقت").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("إيقاف").performClick()
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("ابدأ التركيز").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("ابدأ الاستراحة").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
