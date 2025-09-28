package jp.hotdrop.hospim.repository.local

import java.time.Instant
import java.time.LocalDate
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.SleepSession
import jp.hotdrop.hospim.model.SleepTime
import jp.hotdrop.hospim.repository.local.dao.DailyRecordDao
import jp.hotdrop.hospim.repository.local.entities.DailyRecordEntity
import jp.hotdrop.hospim.repository.local.entities.SleepSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyRecordLocalDataSourceTest {
    private val sampleSleepSessions = listOf(
        SleepSessionEntity(
            startHour = 23,
            startMinute = 0,
            endHour = 1,
            endMinute = 30
        ),
        SleepSessionEntity(
            startHour = 14,
            startMinute = 0,
            endHour = 15,
            endMinute = 0
        )
    )

    private val sampleEntity = DailyRecordEntity(
        date = LocalDate.of(2025, 1, 15),
        sleepSessions = sampleSleepSessions,
        medications = listOf(1, 2, 3),
        takeSleepingPill = true,
        takeABath = true,
        hospitalMemo = "サンプル病院",
        note = "note",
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
            sleepSessions = listOf(
                SleepSession(
                    start = SleepTime(23, 0),
                    end = SleepTime(1, 30)
                ),
                SleepSession(
                    start = SleepTime(14, 0),
                    end = SleepTime(15, 0)
                )
            ),
            medications = sampleEntity.medications,
            takeSleepingPill = sampleEntity.takeSleepingPill,
            takeABath = sampleEntity.takeABath,
            hospitalMemo = sampleEntity.hospitalMemo,
            note = sampleEntity.note,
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
        sleepSessions = sleepSessions.map { session ->
            SleepSession(
                start = SleepTime(session.startHour, session.startMinute),
                end = SleepTime(session.endHour, session.endMinute)
            )
        },
        medications = medications,
        takeSleepingPill = takeSleepingPill,
        takeABath = takeABath,
        hospitalMemo = hospitalMemo,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
