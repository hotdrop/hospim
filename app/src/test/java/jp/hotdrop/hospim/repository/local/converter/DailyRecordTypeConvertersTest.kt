package jp.hotdrop.hospim.repository.local.converter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import java.time.Instant
import java.time.LocalDate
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
    fun `visit list round trip`() {
        val source = listOf(
            DailyRecordTypeConverters.VisitPayload(hospitalId = 10, note = "Morning"),
            DailyRecordTypeConverters.VisitPayload(hospitalId = 11, note = null)
        )
        val encoded = converters.fromVisitList(source)
        val decoded = converters.toVisitList(encoded)
        assertEquals(source, decoded)
    }

    @Test
    fun `link payload round trip`() {
        val source = DailyRecordTypeConverters.LinkPayload(
            url = "https://example.com",
            description = "details"
        )
        val encoded = converters.fromLink(source)
        val decoded = converters.toLink(encoded)
        assertEquals(source, decoded)
    }

    @Test
    fun `null link remains null`() {
        val encoded = converters.fromLink(null)
        val decoded = converters.toLink(encoded)
        assertNull(decoded)
    }
}
