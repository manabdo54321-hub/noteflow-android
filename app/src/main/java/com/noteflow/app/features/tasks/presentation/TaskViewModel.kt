package com.noteflow.app.features.tasks.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.tasks.data.repository.TaskRepository
import com.noteflow.app.features.tasks.domain.model.Recurrence
import com.noteflow.app.features.tasks.domain.model.Subtask
import com.noteflow.app.features.tasks.domain.model.Task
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

    /**
     * الحفظ من نافذة المهمة كان بيبني Task جديد بالقيم الافتراضية، فالتكرار وتقدير
     * البومودورو والخطوات اللي المستخدم ظبطها كانت بترجع صفر بعد الحفظ.
     * دلوقتي بنقرا المهمة الحالية ونعدّل الاسم/الربط بس.
     */
    fun saveTask(title: String, noteId: Long? = null, id: Long = 0) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val existing = if (id > 0L) repository.getTaskById(id) else null
            val task = existing?.copy(title = title.trim(), noteId = noteId ?: existing.noteId)
                ?: Task(id = 0, title = title.trim(), noteId = noteId)
            repository.saveTask(task)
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

    fun setRecurrence(task: Task, recurrence: Recurrence) {
        viewModelScope.launch {
            repository.updateTask(task.copy(recurrence = recurrence))
        }
    }
}
