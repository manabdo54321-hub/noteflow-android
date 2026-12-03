package com.noteflow.app.features.backup

import java.text.SimpleDateFormat
import java.util.Locale

/**
 * قراءة ملفات Markdown الجاية من Obsidian.
 *
 * الفرق عن [MarkdownBackupFormat] إن Obsidian بيستخدم YAML front matter
 * فيه tags وaliases وتواريخ بصيغ مختلفة، والملف نفسه غالباً من غير عنوان
 * (العنوان هو اسم الملف). الدالة هنا بتحوّل ده لملاحظة NoteFlow عادية،
 * وبتحوّل التاجات لـ `#tag` في آخر النص عشان نظام التاجات يلقطها.
 */
object ObsidianImportFormat {

    private const val FRONT_MATTER = "---"

    private val datePatterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd HH:mm",
        "yyyy-MM-dd"
    )

    data class ImportedNote(
        val title: String,
        val content: String,
        val createdAt: Long,
        val updatedAt: Long,
        val tags: List<String>
    )

    /** مسارات وأسماء ملفات مالهاش لازمة في الاستيراد. */
    fun shouldSkipPath(path: String): Boolean {
        val parts = path.split('/', '\\').filter { it.isNotEmpty() }
        val dirs = if (parts.isEmpty()) emptyList() else parts.dropLast(1)
        return dirs.any { it.startsWith(".") } || parts.lastOrNull()?.startsWith(".") == true
    }

    fun parse(markdown: String, fallbackTitle: String): ImportedNote? {
        val text = markdown.removePrefix("\uFEFF").replace("\r\n", "\n")
        val lines = text.lines()

        var title: String? = null
        var created: Long? = null
        var updated: Long? = null
        val tags = mutableListOf<String>()
        var bodyStart = 0

        if (lines.isNotEmpty() && lines.first().trim() == FRONT_MATTER) {
            val end = lines.drop(1).indexOfFirst { it.trim() == FRONT_MATTER }
            if (end >= 0) {
                val header = lines.subList(1, end + 1)
                var i = 0
                while (i < header.size) {
                    val raw = header[i]
                    val key = raw.substringBefore(':', "").trim().lowercase(Locale.US)
                    val value = raw.substringAfter(':', "").trim()
                    when (key) {
                        "title" -> title = cleanScalar(value)
                        "created", "date", "created_at" -> created = parseDate(cleanScalar(value))
                        "updated", "modified", "updated_at" -> updated = parseDate(cleanScalar(value))
                        "tags", "tag" -> {
                            if (value.isEmpty()) {
                                // صيغة القائمة: tags:\n  - أول\n  - تاني
                                var j = i + 1
                                while (j < header.size && header[j].trimStart().startsWith("-")) {
                                    val item = header[j].trim().removePrefix("-").trim()
                                    if (item.isNotEmpty()) tags.add(cleanScalar(item))
                                    j++
                                }
                                i = j - 1
                            } else {
                                tags.addAll(splitInlineTags(value))
                            }
                        }
                    }
                    i++
                }
                bodyStart = end + 2
            }
        }

        val body = lines.drop(bodyStart).joinToString("\n").trim('\n')
        val resolvedTitle = title?.takeIf { it.isNotBlank() }
            ?: firstHeading(body)
            ?: fallbackTitle.trim().ifEmpty { "ملاحظة بدون عنوان" }

        val cleanTags = tags
            .map { it.removePrefix("#").trim() }
            .filter { it.isNotEmpty() && it.none { ch -> ch.isWhitespace() } }
            .distinctBy { it.lowercase(Locale.US) }

        val bodyWithTags = appendTags(body, cleanTags)
        if (bodyWithTags.isBlank() && cleanTags.isEmpty()) return null

        val now = System.currentTimeMillis()
        return ImportedNote(
            title = resolvedTitle,
            content = bodyWithTags,
            createdAt = created ?: now,
            updatedAt = updated ?: created ?: now,
            tags = cleanTags
        )
    }

    /** بيحوّل التاجات لسطر `#tag #tag` في آخر النص، من غير تكرار اللي موجود أصلاً. */
    private fun appendTags(body: String, tags: List<String>): String {
        if (tags.isEmpty()) return body
        val existing = Regex("#([\\w\\u0600-\\u06FF]+)")
            .findAll(body)
            .map { it.groupValues[1].lowercase(Locale.US) }
            .toSet()
        val missing = tags.filter { it.lowercase(Locale.US) !in existing }
        if (missing.isEmpty()) return body
        val tagLine = missing.joinToString(" ") { "#$it" }
        return if (body.isBlank()) tagLine else body.trimEnd() + "\n\n" + tagLine
    }

    private fun splitInlineTags(value: String): List<String> {
        val cleaned = value.removePrefix("[").removeSuffix("]")
        return cleaned.split(',', ' ')
            .map { cleanScalar(it).removePrefix("#").trim() }
            .filter { it.isNotEmpty() }
    }

    private fun cleanScalar(value: String): String =
        value.trim().trim('"', '\'').trim()

    private fun parseDate(value: String): Long? {
        if (value.isBlank()) return null
        val normalized = value.trim()
        for (pattern in datePatterns) {
            try {
                val format = SimpleDateFormat(pattern, Locale.US)
                format.isLenient = false
                val parsed = format.parse(normalized)
                if (parsed != null) return parsed.time
            } catch (e: Exception) {
                // بنجرب الصيغة اللي بعدها
            }
        }
        return null
    }

    private fun firstHeading(body: String): String? {
        return body.lines().firstOrNull { it.trimStart().startsWith("# ") }
            ?.trimStart()
            ?.removePrefix("# ")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }
}
