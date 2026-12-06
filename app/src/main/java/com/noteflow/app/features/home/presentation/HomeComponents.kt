package com.noteflow.app.features.home.presentation

import com.noteflow.app.core.format.NfFormat
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.navigationBarsPadding
import com.noteflow.app.ui.components.ObsidianToolbar as SharedObsidianToolbar
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.features.notes.presentation.NoteViewModel
import com.noteflow.app.features.tasks.domain.model.Subtask
import com.noteflow.app.features.tasks.domain.model.SubtaskProgress
import com.noteflow.app.features.tasks.domain.model.Task
import com.noteflow.app.features.tasks.presentation.TaskViewModel
import com.noteflow.app.features.timer.presentation.TimerViewModel
import com.noteflow.app.features.smartwrite.presentation.SmartWriteViewModel
import com.noteflow.app.features.smartwrite.presentation.SmartWriteState
import com.noteflow.app.features.smartwrite.presentation.SmartWriteResult
import com.noteflow.app.features.tags.presentation.TagViewModel
import com.noteflow.app.features.tags.presentation.TagSuggestionDropdown
import com.noteflow.app.features.tags.domain.model.Tag
import com.noteflow.app.features.tags.presentation.extractCurrentTagPrefix
import java.util.Calendar

private val BgColor = Color(0xFF131313)
private val SurfaceLowest = Color(0xFF0E0E0E)
private val SurfaceColor = Color(0xFF201F1F)
private val SurfaceHigh = Color(0xFF2A2A2A)
private val PrimaryColor = Color(0xFFCABEFF)
private val AccentColor = Color(0xFF8A70FF)
private val TertiaryColor = Color(0xFF75D1FF)
private val OnSurface = Color(0xFFE5E2E1)
private val OnSurfaceVariant = Color(0xFFC8C5CD)
private val OutlineVariant = Color(0xFF47464C)

// مكونات الشاشة الرئيسية — اتفصلت من HomeScreen عشان كل Composable يفضل صغير
@Composable
internal fun AddBottomSheet(
    onDismiss: () -> Unit,
    onNewNote: () -> Unit,
    onNewTask: () -> Unit,
    onStartTimer: () -> Unit,
    onNewNote2: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)).clickable { onDismiss() })
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(Color(0xFF1C1B1B)).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(OutlineVariant))
        Spacer(modifier = Modifier.height(4.dp))
        AddSheetItem(Icons.Default.EditNote, "ملاحظة جديدة", "ابدأ كتابة فكرة جديدة", PrimaryColor) { onNewNote() }
        AddSheetItem(Icons.Default.CheckCircle, "مهمة جديدة", "أضف مهمة لقائمتك", AccentColor) { onNewTask() }
        AddSheetItem(Icons.Default.Timer, "ابدأ جلسة تركيز", "بومودورو 25 دقيقة", TertiaryColor) { onStartTimer() }
        AddSheetItem(Icons.Default.Notes, "كل الملاحظات", "تصفح ملاحظاتك", OnSurfaceVariant) { onNewNote2() }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
internal fun AddSheetItem(icon: ImageVector, title: String, subtitle: String, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(SurfaceHigh).clickable { onClick() }.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = OnSurface)
            Text(subtitle, fontSize = 12.sp, color = OnSurfaceVariant)
        }
    }
}

@Composable
internal fun HomeWritingMiniBar(tasks: List<Task>, timeLeft: Long, isRunning: Boolean, onStop: () -> Unit) {
    val activeTasks = tasks.filter { !it.isCompleted }
    val timerMinutes = (timeLeft / 1000) / 60
    val timerSeconds = (timeLeft / 1000) % 60
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(50.dp)).background(SurfaceColor.copy(alpha = 0.97f))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.clickable { onStop() }, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Check, contentDescription = null, tint = PrimaryColor, modifier = Modifier.size(14.dp))
            Text("إنهاء", fontSize = 12.sp, color = PrimaryColor, fontWeight = FontWeight.Bold)
        }
        Box(modifier = Modifier.width(1.dp).height(16.dp).background(OutlineVariant))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Bolt, contentDescription = null, tint = AccentColor.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
            Text("${activeTasks.size}", fontSize = 12.sp, color = OnSurfaceVariant)
        }
        Box(modifier = Modifier.width(1.dp).height(16.dp).background(OutlineVariant))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (isRunning) Icons.Default.Pause else Icons.Default.Timer, contentDescription = null, tint = TertiaryColor.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
            Text(NfFormat.format("%02d:%02d", timerMinutes, timerSeconds), fontSize = 12.sp, color = OnSurfaceVariant)
        }
    }
}

