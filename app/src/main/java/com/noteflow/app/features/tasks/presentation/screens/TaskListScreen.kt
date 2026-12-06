package com.noteflow.app.features.tasks.presentation.screens

import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.notes.presentation.NoteViewModel
import com.noteflow.app.features.tasks.domain.model.Recurrence
import com.noteflow.app.features.tasks.domain.model.RecurrencePlanner
import com.noteflow.app.features.tasks.domain.model.Subtask
import com.noteflow.app.features.tasks.domain.model.SubtaskProgress
import com.noteflow.app.features.tasks.domain.model.Task
import com.noteflow.app.features.tasks.domain.model.TaskSmartFilter
import com.noteflow.app.features.tasks.domain.model.TaskSmartFilterRules
import com.noteflow.app.features.tasks.domain.model.TaskPriority
import com.noteflow.app.features.tasks.domain.model.WeekDays
import com.noteflow.app.core.format.NfFormat
import com.noteflow.app.features.tasks.presentation.TaskViewModel
import com.noteflow.app.features.tags.presentation.TagViewModel
import com.noteflow.app.features.tags.domain.model.Tag

private val BgColor = Color(0xFF131313)
private val SurfaceColor = Color(0xFF1C1B1B)
private val SurfaceHigh = Color(0xFF2A2A2A)
private val PrimaryColor = Color(0xFFCABEFF)
private val AccentColor = Color(0xFF8A70FF)
private val OnSurfaceVariant = Color(0xFFC8C5CD)
private val HighPriorityColor = Color(0xFFFF6B6B)
private val MediumPriorityColor = Color(0xFFFFBA00)
private val TertiaryColor = Color(0xFF75D1FF)

