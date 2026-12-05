package dev.cankolay.twodo.android.domain.model.api

enum class ErrorReason {
    CLIENT,
    SERVER,
    TRANSPORT,
}

data class FieldError(val field: String, val messages: List<String>)

data class ApiFailure(
    val message: String,
    val code: String? = null,
    val reason: ErrorReason = ErrorReason.TRANSPORT,
    val statusCode: Int? = null,
    val fieldErrors: List<FieldError> = emptyList(),
)

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>

    data class Failure(val error: ApiFailure) : ApiResult<Nothing>
}

fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> =
    when (this) {
        is ApiResult.Success -> ApiResult.Success(data = transform(data))

        is ApiResult.Failure -> this
    }
