package jp.hotdrop.hospim.ui.setting

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.HospitalUseCase
import jp.hotdrop.hospim.usecase.MedicineUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@HiltViewModel
class SettingViewModel @Inject constructor(
    private val hospitalUseCase: HospitalUseCase,
    private val medicineUseCase: MedicineUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(SettingUiState())
    val uiState: StateFlow<SettingUiState> = _uiState.asStateFlow()

    init {
        refreshMasterCounts()
    }

    fun refreshMasterCounts() {
        launch {
            _uiState.update { state ->
                state.copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            val medicineResult = medicineUseCase.findAll()
            val hospitalResult = hospitalUseCase.findAll()

            val messages = buildList {
                if (medicineResult is AppResult.Failure) {
                    add(medicineResult.error.message ?: DEFAULT_ERROR_MESSAGE)
                }
                if (hospitalResult is AppResult.Failure) {
                    add(hospitalResult.error.message ?: DEFAULT_ERROR_MESSAGE)
                }
            }

            val errorMessage = messages.joinToString(separator = "\n").ifBlank { null }

            val medicineCount = when (medicineResult) {
                is AppResult.Success -> medicineResult.value.size
                is AppResult.Failure -> null
            }
            val hospitalCount = when (hospitalResult) {
                is AppResult.Success -> hospitalResult.value.size
                is AppResult.Failure -> null
            }

            _uiState.update { state ->
                state.copy(
                    medicineCount = medicineCount,
                    hospitalCount = hospitalCount,
                    errorMessage = errorMessage,
                    isLoading = false
                )
            }
        }
    }

    fun onLoginClick() {
        // TODO: Firebase Auth のログイン処理を実装する
    }

    fun onLogoutClick() {
        // TODO: Firebase Auth のログアウト処理を実装する
    }

    fun onRestoreClick() {
        _uiState.update { state ->
            state.copy(isRestoreConfirmDialogVisible = true)
        }
    }

    fun onRestoreDialogDismiss() {
        _uiState.update { state ->
            state.copy(isRestoreConfirmDialogVisible = false)
        }
    }

    fun onRestoreConfirm() {
        _uiState.update { state ->
            state.copy(isRestoreConfirmDialogVisible = false)
        }
        // TODO: Firestore から全量取得し未存在日付のみ挿入するリストア処理を実装する
    }

    override fun onUnhandledException(t: Throwable) {
        super.onUnhandledException(t)
        val message = t.message ?: DEFAULT_ERROR_MESSAGE
        _uiState.update { state ->
            state.copy(
                errorMessage = message,
                isLoading = false
            )
        }
    }

    companion object {
        private const val DEFAULT_ERROR_MESSAGE = "原因不明のエラーが発生しました"
    }
}

@Immutable
data class SettingUiState(
    val account: AccountUiState = AccountUiState(),
    val medicineCount: Int? = null,
    val hospitalCount: Int? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isRestoreConfirmDialogVisible: Boolean = false
)

@Immutable
data class AccountUiState(
    val email: String? = null,
    val nickname: String? = null,
    val isLoggedIn: Boolean = false
)
