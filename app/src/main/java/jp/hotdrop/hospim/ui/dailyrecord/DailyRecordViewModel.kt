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

    private val targetDate: LocalDate = savedStateHandle.get<String>(DailyRecordNavArgs.NAV_ARGS_DATE)?.let {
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
            val nextList = updated.ifEmpty { listOf(newSleepSessionInput()) }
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
        _uiState.update { it.copy(note = value) }
    }

    fun onChangeHospitalMemo(value: String) {
        _uiState.update { it.copy(hospitalMemo = value) }
    }

    fun onTakeSleepingPill(value: Boolean) {
        _uiState.update { it.copy(takeSleepingPill = value) }
    }

    fun onTakeABathChange(value: Boolean) {
        _uiState.update { it.copy(takeABath = value) }
    }

    fun onToggleInactiveMedicines() {
        _uiState.update { it.copy(showInactiveMedicines = !it.showInactiveMedicines) }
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

        try {
            val now = Instant.now()
            val record = DailyRecord(
                date = currentState.date,
                sleepSessions = currentState.sleepSessions.mapNotNull { toSleepSessionOrNull(it) },
                medications = currentState.selectedMedicationIds.sorted(),
                takeSleepingPill = currentState.takeSleepingPill,
                takeABath = currentState.takeABath,
                hospitalMemo = currentState.hospitalMemo,
                note = currentState.note.trim().ifBlank { null },
                createdAt = originalRecord?.createdAt ?: now,
                updatedAt = now
            )
            onSaveRecord(record)
        } catch (error: IllegalArgumentException) {
            launch {
                _uiEvent.emit(DailyRecordEvent.ShowMessage(error.message))
            }
            return
        }
    }

    private fun onSaveRecord(record: DailyRecord) {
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
                    _uiState.update { it.copy(isSaving = false) }
                    _uiEvent.emit(DailyRecordEvent.ShowMessage(result.error.message))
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
                        is AppResult.Failure -> {
                            _uiState.update {
                                it.copy(isLoading = false, errorMessage = result.error.message)
                            }
                        }
                    }
                }
        }
    }

    private fun handleRecordSuccess(record: DailyRecord?) {
        originalRecord = record
        if (hasInitializedForm) {
            _uiState.update { it.copy(isLoading = false, errorMessage = null) }
            return
        }

        hasInitializedForm = true
        val sessionInputs = record?.sleepSessions?.map { session ->
            newSleepSessionInput(
                startHour = session.start.hour.toString(),
                startMinute = session.start.minute.toString(),
                endHour = session.end.hour.toString(),
                endMinute = session.end.minute.toString()
            )
        }?.takeIf { it.isNotEmpty() } ?: listOf(newSleepSessionInput())

        _uiState.update { state ->
            state.copy(
                isLoading = false,
                errorMessage = null,
                sleepSessions = sessionInputs,
                note = record?.note.orEmpty(),
                selectedMedicationIds = record?.medications?.toSet() ?: emptySet(),
                hospitalMemo = record?.hospitalMemo,
                takeABath = record?.takeABath ?: false,
                takeSleepingPill = record?.takeSleepingPill ?: false
            )
        }
    }

    private fun loadMedicines() {
        launch {
            when (val result = dispatcherIO { medicineUseCase.findAll() }) {
                is AppResult.Success -> updateMedicines(result.value)
                is AppResult.Failure -> {
                    _uiEvent.emit(DailyRecordEvent.ShowMessage(result.error.message))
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

    private fun toSleepSessionOrNull(session: SleepSessionInputUiState): SleepSession? {
        val startHourValue = session.startHour.toIntOrNull()
        val startMinuteValue = session.startMinute.toIntOrNull()
        val endHourValue = session.endHour.toIntOrNull()
        val endMinuteValue = session.endMinute.toIntOrNull()

        if (session.startHour.isBlank() && session.startMinute.isBlank() && session.endHour.isBlank() && session.endMinute.isBlank()) {
            return null
        }
        if (startHourValue == null || startMinuteValue == null || endHourValue == null || endMinuteValue == null) {
            return null
        }

        val startTime = SleepTime(startHourValue, startMinuteValue)
        val endTime = SleepTime(endHourValue, endMinuteValue)
        val session = SleepSession(start = startTime, end = endTime)

        return session
    }

    companion object {
        private const val TIME_INPUT_MAX_LENGTH = 2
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
    val takeABath: Boolean = false,
    val takeSleepingPill: Boolean = false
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
    data class ShowMessage(val message: String?) : DailyRecordEvent
    data class SaveSuccess(val date: LocalDate) : DailyRecordEvent
}

object DailyRecordNavArgs {
    const val NAV_ARGS_DATE = "date"
}
