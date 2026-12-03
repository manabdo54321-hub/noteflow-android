package com.noteflow.app.features.timer.data.local

import androidx.room.*
import com.noteflow.app.features.stats.data.SessionSlice
import com.noteflow.app.features.stats.data.TaskMinutes
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE taskId = :taskId ORDER BY startTime DESC")
    fun getSessionsByTask(taskId: Long): Flow<List<SessionEntity>>

    @Query("SELECT COUNT(*) FROM sessions WHERE isWorkSession = 1")
    fun getTotalWorkSessions(): Flow<Int>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM sessions WHERE isWorkSession = 1 AND startTime >= :from")
    fun workMinutesSince(from: Long): Flow<Int>

    @Query("SELECT taskId AS taskId, SUM(durationMinutes) AS minutes FROM sessions WHERE isWorkSession = 1 AND taskId IS NOT NULL AND startTime >= :from GROUP BY taskId ORDER BY minutes DESC LIMIT 5")
    fun minutesByTaskSince(from: Long): Flow<List<TaskMinutes>>

    @Query("SELECT startTime AS startTime, durationMinutes AS minutes FROM sessions WHERE isWorkSession = 1 AND startTime >= :from ORDER BY startTime ASC")
    fun workSessionsSince(from: Long): Flow<List<SessionSlice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity): Long

    @Delete
    suspend fun deleteSession(session: SessionEntity)
}
