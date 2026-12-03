package com.noteflow.app.features.notes.data.repository

import com.noteflow.app.features.notes.data.local.NoteDao
import com.noteflow.app.features.notes.data.local.NoteEntity
import com.noteflow.app.features.notes.data.local.NoteLinkEntity
import com.noteflow.app.features.habits.domain.HabitNoteBlock
import com.noteflow.app.features.notes.domain.DailyNoteDates
import com.noteflow.app.features.notes.domain.NoteLinkExtractor
import com.noteflow.app.features.notes.presentation.templates.MarkdownTemplates
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.tags.domain.TagExtractor
import com.noteflow.app.features.tags.domain.repository.TagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteRepository @Inject constructor(
    private val noteDao: NoteDao,
    private val tagRepository: TagRepository
) {
    /** كل الملاحظات غير المؤرشفة — الأرشيف له شاشته لوحده. */
    fun getAllNotes(): Flow<List<Note>> =
        noteDao.getAllNotes().map { entities ->
            entities.filter { it.archivedAt == null }.map { it.toDomain() }
        }

    fun getArchivedNotes(): Flow<List<Note>> =
        noteDao.getArchivedNotes().map { entities ->
            entities.map { it.toDomain() }
        }

    suspend fun archiveNote(id: Long) = noteDao.setArchived(id, System.currentTimeMillis())

    suspend fun restoreNote(id: Long) = noteDao.setArchived(id, null)

    fun searchNotes(query: String): Flow<List<Note>> =
        noteDao.searchNotes(query).map { entities ->
            entities.map { it.toDomain() }
        }

    suspend fun getNoteById(id: Long): Note? =
        noteDao.getNoteById(id)?.toDomain()

    /**
     * بيحفظ الملاحظة وبيزامن التاجات المستخرجة من العنوان والمحتوى.
     * التاجات كانت بتتقرا من النص في TagExtractor بس محدش كان بينادي عليها،
     * فلوحة التاجات والفلترة مكانوش بيشتغلوا تلقائي.
     */
    suspend fun saveNote(note: Note): Long {
        val insertedId = noteDao.insertNote(NoteEntity.fromDomain(note))
        val effectiveId = if (note.id > 0L) note.id else insertedId
        if (effectiveId > 0L) {
            val tags = TagExtractor.extractTags(note.title + "\n" + note.content)
            tagRepository.syncTagsForNote(effectiveId, tags)
            syncLinks(effectiveId, note.content)
        }
        return insertedId
    }

    suspend fun deleteNote(note: Note) =
        noteDao.deleteNote(NoteEntity.fromDomain(note))

    /**
     * بيفتح ملاحظة اليوم لو موجودة، وإلا بينشئها من قالب «يوميات» بتاريخ اليوم.
     * لو فيه ملاحظة قديمة بنفس العنوان بس مش مربوطة بتاريخ، بيربطها بدل ما يعمل نسخة تانية.
     */
    suspend fun getOrCreateDailyNote(dateKey: String): Long {
        noteDao.getNoteByDailyDate(dateKey)?.let { return it.id }
        val title = DailyNoteDates.titleOf(dateKey)
        noteDao.getNoteByTitle(title)?.let { existing ->
            noteDao.setDailyDate(existing.id, dateKey)
            return existing.id
        }
        val template = MarkdownTemplates.byId(MarkdownTemplates.DAILY_TEMPLATE_ID)
            ?: return 0L
        val content = MarkdownTemplates.render(template, DailyNoteDates.labelOf(dateKey))
        return saveNote(Note(title = title, content = content, dailyDate = dateKey))
    }

    /**
     * بيحدّث سطر العادات جوه ملاحظة اليوم لو موجودة، من غير ما يلمس باقي النص.
     */
    suspend fun applyHabitSummary(dateKey: String, completedNames: List<String>) {
        val note = noteDao.getNoteByDailyDate(dateKey)?.toDomain() ?: return
        val updated = HabitNoteBlock.render(note.content, completedNames, DailyNoteDates.labelOf(dateKey))
        if (updated != note.content) saveNote(note.copy(content = updated))
    }

    suspend fun findDailyNote(dateKey: String): Note? =
        noteDao.getNoteByDailyDate(dateKey)?.toDomain()

    /** بيحدّث صفوف الروابط للملاحظة: بيمسح القديم ويكتب اللي في النص الحالي. */
    suspend fun syncLinks(noteId: Long, content: String) {
        noteDao.deleteLinksFor(noteId)
        val links = NoteLinkExtractor.extract(content).map { title ->
            NoteLinkEntity(sourceNoteId = noteId, targetTitle = title.lowercase())
        }
        if (links.isNotEmpty()) noteDao.insertLinks(links)
    }

    fun getBacklinks(noteTitle: String, noteId: Long): Flow<List<Note>> =
        noteDao.getBacklinks(NoteLinkExtractor.normalize(noteTitle).lowercase(), noteId).map { entities ->
            entities.map { it.toDomain() }
        }
}
