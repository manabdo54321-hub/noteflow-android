package com.noteflow.app.features.canvas.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.canvas.data.local.CanvasEdgeEntity
import com.noteflow.app.features.canvas.data.local.CanvasNoteTitle
import com.noteflow.app.features.canvas.data.repository.CanvasRepository
import com.noteflow.app.features.canvas.domain.CanvasGeometry
import com.noteflow.app.features.canvas.domain.CanvasNode
import com.noteflow.app.features.canvas.domain.CanvasPoint
import com.noteflow.app.features.canvas.domain.CanvasRect
import com.noteflow.app.features.canvas.domain.CanvasViewport
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CanvasViewModel @Inject constructor(
    private val repository: CanvasRepository
) : ViewModel() {

    data class CanvasUiState(
        val canvasId: Long = 0L,
        val title: String = "",
        val nodes: List<CanvasNode> = emptyList(),
        val titles: Map<Long, String> = emptyMap(),
        val edges: List<CanvasEdgeEntity> = emptyList(),
        val viewport: CanvasViewport = CanvasViewport(),
        val connectMode: Boolean = false,
        val pendingFromItemId: Long? = null,
        val message: String? = null,
        /** الكارت المختار (بيتعرض بإطار + مقبض تكبير). */
        val selectedId: Long? = null,
        /** ألوان الكروت: itemId -> hex. */
        val colors: Map<Long, String> = emptyMap(),
        val canUndo: Boolean = false,
        val canRedo: Boolean = false
    )

    private val _state = MutableStateFlow(CanvasUiState())
    val state: StateFlow<CanvasUiState> = _state.asStateFlow()

    private val _availableNotes = MutableStateFlow<List<CanvasNoteTitle>>(emptyList())
    val availableNotes: StateFlow<List<CanvasNoteTitle>> = _availableNotes.asStateFlow()

    init {
        viewModelScope.launch {
            val id = repository.defaultCanvas()
            _state.value = _state.value.copy(canvasId = id, title = repository.canvas(id)?.title.orEmpty())
            repository.items(id).combine(repository.edges(id)) { items, edges -> items to edges }
                .collect { (items, edges) ->
                    _state.value = _state.value.copy(
                        nodes = items.map {
                            CanvasNode(
                                id = it.id,
                                rect = CanvasRect(it.x, it.y, it.width, it.height),
                                zIndex = it.zIndex
                            )
                        },
                        colors = items.mapNotNull { item -> item.color?.let { item.id to it } }.toMap(),
                        edges = edges
                    )
                }
        }
        viewModelScope.launch {
            _state.collect { s ->
                if (s.canvasId != 0L) {
                    val titles = repository.noteTitles(s.canvasId).associate { it.noteId to it.title }
                    if (titles != _state.value.titles) {
                        _state.value = _state.value.copy(titles = titles)
                    }
                }
            }
        }
    }

    fun refreshNotes() {
        viewModelScope.launch { _availableNotes.value = repository.allNotes() }
    }

    fun addNote(noteId: Long) {
        val s = _state.value
        if (s.canvasId == 0L) return
        viewModelScope.launch {
            val added = repository.addNote(
                s.canvasId,
                noteId,
                x = CanvasGeometry.snap(CanvasRepository.FIRST_ITEM_X),
                y = CanvasGeometry.snap(CanvasRepository.FIRST_ITEM_Y)
            )
            if (!added) _state.value = _state.value.copy(message = "الملاحظة موجودة على اللوحة")
        }
    }

    fun pan(dx: Float, dy: Float) {
        _state.value = _state.value.copy(viewport = _state.value.viewport.pannedBy(dx, dy))
    }

    fun zoom(factor: Float, focus: CanvasPoint) {
        _state.value = _state.value.copy(viewport = _state.value.viewport.zoomedBy(factor, focus))
    }

    fun dragItem(itemId: Long, dx: Float, dy: Float) {
        _state.value = _state.value.copy(
            nodes = _state.value.nodes.map { node ->
                if (node.id == itemId) {
                    node.copy(rect = CanvasGeometry.movedBy(node.rect, dx, dy))
                } else {
                    node
                }
            }
        )
    }

    fun dropItem(itemId: Long) {
        val node = _state.value.nodes.firstOrNull { it.id == itemId } ?: return
        viewModelScope.launch { repository.moveItem(itemId, node.rect.x, node.rect.y) }
    }

    fun toggleConnectMode() {
        _state.value = _state.value.copy(
            connectMode = !_state.value.connectMode,
            pendingFromItemId = null
        )
    }

    fun onItemTapped(itemId: Long) {
        val s = _state.value
        if (!s.connectMode) return
        val from = s.pendingFromItemId
        if (from == null) {
            _state.value = s.copy(pendingFromItemId = itemId)
            return
        }
        if (from == itemId) {
            _state.value = s.copy(pendingFromItemId = null)
            return
        }
        viewModelScope.launch {
            val ok = repository.connect(s.canvasId, from, itemId)
            _state.value = _state.value.copy(
                pendingFromItemId = null,
                message = if (ok) null else "الخط موجود بالفعل"
            )
        }
    }

    fun deleteItem(itemId: Long) {
        viewModelScope.launch { repository.deleteItem(itemId) }
    }

    // ── اختيار + تكبير + تراجع ──────────────────────────────
    private val undoStack = ArrayDeque<List<CanvasNode>>()
    private val redoStack = ArrayDeque<List<CanvasNode>>()

    fun selectItem(itemId: Long?) {
        _state.value = _state.value.copy(selectedId = if (_state.value.selectedId == itemId) null else itemId)
    }

    /** بناخد صورة من المواضع قبل أي سحب، عشان التراجع يرجّع خطوة كاملة مش حركة بكسل. */
    fun beginChange() {
        undoStack.addLast(_state.value.nodes)
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()
        _state.value = _state.value.copy(canUndo = true, canRedo = false)
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_state.value.nodes)
        _state.value = _state.value.copy(
            nodes = prev,
            canUndo = undoStack.isNotEmpty(),
            canRedo = true
        )
        persistPositions(prev)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_state.value.nodes)
        _state.value = _state.value.copy(
            nodes = next,
            canUndo = true,
            canRedo = redoStack.isNotEmpty()
        )
        persistPositions(next)
    }

    private fun persistPositions(nodes: List<CanvasNode>) {
        viewModelScope.launch {
            nodes.forEach { repository.moveItem(it.id, it.rect.x, it.rect.y) }
        }
    }

    fun setColor(itemId: Long, color: String?) {
        beginChange()
        _state.value = _state.value.copy(
            colors = if (color == null) _state.value.colors - itemId
            else _state.value.colors + (itemId to color)
        )
        viewModelScope.launch { repository.setItemColor(itemId, color) }
    }

    fun resizeItem(itemId: Long, width: Float, height: Float, persist: Boolean) {
        _state.value = _state.value.copy(
            nodes = _state.value.nodes.map { node ->
                if (node.id == itemId) node.copy(rect = CanvasGeometry.resized(node.rect, width, height))
                else node
            }
        )
        if (persist) {
            val node = _state.value.nodes.firstOrNull { it.id == itemId } ?: return
            viewModelScope.launch { repository.resizeItem(itemId, node.rect.width, node.rect.height) }
        }
    }

    fun zoomByStep(zoomIn: Boolean) {
        val s = _state.value
        val focus = CanvasPoint(s.viewport.offsetX + 540f, s.viewport.offsetY + 900f)
        val factor = if (zoomIn) 1.25f else 0.8f
        _state.value = s.copy(viewport = s.viewport.zoomedBy(factor, focus))
    }

    fun resetView() {
        _state.value = _state.value.copy(viewport = CanvasViewport())
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
