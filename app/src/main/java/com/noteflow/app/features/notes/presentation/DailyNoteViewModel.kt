package com.noteflow.app.features.notes.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.DailyNoteDates
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** بيفتح ملاحظة اليوم (أو ينشئها) وبيبلّغ الشاشة بالملاحظة اللي لازم تتفتح. */
@HiltViewModel
class DailyNoteViewModel @Inject constructor(
    private val repository: NoteRepository
) : ViewModel() {

    private val _openNoteId = MutableStateFlow<Long?>(null)
    val openNoteId: StateFlow<Long?> = _openNoteId.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun openDailyNote(dateKey: String = DailyNoteDates.todayKey()) {
        viewModelScope.launch {
            val id = repository.getOrCreateDailyNote(dateKey)
            if (id > 0L) _openNoteId.value = id else _error.value = "مش قادر أفتح ملاحظة اليوم"
        }
    }

    fun consumeOpenRequest() {
        _openNoteId.value = null
    }

    fun clearError() {
        _error.value = null
    }
}
