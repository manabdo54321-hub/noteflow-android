package com.noteflow.app.features.stats.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.stats.data.SessionSlice
import com.noteflow.app.features.stats.data.TaskMinutes
import com.noteflow.app.features.stats.domain.FocusWindow
import com.noteflow.app.features.tasks.data.repository.TaskRepository
import com.noteflow.app.features.timer.data.local.SessionDao
import com.noteflow.app.features.tasks.domain.model.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val sessionDao: SessionDao
) : ViewModel() {

    private val now = System.currentTimeMillis()

    /** دقايق التركيز النهارده. */
    val todayMinutes: StateFlow<Int> = sessionDao.workMinutesSince(FocusWindow.startOfDay(now))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** دقايق التركيز في آخر ٧ أيام. */
    val weekMinutes: StateFlow<Int> = sessionDao.workMinutesSince(FocusWindow.startOfLastSevenDays(now))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** أكتر ٥ مهام خدت تركيز في آخر ٧ أيام. */
    val minutesByTask: StateFlow<List<TaskMinutes>> = sessionDao.minutesByTaskSince(FocusWindow.startOfLastSevenDays(now))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** جلسات آخر ٧ أيام لرسم الأعمدة. */
    val weekSessions: StateFlow<List<SessionSlice>> = sessionDao.workSessionsSince(FocusWindow.startOfLastSevenDays(now))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** إجمالي دقايق كل يوم من آخر ٧ أيام، الأقدم الأول. */
    fun dailyMinutes(sessions: List<SessionSlice>, now: Long = System.currentTimeMillis()): List<Int> {
        val starts = (6 downTo 0).map { FocusWindow.dayStart(it, now) }
        return starts.map { start ->
            val end = start + 24 * 60 * 60 * 1000L
            sessions.filter { it.startTime >= start && it.startTime < end }.sumOf { it.minutes }
        }
    }

    val allTasks: StateFlow<List<Task>> = taskRepository.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
