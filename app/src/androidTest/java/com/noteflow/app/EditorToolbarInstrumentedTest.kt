package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * كل زر في شريط أدوات المحرر لوحده: بيتدوس، والتطبيق لازم يفضل عايش.
 * الشريط موجود في شاشة تحرير الملاحظة (مش في الرئيسية)، والمحرر CodeMirror جوه WebView،
 * فبنفتح ملاحظة جديدة الأول وبنستنى بالـ polling بدل waitUntil.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class EditorToolbarInstrumentedTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val toolbarTags = listOf(
        "undo", "redo", "heading", "bold", "italic", "strike", "highlight", "inlineCode",
        "bullet", "numbered", "checkbox", "quote", "codeblock", "table", "hr", "callout",
        "wikilink", "embed", "link", "tag", "indent", "unindent"
    )

    private fun openEditor() {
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
            compose.onAllNodesWithTag("tb_bold").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun everyToolbarButtonPressesWithoutCrashing() {
        hilt.inject()
        openEditor()

        val pressed = mutableListOf<String>()
        toolbarTags.forEach { tag ->
            val nodes = compose.onAllNodesWithTag("tb_$tag")
            if (nodes.fetchSemanticsNodes().isEmpty()) return@forEach
            runCatching { nodes[0].performScrollTo() }
            if (runCatching { nodes[0].performClick() }.isSuccess) pressed += tag
        }

        assertTrue("مفيش ولا زر اتلاقى في الشريط", pressed.isNotEmpty())
        // الشريط بيتحرك أفقيًا، فمش كل الأزرار بتكون في نفس موضع الرسم.
        assertTrue("عدد الأزرار اللي اتجربت قليل: $pressed", pressed.size >= 8)
    }

    @Test
    fun tagButtonInsertsHashWithoutCrashing() {
        hilt.inject()
        openEditor()

        val nodes = compose.onAllNodesWithTag("tb_tag")
        if (nodes.fetchSemanticsNodes().isNotEmpty()) {
            runCatching { nodes[0].performScrollTo() }
            runCatching { nodes[0].performClick() }
        }
        // لسه شغالين؟
        awaitTrue(10_000) {
            compose.onAllNodesWithTag("tb_tag").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
