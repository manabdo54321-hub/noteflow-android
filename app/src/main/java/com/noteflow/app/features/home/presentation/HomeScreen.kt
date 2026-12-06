package com.noteflow.app.features.home.presentation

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import com.noteflow.app.core.crash.CrashReporter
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
import com.noteflow.app.ui.components.CommandPalette
import com.noteflow.app.ui.components.PaletteCommand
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
@Composable
internal fun SimpleDivider(color: Color, verticalPadding: Int) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = verticalPadding.dp).height(1.dp).background(color))
}

@Composable
fun HomeScreen(
    onNoteClick: (Long) -> Unit,
    onAddNote: () -> Unit,
    onNavigateToTimer: () -> Unit,
    onNavigateToTasks: () -> Unit,
    onNavigateToNotes: () -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToGraph: () -> Unit = {},
    onNavigateToSettings: () -> Unit,
    onNavigateToGoals: () -> Unit = {},
    onNavigateToTags: () -> Unit = {},
    onNavigateToArchive: () -> Unit = {},
    onNavigateToSearch: () -> Unit,
    onNavigateToAi: () -> Unit,
    onNavigateToWorld: () -> Unit = {},
    onOpenDailyNote: () -> Unit = {},
    onOpenHabits: () -> Unit = {},
    onOpenCanvas: () -> Unit = {},
    noteViewModel: NoteViewModel = hiltViewModel(),
    timerViewModel: TimerViewModel = hiltViewModel(),
    taskViewModel: TaskViewModel = hiltViewModel(),
    smartWriteViewModel: SmartWriteViewModel = hiltViewModel(),
    tagViewModel: TagViewModel = hiltViewModel()
) {
    val tasks by taskViewModel.tasks.collectAsState()
    val homeSubtasks by taskViewModel.subtasks.collectAsState()
    val subtasksByTask = remember(homeSubtasks) { homeSubtasks.groupBy { it.taskId } }
    val timeLeft by timerViewModel.timeLeft.collectAsState()
    val isRunning by timerViewModel.isRunning.collectAsState()
    val isWorkSession by timerViewModel.isWorkSession.collectAsState()
    val smartWriteState by smartWriteViewModel.state.collectAsState()
    val tagSuggestions by tagViewModel.suggestions.collectAsState()
    var showAiSheet by remember { mutableStateOf(false) }
    var noteTitle by remember { mutableStateOf("") }
    var noteContent by remember { mutableStateOf(TextFieldValue("")) }
    var showLeftDrawer by remember { mutableStateOf(false) }
    var showRightDrawer by remember { mutableStateOf(false) }
    var isWriting by remember { mutableStateOf(false) }
    var timerFullScreen by remember { mutableStateOf(false) }
    var tasksFullScreen by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> "صباح الخير"
        in 12..17 -> "مساء النور"
        else -> "مساء الخير"
    }

    val cardsAlpha by animateFloatAsState(targetValue = if (isWriting) 0f else 1f, animationSpec = tween(350), label = "cards")
    val writeAlpha by animateFloatAsState(targetValue = if (timerFullScreen || tasksFullScreen) 0f else 1f, animationSpec = tween(350), label = "write")

    var currentNoteId by remember { mutableStateOf(0L) }
    var showSavedBanner by remember { mutableStateOf(false) }
    val lastSavedAt by noteViewModel.lastSavedAt.collectAsState()
    val savedId by noteViewModel.savedNoteId.collectAsState()
    // الحفظ بيتطلب فورًا مع كل تغيير، والتأخير البسيط نفسه جوه الـ ViewModel.
    LaunchedEffect(noteTitle, noteContent.text) {
        noteViewModel.triggerAutoSave(noteTitle, noteContent.text, currentNoteId)
    }
    // «تم الحفظ» بتظهر لما الحفظ يحصل فعلًا، مش بعد مؤقت.
    LaunchedEffect(lastSavedAt) {
        if (lastSavedAt != null) {
            showSavedBanner = true
            kotlinx.coroutines.delay(2500)
            showSavedBanner = false
        }
    }
    LaunchedEffect(savedId) {
        if (savedId != null && currentNoteId == 0L) currentNoteId = savedId ?: 0L
    }
    // لو خرج من الصفحة بسرعة قبل التأخير، بنحفظ اللي مكتوب فورًا.
    DisposableEffect(Unit) {
        onDispose { noteViewModel.flushAutoSave() }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Box(modifier = Modifier
            .fillMaxSize()
            .background(BgColor)
            .imePadding()
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    if (dragAmount < -30) showLeftDrawer = true
                    if (dragAmount > 30) showRightDrawer = true
                }
            }) {
        when {
            timerFullScreen -> TimerFullScreen(timeLeft, isRunning, isWorkSession,
                onToggle = { if (isRunning) timerViewModel.pause() else timerViewModel.start() },
                onClose = { timerFullScreen = false })
            tasksFullScreen -> TasksFullScreen(tasks, subtasksByTask, onToggle = { taskViewModel.toggleComplete(it) }, onClose = { tasksFullScreen = false })
            else -> {
                val scrollState = rememberScrollState()
                val coroutineScope = rememberCoroutineScope()
                LaunchedEffect(noteContent.text.length, isWriting) {
                    // قبل كده كان بيسحب الرئيسية لآخر الصفحة أول ما تتفتح (maxValue لسه مش مقاس)،
                    // فالشريط العلوي — وفيه زرار القائمة — كان بيختفي.
                    if (isWriting && noteContent.text.isNotEmpty()) {
                        scrollState.animateScrollTo(scrollState.maxValue)
                    }
                }
                Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                    HomeTopBar(greeting, { showRightDrawer = true }, { showLeftDrawer = true }, onNavigateToStats, onNavigateToGraph,
                        onOpenCommandPalette = { showCommandPalette = true })
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        CrashReportBanner()
                        Box(modifier = Modifier.graphicsLayer(alpha = writeAlpha)) {
                            HomeQuickWrite(
                                noteTitle = noteTitle,
                                noteContent = noteContent,
                                onTitleChange = { noteTitle = it },
                                onContentChange = {
                                    noteContent = it
                                    tagViewModel.onSuggestionQuery(
                                        extractCurrentTagPrefix(it.text) ?: ""
                                    )
                                },
                                onFocusChange = { isWriting = it },
                                tagSuggestions = tagSuggestions,
                                onTagSelected = { tagViewModel.onSuggestionQuery("") }
                            )
                        }
                        if (!isWriting) {
                            Box(modifier = Modifier.graphicsLayer(alpha = cardsAlpha)) {
                                HomeCardsRow(tasks, subtasksByTask, timeLeft, isRunning, isWorkSession,
                                    { taskViewModel.toggleComplete(it) },
                                    { if (isRunning) timerViewModel.pause() else timerViewModel.start() },
                                    { onNavigateToTimer() }, { tasksFullScreen = true })
                            }
                            Box(modifier = Modifier.graphicsLayer(alpha = cardsAlpha)) {
                                HomeDailyNoteCard(onClick = onOpenDailyNote)
                            }
                            Box(modifier = Modifier.graphicsLayer(alpha = cardsAlpha)) {
                                HomeHabitsCard(onClick = onOpenHabits)
                            }
                            Box(modifier = Modifier.graphicsLayer(alpha = cardsAlpha)) {
                                HomeCanvasCard(onClick = onOpenCanvas)
                            }
                        }
                    }
                    // مساحة تحت آخر كارت عشان الشريط السفلي ما يغطيهوش (كانت 140 وبتسيب فراغ كبير).
                    Spacer(modifier = Modifier.height(96.dp))
                }

                Column(modifier = Modifier.align(Alignment.BottomCenter)) {
                    if (isWriting) {
                        @OptIn(ExperimentalLayoutApi::class)
                        val imeVisible = WindowInsets.isImeVisible
                        AnimatedVisibility(
                            visible = imeVisible,
                            enter = slideInVertically(initialOffsetY = { it }),
                            exit = slideOutVertically(targetOffsetY = { it })
                        ) {
                            SharedObsidianToolbar(
                                value = noteContent,
                                onValueChange = { noteContent = it },
                                modifier = Modifier.navigationBarsPadding()
                            )
                        }
                        AnimatedVisibility(visible = showSavedBanner) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AccentColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("✅ تم الحفظ", fontSize = 12.sp, color = PrimaryColor)
                                if (currentNoteId != 0L) {
                                    Text("افتح ←", fontSize = 12.sp, color = AccentColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            isWriting = false
                                            focusManager.clearFocus()
                                            onNoteClick(currentNoteId)
                                            noteTitle = ""
                                            noteContent = TextFieldValue("")
                                            currentNoteId = 0L
                                        })
                                }
                            }
                        }
                        HomeWritingMiniBar(tasks, timeLeft, isRunning,
                            onStop = { isWriting = false; focusManager.clearFocus() })
                    } else {
                        HomeBottomNav(
                            onWrite = { isWriting = true },
                            onShowAddSheet = { showAddSheet = true },
                            onNavigateToTasks = { tasksFullScreen = true },
                            onNavigateToSearch = onNavigateToSearch,
                            onNavigateToAi = {
                            if (noteContent.text.isNotBlank() || noteTitle.isNotBlank()) {
                                showAiSheet = true
                                smartWriteViewModel.analyze(noteTitle, noteContent.text)
                            } else {
                                onNavigateToAi()
                            }
                        },
                            onNavigateToSettings = onNavigateToSettings
                        )
                    }
                }
            }
        }

        if (showAiSheet) {
            HomeAiResultSheet(
                state = smartWriteState,
                onSaveNote = { smartWriteViewModel.saveAsNote((smartWriteState as? SmartWriteState.Result)?.result ?: return@HomeAiResultSheet) },
                onSaveTasks = { smartWriteViewModel.saveTasks((smartWriteState as? SmartWriteState.Result)?.result ?: return@HomeAiResultSheet) },
                onDismiss = { showAiSheet = false; smartWriteViewModel.reset() }
            )
        }

        if (showCommandPalette) {
            CommandPalette(
                commands = listOf(
                    PaletteCommand("new_note", "ملاحظة جديدة", "افتح محرر فاضي", Icons.Default.NoteAdd, "جديدة ملاحظة") { onAddNote() },
                    PaletteCommand("new_task", "مهمة جديدة", "ضيف مهمة لقائمة النهاردة", Icons.Default.AddTask, "مهمة تاسك") { tasksFullScreen = true },
                    PaletteCommand("search_notes", "بحث في الملاحظات", "لاقي ملاحظة بالاسم أو النص", Icons.Default.Search, "بحث") { onNavigateToSearch() },
                    PaletteCommand("all_notes", "كل الملاحظات", "قائمة الملاحظات", Icons.Default.Notes, "ملاحظات") { onNavigateToNotes() },
                    PaletteCommand("start_timer", "ابدأ جلسة تركيز", "تايمر 25 دقيقة", Icons.Default.Timer, "تايمر تركيز بومودورو") { timerFullScreen = true },
                    PaletteCommand("daily_note", "ملاحظة اليوم", "يوميات النهاردة", Icons.Default.Today, "يومية يوميات") { onOpenDailyNote() },
                    PaletteCommand("archive", "الأرشيف", "الملاحظات المؤرشفة", Icons.Default.Archive, "ارشيف") { onNavigateToArchive() },
                    PaletteCommand("tags", "الوسوم", "كل الوسوم", Icons.Default.Tag, "وسم تاج") { onNavigateToTags() },
                    PaletteCommand("stats", "الإحصائيات", "أرقامك وتقدمك", Icons.Default.BarChart, "احصائيات") { onNavigateToStats() },
                    PaletteCommand("settings", "الإعدادات", "ظبط التطبيق", Icons.Default.Settings, "اعدادات ضبط") { onNavigateToSettings() },
                    PaletteCommand("canvas", "اللوحة", "افتح لوحة الكروت", Icons.Default.Dashboard, "لوحة كانفس") { onOpenCanvas() },
                    PaletteCommand("ai", "المساعد الذكي", "حوّل كلامك لمهام", Icons.Default.AutoAwesome, "ذكاء مساعد") { onNavigateToAi() }
                ),
                onDismiss = { showCommandPalette = false }
            )
        }

        if (showAddSheet) {
            AddBottomSheet(
                onDismiss = { showAddSheet = false },
                onNewNote = { showAddSheet = false; onAddNote() },
                onNewTask = { showAddSheet = false; tasksFullScreen = true },
                onStartTimer = { showAddSheet = false; timerFullScreen = true },
                onNewNote2 = { showAddSheet = false; onNavigateToNotes() }
            )
        }

        if (showLeftDrawer) HomeLeftDrawer(
            onClose = { showLeftDrawer = false },
            onNavigateToNotes = onNavigateToNotes,
            onNavigateToTasks = onNavigateToTasks,
            onNavigateToTimer = onNavigateToTimer,
            onNavigateToStats = onNavigateToStats,
            onNavigateToGraph = onNavigateToGraph,
            onNavigateToWorld = onNavigateToWorld,
            onNavigateToGoals = onNavigateToGoals,
            onNavigateToTags = onNavigateToTags,
            onNavigateToArchive = onNavigateToArchive
        )
        if (showRightDrawer) HomeRightDrawer({ showRightDrawer = false }, onNavigateToSettings)
    }
    } // end CompositionLocalProvider
}

/**
 * بيظهر بس لو فيه تقرير كراش محفوظ من مرة سابقة.
 * الهدف: أي عيب يحصل، المستخدم يبقى معاه زرار يبعت بيه الـ stack trace بدل التخمين.
 */
@Composable
private fun CrashReportBanner() {
    val context = LocalContext.current
    var report by remember { mutableStateOf(CrashReporter.read(context)) }
    val current = report ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFF6B6B).copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "التطبيق وقع آخر مرة. التفاصيل محفوظة — ابعتها؟",
            fontSize = 12.sp,
            color = Color(0xFFFFB4B4),
            modifier = Modifier.weight(1f)
        )
        Text(
            "ابعت",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFCABEFF),
            modifier = Modifier.clickable {
                runCatching { context.startActivity(CrashReporter.shareIntent(context, current)) }
            }
        )
        Text(
            "×",
            fontSize = 14.sp,
            color = Color(0xFFC8C5CD),
            modifier = Modifier.clickable {
                CrashReporter.clear(context)
                report = null
            }
        )
    }
}
