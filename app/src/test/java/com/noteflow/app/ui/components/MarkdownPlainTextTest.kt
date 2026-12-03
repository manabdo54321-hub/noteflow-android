package com.noteflow.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownPlainTextTest {

    @Test
    fun headingsLoseHashes() {
        assertEquals("عنوان", MarkdownPlainText.toPlainText("## عنوان"))
    }

    @Test
    fun inlineMarkersAreRemoved() {
        val out = MarkdownPlainText.toPlainText("**عريض** و*مائل* و~~مشطوب~~ و==هايلايت== و`كود`")
        assertEquals("عريض ومائل ومشطوب وهايلايت وكود", out)
    }

    @Test
    fun tasksBecomeCheckboxes() {
        assertEquals("☐ مهمة ☑ خلصت", MarkdownPlainText.toPlainText("- [ ] مهمة\n- [x] خلصت"))
    }

    @Test
    fun wikiLinksShowTheirText() {
        assertEquals("ملاحظة تانية", MarkdownPlainText.toPlainText("[[ملاحظة تانية]]"))
        assertEquals("العرض", MarkdownPlainText.toPlainText("[[id-1|العرض]]"))
    }

    @Test
    fun markdownLinksShowOnlyLabel() {
        assertEquals("جوجل", MarkdownPlainText.toPlainText("[جوجل](https://google.com)"))
    }

    @Test
    fun calloutsKeepTheirTitle() {
        assertEquals("تحذير مهم", MarkdownPlainText.toPlainText("> [!warning] تحذير مهم"))
    }

    @Test
    fun codeFencesAndRulesAreDropped() {
        val out = MarkdownPlainText.toPlainText("```kotlin\nval x = 1\n```\n---\nنص")
        assertEquals("val x = 1 نص", out)
    }

    @Test
    fun newlinesCollapseToSingleSpaces() {
        assertEquals("سطر اول سطر تاني", MarkdownPlainText.toPlainText("سطر اول\n\n\nسطر تاني"))
    }

    @Test
    fun previewShortensLongTextAtWordBoundary() {
        val long = (1..60).joinToString(" ") { "كلمة$it" }
        val out = MarkdownPlainText.preview(long, 40)
        assertTrue("لازم ينتهي بثلاث نقط", out.endsWith("…"))
        assertTrue("الطول لازم يكون قريب من الحد", out.length <= 41)
        assertFalse("مش المفروض يقطع كلمة في نصها", out.contains("كلمة2…"))
    }

    @Test
    fun previewKeepsShortTextAsIs() {
        assertEquals("ملاحظة قصيرة", MarkdownPlainText.preview("**ملاحظة** قصيرة"))
    }

    @Test
    fun blankInputGivesBlankOutput() {
        assertEquals("", MarkdownPlainText.preview("   \n  "))
    }
}
