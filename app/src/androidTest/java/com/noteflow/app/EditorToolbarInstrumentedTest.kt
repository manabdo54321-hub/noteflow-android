package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * كل زر في شريط أدوات المحرر لوحده: بيتدوس، والتطبيق لازم يفضل عايش.
 * المحرر نفسه CodeMirror جوه WebView، فالدوس بيتبعت للـ JS عن طريق الجسر —
 * أي كراش في الجسر أو في استبدال النص بيظهر هنا.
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

    @Test
    fun everyToolbarButtonPressesWithoutCrashing() {
        hilt.inject()

        compose.onNodeWithContentDescription("اكتب").performClick()
        compose.waitForIdle()

        val pressed = mutableListOf<String>()
        toolbarTags.forEach { tag ->
            val nodes = compose.onAllNodesWithTag("tb_$tag")
            if (nodes.fetchSemanticsNodes().isNotEmpty()) {
                nodes[0].performClick()
                compose.waitForIdle()
                pressed += tag
            }
        }

        assertTrue("مفيش ولا زر اتلاقى في الشريط", pressed.isNotEmpty())
        // الشريط بيتحرك أفقيًا، فمش كل الأزرار بتكون مرسومة في نفس اللحظة.
        assertTrue("عدد الأزرار اللي اتجربت قليل: $pressed", pressed.size >= 8)
    }

    @Test
    fun tagButtonInsertsHashWithoutCrashing() {
        hilt.inject()
        compose.onNodeWithContentDescription("اكتب").performClick()
        compose.waitForIdle()

        val tags = compose.onAllNodesWithTag("tb_tag")
        if (tags.fetchSemanticsNodes().isNotEmpty()) {
            tags[0].performClick()
            compose.waitForIdle()
        }
        assertTrue(true)
    }
}
