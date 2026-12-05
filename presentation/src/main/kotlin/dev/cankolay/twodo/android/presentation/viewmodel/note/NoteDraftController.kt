package dev.cankolay.twodo.android.presentation.viewmodel.note

import androidx.lifecycle.SavedStateHandle
import dev.cankolay.twodo.android.domain.model.api.ApiResult
import dev.cankolay.twodo.android.domain.model.api.note.Note
import dev.cankolay.twodo.android.domain.usecase.api.note.CreateNoteUseCase
import dev.cankolay.twodo.android.domain.usecase.api.note.DeleteNoteUseCase
import dev.cankolay.twodo.android.domain.usecase.api.note.GetNoteUseCase
import dev.cankolay.twodo.android.domain.usecase.api.note.UpdateNoteUseCase
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.core.toOperationState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class NoteDraftController(
    private val scope: CoroutineScope,
    private val getNote: GetNoteUseCase,
    private val createNote: CreateNoteUseCase,
    private val updateNote: UpdateNoteUseCase,
    private val deleteNote: DeleteNoteUseCase,
    private val savedStateHandle: SavedStateHandle,
) {
    private val _uiState = MutableStateFlow(NoteEditorUiState())
    val uiState = _uiState.asStateFlow()

    private val saveMutex = Mutex()

    private var saveJob: Job? = null

    private var loadJob: Job? = null

    fun createDraft() {
        if (uiState.value.draft != null) return
        _uiState.value = NoteEditorUiState(
            draft = Note(
                id = "",
                title = savedStateHandle.get<String>("title").orEmpty(),
                content = savedStateHandle.get<String>("content").orEmpty(),
                createdAt = "",
                updatedAt = "",
            ),
        )
    }

    private fun schedule() {
        if (uiState.value.creating) return
        saveJob?.cancel()

        saveJob = scope.launch {
            delay(timeMillis = 700L)

            // New edits cancel the delay, not an in-flight write.
            scope.launch { saveDraft() }
        }
    }

    fun load(id: String, forceRefresh: Boolean = false) {
        if (loadJob?.isActive == true || (!forceRefresh && uiState.value.draft?.id == id)) return

        _uiState.update {
            if (it.draft != null && it.draft.id != id) NoteEditorUiState(load = OperationState.Loading)
            else it.copy(load = OperationState.Loading)
        }

        loadJob = scope.launch {
            val result = getNote(id = id, forceRefresh = forceRefresh)

            val saved = (result as? ApiResult.Success)?.data

            val draft = uiState.value.draft ?: saved?.let {
                if (savedStateHandle.get<String>("noteId") == id)
                    it.copy(
                        title = savedStateHandle.get<String>("title") ?: it.title,
                        content = savedStateHandle.get<String>("content") ?: it.content,
                    )
                else it
            }

            _uiState.update {
                it.copy(
                    note = saved ?: it.note,
                    load = result.toOperationState(),
                    draft = draft ?: it.draft,
                )
            }

            if (uiState.value.changed) schedule()
        }
    }

    fun updateTitle(title: String) = updateDraft { copy(title = title) }

    fun updateContent(content: String) = updateDraft { copy(content = content) }

    private fun updateDraft(transform: Note.() -> Note) {
        if (
            uiState.value.close.isLoading ||
            uiState.value.close.succeeded ||
            uiState.value.delete != OperationState.Idle
        )
            return

        val draft = uiState.value.draft ?: return

        val updated = draft.transform()

        if (updated == draft) return

        _uiState.update { it.copy(draft = updated, save = OperationState.Idle) }

        savedStateHandle["noteId"] = updated.id
        savedStateHandle["title"] = updated.title
        savedStateHandle["content"] = updated.content

        schedule()
    }

    fun openActions() {
        _uiState.update { it.copy(sheet = NoteSheet.Actions) }
    }

    fun askDelete() {
        _uiState.update { it.copy(sheet = NoteSheet.Delete, delete = OperationState.Idle) }
    }

    fun dismiss() {
        if (uiState.value.delete.isLoading) return

        _uiState.update { it.copy(sheet = null, delete = OperationState.Idle) }
    }

    fun close() {
        if (uiState.value.close.isLoading || uiState.value.delete != OperationState.Idle) return

        if (uiState.value.creating) {
            clearSavedDraft()
            _uiState.update { it.copy(close = OperationState.Success) }
            return
        }

        _uiState.update { it.copy(close = OperationState.Loading) }

        scope.launch {
            val result = saveDraft()

            _uiState.update { it.copy(close = result) }
        }
    }

    fun submit() {
        if (uiState.value.save.isLoading || uiState.value.close.isLoading ||
            uiState.value.delete != OperationState.Idle
        ) return

        saveJob?.cancel()
        _uiState.update { it.copy(save = OperationState.Loading) }

        scope.launch {
            val result = saveDraft()
            if (result.succeeded) {
                _uiState.update { it.copy(close = result) }
            }
        }
    }

    fun delete() {
        if (uiState.value.delete.isLoading) return

        val id = uiState.value.note?.id ?: return

        _uiState.update { it.copy(delete = OperationState.Loading) }

        scope.launch {
            saveMutex.withLock {
                val result = deleteNote(id = id)

                _uiState.update {
                    it.copy(
                        delete = result.toOperationState(),
                        sheet = if (result is ApiResult.Success) null else it.sheet,
                    )
                }

                if (result is ApiResult.Success) clearSavedDraft()
            }
        }
    }

    private suspend fun saveDraft(): OperationState = saveMutex.withLock {
        if (uiState.value.delete != OperationState.Idle || uiState.value.close.succeeded)
            return@withLock OperationState.Success

        while (uiState.value.changed && uiState.value.delete == OperationState.Idle) {
            val draft = uiState.value.draft ?: break

            if (draft.title.isBlank()) {
                _uiState.update { it.copy(validate = true, save = OperationState.Idle) }
                return@withLock OperationState.Idle
            }

            _uiState.update { it.copy(save = OperationState.Loading) }

            val result = if (uiState.value.creating) {
                createNote(title = draft.title.trim(), content = draft.content)
            } else {
                updateNote(id = draft.id, note = draft)
            }

            when (result) {
                is ApiResult.Failure -> {
                    _uiState.update { it.copy(save = result.toOperationState()) }

                    return@withLock result.toOperationState()
                }

                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            note = result.data,
                            save = result.toOperationState(),
                            draft = if (it.draft == draft) result.data else it.draft,
                        )
                    }

                    if (!uiState.value.changed) clearSavedDraft()
                }
            }
        }

        if (!uiState.value.changed) {
            _uiState.update { it.copy(save = if (it.note != null) OperationState.Success else OperationState.Idle) }

            clearSavedDraft()
        }

        OperationState.Success
    }

    private fun clearSavedDraft() {
        savedStateHandle.remove<String>(key = "noteId")
        savedStateHandle.remove<String>(key = "title")
        savedStateHandle.remove<String>(key = "content")
    }
}
