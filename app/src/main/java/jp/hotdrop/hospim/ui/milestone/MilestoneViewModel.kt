package jp.hotdrop.hospim.ui.milestone

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.HospitalColor
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import jp.hotdrop.hospim.usecase.HospitalUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

@HiltViewModel
class MilestoneViewModel @Inject constructor(
    private val dailyRecordUseCase: DailyRecordUseCase,
    private val hospitalUseCase: HospitalUseCase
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
    private var hospitalsById: Map<Int, HospitalUiModel> = emptyMap()
    private var hasLoadedRecords: Boolean = false

    init {
        loadHospitals()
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
        loadHospitals()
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

    private fun loadHospitals() {
        launch {
            when (val result = hospitalUseCase.findAll()) {
                is AppResult.Success -> {
                    hospitalsById = result.value.associate { hospital ->
                        hospital.id to HospitalUiModel(
                            name = hospital.name,
                            color = hospital.color
                        )
                    }
                    rebuildContent()
                }
                is AppResult.Failure -> {
                    if (hospitalsById.isEmpty()) {
                        val message = result.error.message ?: DEFAULT_ERROR_MESSAGE
                        _uiState.update { state ->
                            state.copy(status = MilestoneContentStatus.Error(message))
                        }
                    } else {
                        onUnhandledException(result.error)
                    }
                }
            }
        }
    }

    private fun rebuildContent() {
        if (!hasLoadedRecords) {
            return
        }
        val groups = buildYearGroups(latestRecords, hospitalsById, _uiState.value.sortOrder)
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
        hospitalMap: Map<Int, HospitalUiModel>,
        sortOrder: MilestoneSortOrder
    ): List<MilestoneYearGroup> {
        if (records.isEmpty()) {
            return emptyList()
        }

        val entries = mutableListOf<MilestoneEntry>()
        val visitCounterByDate = mutableMapOf<LocalDate, Int>()
        val milestoneCounterByDate = mutableMapOf<LocalDate, Int>()

        records.forEach { record ->
            val date = record.date
            record.visits.forEach { visit ->
                val visitIndex = visitCounterByDate.getOrElse(date) { 0 }
                visitCounterByDate[date] = visitIndex + 1
                val hospital = hospitalMap[visit.hospitalId]
                val note = visit.note?.trim()?.takeIf { it.isNotEmpty() }
                entries += MilestoneVisitEntry(
                    id = "visit-$date-$visitIndex",
                    date = date,
                    hospitalName = hospital?.name,
                    hospitalColor = hospital?.color,
                    note = note
                )
            }
            val milestoneText = record.milestoneText?.trim()?.takeIf { it.isNotEmpty() }
            if (milestoneText != null) {
                val milestoneIndex = milestoneCounterByDate.getOrElse(date) { 0 }
                milestoneCounterByDate[date] = milestoneIndex + 1
                entries += MilestoneTextEntry(
                    id = "milestone-$date-$milestoneIndex",
                    date = date,
                    text = milestoneText
                )
            }
        }

        if (entries.isEmpty()) {
            return emptyList()
        }

        val comparator = when (sortOrder) {
            MilestoneSortOrder.Descending -> compareByDescending<MilestoneEntry> { it.date }
            MilestoneSortOrder.Ascending -> compareBy<MilestoneEntry> { it.date }
        }.thenBy { entry ->
            when (entry.type) {
                MilestoneEntryType.Visit -> 0
                MilestoneEntryType.Milestone -> 1
            }
        }.thenBy { it.id }

        val sortedEntries = entries.sortedWith(comparator)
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

    private data class HospitalUiModel(
        val name: String,
        val color: HospitalColor
    )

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
    val entries: List<MilestoneEntry>
)

@Immutable
sealed interface MilestoneEntry {
    val id: String
    val date: LocalDate
    val type: MilestoneEntryType
}

@Immutable
data class MilestoneVisitEntry(
    override val id: String,
    override val date: LocalDate,
    val hospitalName: String?,
    val hospitalColor: HospitalColor?,
    val note: String?
) : MilestoneEntry {
    override val type: MilestoneEntryType = MilestoneEntryType.Visit
}

@Immutable
data class MilestoneTextEntry(
    override val id: String,
    override val date: LocalDate,
    val text: String
) : MilestoneEntry {
    override val type: MilestoneEntryType = MilestoneEntryType.Milestone
}

@Immutable
enum class MilestoneEntryType {
    Visit,
    Milestone
}
