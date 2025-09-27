package jp.hotdrop.hospim.repository.remote.entities

import java.time.Instant
import java.time.LocalDate

data class FirestoreDailyRecord(
    val date: LocalDate,
    val sleepSessions: List<FirestoreSleepSession>,
    val medications: List<Int>,
    val takeSleepingPill: Boolean,
    val takeABath: Boolean = false,
    val hospitalMemo: String?,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    companion object {
        const val COLLECTION = "days"
        const val FIELD_DATE = "dateKey"
        const val FIELD_SLEEP_SESSIONS = "sleepSessions"
        const val FIELD_MEDICATIONS = "medications"
        const val FIELD_SLEEPING_PILL = "takeSleepingPill"
        const val FIELD_TAKE_A_BATH = "takeABath"
        const val FIELD_HOSPITAL_MEMO = "hospitalMemo"
        const val FIELD_NOTE = "note"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_UPDATED_AT = "updatedAt"
    }
}

data class FirestoreSleepSession(
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int
)
