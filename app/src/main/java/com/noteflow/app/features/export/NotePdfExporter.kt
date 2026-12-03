package com.noteflow.app.features.export

import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.noteflow.app.features.export.domain.PdfPagination
import com.noteflow.app.features.notes.domain.model.Note
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** نتيجة التصدير: عدد الصفحات وحجم الملف بالبايت. */
data class PdfExportResult(val pages: Int, val bytes: Int)

/**
 * تصدير ملاحظة إلى PDF مقاس A4.
 *
 * - النص العربي بيتسطّر بـ StaticLayout باتجاه RTL، فالتشكيل والحروف المتصلة بتطلع صح.
 * - الصفحة الأولى فيها العنوان والتاريخ، وكل الصفحات فيها ترويسة صغيرة ورقم صفحة في الفوتر.
 * - تقسيم الصفحات قراره في [PdfPagination] (دالة نقية ومختبرة)، والقياس هنا.
 */
@Singleton
class NotePdfExporter @Inject constructor() {

    fun export(note: Note, output: OutputStream): PdfExportResult {
        val document = PdfDocument()
        try {
            val title = note.title.ifBlank { "بدون عنوان" }
            val body = note.content.ifBlank { "لا يوجد محتوى" }

            val titlePaint = TextPaint().apply {
                isAntiAlias = true
                textSize = 20f
                color = Color.BLACK
                textLocale = Locale("ar")
                isFakeBoldText = true
            }
            val metaPaint = TextPaint().apply {
                isAntiAlias = true
                textSize = 9f
                color = Color.rgb(110, 110, 118)
                textLocale = Locale("ar")
            }
            val bodyPaint = TextPaint().apply {
                isAntiAlias = true
                textSize = 12f
                color = Color.rgb(24, 24, 26)
                textLocale = Locale("ar")
            }

            val contentWidth = (PAGE_WIDTH - 2 * MARGIN).toInt()
            val bodyLayout = StaticLayout.Builder
                .obtain(body, 0, body.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(0f, 1.35f)
                .setIncludePad(false)
                .build()

            val titleLayout = StaticLayout.Builder
                .obtain(title, 0, title.length, titlePaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .build()

            val metaText = metaLine(note)
            val metaLayout = StaticLayout.Builder
                .obtain(metaText, 0, metaText.length, metaPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .build()

            val firstPageHeaderHeight = titleLayout.height + metaLayout.height + TITLE_GAP
            val firstPageTop = MARGIN + firstPageHeaderHeight
            val otherPageTop = MARGIN + SMALL_HEADER_HEIGHT
            val bodyBottom = PAGE_HEIGHT - MARGIN - FOOTER_HEIGHT

            val lineHeights = (0 until bodyLayout.lineCount).map { i ->
                bodyLayout.getLineBottom(i) - bodyLayout.getLineTop(i)
            }
            val starts = PdfPagination.pageStarts(
                lineHeights = lineHeights,
                firstPageCapacity = (bodyBottom - firstPageTop).toInt().coerceAtLeast(1),
                capacity = (bodyBottom - otherPageTop).toInt().coerceAtLeast(1)
            )

            starts.forEachIndexed { pageIndex, firstLine ->
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = document.startPage(info)
                val canvas = page.canvas
                val isFirst = pageIndex == 0

                if (isFirst) {
                    canvas.save()
                    canvas.translate(MARGIN, MARGIN)
                    titleLayout.draw(canvas)
                    canvas.translate(0f, titleLayout.height + TITLE_GAP)
                    metaLayout.draw(canvas)
                    canvas.restore()
                } else {
                    canvas.save()
                    canvas.translate(MARGIN, MARGIN)
                    metaLayout.draw(canvas)
                    canvas.restore()
                }

                val bodyTop = if (isFirst) firstPageTop else otherPageTop
                val lastLine = if (pageIndex + 1 < starts.size) starts[pageIndex + 1] - 1 else bodyLayout.lineCount - 1
                canvas.save()
                canvas.clipRect(0f, bodyTop, PAGE_WIDTH.toFloat(), bodyBottom)
                canvas.translate(MARGIN, bodyTop - bodyLayout.getLineTop(firstLine))
                bodyLayout.draw(canvas)
                canvas.restore()

                val footer = "صفحة ${pageIndex + 1} من ${starts.size}" +
                    if (lastLine >= firstLine) "" else ""
                val footerLayout = StaticLayout.Builder
                    .obtain(footer, 0, footer.length, metaPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setTextDirection(TextDirectionHeuristics.RTL)
                    .setIncludePad(false)
                    .build()
                canvas.save()
                canvas.translate(MARGIN, PAGE_HEIGHT - MARGIN - FOOTER_HEIGHT + 6f)
                footerLayout.draw(canvas)
                canvas.restore()

                document.finishPage(page)
            }

            val counter = CountingOutputStream(output)
            document.writeTo(counter)
            counter.flush()
            return PdfExportResult(pages = starts.size, bytes = counter.count)
        } finally {
            document.close()
        }
    }

    private fun metaLine(note: Note): String {
        val format = SimpleDateFormat("d MMMM yyyy - HH:mm", Locale("ar"))
        val created = format.format(Date(note.createdAt))
        val updated = format.format(Date(note.updatedAt))
        return if (created == updated) created else "$created · آخر تعديل $updated"
    }

    /** بنعدّ البايتات وإحنا بنكتب، عشان نعرف حجم الملف من غير ما نقرأه تاني. */
    private class CountingOutputStream(private val target: OutputStream) : OutputStream() {
        var count: Int = 0
            private set

        override fun write(b: Int) {
            target.write(b)
            count++
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            target.write(b, off, len)
            count += len
        }

        override fun flush() = target.flush()

        override fun close() = target.close()
    }

    companion object {
        /** A4 بوحدة 1/72 بوصة. */
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 48f
        private const val TITLE_GAP = 10f
        private const val SMALL_HEADER_HEIGHT = 26f
        private const val FOOTER_HEIGHT = 24f
    }
}
