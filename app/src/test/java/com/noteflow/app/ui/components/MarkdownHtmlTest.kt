package com.noteflow.app.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MarkdownHtmlTest {

    @Test
    fun headingsBecomeHeadingTags() {
        assertTrue(MarkdownHtml.toHtml("## عنوان").contains("<h2>عنوان</h2>"))
    }

    @Test
    fun inlineStylesBecomeTags() {
        val html = MarkdownHtml.toHtml("**عريض** و*مائل* و~~مشطوب~~ و==هايلايت== و`كود`")
        assertTrue(html.contains("<strong>عريض</strong>"))
        assertTrue(html.contains("<em>مائل</em>"))
        assertTrue(html.contains("<del>مشطوب</del>"))
        assertTrue(html.contains("<mark>هايلايت</mark>"))
        assertTrue(html.contains("<code>كود</code>"))
    }

    @Test
    fun tasksBecomeCheckboxItems() {
        val html = MarkdownHtml.toHtml("- [ ] مهمة\n- [x] خلصت")
        assertTrue(html.contains("""class="task""""))
        assertTrue(html.contains("""class="task done""""))
    }

    @Test
    fun calloutsGetTheirTypeAndTitle() {
        val html = MarkdownHtml.toHtml("> [!warning] تحذير\n> خلي بالك")
        assertTrue(html.contains("""class="callout warning""""))
        assertTrue(html.contains("""<span class="title">تحذير</span>"""))
        assertTrue(html.contains("خلي بالك"))
    }

    @Test
    fun wikiLinksAndTagsAreMarked() {
        val html = MarkdownHtml.toHtml("[[ملاحظة]] و#وسم")
        assertTrue(html.contains("""data-wiki="ملاحظة""""))
        assertTrue(html.contains("""data-tag="وسم""""))
    }

    @Test
    fun tablesRenderWithHeaderAndBody() {
        val html = MarkdownHtml.toHtml("| أ | ب |\n| --- | --- |\n| 1 | 2 |")
        assertTrue(html.contains("<th>أ</th>"))
        assertTrue(html.contains("<td>1</td>"))
    }

    @Test
    fun fencedCodeKeepsLanguageAndEscapes() {
        val html = MarkdownHtml.toHtml("```kotlin\nval x = 1 < 2\n```")
        assertTrue(html.contains("""class="language-kotlin""""))
        assertTrue(html.contains("1 &lt; 2"))
    }

    @Test
    fun rawHtmlIsEscaped() {
        val html = MarkdownHtml.toHtml("<script>alert(1)</script>")
        assertFalse(html.contains("<script>"))
        assertTrue(html.contains("&lt;script&gt;"))
    }

    @Test
    fun markdownLinksBecomeAnchors() {
        assertTrue(MarkdownHtml.toHtml("[جوجل](https://google.com)").contains("""<a href="https://google.com">جوجل</a>"""))
    }

    @Test
    fun sampleNoteIsWrittenForVisualCheck() {
        val md = """
            # عنوان رئيسي

            ## عنوان فرعي

            نص عادي فيه **عريض** و*مائل* و~~مشطوب~~ و==هايلايت== و`كود` و[[ملاحظة تانية]] و#وسم

            > [!warning] تحذير مهم
            > خلي بالك من الحاجة دي

            - [ ] مهمة لسه
            - [x] مهمة خلصت
            - نقطة عادية

            | عمود | تاني |
            | --- | --- |
            | قيمة | 2 |

            ```kotlin
            val x = 1
            ```
        """.trimIndent()
        val html = MarkdownHtml.toHtml(md)
        val template = File("src/main/assets/markdown/markdown.html").readText()
        File("/tmp/md_sample.html").writeText(template.replace("<div id=\"root\"></div>", "<div id=\"root\">$html</div>"))
        assertTrue(html.contains("<table>"))
    }
                                 
    // ---- تنسيق مسموح (حجم الخط والمحاذاة) + محاولات حقن ----

    @Test
    fun allowedFontSizeBecomesSafeClass() {
        val html = MarkdownHtml.toHtml("""<span style="font-size:20px">كبير</span>""")
        assertTrue(html.contains("""<span class="fs-20">"""))
        assertTrue(html.contains("كبير"))
        assertFalse(html.contains("style="))
    }

    @Test
    fun allowedAlignmentBecomesSafeClass() {
        val html = MarkdownHtml.toHtml("""<div style="text-align:center">في النص</div>""")
        assertTrue(html.contains("""<div class="ta-center">"""))
        assertTrue(html.contains("في النص"))
    }

    @Test
    fun fontSizeOutsideRangeIsEscaped() {
        val small = MarkdownHtml.toHtml("""<span style="font-size:9px">صغير</span>""")
        assertTrue(small.contains("&lt;span"))
        assertFalse(small.contains("class=\"fs-"))
        val big = MarkdownHtml.toHtml("""<span style="font-size:49px">ضخم</span>""")
        assertTrue(big.contains("&lt;span"))
        assertFalse(big.contains("class=\"fs-"))
    }

    @Test
    fun extraAttributesAreEscaped() {
        val cases = listOf(
            """<span style="font-size:20px;background:url(//x)">a</span>""",
            """<span style="font-size:20px" onclick="x()">a</span>""",
            """<span style='font-size:20px'>a</span>""",
            """<div style="text-align:center;position:fixed">a</div>""",
            """<div style="text-align:CENTER">a</div>""",
            """<span style="font-size:٢٠px">a</span>""",
            """<span style="font-size:+20px">a</span>""",
            """<span style="font-size:20.5px">a</span>"""
        )
        for (input in cases) {
            val html = MarkdownHtml.toHtml(input)
            assertTrue("لازم يتم عمله escape: $input", html.contains("&lt;"))
            assertFalse("ممنوع يتحول لوسم: $input", html.contains("<span class=\"fs-") || html.contains("<div class=\"ta-"))
        }
    }

    @Test
    fun scriptsInsideAllowedTagStayEscaped() {
        val html = MarkdownHtml.toHtml("""<span style="font-size:20px"><script>alert(1)</script></span>""")
        assertTrue(html.contains("""<span class="fs-20">"""))
        assertTrue(html.contains("&lt;script&gt;"))
        assertFalse(html.contains("<script>"))
    }

    @Test
    fun unmatchedCloseTagsAreEscaped() {
        val html = MarkdownHtml.toHtml("</span></span>")
        assertTrue(html.contains("&lt;/span&gt;"))
        assertFalse(html.contains("</span>"))
    }

    @Test
    fun unclosedAllowedTagIsClosedAutomatically() {
        val html = MarkdownHtml.toHtml("""<span style="font-size:20px">نص""")
        assertTrue(html.contains("""<span class="fs-20">"""))
        assertTrue(html.contains("</span>"))
    }

    @Test
    fun codeFenceKeepsHtmlLiteral() {
        val html = MarkdownHtml.toHtml("```\n<span style=\"font-size:20px\">x</span>\n```")
        assertTrue(html.contains("&lt;span"))
        assertFalse(html.contains("class=\"fs-20\""))
    }

    @Test
    fun rawHtmlStillEscapedForEverythingElse() {
        val html = MarkdownHtml.toHtml("""<img src=x onerror=alert(1)> <b>عريض</b> <!-- <![CDATA[ ?>""")
        assertFalse(html.contains("<img"))
        assertFalse(html.contains("<b>"))
        assertTrue(html.contains("&lt;img"))
    }
}
