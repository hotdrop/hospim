package jp.hotdrop.hospim.ui.milestone

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

@HiltViewModel
class MilestoneViewModel @Inject constructor(
    private val dailyRecordUseCase: DailyRecordUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow<MilestoneContentStatus>(MilestoneContentStatus.Loading)
    val uiState: StateFlow<MilestoneContentStatus> = _uiState.asStateFlow()

    init {
        launch {
            dailyRecordUseCase.observeAll().onStart {
                _uiState.value = MilestoneContentStatus.Loading
            }.collect { result ->
                when (result) {
                    is AppResult.Success -> {
                        _uiState.value = buildSuccessStatus(result.value)
                    }
                    is AppResult.Failure -> {
                        _uiState.value = MilestoneContentStatus.Error(result.error)
                    }
                }
            }
        }
    }

    private fun buildSuccessStatus(records: List<DailyRecord>): MilestoneContentStatus {
        val sortedEntries = records
            .mapNotNull(::mapToEntry)
            .sortedByDescending { it.date }

        if (sortedEntries.isEmpty()) {
            return MilestoneContentStatus.Empty
        }

        val groups = sortedEntries
            .groupBy { it.date.year }
            .entries
            .sortedByDescending { it.key }
            .map { (year, entries) ->
                MilestoneYearGroup(
                    year = year,
                    entries = entries
                )
            }
        return MilestoneContentStatus.Success(groups)
    }

    private fun mapToEntry(record: DailyRecord): MilestoneDayEntry? {
        val noteText = record.note?.trim()?.takeIf { it.isNotEmpty() }
        if (record.hospitalMemo == null && noteText == null) {
            return null
        }
        return MilestoneDayEntry(
            id = "day-${record.date}",
            date = record.date,
            hospitalMemo = record.hospitalMemo,
            note = noteText
        )
    }
}

sealed interface MilestoneContentStatus {
    data object Loading : MilestoneContentStatus
    data object Empty : MilestoneContentStatus
    data class Success(val groups: List<MilestoneYearGroup>) : MilestoneContentStatus
    data class Error(val throwable: Throwable) : MilestoneContentStatus
}

@Immutable
data class MilestoneYearGroup(
    val year: Int,
    val entries: List<MilestoneDayEntry>
)

@Immutable
data class MilestoneDayEntry(
    val id: String,
    val date: LocalDate,
    val hospitalMemo: String?,
    val note: String?
) {
    fun haveHospital(): Boolean {
        return !hospitalMemo.isNullOrEmpty()
    }
}
