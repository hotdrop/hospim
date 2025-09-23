package jp.hotdrop.hospim.model

import java.time.Instant
import java.time.LocalDate

private const val MINUTES_PER_DAY = 24 * 60

data class DailyRecord(
    val date: LocalDate,
    val sleepSessions: List<SleepSession>,
    val medications: List<Int>,
    val takeABath: Boolean,
    val hospitalMemo: String?,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    init {
        require(sleepSessions.all { session -> session.durationMinutes > 0 }) {
            "Sleep session must represent positive duration."
        }
    }

    @Deprecated("Use sleepSessions instead", ReplaceWith("totalSleepMinutes"))
    val sleepMinutes: Int?
        get() = totalSleepMinutes

    val totalSleepMinutes: Int?
        get() = sleepSessions.takeIf { it.isNotEmpty() }?.sumOf { it.durationMinutes }

    fun haveHospitalMemo(): Boolean {
        return !hospitalMemo.isNullOrEmpty()
    }

    fun haveNote(): Boolean {
        return !note.isNullOrEmpty()
    }
}

data class SleepSession(
    val start: SleepTime,
    val end: SleepTime
) {
    val durationMinutes: Int
        get() {
            val startMinutes = start.totalMinutes
            val endMinutes = end.totalMinutes
            return when {
                endMinutes > startMinutes -> endMinutes - startMinutes
                endMinutes < startMinutes -> MINUTES_PER_DAY - (startMinutes - endMinutes)
                else -> 0
            }
        }
}

data class SleepTime(
    val hour: Int,
    val minute: Int
) {
    init {
        require(hour in 0..23) { "Hour must be between 0 and 23." }
        require(minute in 0..59) { "Minute must be between 0 and 59." }
    }

    val totalMinutes: Int
        get() = hour * 60 + minute

    companion object {
        fun fromElapsedMinutes(minutes: Int): SleepTime {
            require(minutes in 0 until MINUTES_PER_DAY) { "Elapsed minutes must be between 0 and ${MINUTES_PER_DAY - 1}." }
            val normalized = minutes % MINUTES_PER_DAY
            val hour = normalized / 60
            val minute = normalized % 60
            return SleepTime(hour, minute)
        }
    }
}
