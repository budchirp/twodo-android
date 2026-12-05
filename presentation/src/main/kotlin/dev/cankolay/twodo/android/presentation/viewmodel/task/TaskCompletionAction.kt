package dev.cankolay.twodo.android.presentation.viewmodel.task

import dev.cankolay.twodo.android.domain.model.api.task.Task
import dev.cankolay.twodo.android.domain.usecase.api.task.SetTaskCompletionUseCase
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.core.toOperationState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

internal class TaskCompletionAction(
    private val scope: CoroutineScope,
    private val setCompletion: SetTaskCompletionUseCase,
    private val onState: (OperationState) -> Unit,
) {
    private data class Request(val id: String, val completed: Boolean)

    private var request: Request? = null
    private var job: Job? = null

    fun toggle(task: Task) = submit(Request(task.id, !task.completed))

    fun retry() {
        request?.let(::submit)
    }

    fun cancel() {
        request = null
        job?.cancel()
    }

    private fun submit(input: Request) {
        if (job?.isActive == true) return

        request = input
        onState(OperationState.Loading)
        job = scope.launch {
            try {
                val state = setCompletion(input.id, input.completed).toOperationState()
                ensureActive()
                if (state.succeeded) request = null
                onState(state)
            } catch (cancelled: CancellationException) {
                if (request === input) {
                    request = null
                    onState(OperationState.Idle)
                }
                throw cancelled
            }
        }
    }
}
