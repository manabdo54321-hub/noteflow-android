package com.noteflow.app.features.habits.domain

/**
 * سطر العادات اللي بيتحط في ملاحظة اليوم.
 * بيتكتب جوه بلوك بين علامتين، فأي تحديث بيستبدل البلوك بس
 * والنص اللي المستخدم كتبه بنفسه بيفضل زي ما هو.
 */
object HabitNoteBlock {

    const val START = "<!-- habits:start -->"
    const val END = "<!-- habits:end -->"

    private val blockRegex = Regex(
        Regex.escape(START) + ".*?" + Regex.escape(END),
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    fun render(content: String, completedNames: List<String>, dateLabel: String): String {
        val withoutBlock = blockRegex.replace(content, "").trimEnd()
        if (completedNames.isEmpty()) return withoutBlock
        val line = completedNames.joinToString("، ") { "✅ $it" }
        val block = "$START\n**عادات النهاردة ($dateLabel):** $line\n$END"
        return if (withoutBlock.isEmpty()) block else "$withoutBlock\n\n$block\n"
    }

    fun completedNamesIn(content: String): List<String> {
        val match = blockRegex.find(content) ?: return emptyList()
        return Regex("✅\\s*([^،\\n]+)").findAll(match.value).map { it.groupValues[1].trim() }.toList()
    }
}
