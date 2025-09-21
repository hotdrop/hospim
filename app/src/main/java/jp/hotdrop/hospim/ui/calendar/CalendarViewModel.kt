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
import jp.hotdrop.hospim.usecase.HospitalUseCase
import jp.hotdrop.hospim.usecase.MedicineUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val useCase: DailyRecordUseCase,
    private val hospitalUseCase: HospitalUseCase,
    private val medicineUseCase: MedicineUseCase
) : BaseViewModel() {

    private val minMonth = YearMonth.of(2025, 1)
    private val maxMonth = determineEndMonth(minMonth)
    private val minDate = minMonth.atDay(1)
    private val maxDate = maxMonth.atEndOfMonth()

    private val initialSelectedDate = clampDate(LocalDate.now())
    private val initialMonth = YearMonth.from(initialSelectedDate)

    private val _uiState = MutableStateFlow(
        CalendarUiState(
            calendarStartMonth = minMonth,
            calendarEndMonth = maxMonth,
            currentMonth = initialMonth,
            selectedDate = initialSelectedDate,
            recordsByDate = emptyMap(),
            status = CalendarContentStatus.Loading,
            medicineNames = emptyMap(),
            hospitalInfos = emptyMap()
        )
    )
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var monthJob: Job? = null
    private var observingMonth: YearMonth? = null

    init {
        subscribeMonth(initialMonth, force = true)
        loadMasters()
    }

    fun onVisibleMonthChanged(yearMonth: YearMonth) {
        val target = coerceMonth(yearMonth)
        if (target == observingMonth) {
            return
        }

        val currentSelected = _uiState.value.selectedDate
        val adjustedSelected = adjustSelectedDate(currentSelected, target)

        _uiState.update { state ->
            state.copy(
                currentMonth = target,
                selectedDate = adjustedSelected
            )
        }
        subscribeMonth(target)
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
        subscribeMonth(monthOfDate)
    }

    fun retry() {
        subscribeMonth(_uiState.value.currentMonth, force = true)
    }

    private fun subscribeMonth(month: YearMonth, force: Boolean = false) {
        val target = coerceMonth(month)
        if (!force && observingMonth == target) {
            return
        }
        observingMonth = target
        monthJob?.cancel()
        monthJob = launch {
            useCase.observeByMonth(target)
                .onStart {
                    _uiState.update { state ->
                        state.copy(status = CalendarContentStatus.Loading)
                    }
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
                            val message = result.error.message ?: DEFAULT_ERROR_MESSAGE
                            _uiState.update { state ->
                                state.copy(status = CalendarContentStatus.Error(message))
                            }
                        }
                    }
                }
        }
    }

    private fun loadMasters() {
        loadMedicines()
        loadHospitals()
    }

    private fun loadMedicines() {
        launch {
            when (val result = medicineUseCase.findAll()) {
                is AppResult.Success -> {
                    val names = result.value.associate { it.id to it.name }
                    _uiState.update { state ->
                        state.copy(medicineNames = names)
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(medicineNames = emptyMap())
                    }
                    onUnhandledException(result.error)
                }
            }
        }
    }

    private fun loadHospitals() {
        launch {
            when (val result = hospitalUseCase.findAll()) {
                is AppResult.Success -> {
                    val infos = result.value.associate { hospital ->
                        hospital.id to HospitalUiModel(
                            name = hospital.name,
                            color = hospital.color
                        )
                    }
                    _uiState.update { state ->
                        state.copy(hospitalInfos = infos)
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(hospitalInfos = emptyMap())
                    }
                    onUnhandledException(result.error)
                }
            }
        }
    }

    private fun determineEndMonth(minMonth: YearMonth): YearMonth {
        val candidate = YearMonth.now().plusYears(1)
        return if (candidate < minMonth) minMonth else candidate
    }

    private fun coerceMonth(month: YearMonth): YearMonth = when {
        month < minMonth -> minMonth
        month > maxMonth -> maxMonth
        else -> month
    }

    private fun adjustSelectedDate(current: LocalDate, targetMonth: YearMonth): LocalDate {
        val currentMonth = YearMonth.from(current)
        if (currentMonth == targetMonth) {
            return clampDate(current)
        }
        val dayOfMonth = current.dayOfMonth.coerceAtMost(targetMonth.lengthOfMonth())
        return clampDate(targetMonth.atDay(dayOfMonth))
    }

    private fun clampDate(date: LocalDate): LocalDate = when {
        date.isBefore(minDate) -> minDate
        date.isAfter(maxDate) -> maxDate
        else -> date
    }

    companion object {
        private const val DEFAULT_ERROR_MESSAGE = "原因不明のエラーが発生しました"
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
    val medicineNames: Map<Int, String>,
    val hospitalInfos: Map<Int, HospitalUiModel>
)

sealed interface CalendarContentStatus {
    data object Loading : CalendarContentStatus
    data object Success : CalendarContentStatus
    data class Error(val message: String) : CalendarContentStatus
}

@Immutable
data class HospitalUiModel(
    val name: String,
    val color: String
)
