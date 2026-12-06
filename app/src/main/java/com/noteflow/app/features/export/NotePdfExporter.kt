package com.noteflow.app.features.export

import com.noteflow.app.core.format.NfFormat
import android.graphics.Canvas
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
 *
 * الرسم نفسه مفصول عن مصدر الصفحات ([drawPage]) عشان نفس الكود يترسم على
 * ورقة PDF أو على Bitmap في الاختبارات.
 */
@Singleton
class NotePdfExporter @Inject constructor() {

    fun export(note: Note, output: OutputStream): PdfExportResult {
        val layout = buildLayout(note)
        val document = PdfDocument()
        try {
            layout.starts.forEachIndexed { pageIndex, _ ->
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = document.startPage(info)
                drawPage(page.canvas, layout, pageIndex)
                document.finishPage(page)
            }
            val counter = CountingOutputStream(output)
            document.writeTo(counter)
            counter.flush()
            return PdfExportResult(pages = layout.starts.size, bytes = counter.count)
        } finally {
            document.close()
        }
    }

    /** كل حاجة محسوبة مرة واحدة: التخطيطات، حدود الصفحات، وبدايات الصفحات. */
    internal fun buildLayout(note: Note): PdfDocLayout {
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
        val bodyLayout = buildText(body, bodyPaint, contentWidth, 1.35f)
        val titleLayout = buildText(title, titlePaint, contentWidth, 1f)
        val metaLayout = buildText(metaLine(note), metaPaint, contentWidth, 1f)

        val firstPageTop = MARGIN + titleLayout.height + metaLayout.height + TITLE_GAP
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
        return PdfDocLayout(
            titleLayout = titleLayout,
            metaLayout = metaLayout,
            bodyLayout = bodyLayout,
            starts = starts,
            firstPageTop = firstPageTop,
            otherPageTop = otherPageTop,
            bodyBottom = bodyBottom,
            metaPaint = metaPaint,
            contentWidth = contentWidth
        )
    }

    /** بيرسم صفحة واحدة بالكامل على أي Canvas. */
    internal fun drawPage(canvas: Canvas, layout: PdfDocLayout, pageIndex: Int) {
        val isFirst = pageIndex == 0
        if (isFirst) {
            canvas.save()
            canvas.translate(MARGIN, MARGIN)
            layout.titleLayout.draw(canvas)
            canvas.translate(0f, layout.titleLayout.height + TITLE_GAP)
            layout.metaLayout.draw(canvas)
            canvas.restore()
        } else {
            canvas.save()
            canvas.translate(MARGIN, MARGIN)
            layout.metaLayout.draw(canvas)
            canvas.restore()
        }

        val bodyTop = if (isFirst) layout.firstPageTop else layout.otherPageTop
        val firstLine = layout.starts[pageIndex]
        canvas.save()
        canvas.clipRect(0f, bodyTop, PAGE_WIDTH.toFloat(), layout.bodyBottom)
        canvas.translate(MARGIN, bodyTop - layout.bodyLayout.getLineTop(firstLine))
        layout.bodyLayout.draw(canvas)
        canvas.restore()

        val footer = "صفحة ${pageIndex + 1} من ${layout.starts.size}"
        val footerLayout = buildText(footer, layout.metaPaint, layout.contentWidth, 1f, Layout.Alignment.ALIGN_CENTER)
        canvas.save()
        canvas.translate(MARGIN, PAGE_HEIGHT - MARGIN - FOOTER_HEIGHT + 6f)
        footerLayout.draw(canvas)
        canvas.restore()
    }

    private fun buildText(
        text: String,
        paint: TextPaint,
        width: Int,
        spacing: Float,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout = StaticLayout.Builder
        .obtain(text, 0, text.length, paint, width)
        .setAlignment(alignment)
        .setTextDirection(TextDirectionHeuristics.RTL)
        .setLineSpacing(0f, spacing)
        .setIncludePad(false)
        .build()

    private fun metaLine(note: Note): String {
        val created = NfFormat.date("d MMMM yyyy - HH:mm", note.createdAt)
        val updated = NfFormat.date("d MMMM yyyy - HH:mm", note.updatedAt)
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

/** تخطيط المستند كله: التخطيطات المحسوبة، وبدايات الصفحات، وحدود جسم الصفحة. */
internal data class PdfDocLayout(
    val titleLayout: StaticLayout,
    val metaLayout: StaticLayout,
    val bodyLayout: StaticLayout,
    val starts: List<Int>,
    val firstPageTop: Float,
    val otherPageTop: Float,
    val bodyBottom: Float,
    val metaPaint: TextPaint,
    val contentWidth: Int
)
