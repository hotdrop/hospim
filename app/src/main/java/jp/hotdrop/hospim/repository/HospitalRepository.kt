package jp.hotdrop.hospim.repository

import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.Hospital
import jp.hotdrop.hospim.repository.local.HospitalLocalDataSource
import jp.hotdrop.hospim.repository.remote.HospitalRemoteDataSource

@Reusable
class HospitalRepository @Inject constructor(
    private val localDataSource: HospitalLocalDataSource,
    private val remoteDataSource: HospitalRemoteDataSource
) {
    suspend fun findAll(): AppResult<List<Hospital>> {
        return try {
            AppResult.Success(localDataSource.findAll())
        } catch (throwable: Throwable) {
            AppResult.Failure(throwable)
        }
    }

    suspend fun find(id: Int): AppResult<Hospital?> {
        return try {
            AppResult.Success(localDataSource.find(id))
        } catch (throwable: Throwable) {
            AppResult.Failure(throwable)
        }
    }

    suspend fun save(hospital: Hospital): AppCompletable {
        return try {
            val persistedId = localDataSource.save(hospital)
            remoteDataSource.save(hospital.copy(id = persistedId))
            AppCompletable.Complete
        } catch (throwable: Throwable) {
            AppCompletable.Failure(throwable)
        }
    }
}
