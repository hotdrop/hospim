package jp.hotdrop.hospim.ui.graph

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.SleepSession
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlin.math.min

@HiltViewModel
class GraphViewModel @Inject constructor(
    private val dailyRecordUseCase: DailyRecordUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(GraphUiState())
    val uiState: StateFlow<GraphUiState> = _uiState.asStateFlow()

    private var latestRecords: List<DailyRecord> = emptyList()
    private var currentWindow: DateWindow = createCurrentWindow()

    init {
        loadInitialRecords()
    }

    fun onChartTabSelected(tab: GraphDisplayTab) {
        _uiState.update { state ->
            if (tab == state.selectedTab) {
                state
            } else {
                state.copy(selectedTab = tab)
            }
        }
    }

    private fun loadInitialRecords() {
        launch {
            val window = createCurrentWindow()
            currentWindow = window
            _uiState.update { state ->
                state.copy(
                    isLoading = true,
                    errorMessage = null,
                    isEmpty = false
                )
            }

            when (val result = dailyRecordUseCase.observeRange(window.start, window.endInclusive).first()) {
                is AppResult.Success -> handleRecordsSuccess(window, result.value)
                is AppResult.Failure -> {
                    latestRecords = emptyList()
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            errorMessage = result.error.message,
                            chartData = null,
                            distributionData = null,
                            isEmpty = false
                        )
                    }
                }
            }
        }
    }

    private fun handleRecordsSuccess(window: DateWindow, records: List<DailyRecord>) {
        val filtered = records
            .filter { window.contains(it.date) }
            .sortedBy { it.date }
        latestRecords = filtered

        val chartData = buildDailyChartData(window, filtered)
        val distributionData = buildSleepDistributionData(window, filtered)
        val nextTab = resolveSelectedTab(_uiState.value.selectedTab, chartData, distributionData)
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                errorMessage = null,
                chartData = chartData,
                distributionData = distributionData,
                isEmpty = chartData == null && distributionData?.hasData != true,
                selectedTab = nextTab
            )
        }
    }

    private fun buildDailyChartData(
        window: DateWindow,
        records: List<DailyRecord>
    ): GraphChartUiState? {
        val dateList = window.dates()
        if (dateList.isEmpty()) {
            return null
        }

        val recordMap = records.associateBy { it.date }

        val sleepHours = mutableListOf<Float?>()
        val medicationMarkers = mutableListOf<Boolean>()

        var maxSleepHours = 0f

        dateList.forEach { date ->
            val record = recordMap[date]
            val minutes = record?.totalSleepMinutes
            val hours = minutes?.let { value ->
                val hourComponent = value / 60f
                val remainder = value % 60
                hourComponent + remainder / 60f
            }
            sleepHours += hours
            if (hours != null && hours > maxSleepHours) {
                maxSleepHours = hours
            }

            medicationMarkers.add(record?.takeSleepingPill ?: false)
        }

        val movingAverage = sleepHours.mapIndexed { index, value ->
            val startIndex = (index - MOVING_AVERAGE_DAYS + 1).coerceAtLeast(0)
            val windowValues = sleepHours.subList(startIndex, index + 1).mapNotNull { it }
            if (windowValues.isEmpty()) {
                null
            } else {
                windowValues.average().toFloat()
            }
        }

        val maxAverage = movingAverage.filterNotNull().maxOrNull() ?: 0f
        maxSleepHours = maxOf(maxSleepHours, maxAverage, MIN_DISPLAY_MAX_HOURS)

        val hasSleepData = sleepHours.any { it != null }
        val hasMedicationData = medicationMarkers.any()

        if (!hasSleepData && !hasMedicationData) {
            return null
        }

        val averageSleepHours = sleepHours.filterNotNull().takeIf { it.isNotEmpty() }
            ?.average()?.toFloat()

        return GraphChartUiState(
            dates = dateList,
            sleepHours = sleepHours,
            movingAverageHours = movingAverage,
            medicationMarkers = medicationMarkers,
            hasSleepData = hasSleepData,
            hasMedicationData = hasMedicationData,
            maxSleepHours = maxSleepHours + CHART_TOP_PADDING_HOURS,
            averageSleepHours = averageSleepHours,
            averageWindowDays = MOVING_AVERAGE_DAYS,
            axisLabelSpacing = AXIS_LABEL_SPACING
        )
    }

    private fun buildSleepDistributionData(
        window: DateWindow,
        records: List<DailyRecord>
    ): SleepDistributionUiState? {
        if (records.isEmpty()) {
            return null
        }

        val slotTotals = IntArray(HOURS_PER_DAY)
        records.forEach { record ->
            record.sleepSessions.forEach { session ->
                accumulateSession(slotTotals, session)
            }
        }

        val maxSlotMinutes = slotTotals.maxOrNull() ?: 0
        if (maxSlotMinutes <= 0) {
            return null
        }

        val dayCount = window.dates().size.takeIf { it > 0 } ?: return null
        val slots = slotTotals.mapIndexed { hour, minutes ->
            SleepDistributionSlotUiState(
                hour = hour,
                totalMinutes = minutes,
                averageMinutesPerDay = minutes.toFloat() / dayCount
            )
        }

        val totalMinutes = slotTotals.sum()

        return SleepDistributionUiState(
            slots = slots,
            maxSlotMinutes = maxSlotMinutes,
            totalMinutes = totalMinutes,
            dayCount = dayCount,
            slotDurationMinutes = SLOT_MINUTES
        )
    }

    private fun accumulateSession(target: IntArray, session: SleepSession) {
        var remaining = session.durationMinutes
        if (remaining <= 0) {
            return
        }

        var cursor = session.start.totalMinutes % MINUTES_PER_DAY
        while (remaining > 0) {
            val slotIndex = (cursor / SLOT_MINUTES) % HOURS_PER_DAY
            val slotEndExclusive = ((slotIndex + 1) * SLOT_MINUTES).coerceAtMost(MINUTES_PER_DAY)
            val available = slotEndExclusive - cursor
            val chunk = min(remaining, if (available > 0) available else SLOT_MINUTES)
            target[slotIndex] += chunk
            remaining -= chunk
            cursor = (cursor + chunk) % MINUTES_PER_DAY
        }
    }

    private fun resolveSelectedTab(
        currentTab: GraphDisplayTab,
        chartData: GraphChartUiState?,
        distributionData: SleepDistributionUiState?
    ): GraphDisplayTab {
        val hasDaily = chartData != null
        val hasDistribution = distributionData?.hasData == true

        return when (currentTab) {
            GraphDisplayTab.DailyTrend ->
                if (hasDaily) currentTab else if (hasDistribution) GraphDisplayTab.TimeSlotDistribution else currentTab
            GraphDisplayTab.TimeSlotDistribution ->
                if (hasDistribution) currentTab else if (hasDaily) GraphDisplayTab.DailyTrend else currentTab
        }
    }

    companion object {
        private const val MOVING_AVERAGE_DAYS = 7
        private const val MIN_DISPLAY_MAX_HOURS = 6f
        private const val CHART_TOP_PADDING_HOURS = 1f
        private const val HOURS_PER_DAY = 24
        private const val SLOT_MINUTES = 60
        private const val MINUTES_PER_DAY = HOURS_PER_DAY * SLOT_MINUTES
        private const val TWO_WEEK_DAYS = 14
        private const val AXIS_LABEL_SPACING = 2
    }

    private fun createCurrentWindow(anchor: LocalDate = LocalDate.now()): DateWindow {
        val end = anchor
        val start = anchor.minusDays(TWO_WEEK_DAYS.toLong() - 1)
        return DateWindow(start, end)
    }
}

