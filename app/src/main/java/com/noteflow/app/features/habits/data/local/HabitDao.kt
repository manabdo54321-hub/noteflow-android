package com.noteflow.app.features.habits.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder, createdAt")
    fun getActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabit(id: Long): HabitEntity?

    @Insert
    suspend fun insertHabit(habit: HabitEntity): Long

    @Query("UPDATE habits SET name = :name WHERE id = :id")
    suspend fun renameHabit(id: Long, name: String)

    @Query("UPDATE habits SET isArchived = 1 WHERE id = :id")
    suspend fun archiveHabit(id: Long)

    @Query("SELECT * FROM habit_logs WHERE dateKey = :dateKey")
    suspend fun logsForDate(dateKey: String): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY dateKey")
    suspend fun logsForHabit(habitId: Long): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateKey = :dateKey")
    suspend fun deleteLog(habitId: Long, dateKey: String)

    @Query("SELECT COUNT(*) FROM habit_logs WHERE habitId = :habitId AND dateKey = :dateKey")
    suspend fun isDone(habitId: Long, dateKey: String): Int

    @Query(
        "SELECT h.name FROM habits h INNER JOIN habit_logs l ON l.habitId = h.id " +
            "WHERE l.dateKey = :dateKey AND h.isArchived = 0 ORDER BY h.sortOrder, h.createdAt"
    )
    suspend fun completedNamesOn(dateKey: String): List<String>
}
