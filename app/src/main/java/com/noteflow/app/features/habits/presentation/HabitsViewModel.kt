package com.noteflow.app.features.habits.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.habits.data.repository.HabitRepository
import com.noteflow.app.features.habits.domain.HabitStats
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.DailyNoteDates
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val noteRepository: NoteRepository
) : ViewModel() {

    data class HabitRow(
        val id: Long,
        val name: String,
        val doneToday: Boolean,
        val streak: Int,
        val weeklyRate: Int
    )

    private val todayKey = DailyNoteDates.todayKey()

    private val _rows = MutableStateFlow<List<HabitRow>>(emptyList())
    val rows: StateFlow<List<HabitRow>> = _rows.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val habits = habitRepository.getActiveHabits().first()
            val doneToday = habitRepository.getActiveHabits().first().let {
                habitRepository.getDoneHabitIds(todayKey).first().toSet()
            }
            _rows.value = habits.map { habit ->
                val dates = habitRepository.doneDates(habit.id)
                HabitRow(
                    id = habit.id,
                    name = habit.name,
                    doneToday = doneToday.contains(habit.id),
                    streak = HabitStats.streak(dates, todayKey),
                    weeklyRate = HabitStats.weeklyRate(dates, todayKey)
                )
            }
        }
    }

    fun addHabit(name: String) {
        viewModelScope.launch {
            habitRepository.addHabit(name)
            refresh()
        }
    }

    fun toggleToday(id: Long) {
        viewModelScope.launch {
            habitRepository.toggle(id, todayKey)
            refresh()
            noteRepository.applyHabitSummary(todayKey, habitRepository.completedNamesOn(todayKey))
        }
    }

    fun archiveHabit(id: Long) {
        viewModelScope.launch {
            habitRepository.archiveHabit(id)
            refresh()
            noteRepository.applyHabitSummary(todayKey, habitRepository.completedNamesOn(todayKey))
        }
    }
}
