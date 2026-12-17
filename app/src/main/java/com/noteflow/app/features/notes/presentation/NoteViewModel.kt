package com.noteflow.app.features.notes.presentation

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.export.NotePdfExporter
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.NewNoteIdTracker
import com.noteflow.app.features.notes.domain.NoteTitle
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.notes.domain.usecase.GetNotesUseCase
import com.noteflow.app.features.notes.domain.usecase.SaveNoteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** المدة اللي بنستنى فيها بعد آخر حرف قبل الحفظ التلقائي. قصيرة عن قصد: الحفظ لازم يبان فوري. */
const val AUTO_SAVE_DELAY_MS = 400L

@OptIn(FlowPreview::class)
@HiltViewModel
class NoteViewModel @Inject constructor(
    private val getNotesUseCase: GetNotesUseCase,
    private val saveNoteUseCase: SaveNoteUseCase,
    private val repository: NoteRepository,
    private val pdfExporter: NotePdfExporter
) : ViewModel() {

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _archivedNotes = MutableStateFlow<List<Note>>(emptyList())
    val archivedNotes: StateFlow<List<Note>> = _archivedNotes.asStateFlow()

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

    /** رسالة تصدير PDF (نجاح أو فشل) عشان الشاشة تعرضها للمستخدم. */
    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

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
        viewModelScope.launch {
            repository.getArchivedNotes().collect { _archivedNotes.value = it }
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

    private val newNoteIds = NewNoteIdTracker()

    private suspend fun doSave(title: String, content: String, requestedId: Long, archive: Boolean = false): Long {
        // الملاحظة الجديدة بتيجي هنا بـ id = 0 في كل حفظ تلقائي: بعد أول حفظ بنكمل على نفس الصف.
        val id = newNoteIds.resolve(requestedId)
        val now = System.currentTimeMillis()
        val existingNote = if (id != 0L) _notes.value.find { it.id == id } else null
        // حماية من المسح: لو الملاحظة الموجودة ليها محتوى، وجالنا محتوى فاضي (محرر لسه
        // ما اتهيّأش أو وقع)، ما نكتبش الفاضي فوق الموجود. العنوان هو اللي بيتغيّر بس.
        // بنقرا الصف الحقيقي من القاعدة: _notes مش فيه الملاحظات المؤرشفة، فالحفظ كان
        // بيمسح archivedAt (الملاحظة ترجع من الأرشيف لوحدها) وdailyDate بتاعة ملاحظة اليوم.
        val stored = if (id != 0L) repository.getNoteById(id) else null
        val keepOldContent = stored != null && content.isBlank() &&
            stored.content.isNotBlank() && stored.title == title
        val safeContent = if (keepOldContent) stored?.content ?: content else content
        val note = Note(
            id = id,
            title = title,
            content = safeContent,
            createdAt = stored?.createdAt ?: existingNote?.createdAt ?: now,
            updatedAt = now,
            dailyDate = stored?.dailyDate ?: existingNote?.dailyDate,
            archivedAt = if (archive) now else stored?.archivedAt ?: existingNote?.archivedAt
        )
        val result = saveNoteUseCase(note)
        val newId = result.getOrNull() ?: id
        result.getOrNull()?.let { newNoteIds.onSaved(it) }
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

    /**
     * أرشفة ملاحظة لسه جديدة (المحرر مش لاقيها في القايمة لأن الـ id لسه 0):
     * بنحفظها الأول (أو نستخدم الـ id اللي اتحفظ بالفعل) وبعدين نأرشفها.
     */
    fun saveAndArchive(title: String, content: String) {
        pending = null
        viewModelScope.launch {
            // الشاشة بتقفل فورًا بعد الأرشفة وبتمسح الـViewModel، فالحفظ لازم يكمل حتى لو الـscope اتلغى.
            // والملاحظة بتتسجل مؤرشفة من أول insert (من غير خطوة تانية ممكن تتقطع).
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                val knownId = _savedNoteId.value ?: 0L
                if (NoteTitle.hasSomethingToSave(title, content)) {
                    doSave(title, content, knownId, archive = true)
                } else if (knownId != 0L) {
                    repository.archiveNote(knownId)
                }
            }
        }
    }

    fun archiveNote(note: Note) {
        viewModelScope.launch { repository.archiveNote(note.id) }
    }

    fun restoreNote(note: Note) {
        viewModelScope.launch { repository.restoreNote(note.id) }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun clearError() { _error.value = null }

    /**
     * تصدير الملاحظة الحالية إلى PDF في المكان اللي المستخدم اختاره (SAF).
     * العنوان والمحتوى بييجوا من الشاشة نفسها، مش من قاعدة البيانات،
     * عشان اللي بيتصدّر هو اللي مكتوب قدامه بالظبط.
     */
    fun exportPdf(
        uri: Uri,
        resolver: ContentResolver,
        title: String,
        content: String,
        createdAt: Long,
        updatedAt: Long
    ) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val note = Note(
                        title = title,
                        content = content,
                        createdAt = createdAt,
                        updatedAt = updatedAt
                    )
                    val stream = resolver.openOutputStream(uri)
                        ?: throw IllegalStateException("مش قادر أفتح مكان الحفظ")
                    stream.use { out -> pdfExporter.export(note, out) }
                }
            }
            _exportMessage.value = result.fold(
                onSuccess = { "تم تصدير PDF · ${it.pages} صفحة" },
                onFailure = { "فشل تصدير PDF: ${it.message ?: "خطأ غير معروف"}" }
            )
        }
    }

    fun clearExportMessage() { _exportMessage.value = null }
}
