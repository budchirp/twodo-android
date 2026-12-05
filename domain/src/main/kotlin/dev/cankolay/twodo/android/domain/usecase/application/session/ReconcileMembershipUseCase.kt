package dev.cankolay.twodo.android.domain.usecase.application.session

import dev.cankolay.twodo.android.domain.model.api.ApiResult
import dev.cankolay.twodo.android.domain.model.api.overview.Overview
import dev.cankolay.twodo.android.domain.model.application.SessionOwner
import javax.inject.Inject

class ReconcileMembershipUseCase @Inject constructor(
    private val refreshSession: RefreshSessionUseCase,
) {
    suspend operator fun invoke(result: ApiResult<*>) {
        val code = (result as? ApiResult.Failure)?.error?.code
            ?.replace('.', '_')
            ?.replace('-', '_')
        if (code == "error_profile_required" || code == "error_user_no_couple") {
            refreshSession()
        }
    }

    suspend operator fun invoke(result: ApiResult<Overview>, owner: SessionOwner) {
        when (result) {
            is ApiResult.Failure -> invoke(result)
            is ApiResult.Success -> {
                val couple = result.data.couple
                if (couple?.id != owner.coupleId || couple?.memberIds.orEmpty() != owner.memberIds) {
                    refreshSession()
                }
            }
        }
    }
}
