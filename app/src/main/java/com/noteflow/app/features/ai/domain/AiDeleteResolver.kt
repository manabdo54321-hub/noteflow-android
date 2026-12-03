package com.noteflow.app.features.ai.domain

/** نوع العنصر اللي أمر الحذف بيستهدفه. */
enum class AiDeleteTargetType { TASK, NOTE }

data class AiDeleteCandidate(val id: Long, val title: String)

/**
 * نتيجة تحليل أمر حذف: إما مفيش حاجة مطابقة، أو فيه عناصر محتاجة تأكيد من المستخدم.
 * مفيش هنا أي حذف — الحذف بيحصل بعد ما المستخدم يأكّد.
 */
sealed class AiDeleteResolution {
    data class NotFound(val message: String) : AiDeleteResolution()
    data class Confirmation(
        val targetType: AiDeleteTargetType,
        val candidates: List<AiDeleteCandidate>
    ) : AiDeleteResolution()
}

object AiDeleteResolver {

    fun labelOf(type: AiDeleteTargetType): String = when (type) {
        AiDeleteTargetType.TASK -> "المهمة"
        AiDeleteTargetType.NOTE -> "الملاحظة"
    }

    /**
     * بيدوّر على العناصر المطابقة للاسم اللي الـ AI رجّعه.
     * - مطابقة الاسم بالكامل بتغلب أي مطابقة جزئية.
     * - لو فيه أكتر من عنصر مطابق بيرجّعهم كلهم عشان المستخدم يختار، مش الأول.
     * - لو مفيش مطابقة بيرجّع رسالة واضحة.
     */
    fun resolve(
        targetType: AiDeleteTargetType,
        query: String,
        items: List<AiDeleteCandidate>
    ): AiDeleteResolution {
        val label = labelOf(targetType)
        val q = query.trim()
        if (q.isEmpty()) return AiDeleteResolution.NotFound("❓ مش واضح تحذف أنهي $label — اكتب اسمها.")

        return when (val result = AiItemMatcher.match(query, items, label)) {
            is AiMatchResult.NotFound -> AiDeleteResolution.NotFound(
                if (q.isEmpty()) result.message else "❌ مش لاقي $label دي: «$q»"
            )
            is AiMatchResult.Matches -> AiDeleteResolution.Confirmation(targetType, result.candidates)
        }
    }

    /** الرسالة اللي بتتعرض للمستخدم قبل أي حذف. */
    fun promptMessage(resolution: AiDeleteResolution.Confirmation): String {
        val label = labelOf(resolution.targetType)
        return if (resolution.candidates.size == 1) {
            "⚠️ هحذف $label «${resolution.candidates.first().title}» — أكّد الحذف الأول."
        } else {
            "⚠️ فيه ${resolution.candidates.size} $label مطابقين — اختار أنهي واحدة تتحذف."
        }
    }
}
