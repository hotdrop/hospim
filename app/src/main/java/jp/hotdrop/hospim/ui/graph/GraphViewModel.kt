package jp.hotdrop.hospim.ui.graph

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.ui.graph.components.GraphMapper
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class GraphViewModel @Inject constructor(
    private val useCase: DailyRecordUseCase
) : BaseViewModel() {

    // 2週間固定
    private val window: DateWindow = DateWindow.ofLastDays(14)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<GraphUiState> =
        useCase.observeRange(window.start, window.endInclusive)
            .mapLatest { result ->
                when (result) {
                    is AppResult.Success -> {
                        val dates = window.dates()
                        val records = result.value
                        GraphUiState(
                            isLoading = false,
                            errorMessage = null,
                            chartData = GraphMapper.buildDailyChartData(dates, records),
                            distributionData = GraphMapper.buildSleepDistributionData(dates.size, records)
                        )
                    }
                    is AppResult.Failure -> GraphUiState(
                        isLoading = false,
                        errorMessage = result.error.message
                    )
                }
            }
            .onStart { emit(GraphUiState(isLoading = true)) }
            .catch { e -> emit(GraphUiState(isLoading = false, errorMessage = e.message)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GraphUiState())
}

data class GraphUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val chartData: GraphChartUiState? = null,
    val distributionData: SleepDistributionUiState? = null
) {
    val isEmpty get() = chartData == null && distributionData?.hasData != true
}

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

data class DateWindow(
    val start: LocalDate,
    val endInclusive: LocalDate
) {
    fun dates(): List<LocalDate> {
        if (start.isAfter(endInclusive)) {
            return emptyList()
        }
        return generateSequence(start) { it.plusDays(1) }
            .takeWhile { !it.isAfter(endInclusive) }
            .toList()
    }

    companion object {
        fun ofLastDays(days: Int, anchor: LocalDate = LocalDate.now()): DateWindow {
            val end = anchor
            val start = anchor.minusDays(days.toLong() - 1)
            return DateWindow(start, end)
        }
    }
}
