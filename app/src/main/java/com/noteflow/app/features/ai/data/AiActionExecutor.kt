package com.noteflow.app.features.ai.data

import com.noteflow.app.features.ai.domain.AiDeleteCandidate
import com.noteflow.app.features.ai.domain.AiDeleteResolution
import com.noteflow.app.features.ai.domain.AiDeleteResolver
import com.noteflow.app.features.ai.domain.AiDeleteTargetType
import com.noteflow.app.features.ai.domain.AiItemMatcher
import com.noteflow.app.features.ai.domain.AiMatchResult
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.tasks.data.repository.TaskRepository
import com.noteflow.app.features.tasks.domain.model.Task
import com.noteflow.app.features.tasks.domain.model.TaskPriority
import com.noteflow.app.features.timer.presentation.TimerViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiActionExecutor @Inject constructor(
    private val taskRepository: TaskRepository,
    private val noteRepository: NoteRepository
) {
    var timerViewModel: TimerViewModel? = null

    /** حذف مستني تأكيد من المستخدم — مفيش أي حذف بيحصل قبل ما يتأكد. */
    private val _pendingDelete = MutableStateFlow<AiDeleteResolution.Confirmation?>(null)
    val pendingDelete: StateFlow<AiDeleteResolution.Confirmation?> = _pendingDelete.asStateFlow()

    /** إكمال مهمة مستني تأكيد من المستخدم. */
    private val _pendingComplete = MutableStateFlow<List<AiDeleteCandidate>?>(null)
    val pendingComplete: StateFlow<List<AiDeleteCandidate>?> = _pendingComplete.asStateFlow()

    suspend fun execute(action: AiAction): String {
        return when (action) {
            is AiAction.AddTask -> {
                val priority = when (action.priority.uppercase()) {
                    "HIGH" -> TaskPriority.HIGH
                    "LOW" -> TaskPriority.LOW
                    else -> TaskPriority.MEDIUM
                }
                taskRepository.saveTask(Task(title = action.title, priority = priority))
                "✅ تمت إضافة المهمة: ${action.title}"
            }
            is AiAction.CompleteTask -> requestComplete(action.title)
            is AiAction.DeleteTask -> requestDelete(AiDeleteTargetType.TASK, action.title)
            is AiAction.AddNote -> {
                noteRepository.saveNote(Note(title = action.title, content = action.content))
                "📝 تمت إضافة الملاحظة: ${action.title}"
            }
            is AiAction.DeleteNote -> requestDelete(AiDeleteTargetType.NOTE, action.title)
            is AiAction.StartTimer -> {
                timerViewModel?.setCustomDuration(0, action.minutes)
                timerViewModel?.start()
                "⏱️ بدأ التايمر ${action.minutes} دقيقة"
            }
            is AiAction.StopTimer -> {
                timerViewModel?.pause()
                "⏹️ تم إيقاف التايمر"
            }
            is AiAction.CreatePlan -> {
                val content = action.items.mapIndexed { i, item -> "${i+1}. $item" }.joinToString("\n")
                noteRepository.saveNote(Note(title = action.title, content = content))
                "📋 تم إنشاء الخطة: ${action.title}"
            }
            else -> ""
        }
    }

    /** بيجهّز قائمة العناصر المطابقة ويسأل المستخدم — مش بيحذف حاجة. */
    private suspend fun requestDelete(targetType: AiDeleteTargetType, query: String): String {
        val items = when (targetType) {
            AiDeleteTargetType.TASK -> taskRepository.getAllTasks().first()
                .map { AiDeleteCandidate(it.id, it.title) }
            AiDeleteTargetType.NOTE -> noteRepository.getAllNotes().first()
                .map { AiDeleteCandidate(it.id, it.title) }
        }
        return when (val resolution = AiDeleteResolver.resolve(targetType, query, items)) {
            is AiDeleteResolution.NotFound -> resolution.message
            is AiDeleteResolution.Confirmation -> {
                _pendingDelete.value = resolution
                AiDeleteResolver.promptMessage(resolution)
            }
        }
    }

    /** بيجهّز قائمة المهام المطابقة ويسأل المستخدم — مش بيعلّم حاجة كمكتملة. */
    private suspend fun requestComplete(query: String): String {
        val items = taskRepository.getAllTasks().first().map { AiDeleteCandidate(it.id, it.title) }
        return when (val result = AiItemMatcher.match(query, items, "المهمة")) {
            is AiMatchResult.NotFound -> result.message
            is AiMatchResult.Matches -> {
                _pendingComplete.value = result.candidates
                AiItemMatcher.completionPrompt(result.candidates)
            }
        }
    }

    /** الإكمال الفعلي — بيحصل بس بعد ما المستخدم يختار ويأكّد. */
    suspend fun confirmPendingComplete(candidateId: Long): String {
        val pending = _pendingComplete.value ?: return "مفيش إكمال مستني تأكيد"
        if (pending.none { it.id == candidateId }) return "❌ المهمة دي مش من ضمن اللي طلبت تكمّلها"
        _pendingComplete.value = null

        val task = taskRepository.getAllTasks().first().firstOrNull { it.id == candidateId }
            ?: return "❌ مش لاقي المهمة دي"
        taskRepository.setCompleted(task.id, true)
        return "✅ تم إكمال المهمة: ${task.title}"
    }

    fun cancelPendingComplete() {
        _pendingComplete.value = null
    }

    /** الحذف الفعلي — بيحصل بس بعد ما المستخدم يختار ويأكّد. */
    suspend fun confirmPendingDelete(candidateId: Long): String {
        val pending = _pendingDelete.value ?: return "مفيش حذف مستني تأكيد"
        val candidate = pending.candidates.firstOrNull { it.id == candidateId }
            ?: return "❌ العنصر ده مش من ضمن اللي طلبت تحذفه"
        _pendingDelete.value = null

        return when (pending.targetType) {
            AiDeleteTargetType.TASK -> {
                val task = taskRepository.getAllTasks().first().firstOrNull { it.id == candidateId }
                if (task == null) "❌ مش لاقي المهمة دي" else {
                    taskRepository.deleteTask(task)
                    "🗑️ تم حذف المهمة: ${task.title}"
                }
            }
            AiDeleteTargetType.NOTE -> {
                val note = noteRepository.getAllNotes().first().firstOrNull { it.id == candidateId }
                if (note == null) "❌ مش لاقي الملاحظة دي" else {
                    noteRepository.deleteNote(note)
                    "🗑️ تم حذف الملاحظة: ${note.title}"
                }
            }
        }
    }

    /** المستخدم لغى الحذف. */
    fun cancelPendingDelete() {
        _pendingDelete.value = null
    }
}