@Composable
internal fun HomeBottomNav(onWrite: () -> Unit, onShowAddSheet: () -> Unit, onNavigateToTasks: () -> Unit, onNavigateToSearch: () -> Unit, onNavigateToAi: () -> Unit, onNavigateToSettings: () -> Unit) {
    var fabPressed by remember { mutableStateOf(false) }
    val fabScale by animateFloatAsState(targetValue = if (fabPressed) 0.85f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "fab")
    LaunchedEffect(fabPressed) { if (fabPressed) { kotlinx.coroutines.delay(150); fabPressed = false } }
    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp), contentAlignment = Alignment.Center) {
        Row(modifier = Modifier.clip(RoundedCornerShape(50.dp)).background(Color(0xFF201F1F).copy(alpha = 0.95f)).padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(52.dp).clip(CircleShape).clickable { onNavigateToSearch() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Search, contentDescription = "بحث", tint = OnSurface.copy(alpha = 0.5f), modifier = Modifier.size(26.dp))
            }
            Box(modifier = Modifier.size(52.dp).clip(CircleShape).clickable { onNavigateToAi() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "المساعد", tint = AccentColor.copy(alpha = 0.8f), modifier = Modifier.size(26.dp))
            }
            Box(modifier = Modifier.size(60.dp).scale(fabScale).clip(CircleShape)
                .background(Brush.linearGradient(listOf(PrimaryColor, AccentColor)))
                .clickable { fabPressed = true; onShowAddSheet() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Add, contentDescription = "إضافة", tint = Color(0xFF131313), modifier = Modifier.size(28.dp))
            }
            Box(modifier = Modifier.size(52.dp).clip(CircleShape).clickable { onNavigateToTasks() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Bolt, contentDescription = "المهام", tint = OnSurface.copy(alpha = 0.5f), modifier = Modifier.size(26.dp))
            }
            Box(modifier = Modifier.size(52.dp).clip(CircleShape).clickable { onWrite() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.EditNote, contentDescription = "اكتب", tint = OnSurface.copy(alpha = 0.6f), modifier = Modifier.size(26.dp))
            }
        }
    }
}

