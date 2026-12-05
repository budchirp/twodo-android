package dev.cankolay.twodo.android.presentation.viewmodel.task

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cankolay.twodo.android.domain.model.api.ApiResult
import dev.cankolay.twodo.android.domain.model.api.task.FieldChange
import dev.cankolay.twodo.android.domain.model.application.SessionOwner
import dev.cankolay.twodo.android.domain.model.application.SessionState
import dev.cankolay.twodo.android.domain.model.application.sessionOwner
import dev.cankolay.twodo.android.domain.usecase.api.couple.GetCoupleUseCase
import dev.cankolay.twodo.android.domain.usecase.api.task.CreateTaskUseCase
import dev.cankolay.twodo.android.domain.usecase.api.task.DeleteTaskUseCase
import dev.cankolay.twodo.android.domain.usecase.api.task.GetTaskUseCase
import dev.cankolay.twodo.android.domain.usecase.api.task.UpdateTaskUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.ObserveSessionUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.ReconcileMembershipUseCase
import dev.cankolay.twodo.android.presentation.core.BaseViewModel
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.core.toOperationState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val getTask: GetTaskUseCase,
    private val createTask: CreateTaskUseCase,
    private val updateTask: UpdateTaskUseCase,
    private val deleteTask: DeleteTaskUseCase,
    private val getCouple: GetCoupleUseCase,
    private val reconcileMembership: ReconcileMembershipUseCase,
    observeSession: ObserveSessionUseCase,
) : BaseViewModel<TaskUiState>(initialState = TaskUiState()) {
    private var initialized = false
    private var id: String? = null
    private var loadJob: Job? = null
    private var membersJob: Job? = null
    private var mutationJob: Job? = null
    private var owner: SessionOwner? = null

    init {
        viewModelScope.launch {
            observeSession().collect { session ->
                val user = (session as? SessionState.Active)?.user
                val next = user?.sessionOwner

                if (owner != null && next != owner) {
                    loadJob?.cancel()
                    membersJob?.cancel()
                    mutationJob?.cancel()
                    _uiState.value = TaskUiState(finished = true)
                } else {
                    _uiState.update {
                        it.copy(
                            userId = user?.id,
                            members = user?.couple?.users.orEmpty()
                        )
                    }
                }

                owner = next
            }
        }
    }

    fun initialize(id: String?) {
        if (initialized) return
        initialized = true
        this.id = id
        if (id != null) load()
        loadMembers()
    }

    fun loadMembers() {
        if (membersJob?.isActive == true) return
        _uiState.update { it.copy(membersLoad = OperationState.Loading) }

        membersJob = viewModelScope.launch {
            val result = getCouple()
            _uiState.update {
                it.copy(
                    members = if (result is ApiResult.Success) result.data.users else it.members,
                    membersLoad = result.toOperationState(),
                )
            }
            reconcileMembership(result = result)
        }
    }

    fun load() {
        val taskId = id ?: return
        if (loadJob?.isActive == true || uiState.value.editor.busy) return
        _uiState.update { it.copy(editor = it.editor.copy(load = OperationState.Loading)) }

        loadJob = viewModelScope.launch {
            val result = getTask(id = taskId)
            _uiState.update { state ->
                val editor = if (result is ApiResult.Success) state.editor.withTask(result.data)
                else state.editor.copy(load = result.toOperationState())
                state.copy(editor = editor)
            }
            reconcileMembership(result = result)
        }
    }

    fun updateTitle(value: String) = draft { it.copy(title = value, save = OperationState.Idle) }

    fun updateDescription(value: String) =
        draft { it.copy(description = value, save = OperationState.Idle) }

    fun updateDueDate(value: LocalDate?) =
        draft { it.copy(dueDate = value, save = OperationState.Idle) }

    fun updateAssignee(value: String?) =
        draft { it.copy(assignedToUserId = value, save = OperationState.Idle) }

    fun updateCompleted(value: Boolean) =
        draft { it.copy(completed = value, save = OperationState.Idle) }

    private fun draft(block: (TaskEditorState) -> TaskEditorState) {
        _uiState.update { if (it.editor.busy) it else it.copy(editor = block(it.editor)) }
    }

    fun save() {
        val editor = uiState.value.editor
        if (!editor.canEdit(creating = id == null) || mutationJob?.isActive == true) return

        if (!editor.valid) {
            _uiState.update { it.copy(editor = editor.copy(validate = true)) }
            return
        }

        if (!editor.changed) {
            _uiState.update { it.copy(finished = true) }
            return
        }

        mutate({ copy(save = it) }) {
            val original = editor.original
            if (original == null) {
                createTask(
                    title = editor.title,
                    description = editor.description,
                    dueDate = editor.dueDate,
                    assignedToUserId = editor.assignedToUserId,
                )
            } else {
                updateTask(
                    id = original.id,
                    title = editor.title.trim().takeIf { it != original.title },
                    description = editor.description.takeIf { it != original.description },
                    completed = editor.completed.takeIf { it != original.completed },
                    dueDate = if (editor.dueDate != original.dueDate) FieldChange(editor.dueDate) else null,
                    assignedToUserId = if (editor.assignedToUserId != original.assignedToUserId) FieldChange(
                        editor.assignedToUserId
                    ) else null,
                )
            }
        }
    }

    fun delete() {
        val taskId = id ?: return
        mutate({ copy(delete = it) }) { deleteTask(id = taskId) }
    }

    private fun mutate(
        applyStatus: TaskEditorState.(OperationState) -> TaskEditorState,
        operation: suspend () -> ApiResult<*>,
    ) {
        if (uiState.value.editor.busy || mutationJob?.isActive == true) return
        _uiState.update { it.copy(editor = it.editor.applyStatus(OperationState.Loading)) }

        mutationJob = viewModelScope.launch {
            val result = operation()
            val status = result.toOperationState()
            _uiState.update {
                it.copy(editor = it.editor.applyStatus(status), finished = status.succeeded)
            }
            reconcileMembership(result)
        }
    }

    fun clearDeleteError() = draft { it.copy(delete = OperationState.Idle) }
}
