package com.noteflow.app.features.ai.domain

import com.noteflow.app.features.ai.data.AiAction

/**
 * بارس محلي للأوامر المباشرة، بيشتغل من غير إنترنت ومن غير مفتاح.
 *
 * ده مش بديل عن المساعد الذكي: بيغطي الأوامر الواضحة اللي المستخدم بيكتبها
 * بصيغة أمر (أضف مهمة، احذف مهمة، ابدأ التايمر، وقّف التايمر، الإحصائيات)،
 * وأي كلام تاني بيرجع null عشان الشاشة تعرض رسالة المفتاح بدل ما تخمّن.
 *
 * المطابقة بتتم على نص من غير تشكيل، والعنوان بيتاخد من نص المستخدم زي ما هو.
 */
object LocalCommandParser {

    private val diacritics = Regex("[\u064B-\u0652\u0670]")

    private val addTaskPattern = Regex(
        "^(?:أضف|اضف|ضيف|add)\\s+(?:مهمة|مهمه|مهمّة|task)\\s+(.+)$",
        RegexOption.IGNORE_CASE
    )
    private val deleteTaskPattern = Regex(
        "^(?:احذف|أحذف|امسح|delete)\\s+(?:مهمة|مهمه|مهمّة|task)\\s+(.+)$",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawText: String): AiAction? {
        val plain = stripDiacritics(rawText).trim().replace(Regex("\\s+"), " ")
        if (plain.isBlank()) return null
        val normalized = normalize(plain)

        startTimer(normalized, plain)?.let { return it }
        if (normalized in stopTimerCommands) return AiAction.StopTimer()
        if (normalized in statsCommands) return AiAction.ShowStats()

        addTaskPattern.find(plain)?.groupValues?.get(1)?.trim()?.let { title ->
            if (title.isNotBlank()) return AiAction.AddTask(title)
        }
        deleteTaskPattern.find(plain)?.groupValues?.get(1)?.trim()?.let { title ->
            if (title.isNotBlank()) return AiAction.DeleteTask(title)
        }
        return null
    }

    /** بيشيل التشكيل ويوحّد الألف والهمزات والتاء المربوطة عشان المطابقة تبقى بسيطة. */
    fun normalize(rawText: String): String = stripDiacritics(rawText)
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه')
        .replace('\u0640', ' ')
        .trim()
        .replace(Regex("\\s+"), " ")
        .lowercase()

    private fun stripDiacritics(rawText: String): String = rawText.replace(diacritics, "")

    private val stopTimerCommands = setOf(
        "وقف التايمر", "اوقف التايمر", "اقفل التايمر", "ايقاف التايمر", "stop timer", "اوقف المؤقت"
    )
    private val statsCommands = setOf("الاحصائيات", "احصائيات", "stats")

    /** «ابدأ تايمر ٢٥» / «ابدأ التايمر لمدة 25 دقيقة» / «start timer 25». */
    private fun startTimer(normalized: String, plain: String): AiAction? {
        val mentionsTimer = normalized.contains("تايمر") || normalized.contains("timer") || normalized.contains("مؤقت")
        if (!mentionsTimer) return null
        val mentionsStart = normalized.contains("ابدا") || normalized.contains("شغل") || normalized.contains("start")
        if (!mentionsStart) return null
        val minutes = Regex("\\d+").find(plain)?.value?.toIntOrNull() ?: 25
        return AiAction.StartTimer(minutes.coerceIn(1, 240))
    }
}