@Composable
internal fun HomeQuickWrite(
    noteTitle: String,
    noteContent: TextFieldValue,
    onTitleChange: (String) -> Unit,
    onContentChange: (TextFieldValue) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    tagSuggestions: List<Tag> = emptyList(),
    onTagSelected: (Tag) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SurfaceLowest).padding(20.dp)) {
        BasicTextField(value = noteTitle, onValueChange = onTitleChange,
            textStyle = TextStyle(color = OnSurface, fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp, textAlign = TextAlign.Right, textDirection = TextDirection.Content),
            cursorBrush = SolidColor(PrimaryColor),
            modifier = Modifier.fillMaxWidth().onFocusChanged { onFocusChange(it.isFocused) }, singleLine = true,
            decorationBox = { inner ->
                if (noteTitle.isEmpty()) Text("✦ العنوان", color = PrimaryColor.copy(alpha = 0.25f), fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right)
                inner()
            })
        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, OutlineVariant.copy(alpha = 0.4f), Color.Transparent))))
        Spacer(modifier = Modifier.height(12.dp))
        BasicTextField(value = noteContent, onValueChange = onContentChange,
            textStyle = TextStyle(color = OnSurfaceVariant, fontSize = 15.sp, lineHeight = 26.sp, textAlign = TextAlign.Right, textDirection = TextDirection.Content),
            cursorBrush = SolidColor(PrimaryColor),
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp).onFocusChanged { onFocusChange(it.isFocused) },
            decorationBox = { inner ->
                if (noteContent.text.isEmpty()) Text("اكتب أفكارك هنا...", color = OnSurfaceVariant.copy(alpha = 0.25f), fontSize = 15.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right)
                inner()
            })
        if (tagSuggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            TagSuggestionDropdown(
                query = noteContent.text,
                suggestions = tagSuggestions,
                selectedTags = emptyList(),
                onQueryChange = { },
                onTagSelected = onTagSelected,
                onTagRemoved = { }
            )
        }
        if (noteTitle.isNotBlank() || noteContent.text.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            val wordCount = noteContent.text.trim().split(" +".toRegex()).filter { it.isNotBlank() }.size
            val charCount = noteContent.text.length
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("يحفظ تلقائياً...", fontSize = 10.sp, letterSpacing = 1.sp, color = OutlineVariant)
                Text("$wordCount كلمة | $charCount حرف", fontSize = 10.sp, color = OutlineVariant)
            }
        }
    }
}

/** وقت المهمة بالعربي: الساعة بس لو النهارده، ويوم وشهر لو يوم تاني. */
internal fun formatTaskTime(value: Long): String {
    val now = java.util.Calendar.getInstance()
    val target = java.util.Calendar.getInstance().apply { timeInMillis = value }
    val sameDay = now.get(java.util.Calendar.YEAR) == target.get(java.util.Calendar.YEAR) &&
        now.get(java.util.Calendar.DAY_OF_YEAR) == target.get(java.util.Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "h:mm a" else "d MMM h:mm a"
    return NfFormat.date(pattern, value)
}

/** سطر تفاصيل المهمة: الوقت + المدة + تقدم الخطوات الفرعية. */
internal fun taskMetaLine(task: Task, subtasks: List<Subtask>): String {
    val parts = mutableListOf<String>()
    task.dueDate?.let { parts += "⏰ " + formatTaskTime(it) }
    if (task.estimatedPomodoros > 0) parts += "≈ ${task.estimatedPomodoros * 25} دقيقة"
    SubtaskProgress.label(subtasks)?.let { parts += "☑ $it" }
    return parts.joinToString(" · ")
}

@Composable
internal fun HomeCardsRow(tasks: List<Task>, subtasksByTask: Map<Long, List<Subtask>>, timeLeft: Long, isRunning: Boolean, isWorkSession: Boolean, onToggleTask: (Task) -> Unit, onTimerToggle: () -> Unit, onTimerFullScreen: () -> Unit, onTasksFullScreen: () -> Unit) {
    val activeTasks = tasks.filter { !it.isCompleted }
    val completedTasks = tasks.filter { it.isCompleted }
    val totalTasks = tasks.size
    val completionRate = if (totalTasks == 0) 0f else completedTasks.size.toFloat() / totalTasks.toFloat()
    val totalDuration = if (isWorkSession) TimerViewModel.WORK_DURATION else TimerViewModel.BREAK_DURATION
    val timerProgress = timeLeft.toFloat() / totalDuration.toFloat()
    val timerMinutes = (timeLeft / 1000) / 60
    val timerSeconds = (timeLeft / 1000) % 60
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeTimerCard(Modifier.weight(1f), timerMinutes, timerSeconds, timerProgress, isRunning, onTimerToggle, onTimerFullScreen)
        HomeTasksCard(Modifier.weight(1f), activeTasks, completedTasks, totalTasks, completionRate, subtasksByTask, onToggleTask, onTasksFullScreen)
    }
}

