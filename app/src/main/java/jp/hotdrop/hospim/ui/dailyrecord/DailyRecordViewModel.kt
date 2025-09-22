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
import jp.hotdrop.hospim.model.DailyRecordVisit
import jp.hotdrop.hospim.model.HospitalColor
import jp.hotdrop.hospim.model.Hospital
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.model.RecordLink
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import jp.hotdrop.hospim.usecase.HospitalUseCase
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
    private val hospitalUseCase: HospitalUseCase,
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
    private var visitIdCounter = 0L
    private var originalRecord: DailyRecord? = null

    init {
        observeRecord()
        loadMedicines()
        loadHospitals()
    }

    fun retry() {
        hasInitializedForm = false
        observeRecord(force = true)
        loadMedicines()
        loadHospitals()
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

    fun onMilestoneChange(value: String) {
        _uiState.update { state ->
            state.copy(milestoneText = value)
        }
    }

    fun onNoteChange(value: String) {
        _uiState.update { state ->
            state.copy(note = value)
        }
    }

    fun onLinkUrlChange(value: String) {
        _uiState.update { state ->
            state.copy(linkUrl = value)
        }
    }

    fun onLinkDescriptionChange(value: String) {
        _uiState.update { state ->
            state.copy(linkDescription = value)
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

    fun onAddVisitClick() {
        val hospitalOptions = _uiState.value.hospitalOptions
        if (hospitalOptions.isEmpty()) {
            launch {
                _uiEvent.emit(DailyRecordEvent.ShowMessage(NO_HOSPITAL_MESSAGE))
            }
            return
        }
        _uiState.update { state ->
            state.copy(
                visitDialogState = VisitDialogState(
                    localId = null,
                    selectedHospitalId = hospitalOptions.first().id,
                    note = "",
                    isNew = true
                )
            )
        }
    }

    fun onEditVisitClick(localId: Long) {
        val currentState = _uiState.value
        val target = currentState.visitItems.firstOrNull { it.localId == localId } ?: return
        val defaultHospitalId = currentState.hospitalOptions.firstOrNull()?.id
        _uiState.update { state ->
            state.copy(
                visitDialogState = VisitDialogState(
                    localId = target.localId,
                    selectedHospitalId = target.hospitalId.takeIf { hospitalId ->
                        state.hospitalOptions.any { it.id == hospitalId }
                    } ?: defaultHospitalId,
                    note = target.note,
                    isNew = false
                )
            )
        }
    }

    fun onDeleteVisitClick(localId: Long) {
        _uiState.update { state ->
            state.copy(
                visitItems = state.visitItems.filterNot { it.localId == localId }
            )
        }
    }

    fun onVisitDialogDismiss() {
        _uiState.update { state ->
            state.copy(visitDialogState = null)
        }
    }

    fun onVisitDialogHospitalSelect(hospitalId: Int) {
        _uiState.update { state ->
            val dialog = state.visitDialogState ?: return@update state
            state.copy(
                visitDialogState = dialog.copy(
                    selectedHospitalId = hospitalId,
                    errorMessage = null
                )
            )
        }
    }

    fun onVisitDialogNoteChange(value: String) {
        _uiState.update { state ->
            val dialog = state.visitDialogState ?: return@update state
            state.copy(
                visitDialogState = dialog.copy(note = value)
            )
        }
    }

    fun onVisitDialogConfirm() {
        val currentState = _uiState.value
        val dialogState = currentState.visitDialogState ?: return
        val hospitalId = dialogState.selectedHospitalId
        if (hospitalId == null) {
            _uiState.update { state ->
                val dialog = state.visitDialogState ?: return@update state
                state.copy(visitDialogState = dialog.copy(errorMessage = SELECT_HOSPITAL_MESSAGE))
            }
            return
        }
        val hospitalInfo = currentState.hospitalOptions.firstOrNull { it.id == hospitalId }
        if (hospitalInfo == null) {
            _uiState.update { state ->
                val dialog = state.visitDialogState ?: return@update state
                state.copy(visitDialogState = dialog.copy(errorMessage = SELECT_HOSPITAL_MESSAGE))
            }
            return
        }
        val trimmedNote = dialogState.note.trim()
        _uiState.update { state ->
            val items = state.visitItems.toMutableList()
            val newItem = VisitItemUiState(
                localId = dialogState.localId ?: nextVisitLocalId(),
                hospitalId = hospitalInfo.id,
                hospitalName = hospitalInfo.name,
                hospitalColor = hospitalInfo.color,
                note = trimmedNote
            )
            if (dialogState.localId == null) {
                items.add(newItem)
            } else {
                val index = items.indexOfFirst { it.localId == dialogState.localId }
                if (index >= 0) {
                    items[index] = newItem
                } else {
                    items.add(newItem)
                }
            }
            state.copy(
                visitItems = items,
                visitDialogState = null
            )
        }
    }

    fun onSaveClick() {
        val currentState = _uiState.value
        if (currentState.isSaving) {
            return
        }

        val linkUrl = currentState.linkUrl.trim()
        val linkDescription = currentState.linkDescription.trim()
        if (linkUrl.isBlank() && linkDescription.isNotBlank()) {
            launch {
                _uiEvent.emit(DailyRecordEvent.ShowMessage(LINK_URL_REQUIRED_MESSAGE))
            }
            return
        }

        val sleepMinutes = calculateSleepMinutes(
            currentState.sleepHourInput,
            currentState.sleepMinuteInput
        )

        val visits = currentState.visitItems.map { item ->
            DailyRecordVisit(
                hospitalId = item.hospitalId,
                note = item.note.ifBlank { null }
            )
        }

        val recordLink = if (linkUrl.isBlank()) {
            null
        } else {
            try {
                RecordLink(
                    url = linkUrl,
                    description = linkDescription.ifBlank { null }
                )
            } catch (e: IllegalArgumentException) {
                launch { _uiEvent.emit(DailyRecordEvent.ShowMessage(e.message ?: DEFAULT_ERROR_MESSAGE)) }
                return
            }
        }

        val milestone = currentState.milestoneText.trim().ifBlank { null }
        val note = currentState.note.trim().ifBlank { null }
        val selectedMedicines = currentState.selectedMedicationIds.sorted()

        val now = Instant.now()
        val baseRecord = originalRecord
        val record = DailyRecord(
            date = currentState.date,
            milestoneText = milestone,
            sleepMinutes = sleepMinutes,
            medications = selectedMedicines,
            visits = visits,
            note = note,
            link = recordLink,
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
        val sleepMinutes = record?.sleepMinutes
        val selectedMedicines = record?.medications?.toSet() ?: emptySet()
        _uiState.update { state ->
            visitIdCounter = 0L
            val updatedVisitItems = record?.visits.orEmpty().map { visit ->
                mapToVisitItem(visit, state.hospitalOptions)
            }
            state.copy(
                isLoading = false,
                errorMessage = null,
                sleepHourInput = minutesToHourText(sleepMinutes),
                sleepMinuteInput = minutesToMinuteText(sleepMinutes),
                milestoneText = record?.milestoneText.orEmpty(),
                note = record?.note.orEmpty(),
                linkUrl = record?.link?.url.orEmpty(),
                linkDescription = record?.link?.description.orEmpty(),
                selectedMedicationIds = selectedMedicines,
                visitItems = updatedVisitItems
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

    private fun loadHospitals() {
        launch {
            when (val result = dispatcherIO { hospitalUseCase.findAll() }) {
                is AppResult.Success -> updateHospitals(result.value)
                is AppResult.Failure -> {
                    _uiEvent.emit(DailyRecordEvent.ShowMessage(result.error.message ?: DEFAULT_ERROR_MESSAGE))
                    _uiState.update { state ->
                        state.copy(hospitalOptions = emptyList())
                    }
                }
            }
        }
    }

    private fun updateHospitals(hospitals: List<Hospital>) {
        val options = hospitals.sortedBy { it.name }.map { hospital ->
            HospitalOptionUiState(
                id = hospital.id,
                name = hospital.name,
                color = hospital.color
            )
        }
        _uiState.update { state ->
            val refreshedVisitItems = state.visitItems.map { item ->
                val match = options.firstOrNull { it.id == item.hospitalId }
                if (match != null) {
                    item.copy(
                        hospitalName = match.name,
                        hospitalColor = match.color
                    )
                } else {
                    item
                }
            }
            state.copy(
                hospitalOptions = options,
                visitItems = refreshedVisitItems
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

    private fun minutesToHourText(minutes: Int?): String = minutes?.let { (it / 60).toString() } ?: ""

    private fun minutesToMinuteText(minutes: Int?): String = minutes?.let { (it % 60).toString() } ?: ""

    private fun mapToVisitItem(
        visit: DailyRecordVisit,
        options: List<HospitalOptionUiState>
    ): VisitItemUiState {
        val match = options.firstOrNull { it.id == visit.hospitalId }
        return VisitItemUiState(
            localId = nextVisitLocalId(),
            hospitalId = visit.hospitalId,
            hospitalName = match?.name ?: "",
            hospitalColor = match?.color ?: HospitalColor.Blue,
            note = visit.note.orEmpty()
        )
    }

    private fun nextVisitLocalId(): Long = visitIdCounter++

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
        private const val NO_HOSPITAL_MESSAGE = "病院情報が登録されていません"
        private const val SELECT_HOSPITAL_MESSAGE = "病院を選択してください"
        private const val LINK_URL_REQUIRED_MESSAGE = "リンクの説明を入力する場合はURLも入力してください"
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
    val milestoneText: String = "",
    val note: String = "",
    val linkUrl: String = "",
    val linkDescription: String = "",
    val medicines: List<MedicineChipUiState> = emptyList(),
    val selectedMedicationIds: Set<Int> = emptySet(),
    val showInactiveMedicines: Boolean = false,
    val visitItems: List<VisitItemUiState> = emptyList(),
    val hospitalOptions: List<HospitalOptionUiState> = emptyList(),
    val visitDialogState: VisitDialogState? = null
)

@Immutable
data class MedicineChipUiState(
    val id: Int,
    val label: String,
    val isActive: Boolean
)

@Immutable
data class VisitItemUiState(
    val localId: Long,
    val hospitalId: Int,
    val hospitalName: String,
    val hospitalColor: HospitalColor,
    val note: String
)

@Immutable
data class HospitalOptionUiState(
    val id: Int,
    val name: String,
    val color: HospitalColor
)

@Immutable
data class VisitDialogState(
    val localId: Long?,
    val selectedHospitalId: Int?,
    val note: String,
    val isNew: Boolean,
    val errorMessage: String? = null
)

sealed interface DailyRecordEvent {
    data class ShowMessage(val message: String) : DailyRecordEvent
    data class SaveSuccess(val date: LocalDate) : DailyRecordEvent
}

object DailyRecordNavArgs {
    const val Date = "date"
}
