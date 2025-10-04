package jp.hotdrop.hospim.usecase

import dagger.Reusable
import java.time.Instant
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.repository.RestoreRepository
import javax.inject.Inject

@Reusable
class RestoreUseCase @Inject constructor(
    private val restoreRepository: RestoreRepository
) {
    suspend fun restore(): AppCompletable {
        return restoreRepository.restore()
    }

    suspend fun fetchLastDailyRecordSyncedAt(): Instant? {
        return restoreRepository.readLastDailyRecordSyncedAt()
    }
}
