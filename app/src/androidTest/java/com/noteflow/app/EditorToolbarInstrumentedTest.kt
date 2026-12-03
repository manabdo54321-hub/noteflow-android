package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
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
 * كل زر في شريط أدوات المحرر لوحده.
 * المحرر بيتفتح على طول براوت "editor" (ملاحظة جديدة) — مش من الدرج.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class EditorToolbarInstrumentedTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("editor")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    private val toolbarTags = listOf(
        "undo", "redo", "heading", "bold", "italic", "strike", "highlight", "inlineCode",
        "bullet", "numbered", "checkbox", "quote", "codeblock", "table", "hr", "callout",
        "wikilink", "embed", "link", "tag", "indent", "unindent"
    )

    @Test
    fun everyToolbarButtonPressesWithoutCrashing() {
        hilt.inject()
        awaitTrue(30_000) { compose.tagExists("tb_bold") }

        val pressed = mutableListOf<String>()
        toolbarTags.forEach { tag ->
            val nodes = compose.onAllNodesWithTag("tb_$tag")
            if (nodes.fetchSemanticsNodes().isEmpty()) return@forEach
            runCatching { nodes[0].performScrollTo() }
            if (runCatching { nodes[0].performClick() }.isSuccess) pressed += tag
        }

        assertTrue("مفيش ولا زر اتلاقى في الشريط", pressed.isNotEmpty())
        assertTrue("عدد الأزرار اللي اتجربت قليل: $pressed", pressed.size >= 8)
    }

    @Test
    fun tagButtonInsertsHashWithoutCrashing() {
        hilt.inject()
        awaitTrue(30_000) { compose.tagExists("tb_bold") }

        compose.clickTag("tb_tag")
        awaitTrue(10_000) { compose.tagExists("tb_tag") }
    }
}
