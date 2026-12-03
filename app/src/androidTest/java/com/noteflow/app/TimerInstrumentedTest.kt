package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** التايمر: فتح، بدء، إيقاف مؤقت، استئناف، وإيقاف — والحالة المعروضة في كل خطوة. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TimerInstrumentedTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun hasText(text: String) =
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun openTimer() {
        compose.onAllNodesWithContentDescription("القائمة")[0].performClick()
        awaitTrue(10_000) {
            compose.onAllNodesWithTag("drawer_التايمر").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("drawer_التايمر").performClick()
        awaitTrue(20_000) { hasText("ابدأ التركيز") }
    }

    @Test
    fun timerScreenOpensWithIdleState() {
        hilt.inject()
        openTimer()
    }

    @Test
    fun startThenPauseThenStopKeepsStateVisible() {
        hilt.inject()
        openTimer()

        compose.onNodeWithText("ابدأ التركيز").performClick()
        awaitTrue(10_000) { hasText("إيقاف مؤقت") }

        compose.onNodeWithText("إيقاف مؤقت").performClick()
        awaitTrue(10_000) { hasText("استئناف") }

        compose.onNodeWithText("استئناف").performClick()
        awaitTrue(10_000) { hasText("إيقاف مؤقت") }

        compose.onNodeWithText("إيقاف").performClick()
        awaitTrue(15_000) { hasText("ابدأ التركيز") || hasText("ابدأ الاستراحة") }
    }
}