@Composable
internal fun HomeTasksCard(modifier: Modifier, activeTasks: List<Task>, completedTasks: List<Task>, totalTasks: Int, completionRate: Float, subtasksByTask: Map<Long, List<Subtask>>, onToggleTask: (Task) -> Unit, onFullScreen: () -> Unit) {
    Column(modifier = modifier.clip(RoundedCornerShape(16.dp)).background(SurfaceColor).clickable { onFullScreen() }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("اليوم", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = OnSurface)
            Text("${completedTasks.size}/$totalTasks", fontSize = 10.sp, color = PrimaryColor)
        }
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(SurfaceHigh)) {
            Box(modifier = Modifier.fillMaxWidth(completionRate).height(2.dp).background(Brush.horizontalGradient(listOf(PrimaryColor, AccentColor))))
        }
        val displayTasks = (activeTasks.take(2) + completedTasks.take(1)).take(3)
        if (displayTasks.isEmpty()) Text("لا توجد مهام ✨", color = OnSurfaceVariant, fontSize = 12.sp)
        else displayTasks.forEach { task -> AnimatedTaskRow(task, subtasksByTask[task.id].orEmpty()) { onToggleTask(task) } }
    }
}

@Composable
internal fun HomeTimerCard(modifier: Modifier, timerMinutes: Long, timerSeconds: Long, timerProgress: Float, isRunning: Boolean, onTimerToggle: () -> Unit, onFullScreen: () -> Unit) {
    Column(modifier = modifier.clip(RoundedCornerShape(16.dp)).background(SurfaceColor).clickable { onFullScreen() }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("تايمر", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = OnSurface)
        Spacer(modifier = Modifier.height(4.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(modifier = Modifier.size(90.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 5.dp.toPx(); val radius = size.minDimension / 2 - strokeWidth
                    drawArc(color = SurfaceHigh, startAngle = -90f, sweepAngle = 360f, useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                        topLeft = androidx.compose.ui.geometry.Offset(strokeWidth, strokeWidth), size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2))
                    drawArc(color = TertiaryColor, startAngle = -90f, sweepAngle = 360f * timerProgress, useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                        topLeft = androidx.compose.ui.geometry.Offset(strokeWidth, strokeWidth), size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(NfFormat.format("%02d:%02d", timerMinutes, timerSeconds), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = OnSurface)
                    Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(if (isRunning) TertiaryColor.copy(alpha = 0.2f) else Color.Transparent).clickable { onTimerToggle() }, contentAlignment = Alignment.Center) {
                        Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = TertiaryColor, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun AnimatedTaskRow(task: Task, subtasks: List<Subtask> = emptyList(), onToggle: () -> Unit) {
    val meta = taskMetaLine(task, subtasks)
    Row(modifier = Modifier.fillMaxWidth().testTag("home_task_row_${task.id}"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(modifier = Modifier.size(18.dp).clip(RoundedCornerShape(4.dp))
            .background(if (task.isCompleted) PrimaryColor else Color.Transparent)
            .border(1.dp, if (task.isCompleted) Color.Transparent else OutlineVariant, RoundedCornerShape(4.dp))
            .clickable { onToggle() }, contentAlignment = Alignment.Center) {
            if (task.isCompleted) Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF1C0062), modifier = Modifier.size(11.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(task.title, fontSize = 13.sp, color = if (task.isCompleted) OnSurface.copy(alpha = 0.4f) else OnSurfaceVariant,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null, maxLines = 1)
            if (meta.isNotEmpty()) Text(meta, fontSize = 10.sp, color = OnSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1, modifier = Modifier.testTag("home_task_meta_${task.id}"))
        }
    }
}

@Composable
internal fun TimerFullScreen(timeLeft: Long, isRunning: Boolean, isWorkSession: Boolean, onToggle: () -> Unit, onClose: () -> Unit) {
    val timerMinutes = (timeLeft / 1000) / 60
    val timerSeconds = (timeLeft / 1000) % 60
    val totalDuration = if (isWorkSession) TimerViewModel.WORK_DURATION else TimerViewModel.BREAK_DURATION
    val timerProgress = timeLeft.toFloat() / totalDuration.toFloat()
    Box(modifier = Modifier.fillMaxSize().background(BgColor), contentAlignment = Alignment.Center) {
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopStart).padding(16.dp).statusBarsPadding()) {
            Icon(Icons.Default.Close, contentDescription = null, tint = OnSurfaceVariant)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(32.dp)) {
            Text(if (isWorkSession) "وقت التركيز" else "وقت الراحة", fontSize = 13.sp, letterSpacing = 2.sp, color = OnSurfaceVariant)
            Box(modifier = Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 8.dp.toPx(); val radius = size.minDimension / 2 - strokeWidth
                    drawArc(color = SurfaceHigh, startAngle = -90f, sweepAngle = 360f, useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                        topLeft = androidx.compose.ui.geometry.Offset(strokeWidth, strokeWidth), size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2))
                    drawArc(color = TertiaryColor, startAngle = -90f, sweepAngle = 360f * timerProgress, useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                        topLeft = androidx.compose.ui.geometry.Offset(strokeWidth, strokeWidth), size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2))
                }
                Text(NfFormat.format("%02d:%02d", timerMinutes, timerSeconds), fontSize = 52.sp, fontWeight = FontWeight.Bold, color = OnSurface)
            }
            Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(if (isRunning) SurfaceHigh else SurfaceColor).clickable { onToggle() }, contentAlignment = Alignment.Center) {
                Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = TertiaryColor, modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Composable
internal fun TasksFullScreen(tasks: List<Task>, subtasksByTask: Map<Long, List<Subtask>>, onToggle: (Task) -> Unit, onClose: () -> Unit) {
    val activeTasks = tasks.filter { !it.isCompleted }
    val completedTasks = tasks.filter { it.isCompleted }
    Box(modifier = Modifier.fillMaxSize().background(BgColor)) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(modifier = Modifier.statusBarsPadding())
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("المهام", fontSize = com.noteflow.app.ui.theme.NfHeading.H1, fontWeight = FontWeight.Bold, color = PrimaryColor)
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = null, tint = OnSurfaceVariant) }
            }
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeTasks.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { Text("🎉 كل المهام مكتملة!", color = OnSurfaceVariant, fontSize = 16.sp) }
                } else { activeTasks.forEach { task -> FullScreenTaskRow(task, subtasksByTask[task.id].orEmpty()) { onToggle(task) } } }
                if (completedTasks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("مكتملة", fontSize = 11.sp, letterSpacing = 2.sp, color = OutlineVariant)
                    completedTasks.take(5).forEach { task -> FullScreenTaskRow(task, subtasksByTask[task.id].orEmpty()) { onToggle(task) } }
                }
            }
        }
    }
}

