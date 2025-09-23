package jp.hotdrop.hospim.repository.local.converter

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

class DailyRecordTypeConverters {
    private val jsonParser = Json

    @TypeConverter
    fun fromLocalDate(date: LocalDate): String = date.toString()

    @TypeConverter
    fun toLocalDate(source: String): LocalDate = LocalDate.parse(source)

    @TypeConverter
    fun fromInstant(instant: Instant): Long = instant.toEpochMilli()

    @TypeConverter
    fun toInstant(epochMilli: Long): Instant = Instant.ofEpochMilli(epochMilli)

    @TypeConverter
    fun fromIntList(values: List<Int>): String =
        JsonArray(values.map { value -> JsonPrimitive(value) }).toString()

    @TypeConverter
    fun toIntList(json: String): List<Int> {
        if (json.isBlank()) return emptyList()
        val array = jsonParser.parseToJsonElement(json).jsonArray
        return array.map { element -> element.jsonPrimitive.int }
    }

    private companion object
}
