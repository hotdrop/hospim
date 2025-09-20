package jp.hotdrop.hospim.repository.local.converter

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

class DailyRecordTypeConverters {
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
        JSONArray().apply { values.forEach { put(it) } }.toString()

    @TypeConverter
    fun toIntList(json: String): List<Int> {
        if (json.isBlank()) return emptyList()
        val array = JSONArray(json)
        val result = mutableListOf<Int>()
        for (index in 0 until array.length()) {
            result += array.getInt(index)
        }
        return result
    }

    @TypeConverter
    fun fromVisitList(values: List<VisitPayload>): String =
        JSONArray().apply {
            values.forEach { visit ->
                put(
                    JSONObject().apply {
                        put(KEY_HOSPITAL_ID, visit.hospitalId)
                        if (visit.note != null) {
                            put(KEY_NOTE, visit.note)
                        } else {
                            put(KEY_NOTE, JSONObject.NULL)
                        }
                    }
                )
            }
        }.toString()

    @TypeConverter
    fun toVisitList(json: String): List<VisitPayload> {
        if (json.isBlank()) return emptyList()
        val array = JSONArray(json)
        val result = mutableListOf<VisitPayload>()
        for (index in 0 until array.length()) {
            val obj = array.getJSONObject(index)
            val note = if (obj.has(KEY_NOTE) && !obj.isNull(KEY_NOTE)) obj.getString(KEY_NOTE) else null
            result += VisitPayload(
                hospitalId = obj.getInt(KEY_HOSPITAL_ID),
                note = note
            )
        }
        return result
    }

    @TypeConverter
    fun fromLink(link: LinkPayload?): String? = link?.let {
        JSONObject().apply {
            put(KEY_URL, it.url)
            if (it.description != null) {
                put(KEY_DESCRIPTION, it.description)
            } else {
                put(KEY_DESCRIPTION, JSONObject.NULL)
            }
        }.toString()
    }

    @TypeConverter
    fun toLink(json: String?): LinkPayload? {
        if (json.isNullOrBlank()) return null
        val obj = JSONObject(json)
        val description = if (obj.has(KEY_DESCRIPTION) && !obj.isNull(KEY_DESCRIPTION)) {
            obj.getString(KEY_DESCRIPTION)
        } else {
            null
        }
        return LinkPayload(
            url = obj.getString(KEY_URL),
            description = description
        )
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
