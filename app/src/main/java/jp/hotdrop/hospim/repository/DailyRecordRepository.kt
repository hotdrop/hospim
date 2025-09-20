package jp.hotdrop.hospim.repository

import dagger.Reusable
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.repository.local.DailyRecordLocalDataSource
import jp.hotdrop.hospim.repository.remote.DailyRecordRemoteDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Reusable
class DailyRecordRepository @Inject constructor(
    private val localDataSource: DailyRecordLocalDataSource,
    private val remoteDataSource: DailyRecordRemoteDataSource
) {
    fun observe(date: LocalDate): Flow<AppResult<DailyRecord?>> =
        localDataSource.observe(date)
            .map { record -> AppResult.Success(record) }
            .catch { error -> AppResult.Failure(error) }

    fun observeAll(): Flow<AppResult<List<DailyRecord>>> =
        localDataSource.observeAll()
            .map { records -> AppResult.Success(records) }
            .catch { error -> AppResult.Failure(error) }

    fun observeRange(startAt: LocalDate, endAt: LocalDate): Flow<AppResult<List<DailyRecord>>> =
        localDataSource.observeRange(startAt, endAt)
            .map { records -> AppResult.Success(records) }
            .catch { error -> AppResult.Failure(error) }

    suspend fun save(record: DailyRecord): AppCompletable {
        return try {
            localDataSource.save(record)
            remoteDataSource.save(record)
            AppCompletable.Complete
        } catch (throwable: Throwable) {
            AppCompletable.Failure(throwable)
        }
    }
}
