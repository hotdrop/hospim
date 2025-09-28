package jp.hotdrop.hospim.repository

import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.repository.local.MedicineLocalDataSource
import jp.hotdrop.hospim.repository.remote.MedicineRemoteDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Reusable
class MedicineRepository @Inject constructor(
    private val localDataSource: MedicineLocalDataSource,
    private val remoteDataSource: MedicineRemoteDataSource
) : BaseRepository() {

    /**
     * 登録されているすべてのお薬情報を取得する
     */
    suspend fun findAll(): AppResult<List<Medicine>> {
        return execResult {
            localDataSource.findAll()
        }
    }

    /**
     * お薬情報を購読
     */
    fun observeAll(): Flow<AppResult<List<Medicine>>> =
        localDataSource.observeAll()
            .map<List<Medicine>, AppResult<List<Medicine>>> { medicines ->
                AppResult.Success(medicines)
            }
            .catch { error -> emit(AppResult.Failure(error)) }

    /**
     * お薬情報を保存する
     */
    suspend fun save(medicine: Medicine): AppCompletable {
        return execComplete {
            val persistedId = localDataSource.save(medicine)
            remoteDataSource.save(medicine.copy(id = persistedId))
            AppCompletable.Complete
        }
    }
}
