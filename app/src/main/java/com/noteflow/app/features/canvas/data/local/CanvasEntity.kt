package com.noteflow.app.features.canvas.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.noteflow.app.features.notes.data.local.NoteEntity

/** لوحة واحدة. */
@Entity(tableName = "canvases")
data class CanvasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long
)

/** كارت ملاحظة على اللوحة. */
@Entity(
    tableName = "canvas_items",
    foreignKeys = [
        ForeignKey(
            entity = CanvasEntity::class,
            parentColumns = ["id"],
            childColumns = ["canvasId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("canvasId"), Index("noteId")]
)
data class CanvasItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val canvasId: Long,
    val noteId: Long,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val color: String? = null,
    val zIndex: Int = 0
)

/** خط بين كارتين. */
@Entity(
    tableName = "canvas_edges",
    foreignKeys = [
        ForeignKey(
            entity = CanvasEntity::class,
            parentColumns = ["id"],
            childColumns = ["canvasId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CanvasItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["fromItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CanvasItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["toItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("canvasId"),
        Index("fromItemId"),
        Index("toItemId"),
        Index(value = ["fromItemId", "toItemId"], unique = true)
    ]
)
data class CanvasEdgeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val canvasId: Long,
    val fromItemId: Long,
    val toItemId: Long,
    val color: String? = null
)
