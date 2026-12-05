package dev.cankolay.twodo.android.domain.usecase.api.task

import dev.cankolay.twodo.android.domain.usecase.application.session.ReconcileMembershipUseCase
import javax.inject.Inject

class SetTaskCompletionUseCase @Inject constructor(
    private val updateTask: UpdateTaskUseCase,
    private val reconcileMembership: ReconcileMembershipUseCase,
) {
    suspend operator fun invoke(id: String, completed: Boolean) =
        updateTask(id = id, completed = completed).also { reconcileMembership(it) }
}
