package jp.hotdrop.hospim.repository.local.converter

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate
import jp.hotdrop.hospim.repository.local.entities.SleepSessionEntity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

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

    @TypeConverter
    fun fromSleepSessions(sessions: List<SleepSessionEntity>): String {
        if (sessions.isEmpty()) return JsonArray(emptyList()).toString()
        val array = JsonArray(
            sessions.map { session ->
                buildJsonObject {
                    put(KEY_START_HOUR, session.startHour)
                    put(KEY_START_MINUTE, session.startMinute)
                    put(KEY_END_HOUR, session.endHour)
                    put(KEY_END_MINUTE, session.endMinute)
                }
            }
        )
        return array.toString()
    }

    @TypeConverter
    fun toSleepSessions(json: String): List<SleepSessionEntity> {
        if (json.isBlank()) return emptyList()
        val array = jsonParser.parseToJsonElement(json).jsonArray
        return array.map { element ->
            val obj = element.jsonObject
            SleepSessionEntity(
                startHour = obj.getValue(KEY_START_HOUR).jsonPrimitive.int,
                startMinute = obj.getValue(KEY_START_MINUTE).jsonPrimitive.int,
                endHour = obj.getValue(KEY_END_HOUR).jsonPrimitive.int,
                endMinute = obj.getValue(KEY_END_MINUTE).jsonPrimitive.int
            )
        }
    }

    private companion object {
        const val KEY_START_HOUR = "startHour"
        const val KEY_START_MINUTE = "startMinute"
        const val KEY_END_HOUR = "endHour"
        const val KEY_END_MINUTE = "endMinute"
    }
}
