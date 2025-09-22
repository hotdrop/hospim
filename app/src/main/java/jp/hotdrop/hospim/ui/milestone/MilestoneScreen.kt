package jp.hotdrop.hospim.ui.milestone

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.model.HospitalColor
import jp.hotdrop.hospim.model.toComposeColor
import jp.hotdrop.hospim.ui.theme.HospimTheme

@Composable
fun MilestoneScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onNavigateToDailyRecord: (LocalDate) -> Unit = {},
    viewModel: MilestoneViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        MilestoneContent(
            uiState = uiState,
            onSortOrderChange = viewModel::onSortOrderChange,
            onRetry = viewModel::retry,
            onItemClick = onNavigateToDailyRecord,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun MilestoneContent(
    uiState: MilestoneUiState,
    onSortOrderChange: (MilestoneSortOrder) -> Unit,
    onRetry: () -> Unit,
    onItemClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    when (val status = uiState.status) {
        MilestoneContentStatus.Loading -> MilestoneLoading(modifier)
        MilestoneContentStatus.Empty -> MilestoneEmpty(modifier)
        is MilestoneContentStatus.Error -> MilestoneError(
            message = status.message,
            onRetry = onRetry,
            modifier = modifier
        )
        is MilestoneContentStatus.Success -> MilestoneSuccess(
            sortOrder = uiState.sortOrder,
            groups = status.groups,
            onSortOrderChange = onSortOrderChange,
            onItemClick = onItemClick,
            modifier = modifier
        )
    }
}

@Composable
private fun MilestoneLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun MilestoneEmpty(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.milestone_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.milestone_empty_supporting),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MilestoneError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.milestone_error_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(text = stringResource(R.string.milestone_retry))
        }
    }
}

@Composable
private fun MilestoneSuccess(
    sortOrder: MilestoneSortOrder,
    groups: List<MilestoneYearGroup>,
    onSortOrderChange: (MilestoneSortOrder) -> Unit,
    onItemClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
    ) {
        SortOrderRow(
            sortOrder = sortOrder,
            onSortOrderChange = onSortOrderChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
        HorizontalDivider()
        MilestoneList(
            groups = groups,
            onItemClick = onItemClick,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun SortOrderRow(
    sortOrder: MilestoneSortOrder,
    onSortOrderChange: (MilestoneSortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val latestLabel = stringResource(R.string.milestone_sort_latest)
            val oldestLabel = stringResource(R.string.milestone_sort_oldest)
            FilterChip(
                selected = sortOrder == MilestoneSortOrder.Descending,
                onClick = { onSortOrderChange(MilestoneSortOrder.Descending) },
                label = { Text(text = latestLabel) },
                shape = RoundedCornerShape(12.dp)
            )
            FilterChip(
                selected = sortOrder == MilestoneSortOrder.Ascending,
                onClick = { onSortOrderChange(MilestoneSortOrder.Ascending) },
                label = { Text(text = oldestLabel) },
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@Composable
private fun MilestoneList(
    groups: List<MilestoneYearGroup>,
    onItemClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        groups.forEach { group ->
            item(key = "header-${'$'}{group.year}") {
                YearHeader(year = group.year)
            }
            itemsIndexed(
                items = group.entries,
                key = { _, entry -> entry.id },
                contentType = { _, entry -> entry.type }
            ) { index, entry ->
                MilestoneListItem(
                    entry = entry,
                    onItemClick = onItemClick
                )
                if (index != group.entries.lastIndex) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
            item(key = "divider-${'$'}{group.year}") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun YearHeader(
    year: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.milestone_year_title, year),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun MilestoneListItem(
    entry: MilestoneEntry,
    onItemClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val unknownHospitalLabel = stringResource(R.string.daily_record_visit_unknown_hospital)
    val dateLabel = remember(entry.date) {
        entry.date.format(monthDayFormatter)
    }
    val semanticsLabel = remember(entry, dateLabel, unknownHospitalLabel) {
        when (entry) {
            is MilestoneVisitEntry -> buildString {
                append(dateLabel)
                append(' ')
                append(entry.hospitalName ?: unknownHospitalLabel)
                entry.note?.let { note ->
                    append(' ')
                    append(note)
                }
            }
            is MilestoneTextEntry -> "$dateLabel ${entry.text}"
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .clickable(role = Role.Button) { onItemClick(entry.date) }
            .semantics {
                contentDescription = semanticsLabel
                role = Role.Button
            },
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
        Spacer(modifier = Modifier.width(12.dp))
        when (entry) {
            is MilestoneVisitEntry -> VisitEntryContent(entry)
            is MilestoneTextEntry -> MilestoneTextContent(entry)
        }
    }
}

@Composable
private fun VisitEntryContent(entry: MilestoneVisitEntry) {
    val defaultColor = MaterialTheme.colorScheme.onSurface
    val hospitalName = entry.hospitalName ?: stringResource(R.string.daily_record_visit_unknown_hospital)
    val hospitalColor = remember(entry.hospitalColor) {
        entry.hospitalColor?.toComposeColor() ?: defaultColor
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = hospitalName,
            style = MaterialTheme.typography.bodyLarge,
            color = hospitalColor
        )
        entry.note?.let { note ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MilestoneTextContent(entry: MilestoneTextEntry) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = entry.text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private val monthDayFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("M/d", Locale.JAPAN)

@Preview(showBackground = true)
@Composable
private fun MilestoneScreenPreview() {
    val previewGroups = listOf(
        MilestoneYearGroup(
            year = 2025,
            entries = listOf(
                MilestoneVisitEntry(
                    id = "visit-2025-09-17-0",
                    date = LocalDate.of(2025, 9, 17),
                    hospitalName = "サンプル病院",
                    hospitalColor = HospitalColor.Blue,
                    note = "この病院のメモnoteです"
                ),
                MilestoneTextEntry(
                    id = "milestone-2025-09-16",
                    date = LocalDate.of(2025, 9, 16),
                    text = "マイルストーンに記載した文字です"
                ),
                MilestoneTextEntry(
                    id = "milestone-2025-09-13",
                    date = LocalDate.of(2025, 9, 13),
                    text = "長い文字です。あいうえおかきくけこあいうえおかきくけこあいうえおかきくけこ"
                )
            )
        )
    )
    HospimTheme {
        MilestoneContent(
            uiState = MilestoneUiState(
                sortOrder = MilestoneSortOrder.Descending,
                status = MilestoneContentStatus.Success(previewGroups)
            ),
            onSortOrderChange = {},
            onRetry = {},
            onItemClick = {}
        )
    }
}
