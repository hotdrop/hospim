package jp.hotdrop.hospim.repository.local

import dagger.Reusable
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.DailyRecordVisit
import jp.hotdrop.hospim.model.RecordLink
import jp.hotdrop.hospim.repository.local.converter.DailyRecordTypeConverters
import jp.hotdrop.hospim.repository.local.dao.DailyRecordDao
import jp.hotdrop.hospim.repository.local.entities.DailyRecordEntity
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

    private fun DailyRecordEntity.toModel(): DailyRecord =
        DailyRecord(
            date = date,
            milestoneText = milestoneText,
            sleepMinutes = sleepMinutes,
            medications = medications,
            visits = visits.map { it.toModel() },
            note = note,
            link = link?.toModel(),
            createdAt = createdAt,
            updatedAt = updatedAt
        )

    private fun DailyRecord.toEntity(): DailyRecordEntity =
        DailyRecordEntity(
            date = date,
            milestoneText = milestoneText,
            sleepMinutes = sleepMinutes,
            medications = medications,
            visits = visits.map { it.toPayload() },
            note = note,
            link = link?.toPayload(),
            createdAt = createdAt,
            updatedAt = updatedAt
        )

    private fun DailyRecordTypeConverters.VisitPayload.toModel(): DailyRecordVisit =
        DailyRecordVisit(
            hospitalId = hospitalId,
            note = note
        )

    private fun DailyRecordVisit.toPayload(): DailyRecordTypeConverters.VisitPayload =
        DailyRecordTypeConverters.VisitPayload(
            hospitalId = hospitalId,
            note = note
        )

    private fun DailyRecordTypeConverters.LinkPayload.toModel(): RecordLink =
        RecordLink(
            url = url,
            description = description
        )

    private fun RecordLink.toPayload(): DailyRecordTypeConverters.LinkPayload =
        DailyRecordTypeConverters.LinkPayload(
            url = url,
            description = description
        )
}
