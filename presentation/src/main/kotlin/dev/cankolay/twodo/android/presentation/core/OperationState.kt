package dev.cankolay.twodo.android.presentation.core

import dev.cankolay.twodo.android.domain.model.api.ApiFailure
import dev.cankolay.twodo.android.domain.model.api.ApiResult
import dev.cankolay.twodo.android.domain.model.api.FieldError

sealed interface OperationState {
    data object Idle : OperationState
    data object Loading : OperationState
    data object Success : OperationState
    data class Failure(val error: ApiFailure) : OperationState

    val isLoading: Boolean get() = this == Loading
    val succeeded: Boolean get() = this == Success
    val errorMessage: String? get() = (this as? Failure)?.error?.message
    fun fieldError(field: String): String? =
        fieldErrors.firstOrNull { it.field == field }?.messages?.joinToString("\n")

    val fieldErrors: List<FieldError> get() = (this as? Failure)?.error?.fieldErrors.orEmpty()
}

fun ApiResult<*>.toOperationState(): OperationState = when (this) {
    is ApiResult.Success -> OperationState.Success
    is ApiResult.Failure -> OperationState.Failure(error)
}
