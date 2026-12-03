package com.noteflow.app.features.expenses.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * مصروف واحد. المبلغ بيتخزن بأصغر وحدة (قرش/سنت) كـ Long عشان مفيش أخطاء تقريب،
 * والتاريخ كمفتاح yyyy-MM-dd زي باقي التطبيق.
 */
@Entity(tableName = "expenses", indices = [Index(value = ["dateKey"])])
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amountMinor: Long,
    val category: String,
    val note: String = "",
    val dateKey: String,
    val createdAt: Long
)
