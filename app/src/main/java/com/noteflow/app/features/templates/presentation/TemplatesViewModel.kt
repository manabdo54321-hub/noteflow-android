package com.noteflow.app.features.templates.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.templates.data.repository.TemplateRepository
import com.noteflow.app.features.templates.domain.UserTemplate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TemplatesViewModel @Inject constructor(
    private val repository: TemplateRepository
) : ViewModel() {

    private val _templates = MutableStateFlow<List<UserTemplate>>(emptyList())
    val templates: StateFlow<List<UserTemplate>> = _templates.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            repository.templates().collect { _templates.value = it }
        }
    }

    fun save(id: Long?, name: String, body: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val ok = if (id == null) {
                repository.add(name, body) != null
            } else {
                repository.update(id, name, body)
            }
            if (ok) {
                _error.value = null
                onDone()
            } else {
                _error.value = "راجع الاسم والنص"
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    fun clearError() {
        _error.value = null
    }
}
