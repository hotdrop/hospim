package jp.hotdrop.hospim.repository.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import java.time.LocalDate
import jp.hotdrop.hospim.repository.local.entities.DailyRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyRecordDao {
    @Query("SELECT * FROM daily_records WHERE date = :date LIMIT 1")
    fun observe(date: LocalDate): Flow<DailyRecordEntity?>

    @Query("SELECT * FROM daily_records ORDER BY date DESC")
    fun observeAll(): Flow<List<DailyRecordEntity>>

    @Query("SELECT * FROM daily_records WHERE date BETWEEN :start AND :endInclusive ORDER BY date DESC")
    fun observeRange(start: LocalDate, endInclusive: LocalDate): Flow<List<DailyRecordEntity>>

    @Upsert
    suspend fun upsert(entity: DailyRecordEntity)

    @Upsert
    suspend fun upsertAll(entities: List<DailyRecordEntity>)
}
