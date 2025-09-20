package jp.hotdrop.hospim.repository.local

import java.time.Instant
import java.time.LocalDate
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.DailyRecordVisit
import jp.hotdrop.hospim.model.RecordLink
import jp.hotdrop.hospim.repository.local.converter.DailyRecordTypeConverters
import jp.hotdrop.hospim.repository.local.dao.DailyRecordDao
import jp.hotdrop.hospim.repository.local.entities.DailyRecordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyRecordLocalDataSourceTest {
    private val sampleEntity = DailyRecordEntity(
        date = LocalDate.of(2025, 1, 15),
        milestoneText = "milestone",
        sleepMinutes = 420,
        medications = listOf(1, 2, 3),
        visits = listOf(
            DailyRecordTypeConverters.VisitPayload(hospitalId = 10, note = "AM"),
            DailyRecordTypeConverters.VisitPayload(hospitalId = 11, note = null)
        ),
        note = "note",
        link = DailyRecordTypeConverters.LinkPayload(
            url = "https://example.com",
            description = "desc"
        ),
        createdAt = Instant.parse("2025-01-14T10:00:00Z"),
        updatedAt = Instant.parse("2025-01-14T11:00:00Z")
    )

    @Test
    fun `observe maps entity to model`() = runTest {
        val dao = object : DailyRecordDao {
            override fun observe(date: LocalDate): Flow<DailyRecordEntity?> = flowOf(sampleEntity)

            override fun observeAll(): Flow<List<DailyRecordEntity>> = flowOf(emptyList())

            override fun observeRange(start: LocalDate, endInclusive: LocalDate): Flow<List<DailyRecordEntity>> =
                flowOf(emptyList())

            override suspend fun upsert(entity: DailyRecordEntity) = Unit
        }
        val dataSource = DailyRecordLocalDataSource(dao)

        val result = dataSource.observe(sampleEntity.date).toList(mutableListOf())

        val expected = DailyRecord(
            date = sampleEntity.date,
            milestoneText = sampleEntity.milestoneText,
            sleepMinutes = sampleEntity.sleepMinutes,
            medications = sampleEntity.medications,
            visits = listOf(
                DailyRecordVisit(hospitalId = 10, note = "AM"),
                DailyRecordVisit(hospitalId = 11, note = null)
            ),
            note = sampleEntity.note,
            link = RecordLink(url = "https://example.com", description = "desc"),
            createdAt = sampleEntity.createdAt,
            updatedAt = sampleEntity.updatedAt
        )
        assertEquals(listOf(expected), result)
    }

    @Test
    fun `save delegates to dao`() = runTest {
        var captured: DailyRecordEntity? = null
        val dao = object : DailyRecordDao {
            override fun observe(date: LocalDate): Flow<DailyRecordEntity?> = flowOf(null)

            override fun observeAll(): Flow<List<DailyRecordEntity>> = flowOf(emptyList())

            override fun observeRange(start: LocalDate, endInclusive: LocalDate): Flow<List<DailyRecordEntity>> =
                flowOf(emptyList())

            override suspend fun upsert(entity: DailyRecordEntity) {
                captured = entity
            }
        }
        val dataSource = DailyRecordLocalDataSource(dao)

        dataSource.save(sampleEntity.toModel())

        assertEquals(sampleEntity, captured)
    }

    private fun DailyRecordEntity.toModel(): DailyRecord = DailyRecord(
        date = date,
        milestoneText = milestoneText,
        sleepMinutes = sleepMinutes,
        medications = medications,
        visits = visits.map { DailyRecordVisit(hospitalId = it.hospitalId, note = it.note) },
        note = note,
        link = link?.let { RecordLink(url = it.url, description = it.description) },
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
