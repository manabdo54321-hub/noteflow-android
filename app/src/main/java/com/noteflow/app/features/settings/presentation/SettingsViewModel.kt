package com.noteflow.app.features.settings.presentation

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.backup.BackupCounts
import com.noteflow.app.features.backup.NotesBackupManager
import com.noteflow.app.features.goals.domain.repository.GoalRepository
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.tasks.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val backupManager: NotesBackupManager,
    noteRepository: NoteRepository,
    taskRepository: TaskRepository,
    goalRepository: GoalRepository
) : ViewModel() {

    val counts: StateFlow<BackupCounts> = combine(
        noteRepository.getAllNotes(),
        taskRepository.getAllTasks(),
        goalRepository.getAllGoals()
    ) { notes, tasks, goals ->
        BackupCounts(notes.size, tasks.size, goals.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BackupCounts())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun export(resolver: ContentResolver, uri: Uri) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _message.value = try {
                val result = backupManager.exportToZip(resolver, uri)
                "تم التصدير · " + result.summary()
            } catch (e: Exception) {
                "التصدير فشل: " + (e.message ?: "خطأ غير معروف")
            }
            _busy.value = false
        }
    }

    fun import(resolver: ContentResolver, uri: Uri) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _message.value = try {
                val result = backupManager.importFromZip(resolver, uri)
                "تم الاستيراد · " + result.summary()
            } catch (e: Exception) {
                "الاستيراد فشل: " + (e.message ?: "خطأ غير معروف")
            }
            _busy.value = false
        }
    }

    fun importVault(resolver: ContentResolver, treeUri: Uri) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _message.value = try {
                val result = backupManager.importFromVault(resolver, treeUri)
                if (result.notes == 0) {
                    "مفيش ملاحظات جديدة اتضافت · يمكن كلها موجودة عندك بالفعل"
                } else {
                    "تم استيراد ${result.notes} ملاحظة من Obsidian"
                }
            } catch (e: Exception) {
                "الاستيراد فشل: " + (e.message ?: "خطأ غير معروف")
            }
            _busy.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
