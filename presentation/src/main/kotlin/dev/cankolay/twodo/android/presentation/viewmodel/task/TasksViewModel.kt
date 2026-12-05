package dev.cankolay.twodo.android.presentation.viewmodel.task

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cankolay.twodo.android.domain.model.api.task.Task
import dev.cankolay.twodo.android.domain.model.application.SessionState
import dev.cankolay.twodo.android.domain.model.application.sessionOwner
import dev.cankolay.twodo.android.domain.usecase.api.task.GetTasksUseCase
import dev.cankolay.twodo.android.domain.usecase.api.task.ObserveTasksUseCase
import dev.cankolay.twodo.android.domain.usecase.api.task.SetTaskCompletionUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.ObserveSessionUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.ReconcileMembershipUseCase
import dev.cankolay.twodo.android.presentation.core.BaseViewModel
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.core.toOperationState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    observeTasks: ObserveTasksUseCase,
    observeSession: ObserveSessionUseCase,
    private val getTasks: GetTasksUseCase,
    setTaskCompletion: SetTaskCompletionUseCase,
    private val reconcileMembership: ReconcileMembershipUseCase,
) : BaseViewModel<TasksUiState>(initialState = TasksUiState(tasks = observeTasks().value)) {
    private var loadJob: Job? = null
    private val completion = TaskCompletionAction(viewModelScope, setTaskCompletion) { status ->
        _uiState.update { it.copy(toggle = status) }
    }

    init {
        viewModelScope.launch {
            observeTasks().collect { tasks ->
                if (tasks == null && uiState.value.tasks != null) {
                    cancelRequests()
                    _uiState.value = TasksUiState()
                } else {
                    _uiState.update { it.copy(tasks = tasks) }
                }
            }
        }

        viewModelScope.launch {
            observeSession()
                .map { session ->
                    val user = (session as? SessionState.Active)?.user
                    val couple = user?.couple

                    if (user?.profileCompleted == true && couple != null) {
                        user.sessionOwner
                    } else {
                        null
                    }
                }
                .distinctUntilChanged()
                .collect { owner ->
                    cancelRequests()
                    _uiState.value =
                        TasksUiState(tasks = if (owner != null) observeTasks().value else null)

                    if (owner != null) fetch(forceRefresh = true)
                }
        }
    }

    fun fetch(forceRefresh: Boolean = false) {
        if (loadJob?.isActive == true) return

        _uiState.update { it.copy(load = OperationState.Loading) }

        loadJob = viewModelScope.launch {
            val result = getTasks(forceRefresh = forceRefresh)

            _uiState.update { it.copy(load = result.toOperationState()) }
            reconcileMembership(result = result)
        }
    }

    fun toggle(task: Task) = completion.toggle(task)

    fun retryToggle() = completion.retry()

    private fun cancelRequests() {
        loadJob?.cancel()
        completion.cancel()
    }
}
