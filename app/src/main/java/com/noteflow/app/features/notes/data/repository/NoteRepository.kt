package com.noteflow.app.features.notes.data.repository

import com.noteflow.app.features.notes.data.local.NoteDao
import com.noteflow.app.features.notes.data.local.NoteEntity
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
    fun getAllNotes(): Flow<List<Note>> =
        noteDao.getAllNotes().map { entities ->
            entities.map { it.toDomain() }
        }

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
        }
        return insertedId
    }

    suspend fun deleteNote(note: Note) =
        noteDao.deleteNote(NoteEntity.fromDomain(note))

    fun getBacklinks(noteTitle: String, noteId: Long): Flow<List<Note>> =
        noteDao.getBacklinks(noteTitle, noteId).map { entities ->
            entities.map { it.toDomain() }
        }
}
