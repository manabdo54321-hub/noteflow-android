package com.noteflow.app.features.expenses.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.expenses.data.local.ExpenseEntity
import com.noteflow.app.features.expenses.data.repository.ExpenseRepository
import com.noteflow.app.features.expenses.domain.ExpenseMath
import com.noteflow.app.features.expenses.domain.ExpenseSummary
import com.noteflow.app.features.notes.domain.DailyNoteDates
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExpensesViewModel @Inject constructor(
    private val repository: ExpenseRepository
) : ViewModel() {

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    val expenses: StateFlow<List<ExpenseEntity>> = _month
        .flatMapLatest { repository.observeMonth(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val summary: StateFlow<ExpenseSummary> = expenses
        .map { list -> ExpenseMath.summarize(list.map { it.category to it.amountMinor }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExpenseMath.summarize(emptyList()))

    fun previousMonth() { _month.value = _month.value.minusMonths(1) }

    fun nextMonth() { _month.value = _month.value.plusMonths(1) }

    /** بيرجع true لو اتحفظ، وfalse لو المبلغ مش صالح (الواجهة تفضل فاتحة الدايلوج). */
    fun add(amountText: String, category: String, note: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val id = repository.add(amountText, category, note, DailyNoteDates.todayKey())
            onResult(id > 0L)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }
}
