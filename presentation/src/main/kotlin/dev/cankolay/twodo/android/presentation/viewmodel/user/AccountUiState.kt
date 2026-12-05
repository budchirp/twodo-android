package dev.cankolay.twodo.android.presentation.viewmodel.user

import dev.cankolay.twodo.android.domain.model.api.user.User
import dev.cankolay.twodo.android.domain.model.application.SessionState
import dev.cankolay.twodo.android.presentation.core.OperationState

data class AccountUiState(
    val user: User? = null,
    val load: OperationState = OperationState.Idle,
) {
    internal fun withSession(session: SessionState): AccountUiState =
        when (session) {
            is SessionState.Active -> copy(
                user = session.user,
                load = if (user == null && load.isLoading) OperationState.Success else load,
            )

            is SessionState.Failed -> copy(load = OperationState.Failure(session.error))

            SessionState.Starting -> AccountUiState(load = OperationState.Loading)

            SessionState.SignedOut, SessionState.ProfileRequired -> AccountUiState()
        }
}
