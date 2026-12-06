package com.noteflow.app.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

/** البند ١٧: العدّاد يعدّ الكلام الظاهر، مش علامات الماركداون. */
class MarkdownPlainTest {

    @Test
    fun plainArabicTextIsCountedAsIs() {
        assertEquals(3, MarkdownPlain.wordCount("مرحبا يا عبدو"))
        assertEquals(13, MarkdownPlain.charCount("مرحبا يا عبدو"))
    }

    @Test
    fun headingAndBoldMarkersAreNotWords() {
        val md = "# عنوان\n\n**غامق** ونص"
        assertEquals("عنوان غامق ونص", MarkdownPlain.of(md))
        assertEquals(3, MarkdownPlain.wordCount(md))
        assertEquals(14, MarkdownPlain.charCount(md))
    }

    @Test
    fun listQuotesAndPipesAreNotCounted() {
        val md = "- نقطة أولى\n- نقطة تانية\n> اقتباس\n\n| عمود | عمود |\n|---|---|\n| قيمة | قيمة |"
        assertEquals(9, MarkdownPlain.wordCount(md))
        assertEquals("نقطة أولى نقطة تانية اقتباس عمود عمود قيمة قيمة", MarkdownPlain.of(md).replace("\n", " "))
    }

    @Test
    fun inlineCodeAndLinksKeepTheirText() {
        val md = "شوف `الكود` و[الرابط](https://example.com) كمان"
        assertEquals("شوف الكود والرابط كمان", MarkdownPlain.of(md))
        assertEquals(4, MarkdownPlain.wordCount(md))
    }

    @Test
    fun emptyTextHasZeroWordsAndCharacters() {
        assertEquals(0, MarkdownPlain.wordCount(""))
        assertEquals(0, MarkdownPlain.wordCount("   \n\n  "))
        assertEquals(0, MarkdownPlain.charCount("**"))
    }

    @Test
    fun englishTextIsCountedNormally() {
        assertEquals(3, MarkdownPlain.wordCount("hello brave world"))
        assertEquals(17, MarkdownPlain.charCount("hello brave world"))
    }
}
