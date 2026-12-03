package com.noteflow.app.features.notes.domain.usecase

import com.noteflow.app.features.notes.domain.NoteTitle
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.notes.data.repository.NoteRepository
import javax.inject.Inject

class SaveNoteUseCase @Inject constructor(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(note: Note): Result<Long> {
        // العنوان بيتولد من المحتوى لو المستخدم مكتبوش (وده كان سبب ضياع الملاحظات).
        val title = NoteTitle.resolve(note.title, note.content)
        if (!NoteTitle.hasSomethingToSave(title, note.content)) {
            return Result.failure(Exception("مفيش حاجة تتحفظ"))
        }
        return Result.success(repository.saveNote(note.copy(title = title)))
    }
}
