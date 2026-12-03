package com.noteflow.app.features.notes.domain

/**
 * استخراج روابط الويكي [[العنوان]] من نص الملاحظة.
 *
 * دي الطبقة المشتركة بين البحث الحالي بالـ LIKE (اللي بيقارن النص حرفياً)
 * وأي فهرسة جاية للروابط: الاتنين بيقروا نفس القواعد من هنا.
 */
object NoteLinkExtractor {

    private val linkRegex = Regex("\\[\\[([^\\[\\]\\n]{1,200})\\]\\]")
    private val fencedCodeRegex = Regex("(?s)```.*?```|~~~.*?~~~")
    private val whitespaceRegex = Regex("\\s+")

    /**
     * بيرجع عناوين الروابط الفريدة بترتيب ظهورها.
     * بيتجاهل الروابط اللي جوه بلوك كود، وبياخد الجزء اللي قبل `|` لو الرابط فيه اسم بديل.
     */
    fun extract(content: String): List<String> {
        if (content.isBlank()) return emptyList()
        val withoutCode = fencedCodeRegex.replace(content, " ")
        val seen = LinkedHashSet<String>()
        for (match in linkRegex.findAll(withoutCode)) {
            val target = normalize(match.groupValues[1].substringBefore('|'))
            if (target.isNotEmpty()) seen.add(target)
        }
        return seen.toList()
    }

    /** توحيد الشكل: تقليم المسافات وتقليص المسافات الداخلية. */
    fun normalize(raw: String): String = raw.trim().replace(whitespaceRegex, " ")

    /** هل النص ده فيه رابط بيشاور على العنوان ده؟ (المقارنة مش حساسة للحروف) */
    fun references(content: String, title: String): Boolean {
        val wanted = normalize(title).lowercase()
        if (wanted.isEmpty()) return false
        return extract(content).any { it.lowercase() == wanted }
    }
}
