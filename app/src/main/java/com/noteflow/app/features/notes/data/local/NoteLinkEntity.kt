package com.noteflow.app.features.notes.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * صف واحد لكل رابط [[عنوان]] في ملاحظة.
 * targetTitle مخزّن بحروف صغيرة وبمسافات موحّدة، والمقارنة بتحصل على نفس الشكل.
 */
@Entity(
    tableName = "note_links",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceNoteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sourceNoteId"]),
        Index(value = ["sourceNoteId", "targetTitle"], unique = true),
        Index(value = ["targetTitle"])
    ]
)
data class NoteLinkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sourceNoteId: Long,
    val targetTitle: String
)
