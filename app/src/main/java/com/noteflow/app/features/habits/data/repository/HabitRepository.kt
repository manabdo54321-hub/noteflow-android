package com.noteflow.app.features.habits.data.repository

import com.noteflow.app.features.habits.data.local.HabitDao
import com.noteflow.app.features.habits.data.local.HabitEntity
import com.noteflow.app.features.habits.data.local.HabitLogEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepository @Inject constructor(
    private val habitDao: HabitDao
) {

    fun getActiveHabits(): Flow<List<HabitEntity>> = habitDao.getActiveHabits()

    fun getDoneHabitIds(dateKey: String): Flow<List<Long>> =
        habitDao.getActiveHabits().map { habits ->
            val done = habitDao.logsForDate(dateKey).map { it.habitId }.toSet()
            habits.map { it.id }.filter { done.contains(it) }
        }

    suspend fun addHabit(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return 0L
        return habitDao.insertHabit(
            HabitEntity(name = trimmed, createdAt = System.currentTimeMillis())
        )
    }

    suspend fun renameHabit(id: Long, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        habitDao.renameHabit(id, trimmed)
    }

    suspend fun archiveHabit(id: Long) = habitDao.archiveHabit(id)

    suspend fun isDone(habitId: Long, dateKey: String): Boolean =
        habitDao.isDone(habitId, dateKey) > 0

    /** بيعكس الحالة: لو معمولة بيشيلها، ولو لأ بيسجّلها. بيرجع الحالة الجديدة. */
    suspend fun toggle(habitId: Long, dateKey: String): Boolean {
        return if (isDone(habitId, dateKey)) {
            habitDao.deleteLog(habitId, dateKey)
            false
        } else {
            habitDao.insertLog(HabitLogEntity(habitId = habitId, dateKey = dateKey))
            true
        }
    }

    suspend fun doneDates(habitId: Long): Set<String> =
        habitDao.logsForHabit(habitId).map { it.dateKey }.toSet()

    suspend fun completedNamesOn(dateKey: String): List<String> =
        habitDao.completedNamesOn(dateKey)
}
