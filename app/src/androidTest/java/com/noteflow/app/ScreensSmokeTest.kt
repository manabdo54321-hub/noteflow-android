package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * الشاشات الرئيسية بتفتح من القائمة الجانبية.
 * عناصر القائمة ليها testTag ثابت (drawer_<الاسم>) عشان ما نعتمدش على مطابقة النص.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ScreensSmokeTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun drawerOpen() =
        compose.onAllNodesWithTag("drawer_الملاحظات").fetchSemanticsNodes().isNotEmpty()

    private fun openLeftDrawer() {
        compose.onAllNodesWithContentDescription("القائمة")[0].performClick()
        if (runCatching { awaitTrue(8_000) { drawerOpen() } }.isFailure) {
            // لو الزرار ما فتحش، بنسحب من الحافة (الرئيسية بتدعم السحب).
            runCatching {
                compose.onRoot().performTouchInput { swipeRight(startX = 5f, endX = 800f) }
            }
            awaitTrue(8_000) { drawerOpen() }
        }
    }

    private fun openFromDrawer(label: String) {
        openLeftDrawer()
        compose.onNodeWithTag("drawer_$label").performClick()
    }

    @Test
    fun notesScreenOpens() {
        hilt.inject()
        openFromDrawer("الملاحظات")
        awaitTrue(20_000) {
            compose.onAllNodesWithText("ابحث في الملاحظات...").fetchSemanticsNodes().isNotEmpty()
        }
        // زر «ملاحظة جديدة» بيفتح شاشة التحرير.
        compose.onNodeWithContentDescription("ملاحظة جديدة").performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText("قوالب").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun statsScreenOpens() {
        hilt.inject()
        openFromDrawer("الإحصائيات")
        // عنوان شاشة الإحصائيات الحقيقي.
        awaitTrue(20_000) {
            compose.onAllNodesWithText("الأداء والإنتاجية").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun tasksScreenOpensFromDrawer() {
        hilt.inject()
        openFromDrawer("المهام")
        awaitTrue(20_000) {
            compose.onAllNodesWithText("المهام").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
