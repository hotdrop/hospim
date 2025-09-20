package jp.hotdrop.hospim.repository

import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.Hospital
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.repository.local.MedicineLocalDataSource
import jp.hotdrop.hospim.repository.remote.MedicineRemoteDataSource

@Reusable
class MedicineRepository @Inject constructor(
    private val localDataSource: MedicineLocalDataSource,
    private val remoteDataSource: MedicineRemoteDataSource
) {
    suspend fun findAll(): AppResult<List<Medicine>> =
        try {
            AppResult.Success(localDataSource.findAll())
        } catch (throwable: Throwable) {
            AppResult.Failure(throwable)
        }

    suspend fun find(id: Int): AppResult<Hospital?> =
        try {
            AppResult.Success(localDataSource.find(id))
        } catch (throwable: Throwable) {
            AppResult.Failure(throwable)
        }

    suspend fun save(medicine: Medicine): AppCompletable =
        try {
            localDataSource.save(medicine)
            remoteDataSource.save(medicine)
            AppCompletable.Complete
        } catch (throwable: Throwable) {
            AppCompletable.Failure(throwable)
        }
}
