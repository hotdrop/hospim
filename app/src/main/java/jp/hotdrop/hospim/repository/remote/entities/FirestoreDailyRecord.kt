package jp.hotdrop.hospim.repository.remote.entities

import java.time.Instant
import java.time.LocalDate

data class FirestoreDailyRecord(
    val date: LocalDate,
    val sleepMinutes: Int?,
    val medications: List<Int>,
    val isGoToHospital: Boolean,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    companion object {
        const val COLLECTION = "days"
        const val FIELD_DATE = "dateKey"
        const val FIELD_SLEEP_MINUTES = "sleepMinutes"
        const val FIELD_MEDICATIONS = "medications"
        const val FIELD_GO_TO_HOSPITAL = "goToHospital"
        const val FIELD_NOTE = "note"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_UPDATED_AT = "updatedAt"
    }
}