@Composable
internal fun FullScreenTaskRow(task: Task, subtasks: List<Subtask> = emptyList(), onToggle: () -> Unit) {
    val meta = taskMetaLine(task, subtasks)
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SurfaceColor).padding(16.dp)
        .testTag("task_full_row_${task.id}"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(modifier = Modifier.size(24.dp).clip(CircleShape)
                .background(if (task.isCompleted) PrimaryColor else Color.Transparent)
                .border(1.5.dp, if (task.isCompleted) Color.Transparent else OutlineVariant, CircleShape)
                .clickable { onToggle() }, contentAlignment = Alignment.Center) {
                if (task.isCompleted) Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF1C0062), modifier = Modifier.size(14.dp))
            }
            Text(task.title, fontSize = 15.sp, color = if (task.isCompleted) OnSurface.copy(alpha = 0.4f) else OnSurface,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null, modifier = Modifier.weight(1f))
        }
        if (meta.isNotEmpty()) Text(meta, fontSize = 11.sp, color = OnSurfaceVariant.copy(alpha = 0.85f),
            modifier = Modifier.padding(start = 36.dp).testTag("task_full_meta_${task.id}"))
        // الخطوات الفرعية بتظهر بنفسها مش رقم بس.
        subtasks.forEach { step ->
            Row(modifier = Modifier.fillMaxWidth().padding(start = 36.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (step.isCompleted) "☑" else "☐", fontSize = 11.sp, color = if (step.isCompleted) PrimaryColor else OutlineVariant)
                Text(step.title, fontSize = 11.sp,
                    color = if (step.isCompleted) OnSurfaceVariant.copy(alpha = 0.5f) else OnSurfaceVariant,
                    textDecoration = if (step.isCompleted) TextDecoration.LineThrough else null, maxLines = 1)
            }
        }
    }
}

