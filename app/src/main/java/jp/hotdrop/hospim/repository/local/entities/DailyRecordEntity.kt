package jp.hotdrop.hospim.repository.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey val date: LocalDate,
    val sleepMinutes: Int?,
    val medications: List<Int>,
    @ColumnInfo(name = "go_to_hospital", defaultValue = "0")
    val isGoToHospital: Boolean,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant
)
