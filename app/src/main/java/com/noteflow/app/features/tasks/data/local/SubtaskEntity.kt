package com.noteflow.app.features.tasks.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.noteflow.app.features.tasks.domain.model.Subtask

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain() = Subtask(id = id, taskId = taskId, title = title, isCompleted = isCompleted, createdAt = createdAt)

    companion object {
        fun fromDomain(subtask: Subtask) = SubtaskEntity(
            id = subtask.id,
            taskId = subtask.taskId,
            title = subtask.title,
            isCompleted = subtask.isCompleted,
            createdAt = subtask.createdAt
        )
    }
}