@Composable
fun TaskListScreen(
    onNavigateToNote: (Long) -> Unit = {},
    taskViewModel: TaskViewModel = hiltViewModel(),
    noteViewModel: NoteViewModel = hiltViewModel(),
    tagViewModel: TagViewModel = hiltViewModel()
) {
    val tasks by taskViewModel.tasks.collectAsState()
    val subtasks by taskViewModel.subtasks.collectAsState()
    val notes by noteViewModel.notes.collectAsState()
    val allTags by tagViewModel.allTags.collectAsState()
    val selectedTagId by tagViewModel.selectedTagId.collectAsState()
    val taskIdsByTag by tagViewModel.taskIdsByTag.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    var showDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var newTitle by remember { mutableStateOf("") }
    var selectedNoteId by remember { mutableStateOf<Long?>(null) }
    var showNotePicker by remember { mutableStateOf(false) }
    var taskToDelete by remember { mutableStateOf<Task?>(null) }
    var newSubtaskTitle by remember { mutableStateOf("") }
    var newEstimate by remember { mutableStateOf(0) }
    var newRecurrence by remember { mutableStateOf(Recurrence.NONE) }
    var newDueDate by remember { mutableStateOf<Long?>(null) }
    var newWeekDaysMask by remember { mutableStateOf(0) }
    var smartFilter by remember { mutableStateOf(TaskSmartFilter.ALL) }

    val subtasksByTask = subtasks.groupBy { it.taskId }
    val now = System.currentTimeMillis()
    val allActiveTasks = tasks.filter { !it.isCompleted }
        .filter { TaskSmartFilterRules.matches(it.dueDate, smartFilter, now) }
    val activeTasks = if (selectedTagId == null) allActiveTasks
                      else allActiveTasks.filter { task -> taskIdsByTag.contains(task.id) }
    val completedTasks = tasks.filter { it.isCompleted }
    val highPriority = activeTasks.filter { it.priority == TaskPriority.HIGH }
    val routineTasks = activeTasks.filter { it.priority != TaskPriority.HIGH }

    Box(modifier = Modifier.fillMaxSize().background(BgColor)) {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 100.dp)) {
            item { TaskListHeader() }
            item { TaskListTitle(activeTasks.size) }
            item { TaskListTabs(selectedTab) { selectedTab = it } }
            item { TaskSmartFilterBar(smartFilter) { smartFilter = it } }
            if (allTags.isNotEmpty()) {
                item {
                    TagFilterBar(allTags, selectedTagId) { tag ->
                        tagViewModel.selectTag(if (selectedTagId == tag.id) null else tag.id)
                    }
                }
            }
            when (selectedTab) {
                0 -> {
                    if (highPriority.isNotEmpty()) {
                        item { TaskSectionLabel("أولوية عالية", HighPriorityColor) }
                        items(highPriority, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                linkedNoteName = notes.find { it.id == task.noteId }?.title,
                                subtaskLabel = SubtaskProgress.label(subtasksByTask[task.id].orEmpty()),
                                badge = "وقت محدود", badgeColor = HighPriorityColor, isHighPriority = true,
                                onToggle = { taskViewModel.toggleComplete(task) },
                                onDelete = { taskToDelete = task },
                                onEdit = { editingTask = task; newTitle = task.title; selectedNoteId = task.noteId; newDueDate = task.dueDate; newRecurrence = task.recurrence; newWeekDaysMask = task.weekDaysMask; showDialog = true },
                                onNoteClick = { task.noteId?.let { onNavigateToNote(it) } }
                            )
                        }
                    }
                    if (routineTasks.isNotEmpty()) {
                        item { TaskSectionLabel("روتين", MediumPriorityColor) }
                        items(routineTasks, key = { it.id }) { task ->
                            val badge = when (task.priority) { TaskPriority.MEDIUM -> "عمل"; TaskPriority.LOW -> "شخصي"; else -> null }
                            val badgeColor = when (task.priority) { TaskPriority.MEDIUM -> TertiaryColor; else -> OnSurfaceVariant }
                            TaskCard(
                                task = task,
                                linkedNoteName = notes.find { it.id == task.noteId }?.title,
                                subtaskLabel = SubtaskProgress.label(subtasksByTask[task.id].orEmpty()),
                                badge = badge, badgeColor = badgeColor, isHighPriority = false,
                                onToggle = { taskViewModel.toggleComplete(task) },
                                onDelete = { taskToDelete = task },
                                onEdit = { editingTask = task; newTitle = task.title; selectedNoteId = task.noteId; newDueDate = task.dueDate; newRecurrence = task.recurrence; newWeekDaysMask = task.weekDaysMask; showDialog = true },
                                onNoteClick = { task.noteId?.let { onNavigateToNote(it) } }
                            )
                        }
                    }
                    if (activeTasks.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(64.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("🎉", fontSize = 48.sp)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("كل المهام مكتملة!", color = OnSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(64.dp), contentAlignment = Alignment.Center) {
                            Text("لا توجد مهام قادمة", color = OnSurfaceVariant)
                        }
                    }
                }
                2 -> {
                    if (completedTasks.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(64.dp), contentAlignment = Alignment.Center) {
                                Text("لا توجد مهام مكتملة", color = OnSurfaceVariant)
                            }
                        }
                    } else {
                        items(completedTasks, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                linkedNoteName = notes.find { it.id == task.noteId }?.title,
                                subtaskLabel = SubtaskProgress.label(subtasksByTask[task.id].orEmpty()),
                                badge = null, badgeColor = Color.Transparent, isHighPriority = false,
                                onToggle = { taskViewModel.toggleComplete(task) },
                                onDelete = { taskToDelete = task },
                                onEdit = {},
                                onNoteClick = { task.noteId?.let { onNavigateToNote(it) } }
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp)
                .size(56.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(PrimaryColor, AccentColor)))
                .testTag("tasks_add")
                .clickable {
                    editingTask = null; newTitle = ""; selectedNoteId = null
                    newEstimate = 0; newRecurrence = Recurrence.NONE; newDueDate = null; newWeekDaysMask = 0
                    showDialog = true
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "إضافة مهمة", tint = Color(0xFF1C0062), modifier = Modifier.size(28.dp))
        }
    }

    if (showDialog) {
        TaskAddEditDialog(
            editingTask = editingTask, newTitle = newTitle, notes = notes, selectedNoteId = selectedNoteId,
            subtasks = editingTask?.let { subtasksByTask[it.id].orEmpty() } ?: emptyList(),
            newEstimate = newEstimate, newRecurrence = newRecurrence,
            weekDaysMask = newWeekDaysMask,
            onWeekDaysChange = { value ->
                newWeekDaysMask = value
                editingTask?.let { taskViewModel.setWeekDays(it, value) }
            },
            dueDate = newDueDate,
            onDueDateChange = { newDueDate = it },
            newSubtaskTitle = newSubtaskTitle,
            onNewSubtaskChange = { newSubtaskTitle = it },
            onAddSubtask = { title ->
                editingTask?.let { taskViewModel.addSubtask(it.id, title) }
                newSubtaskTitle = ""
            },
            onToggleSubtask = { taskViewModel.toggleSubtask(it) },
            onDeleteSubtask = { taskViewModel.deleteSubtask(it) },
            onEstimateChange = { value ->
                if (editingTask != null) taskViewModel.setEstimate(editingTask!!, value) else newEstimate = value
            },
            onRecurrenceChange = { value ->
                newRecurrence = value
                editingTask?.let { taskViewModel.setRecurrence(it, value) }
            },
            onTitleChange = { newTitle = it },
            onShowNotePicker = { showNotePicker = true },
            onConfirm = {
                if (editingTask != null) taskViewModel.saveTask(newTitle, selectedNoteId, editingTask!!.id, dueDate = newDueDate)
                else taskViewModel.saveTask(
                    newTitle, selectedNoteId, estimate = newEstimate, recurrence = newRecurrence,
                    dueDate = newDueDate, weekDaysMask = newWeekDaysMask
                )
                showDialog = false; newTitle = ""; selectedNoteId = null; editingTask = null
                newEstimate = 0; newRecurrence = Recurrence.NONE; newDueDate = null; newWeekDaysMask = 0
            },
            onDismiss = { showDialog = false; newTitle = ""; selectedNoteId = null; editingTask = null; newSubtaskTitle = "" }
        )
    }
    if (showNotePicker) {
        TaskNotePickerDialog(notes = notes, selectedNoteId = selectedNoteId,
            onSelect = { selectedNoteId = it; showNotePicker = false },
            onDismiss = { showNotePicker = false })
    }
    if (taskToDelete != null) {
        TaskDeleteDialog(task = taskToDelete!!,
            onConfirm = { taskViewModel.deleteTask(taskToDelete!!); taskToDelete = null },
            onDismiss = { taskToDelete = null })
    }
}

