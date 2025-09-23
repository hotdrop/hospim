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

    private val _uiState = MutableStateFlow(
        MilestoneUiState(
            sortOrder = MilestoneSortOrder.Descending,
            status = MilestoneContentStatus.Loading
        )
    )
    val uiState: StateFlow<MilestoneUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var latestRecords: List<DailyRecord> = emptyList()
    private var hasLoadedRecords: Boolean = false

    init {
        observeMilestones()
    }

    fun onSortOrderChange(order: MilestoneSortOrder) {
        if (order == _uiState.value.sortOrder) {
            return
        }
        _uiState.update { state ->
            state.copy(sortOrder = order)
        }
        rebuildContent()
    }

    fun retry() {
        observeMilestones(force = true)
    }

    private fun observeMilestones(force: Boolean = false) {
        if (!force && observeJob != null) {
            return
        }
        observeJob?.cancel()
        observeJob = launch {
            dailyRecordUseCase.observeAll()
                .onStart {
                    hasLoadedRecords = false
                    _uiState.update { state ->
                        state.copy(status = MilestoneContentStatus.Loading)
                    }
                }
                .collect { result ->
                    when (result) {
                        is AppResult.Success -> {
                            latestRecords = result.value
                            hasLoadedRecords = true
                            rebuildContent()
                        }
                        is AppResult.Failure -> {
                            latestRecords = emptyList()
                            hasLoadedRecords = false
                            val message = result.error.message ?: DEFAULT_ERROR_MESSAGE
                            _uiState.update { state ->
                                state.copy(status = MilestoneContentStatus.Error(message))
                            }
                        }
                    }
                }
        }
    }

    private fun rebuildContent() {
        if (!hasLoadedRecords) {
            return
        }
        val groups = buildYearGroups(latestRecords, _uiState.value.sortOrder)
        _uiState.update { state ->
            state.copy(
                status = if (groups.isEmpty()) {
                    MilestoneContentStatus.Empty
                } else {
                    MilestoneContentStatus.Success(groups)
                }
            )
        }
    }

    private fun buildYearGroups(
        records: List<DailyRecord>,
        sortOrder: MilestoneSortOrder
    ): List<MilestoneYearGroup> {
        if (records.isEmpty()) {
            return emptyList()
        }

        val entries = records.mapNotNull { record ->
            val noteText = record.note?.trim()?.takeIf { it.isNotEmpty() }
            if (record.hospitalMemo == null && noteText == null) {
                return@mapNotNull null
            }
            MilestoneDayEntry(
                id = "day-${record.date}",
                date = record.date,
                hospitalMemo = record.hospitalMemo,
                note = noteText
            )
        }

        if (entries.isEmpty()) {
            return emptyList()
        }

        val sortedEntries = when (sortOrder) {
            MilestoneSortOrder.Descending -> entries.sortedWith(compareByDescending<MilestoneDayEntry> { it.date })
            MilestoneSortOrder.Ascending -> entries.sortedWith(compareBy<MilestoneDayEntry> { it.date })
        }

        val grouped = sortedEntries.groupBy { it.date.year }
        val sortedYears = when (sortOrder) {
            MilestoneSortOrder.Descending -> grouped.keys.sortedDescending()
            MilestoneSortOrder.Ascending -> grouped.keys.sorted()
        }
        return sortedYears.map { year ->
            MilestoneYearGroup(
                year = year,
                entries = grouped.getValue(year)
            )
        }
    }

    companion object {
        private const val DEFAULT_ERROR_MESSAGE = "原因不明のエラーが発生しました"
    }
}

@Immutable
data class MilestoneUiState(
    val sortOrder: MilestoneSortOrder,
    val status: MilestoneContentStatus
)

@Immutable
sealed interface MilestoneContentStatus {
    data object Loading : MilestoneContentStatus
    data object Empty : MilestoneContentStatus
    data class Success(val groups: List<MilestoneYearGroup>) : MilestoneContentStatus
    data class Error(val message: String) : MilestoneContentStatus
}

@Immutable
enum class MilestoneSortOrder {
    Descending,
    Ascending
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
