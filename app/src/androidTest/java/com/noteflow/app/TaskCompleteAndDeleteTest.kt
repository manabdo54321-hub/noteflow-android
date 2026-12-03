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

/** المهام: إكمال مهمة (بتنتقل لتاب المكتملة) وبعدها حذفها بتأكيد. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TaskCompleteAndDeleteTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun taskCanBeCompletedThenDeleted() {
        hilt.inject()
        compose.onNodeWithContentDescription("المهام").performClick()
        compose.waitForIdle()

        val title = "مهمة ${System.currentTimeMillis() % 100000}"
        compose.onNodeWithContentDescription("إضافة مهمة").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("اسم المهمة").performTextInput(title)
        compose.onNodeWithText("حفظ").performClick()
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithContentDescription("إكمال المهمة: $title").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("المكتملة").performClick()
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithContentDescription("حذف المهمة: $title").performClick()
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("متأكد إنك عايز تحذف", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("حذف").performClick()
        compose.waitForIdle()

        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty()
        }
    }
}
