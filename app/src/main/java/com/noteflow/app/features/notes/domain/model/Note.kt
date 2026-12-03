package com.noteflow.app.features.notes.domain.model

data class Note(
    val id: Long = 0,
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    /** لو دي ملاحظة يوم، ده مفتاح اليوم (yyyy-MM-dd). */
    val dailyDate: String? = null,
    /** وقت الأرشفة. null يعني الملاحظة مش مؤرشفة. */
    val archivedAt: Long? = null
)
