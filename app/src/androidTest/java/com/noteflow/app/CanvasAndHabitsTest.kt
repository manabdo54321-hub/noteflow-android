package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** اللوحة والعادات: بيتفتحوا من كروت الصفحة الرئيسية وبيعرضوا حالتهم الأساسية. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class CanvasAndHabitsTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun canvasOpensFromHomeCard() {
        hilt.inject()
        awaitTrue(25_000) { compose.onAllNodesWithText("اللوحة").fetchSemanticsNodes().isNotEmpty() }
        // الكارت ممكن يبقى تحت حدود الشاشة في قايمة الرئيسية، فلازم نسكرول له قبل الضغط.
        compose.onAllNodesWithText("اللوحة")[0].performScrollTo().performClick()
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("الخريطة فاضية").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("ضيف ملاحظتين واربطهم، وهتترسم لوحدها").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun habitsOpensFromHomeCard() {
        hilt.inject()
        compose.onNodeWithText("العادات").performClick()
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("مفيش عادات لسه").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("العادات").fetchSemanticsNodes().size >= 2
        }
    }
}
