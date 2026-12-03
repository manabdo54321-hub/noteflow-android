package com.noteflow.app.features.templates.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** قالب المستخدم المخزّن. */
@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val body: String,
    val createdAt: Long,
    val updatedAt: Long
)
