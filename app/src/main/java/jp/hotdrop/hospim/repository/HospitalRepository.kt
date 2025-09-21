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
) : BaseRepository() {

    /**
     * 登録されているすべての病院情報を取得する
     */
    suspend fun findAll(): AppResult<List<Hospital>> {
        return execResult {
            localDataSource.findAll()
        }
    }

    /**
     * 指定したIDの病院情報を取得する
     */
    suspend fun find(id: Int): AppResult<Hospital?> {
        return execResult {
            localDataSource.find(id)
        }
    }

    /**
     * 病院情報を保存する
     */
    suspend fun save(hospital: Hospital): AppCompletable {
        return execComplete {
            val persistedId = localDataSource.save(hospital)
            remoteDataSource.save(hospital.copy(id = persistedId))
            AppCompletable.Complete
        }
    }
}
