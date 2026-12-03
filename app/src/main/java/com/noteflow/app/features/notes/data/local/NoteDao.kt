package com.noteflow.app.features.notes.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun getAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE archivedAt IS NOT NULL ORDER BY archivedAt DESC")
    fun getArchivedNotes(): Flow<List<NoteEntity>>

    @Query("UPDATE notes SET archivedAt = :archivedAt WHERE id = :id")
    suspend fun setArchived(id: Long, archivedAt: Long?)

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteById(id: Long): NoteEntity?

    @Query("SELECT * FROM notes WHERE dailyDate = :dailyDate LIMIT 1")
    suspend fun getNoteByDailyDate(dailyDate: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE title = :title LIMIT 1")
    suspend fun getNoteByTitle(title: String): NoteEntity?

    @Query("UPDATE notes SET dailyDate = :dailyDate WHERE id = :id")
    suspend fun setDailyDate(id: Long, dailyDate: String)

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%'")
    fun searchNotes(query: String): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Query(
        "SELECT * FROM notes WHERE id IN " +
            "(SELECT sourceNoteId FROM note_links WHERE targetTitle = :normalizedTitle) " +
            "AND id != :noteId ORDER BY updatedAt DESC"
    )
    fun getBacklinks(normalizedTitle: String, noteId: Long): Flow<List<NoteEntity>>

    @Query("DELETE FROM note_links WHERE sourceNoteId = :noteId")
    suspend fun deleteLinksFor(noteId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLinks(links: List<NoteLinkEntity>)

    @Query("SELECT targetTitle FROM note_links WHERE sourceNoteId = :noteId ORDER BY targetTitle")
    suspend fun getLinkTargets(noteId: Long): List<String>
}
