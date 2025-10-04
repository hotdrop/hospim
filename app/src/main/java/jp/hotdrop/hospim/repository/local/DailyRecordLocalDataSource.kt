package jp.hotdrop.hospim.repository.local

import dagger.Reusable
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.SleepSession
import jp.hotdrop.hospim.model.SleepTime
import jp.hotdrop.hospim.repository.local.dao.DailyRecordDao
import jp.hotdrop.hospim.repository.local.entities.DailyRecordEntity
import jp.hotdrop.hospim.repository.local.entities.SleepSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Reusable
class DailyRecordLocalDataSource @Inject constructor(
    private val dailyRecordDao: DailyRecordDao
) {
    fun observe(date: LocalDate): Flow<DailyRecord?> {
        return dailyRecordDao.observe(date).map {
            it?.toModel()
        }
    }

    fun observeAll(): Flow<List<DailyRecord>> {
        return dailyRecordDao.observeAll().map { entities ->
            entities.map { it.toModel() }
        }
    }

    fun observeRange(startAt: LocalDate, endAt: LocalDate): Flow<List<DailyRecord>> {
        return dailyRecordDao.observeRange(startAt, endAt).map { entities ->
            entities.map { it.toModel() }
        }
    }

    suspend fun save(record: DailyRecord) {
        dailyRecordDao.upsert(record.toEntity())
    }

    suspend fun saveAll(records: List<DailyRecord>) {
        if (records.isEmpty()) return
        dailyRecordDao.upsertAll(records.map { it.toEntity() })
    }

    private fun DailyRecordEntity.toModel(): DailyRecord =
        DailyRecord(
            date = date,
            sleepSessions = sleepSessions.map { it.toModel() },
            medications = medications,
            takeSleepingPill = takeSleepingPill,
            takeABath = takeABath,
            hospitalMemo = hospitalMemo,
            note = note,
            createdAt = createdAt,
            updatedAt = updatedAt
        )

    private fun DailyRecord.toEntity(): DailyRecordEntity =
        DailyRecordEntity(
            date = date,
            sleepSessions = sleepSessions.map { it.toEntity() },
            medications = medications,
            takeSleepingPill = takeSleepingPill,
            takeABath = takeABath,
            hospitalMemo = hospitalMemo,
            note = note,
            createdAt = createdAt,
            updatedAt = updatedAt
        )

    private fun SleepSessionEntity.toModel(): SleepSession =
        SleepSession(
            start = SleepTime(startHour, startMinute),
            end = SleepTime(endHour, endMinute)
        )

    private fun SleepSession.toEntity(): SleepSessionEntity =
        SleepSessionEntity(
            startHour = start.hour,
            startMinute = start.minute,
            endHour = end.hour,
            endMinute = end.minute
        )
}
