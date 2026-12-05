package dev.cankolay.twodo.android.presentation.viewmodel.invite

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cankolay.twodo.android.domain.model.api.invite.Invite
import dev.cankolay.twodo.android.domain.model.api.invite.InviteAction
import dev.cankolay.twodo.android.domain.model.api.user.User
import dev.cankolay.twodo.android.domain.model.application.SessionState
import dev.cankolay.twodo.android.domain.usecase.api.invite.CreateInviteUseCase
import dev.cankolay.twodo.android.domain.usecase.api.invite.GetInvitesUseCase
import dev.cankolay.twodo.android.domain.usecase.api.invite.HandleInviteUseCase
import dev.cankolay.twodo.android.domain.usecase.api.invite.ObserveInvitesUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.ObserveSessionUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.RefreshSessionUseCase
import dev.cankolay.twodo.android.presentation.R
import dev.cankolay.twodo.android.presentation.core.BaseViewModel
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.core.toOperationState
import dev.cankolay.twodo.android.presentation.form.FormField
import dev.cankolay.twodo.android.presentation.form.update
import dev.cankolay.twodo.android.presentation.form.validateRequired
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InviteActionRequest(val id: String, val action: InviteAction)

data class CoupleSetupUiState(
    val user: User? = null,
    val userLoad: OperationState = OperationState.Idle,
    val invites: List<Invite>? = null,
    val invitesLoad: OperationState = OperationState.Idle,
    val result: OperationState = OperationState.Idle,
    val action: OperationState = OperationState.Idle,
    val pendingAction: InviteActionRequest? = null,
    val username: FormField<String>? = null,
)

@HiltViewModel
class CoupleSetupViewModel @Inject constructor(
    private val observeInvites: ObserveInvitesUseCase,
    private val getInvites: GetInvitesUseCase,
    private val createInvite: CreateInviteUseCase,
    private val observeSession: ObserveSessionUseCase,
    private val refreshSession: RefreshSessionUseCase,
    private val handleInvite: HandleInviteUseCase,
) : BaseViewModel<CoupleSetupUiState>(
    initialState = CoupleSetupUiState(
        user = (observeSession().value as? SessionState.Active)?.user,
        invites = observeInvites().value
    )
) {

    private var invitesJob: Job? = null
    private var userJob: Job? = null

    init {
        viewModelScope.launch {
            observeSession().collect { session ->
                _uiState.update {
                    when (session) {
                        is SessionState.Active -> it.copy(
                            user = session.user,
                            userLoad = if (it.user == null && it.userLoad.isLoading)
                                OperationState.Success else it.userLoad,
                        )

                        is SessionState.Failed -> it.copy(userLoad = OperationState.Failure(error = session.error))
                        SessionState.Starting -> CoupleSetupUiState(userLoad = OperationState.Loading)
                        SessionState.SignedOut -> CoupleSetupUiState()
                        SessionState.ProfileRequired -> it.copy(
                            user = null,
                            userLoad = OperationState.Idle
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            observeInvites().collect { data ->
                _uiState.update {
                    it.copy(
                        invites = data,
                        invitesLoad = if (data == null && it.invites != null) OperationState.Idle else it.invitesLoad,
                    )
                }
            }
        }

        fetch()
    }

    fun openForm() {
        if (uiState.value.result.isLoading) return

        _uiState.update {
            it.copy(username = FormField(value = ""), result = OperationState.Idle)
        }
    }

    fun dismiss() {
        if (uiState.value.result.isLoading) return

        _uiState.update { it.copy(username = null, result = OperationState.Idle) }
    }

    fun updateUsername(username: String) {
        if (uiState.value.result.isLoading) return

        _uiState.update {
            val field = it.username ?: return@update it
            it.copy(username = field.update(value = username))
        }
    }

    fun create() {
        if (uiState.value.result.isLoading) return

        val field = uiState.value.username ?: return

        val username = field.validateRequired(error = R.string.username_required)

        if (username.error != null) {
            _uiState.update { it.copy(username = username) }
            return
        }

        _uiState.update { it.copy(result = OperationState.Loading) }

        viewModelScope.launch {
            val result = createInvite(username = username.value.trim())

            val status = result.toOperationState()
            _uiState.update {
                if (status.succeeded) {
                    it.copy(username = null, result = OperationState.Idle)
                } else {
                    it.copy(result = status)
                }
            }
        }
    }

    fun handle(id: String, action: InviteAction) {
        if (uiState.value.action.isLoading) return

        _uiState.update {
            it.copy(
                action = OperationState.Loading,
                pendingAction = InviteActionRequest(id = id, action = action),
            )
        }

        viewModelScope.launch {
            val result = handleInvite(id = id, action = action)

            _uiState.update { it.copy(action = result.toOperationState()) }
        }
    }

    fun retryAction() {
        val pending = uiState.value.pendingAction ?: return
        handle(id = pending.id, action = pending.action)
    }

    fun fetch(forceRefresh: Boolean = false) {
        if (invitesJob?.isActive == true) return

        if (uiState.value.invitesLoad.isLoading) return

        _uiState.update { it.copy(invitesLoad = OperationState.Loading) }

        invitesJob = viewModelScope.launch {
            val result = getInvites(forceRefresh = forceRefresh)

            _uiState.update { it.copy(invitesLoad = result.toOperationState()) }
        }
    }

    fun refresh() {
        fetch(forceRefresh = true)
        refreshUser()
    }

    fun refreshUser() {
        if (userJob?.isActive == true) return

        if (uiState.value.userLoad.isLoading) return

        _uiState.update { it.copy(userLoad = OperationState.Loading) }

        userJob = viewModelScope.launch {
            val result = refreshSession()

            _uiState.update { it.copy(userLoad = result.toOperationState()) }
        }
    }
}
