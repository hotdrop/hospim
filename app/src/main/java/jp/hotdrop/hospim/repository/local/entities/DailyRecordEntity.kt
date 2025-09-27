package jp.hotdrop.hospim.repository.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey val date: LocalDate,
    val sleepSessions: List<SleepSessionEntity>,
    val medications: List<Int>,
    val takeSleepingPill: Boolean,
    val takeABath: Boolean,
    val hospitalMemo: String?,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class SleepSessionEntity(
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int
)
