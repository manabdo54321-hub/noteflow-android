package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** شاشة المهام: فتحها، إضافة مهمة من الحوار، والتأكد إنها ظهرت في القائمة. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TasksInstrumentedTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun tasksScreenOpens() {
        hilt.inject()
        compose.onNodeWithContentDescription("المهام").performClick()
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("المهام").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun addedTaskAppearsInTheList() {
        hilt.inject()
        compose.onNodeWithContentDescription("المهام").performClick()
        compose.waitForIdle()

        val title = "مهمة اختبار ${System.currentTimeMillis() % 100000}"
        val addButtons = compose.onAllNodesWithText("إضافة مهمة")
        if (addButtons.fetchSemanticsNodes().isNotEmpty()) {
            addButtons[0].performClick()
            compose.waitForIdle()
        } else {
            compose.onNodeWithContentDescription("إضافة").performClick()
            compose.waitForIdle()
        }

        compose.onNodeWithText("اسم المهمة").performTextInput(title)
        compose.onNodeWithText("حفظ").performClick()
        compose.waitForIdle()

        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
