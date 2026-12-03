package com.noteflow.app.features.ai.domain

/** نتيجة مطابقة اسم عنصر (مهمة أو ملاحظة) جاي من الـ AI. */
sealed class AiMatchResult {
    data class NotFound(val message: String) : AiMatchResult()
    data class Matches(val candidates: List<AiDeleteCandidate>) : AiMatchResult()
}

/**
 * قواعد المطابقة المشتركة بين أوامر الحذف وأوامر الإكمال:
 * مطابقة الاسم بالكامل بتغلب الجزئية، ومفيش «خد أول واحد» — بترجّع كل المطابقات.
 */
object AiItemMatcher {

    fun match(query: String, items: List<AiDeleteCandidate>, label: String): AiMatchResult {
        val q = query.trim()
        if (q.isEmpty()) return AiMatchResult.NotFound("❓ مش واضح أنهي $label — اكتب اسمها.")

        val exact = items.filter { it.title.trim().equals(q, ignoreCase = true) }
        val matches = if (exact.isNotEmpty()) exact else items.filter { it.title.contains(q, ignoreCase = true) }

        return if (matches.isEmpty()) {
            AiMatchResult.NotFound("❌ مش لاقي $label دي: «$q»")
        } else {
            AiMatchResult.Matches(matches)
        }
    }

    /** الرسالة اللي بتتعرض قبل ما مهمة تتعلّم كمكتملة. */
    fun completionPrompt(candidates: List<AiDeleteCandidate>): String =
        if (candidates.size == 1) {
            "⚠️ هكمّل المهمة «${candidates.first().title}» — أكّد الأول."
        } else {
            "⚠️ فيه ${candidates.size} مهام مطابقة — اختار أنهي واحدة خلّصتها."
        }
}
