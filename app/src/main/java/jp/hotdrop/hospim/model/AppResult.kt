package jp.hotdrop.hospim.model

import jp.hotdrop.hospim.model.AppResult.Failure
import jp.hotdrop.hospim.model.AppResult.Success

sealed interface AppResult<out T> {
    data class Success<out T>(val value: T) : AppResult<T>
    data class Failure(val error: Throwable) : AppResult<Nothing>
}

sealed interface AppCompletable {
    data object Complete : AppCompletable
    data class Failure(val error: Throwable) : AppCompletable
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is Success -> Success(transform(value))
    is Failure   -> this
}

inline fun <T, R> AppResult<T>.flatMap(transform: (T) -> AppResult<R>): AppResult<R> = when (this) {
    is Success -> transform(value)
    is Failure   -> this
}