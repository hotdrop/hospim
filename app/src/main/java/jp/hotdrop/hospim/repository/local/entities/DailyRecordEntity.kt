package jp.hotdrop.hospim.repository.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate
import jp.hotdrop.hospim.repository.local.converter.DailyRecordTypeConverters

@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey val date: LocalDate,
    val milestoneText: String?,
    val sleepMinutes: Int?,
    val medications: List<Int>,
    val visits: List<DailyRecordTypeConverters.VisitPayload>,
    val note: String?,
    val link: DailyRecordTypeConverters.LinkPayload?,
    val createdAt: Instant,
    val updatedAt: Instant
)
