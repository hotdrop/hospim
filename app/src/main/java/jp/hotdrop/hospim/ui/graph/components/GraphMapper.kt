package jp.hotdrop.hospim.ui.graph.components

import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.ui.graph.GraphChartUiState
import java.time.LocalDate
import kotlin.math.min

object GraphMapper {
    private const val MOVING_AVERAGE_DAYS = 7
    private const val MIN_DISPLAY_MAX_HOURS = 6f
    private const val CHART_TOP_PADDING_HOURS = 1f
    private const val HOURS_PER_DAY = 24
    private const val SLOT_MINUTES = 60
    private const val MINUTES_PER_DAY = HOURS_PER_DAY * SLOT_MINUTES
    private const val AXIS_LABEL_SPACING = 2

    fun buildDailyChartData(
        dates: List<LocalDate>,
        records: List<DailyRecord>
    ): GraphChartUiState? {
        if (dates.isEmpty()) {
            return null
        }

        val recordMap = records.associateBy { it.date }

        val sleepHours: List<Float?> = dates.map { date ->
            recordMap[date]?.totalSleepMinutes?.let { it / 60f }
        }
        val movingAverage = calcMovingAverage(sleepHours, MOVING_AVERAGE_DAYS)
        val maxSleepCandidate = listOfNotNull(
            sleepHours.maxOfOrNull { it ?: 0f },
            movingAverage.filterNotNull().maxOrNull(),
            MIN_DISPLAY_MAX_HOURS
        ).maxOrNull() ?: MIN_DISPLAY_MAX_HOURS

        val medicationMarkers: List<Boolean> = dates.map { date ->
            recordMap[date]?.takeSleepingPill ?: false
        }

        val hasSleepData = sleepHours.any { it != null }
        val hasMedicationData = medicationMarkers.any { it }

        if (!hasSleepData && !hasMedicationData) {
            return null
        }

        val averageSleepHours = sleepHours.filterNotNull()
            .takeIf { it.isNotEmpty() }
            ?.average()?.toFloat()

        return GraphChartUiState(
            dates = dates,
            sleepHours = sleepHours,
            movingAverageHours = movingAverage,
            medicationMarkers = medicationMarkers,
            hasSleepData = hasSleepData,
            hasMedicationData = hasMedicationData,
            maxSleepHours = maxSleepCandidate + CHART_TOP_PADDING_HOURS,
            averageSleepHours = averageSleepHours,
            averageWindowDays = MOVING_AVERAGE_DAYS,
            axisLabelSpacing = AXIS_LABEL_SPACING
        )
    }

    fun buildSleepDistributionData(
        dayCount: Int,
        records: List<DailyRecord>
    ): SleepDistributionUiState? {
        if (dayCount <= 0 || records.isEmpty()) {
            return null
        }

        val slots = IntArray(HOURS_PER_DAY)
        records.forEach { r ->
            r.sleepSessions.forEach { s ->
                accumulateHourly(slots, s.start.totalMinutes, s.durationMinutes)
            }
        }

        val maxSlot = slots.maxOrNull() ?: 0
        if (maxSlot <= 0) {
            return null
        }

        return SleepDistributionUiState(
            slots = slots.mapIndexed { h, m ->
                SleepDistributionSlotUiState(
                    hour = h,
                    totalMinutes = m,
                    averageMinutesPerDay = m.toFloat() / dayCount
                )
            },
            maxSlotMinutes = maxSlot,
            totalMinutes = slots.sum(),
            dayCount = dayCount,
            slotDurationMinutes = SLOT_MINUTES
        )
    }

    fun clampTab(
        selected: GraphDisplayTab,
        chart: GraphChartUiState?,
        dist: SleepDistributionUiState?
    ): GraphDisplayTab {
        val allowDaily = chart != null
        val allowDist = dist?.hasData == true
        return when (selected) {
            GraphDisplayTab.DailyTrend ->
                if (allowDaily) GraphDisplayTab.DailyTrend
                else if (allowDist) GraphDisplayTab.TimeSlotDistribution
                else GraphDisplayTab.DailyTrend
            GraphDisplayTab.TimeSlotDistribution ->
                if (allowDist) GraphDisplayTab.TimeSlotDistribution
                else if (allowDaily) GraphDisplayTab.DailyTrend
                else GraphDisplayTab.TimeSlotDistribution
        }
    }

    /**
     * O(n) 移動平均
     * 欠損(null)はスキップし、直近 window の有効値平均を返す
     */
    private fun calcMovingAverage(series: List<Float?>, window: Int): List<Float?> {
        var sum = 0f
        var count = 0
        val q: ArrayDeque<Float> = ArrayDeque(window)
        return series.map { v ->
            if (v != null) {
                q.addLast(v)
                sum += v
                count++
            }
            if (q.size > window) {
                val old = q.removeFirst()
                sum -= old
                count--
            }
            if (count == 0) null else sum / count
        }
    }

    private fun accumulateHourly(target: IntArray, startMinsRaw: Int, durationRaw: Int) {
        var remaining = durationRaw
        if (remaining <= 0) return

        var cursor = ((startMinsRaw % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        while (remaining > 0) {
            val slotIndex = cursor / SLOT_MINUTES
            val slotEndExclusive = min((slotIndex + 1) * SLOT_MINUTES, MINUTES_PER_DAY)
            val chunk = min(remaining, slotEndExclusive - cursor)
            target[slotIndex] += chunk
            remaining -= chunk
            cursor = (cursor + chunk) % MINUTES_PER_DAY
        }
    }
}

data class SleepDistributionUiState(
    val slots: List<SleepDistributionSlotUiState>,
    val maxSlotMinutes: Int,
    val totalMinutes: Int,
    val dayCount: Int,
    val slotDurationMinutes: Int
) {
    val hasData: Boolean = slots.any { it.totalMinutes > 0 }
}

data class SleepDistributionSlotUiState(
    val hour: Int,
    val totalMinutes: Int,
    val averageMinutesPerDay: Float
)

enum class GraphDisplayTab(val labelResId: Int) {
    DailyTrend(labelResId = R.string.graph_tab_daily_trend),
    TimeSlotDistribution(labelResId = R.string.graph_tab_time_distribution)
}
