package jp.hotdrop.hospim.ui.dailyrecord

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.SleepSession
import jp.hotdrop.hospim.model.SleepTime
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import jp.hotdrop.hospim.usecase.MedicineUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

@HiltViewModel
class DailyRecordViewModel @Inject constructor(
    private val dailyRecordUseCase: DailyRecordUseCase,
    private val medicineUseCase: MedicineUseCase,
    savedStateHandle: SavedStateHandle
) : BaseViewModel() {

    private val targetDate: LocalDate = savedStateHandle.get<String>(DailyRecordNavArgs.Date)?.let {
        runCatching { LocalDate.parse(it) }.getOrNull()
    } ?: LocalDate.now()

    private val _uiState = MutableStateFlow(
        DailyRecordUiState(
            date = targetDate,
            isLoading = true
        )
    )
    val uiState: StateFlow<DailyRecordUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<DailyRecordEvent>()
    val uiEvent: SharedFlow<DailyRecordEvent> = _uiEvent.asSharedFlow()

    private var recordJob: Job? = null
    private var hasInitializedForm = false
    private var originalRecord: DailyRecord? = null

    init {
        observeRecord()
        loadMedicines()
    }

    fun retry() {
        hasInitializedForm = false
        observeRecord(force = true)
        loadMedicines()
    }

    fun onSleepHourChange(value: String) {
        val digits = value.filter(Char::isDigit)
        if (digits.length > TIME_INPUT_MAX_LENGTH) {
            return
        }
        _uiState.update { state ->
            state.copy(sleepHourInput = digits)
        }
    }

    fun onSleepMinuteChange(value: String) {
        val digits = value.filter(Char::isDigit)
        if (digits.length > TIME_INPUT_MAX_LENGTH) {
            return
        }
        val minutes = digits.toIntOrNull()
        if (minutes != null && minutes !in 0..59) {
            return
        }
        _uiState.update { state ->
            state.copy(sleepMinuteInput = digits)
        }
    }

    fun onNoteChange(value: String) {
        _uiState.update { state ->
            state.copy(note = value)
        }
    }

    fun onChangeHospitalMemo(value: String) {
        _uiState.update { state ->
            state.copy(hospitalMemo = value)
        }
    }

    fun onTakeABathChange(value: Boolean) {
        _uiState.update { state ->
            state.copy(takeABath = value)
        }
    }

    fun onToggleInactiveMedicines() {
        _uiState.update { state ->
            state.copy(showInactiveMedicines = !state.showInactiveMedicines)
        }
    }

    fun onMedicationClick(medicineId: Int) {
        _uiState.update { state ->
            val updatedSelection = state.selectedMedicationIds.toMutableSet().also { selection ->
                if (!selection.add(medicineId)) {
                    selection.remove(medicineId)
                }
            }
            state.copy(selectedMedicationIds = updatedSelection)
        }
    }


    fun onSaveClick() {
        val currentState = _uiState.value
        if (currentState.isSaving) {
            return
        }

        val sleepTotalMinutes = calculateSleepMinutes(
            currentState.sleepHourInput,
            currentState.sleepMinuteInput
        )
        val sleepSessions = createSleepSessionsFromTotalMinutes(sleepTotalMinutes)

        val note = currentState.note.trim().ifBlank { null }
        val selectedMedicines = currentState.selectedMedicationIds.sorted()

        val now = Instant.now()
        val baseRecord = originalRecord
        val record = DailyRecord(
            date = currentState.date,
            sleepSessions = sleepSessions,
            medications = selectedMedicines,
            takeABath = currentState.takeABath,
            hospitalMemo = currentState.hospitalMemo,
            note = note,
            createdAt = baseRecord?.createdAt ?: now,
            updatedAt = now
        )

        launch {
            _uiState.update { it.copy(isSaving = true) }
            when (val result = dispatcherIO { dailyRecordUseCase.save(record) }) {
                is AppCompletable.Complete -> {
                    originalRecord = record
                    hasInitializedForm = true
                    _uiState.update { it.copy(isSaving = false) }
                    _uiEvent.emit(DailyRecordEvent.SaveSuccess(record.date))
                }

                is AppCompletable.Failure -> {
                    val message = result.error.message ?: DEFAULT_ERROR_MESSAGE
                    _uiState.update { it.copy(isSaving = false) }
                    _uiEvent.emit(DailyRecordEvent.ShowMessage(message))
                }
            }
        }
    }

    private fun observeRecord(force: Boolean = false) {
        if (recordJob != null && !force) {
            return
        }
        recordJob?.cancel()
        recordJob = launch {
            dailyRecordUseCase.observe(targetDate)
                .onStart {
                    _uiState.update { state ->
                        state.copy(isLoading = true, errorMessage = null)
                    }
                }
                .collect { result ->
                    when (result) {
                        is AppResult.Success -> handleRecordSuccess(result.value)
                        is AppResult.Failure -> handleRecordFailure(result.error)
                    }
                }
        }
    }

    private fun handleRecordSuccess(record: DailyRecord?) {
        originalRecord = record
        if (!hasInitializedForm) {
            hasInitializedForm = true
            populateForm(record)
        } else {
            _uiState.update { state ->
                state.copy(isLoading = false, errorMessage = null)
            }
        }
    }

    private fun handleRecordFailure(error: Throwable) {
        val message = error.message ?: DEFAULT_ERROR_MESSAGE
        _uiState.update { state ->
            state.copy(isLoading = false, errorMessage = message)
        }
    }

    private fun populateForm(record: DailyRecord?) {
        val sleepMinutes = record?.totalSleepMinutes
        val selectedMedicines = record?.medications?.toSet() ?: emptySet()
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                errorMessage = null,
                sleepHourInput = minutesToHourText(sleepMinutes),
                sleepMinuteInput = minutesToMinuteText(sleepMinutes),
                note = record?.note.orEmpty(),
                selectedMedicationIds = selectedMedicines,
                hospitalMemo = record?.hospitalMemo,
                takeABath = record?.takeABath ?: false
            )
        }
    }

    private fun loadMedicines() {
        launch {
            when (val result = dispatcherIO { medicineUseCase.findAll() }) {
                is AppResult.Success -> updateMedicines(result.value)
                is AppResult.Failure -> {
                    _uiEvent.emit(DailyRecordEvent.ShowMessage(result.error.message ?: DEFAULT_ERROR_MESSAGE))
                    _uiState.update { state -> state.copy(medicines = emptyList()) }
                }
            }
        }
    }

    private fun updateMedicines(medicines: List<Medicine>) {
        val chips = medicines.sortedBy { it.name }.map { medicine ->
            MedicineChipUiState(
                id = medicine.id,
                label = medicine.name,
                isActive = medicine.isActive
            )
        }
        _uiState.update { state ->
            val selected = state.selectedMedicationIds.filter { id -> chips.any { it.id == id } }.toSet()
            state.copy(
                medicines = chips,
                selectedMedicationIds = selected
            )
        }
    }

    private fun calculateSleepMinutes(hourText: String, minuteText: String): Int? {
        val hours = hourText.toIntOrNull()
        val minutes = minuteText.toIntOrNull()
        if (hours == null && minutes == null) {
            return null
        }
        val normalizedMinutes = (minutes ?: 0).coerceIn(0, 59)
        return (hours ?: 0) * 60 + normalizedMinutes
    }

    private fun createSleepSessionsFromTotalMinutes(totalMinutes: Int?): List<SleepSession> {
        val minutes = totalMinutes ?: return emptyList()
        if (minutes <= 0) return emptyList()
        if (minutes >= MINUTES_PER_DAY) {
            throw IllegalArgumentException("睡眠時間は1日以内で入力してください")
        }
        val end = SleepTime.fromElapsedMinutes(minutes)
        return listOf(
            SleepSession(
                start = SleepTime(hour = 0, minute = 0),
                end = end
            )
        )
    }

    private fun minutesToHourText(minutes: Int?): String = minutes?.let { (it / 60).toString() } ?: ""

    private fun minutesToMinuteText(minutes: Int?): String = minutes?.let { (it % 60).toString() } ?: ""

    override fun onUnhandledException(t: Throwable) {
        super.onUnhandledException(t)
        val message = t.message ?: DEFAULT_ERROR_MESSAGE
        _uiState.update { state ->
            state.copy(isLoading = false, isSaving = false, errorMessage = message)
        }
        launch {
            _uiEvent.emit(DailyRecordEvent.ShowMessage(message))
        }
    }

    companion object {
        private const val TIME_INPUT_MAX_LENGTH = 2
        private const val DEFAULT_ERROR_MESSAGE = "原因不明のエラーが発生しました"
        private const val MINUTES_PER_DAY = 24 * 60
    }
}

@Immutable
data class DailyRecordUiState(
    val date: LocalDate,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val sleepHourInput: String = "",
    val sleepMinuteInput: String = "",
    val note: String = "",
    val medicines: List<MedicineChipUiState> = emptyList(),
    val selectedMedicationIds: Set<Int> = emptySet(),
    val showInactiveMedicines: Boolean = false,
    val hospitalMemo: String? = null,
    val takeABath: Boolean = false
)

@Immutable
data class MedicineChipUiState(
    val id: Int,
    val label: String,
    val isActive: Boolean
)

sealed interface DailyRecordEvent {
    data class ShowMessage(val message: String) : DailyRecordEvent
    data class SaveSuccess(val date: LocalDate) : DailyRecordEvent
}

object DailyRecordNavArgs {
    const val Date = "date"
}
