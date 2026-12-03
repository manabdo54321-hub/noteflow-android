package com.noteflow.app.features.canvas.data.repository

import com.noteflow.app.features.canvas.data.local.CanvasDao
import com.noteflow.app.features.canvas.data.local.CanvasEdgeEntity
import com.noteflow.app.features.canvas.data.local.CanvasEntity
import com.noteflow.app.features.canvas.data.local.CanvasItemEntity
import com.noteflow.app.features.canvas.data.local.CanvasNoteTitle
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** الوصول لبيانات اللوحات. */
@Singleton
class CanvasRepository @Inject constructor(
    private val dao: CanvasDao
) {

    companion object {
        const val DEFAULT_ITEM_WIDTH = 168f
        const val DEFAULT_ITEM_HEIGHT = 88f
        const val FIRST_ITEM_X = 96f
        const val FIRST_ITEM_Y = 96f
        const val CASCADE_STEP = 40f
    }

    fun canvases(): Flow<List<CanvasEntity>> = dao.observeCanvases()

    suspend fun canvas(id: Long): CanvasEntity? = dao.getCanvas(id)

    /** بيرجّع لوحة موجودة أو بيعمل واحدة جديدة. */
    suspend fun defaultCanvas(now: Long = System.currentTimeMillis()): Long {
        val existing = dao.latestCanvas()
        if (existing != null) return existing.id
        return dao.insertCanvas(CanvasEntity(title = "لوحتي", createdAt = now, updatedAt = now))
    }

    suspend fun createCanvas(title: String, now: Long = System.currentTimeMillis()): Long {
        val clean = title.trim().ifBlank { "لوحة جديدة" }
        return dao.insertCanvas(CanvasEntity(title = clean, createdAt = now, updatedAt = now))
    }

    suspend fun renameCanvas(id: Long, title: String, now: Long = System.currentTimeMillis()) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        dao.renameCanvas(id, clean, now)
    }

    fun items(canvasId: Long): Flow<List<CanvasItemEntity>> = dao.observeItems(canvasId)

    fun edges(canvasId: Long): Flow<List<CanvasEdgeEntity>> = dao.observeEdges(canvasId)

    suspend fun noteTitles(canvasId: Long): List<CanvasNoteTitle> = dao.noteTitles(canvasId)

    suspend fun allNotes(): List<CanvasNoteTitle> = dao.allNotes()

    /**
     * بيضيف ملاحظة على اللوحة. بيرجّع false لو الملاحظة موجودة أصلًا على اللوحة.
     */
    suspend fun addNote(
        canvasId: Long,
        noteId: Long,
        x: Float = FIRST_ITEM_X,
        y: Float = FIRST_ITEM_Y,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        if (dao.itemCountForNote(canvasId, noteId) > 0) return false
        val z = (dao.maxZ(canvasId) ?: -1) + 1
        // مسافات مضغوطة: كل كارت جديد بيتزحف خطوة صغيرة، ومش بيركب على اللي قبله.
        val step = z.coerceAtLeast(0) * CASCADE_STEP
        dao.insertItem(
            CanvasItemEntity(
                canvasId = canvasId,
                noteId = noteId,
                x = x + step,
                y = y + step,
                width = DEFAULT_ITEM_WIDTH,
                height = DEFAULT_ITEM_HEIGHT,
                color = com.noteflow.app.features.canvas.domain.CanvasPalette.keyForIndex(z),
                zIndex = z
            )
        )
        dao.touchCanvas(canvasId, now)
        return true
    }

    suspend fun moveItem(itemId: Long, x: Float, y: Float) = dao.moveItem(itemId, x, y)

    suspend fun resizeItem(itemId: Long, width: Float, height: Float) =
        dao.resizeItem(itemId, width, height)

    /** لون الكارت (واحد من ألوان اللوحة الجاهزة، أو null للون الافتراضي). */
    suspend fun setItemColor(itemId: Long, color: String?) = dao.setItemColor(itemId, color)

    suspend fun bringToFront(canvasId: Long, itemId: Long) {
        val z = (dao.maxZ(canvasId) ?: 0) + 1
        dao.setItemZ(itemId, z)
    }

    suspend fun deleteItem(itemId: Long) {
        dao.deleteEdgesForItem(itemId)
        dao.deleteItem(itemId)
    }

    /**
     * بيربط كارتين. بيرجّع false لو الكارتين نفس الحاجة أو الخط موجود.
     */
    suspend fun connect(
        canvasId: Long,
        fromItemId: Long,
        toItemId: Long,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        if (fromItemId == toItemId) return false
        if (dao.edgeCount(fromItemId, toItemId) > 0) return false
        dao.insertEdge(
            CanvasEdgeEntity(
                canvasId = canvasId,
                fromItemId = fromItemId,
                toItemId = toItemId
            )
        )
        dao.touchCanvas(canvasId, now)
        return true
    }
}
