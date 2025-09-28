package jp.hotdrop.hospim.ui.calendar

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import jp.hotdrop.hospim.usecase.MedicineUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val useCase: DailyRecordUseCase,
    private val medicineUseCase: MedicineUseCase
) : BaseViewModel() {

    private val minMonth = YearMonth.of(2025, 1)
    private val minDate = minMonth.atDay(1)
    private val maxMonth = YearMonth.of(2030, 12)
    private val maxDate = maxMonth.atEndOfMonth()

    private val initialSelectedDate = clampDate(LocalDate.now())
    private val initialMonth = YearMonth.from(initialSelectedDate)

    private var allJob: Job? = null
    private var medicinesJob: Job? = null

    private val _uiState = MutableStateFlow(
        CalendarUiState(
            calendarStartMonth = minMonth,
            calendarEndMonth = maxMonth,
            currentMonth = initialMonth,
            selectedDate = initialSelectedDate,
            recordsByDate = emptyMap(),
            status = CalendarContentStatus.Loading,
            medicineNames = emptyMap()
        )
    )
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        onLoad()
        observeMedicines()
    }

    private fun onLoad() {
        allJob?.cancel()
        allJob = launch {
            useCase.observeAll()
                .onStart {
                    _uiState.update { it.copy(status = CalendarContentStatus.Loading) }
                }
                .collect { result ->
                    when (result) {
                        is AppResult.Success -> {
                            val records = result.value.associateBy { it.date }
                            _uiState.update { state ->
                                state.copy(
                                    recordsByDate = records,
                                    status = CalendarContentStatus.Success
                                )
                            }
                        }
                        is AppResult.Failure -> {
                            _uiState.update {
                                it.copy(status = CalendarContentStatus.Error(result.error.message!!))
                            }
                        }
                    }
                }
        }
    }

    private fun observeMedicines() {
        medicinesJob?.cancel()
        medicinesJob = launch {
            medicineUseCase.observeAll().collect { result ->
                when (result) {
                    is AppResult.Success -> {
                        val names = result.value.associate { it.id to it.name }
                        _uiState.update { it.copy(medicineNames = names) }
                    }
                    is AppResult.Failure -> {
                        _uiState.update { it.copy(medicineNames = emptyMap()) }
                        onUnhandledException(result.error)
                    }
                }
            }
        }
    }

    fun onVisibleMonthChanged(yearMonth: YearMonth) {
        val target = coerceMonth(yearMonth)
        if (_uiState.value.currentMonth != target) {
            _uiState.update { it.copy(currentMonth = target) }
        }
    }

    fun onDaySelected(date: LocalDate) {
        val clampedDate = clampDate(date)
        val currentState = _uiState.value
        if (clampedDate == currentState.selectedDate) {
            return
        }

        val monthOfDate = YearMonth.from(clampedDate)
        _uiState.update { state ->
            state.copy(
                selectedDate = clampedDate,
                currentMonth = monthOfDate
            )
        }
    }

    private fun coerceMonth(month: YearMonth): YearMonth = when {
        month < minMonth -> minMonth
        month > maxMonth -> maxMonth
        else -> month
    }

    private fun clampDate(date: LocalDate): LocalDate = when {
        date.isBefore(minDate) -> minDate
        date.isAfter(maxDate) -> maxDate
        else -> date
    }
}

@Immutable
data class CalendarUiState(
    val calendarStartMonth: YearMonth,
    val calendarEndMonth: YearMonth,
    val currentMonth: YearMonth,
    val selectedDate: LocalDate,
    val recordsByDate: Map<LocalDate, DailyRecord>,
    val status: CalendarContentStatus,
    val medicineNames: Map<Int, String>
)

sealed interface CalendarContentStatus {
    data object Loading : CalendarContentStatus
    data object Success : CalendarContentStatus
    data class Error(val message: String) : CalendarContentStatus
}
