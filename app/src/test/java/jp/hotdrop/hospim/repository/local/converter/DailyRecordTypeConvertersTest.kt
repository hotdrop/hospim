package jp.hotdrop.hospim.repository.local.converter

import java.time.Instant
import java.time.LocalDate
import jp.hotdrop.hospim.repository.local.entities.SleepSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyRecordTypeConvertersTest {
    private val converters = DailyRecordTypeConverters()

    @Test
    fun `local date round trip`() {
        val source = LocalDate.of(2025, 1, 8)
        val encoded = converters.fromLocalDate(source)
        val decoded = converters.toLocalDate(encoded)
        assertEquals(source, decoded)
    }

    @Test
    fun `instant round trip`() {
        val source = Instant.parse("2025-01-08T12:34:56Z")
        val encoded = converters.fromInstant(source)
        val decoded = converters.toInstant(encoded)
        assertEquals(source, decoded)
    }

    @Test
    fun `int list round trip`() {
        val source = listOf(1, 5, 9)
        val encoded = converters.fromIntList(source)
        val decoded = converters.toIntList(encoded)
        assertEquals(source, decoded)
    }

    @Test
    fun `sleep sessions round trip`() {
        val source = listOf(
            SleepSessionEntity(23, 0, 1, 30),
            SleepSessionEntity(2, 30, 4, 0)
        )
        val encoded = converters.fromSleepSessions(source)
        val decoded = converters.toSleepSessions(encoded)
        assertEquals(source, decoded)
    }
}