@Composable
internal fun HomeTopBar(greeting: String, onShowRightDrawer: () -> Unit, onShowLeftDrawer: () -> Unit, onNavigateToStats: () -> Unit, onNavigateToGraph: () -> Unit, onOpenCommandPalette: () -> Unit = {}) {
    Row(modifier = Modifier.fillMaxWidth().background(Color(0xFF1C1B1B)).statusBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onShowLeftDrawer, modifier = Modifier.testTag("home_menu")) { Icon(Icons.Default.Menu, contentDescription = "القائمة", tint = OnSurface.copy(alpha = 0.6f), modifier = Modifier.size(22.dp)) }
            IconButton(onClick = onNavigateToGraph, modifier = Modifier.testTag("home_graph")) { Icon(Icons.Default.ShowChart, contentDescription = "الجراف", tint = OnSurface.copy(alpha = 0.6f), modifier = Modifier.size(22.dp)) }
            IconButton(onClick = onOpenCommandPalette, modifier = Modifier.testTag("home_command_palette")) { Text("⌘", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = OnSurface.copy(alpha = 0.75f)) }
        }
        Row(modifier = Modifier.testTag("home_profile").clickable { onShowRightDrawer() }, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.End) {
                Text("أهلاً بيك تاني", fontSize = 10.sp, letterSpacing = 2.sp, color = OnSurface.copy(alpha = 0.5f))
                Text(greeting, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
            }
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(Brush.linearGradient(listOf(PrimaryColor, AccentColor))), contentAlignment = Alignment.Center) {
                Text("م", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1C0062))
            }
        }
    }
}

@Composable
internal fun HomeLeftDrawer(onClose: () -> Unit, onNavigateToNotes: () -> Unit, onNavigateToTasks: () -> Unit, onNavigateToTimer: () -> Unit, onNavigateToStats: () -> Unit,
    onNavigateToGraph: () -> Unit = {}, onNavigateToWorld: () -> Unit,
    onNavigateToGoals: () -> Unit = {}, onNavigateToTags: () -> Unit = {}, onNavigateToArchive: () -> Unit = {}) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onClose() })
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
    Column(modifier = Modifier.fillMaxHeight().width(280.dp).background(Color(0xFF1C1B1B)).statusBarsPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("الأدوات", fontSize = 11.sp, letterSpacing = 2.sp, color = PrimaryColor, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        DrawerItem(Icons.Default.Home, "الرئيسية") { onClose() }
        DrawerItem(Icons.Default.Notes, "الملاحظات") { onClose(); onNavigateToNotes() }
        DrawerItem(Icons.Default.CheckCircle, "المهام") { onClose(); onNavigateToTasks() }
        DrawerItem(Icons.Default.Timer, "التايمر") { onClose(); onNavigateToTimer() }
        DrawerItem(Icons.Default.BarChart, "الإحصائيات") { onClose(); onNavigateToStats() }
        DrawerItem(Icons.Default.Flag, "الأهداف") { onClose(); onNavigateToGoals() }
        SimpleDivider(color = OutlineVariant.copy(alpha = 0.3f), verticalPadding = 8)
        Text("إضافات", fontSize = 11.sp, letterSpacing = 2.sp, color = PrimaryColor, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        DrawerItem(Icons.Default.AccountTree, "خريطة الروابط", comingSoon = true) { onClose() }
        DrawerItem(Icons.Default.Tag, "الوسوم") { onClose(); onNavigateToTags() }
        DrawerItem(Icons.Default.Archive, "الأرشيف") { onClose(); onNavigateToArchive() }
        DrawerItem(Icons.Default.Forest, "عالم البناء") { onClose(); onNavigateToWorld() }
        DrawerItem(Icons.Default.FileDownload, "تصدير", comingSoon = true) { onClose() }
    }
    }
}

