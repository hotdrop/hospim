package jp.hotdrop.hospim.model

import java.time.Instant
import java.time.LocalDate

data class DailyRecord(
    val date: LocalDate,
    val milestoneText: String?,
    val sleepMinutes: Int?,
    val medications: List<Int>,
    val visits: List<DailyRecordVisit>,
    val note: String?,
    val link: RecordLink?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    init {
        require(sleepMinutes == null || sleepMinutes >= 0) { "Sleep minutes must not be negative." }
    }
}

data class DailyRecordVisit(
    val hospitalId: Int,
    val note: String?
)

data class RecordLink(
    val url: String,
    val description: String?
) {
    init {
        require(url.isNotBlank()) { "Link URL must not be blank." }
    }
}
