package jp.hotdrop.hospim.repository.local

import dagger.Reusable
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import jp.hotdrop.hospim.model.DailyRecord
import kotlinx.coroutines.flow.Flow

@Reusable
class DailyRecordLocalDataSource @Inject constructor(
    // TODO Room の DAO や Database を注入する
) {
    fun observe(date: LocalDate): Flow<DailyRecord?> {
        TODO("Room の監視実装を追加する")
    }

    fun observeAll(): Flow<List<DailyRecord>> {
        TODO("Room の監視実装を追加する")
    }

    suspend fun save(record: DailyRecord) {
        TODO("Room の保存実装を追加する")
    }
}
