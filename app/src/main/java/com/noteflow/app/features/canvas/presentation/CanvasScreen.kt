package com.noteflow.app.features.canvas.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.features.canvas.data.repository.CanvasRepository
import com.noteflow.app.features.canvas.domain.CanvasGeometry
import com.noteflow.app.features.canvas.domain.CanvasNode
import com.noteflow.app.features.canvas.domain.CanvasPoint
import com.noteflow.app.features.canvas.domain.CanvasRect
import kotlin.math.roundToInt

private val BgColor = Color(0xFF131313)
private val SurfaceHigh = Color(0xFF1E1E1E)
private val GridColor = Color(0xFF262626)
private val OnSurfaceVariant = Color(0xFF9E9E9E)
private val AccentColor = Color(0xFF8AB4F8)
private val PrimaryColor = Color(0xFFD0BCFF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanvasScreen(
    onBack: () -> Unit,
    viewModel: CanvasViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val notes by viewModel.availableNotes.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbar.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = BgColor,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(state.title.ifBlank { "اللوحة" }, color = Color.White, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.toggleConnectMode()
                    }) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "ربط كارتين",
                            tint = if (state.connectMode) AccentColor else Color.White
                        )
                    }
                    IconButton(onClick = {
                        viewModel.refreshNotes()
                        showPicker = true
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "إضافة ملاحظة", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgColor)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(BgColor)
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        if (zoom != 1f) {
                            viewModel.zoom(zoom, CanvasPoint(centroid.x, centroid.y))
                        }
                        if (pan != Offset.Zero) {
                            viewModel.pan(pan.x, pan.y)
                        }
                    }
                }
        ) {
            CanvasGrid(state.viewport.scale, state.viewport.offsetX, state.viewport.offsetY)

            CanvasEdges(state.nodes, state.edges, state.viewport.scale, state.viewport.offsetX, state.viewport.offsetY)

            state.nodes.forEach { node ->
                CanvasCard(
                    node = node,
                    title = state.titles[node.id] ?: "",
                    scale = state.viewport.scale,
                    offsetX = state.viewport.offsetX,
                    offsetY = state.viewport.offsetY,
                    highlighted = state.pendingFromItemId == node.id,
                    onDrag = { dx, dy -> viewModel.dragItem(node.id, dx, dy) },
                    onDragEnd = { viewModel.dropItem(node.id) },
                    onTap = { viewModel.onItemTapped(node.id) },
                    onLongPress = { viewModel.deleteItem(node.id) }
                )
            }

            if (state.nodes.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("اللوحة فاضية", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "اضغط + واختار ملاحظة تحطها هنا",
                        color = OnSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            }

            if (state.connectMode) {
                Text(
                    text = if (state.pendingFromItemId == null) "اختار الكارت الأول"
                    else "اختار الكارت التاني",
                    color = AccentColor,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceHigh)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }

    if (showPicker) {
        AddNoteDialog(
            notes = notes,
            onDismiss = { showPicker = false },
            onPick = { id ->
                viewModel.addNote(id)
                showPicker = false
            }
        )
    }
}

@Composable
private fun CanvasGrid(scale: Float, offsetX: Float, offsetY: Float) {
    val step = with(LocalDensity.current) { (CanvasGeometry.GRID * scale).dp }
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        if (step.value < 6f) return@Canvas
        val stepPx = step.toPx()
        val startX = offsetX % stepPx
        val startY = offsetY % stepPx
        var x = startX
        while (x < size.width) {
            drawLine(GridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += stepPx
        }
        var y = startY
        while (y < size.height) {
            drawLine(GridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += stepPx
        }
    }
}

@Composable
private fun CanvasEdges(
    nodes: List<CanvasNode>,
    edges: List<com.noteflow.app.features.canvas.data.local.CanvasEdgeEntity>,
    scale: Float,
    offsetX: Float,
    offsetY: Float
) {
    val byId = nodes.associateBy { it.id }
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        edges.forEach { edge ->
            val from = byId[edge.fromItemId] ?: return@forEach
            val to = byId[edge.toItemId] ?: return@forEach
            val (a, b) = CanvasGeometry.anchors(from.rect, to.rect)
            drawLine(
                color = AccentColor.copy(alpha = 0.6f),
                start = Offset(a.x * scale + offsetX, a.y * scale + offsetY),
                end = Offset(b.x * scale + offsetX, b.y * scale + offsetY),
                strokeWidth = 2f * scale
            )
        }
    }
}

@Composable
private fun CanvasCard(
    node: CanvasNode,
    title: String,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    highlighted: Boolean,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val density = LocalDensity.current
    val widthDp = with(density) { (node.rect.width * scale).toDp() }
    val heightDp = with(density) { (node.rect.height * scale).toDp() }
    val left = (node.rect.x * scale + offsetX).roundToInt()
    val top = (node.rect.y * scale + offsetY).roundToInt()

    Box(
        modifier = Modifier
            .offset { IntOffset(left, top) }
            .size(widthDp, heightDp)
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceHigh)
            .border(
                width = if (highlighted) 2.dp else 1.dp,
                color = if (highlighted) AccentColor else Color(0xFF2A2A2A),
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(node.id, scale) {
                detectDragGestures(
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd
                ) { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x / scale, dragAmount.y / scale)
                }
            }
            .clickable(onClick = onTap)
            .padding(14.dp)
    ) {
        Column {
            Text(
                text = title.ifBlank { "ملاحظة" },
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "اضغط مطوّل عشان تشيلها",
                color = OnSurfaceVariant,
                fontSize = 11.sp,
                modifier = Modifier.clickable(onClick = onLongPress)
            )
        }
    }
}

@Composable
private fun AddNoteDialog(
    notes: List<com.noteflow.app.features.canvas.data.local.CanvasNoteTitle>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        title = { Text("اختار ملاحظة", color = Color.White, fontSize = 16.sp) },
        text = {
            if (notes.isEmpty()) {
                Text("مفيش ملاحظات لسه", color = OnSurfaceVariant, fontSize = 13.sp)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(notes) { note ->
                        Text(
                            text = note.title,
                            color = Color.White,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPick(note.noteId) }
                                .padding(vertical = 10.dp, horizontal = 6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = OnSurfaceVariant) }
        }
    )
}
