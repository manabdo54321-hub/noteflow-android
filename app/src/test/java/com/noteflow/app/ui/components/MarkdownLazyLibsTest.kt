package com.noteflow.app.ui.components

import com.noteflow.app.features.notes.presentation.screens.libraryName
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownLazyLibsTest {

    @Test
    fun plain_note_has_no_diagram_or_math_markers() {
        val md = "# title\n\nسعر الكتاب \$5 وسعر القلم \$10\n\n- item"
        assertFalse(MarkdownHtml.hasDiagram(md))
        assertFalse(MarkdownHtml.hasMath(md))
        val html = MarkdownHtml.toHtml(md)
        assertFalse(html.contains("class=\"mermaid\""))
        assertFalse(html.contains("data-tex"))
    }

    @Test
    fun mermaid_fence_becomes_mermaid_block() {
        val md = "```mermaid\ngraph TD\n A --> B\n```"
        assertTrue(MarkdownHtml.hasDiagram(md))
        val html = MarkdownHtml.toHtml(md)
        assertTrue(html.contains("<pre class=\"mermaid\">"))
        assertTrue(html.contains("A --&gt; B"))
    }

    @Test
    fun inline_and_block_math_are_marked() {
        val inline = MarkdownHtml.toHtml("قانون \$E=mc^2\$ مهم")
        assertTrue(inline.contains("data-tex=\"E=mc^2\""))
        val block = MarkdownHtml.toHtml("\$\$\n\\frac{a}{b}\n\$\$")
        assertTrue(block.contains("data-display=\"1\""))
        assertTrue(block.contains("\\frac{a}{b}"))
        assertTrue(MarkdownHtml.hasMath("\$\$x\$\$"))
    }

    @Test
    fun math_content_is_not_touched_by_other_inline_rules() {
        val html = MarkdownHtml.toHtml("\$a_1 #b *c*\$")
        assertTrue(html.contains("data-tex=\"a_1 #b *c*\""))
        assertFalse(html.contains("class=\"tag\""))
    }

    @Test
    fun only_two_libraries_are_served() {
        assertEquals("mermaid", libraryName("https://nf.local/mermaid.js"))
        assertEquals("katex", libraryName("https://nf.local/katex.js"))
        assertNull(libraryName("https://nf.local/other.js"))
        assertNull(libraryName("https://example.com/mermaid.js"))
    }

    @Test
    fun library_chunks_are_present_in_assets() {
        val dir = File("src/main/assets/markdown/js")
        assertEquals(17, dir.listFiles { f -> f.name.startsWith("mermaid.") }!!.size)
        assertEquals(2, dir.listFiles { f -> f.name.startsWith("katex.") }!!.size)
    }
}
