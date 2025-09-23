package jp.hotdrop.hospim.model

import java.time.Instant
import java.time.LocalDate

data class DailyRecord(
    val date: LocalDate,
    val sleepMinutes: Int?,
    val medications: List<Int>,
    val takeABath: Boolean,
    val hospitalMemo: String?,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    init {
        require(sleepMinutes == null || sleepMinutes >= 0) { "Sleep minutes must not be negative." }
    }

    fun haveHospitalMemo(): Boolean {
        return !hospitalMemo.isNullOrEmpty()
    }

    fun haveNote(): Boolean {
        return !note.isNullOrEmpty()
    }
}
