package com.noteflow.app.features.export.domain

/**
 * تقسيم أسطر الملاحظة على صفحات PDF.
 *
 * القياس الفعلي (ارتفاع كل سطر بالبكسل) بيتم في طبقة العرض بـ StaticLayout،
 * والقرار هنا دالة نقية من غير أي اعتماد على أندرويد، عشان تتختبر لوحدها.
 */
object PdfPagination {

    /**
     * بيرجّع فهرس أول سطر في كل صفحة.
     *
     * @param lineHeights ارتفاع كل سطر بالبكسل
     * @param firstPageCapacity المساحة المتاحة في الصفحة الأولى (فيها عنوان)
     * @param capacity المساحة المتاحة في كل صفحة بعد كده
     */
    fun pageStarts(lineHeights: List<Int>, firstPageCapacity: Int, capacity: Int): List<Int> {
        require(firstPageCapacity > 0) { "firstPageCapacity لازم يكون أكبر من صفر" }
        require(capacity > 0) { "capacity لازم يكون أكبر من صفر" }
        if (lineHeights.isEmpty()) return listOf(0)

        val starts = mutableListOf(0)
        var used = 0
        var currentCapacity = firstPageCapacity
        lineHeights.forEachIndexed { index, height ->
            val lineHeight = if (height <= 0) 1 else height
            if (used > 0 && used + lineHeight > currentCapacity) {
                starts += index
                used = 0
                currentCapacity = capacity
            }
            used += lineHeight
        }
        return starts
    }

    fun pageCount(lineHeights: List<Int>, firstPageCapacity: Int, capacity: Int): Int =
        pageStarts(lineHeights, firstPageCapacity, capacity).size
}
