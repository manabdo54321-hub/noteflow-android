package com.noteflow.app.features.notes

import com.noteflow.app.features.notes.presentation.screens.editorJsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * أوامر التنسيق الجديدة (حجم الخط والمحاذاة) لازم تتحول لنداء JS آمن، وأي قيمة برة المدى
 * أو مش من المجموعة الثابتة تترفض (وساعتها الكود بيرجع للأوامر القديمة).
 */
class EditorCommandTest {

    @Test
    fun fontSizeInRangeBecomesJs() {
        assertEquals("nfSetFontSize(20)", editorJsFor("fontsize:20"))
        assertEquals("nfSetFontSize(10)", editorJsFor("fontsize:10"))
        assertEquals("nfSetFontSize(48)", editorJsFor("fontsize:48"))
    }

    @Test
    fun fontSizeOutsideRangeOrJunkIsRejected() {
        assertNull(editorJsFor("fontsize:9"))
        assertNull(editorJsFor("fontsize:49"))
        assertNull(editorJsFor("fontsize:999"))
        assertNull(editorJsFor("fontsize:"))
        assertNull(editorJsFor("fontsize:abc"))
        assertNull(editorJsFor("fontsize:٢٠"))
        assertNull(editorJsFor("fontsize:20;background:url(//x)"))
    }

    @Test
    fun alignmentUsesFixedKeywordsOnly() {
        assertEquals("nfSetAlign('center')", editorJsFor("align:center"))
        assertEquals("nfSetAlign('right')", editorJsFor("align:right"))
        assertEquals("nfSetAlign('left')", editorJsFor("align:left"))
        assertEquals("nfSetAlign('justify')", editorJsFor("align:justify"))
        assertNull(editorJsFor("align:middle"))
        assertNull(editorJsFor("align:"))
        assertNull(editorJsFor("align:center' onload='x"))
    }

    @Test
    fun otherCommandsFallThroughToTheBundle() {
        assertNull(editorJsFor("bold"))
        assertNull(editorJsFor("h1"))
        assertNull(editorJsFor("table"))
        assertNull(editorJsFor(""))
    }
}
