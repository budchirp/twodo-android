package dev.cankolay.twodo.android.presentation.viewmodel.home

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cankolay.twodo.android.domain.model.api.overview.Overview
import dev.cankolay.twodo.android.domain.model.api.task.Task
import dev.cankolay.twodo.android.domain.model.application.SessionOwner
import dev.cankolay.twodo.android.domain.model.application.SessionState
import dev.cankolay.twodo.android.domain.model.application.sessionOwner
import dev.cankolay.twodo.android.domain.usecase.api.overview.GetOverviewUseCase
import dev.cankolay.twodo.android.domain.usecase.api.overview.ObserveOverviewRevisionUseCase
import dev.cankolay.twodo.android.domain.usecase.api.overview.ObserveOverviewUseCase
import dev.cankolay.twodo.android.domain.usecase.api.task.SetTaskCompletionUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.ObserveSessionUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.ReconcileMembershipUseCase
import dev.cankolay.twodo.android.presentation.core.BaseViewModel
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.core.toOperationState
import dev.cankolay.twodo.android.presentation.viewmodel.task.TaskCompletionAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class OverviewUiState(
    val overview: Overview? = null,
    val load: OperationState = OperationState.Idle,
    val toggle: OperationState = OperationState.Idle,
)

private data class HomeRequest(val date: LocalDate, val serial: Long, val active: Boolean)

@HiltViewModel
class OverviewViewModel @Inject constructor(
    private val getOverview: GetOverviewUseCase,
    observeOverview: ObserveOverviewUseCase,
    observeRevision: ObserveOverviewRevisionUseCase,
    observeSession: ObserveSessionUseCase,
    setTaskCompletion: SetTaskCompletionUseCase,
    private val reconcileMembership: ReconcileMembershipUseCase,
) : BaseViewModel<OverviewUiState>(
    initialState = OverviewUiState(
        overview = observeOverview().value?.takeIf { it.date == LocalDate.now() },
    )
) {
    private val request = MutableStateFlow<HomeRequest?>(value = null)
    private val completion = TaskCompletionAction(viewModelScope, setTaskCompletion) { status ->
        _uiState.update { it.copy(toggle = status) }
    }
    private var ownerKey: SessionOwner? = null

    init {
        viewModelScope.launch {
            observeOverview().collect { data ->
                val date = request.value?.date ?: LocalDate.now()
                _uiState.update { it.copy(overview = data?.takeIf { overview -> overview.date == date }) }
            }
        }

        viewModelScope.launch {
            val owner = observeSession().map { session ->
                (session as? SessionState.Active)?.user
            }.distinctUntilChanged()

            combine(request, observeRevision(), owner) { page, revision, account ->
                Triple(
                    page,
                    revision,
                    account
                )
            }
                .collectLatest { (page, _, account) ->
                    if (account == null) {
                        completion.cancel()
                        ownerKey = null
                        _uiState.value = OverviewUiState()
                        return@collectLatest
                    }
                    val nextOwner = account.sessionOwner
                    if (nextOwner != ownerKey) {
                        completion.cancel()
                        ownerKey = nextOwner
                        _uiState.update { it.copy(toggle = OperationState.Idle) }
                    }
                    if (page == null || !page.active) return@collectLatest

                    _uiState.update {
                        it.copy(
                            overview = it.overview?.takeIf { data -> data.date == page.date },
                            load = OperationState.Loading
                        )
                    }
                    val result = getOverview(date = page.date)
                    _uiState.update { it.copy(load = result.toOperationState()) }

                    reconcileMembership(result, nextOwner)
                }
        }
    }

    fun refresh(date: LocalDate) {
        val current = request.value
        if (current?.active == true && current.date == date && uiState.value.load.isLoading) return
        request.value =
            HomeRequest(date = date, serial = (request.value?.serial ?: 0) + 1, active = true)
    }

    fun pause() {
        request.update { it?.copy(active = false) }
    }

    fun toggle(task: Task) = completion.toggle(task)

    fun retryToggle() = completion.retry()

}
