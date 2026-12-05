package dev.cankolay.twodo.android.presentation.viewmodel.user

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cankolay.twodo.android.domain.model.application.SessionState
import dev.cankolay.twodo.android.domain.usecase.api.user.RefreshProfileUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.ObserveSessionUseCase
import dev.cankolay.twodo.android.presentation.core.BaseViewModel
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.core.toOperationState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
    private val refreshProfile: RefreshProfileUseCase,
) : BaseViewModel<AccountUiState>(
    initialState = AccountUiState(user = (observeSession().value as? SessionState.Active)?.user)
) {
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            observeSession().collect { session ->
                _uiState.update { it.withSession(session) }
            }
        }
    }

    fun refresh() {
        if (loadJob?.isActive == true) return

        if (uiState.value.load.isLoading || uiState.value.user == null) return

        _uiState.update { it.copy(load = OperationState.Loading) }
        loadJob = viewModelScope.launch {
            val result = refreshProfile()
            _uiState.update { it.copy(load = result.toOperationState()) }
        }
    }
}
