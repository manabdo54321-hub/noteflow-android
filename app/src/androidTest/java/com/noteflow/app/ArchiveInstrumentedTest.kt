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

/** الأرشفة من قائمة ⋮، وظهور الملاحظة في شاشة الأرشيف، والاسترجاع. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ArchiveInstrumentedTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openLeftDrawer() {
        compose.onAllNodesWithContentDescription("القائمة")[0].performClick()
        awaitTrue(10_000) {
            compose.onAllNodesWithTag("drawer_الأرشيف").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun archivedNoteAppearsInArchiveAndCanBeRestored() {
        hilt.inject()
        openLeftDrawer()
        compose.onNodeWithTag("drawer_الملاحظات").performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText("ابحث في الملاحظات...").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("ملاحظة جديدة").performClick()
        awaitTrue(25_000) {
            compose.onAllNodesWithText("قوالب").fetchSemanticsNodes().isNotEmpty()
        }

        // أرشفة من ⋮
        compose.onNodeWithContentDescription("خيارات الملاحظة").performClick()
        awaitTrue(15_000) {
            compose.onAllNodesWithText("أرشفة الملاحظة").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("أرشفة الملاحظة").performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText("ابحث في الملاحظات...").fetchSemanticsNodes().isNotEmpty()
        }

        // شاشة الأرشيف فيها الملاحظة، والاسترجاع بيرجّعها.
        openLeftDrawer()
        compose.onNodeWithTag("drawer_الأرشيف").performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithTag("archive_screen").fetchSemanticsNodes().isNotEmpty()
        }
        awaitTrue(20_000) {
            compose.onAllNodesWithText("استرجاع").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("استرجاع")[0].performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText("مفيش ملاحظات مؤرشفة").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
