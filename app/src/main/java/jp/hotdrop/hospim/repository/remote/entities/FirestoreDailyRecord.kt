package jp.hotdrop.hospim.repository.remote.entities

import java.time.Instant
import java.time.LocalDate
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord.Companion.FIELD_CREATED_AT
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord.Companion.FIELD_DATE
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord.Companion.FIELD_LINK
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord.Companion.FIELD_MEDICATIONS
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord.Companion.FIELD_MILESTONE_TEXT
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord.Companion.FIELD_NOTE
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord.Companion.FIELD_SLEEP_MINUTES
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord.Companion.FIELD_UPDATED_AT
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord.Companion.FIELD_VISITS

data class FirestoreDailyRecord(
    val date: LocalDate,
    val milestoneText: String?,
    val sleepMinutes: Int?,
    val medications: List<Int>,
    val visits: List<Visit>,
    val note: String?,
    val link: Link?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    data class Visit(
        val hospitalId: Int,
        val note: String?
    )

    data class Link(
        val url: String,
        val description: String?
    )

    companion object {
        const val COLLECTION = "days"
        const val FIELD_DATE = "dateKey"
        const val FIELD_MILESTONE_TEXT = "milestoneText"
        const val FIELD_SLEEP_MINUTES = "sleepMinutes"
        const val FIELD_MEDICATIONS = "medications"
        const val FIELD_VISITS = "visits"
        const val FIELD_NOTE = "note"
        const val FIELD_LINK = "link"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_UPDATED_AT = "updatedAt"
    }
}
