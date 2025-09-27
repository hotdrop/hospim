package jp.hotdrop.hospim.ui.graph

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.SleepSession
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.ui.graph.components.GraphDisplayTab
import jp.hotdrop.hospim.ui.graph.components.GraphMapper
import jp.hotdrop.hospim.ui.graph.components.GraphMapper.buildDailyChartData
import jp.hotdrop.hospim.ui.graph.components.SleepDistributionUiState
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlin.math.min

@HiltViewModel
class GraphViewModel @Inject constructor(
    private val dailyRecordUseCase: DailyRecordUseCase
) : BaseViewModel() {

    // 2週間固定
    private val window: DateWindow = DateWindow.ofLastDays(14)
    // ユーザー操作で変化する唯一の状態
    private val selectedTab = MutableStateFlow(GraphDisplayTab.DailyTrend)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val computedFlow: Flow<Computed> =
        dailyRecordUseCase.observeRange(window.start, window.endInclusive)
            .mapLatest { result ->
                when (result) {
                    is AppResult.Success -> {
                        val dates = window.dates()
                        val records = result.value
                        Computed.Success(
                            chart = GraphMapper.buildDailyChartData(dates, records),
                            distribution = GraphMapper.buildSleepDistributionData(dates.size, records)
                        )
                    }
                    is AppResult.Failure -> Computed.Error(result.error.message ?: "Unknown Error")
                }
            }

    val uiState: StateFlow<GraphUiState> = computedFlow
        .combine(selectedTab) { comp, tab ->
            when (comp) {
                is Computed.Error -> GraphUiState(
                    isLoading = false,
                    errorMessage = comp.message,
                    isEmpty = false,
                    selectedTab = tab
                )
                is Computed.Success -> {
                    val clamped = GraphMapper.clampTab(tab, comp.chart, comp.distribution)
                    GraphUiState(
                        isLoading = false,
                        errorMessage = null,
                        chartData = comp.chart,
                        distributionData = comp.distribution,
                        isEmpty = comp.chart == null && comp.distribution?.hasData != true,
                        selectedTab = clamped
                    )
                }
            }
        }
        .onStart { emit(GraphUiState(isLoading = true)) }
        .catch { e -> emit(GraphUiState(isLoading = false, errorMessage = e.message)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GraphUiState())

    fun onChartTabSelected(tab: GraphDisplayTab) {
        selectedTab.value = tab
    }
}

// 中間モデル
private sealed interface Computed {
    data class Success(
        val chart: GraphChartUiState?,
        val distribution: SleepDistributionUiState?
    ) : Computed
    data class Error(val message: String) : Computed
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
