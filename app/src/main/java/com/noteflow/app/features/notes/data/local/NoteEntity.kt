package com.noteflow.app.features.notes.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.noteflow.app.features.notes.domain.model.Note

@Entity(
    tableName = "notes",
    indices = [Index(value = ["dailyDate"], unique = true)]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val dailyDate: String? = null,
    val archivedAt: Long? = null
) {
    fun toDomain(): Note = Note(
        id = id,
        title = title,
        content = content,
        createdAt = createdAt,
        updatedAt = updatedAt,
        dailyDate = dailyDate,
        archivedAt = archivedAt
    )

    companion object {
        fun fromDomain(note: Note): NoteEntity = NoteEntity(
            id = note.id,
            title = note.title,
            content = note.content,
            createdAt = if (note.createdAt == 0L) System.currentTimeMillis() else note.createdAt,
            updatedAt = System.currentTimeMillis(),
            dailyDate = note.dailyDate,
            archivedAt = note.archivedAt
        )
    }
}
