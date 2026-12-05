package com.noteflow.app.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.features.home.presentation.HomeScreen
import com.noteflow.app.features.graph.presentation.GraphScreen
import com.noteflow.app.features.notes.presentation.DailyNoteViewModel
import com.noteflow.app.features.notes.presentation.screens.NoteDetailScreen
import com.noteflow.app.features.notes.presentation.screens.NoteListScreen
import com.noteflow.app.features.search.presentation.SearchScreen
import com.noteflow.app.features.ai.presentation.AiScreen
import com.noteflow.app.features.ai.presentation.AiViewModel
import com.noteflow.app.features.settings.presentation.screens.SettingsScreen
import com.noteflow.app.features.stats.presentation.screens.StatsScreen
import com.noteflow.app.features.tasks.presentation.screens.TaskListScreen
import com.noteflow.app.features.timer.presentation.TimerViewModel
import com.noteflow.app.features.timer.presentation.screens.TimerScreen
import com.noteflow.app.features.world.presentation.WorldScreen
import com.noteflow.app.features.tags.presentation.TagDashboardScreen
import com.noteflow.app.features.goals.presentation.GoalsScreen
import com.noteflow.app.features.notes.presentation.screens.ArchiveScreen
import com.noteflow.app.features.habits.presentation.HabitsScreen
import com.noteflow.app.features.canvas.presentation.CanvasScreen
import com.noteflow.app.features.expenses.presentation.ExpensesScreen

private val BgColor = Color(0xFF131313)

@Composable
fun AppNavigation(
    isFirstTime: Boolean = false,
    onOnboardingFinished: () -> Unit = {},
    /** شاشة البداية؛ الاختبارات بتحددها من الـintent، والاستخدام العادي "home". */
    startRoute: String = "home"
) {
    val navController = rememberNavController()
    val timerViewModel: TimerViewModel = hiltViewModel()
    val aiViewModel: AiViewModel = hiltViewModel()
    val dailyNoteViewModel: DailyNoteViewModel = hiltViewModel()
    val dailyNoteId by dailyNoteViewModel.openNoteId.collectAsState()

    LaunchedEffect(dailyNoteId) {
        val id = dailyNoteId
        if (id != null) {
            dailyNoteViewModel.consumeOpenRequest()
            navController.navigate("note/$id")
        }
    }

    Scaffold(containerColor = BgColor) { padding ->
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.padding(padding)
        ) {
            composable("home") {
                HomeScreen(
                    onNoteClick = { id -> navController.navigate("note/$id") },
                    onAddNote = { navController.navigate("note/0") },
                    onNavigateToTimer = { navController.navigate("timer") },
                    onNavigateToTasks = { navController.navigate("tasks") },
                    onNavigateToNotes = { navController.navigate("notes") },
                    onNavigateToStats = { navController.navigate("stats") },
                    onNavigateToGraph = { navController.navigate("graph") },
                    onNavigateToSettings = { navController.navigate("settings") },
                    onNavigateToGoals = { navController.navigate("goals") },
                    onNavigateToTags = { navController.navigate("tags") },
                    onNavigateToArchive = { navController.navigate("archive") },
                    onNavigateToSearch = { navController.navigate("search") },
                    onNavigateToAi = { navController.navigate("ai") },
                    onNavigateToWorld = { navController.navigate("world") },
                    onOpenDailyNote = { dailyNoteViewModel.openDailyNote() },
                    onOpenHabits = { navController.navigate("habits") },
                    onOpenCanvas = { navController.navigate("canvas") },
                    onOpenExpenses = { navController.navigate("expenses") },
                    timerViewModel = timerViewModel
                )
            }
            // راوت مباشر لمحرر ملاحظة جديدة — الاختبارات بتفتحه من غير درج ولا قائمة.
            composable("editor") {
                NoteDetailScreen(
                    noteId = 0L,
                    onBack = {
                        // "editor" ممكن يبقى هو البداية (الاختبارات): ساعتها الرجوع للرئيسية بدل شاشة فاضية.
                        if (navController.previousBackStackEntry == null) {
                            navController.navigate("home") { popUpTo("editor") { inclusive = true } }
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onNavigateToNote = { targetId -> navController.navigate("note/$targetId") },
                    onOpenDailyNoteDate = { dateKey -> dailyNoteViewModel.openDailyNote(dateKey) },
                    onOpenTags = { navController.navigate("tags") }
                )
            }
            composable("notes") {
                NoteListScreen(
                    onNoteClick = { id -> navController.navigate("note/$id") },
                    onAddNote = { navController.navigate("note/0") }
                )
            }
            composable(
                route = "note/{noteId}",
                arguments = listOf(navArgument("noteId") { type = NavType.LongType })
            ) { backStack ->
                val id = backStack.arguments?.getLong("noteId") ?: 0L
                NoteDetailScreen(
                    noteId = id,
                    onBack = { navController.popBackStack() },
                    onNavigateToNote = { targetId -> navController.navigate("note/$targetId") },
                    onOpenDailyNoteDate = { dateKey -> dailyNoteViewModel.openDailyNote(dateKey) },
                    onOpenTags = { navController.navigate("tags") }
                )
            }
            composable("tasks") {
                TaskListScreen(onNavigateToNote = { id -> navController.navigate("note/$id") })
            }
            composable("timer") {
                TimerScreen(
                    onBack = { navController.popBackStack() },
                    timerViewModel = timerViewModel
                )
            }
            composable("stats") { StatsScreen() }
            composable("settings") { SettingsScreen() }
            composable("ai") {
                val vm = aiViewModel
                androidx.compose.runtime.LaunchedEffect(Unit) { vm.setTimerViewModel(timerViewModel) }
                AiScreen(onBack = { navController.popBackStack() }, viewModel = vm)
            }
            composable("search") {
                SearchScreen(
                    onBack = { navController.popBackStack() },
                    onNoteClick = { id -> navController.navigate("note/$id") }
                )
            }
            composable("tags") {
                TagDashboardScreen(onBack = { navController.popBackStack() })
            }
            composable("world") {
                WorldScreen(onBack = { navController.popBackStack() })
            }
            composable("graph") {
                GraphScreen(onBack = { navController.popBackStack() }, onNoteClick = { id -> navController.navigate("note/$id") })
            }
            composable("canvas") {
                CanvasScreen(onBack = { navController.popBackStack() })
            }
            composable("habits") {
                HabitsScreen(onBack = { navController.popBackStack() })
            }
            composable("expenses") {
                ExpensesScreen(onBack = { navController.popBackStack() })
            }
            composable("goals") {
                GoalsScreen()
            }
            composable("archive") {
                ArchiveScreen(onNoteClick = { id -> navController.navigate("note/$id") })
            }
        }
    }
}
