package jp.hotdrop.hospim.model

sealed interface AppResult<out T> {
    val isSuccess: Boolean
        get() = this is Success

    val isFailure: Boolean
        get() = this is Failure

    fun getOrNull(): T? = when (this) {
        is Success -> value
        is Failure -> null
    }

    fun exceptionOrNull(): Throwable? = when (this) {
        is Success -> null
        is Failure -> error
    }

    fun getOrThrow(): T = when (this) {
        is Success -> value
        is Failure -> throw error
    }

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

    fun onSuccess(action: (T) -> Unit): AppResult<T> {
        if (this is Success) {
            action(value)
        }
        return this
    }

    fun onFailure(action: (Throwable) -> Unit): AppResult<T> {
        if (this is Failure) {
            action(error)
        }
        return this
    }

    data class Success<out T>(val value: T) : AppResult<T>

    data class Failure(val error: Throwable) : AppResult<Nothing>

    companion object {
        fun <T> success(value: T): AppResult<T> = Success(value)

        fun failure(error: Throwable): AppResult<Nothing> = Failure(error)
    }
}
