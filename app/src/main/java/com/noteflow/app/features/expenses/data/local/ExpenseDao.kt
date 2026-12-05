package com.noteflow.app.features.expenses.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    /** مصاريف الفترة [fromKey, toKey) — الأحدث الأول. */
    @Query(
        "SELECT * FROM expenses WHERE dateKey >= :fromKey AND dateKey < :toKey " +
            "ORDER BY dateKey DESC, createdAt DESC"
    )
    fun observeBetween(fromKey: String, toKey: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateKey DESC, createdAt DESC")
    suspend fun getAll(): List<ExpenseEntity>

    @Insert
    suspend fun insert(expense: ExpenseEntity): Long

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun delete(id: Long)
}
