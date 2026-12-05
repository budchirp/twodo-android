package dev.cankolay.twodo.android.presentation.viewmodel.note


import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cankolay.twodo.android.domain.usecase.api.note.CreateNoteUseCase
import dev.cankolay.twodo.android.domain.usecase.api.note.DeleteNoteUseCase
import dev.cankolay.twodo.android.domain.usecase.api.note.GetNoteUseCase
import dev.cankolay.twodo.android.domain.usecase.api.note.UpdateNoteUseCase
import javax.inject.Inject

@HiltViewModel
class NoteEditorViewModel @Inject constructor(
    getNote: GetNoteUseCase,
    createNote: CreateNoteUseCase,
    updateNote: UpdateNoteUseCase,
    deleteNote: DeleteNoteUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val editor = NoteDraftController(
        viewModelScope, getNote, createNote, updateNote, deleteNote, savedStateHandle,
    )
    val uiState = editor.uiState

    fun createDraft() = editor.createDraft()
    fun load(id: String, forceRefresh: Boolean = false) = editor.load(id, forceRefresh)
    fun updateTitle(title: String) = editor.updateTitle(title)
    fun updateContent(content: String) = editor.updateContent(content)
    fun openActions() = editor.openActions()
    fun askDelete() = editor.askDelete()
    fun dismiss() = editor.dismiss()
    fun close() = editor.close()
    fun submit() = editor.submit()
    fun delete() = editor.delete()
}
