package com.noteflow.app.features.backup

import com.noteflow.app.features.notes.domain.model.Note
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * تنسيق النسخة الاحتياطية: كل ملاحظة ملف Markdown مستقل جوه zip،
 * وفوقه بلوك front matter فيه العنوان والتواريخ.
 */
object MarkdownBackupFormat {

    private const val FRONT_MATTER = "---"
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

    fun formatDate(millis: Long): String = dateFormat.format(Date(millis))

    fun parseDate(text: String?): Long? {
        if (text.isNullOrBlank()) return null
        return try {
            dateFormat.parse(text)?.time
        } catch (e: Exception) {
            null
        }
    }

    /** اسم ملف آمن لأي عنوان: بيشيل الرموز الممنوعة ويقص الطول. */
    fun safeFileName(title: String): String {
        val cleaned = title.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\n\\r\\t]"), "-")
            .replace(Regex("\\s+"), " ")
            .trim('.', ' ', '-')
        val base = if (cleaned.isEmpty()) "ملاحظة" else cleaned
        return if (base.length > 60) base.take(60).trim() else base
    }

    fun uniqueFileName(base: String, used: MutableSet<String>): String {
        var name = base
        var counter = 2
        while (!used.add(name.lowercase(Locale.US))) {
            name = "$base ($counter)"
            counter++
        }
        return name
    }

    fun toMarkdown(note: Note): String {
        val title = note.title.replace(Regex("[\\n\\r]+"), " ").trim()
        return buildString {
            appendLine(FRONT_MATTER)
            appendLine("title: $title")
            appendLine("created: ${formatDate(note.createdAt)}")
            appendLine("updated: ${formatDate(note.updatedAt)}")
            appendLine(FRONT_MATTER)
            appendLine()
            append(note.content)
        }
    }

    /** يقرأ ملف Markdown ويرجّع Note، أو null لو الملف فاضي. */
    fun parse(markdown: String, fallbackTitle: String): Note? {
        val text = markdown.removePrefix("\uFEFF")
        var title = fallbackTitle
        var createdAt: Long? = null
        var updatedAt: Long? = null
        var body = text

        val lines = text.lines()
        if (lines.isNotEmpty() && lines.first().trim() == FRONT_MATTER) {
            val end = lines.drop(1).indexOfFirst { it.trim() == FRONT_MATTER }
            if (end >= 0) {
                val header = lines.subList(1, end + 1)
                header.forEach { line ->
                    val key = line.substringBefore(':', "").trim().lowercase(Locale.US)
                    val value = line.substringAfter(':', "").trim()
                    when (key) {
                        "title" -> if (value.isNotEmpty()) title = value
                        "created" -> createdAt = parseDate(value)
                        "updated" -> updatedAt = parseDate(value)
                    }
                }
                body = lines.drop(end + 2).joinToString("\n")
            }
        }

        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() && body.isBlank()) return null
        val finalTitle = if (cleanTitle.isEmpty()) "ملاحظة بدون عنوان" else cleanTitle
        val now = System.currentTimeMillis()
        return Note(
            id = 0,
            title = finalTitle,
            content = body.trim('\n'),
            createdAt = createdAt ?: now,
            updatedAt = updatedAt ?: now
        )
    }
}
