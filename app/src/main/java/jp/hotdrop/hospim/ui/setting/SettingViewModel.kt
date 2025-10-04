package jp.hotdrop.hospim.ui.setting

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.AuthUseCase
import jp.hotdrop.hospim.usecase.MedicineUseCase
import jp.hotdrop.hospim.usecase.RestoreUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@HiltViewModel
class SettingViewModel @Inject constructor(
    private val authUseCase: AuthUseCase,
    private val medicineUseCase: MedicineUseCase,
    private val restoreUseCase: RestoreUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(SettingUiState())
    val uiState: StateFlow<SettingUiState> = _uiState.asStateFlow()

    init {
        launch {
            _uiState.update { it.copy(isLoading = true) }
            val user = authUseCase.fetchCurrentUser()
            val accountState = AccountUiState(
                email = user?.email,
                nickname = user?.displayName,
                isLoggedIn = user != null
            )
            _uiState.update { it.copy(account = accountState) }
            val lastSyncedAt = dispatcherIO { restoreUseCase.fetchLastDailyRecordSyncedAt() }
            _uiState.update {
                it.copy(lastDailyRecordSyncedDateLabel = formatLastSyncedAt(lastSyncedAt))
            }
            onLoadMedicineCount()
        }
    }

    suspend fun onLoadMedicineCount() {
        when (val result = dispatcherIO { medicineUseCase.findAll() }) {
            is AppResult.Success -> _uiState.update {
                it.copy(medicineCount = result.value.size, isLoading = false)
            }
            is AppResult.Failure -> _uiState.update {
                it.copy(
                    errorMessage = result.error.message,
                    isLoading = false
                )
            }
        }
    }

    fun onLoginClick() {
        launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = dispatcherIO { authUseCase.signInWithGoogle() }) {
                is AppResult.Success -> {
                    _uiState.update {
                        val user = result.value
                        it.copy(
                            account = AccountUiState(
                                email = user.email,
                                nickname = user.displayName,
                                isLoggedIn = true
                            ),
                            isLoading = false
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(errorMessage = result.error.message, isLoading = false)
                    }
                }
            }
        }
    }

    fun onLogoutClick() {
        launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = dispatcherIO { authUseCase.signOut() }) {
                is AppCompletable.Complete -> {
                    _uiState.update {
                        it.copy(account = AccountUiState(), isLoading = false)
                    }
                }
                is AppCompletable.Failure -> {
                    _uiState.update {
                        it.copy(errorMessage = result.error.message, isLoading = false)
                    }
                }
            }
        }
    }

    fun refreshMedicineCount() {
        launch {
            _uiState.update { it.copy(isLoading = true) }
            onLoadMedicineCount()
        }
    }

    fun onRestoreClick() {
        _uiState.update { it.copy(isRestoreConfirmDialogVisible = true) }
    }

    fun onRestoreDialogDismiss() {
        _uiState.update { it.copy(isRestoreConfirmDialogVisible = false) }
    }

    fun onExecRestoreData() {
        _uiState.update {
            it.copy(
                isRestoreConfirmDialogVisible = false,
                isLoading = true
            )
        }
        launch {
            when (val result = dispatcherIO { restoreUseCase.restore() }) {
                AppCompletable.Complete -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
                is AppCompletable.Failure -> {
                    _uiState.update {
                        it.copy(errorMessage = result.error.message, isLoading = false)
                    }
                }
            }
        }
    }

    fun onDismissErrorDialog() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun formatLastSyncedAt(instant: Instant?): String {
        if (instant == null) {
            return "ー"
        }
        return instant
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(LAST_SYNCED_DATE_FORMATTER)
    }

    private companion object {
        val LAST_SYNCED_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.JAPAN)
    }
}

@Immutable
data class SettingUiState(
    val account: AccountUiState = AccountUiState(),
    val medicineCount: Int? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isRestoreConfirmDialogVisible: Boolean = false,
    val lastDailyRecordSyncedDateLabel: String = "ー"
)

@Immutable
data class AccountUiState(
    val email: String? = null,
    val nickname: String? = null,
    val isLoggedIn: Boolean = false
)
