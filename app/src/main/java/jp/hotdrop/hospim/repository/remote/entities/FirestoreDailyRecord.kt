package jp.hotdrop.hospim.repository.remote.entities

import java.time.Instant
import java.time.LocalDate

data class FirestoreDailyRecord(
    val date: LocalDate,
    val milestoneText: String?,
    val sleepMinutes: Int?,
    val medications: List<Int>,
    val visits: List<Visit>,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    data class Visit(
        val hospitalId: Int,
        val note: String?
    )

    companion object {
        const val COLLECTION = "days"
        const val FIELD_DATE = "dateKey"
        const val FIELD_MILESTONE_TEXT = "milestoneText"
        const val FIELD_SLEEP_MINUTES = "sleepMinutes"
        const val FIELD_MEDICATIONS = "medications"
        const val FIELD_VISITS = "visits"
        const val FIELD_NOTE = "note"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_UPDATED_AT = "updatedAt"
    }
}
