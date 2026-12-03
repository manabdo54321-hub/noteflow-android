package com.noteflow.app.features.notes.domain

/**
 * استخراج عنوان مناسب للملاحظة.
 *
 * السبب: المستخدم بيكتب نص في الصفحة الرئيسية من غير ما يكتب عنوان،
 * وكانت الملاحظة بتضيع لأن الحفظ بيرفض عنوان فاضي.
 * القاعدة: لو مفيش عنوان، ناخد أول سطر فيه كلام من المحتوى.
 */
object NoteTitle {

    const val MAX_LENGTH = 60

    private val markdownPrefix = Regex("^\\s{0,3}(#{1,6}\\s*|>\\s*|[-*+]\\s+(\\[[ xX]]\\s+)?|\\d+\\.\\s+)")
    private val codeFence = Regex("^\\s*(```|~~~)")

    /** بيرجع العنوان النهائي: العنوان لو موجود، وإلا أول سطر مفيد من المحتوى، وإلا نص فاضي. */
    fun resolve(title: String, content: String): String {
        val cleanTitle = title.trim()
        if (cleanTitle.isNotEmpty()) return cleanTitle.take(MAX_LENGTH)
        return fromContent(content)
    }

    /** أول سطر فيه كلام من المحتوى، من غير علامات الماركداون، ومقطوع عند [MAX_LENGTH]. */
    fun fromContent(content: String): String {
        for (rawLine in content.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (codeFence.matches(line)) continue
            val cleaned = line.replace(markdownPrefix, "").trim()
            if (cleaned.isEmpty() || cleaned.all { it in "#>-*+. " }) continue
            return cleaned.take(MAX_LENGTH)
        }
        return ""
    }

    /** هل فيه حاجة تستحق الحفظ أصلًا؟ */
    fun hasSomethingToSave(title: String, content: String): Boolean =
        title.isNotBlank() || content.isNotBlank()
}
