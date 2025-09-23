package jp.hotdrop.hospim.ui.graph

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.model.SleepSession
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import jp.hotdrop.hospim.usecase.MedicineUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlin.math.min

@HiltViewModel
class GraphViewModel @Inject constructor(
    private val dailyRecordUseCase: DailyRecordUseCase,
    private val medicineUseCase: MedicineUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(GraphUiState())
    val uiState: StateFlow<GraphUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var medicinesById: Map<Int, Medicine> = emptyMap()
    private var latestRecords: List<DailyRecord> = emptyList()
    private var currentWindow: DateWindow = GraphRange.OneMonth.createWindow(LocalDate.now())

    init {
        loadMedicines()
        subscribeRange(GraphRange.OneMonth, force = true)
    }

    fun onRangeSelected(range: GraphRange) {
        if (range == _uiState.value.selectedRange) {
            return
        }
        subscribeRange(range)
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

    fun retry() {
        subscribeRange(_uiState.value.selectedRange, force = true)
        loadMedicines()
    }

    private fun subscribeRange(range: GraphRange, force: Boolean = false) {
        if (!force && range == _uiState.value.selectedRange && observeJob != null) {
            return
        }
        val window = range.createWindow(LocalDate.now())
        currentWindow = window

        observeJob?.cancel()
        observeJob = launch {
            dailyRecordUseCase.observeRange(window.start, window.endInclusive)
                .onStart {
                    _uiState.update { state ->
                        state.copy(
                            selectedRange = range,
                            isLoading = true,
                            errorMessage = null,
                            isEmpty = false
                        )
                    }
                }
                .collect { result ->
                    when (result) {
                        is AppResult.Success -> handleRecordsSuccess(window, result.value)
                        is AppResult.Failure -> handleRecordsFailure(result.error)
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
                selectedRange = state.selectedRange,
                isLoading = false,
                errorMessage = null,
                chartData = chartData,
                distributionData = distributionData,
                isEmpty = chartData == null && distributionData?.hasData != true,
                selectedTab = nextTab
            )
        }
    }

    private fun handleRecordsFailure(error: Throwable) {
        val message = error.message ?: DEFAULT_ERROR_MESSAGE
        latestRecords = emptyList()
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                errorMessage = message,
                chartData = null,
                isEmpty = false
            )
        }
    }

    private fun loadMedicines() {
        launch {
            when (val result = medicineUseCase.findAll()) {
                is AppResult.Success -> {
                    medicinesById = result.value.associateBy { it.id }
                    refreshChart()
                }
                is AppResult.Failure -> {
                    medicinesById = emptyMap()
                    refreshChart()
                }
            }
        }
    }

    private fun refreshChart() {
        val chartData = buildDailyChartData(currentWindow, latestRecords)
        val distributionData = buildSleepDistributionData(currentWindow, latestRecords)
        val nextTab = resolveSelectedTab(_uiState.value.selectedTab, chartData, distributionData)
        _uiState.update { state ->
            state.copy(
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
        val medicationMarkers = mutableListOf<MedicationMarkerUiState>()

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

            val medicationIds = record?.medications.orEmpty()
            val hasSleepMedicine = medicationIds.any(::isSleepMedicine)
            val hasOtherMedicine = medicationIds.any { id -> !isSleepMedicine(id) }
            medicationMarkers += MedicationMarkerUiState(
                hasSleepMedicine = hasSleepMedicine,
                hasOtherMedicine = hasOtherMedicine
            )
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
        val hasMedicationData = medicationMarkers.any { it.hasSleepMedicine || it.hasOtherMedicine }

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
            averageWindowDays = MOVING_AVERAGE_DAYS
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

    private fun isSleepMedicine(id: Int): Boolean {
        val name = medicinesById[id]?.name ?: return false
        return name.contains(SLEEP_KEYWORD, ignoreCase = true)
    }

    override fun onUnhandledException(t: Throwable) {
        super.onUnhandledException(t)
        val message = t.message ?: DEFAULT_ERROR_MESSAGE
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                errorMessage = message
            )
        }
    }

    companion object {
        private const val MOVING_AVERAGE_DAYS = 7
        private const val MIN_DISPLAY_MAX_HOURS = 6f
        private const val CHART_TOP_PADDING_HOURS = 1f
        private const val HOURS_PER_DAY = 24
        private const val SLOT_MINUTES = 60
        private const val MINUTES_PER_DAY = HOURS_PER_DAY * SLOT_MINUTES
        private const val DEFAULT_ERROR_MESSAGE = "原因不明のエラーが発生しました"
        private const val SLEEP_KEYWORD = "睡眠"
    }
}

@Immutable
data class GraphUiState(
    val selectedRange: GraphRange = GraphRange.OneMonth,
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
    val medicationMarkers: List<MedicationMarkerUiState>,
    val hasSleepData: Boolean,
    val hasMedicationData: Boolean,
    val maxSleepHours: Float,
    val averageSleepHours: Float?,
    val averageWindowDays: Int
)

@Immutable
data class MedicationMarkerUiState(
    val hasSleepMedicine: Boolean,
    val hasOtherMedicine: Boolean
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

enum class GraphRange(
    val days: Long,
    val labelResId: Int,
    val axisLabelSpacing: Int
) {
    OneMonth(days = 30, labelResId = R.string.graph_range_one_month, axisLabelSpacing = 7),
    ThreeMonths(days = 90, labelResId = R.string.graph_range_three_months, axisLabelSpacing = 14),
    SixMonths(days = 180, labelResId = R.string.graph_range_six_months, axisLabelSpacing = 30);

    fun createWindow(anchor: LocalDate): DateWindow {
        val end = anchor
        val start = anchor.minusDays(days - 1)
        return DateWindow(start, end)
    }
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
