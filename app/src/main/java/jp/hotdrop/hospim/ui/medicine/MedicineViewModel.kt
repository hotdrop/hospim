package jp.hotdrop.hospim.ui.medicine

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.MedicineUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@HiltViewModel
class MedicineViewModel @Inject constructor(
    private val medicineUseCase: MedicineUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(MedicineUiState(isLoading = true))
    val uiState: StateFlow<MedicineUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<MedicineEvent>()
    val uiEvent: SharedFlow<MedicineEvent> = _uiEvent.asSharedFlow()

    init {
        refreshMedicines()
    }

    fun refreshMedicines() {
        launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            when (val result = dispatcherIO { medicineUseCase.findAll() }) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            medicines = result.value.map { it.toItemUiState() },
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }

                is AppResult.Failure -> {
                    val message = result.error.message ?: DEFAULT_ERROR_MESSAGE
                    _uiState.update { state ->
                        state.copy(
                            medicines = emptyList(),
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
                formState = MedicineFormState(),
                isFormDialogVisible = true
            )
        }
    }

    fun onEditClick(medicineId: Int) {
        val target = _uiState.value.medicines.firstOrNull { it.id == medicineId } ?: return
        _uiState.update { state ->
            state.copy(
                formState = MedicineFormState(
                    id = target.id,
                    name = target.name,
                    note = target.note.orEmpty(),
                    isActive = target.isActive
                ),
                isFormDialogVisible = true
            )
        }
    }

    fun onFormDismiss() {
        _uiState.update { state ->
            state.copy(
                isFormDialogVisible = false,
                formState = MedicineFormState()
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

    fun onActiveChange(value: Boolean) {
        _uiState.update { state ->
            state.copy(
                formState = state.formState.copy(isActive = value)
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
                    formState = state.formState.copy(nameError = "お薬名を入力してください")
                )
            }
            return
        }

        val hasDuplicate = currentState.medicines.any { medicine ->
            medicine.name.equals(trimmedName, ignoreCase = false) && medicine.id != currentId
        }
        if (hasDuplicate) {
            _uiState.update { state ->
                state.copy(
                    formState = state.formState.copy(nameError = "同じ名前のお薬が既に登録されています")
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

            val medicine = Medicine(
                id = currentId ?: 0,
                name = trimmedName,
                note = form.note.trim().ifBlank { null },
                isActive = form.isActive
            )

            when (val result = dispatcherIO { medicineUseCase.save(medicine) }) {
                is AppCompletable.Complete -> {
                    _uiState.update { state ->
                        state.copy(
                            isFormDialogVisible = false,
                            formState = MedicineFormState(),
                            hasUnsavedChanges = true
                        )
                    }
                    refreshMedicines()
                    _uiEvent.emit(MedicineEvent.ShowSnackbar("お薬を保存しました"))
                }

                is AppCompletable.Failure -> {
                    val message = result.error.message ?: DEFAULT_ERROR_MESSAGE
                    _uiState.update { state ->
                        state.copy(
                            formState = state.formState.copy(isSaving = false)
                        )
                    }
                    _uiEvent.emit(MedicineEvent.ShowSnackbar(message))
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

    private fun Medicine.toItemUiState(): MedicineItemUiState =
        MedicineItemUiState(
            id = id,
            name = name,
            note = note,
            isActive = isActive
        )

    companion object {
        private const val DEFAULT_ERROR_MESSAGE = "原因不明のエラーが発生しました"
    }
}

@Immutable
data class MedicineUiState(
    val medicines: List<MedicineItemUiState> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isFormDialogVisible: Boolean = false,
    val formState: MedicineFormState = MedicineFormState(),
    val hasUnsavedChanges: Boolean = false
)

@Immutable
data class MedicineItemUiState(
    val id: Int,
    val name: String,
    val note: String?,
    val isActive: Boolean
)

@Immutable
data class MedicineFormState(
    val id: Int? = null,
    val name: String = "",
    val note: String = "",
    val isActive: Boolean = true,
    val nameError: String? = null,
    val isSaving: Boolean = false
) {
    val isEditMode: Boolean get() = id != null
}

sealed interface MedicineEvent {
    data class ShowSnackbar(val message: String) : MedicineEvent
}
