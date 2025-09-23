package jp.hotdrop.hospim.repository.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey val date: LocalDate,
    val sleepMinutes: Int?,
    val medications: List<Int>,
    val takeABath: Boolean,
    val hospitalMemo: String?,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant
)
