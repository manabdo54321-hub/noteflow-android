package com.noteflow.app.features.backup

import android.content.ContentResolver
import android.net.Uri
import com.noteflow.app.features.goals.domain.repository.GoalRepository
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.tasks.data.repository.TaskRepository
import com.noteflow.app.features.tasks.domain.model.Task
import com.noteflow.app.features.tasks.domain.model.TaskPriority
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class BackupCounts(
    val notes: Int = 0,
    val tasks: Int = 0,
    val goals: Int = 0
) {
    fun summary(): String = "ملاحظات: $notes · مهام: $tasks · أهداف: $goals"
}

/**
 * تصدير واستيراد بيانات NoteFlow في ملف zip:
 * - ملف md لكل ملاحظة (Markdown عادي + front matter)
 * - tasks.json و goals.json للبيانات اللي مش Markdown
 * - manifest.json ببيانات النسخة
 */
@Singleton
class NotesBackupManager @Inject constructor(
    private val noteRepository: NoteRepository,
    private val taskRepository: TaskRepository,
    private val goalRepository: GoalRepository
) {

    suspend fun exportToZip(resolver: ContentResolver, uri: Uri): BackupCounts {
        val notes = noteRepository.getAllNotes().first()
        val tasks = taskRepository.getAllTasks().first()
        val goals = goalRepository.getAllGoals().first()

        val output = resolver.openOutputStream(uri)
            ?: throw IllegalStateException("مش قادر أفتح مكان الحفظ")

        ZipOutputStream(output.buffered()).use { zip ->
            val usedNames = mutableSetOf<String>()
            notes.forEach { note ->
                val name = MarkdownBackupFormat.uniqueFileName(
                    MarkdownBackupFormat.safeFileName(note.title),
                    usedNames
                )
                zip.putNextEntry(ZipEntry("notes/$name.md"))
                zip.write(MarkdownBackupFormat.toMarkdown(note).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            zip.putNextEntry(ZipEntry("tasks.json"))
            zip.write(tasksJson(tasks).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("goals.json"))
            zip.write(goalsJson(goals).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            val manifest = JSONObject().apply {
                put("app", "NoteFlow")
                put("format", 1)
                put("exportedAt", MarkdownBackupFormat.formatDate(System.currentTimeMillis()))
                put("notes", notes.size)
                put("tasks", tasks.size)
                put("goals", goals.size)
            }
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        return BackupCounts(notes.size, tasks.size, goals.size)
    }

    suspend fun importFromZip(resolver: ContentResolver, uri: Uri): BackupCounts {
        val existingTitles = noteRepository.getAllNotes().first()
            .map { it.title.trim().lowercase(Locale.US) }
            .toMutableSet()
        var importedNotes = 0
        var importedTasks = 0
        var importedGoals = 0

        val input = resolver.openInputStream(uri)
            ?: throw IllegalStateException("مش قادر أقرا الملف")

        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                when {
                    entry.isDirectory || name.startsWith("__MACOSX") -> Unit
                    name.lowercase(Locale.US).endsWith(".md") -> {
                        val text = zip.readBytes().toString(Charsets.UTF_8)
                        val fallback = name.substringAfterLast('/').removeSuffix(".md").removeSuffix(".MD")
                        val note = MarkdownBackupFormat.parse(text, fallback)
                        if (note != null && existingTitles.add(note.title.trim().lowercase(Locale.US))) {
                            noteRepository.saveNote(note)
                            importedNotes++
                        }
                    }
                    name.lowercase(Locale.US).endsWith("tasks.json") -> {
                        importedTasks += importTasks(zip.readBytes().toString(Charsets.UTF_8))
                    }
                    name.lowercase(Locale.US).endsWith("goals.json") -> {
                        importedGoals += importGoals(zip.readBytes().toString(Charsets.UTF_8))
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        return BackupCounts(importedNotes, importedTasks, importedGoals)
    }

    /**
     * استيراد مجلد Obsidian كامل: بيلف على كل ملفات .md ويحوّلها لملاحظات،
     * وبيحوّل تاجات الـ front matter لـ #tag عشان نظام التاجات يلقطها.
     * الاستيراد بيضيف بس — مفيش حذف ولا تعديل لأي ملاحظة موجودة.
     */
    suspend fun importFromVault(resolver: ContentResolver, treeUri: Uri): BackupCounts {
        val existingTitles = noteRepository.getAllNotes().first()
            .map { it.title.trim().lowercase(Locale.US) }
            .toMutableSet()
        var importedNotes = 0

        val files = ObsidianVaultReader.read(resolver, treeUri)
        files.forEach { file ->
            val fallbackTitle = file.path.substringAfterLast('/').substringBeforeLast('.')
            val parsed = ObsidianImportFormat.parse(file.text, fallbackTitle) ?: return@forEach
            if (!existingTitles.add(parsed.title.trim().lowercase(Locale.US))) return@forEach
            noteRepository.saveNote(
                Note(
                    id = 0,
                    title = parsed.title,
                    content = parsed.content,
                    createdAt = parsed.createdAt,
                    updatedAt = parsed.updatedAt
                )
            )
            importedNotes++
        }

        return BackupCounts(notes = importedNotes)
    }

    private fun tasksJson(tasks: List<Task>): String {
        val array = JSONArray()
        tasks.forEach { task ->
            array.put(JSONObject().apply {
                put("title", task.title)
                put("isCompleted", task.isCompleted)
                put("priority", task.priority.name)
                put("dueDate", task.dueDate ?: JSONObject.NULL)
                put("pomodoroCount", task.pomodoroCount)
                put("createdAt", task.createdAt)
            })
        }
        return array.toString(2)
    }

    private fun goalsJson(goals: List<com.noteflow.app.features.goals.domain.model.Goal>): String {
        val array = JSONArray()
        goals.forEach { goal ->
            array.put(JSONObject().apply {
                put("title", goal.title)
                put("description", goal.description)
                put("isCompleted", goal.isCompleted)
                put("progress", goal.progress)
                put("targetDate", goal.targetDate ?: JSONObject.NULL)
                put("createdAt", goal.createdAt)
            })
        }
        return array.toString(2)
    }

    private suspend fun importTasks(json: String): Int {
        if (json.isBlank()) return 0
        val array = JSONArray(json)
        val existing = taskRepository.getAllTasks().first().map { it.title.trim() }.toMutableSet()
        var added = 0
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            if (title.isEmpty() || !existing.add(title)) continue
            val priority = try {
                TaskPriority.valueOf(obj.optString("priority", "MEDIUM").uppercase(Locale.US))
            } catch (e: Exception) {
                TaskPriority.MEDIUM
            }
            taskRepository.saveTask(
                Task(
                    title = title,
                    isCompleted = obj.optBoolean("isCompleted", false),
                    priority = priority,
                    dueDate = if (obj.isNull("dueDate")) null else obj.optLong("dueDate"),
                    pomodoroCount = obj.optInt("pomodoroCount", 0),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
            added++
        }
        return added
    }

    private suspend fun importGoals(json: String): Int {
        if (json.isBlank()) return 0
        val array = JSONArray(json)
        val existing = goalRepository.getAllGoals().first().map { it.title.trim() }.toMutableSet()
        var added = 0
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            if (title.isEmpty() || !existing.add(title)) continue
            goalRepository.insertGoal(
                com.noteflow.app.features.goals.domain.model.Goal(
                    title = title,
                    description = obj.optString("description", ""),
                    isCompleted = obj.optBoolean("isCompleted", false),
                    progress = obj.optInt("progress", 0),
                    targetDate = if (obj.isNull("targetDate")) null else obj.optLong("targetDate"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
            added++
        }
        return added
    }
}
