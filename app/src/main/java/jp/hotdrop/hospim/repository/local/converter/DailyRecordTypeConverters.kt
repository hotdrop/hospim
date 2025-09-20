package jp.hotdrop.hospim.repository.local.converter

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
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

    @TypeConverter
    fun fromVisitList(values: List<VisitPayload>): String =
        JsonArray(
            values.map { visit ->
                JsonObject(
                    buildMap {
                        put(KEY_HOSPITAL_ID, JsonPrimitive(visit.hospitalId))
                        put(KEY_NOTE, visit.note?.let { note -> JsonPrimitive(note) } ?: JsonNull)
                    }
                )
            }
        ).toString()

    @TypeConverter
    fun toVisitList(json: String): List<VisitPayload> {
        if (json.isBlank()) return emptyList()
        val array = jsonParser.parseToJsonElement(json).jsonArray
        return array.map { element ->
            val obj = element.jsonObject
            val note = obj[KEY_NOTE].asStringOrNull()
            VisitPayload(
                hospitalId = obj.getValue(KEY_HOSPITAL_ID).jsonPrimitive.int,
                note = note
            )
        }
    }

    @TypeConverter
    fun fromLink(link: LinkPayload?): String? = link?.let {
        JsonObject(
            buildMap {
                put(KEY_URL, JsonPrimitive(it.url))
                put(KEY_DESCRIPTION, it.description?.let { description -> JsonPrimitive(description) } ?: JsonNull)
            }
        ).toString()
    }

    @TypeConverter
    fun toLink(json: String?): LinkPayload? {
        if (json.isNullOrBlank()) return null
        val obj = jsonParser.parseToJsonElement(json).jsonObject
        val description = obj[KEY_DESCRIPTION].asStringOrNull()
        return LinkPayload(
            url = obj.getValue(KEY_URL).jsonPrimitive.content,
            description = description
        )
    }

    private fun JsonElement?.asStringOrNull(): String? = when (this) {
        null, JsonNull -> null
        else -> this.jsonPrimitive.content
    }

    data class VisitPayload(
        val hospitalId: Int,
        val note: String?
    )

    data class LinkPayload(
        val url: String,
        val description: String?
    )

    private companion object {
        const val KEY_HOSPITAL_ID = "hospitalId"
        const val KEY_NOTE = "note"
        const val KEY_URL = "url"
        const val KEY_DESCRIPTION = "description"
    }
}
