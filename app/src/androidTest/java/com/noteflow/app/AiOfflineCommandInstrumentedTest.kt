package com.noteflow.app

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * من غير مفتاح AI: أمر «أضف مهمة …» بيتنفّذ محليًا بدل ما يظهر خطأ 401 أحمر.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AiOfflineCommandInstrumentedTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun addTaskCommandRunsOfflineWithoutKey() {
        hilt.inject()
        compose.onNodeWithContentDescription("المساعد").performClick()
        awaitTrue(25_000) {
            compose.onAllNodesWithText("مساعد NoteFlow").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNode(hasSetTextAction()).performTextInput("أضف مهمة من الاختبار")
        compose.onNodeWithContentDescription("إرسال").performClick()

        awaitTrue(25_000) {
            compose.onAllNodesWithText("نفّذت الأمر من غير AI", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
