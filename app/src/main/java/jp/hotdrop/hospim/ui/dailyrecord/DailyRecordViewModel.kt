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

    private var nextSleepSessionId = 0L

    private fun newSleepSessionInput(
        startHour: String = "",
        startMinute: String = "",
        endHour: String = "",
        endMinute: String = ""
    ): SleepSessionInputUiState = SleepSessionInputUiState(
        id = nextSleepSessionId++,
        startHour = startHour,
        startMinute = startMinute,
        endHour = endHour,
        endMinute = endMinute
    )

    private val _uiState = MutableStateFlow(
        DailyRecordUiState(
            date = targetDate,
            isLoading = true,
            sleepSessions = listOf(newSleepSessionInput())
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

    fun onAddSleepSession() {
        _uiState.update { state ->
            state.copy(sleepSessions = state.sleepSessions + newSleepSessionInput())
        }
    }

    fun onRemoveSleepSession(id: Long) {
        _uiState.update { state ->
            val updated = state.sleepSessions.filterNot { it.id == id }
            val nextList = if (updated.isEmpty()) listOf(newSleepSessionInput()) else updated
            state.copy(sleepSessions = nextList)
        }
    }

    fun onSleepSessionStartHourChange(id: Long, value: String) {
        val sanitized = sanitizeHour(value) ?: return
        updateSleepSession(id) { session -> session.copy(startHour = sanitized) }
    }

    fun onSleepSessionStartMinuteChange(id: Long, value: String) {
        val sanitized = sanitizeMinute(value) ?: return
        updateSleepSession(id) { session -> session.copy(startMinute = sanitized) }
    }

    fun onSleepSessionEndHourChange(id: Long, value: String) {
        val sanitized = sanitizeHour(value) ?: return
        updateSleepSession(id) { session -> session.copy(endHour = sanitized) }
    }

    fun onSleepSessionEndMinuteChange(id: Long, value: String) {
        val sanitized = sanitizeMinute(value) ?: return
        updateSleepSession(id) { session -> session.copy(endMinute = sanitized) }
    }

    private fun updateSleepSession(
        id: Long,
        transform: (SleepSessionInputUiState) -> SleepSessionInputUiState
    ) {
        _uiState.update { state ->
            val updated = state.sleepSessions.map { session ->
                if (session.id == id) transform(session) else session
            }
            state.copy(sleepSessions = updated)
        }
    }

    private fun sanitizeHour(value: String): String? {
        val digits = value.filter(Char::isDigit)
        if (digits.length > TIME_INPUT_MAX_LENGTH) {
            return null
        }
        if (digits.isBlank()) {
            return digits
        }
        val number = digits.toIntOrNull() ?: return null
        return if (number in 0..23) digits else null
    }

    private fun sanitizeMinute(value: String): String? {
        val digits = value.filter(Char::isDigit)
        if (digits.length > TIME_INPUT_MAX_LENGTH) {
            return null
        }
        if (digits.isBlank()) {
            return digits
        }
        val number = digits.toIntOrNull() ?: return null
        return if (number in 0..59) digits else null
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

        val sleepSessions = try {
            currentState.sleepSessions.mapNotNull { it.toSleepSessionOrNull() }
        } catch (error: IllegalArgumentException) {
            val message = error.message ?: SLEEP_INPUT_ERROR_MESSAGE
            launch {
                _uiEvent.emit(DailyRecordEvent.ShowMessage(message))
            }
            return
        }

        val note = currentState.note.trim().ifBlank { null }
        val selectedMedicines = currentState.selectedMedicationIds.sorted()

        val now = Instant.now()
        val baseRecord = originalRecord
        val record = try {
            DailyRecord(
                date = currentState.date,
                sleepSessions = sleepSessions,
                medications = selectedMedicines,
                takeABath = currentState.takeABath,
                hospitalMemo = currentState.hospitalMemo,
                note = note,
                createdAt = baseRecord?.createdAt ?: now,
                updatedAt = now
            )
        } catch (error: IllegalArgumentException) {
            val message = error.message ?: SLEEP_INPUT_ERROR_MESSAGE
            launch {
                _uiEvent.emit(DailyRecordEvent.ShowMessage(message))
            }
            return
        }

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
        val selectedMedicines = record?.medications?.toSet() ?: emptySet()
        val sessionInputs = record?.sleepSessions
            ?.map { session ->
                newSleepSessionInput(
                    startHour = session.start.hour.toString(),
                    startMinute = session.start.minute.toString(),
                    endHour = session.end.hour.toString(),
                    endMinute = session.end.minute.toString()
                )
            }
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(newSleepSessionInput())

        _uiState.update { state ->
            state.copy(
                isLoading = false,
                errorMessage = null,
                sleepSessions = sessionInputs,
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

    private fun SleepSessionInputUiState.toSleepSessionOrNull(): SleepSession? {
        if (startHour.isBlank() && startMinute.isBlank() && endHour.isBlank() && endMinute.isBlank()) {
            return null
        }

        val startHourValue = startHour.toIntOrNull() ?: throw IllegalArgumentException(SLEEP_INPUT_ERROR_MESSAGE)
        val startMinuteValue = startMinute.toIntOrNull() ?: throw IllegalArgumentException(SLEEP_INPUT_ERROR_MESSAGE)
        val endHourValue = endHour.toIntOrNull() ?: throw IllegalArgumentException(SLEEP_INPUT_ERROR_MESSAGE)
        val endMinuteValue = endMinute.toIntOrNull() ?: throw IllegalArgumentException(SLEEP_INPUT_ERROR_MESSAGE)

        val startTime = SleepTime(startHourValue, startMinuteValue)
        val endTime = SleepTime(endHourValue, endMinuteValue)
        val session = SleepSession(start = startTime, end = endTime)
        require(session.durationMinutes > 0) { SLEEP_INPUT_ERROR_MESSAGE }
        return session
    }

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
        private const val SLEEP_INPUT_ERROR_MESSAGE = "睡眠時間の入力内容を確認してください"
    }
}

@Immutable
data class DailyRecordUiState(
    val date: LocalDate,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val sleepSessions: List<SleepSessionInputUiState> = emptyList(),
    val note: String = "",
    val medicines: List<MedicineChipUiState> = emptyList(),
    val selectedMedicationIds: Set<Int> = emptySet(),
    val showInactiveMedicines: Boolean = false,
    val hospitalMemo: String? = null,
    val takeABath: Boolean = false
)

@Immutable
data class SleepSessionInputUiState(
    val id: Long,
    val startHour: String = "",
    val startMinute: String = "",
    val endHour: String = "",
    val endMinute: String = ""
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
