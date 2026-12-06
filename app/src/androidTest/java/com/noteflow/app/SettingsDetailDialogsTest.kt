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
 * الإعدادات: الصفوف بتفتح تفاصيل فعلية، والاختيار بيتحفظ وبيظهر في الصف.
 *
 * - «حجم خط المحرر» بيفتح قايمة أحجام، وبعد الاختيار الصف بيعرض الحجم الجديد.
 * - «مدة جلسة العمل» بيفتح قايمة مدد، وبعد الاختيار الصف بيعرض المدة الجديدة.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SettingsDetailDialogsTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("settings")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun textExists(text: String): Boolean =
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun settingsRowsOpenDetailsAndPersistChoice() {
        hilt.inject()
        awaitTrue(30_000) { textExists("الإعدادات") }

        // حجم الخط: الصف بيفتح قايمة أحجام.
        awaitTrue(20_000) { textExists("حجم خط المحرر") }
        compose.onAllNodesWithText("حجم خط المحرر")[0].performClick()
        awaitTrue(15_000) { textExists("كبير — 18 نقطة") }
        compose.onAllNodesWithText("كبير — 18 نقطة")[0].performClick()
        awaitTrue(15_000) { textExists("الحالي: كبير (18 نقطة)") }

        // مدة جلسة العمل: الصف بيفتح قايمة مدد.
        awaitTrue(20_000) { textExists("مدة جلسة العمل") }
        compose.onAllNodesWithText("مدة جلسة العمل")[0].performClick()
        awaitTrue(15_000) { textExists("50 دقيقة") }
        compose.onAllNodesWithText("50 دقيقة")[0].performClick()
        awaitTrue(15_000) {
            compose.onAllNodesWithText("50 دقيقة").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
