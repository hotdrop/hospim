package jp.hotdrop.hospim.ui.setting

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.MedicineUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@HiltViewModel
class SettingViewModel @Inject constructor(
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

            when (val medicineResult = medicineUseCase.findAll()) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            medicineCount = medicineResult.value.size,
                            errorMessage = null,
                            isLoading = false
                        )
                    }
                }
                is AppResult.Failure -> {
                    val message = medicineResult.error.message ?: DEFAULT_ERROR_MESSAGE
                    _uiState.update { state ->
                        state.copy(
                            medicineCount = null,
                            errorMessage = message,
                            isLoading = false
                        )
                    }
                }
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
