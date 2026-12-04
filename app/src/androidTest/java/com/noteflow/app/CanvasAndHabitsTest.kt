package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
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
        // الضغط باللمس ماوصلش للكارت في الجولة اللي فاتت (الرئيسية فضلت ظاهرة)، فبنستخدم OnClick بتاع الكارت نفسه
        // ونعيده بس لو الرئيسية لسه ظاهرة.
        compose.awaitOrDump("canvas-open", 25_000) {
            if (compose.tagExists("home_menu")) {
                runCatching {
                    compose.onAllNodesWithText("اللوحة")[0].performSemanticsAction(SemanticsActions.OnClick)
                }
            }
            compose.descExists("ربط كارتين") ||
                compose.onAllNodesWithText("الخريطة فاضية").fetchSemanticsNodes().isNotEmpty()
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
