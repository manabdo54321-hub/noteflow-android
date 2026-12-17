package com.noteflow.app.features.tasks.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.tasks.data.repository.TaskRepository
import com.noteflow.app.features.tasks.domain.model.Recurrence
import com.noteflow.app.features.tasks.domain.model.Subtask
import com.noteflow.app.features.tasks.domain.model.Task
import com.noteflow.app.features.tasks.domain.model.WeekDays
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val repository: TaskRepository
) : ViewModel() {

    val tasks: StateFlow<List<Task>> = repository.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subtasks: StateFlow<List<Subtask>> = repository.getSubtasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveTask(
        title: String,
        noteId: Long? = null,
        id: Long = 0,
        estimate: Int = 0,
        recurrence: Recurrence = Recurrence.NONE,
        dueDate: Long? = null,
        weekDaysMask: Int = 0
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val trimmed = title.trim()
            if (id > 0L) {
                // التعديل بيحافظ على التكرار والاستهدف والبومودورو والأولوية والميعاد:
                // بنقرا المهمة الأصلية ونغيّر الاسم والربط بس، بدل ما نكتب صف جديد
                // بالقيم الافتراضية (ده اللي كان بيمسح التكرار والبومودورو والخطوات).
                val existing = repository.getTask(id)
                if (existing != null) {
                    repository.updateTask(existing.copy(title = trimmed, noteId = noteId, dueDate = dueDate))
                } else {
                    repository.saveTask(Task(id = id, title = trimmed, noteId = noteId))
                }
            } else {
                repository.saveTask(
                    Task(
                        title = trimmed,
                        noteId = noteId,
                        estimatedPomodoros = estimate.coerceIn(0, 24),
                        recurrence = recurrence,
                        dueDate = dueDate,
                        weekDaysMask = if (recurrence == Recurrence.WEEKLY) weekDaysMask and WeekDays.ALL else 0
                    )
                )
            }
        }
    }

    fun toggleComplete(task: Task) {
        viewModelScope.launch {
            repository.setCompleted(task.id, !task.isCompleted)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    fun incrementPomodoro(taskId: Long) {
        viewModelScope.launch {
            repository.incrementPomodoro(taskId)
        }
    }

    fun addSubtask(taskId: Long, title: String) {
        viewModelScope.launch { repository.addSubtask(taskId, title) }
    }

    fun toggleSubtask(subtask: Subtask) {
        viewModelScope.launch { repository.setSubtaskCompleted(subtask.id, !subtask.isCompleted) }
    }

    fun deleteSubtask(subtask: Subtask) {
        viewModelScope.launch { repository.deleteSubtask(subtask) }
    }

    fun setEstimate(task: Task, estimate: Int) {
        viewModelScope.launch {
            repository.updateTask(task.copy(estimatedPomodoros = estimate.coerceIn(0, 24)))
        }
    }

    /**
     * بيغيّر التكرار على أحدث نسخة من الصف في قاعدة البيانات (مش على نسخة الواجهة اللي ممكن تكون قديمة)،
     * عشان تغيير التكرار وتغيير أيام الأسبوع ورا بعض ما يمسحوش بعض.
     */
    fun setRecurrence(task: Task, recurrence: Recurrence) {
        viewModelScope.launch {
            val current = repository.getTask(task.id) ?: task
            repository.updateTask(
                current.copy(
                    recurrence = recurrence,
                    weekDaysMask = if (recurrence == Recurrence.WEEKLY) current.weekDaysMask else 0
                )
            )
        }
    }

    /** اختيار/إلغاء يوم من أيام التكرار الأسبوعي. */
    fun setWeekDays(task: Task, weekDaysMask: Int) {
        viewModelScope.launch {
            val current = repository.getTask(task.id) ?: task
            repository.updateTask(current.copy(weekDaysMask = weekDaysMask and WeekDays.ALL))
        }
    }
}
