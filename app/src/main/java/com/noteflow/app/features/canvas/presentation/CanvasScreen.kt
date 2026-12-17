package com.noteflow.app.features.canvas.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.features.canvas.data.local.CanvasEdgeEntity
import com.noteflow.app.features.canvas.data.local.CanvasNoteTitle
import com.noteflow.app.features.canvas.domain.CanvasGeometry
import com.noteflow.app.features.canvas.domain.CanvasNode
import com.noteflow.app.features.canvas.domain.CanvasPalette
import com.noteflow.app.features.canvas.domain.CanvasPoint
import kotlin.math.roundToInt

private val BgColor = Color(0xFF101012)
private val GridColor = Color(0xFF202024)
private val SnapColor = Color(0xFF4FD1B5)
private val OnSurfaceVariant = Color(0xFF9E9E9E)
private val AccentColor = Color(0xFF8A70FF)
private val PanelColor = Color(0xFF1C1B20)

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
    var draggingId by remember { mutableStateOf<Long?>(null) }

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
            CanvasTopBar(
                title = state.title,
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                connectMode = state.connectMode,
                onBack = onBack,
                onUndo = { viewModel.undo() },
                onRedo = { viewModel.redo() },
                onToggleConnect = { viewModel.toggleConnectMode() },
                onAdd = {
                    viewModel.refreshNotes()
                    showPicker = true
                }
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
                        if (zoom != 1f) viewModel.zoom(zoom, CanvasPoint(centroid.x, centroid.y))
                        if (pan != Offset.Zero) viewModel.pan(pan.x, pan.y)
                    }
                }
        ) {
            CanvasGrid(state.viewport.scale, state.viewport.offsetX, state.viewport.offsetY)

            CanvasEdges(
                nodes = state.nodes,
                edges = state.edges,
                scale = state.viewport.scale,
                offsetX = state.viewport.offsetX,
                offsetY = state.viewport.offsetY,
                highlightedId = state.selectedId ?: state.pendingFromItemId
            )

            state.nodes.forEach { node ->
                CanvasCard(
                    node = node,
                    title = state.titles[node.id] ?: "",
                    colorKey = state.colors[node.id],
                    scale = state.viewport.scale,
                    offsetX = state.viewport.offsetX,
                    offsetY = state.viewport.offsetY,
                    selected = state.selectedId == node.id,
                    highlighted = state.pendingFromItemId == node.id,
                    onDragStart = {
                        draggingId = node.id
                        viewModel.beginChange()
                    },
                    onDrag = { dx, dy -> viewModel.dragItem(node.id, dx, dy) },
                    onDragEnd = {
                        draggingId = null
                        viewModel.dropItem(node.id)
                    },
                    onTap = {
                        if (state.connectMode) viewModel.onItemTapped(node.id)
                        else viewModel.selectItem(node.id)
                    },
                    onLongPress = { viewModel.deleteItem(node.id) },
                    onResize = { dw, dh, persist -> viewModel.resizeItem(node.id, dw, dh, persist) }
                )
            }

            if (state.nodes.isEmpty()) {
                EmptyCanvasHint(onAdd = { viewModel.refreshNotes(); showPicker = true })
            }

            ZoomControls(
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                onZoomIn = { viewModel.zoomByStep(true) },
                onZoomOut = { viewModel.zoomByStep(false) },
                onReset = { viewModel.resetView() }
            )

            if (state.selectedId != null) {
                ColorStrip(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
                    current = state.colors[state.selectedId],
                    onPick = { key -> viewModel.setColor(state.selectedId!!, key) }
                )
            }

            if (state.connectMode) {
                CanvasHint(
                    text = if (state.pendingFromItemId == null) "اختار الكارت الأول" else "اختار الكارت التاني",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                )
            }

            if (draggingId != null) {
                CanvasHint(
                    text = "بيثبت على الشبكة",
                    color = SnapColor,
                    fontSize = 11.sp,
                    corner = 10.dp,
                    padH = 10.dp,
                    padV = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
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
private fun EmptyCanvasHint(onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("الخريطة فاضية", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Text("ضيف ملاحظتين واربطهم، وهتترسم لوحدها", color = OnSurfaceVariant, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Text(
            text = "ضيف ملاحظة",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(AccentColor)
                .clickable { onAdd() }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun ZoomControls(
    modifier: Modifier = Modifier,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PanelColor)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ZoomButton("+", onZoomIn)
        Box(Modifier.width(20.dp).height(1.dp).background(Color(0xFF2E2E33)))
        ZoomButton("−", onZoomOut)
        Box(Modifier.width(20.dp).height(1.dp).background(Color(0xFF2E2E33)))
        ZoomButton("⤢", onReset)
    }
}

@Composable
private fun ZoomButton(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = Color.White,
        fontSize = 16.sp,
        modifier = Modifier
            .size(38.dp)
            .clickable { onClick() }
            .wrapContentSize(Alignment.Center)
    )
}

@Composable
private fun ColorStrip(
    modifier: Modifier = Modifier,
    current: String?,
    onPick: (String) -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(PanelColor)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CanvasPalette.colors.forEach { c ->
            val selected = c.key == current
            Box(
                modifier = Modifier
                    .size(if (selected) 26.dp else 22.dp)
                    .clip(CircleShape)
                    .background(Color(c.background))
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) Color(c.accent) else Color(0xFF3A3A40),
                        shape = CircleShape
                    )
                    .clickable { onPick(c.key) }
            )
        }
    }
}

@Composable
private fun CanvasGrid(scale: Float, offsetX: Float, offsetY: Float) {
    val step = with(LocalDensity.current) { (CanvasGeometry.GRID * scale).dp }
    Canvas(modifier = Modifier.fillMaxSize()) {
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

/** الخطوط المنحنية بين الكروت — دي اللي بتخلي اللوحة «خريطة» مش كروت متبعترة. */
@Composable
private fun CanvasEdges(
    nodes: List<CanvasNode>,
    edges: List<CanvasEdgeEntity>,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    highlightedId: Long?
) {
    val byId = nodes.associateBy { it.id }
    Canvas(modifier = Modifier.fillMaxSize()) {
        edges.forEach { edge ->
            val from = byId[edge.fromItemId] ?: return@forEach
            val to = byId[edge.toItemId] ?: return@forEach
            val (a, b) = CanvasGeometry.anchors(from.rect, to.rect)
            val start = Offset(a.x * scale + offsetX, a.y * scale + offsetY)
            val end = Offset(b.x * scale + offsetX, b.y * scale + offsetY)
            val control = CanvasGeometry.controlPoint(a, b)
            val cp = Offset(control.x * scale + offsetX, control.y * scale + offsetY)
            val active = highlightedId != null && (edge.fromItemId == highlightedId || edge.toItemId == highlightedId)
            val path = Path().apply {
                moveTo(start.x, start.y)
                quadraticBezierTo(cp.x, cp.y, end.x, end.y)
            }
            drawPath(
                path = path,
                color = if (active) Color(0xFF4FD1B5) else Color(0xFF5B54A8),
                style = Stroke(width = (if (active) 3f else 2f) * scale)
            )
        }
    }
}

@Composable
private fun CanvasCard(
    node: CanvasNode,
    title: String,
    colorKey: String?,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    selected: Boolean,
    highlighted: Boolean,
    onDragStart: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onResize: (Float, Float, Boolean) -> Unit
) {
    val density = LocalDensity.current
    val widthDp = with(density) { (node.rect.width * scale).toDp() }
    val heightDp = with(density) { (node.rect.height * scale).toDp() }
    val left = (node.rect.x * scale + offsetX).roundToInt()
    val top = (node.rect.y * scale + offsetY).roundToInt()
    val palette = CanvasPalette.byKey(colorKey) ?: CanvasPalette.colors.first()
    val borderColor = when {
        highlighted -> Color(0xFF4FD1B5)
        selected -> Color(palette.accent)
        else -> Color(0xFF2A2A30)
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(left, top) }
            .size(widthDp, heightDp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(palette.background))
            .border(width = if (selected || highlighted) 2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(14.dp))
            .pointerInput(node.id, scale) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd
                ) { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x / scale, dragAmount.y / scale)
                }
            }
            .clickable(onClick = onTap)
            .padding(10.dp)
    ) {
        Column {
            Box(
                Modifier
                    .width(18.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(palette.accent))
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = title.ifBlank { "ملاحظة" },
                color = Color.White,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "مطوّل = مسح",
                color = OnSurfaceVariant,
                fontSize = 9.sp,
                modifier = Modifier.clickable(onClick = onLongPress)
            )
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(palette.accent))
                    .pointerInput(node.id) {
                        detectDragGestures(
                            onDragStart = { onDragStart() },
                            onDragEnd = { onResize(node.rect.width, node.rect.height, true) }
                        ) { change, dragAmount ->
                            change.consume()
                            onResize(
                                node.rect.width + dragAmount.x / scale,
                                node.rect.height + dragAmount.y / scale,
                                false
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("⤡", color = Color(0xFF101012), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun AddNoteDialog(
    notes: List<CanvasNoteTitle>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelColor,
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

/** الشريط العلوي للوحة: رجوع، تراجع/إعادة، وضع الربط، إضافة ملاحظة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CanvasTopBar(
    title: String,
    canUndo: Boolean,
    canRedo: Boolean,
    connectMode: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleConnect: () -> Unit,
    onAdd: () -> Unit
) {
    TopAppBar(
        title = { Text(title.ifBlank { "اللوحة" }, color = Color.White, fontSize = 18.sp) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
        },
        actions = {
            IconButton(onClick = onUndo, enabled = canUndo) {
                Icon(
                    Icons.Default.Undo,
                    contentDescription = "تراجع",
                    tint = if (canUndo) Color.White else Color(0xFF55555A)
                )
            }
            IconButton(onClick = onRedo, enabled = canRedo) {
                Icon(
                    Icons.Default.Redo,
                    contentDescription = "إعادة",
                    tint = if (canRedo) Color.White else Color(0xFF55555A)
                )
            }
            IconButton(onClick = onToggleConnect) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = "ربط كارتين",
                    tint = if (connectMode) AccentColor else Color.White
                )
            }
            IconButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "إضافة ملاحظة", tint = Color.White)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = BgColor)
    )
}

/** رسالة صغيرة فوق اللوحة (وضع الربط / تثبيت الشبكة). */
@Composable
private fun CanvasHint(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AccentColor,
    fontSize: TextUnit = 12.sp,
    corner: Dp = 12.dp,
    padH: Dp = 14.dp,
    padV: Dp = 8.dp
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(PanelColor)
            .padding(horizontal = padH, vertical = padV)
    )
}
