package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * شاشة تحرير الملاحظة (راوت "editor"): شيت القوالب بيحط القالب، والحذف من ⋮ بيسأل الأول
 * وبعدين بيرجّع لقائمة الملاحظات.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TemplatesAndDeleteTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("editor")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun templateSheetInsertsTemplate() {
        hilt.inject()
        awaitTrue(30_000) { compose.tagExists("tb_bold") }

        compose.onAllNodesWithText("قوالب")[0].performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText("اجتماع").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("اجتماع")[0].performClick()

        awaitTrue(20_000) {
            compose.onAllNodesWithText("اختار قالب وهيتضاف آخر الملاحظة").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun deleteAsksThenReturnsToTheList() {
        hilt.inject()
        awaitTrue(30_000) { compose.tagExists("tb_bold") }

        compose.clickDesc("خيارات الملاحظة")
        awaitTrue(15_000) {
            compose.onAllNodesWithText("حذف الملاحظة").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("حذف الملاحظة")[0].performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText("متأكد إنك عايز تحذف", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("حذف")[0].performClick()

        awaitTrue(20_000) { compose.tagExists("notes_screen") }
    }
}
