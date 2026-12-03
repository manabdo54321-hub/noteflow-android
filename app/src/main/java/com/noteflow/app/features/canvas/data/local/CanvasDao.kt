package com.noteflow.app.features.canvas.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** صف عنوان ملاحظة لعرضه على الكارت. */
data class CanvasNoteTitle(val noteId: Long, val title: String)

@Dao
interface CanvasDao {

    @Query("SELECT * FROM canvases ORDER BY updatedAt DESC")
    fun observeCanvases(): Flow<List<CanvasEntity>>

    @Query("SELECT * FROM canvases WHERE id = :id")
    suspend fun getCanvas(id: Long): CanvasEntity?

    @Query("SELECT * FROM canvases ORDER BY updatedAt DESC LIMIT 1")
    suspend fun latestCanvas(): CanvasEntity?

    @Insert
    suspend fun insertCanvas(canvas: CanvasEntity): Long

    @Query("UPDATE canvases SET title = :title, updatedAt = :now WHERE id = :id")
    suspend fun renameCanvas(id: Long, title: String, now: Long)

    @Query("UPDATE canvases SET updatedAt = :now WHERE id = :id")
    suspend fun touchCanvas(id: Long, now: Long)

    @Query("DELETE FROM canvases WHERE id = :id")
    suspend fun deleteCanvas(id: Long)

    @Query("SELECT * FROM canvas_items WHERE canvasId = :canvasId ORDER BY zIndex, id")
    fun observeItems(canvasId: Long): Flow<List<CanvasItemEntity>>

    @Query("SELECT * FROM canvas_items WHERE canvasId = :canvasId ORDER BY zIndex, id")
    suspend fun items(canvasId: Long): List<CanvasItemEntity>

    @Insert
    suspend fun insertItem(item: CanvasItemEntity): Long

    @Query("UPDATE canvas_items SET x = :x, y = :y WHERE id = :id")
    suspend fun moveItem(id: Long, x: Float, y: Float)

    @Query("UPDATE canvas_items SET width = :width, height = :height WHERE id = :id")
    suspend fun resizeItem(id: Long, width: Float, height: Float)
    @Query("UPDATE canvas_items SET color = :color WHERE id = :id")
    suspend fun setItemColor(id: Long, color: String?)

    @Query("UPDATE canvas_items SET zIndex = :zIndex WHERE id = :id")
    suspend fun setItemZ(id: Long, zIndex: Int)

    @Query("DELETE FROM canvas_items WHERE id = :id")
    suspend fun deleteItem(id: Long)

    @Query("SELECT COUNT(*) FROM canvas_items WHERE canvasId = :canvasId AND noteId = :noteId")
    suspend fun itemCountForNote(canvasId: Long, noteId: Long): Int

    @Query("SELECT MAX(zIndex) FROM canvas_items WHERE canvasId = :canvasId")
    suspend fun maxZ(canvasId: Long): Int?

    @Query("SELECT * FROM canvas_edges WHERE canvasId = :canvasId ORDER BY id")
    fun observeEdges(canvasId: Long): Flow<List<CanvasEdgeEntity>>

    @Query("SELECT * FROM canvas_edges WHERE canvasId = :canvasId ORDER BY id")
    suspend fun edges(canvasId: Long): List<CanvasEdgeEntity>

    @Query(
        "SELECT COUNT(*) FROM canvas_edges WHERE fromItemId = :fromItemId AND toItemId = :toItemId"
    )
    suspend fun edgeCount(fromItemId: Long, toItemId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEdge(edge: CanvasEdgeEntity): Long

    @Query("DELETE FROM canvas_edges WHERE fromItemId = :itemId OR toItemId = :itemId")
    suspend fun deleteEdgesForItem(itemId: Long)

    @Query(
        "SELECT n.id AS noteId, n.title AS title FROM notes n " +
            "INNER JOIN canvas_items i ON i.noteId = n.id WHERE i.canvasId = :canvasId"
    )
    suspend fun noteTitles(canvasId: Long): List<CanvasNoteTitle>

    @Query("SELECT id AS noteId, title AS title FROM notes ORDER BY id DESC")
    suspend fun allNotes(): List<CanvasNoteTitle>
}
