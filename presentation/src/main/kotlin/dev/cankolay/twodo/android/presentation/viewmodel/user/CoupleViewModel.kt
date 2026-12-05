package dev.cankolay.twodo.android.presentation.viewmodel.user

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cankolay.twodo.android.domain.model.api.ApiResult
import dev.cankolay.twodo.android.domain.model.api.user.Couple
import dev.cankolay.twodo.android.domain.model.api.user.User
import dev.cankolay.twodo.android.domain.model.application.SessionOwner
import dev.cankolay.twodo.android.domain.model.application.SessionState
import dev.cankolay.twodo.android.domain.model.application.sessionOwner
import dev.cankolay.twodo.android.domain.usecase.api.couple.GetCoupleUseCase
import dev.cankolay.twodo.android.domain.usecase.api.couple.LeaveCoupleUseCase
import dev.cankolay.twodo.android.domain.usecase.api.couple.UpdateRelationshipDateUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.ObserveSessionUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.RefreshSessionUseCase
import dev.cankolay.twodo.android.presentation.core.BaseViewModel
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.core.toOperationState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class CoupleUiState(
    val user: User? = null,
    val couple: Couple? = null,
    val dateResult: OperationState = OperationState.Idle,
    val dateDraft: LocalDate? = null,
    val load: OperationState = OperationState.Idle,
    val result: OperationState = OperationState.Idle,
    val showLeave: Boolean = false,
) {
    val date: LocalDate?
        get() = when (dateResult) {
            OperationState.Loading, is OperationState.Failure -> dateDraft
            else -> couple?.relationshipStartDate
        }
}

@HiltViewModel
class CoupleViewModel @Inject constructor(
    private val observeSession: ObserveSessionUseCase,
    private val refreshSession: RefreshSessionUseCase,
    private val leaveCouple: LeaveCoupleUseCase,
    private val getCouple: GetCoupleUseCase,
    private val updateDate: UpdateRelationshipDateUseCase,
) : BaseViewModel<CoupleUiState>(
    initialState = CoupleUiState(user = (observeSession().value as? SessionState.Active)?.user)
) {

    private var loadJob: Job? = null
    private var dateJob: Job? = null
    private var owner: SessionOwner? = null

    init {
        viewModelScope.launch {
            observeSession().collect { session ->
                val user = (session as? SessionState.Active)?.user
                val nextOwner = user?.sessionOwner
                if (nextOwner != owner) {
                    loadJob?.cancel()
                    dateJob?.cancel()
                    if (owner != null) _uiState.value = CoupleUiState()
                    owner = nextOwner
                }
                _uiState.update {
                    when (session) {
                        is SessionState.Active -> it.copy(
                            user = session.user,
                            couple = session.user.couple,
                            load = if (it.user == null && it.load.isLoading)
                                OperationState.Success else it.load,
                        )

                        is SessionState.Failed -> it.copy(load = OperationState.Failure(error = session.error))
                        SessionState.Starting -> CoupleUiState(load = OperationState.Loading)
                        SessionState.SignedOut -> CoupleUiState()
                        SessionState.ProfileRequired -> it.copy(
                            user = null,
                            couple = null,
                            load = OperationState.Idle
                        )
                    }
                }
            }
        }
        refresh()
    }

    fun confirm() {
        if (uiState.value.result.isLoading) return

        _uiState.update { it.copy(showLeave = true, result = OperationState.Idle) }
    }

    fun dismiss() {
        if (uiState.value.result.isLoading) return

        _uiState.update { it.copy(showLeave = false, result = OperationState.Idle) }
    }

    fun refresh() {
        if (loadJob?.isActive == true) return

        if (uiState.value.load.isLoading) return

        _uiState.update { it.copy(load = OperationState.Loading) }

        loadJob = viewModelScope.launch {
            val result = getCouple()
            _uiState.update {
                it.copy(
                    couple = if (result is ApiResult.Success) result.data else it.couple,
                    load = result.toOperationState()
                )
            }
            if (result is ApiResult.Failure && result.error.statusCode == 403) refreshSession()
        }
    }

    fun updateRelationshipDate(date: LocalDate?) {
        if (dateJob?.isActive == true || date?.isAfter(LocalDate.now()) == true) return
        _uiState.update {
            it.copy(dateResult = OperationState.Loading, dateDraft = date)
        }

        dateJob = viewModelScope.launch {
            val result = updateDate(date = date)
            _uiState.update {
                it.copy(
                    couple = if (result is ApiResult.Success) result.data else it.couple,
                    dateResult = result.toOperationState(),
                    dateDraft = if (result is ApiResult.Success) null else it.dateDraft,
                )
            }
        }
    }

    fun retryDate() {
        val state = uiState.value
        if (state.dateResult is OperationState.Failure) {
            updateRelationshipDate(date = state.dateDraft)
        }
    }

    fun leave() {
        if (uiState.value.result.isLoading) return

        _uiState.update { it.copy(result = OperationState.Loading) }

        viewModelScope.launch {
            val result = leaveCouple()

            _uiState.update { it.copy(result = result.toOperationState()) }
        }
    }
}
