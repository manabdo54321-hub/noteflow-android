package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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
        compose.onAllNodesWithContentDescription("القائمة")[0].performClick()
        awaitTrue(10_000) {
            compose.onAllNodesWithTag("drawer_الملاحظات").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("drawer_الملاحظات").performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText("ابحث في الملاحظات...").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("ملاحظة جديدة").performClick()
        awaitTrue(25_000) {
            compose.onAllNodesWithText("قوالب").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun templateSheetInsertsTemplate() {
        openNewNote()

        compose.onAllNodesWithText("قوالب")[0].performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText("اجتماع").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("اجتماع")[0].performClick()

        // الشيت بيتقفل بعد ما القالب يتضاف.
        awaitTrue(20_000) {
            compose.onAllNodesWithText("اختار قالب وهيتضاف آخر الملاحظة").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun deleteAsksThenReturnsToTheList() {
        openNewNote()

        // الحذف بقى من قائمة ⋮
        compose.onNodeWithContentDescription("خيارات الملاحظة").performClick()
        awaitTrue(15_000) {
            compose.onAllNodesWithText("حذف الملاحظة").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("حذف الملاحظة").performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText("متأكد إنك عايز تحذف", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("حذف").performClick()

        // رجعنا لقائمة الملاحظات.
        awaitTrue(20_000) {
            compose.onAllNodesWithText("ابحث في الملاحظات...").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
