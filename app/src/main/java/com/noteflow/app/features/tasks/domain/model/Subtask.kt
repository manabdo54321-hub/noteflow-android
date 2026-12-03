package com.noteflow.app.features.tasks.domain.model

/** خطوة فرعية جوه مهمة. */
data class Subtask(
    val id: Long = 0,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/** حسابات تقدم الخطوات الفرعية، من غير أي اعتماد على أندرويد. */
object SubtaskProgress {

    fun done(subtasks: List<Subtask>): Int = subtasks.count { it.isCompleted }

    fun total(subtasks: List<Subtask>): Int = subtasks.size

    /** نص مختصر زي "٢/٥" — بيرجع null لو مفيش خطوات. */
    fun label(subtasks: List<Subtask>): String? =
        if (subtasks.isEmpty()) null else "${done(subtasks)}/${total(subtasks)}"

    /** كل الخطوات خلصت (ومفيش صفر خطوات). */
    fun allDone(subtasks: List<Subtask>): Boolean =
        subtasks.isNotEmpty() && subtasks.all { it.isCompleted }
}
