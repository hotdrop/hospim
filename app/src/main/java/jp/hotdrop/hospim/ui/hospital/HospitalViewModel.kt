package jp.hotdrop.hospim.ui.hospital

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.Hospital
import jp.hotdrop.hospim.model.HospitalColor
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.HospitalUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@HiltViewModel
class HospitalViewModel @Inject constructor(
    private val hospitalUseCase: HospitalUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(HospitalUiState(isLoading = true))
    val uiState: StateFlow<HospitalUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<HospitalEvent>()
    val uiEvent: SharedFlow<HospitalEvent> = _uiEvent.asSharedFlow()

    init {
        refreshHospitals()
    }

    fun refreshHospitals() {
        launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            when (val result = dispatcherIO { hospitalUseCase.findAll() }) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            hospitals = result.value.map { it.toItemUiState() },
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }

                is AppResult.Failure -> {
                    val message = result.error.message ?: DEFAULT_ERROR_MESSAGE
                    _uiState.update { state ->
                        state.copy(
                            hospitals = emptyList(),
                            isLoading = false,
                            errorMessage = message
                        )
                    }
                }
            }
        }
    }

    fun onAddClick() {
        _uiState.update { state ->
            state.copy(
                formState = HospitalFormState(),
                isFormDialogVisible = true
            )
        }
    }

    fun onEditClick(hospitalId: Int) {
        val target = _uiState.value.hospitals.firstOrNull { it.id == hospitalId } ?: return
        _uiState.update { state ->
            state.copy(
                formState = HospitalFormState(
                    id = target.id,
                    name = target.name,
                    note = target.note.orEmpty(),
                    color = target.color
                ),
                isFormDialogVisible = true
            )
        }
    }

    fun onFormDismiss() {
        _uiState.update { state ->
            state.copy(
                isFormDialogVisible = false,
                formState = HospitalFormState()
            )
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { state ->
            state.copy(
                formState = state.formState.copy(
                    name = value,
                    nameError = null
                )
            )
        }
    }

    fun onNoteChange(value: String) {
        _uiState.update { state ->
            state.copy(
                formState = state.formState.copy(note = value)
            )
        }
    }

    fun onColorChange(color: HospitalColor) {
        _uiState.update { state ->
            state.copy(
                formState = state.formState.copy(color = color)
            )
        }
    }

    fun onSaveClick() {
        val currentState = _uiState.value
        val form = currentState.formState
        val trimmedName = form.name.trim()
        val currentId = form.id

        if (trimmedName.isBlank()) {
            _uiState.update { state ->
                state.copy(
                    formState = state.formState.copy(nameError = NAME_REQUIRED_MESSAGE)
                )
            }
            return
        }

        val hasDuplicate = currentState.hospitals.any { hospital ->
            hospital.name == trimmedName && hospital.id != currentId
        }
        if (hasDuplicate) {
            _uiState.update { state ->
                state.copy(
                    formState = state.formState.copy(nameError = NAME_DUPLICATED_MESSAGE)
                )
            }
            return
        }

        launch {
            _uiState.update { state ->
                state.copy(
                    formState = state.formState.copy(
                        isSaving = true,
                        name = trimmedName
                    )
                )
            }

            val hospital = Hospital(
                id = currentId ?: 0,
                name = trimmedName,
                note = form.note.trim().ifBlank { null },
                color = form.color
            )

            when (val result = dispatcherIO { hospitalUseCase.save(hospital) }) {
                is AppCompletable.Complete -> {
                    _uiState.update { state ->
                        state.copy(
                            isFormDialogVisible = false,
                            formState = HospitalFormState(),
                            hasUnsavedChanges = true
                        )
                    }
                    refreshHospitals()
                    _uiEvent.emit(HospitalEvent.ShowSnackbar(SAVE_COMPLETED_MESSAGE))
                }

                is AppCompletable.Failure -> {
                    val message = result.error.message ?: DEFAULT_ERROR_MESSAGE
                    _uiState.update { state ->
                        state.copy(
                            formState = state.formState.copy(isSaving = false)
                        )
                    }
                    _uiEvent.emit(HospitalEvent.ShowSnackbar(message))
                }
            }
        }
    }

    fun consumeHasUnsavedChanges() {
        _uiState.update { state ->
            if (!state.hasUnsavedChanges) state else state.copy(hasUnsavedChanges = false)
        }
    }

    override fun onUnhandledException(t: Throwable) {
        super.onUnhandledException(t)
        val message = t.message ?: DEFAULT_ERROR_MESSAGE
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                formState = state.formState.copy(isSaving = false),
                errorMessage = message
            )
        }
    }

    private fun Hospital.toItemUiState(): HospitalItemUiState =
        HospitalItemUiState(
            id = id,
            name = name,
            note = note,
            color = color
        )

    companion object {
        private const val DEFAULT_ERROR_MESSAGE = "原因不明のエラーが発生しました"
        private const val NAME_REQUIRED_MESSAGE = "病院名を入力してください"
        private const val NAME_DUPLICATED_MESSAGE = "同じ名前の病院が既に登録されています"
        private const val SAVE_COMPLETED_MESSAGE = "病院を保存しました"
    }
}

@Immutable
data class HospitalUiState(
    val hospitals: List<HospitalItemUiState> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isFormDialogVisible: Boolean = false,
    val formState: HospitalFormState = HospitalFormState(),
    val hasUnsavedChanges: Boolean = false
)

@Immutable
data class HospitalItemUiState(
    val id: Int,
    val name: String,
    val note: String?,
    val color: HospitalColor
)

@Immutable
data class HospitalFormState(
    val id: Int? = null,
    val name: String = "",
    val note: String = "",
    val color: HospitalColor = HospitalColor.Blue,
    val nameError: String? = null,
    val isSaving: Boolean = false
) {
    val isEditMode: Boolean get() = id != null
}

sealed interface HospitalEvent {
    data class ShowSnackbar(val message: String) : HospitalEvent
}
