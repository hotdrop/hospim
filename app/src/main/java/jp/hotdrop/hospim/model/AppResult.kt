package jp.hotdrop.hospim.model

sealed interface AppResult<out T> {
    data class Success<out T>(val value: T) : AppResult<T>

    data class Failure(val error: Throwable) : AppResult<Nothing>

    fun <R> map(transform: (T) -> R): AppResult<R> = when (this) {
        is Success -> try {
            Success(transform(value))
        } catch (throwable: Throwable) {
            Failure(throwable)
        }
        is Failure -> this
    }

    fun <R> flatMap(transform: (T) -> AppResult<R>): AppResult<R> = when (this) {
        is Success -> try {
            transform(value)
        } catch (throwable: Throwable) {
            Failure(throwable)
        }
        is Failure -> this
    }
}

sealed interface AppCompletable {
    object Complete : AppCompletable
    data class Failure(val error: Throwable) : AppCompletable
}
