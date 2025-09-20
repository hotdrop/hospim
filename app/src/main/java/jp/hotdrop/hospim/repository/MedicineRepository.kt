package jp.hotdrop.hospim.repository

import dagger.Reusable
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.repository.local.MedicineLocalDataSource
import jp.hotdrop.hospim.repository.remote.MedicineRemoteDataSource

@Reusable
class MedicineRepository(
    private val localDataSource: MedicineLocalDataSource,
    private val remoteDataSource: MedicineRemoteDataSource
) {
    /**
     * お薬情報を全て取得する
     */
    suspend fun findAll(): AppResult<List<Medicine>> {
        val medicines = localDataSource.findAll()
        return AppResult.Success(medicines)
    }

    /**
     * お薬情報を保存する
     */
    suspend fun save(medicine: Medicine): AppCompletable {
        localDataSource.save(medicine)
        remoteDataSource.save(medicine)
        return AppCompletable.Complete
    }
}
