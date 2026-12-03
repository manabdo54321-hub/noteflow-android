package com.noteflow.app.ui.components

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownFallbackTest {

    private val template get() = File("src/main/assets/markdown/markdown.html").readText()

    @Test
    fun template_shows_readable_text_when_diagram_library_fails() {
        val t = template
        assertTrue(t.contains("mermaidFallback"))
        assertTrue(t.contains("الرسم مش متاح"))
        assertTrue(t.contains(".catch(function(){ nodes.forEach(mermaidFallback); })"))
    }

    @Test
    fun template_shows_formula_source_when_math_library_fails() {
        val t = template
        assertTrue(t.contains("mathFallback"))
        assertTrue(t.contains("المعادلة مش متاحة"))
        assertTrue(t.contains("n.textContent = n.getAttribute('data-tex')"))
    }

    @Test
    fun diagram_source_stays_in_html_for_fallback() {
        val html = MarkdownHtml.toHtml("```mermaid\ngraph TD\n A --> B\n```")
        assertTrue(html.contains("graph TD"))
    }
}
