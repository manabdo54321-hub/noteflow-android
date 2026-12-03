package com.noteflow.app.features.notes.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.NoteTitle
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.notes.domain.usecase.GetNotesUseCase
import com.noteflow.app.features.notes.domain.usecase.SaveNoteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import javax.inject.Inject

/** المدة اللي بنستنى فيها بعد آخر حرف قبل الحفظ التلقائي. قصيرة عن قصد: الحفظ لازم يبان فوري. */
const val AUTO_SAVE_DELAY_MS = 400L

@OptIn(FlowPreview::class)
@HiltViewModel
class NoteViewModel @Inject constructor(
    private val getNotesUseCase: GetNotesUseCase,
    private val saveNoteUseCase: SaveNoteUseCase,
    private val repository: NoteRepository
) : ViewModel() {

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _backlinks = MutableStateFlow<List<Note>>(emptyList())
    val backlinks: StateFlow<List<Note>> = _backlinks.asStateFlow()

    // savedNoteId - بنحفظ الـ id الحقيقي بعد اول save
    private val _savedNoteId = MutableStateFlow<Long?>(null)
    val savedNoteId: StateFlow<Long?> = _savedNoteId.asStateFlow()

    /** وقت آخر حفظ ناجح، عشان الشاشة تعرض «تم الحفظ» على الحقيقة مش على مؤقت. */
    private val _lastSavedAt = MutableStateFlow<Long?>(null)
    val lastSavedAt: StateFlow<Long?> = _lastSavedAt.asStateFlow()

    private val _autoSaveContent = MutableStateFlow<Triple<String, String, Long>?>(null)

    /** آخر نص مستني حفظ، عشان نقدر نحفظه فورًا قبل ما الشاشة تقفل. */
    @Volatile
    private var pending: Triple<String, String, Long>? = null

    init {
        loadNotes()
        setupAutoSave()
    }

    private fun loadNotes() {
        viewModelScope.launch {
            getNotesUseCase().collect { _notes.value = it }
        }
    }

    @OptIn(FlowPreview::class)
    private fun setupAutoSave() {
        viewModelScope.launch {
            _autoSaveContent
                .drop(1)
                .debounce(AUTO_SAVE_DELAY_MS)
                .collect { triple ->
                    triple?.let { (title, content, id) ->
                        if (NoteTitle.hasSomethingToSave(title, content)) {
                            doSave(title, content, id)
                            pending = null
                        }
                    }
                }
        }
    }

    private suspend fun doSave(title: String, content: String, id: Long): Long {
        val now = System.currentTimeMillis()
        val existingNote = if (id != 0L) _notes.value.find { it.id == id } else null
        val note = Note(
            id = id,
            title = title,
            content = content,
            createdAt = existingNote?.createdAt ?: now,
            updatedAt = now
        )
        val result = saveNoteUseCase(note)
        val newId = result.getOrNull() ?: id
        if (_savedNoteId.value == null && newId != 0L) {
            _savedNoteId.value = newId
        }
        result.onSuccess { _lastSavedAt.value = now }
        result.onFailure { _error.value = it.message }
        return newId
    }

    fun triggerAutoSave(title: String, content: String, id: Long) {
        pending = Triple(title, content, id)
        _autoSaveContent.value = Triple(title, content, id)
    }

    /** حفظ فوري للنص المستني (بنستخدمه لما الشاشة تقفل أو المستخدم يضغط رجوع). */
    fun flushAutoSave() {
        val triple = pending ?: return
        pending = null
        viewModelScope.launch {
            val (title, content, id) = triple
            if (NoteTitle.hasSomethingToSave(title, content)) doSave(title, content, id)
        }
    }

    fun saveNote(title: String, content: String, id: Long = 0) {
        pending = null
        viewModelScope.launch {
            if (NoteTitle.hasSomethingToSave(title, content)) doSave(title, content, id)
        }
    }

    fun loadBacklinks(noteTitle: String, noteId: Long) {
        viewModelScope.launch {
            repository.getBacklinks(noteTitle, noteId).collect {
                _backlinks.value = it
            }
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun clearError() { _error.value = null }
}
