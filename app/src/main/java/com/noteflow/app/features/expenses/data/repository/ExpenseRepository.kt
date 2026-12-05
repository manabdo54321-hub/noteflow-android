package com.noteflow.app.features.expenses.data.repository

import com.noteflow.app.features.expenses.data.local.ExpenseDao
import com.noteflow.app.features.expenses.data.local.ExpenseEntity
import com.noteflow.app.features.expenses.domain.ExpenseMath
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpenseRepository @Inject constructor(
    private val dao: ExpenseDao
) {

    fun observeMonth(month: YearMonth): Flow<List<ExpenseEntity>> =
        dao.observeBetween(ExpenseMath.firstDayKey(month), ExpenseMath.firstDayKey(month.plusMonths(1)))

    /** بيرجع id المصروف الجديد، أو 0 لو المبلغ مش صالح (مش موجب أو شكله غلط). */
    suspend fun add(amountText: String, category: String, note: String, dateKey: String): Long {
        val minor = ExpenseMath.parseMinor(amountText) ?: return 0L
        return dao.insert(
            ExpenseEntity(
                amountMinor = minor,
                category = ExpenseMath.normalizeCategory(category),
                note = note.trim(),
                dateKey = dateKey,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun delete(id: Long) = dao.delete(id)
}
