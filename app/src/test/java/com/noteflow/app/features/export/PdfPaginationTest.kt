package com.noteflow.app.features.export

import com.noteflow.app.features.export.domain.PdfPagination
import org.junit.Assert.assertEquals
import org.junit.Test

class PdfPaginationTest {

    @Test
    fun `empty document still has one page`() {
        assertEquals(listOf(0), PdfPagination.pageStarts(emptyList(), 100, 100))
    }

    @Test
    fun `lines that fit exactly stay on one page`() {
        val heights = listOf(10, 10, 10, 10, 10)
        assertEquals(listOf(0), PdfPagination.pageStarts(heights, 50, 50))
    }

    @Test
    fun `first page holds less because of the title`() {
        val heights = List(10) { 10 }
        // الصفحة الأولى 30 بكسل = 3 أسطر، والباقي 50 بكسل = 5 أسطر.
        assertEquals(listOf(0, 3, 8), PdfPagination.pageStarts(heights, 30, 50))
    }

    @Test
    fun `a line taller than the page does not loop forever`() {
        val heights = listOf(200, 10)
        val starts = PdfPagination.pageStarts(heights, 50, 50)
        assertEquals(listOf(0, 1), starts)
    }

    @Test
    fun `page count matches starts`() {
        val heights = List(23) { 10 }
        assertEquals(
            PdfPagination.pageStarts(heights, 40, 60).size,
            PdfPagination.pageCount(heights, 40, 60)
        )
    }
}
