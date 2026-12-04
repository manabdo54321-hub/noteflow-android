package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * الأرشيف: أرشفة ملاحظة من ⋮ (المحرر بيتفتح براوت "editor")،
 * وبعدها شاشة الأرشيف بتتفتح من الدرج وبنسترجع الملاحظة.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ArchiveInstrumentedTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("editor")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun archivedNoteAppearsInArchiveAndCanBeRestored() {
        hilt.inject()
        awaitTrue(30_000) { compose.tagExists("tb_bold") }

        // لازم يبقى فيه محتوى عشان الملاحظة تتحفظ وتتأرشف (الملاحظة الفاضية مبتتسجلش).
        // محرر النص نفسه WebView، فبنكتب في حقل العنوان (Compose) واللي placeholder بتاعه "العنوان".
        awaitTrue(15_000) { compose.onAllNodesWithText("العنوان").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText("العنوان")[0].performTextInput("ملاحظة للأرشيف")
        compose.waitForIdle()

        compose.clickDesc("خيارات الملاحظة")
        awaitTrue(15_000) {
            compose.onAllNodesWithText("أرشفة الملاحظة").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("أرشفة الملاحظة")[0].performClick()
        awaitTrue(20_000) { compose.tagExists("home_menu") }

        // شاشة الأرشيف من الدرج.
        assertTrue("الدرج مش اتفتح", compose.openDrawer("drawer_الأرشيف"))
        compose.clickTag("drawer_الأرشيف")
        awaitTrue(20_000) { compose.tagExists("archive_screen") }

        awaitTrue(20_000) {
            compose.onAllNodesWithText("استرجاع").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("استرجاع")[0].performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText("مفيش ملاحظات مؤرشفة").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
