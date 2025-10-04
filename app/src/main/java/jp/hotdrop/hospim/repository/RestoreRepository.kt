package jp.hotdrop.hospim.repository

import dagger.Reusable
import java.time.Instant
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.repository.local.DailyRecordLocalDataSource
import jp.hotdrop.hospim.repository.local.MedicineLocalDataSource
import jp.hotdrop.hospim.repository.local.LocalDataStore
import jp.hotdrop.hospim.repository.remote.DailyRecordRemoteDataSource
import jp.hotdrop.hospim.repository.remote.MedicineRemoteDataSource
import javax.inject.Inject

@Reusable
class RestoreRepository  @Inject constructor(
    private val dailyRecordLocalDs: DailyRecordLocalDataSource,
    private val dailyRecordRemoteDs: DailyRecordRemoteDataSource,
    private val medicineLocalDs: MedicineLocalDataSource,
    private val medicineRemoteDs: MedicineRemoteDataSource,
    private val localDataStore: LocalDataStore
) : BaseRepository() {
    /**
     * リモートに記録されている全てのデータを取得してローカルデータに保存する
     */
    suspend fun restore(): AppCompletable {
        return execComplete {
            val lastSyncedAt = localDataStore.readLastDailyRecordSyncedAt()
            val dailyRecords = dailyRecordRemoteDs.fetchAll(lastSyncedAt)
            dailyRecords.lastOrNull()?.updatedAt?.let { latestUpdatedAt ->
                localDataStore.updateLastDailyRecordSyncedAt(latestUpdatedAt)
            }
            val medicines = medicineRemoteDs.fetchAll()
            if (dailyRecords.isNotEmpty()) {
                dailyRecordLocalDs.saveAll(dailyRecords)
            }
            if (medicines.isNotEmpty()) {
                medicineLocalDs.saveAll(medicines)
            }
            AppCompletable.Complete
        }
    }

    suspend fun readLastDailyRecordSyncedAt(): Instant? {
        return localDataStore.readLastDailyRecordSyncedAt()
    }
}
