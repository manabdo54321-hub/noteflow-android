package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.noteflow.app.features.notes.domain.DailyNoteDates
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** ملاحظة اليوم: كارت الرئيسية بيفتح ملاحظة النهاردة بعنوان اليوم. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class DailyNoteInstrumentedTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun dailyNoteCardOpensTodayNote() {
        hilt.inject()
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText("ملاحظة النهاردة").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("ملاحظة النهاردة").performClick()
        compose.waitForIdle()

        val label = DailyNoteDates.labelOf(DailyNoteDates.todayKey())
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText(label, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
