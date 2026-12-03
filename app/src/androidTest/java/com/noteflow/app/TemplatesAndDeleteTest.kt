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

/**
 * شاشة تحرير الملاحظة: شيت القوالب بيتفتح وبيحط القالب، والحذف بيسأل الأول وبعدين بيرجّع للقائمة.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TemplatesAndDeleteTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openNewNote() {
        hilt.inject()
        compose.onNodeWithContentDescription("القائمة").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("الملاحظات").performClick()
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("ابحث في الملاحظات...").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("ملاحظة جديدة").performClick()
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("قوالب").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun templateSheetInsertsTemplate() {
        openNewNote()

        compose.onAllNodesWithText("قوالب")[0].performClick()
        compose.waitForIdle()

        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("اجتماع").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("اجتماع")[0].performClick()
        compose.waitForIdle()

        // الشيت بيتقفل بعد ما القالب يتضاف.
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("اختار قالب وهيتضاف آخر الملاحظة").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun deleteAsksThenReturnsToTheList() {
        openNewNote()

        compose.onNodeWithContentDescription("حذف الملاحظة").performClick()
        compose.waitForIdle()

        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("متأكد إنك عايز تحذف", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("حذف").performClick()
        compose.waitForIdle()

        // رجعنا لقائمة الملاحظات.
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("ابحث في الملاحظات...").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
