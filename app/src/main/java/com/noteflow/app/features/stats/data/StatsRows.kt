package com.noteflow.app.features.stats.data

/** مجموع دقايق التركيز لمهمة واحدة. */
data class TaskMinutes(val taskId: Long, val minutes: Int)

/** جلسة تركيز مختصرة لرسم الأيام. */
data class SessionSlice(val startTime: Long, val minutes: Int)
