package dev.cankolay.twodo.android.presentation.viewmodel.note

import dev.cankolay.twodo.android.domain.model.api.note.Note
import dev.cankolay.twodo.android.presentation.core.OperationState

enum class NoteSheet {
    Actions,
    Delete,
}

data class NoteEditorUiState(
    val note: Note? = null,
    val draft: Note? = null,
    val load: OperationState = OperationState.Idle,
    val save: OperationState = OperationState.Idle,
    val delete: OperationState = OperationState.Idle,
    val close: OperationState = OperationState.Idle,
    val sheet: NoteSheet? = null,
    val validate: Boolean = false,
) {
    val creating: Boolean
        get() = draft != null && note == null

    val displayedDraft: Note?
        get() = draft ?: note

    val readOnly: Boolean
        get() = close.isLoading || delete.isLoading || (creating && save.isLoading)

    val canEdit: Boolean
        get() = !readOnly && displayedDraft != null

    val canSave: Boolean
        get() = canEdit && !save.isLoading

    val titleRequired: Boolean
        get() = validate && displayedDraft?.title.isNullOrBlank()

    val changed: Boolean
        get() {
            val current = draft ?: return false
            val saved = note ?: return true

            return current.title != saved.title || current.content != saved.content
        }
}