@Immutable
data class GraphUiState(
    val selectedTab: GraphDisplayTab = GraphDisplayTab.DailyTrend,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val chartData: GraphChartUiState? = null,
    val distributionData: SleepDistributionUiState? = null,
    val isEmpty: Boolean = false
)

@Immutable
data class GraphChartUiState(
    val dates: List<LocalDate>,
    val sleepHours: List<Float?>,
    val movingAverageHours: List<Float?>,
    val medicationMarkers: List<Boolean>,
    val hasSleepData: Boolean,
    val hasMedicationData: Boolean,
    val maxSleepHours: Float,
    val averageSleepHours: Float?,
    val averageWindowDays: Int,
    val axisLabelSpacing: Int
)

@Immutable
data class SleepDistributionUiState(
    val slots: List<SleepDistributionSlotUiState>,
    val maxSlotMinutes: Int,
    val totalMinutes: Int,
    val dayCount: Int,
    val slotDurationMinutes: Int
) {
    val hasData: Boolean = slots.any { it.totalMinutes > 0 }
}

@Immutable
data class SleepDistributionSlotUiState(
    val hour: Int,
    val totalMinutes: Int,
    val averageMinutesPerDay: Float
)

enum class GraphDisplayTab(val labelResId: Int) {
    DailyTrend(labelResId = R.string.graph_tab_daily_trend),
    TimeSlotDistribution(labelResId = R.string.graph_tab_time_distribution)
}

data class DateWindow(
    val start: LocalDate,
    val endInclusive: LocalDate
) {
    fun contains(date: LocalDate): Boolean {
        return !date.isBefore(start) && !date.isAfter(endInclusive)
    }

    fun dates(): List<LocalDate> {
        if (start.isAfter(endInclusive)) {
            return emptyList()
        }
        val dates = ArrayList<LocalDate>()
        var cursor = start
        while (!cursor.isAfter(endInclusive)) {
            dates += cursor
            cursor = cursor.plusDays(1)
        }
        return dates
    }

}