@Composable
internal fun HomeRightDrawer(onClose: () -> Unit, onNavigateToSettings: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onClose() })
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
    Column(modifier = Modifier.fillMaxHeight().width(280.dp).background(Color(0xFF1C1B1B)).statusBarsPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(52.dp).clip(CircleShape).background(Brush.linearGradient(listOf(PrimaryColor, AccentColor))), contentAlignment = Alignment.Center) {
                Text("م", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1C0062))
            }
            Column {
                Text("بدون حساب", fontWeight = FontWeight.Bold, color = OnSurface, fontSize = 15.sp)
                Text("كل بياناتك على الجهاز", fontSize = 12.sp, color = OnSurfaceVariant)
            }
        }
        SimpleDivider(color = OutlineVariant.copy(alpha = 0.3f), verticalPadding = 4)
        Text("الإعدادات", fontSize = 11.sp, letterSpacing = 2.sp, color = PrimaryColor, fontWeight = FontWeight.Bold)
        DrawerItem(Icons.Default.Settings, "إعدادات التطبيق") { onClose(); onNavigateToSettings() }
        DrawerItem(Icons.Default.Palette, "المظهر والألوان", comingSoon = true) { onClose() }
        DrawerItem(Icons.Default.Notifications, "الإشعارات", comingSoon = true) { onClose() }
        DrawerItem(Icons.Default.Security, "الأمان", comingSoon = true) { onClose() }
        DrawerItem(Icons.Default.Sync, "المزامنة", comingSoon = true) { onClose() }
        SimpleDivider(color = OutlineVariant.copy(alpha = 0.3f), verticalPadding = 4)
        DrawerItem(Icons.Default.Logout, "تسجيل الخروج", tint = Color(0xFFFF6B6B), comingSoon = true) { onClose() }
    }
    }
}

@Composable
internal fun DrawerItem(
    icon: ImageVector,
    label: String,
    tint: Color = OnSurfaceVariant,
    comingSoon: Boolean = false,
    onClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth().testTag("drawer_$label").clip(RoundedCornerShape(10.dp)).clickable { onClick() }.padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            label,
            color = if (tint == OnSurfaceVariant) OnSurface else tint,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        if (comingSoon) {
            // «قريبًا» بدل no-op صامت: المستخدم يفهم إن الميزة جاية.
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(PrimaryColor.copy(alpha = 0.15f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("قريبًا", color = PrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ─── AI Result Sheet ───────────────────────────────────────────────────────────

/** كارت «ملاحظة النهاردة» في الرئيسية. */
@Composable
internal fun HomeDailyNoteCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceHigh)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            Icons.Default.Today,
            contentDescription = null,
            tint = PrimaryColor,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text("ملاحظة النهاردة", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text("افتح يومياتك أو كمّلها", fontSize = 12.sp, color = OnSurfaceVariant)
        }
        Icon(
            Icons.Default.ChevronLeft,
            contentDescription = null,
            tint = OnSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** كارت «العادات» في الرئيسية. */
@Composable
internal fun HomeHabitsCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceHigh)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = PrimaryColor,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text("العادات", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text("علّم النهاردة وشوف السلسلة", fontSize = 12.sp, color = OnSurfaceVariant)
        }
        Icon(
            Icons.Default.ChevronLeft,
            contentDescription = null,
            tint = OnSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** كارت «اللوحة» في الرئيسية. */
@Composable
internal fun HomeCanvasCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceHigh)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            Icons.Default.Share,
            contentDescription = null,
            tint = PrimaryColor,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text("اللوحة", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text("رتّب ملاحظاتك ووصّل بينها", fontSize = 12.sp, color = OnSurfaceVariant)
        }
        Icon(
            Icons.Default.ChevronLeft,
            contentDescription = null,
            tint = OnSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
