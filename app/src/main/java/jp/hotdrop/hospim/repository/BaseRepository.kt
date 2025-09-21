package jp.hotdrop.hospim.repository

import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import kotlin.coroutines.cancellation.CancellationException

abstract class BaseRepository {
    suspend fun <T> execResult(block: suspend () -> T): AppResult<T> {
        return try {
            AppResult.Success(block())
        } catch (e: Exception) {
            // Coroutineのキャンセル例外は必ず伝搬する
            if (e is CancellationException) {
                throw e
            }
            AppResult.Failure(e)
        }
    }

    suspend fun execComplete(block: suspend () -> AppCompletable): AppCompletable {
        return try {
            block()
        } catch (e: Exception) {
            // Coroutineのキャンセル例外は必ず伝搬する
            if (e is CancellationException) {
                throw e
            }
            AppCompletable.Failure(e)
        }
    }
}