@Composable
private fun TaskListHeader() {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp).statusBarsPadding(),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Menu, contentDescription = null, tint = OnSurfaceVariant)
        Text("NoteFlow", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, contentDescription = null, tint = OnSurfaceVariant)
            Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(AccentColor), contentAlignment = Alignment.Center) {
                Text("أ", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TaskListTitle(activeCount: Int) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text("المهام", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
        Text("لديك $activeCount مهام متبقية اليوم.", fontSize = 14.sp, color = OnSurfaceVariant)
    }
}

@Composable
private fun TaskListTabs(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    val tabs = listOf("اليوم", "القادمة", "المكتملة")
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
        .clip(RoundedCornerShape(12.dp)).background(SurfaceColor).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        tabs.forEachIndexed { index, tab ->
            Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                .background(if (selectedTab == index) Brush.horizontalGradient(listOf(PrimaryColor, AccentColor)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                .clickable { onTabSelected(index) }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center) {
                Text(tab, fontSize = 13.sp,
                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedTab == index) Color(0xFF1C0062) else OnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TaskSmartFilterBar(selected: TaskSmartFilter, onSelect: (TaskSmartFilter) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(TaskSmartFilter.entries.toList()) { filter ->
            val isSelected = filter == selected
            Box(modifier = Modifier.clip(RoundedCornerShape(8.dp))
                .background(if (isSelected) PrimaryColor.copy(alpha = 0.18f) else SurfaceHigh)
                .border(1.dp, if (isSelected) PrimaryColor else OnSurfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                .clickable { onSelect(filter) }
                .testTag("smart_${filter.name}")
                .padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(TaskSmartFilterRules.label(filter), fontSize = 12.sp,
                    color = if (isSelected) PrimaryColor else OnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TaskSectionLabel(label: String, color: Color) {
    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun TaskAddEditDialog(
    editingTask: Task?, newTitle: String, notes: List<Note>, selectedNoteId: Long?,
    subtasks: List<Subtask>, newSubtaskTitle: String, newEstimate: Int, newRecurrence: Recurrence,
    weekDaysMask: Int, onWeekDaysChange: (Int) -> Unit,
    dueDate: Long?, onDueDateChange: (Long?) -> Unit,
    onNewSubtaskChange: (String) -> Unit, onAddSubtask: (String) -> Unit,
    onToggleSubtask: (Subtask) -> Unit, onDeleteSubtask: (Subtask) -> Unit,
    onEstimateChange: (Int) -> Unit, onRecurrenceChange: (Recurrence) -> Unit,
    onTitleChange: (String) -> Unit, onShowNotePicker: () -> Unit, onConfirm: () -> Unit, onDismiss: () -> Unit
) {
    AlertDialog(onDismissRequest = onDismiss, containerColor = SurfaceColor,
        title = { Text(if (editingTask != null) "تعديل المهمة" else "مهمة جديدة", color = Color.White) },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = newTitle, onValueChange = onTitleChange,
                    label = { Text("اسم المهمة") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = PrimaryColor, unfocusedBorderColor = OnSurfaceVariant))
                OutlinedButton(onClick = onShowNotePicker, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryColor)) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(notes.find { it.id == selectedNoteId }?.title ?: "ربط بملاحظة")
                }
                // التكرار والاستهدف متاحين من أول إنشاء المهمة، مش بس في التعديل.
                TaskEstimateRow(estimate = editingTask?.estimatedPomodoros ?: newEstimate, onChange = onEstimateChange)
                TaskRecurrenceRow(
                    current = newRecurrence,
                    onChange = { value ->
                        onRecurrenceChange(value)
                        // أول ما يختار «كل أسبوع» بنحط يوم الاستحقاق (أو يوم إنشاء المهمة) كافتراضي.
                        if (value == Recurrence.WEEKLY && weekDaysMask and WeekDays.ALL == 0) {
                            onWeekDaysChange(WeekDays.defaultMask(dueDate ?: editingTask?.createdAt))
                        }
                    }
                )
                if (newRecurrence == Recurrence.WEEKLY) {
                    WeekDaysRow(mask = weekDaysMask, onChange = onWeekDaysChange)
                }
                TaskDueDateRow(dueDate = dueDate, onChange = onDueDateChange)
                if (editingTask != null) {
                    Text("الخطوات الفرعية", fontSize = 13.sp, color = OnSurfaceVariant)
                    subtasks.forEach { step ->
                        Row(modifier = Modifier.fillMaxWidth().testTag("subtask_${step.id}"), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (step.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = if (step.isCompleted) "إلغاء إكمال الخطوة: ${step.title}" else "إكمال الخطوة: ${step.title}",
                                tint = if (step.isCompleted) PrimaryColor else OnSurfaceVariant,
                                modifier = Modifier.size(18.dp).clickable { onToggleSubtask(step) })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(step.title, fontSize = 13.sp, color = if (step.isCompleted) Color(0xFF929097) else Color.White,
                                textDecoration = if (step.isCompleted) TextDecoration.LineThrough else null,
                                modifier = Modifier.weight(1f))
                            Icon(Icons.Default.Close, contentDescription = "حذف الخطوة: ${step.title}",
                                tint = OnSurfaceVariant, modifier = Modifier.size(16.dp).clickable { onDeleteSubtask(step) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = newSubtaskTitle, onValueChange = onNewSubtaskChange,
                            label = { Text("خطوة جديدة") }, singleLine = true, modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                focusedBorderColor = PrimaryColor, unfocusedBorderColor = OnSurfaceVariant))
                        IconButton(onClick = { if (newSubtaskTitle.isNotBlank()) onAddSubtask(newSubtaskTitle) },
                            modifier = Modifier.testTag("subtask_add")) {
                            Icon(Icons.Default.Add, contentDescription = "إضافة خطوة", tint = PrimaryColor)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("حفظ", color = PrimaryColor) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء", color = OnSurfaceVariant) } }
    )
}

@Composable
private fun TaskRecurrenceRow(current: Recurrence, onChange: (Recurrence) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("التكرار", fontSize = 13.sp, color = OnSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Recurrence.entries.forEach { option ->
                val selected = option == current
                Box(modifier = Modifier.clip(RoundedCornerShape(8.dp))
                    .background(if (selected) PrimaryColor.copy(alpha = 0.18f) else SurfaceHigh)
                    .border(1.dp, if (selected) PrimaryColor else OnSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .clickable { onChange(option) }
                    .testTag("recurrence_${option.name}")
                    .padding(horizontal = 8.dp, vertical = 6.dp)) {
                    Text(RecurrencePlanner.label(option), fontSize = 11.sp,
                        color = if (selected) PrimaryColor else OnSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun WeekDaysRow(mask: Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("أيام الأسبوع", fontSize = 13.sp, color = OnSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            WeekDays.labels.forEachIndexed { index, label ->
                val selected = WeekDays.has(mask, index)
                Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                    .background(if (selected) PrimaryColor.copy(alpha = 0.18f) else SurfaceHigh)
                    .border(1.dp, if (selected) PrimaryColor else OnSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .clickable { onChange(WeekDays.toggle(mask, index)) }
                    .testTag("weekday_$index")
                    .padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                    Text(label, fontSize = 10.sp,
                        color = if (selected) PrimaryColor else OnSurfaceVariant)
                }
            }
        }
        val count = WeekDays.count(mask)
        Text(
            if (count == 0) "اختار يوم واحد على الأقل" else "$count أيام في الأسبوع",
            fontSize = 11.sp,
            color = if (count == 0) Color(0xFFE57373) else OnSurfaceVariant,
            modifier = Modifier.testTag("weekdays_count")
        )
    }
}

@Composable
private fun TaskEstimateRow(estimate: Int, onChange: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().testTag("task_estimate"), verticalAlignment = Alignment.CenterVertically) {
        Text("تقدير البومودورو", fontSize = 13.sp, color = OnSurfaceVariant, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange((estimate - 1).coerceAtLeast(0)) }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Remove, contentDescription = "أقل", tint = PrimaryColor, modifier = Modifier.size(16.dp))
        }
        Text(if (estimate == 0) "من غير تقدير" else "$estimate 🍅", fontSize = 13.sp, color = Color.White)
        IconButton(onClick = { onChange((estimate + 1).coerceAtMost(24)) }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Add, contentDescription = "أكتر", tint = PrimaryColor, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun TaskNotePickerDialog(notes: List<Note>, selectedNoteId: Long?, onSelect: (Long?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, containerColor = SurfaceColor,
        title = { Text("اختار ملاحظة", color = Color.White) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                item { TextButton(onClick = { onSelect(null) }, modifier = Modifier.fillMaxWidth()) { Text("بلاش ربط", color = OnSurfaceVariant) } }
                items(notes) { note ->
                    TextButton(onClick = { onSelect(note.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(note.title, color = if (selectedNoteId == note.id) PrimaryColor else Color.White)
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun TaskDeleteDialog(task: Task, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, containerColor = SurfaceColor,
        title = { Text("حذف المهمة", color = Color.White) },
        text = { Text("متأكد إنك عايز تحذف \"${task.title}\"؟", color = OnSurfaceVariant) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("حذف", color = HighPriorityColor) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء", color = OnSurfaceVariant) } }
    )
}

@Composable
fun TaskCard(
    task: Task, linkedNoteName: String?, subtaskLabel: String? = null, badge: String?, badgeColor: Color, isHighPriority: Boolean,
    onToggle: () -> Unit, onDelete: () -> Unit, onEdit: () -> Unit, onNoteClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
        .clip(RoundedCornerShape(12.dp)).background(SurfaceColor)
        .then(if (isHighPriority) Modifier.border(1.dp, HighPriorityColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp)) else Modifier)
        .padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        if (isHighPriority) {
            Box(modifier = Modifier.width(3.dp).height(40.dp).clip(RoundedCornerShape(2.dp)).background(HighPriorityColor))
            Spacer(modifier = Modifier.width(12.dp))
        }
        Box(modifier = Modifier.size(22.dp).clip(CircleShape)
            .background(if (task.isCompleted) Brush.linearGradient(listOf(PrimaryColor, AccentColor)) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
            .border(1.5.dp, if (task.isCompleted) Color.Transparent else Color(0xFF47464C), CircleShape)
            .clickable { onToggle() }
            .semantics {
                contentDescription = if (task.isCompleted) "إلغاء إكمال المهمة: ${task.title}"
                else "إكمال المهمة: ${task.title}"
            }, contentAlignment = Alignment.Center) {
            if (task.isCompleted) Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF1C0062), modifier = Modifier.size(14.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(task.title, color = if (task.isCompleted) Color(0xFF929097) else Color.White,
                fontSize = 15.sp, fontWeight = FontWeight.Medium,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null)
            if (linkedNoteName != null) {
                Row(modifier = Modifier.clickable { onNoteClick() }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = TertiaryColor, modifier = Modifier.size(12.dp))
                    Text(linkedNoteName, fontSize = 11.sp, color = TertiaryColor)
                }
            }
            if (task.recurrence != Recurrence.NONE) {
                Text("🔁 ${RecurrencePlanner.label(task.recurrence, task.weekDaysMask)}", fontSize = 11.sp, color = Color(0xFF929097))
            }
            task.dueDate?.let { due ->
                Text("⏰ ${formatDueDate(due)}", fontSize = 11.sp,
                    color = if (due < System.currentTimeMillis() && !task.isCompleted) HighPriorityColor else Color(0xFF929097))
            }
            if (task.pomodoroCount > 0 || task.estimatedPomodoros > 0 || subtaskLabel != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (task.estimatedPomodoros > 0) Text("🍅 ${task.pomodoroCount}/${task.estimatedPomodoros}", fontSize = 11.sp, color = Color(0xFF929097))
                    else if (task.pomodoroCount > 0) Text("🍅 ${task.pomodoroCount}", fontSize = 11.sp, color = Color(0xFF929097))
                    if (subtaskLabel != null) Text("الخطوات $subtaskLabel", fontSize = 11.sp, color = Color(0xFF929097))
                }
            }
        }
        if (badge != null) {
            Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(badgeColor.copy(alpha = 0.15f))
                .border(1.dp, badgeColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text(badge, fontSize = 10.sp, color = badgeColor, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
        if (!task.isCompleted) {
            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "تعديل المهمة: ${task.title}", tint = Color(0xFF929097), modifier = Modifier.size(16.dp))
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "حذف المهمة: ${task.title}", tint = HighPriorityColor.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun TagFilterBar(tags: List<Tag>, selectedTagId: Long?, onTagClick: (Tag) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(tags) { tag ->
            val isSelected = selectedTagId == tag.id
            val chipColor = if (tag.color != null) {
                try { Color(android.graphics.Color.parseColor(tag.color)) }
                catch (e: Exception) { AccentColor }
            } else AccentColor
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) chipColor.copy(alpha = 0.3f) else SurfaceColor)
                    .border(1.dp, if (isSelected) chipColor else chipColor.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                    .clickable { onTagClick(tag) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "#${tag.name}",
                    fontSize = 12.sp,
                    color = if (isSelected) chipColor else OnSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

/** تنسيق وقت المهمة بالعربي: يوم وشهر والساعة. */
private fun formatDueDate(value: Long): String = NfFormat.date("d MMM h:mm a", value)

@Composable
private fun TaskDueDateRow(dueDate: Long?, onChange: (Long?) -> Unit) {
    val context = LocalContext.current
    Row(modifier = Modifier.fillMaxWidth().testTag("task_due_date"), verticalAlignment = Alignment.CenterVertically) {
        Text("الوقت", fontSize = 13.sp, color = OnSurfaceVariant, modifier = Modifier.weight(1f))
        TextButton(onClick = {
            val base = java.util.Calendar.getInstance()
            if (dueDate != null) base.timeInMillis = dueDate
            android.app.DatePickerDialog(context, { _, year, month, day ->
                val picked = java.util.Calendar.getInstance()
                picked.set(java.util.Calendar.YEAR, year)
                picked.set(java.util.Calendar.MONTH, month)
                picked.set(java.util.Calendar.DAY_OF_MONTH, day)
                android.app.TimePickerDialog(context, { _, hour, minute ->
                    picked.set(java.util.Calendar.HOUR_OF_DAY, hour)
                    picked.set(java.util.Calendar.MINUTE, minute)
                    picked.set(java.util.Calendar.SECOND, 0)
                    picked.set(java.util.Calendar.MILLISECOND, 0)
                    onChange(picked.timeInMillis)
                }, base.get(java.util.Calendar.HOUR_OF_DAY), base.get(java.util.Calendar.MINUTE), false).show()
            }, base.get(java.util.Calendar.YEAR), base.get(java.util.Calendar.MONTH),
                base.get(java.util.Calendar.DAY_OF_MONTH)).show()
        }) {
            Text(if (dueDate == null) "من غير وقت" else formatDueDate(dueDate), color = PrimaryColor)
        }
        if (dueDate != null) {
            IconButton(onClick = { onChange(null) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, contentDescription = "شيل الوقت", tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}
