package jp.hotdrop.hospim.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.DailyRecordVisit
import jp.hotdrop.hospim.model.HospitalColor
import jp.hotdrop.hospim.model.RecordLink
import jp.hotdrop.hospim.model.toComposeColor
import jp.hotdrop.hospim.ui.theme.HospimTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.time.temporal.WeekFields
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.LazyThreadSafetyMode

@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onEditRecord: (LocalDate) -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel()
) {
    // ViewModelはこの中でだけ使用すること！
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(contentPadding)
    ) {
        CalendarContents(
            uiState = uiState,
            onDayClick = viewModel::onDaySelected,
            onRetry = viewModel::retry,
            onMonthChanged = viewModel::onVisibleMonthChanged,
            onEditRecord = onEditRecord
        )
    }
}

@Composable
private fun CalendarContents(
    uiState: CalendarUiState,
    onDayClick: (LocalDate) -> Unit,
    onRetry: () -> Unit,
    onMonthChanged: (YearMonth) -> Unit,
    onEditRecord: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstDayOfWeek = remember { getFirstDayOfWeek() }
    val daysOfWeek = remember(firstDayOfWeek) { daysOfWeek(firstDayOfWeek) }

    val calendarState = rememberCalendarState(
        startMonth = uiState.calendarStartMonth,
        endMonth = uiState.calendarEndMonth,
        firstVisibleMonth = uiState.currentMonth,
        firstDayOfWeek = firstDayOfWeek
    )

    LaunchedEffect(uiState.currentMonth) {
        if (calendarState.firstVisibleMonth.yearMonth != uiState.currentMonth) {
            calendarState.scrollToMonth(uiState.currentMonth)
        }
    }

    LaunchedEffect(calendarState) {
        snapshotFlow { calendarState.firstVisibleMonth.yearMonth }
            .distinctUntilChanged()
            .collect(onMonthChanged)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            CalendarHeader(
                currentMonth = uiState.currentMonth,
                canNavigatePrevious = uiState.currentMonth > uiState.calendarStartMonth,
                canNavigateNext = uiState.currentMonth < uiState.calendarEndMonth,
                onClickPrevious = { onMonthChanged(uiState.currentMonth.minusMonths(1)) },
                onClickNext = { onMonthChanged(uiState.currentMonth.plusMonths(1)) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    WeekDaysRow(daysOfWeek = daysOfWeek)
                    HorizontalCalendar(
                        state = calendarState,
                        dayContent = { day ->
                            val record = uiState.recordsByDate[day.date]
                            CalendarDayCell(
                                day = day,
                                record = record,
                                isSelected = day.date == uiState.selectedDate,
                                onClick = onDayClick
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                DailyRecordSection(
                    selectedDate = uiState.selectedDate,
                    record = uiState.recordsByDate[uiState.selectedDate],
                    status = uiState.status,
                    onRetry = onRetry,
                    medicineNames = uiState.medicineNames,
                    hospitalInfos = uiState.hospitalInfos,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        FloatingActionButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 24.dp),
            onClick = { onEditRecord(uiState.selectedDate) }
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "記録を編集"
            )
        }
    }
}

@Composable
private fun CalendarHeader(
    currentMonth: YearMonth,
    canNavigatePrevious: Boolean,
    canNavigateNext: Boolean,
    onClickPrevious: () -> Unit,
    onClickNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val monthText = remember(currentMonth) { formatMonth(currentMonth) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onClickPrevious, enabled = canNavigatePrevious) {
            Icon(imageVector = Icons.Rounded.ChevronLeft, contentDescription = "前の月へ")
        }
        Text(
            text = monthText,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onClickNext, enabled = canNavigateNext) {
            Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = "次の月へ")
        }
    }
}

@Composable
private fun WeekDaysRow(
    daysOfWeek: List<DayOfWeek>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        daysOfWeek.forEach { dayOfWeek ->
            Text(
                text = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: CalendarDay,
    record: DailyRecord?,
    isSelected: Boolean,
    onClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val hasMilestone = remember(record) { !record?.milestoneText.isNullOrBlank() }
    val hasRecord = remember(record) { record != null }
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val dayTextColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        day.position != DayPosition.MonthDate -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.onSurface
    }
    val semanticsText = remember(day, hasRecord, hasMilestone) {
        buildString {
            append(formatFullDate(day.date))
            if (hasRecord) {
                append("、記録あり")
            }
            if (hasMilestone) {
                append("、マイルストーンあり")
            }
            if (day.position != DayPosition.MonthDate) {
                append("、当月外")
            }
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(4.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .semantics { contentDescription = semanticsText }
            .let { base ->
                if (day.position == DayPosition.MonthDate) {
                    base.clickableWithRole { onClick(day.date) }
                } else {
                    base
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyLarge,
            color = dayTextColor
        )

        if (hasMilestone) {
            IndicatorDot(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp),
                color = MaterialTheme.colorScheme.tertiary
            )
        } else if (hasRecord) {
            IndicatorDot(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp),
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun IndicatorDot(
    modifier: Modifier = Modifier,
    color: Color
) {
    Box(
        modifier = modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun DailyRecordSection(
    selectedDate: LocalDate,
    record: DailyRecord?,
    status: CalendarContentStatus,
    onRetry: () -> Unit,
    medicineNames: Map<Int, String>,
    hospitalInfos: Map<Int, HospitalUiModel>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Text(
                modifier = Modifier.padding(bottom = 8.dp),
                text = formatFullDate(selectedDate),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedContent(
                targetState = status to record,
                label = "dailyRecord"
            ) { (currentStatus, currentRecord) ->
                when (currentStatus) {
                    CalendarContentStatus.Loading -> LoadingContent()
                    is CalendarContentStatus.Error -> ErrorContent(
                        message = currentStatus.message,
                        onRetry = onRetry
                    )
                    CalendarContentStatus.Success -> DailyRecordContent(
                        record = currentRecord,
                        medicineNames = medicineNames,
                        hospitalInfos = hospitalInfos
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 3.dp)
        Text(text = "読み込み中です…", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
        TextButton(onClick = onRetry) {
            Text(text = "再読み込み")
        }
    }
}

@Composable
private fun DailyRecordContent(
    record: DailyRecord?,
    medicineNames: Map<Int, String>,
    hospitalInfos: Map<Int, HospitalUiModel>
) {
    if (record == null) {
        Text(text = "この日の記録はまだありません。")
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DetailOneLineRow(
            label = "睡眠",
            value = formatSleep(record.sleepMinutes),
            icon = painterResource(R.drawable.ic_sleep)
        )
        DetailOneLineRow(
            label = "服薬",
            value = formatMedicationNames(record.medications, medicineNames),
            icon = painterResource(R.drawable.ic_medicine)
        )
        if (record.visits.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                record.visits.forEachIndexed { index, visit ->
                    VisitRow(
                        visit = visit,
                        hospitalInfo = hospitalInfos[visit.hospitalId]!!
                    )
                }
            }
        }
        record.note?.let {
            DetailRow(
                label = "メモ",
                value = it,
                icon = painterResource(R.drawable.ic_note)
            )
        }
        record.link?.let { link ->
            DetailRow(
                label = "リンク",
                value = formatLink(link),
                icon = painterResource(R.drawable.ic_video)
            )
        }
    }
}

@Composable
private fun DetailOneLineRow(
    label: String,
    value: String? = null,
    icon: Painter,
    contentDescription: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$label : ${value ?: "ー"}",
        )
    }
}

@Composable
private fun VisitRow(
    visit: DailyRecordVisit,
    hospitalInfo: HospitalUiModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_hospital),
                contentDescription = "",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = hospitalInfo.name,
                color = hospitalInfo.color.toComposeColor()
            )
        }

        visit.note?.takeIf { it.isNotBlank() }?.let {
            Text(
                modifier = Modifier.padding(start = 32.dp),
                text = it,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun DetailRow(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    icon: Painter,
    contentDescription: String? = null
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        }
        Text(text = value)
    }
}

private fun formatMedicationNames(
    medicationIds: List<Int>,
    medicineNames: Map<Int, String>
): String {
    if (medicationIds.isEmpty()) {
        return "服薬なし"
    }
    return medicationIds.joinToString(separator = ", ") { id ->
        medicineNames[id] ?: "ID:$id"
    }
}

private fun formatSleep(minutes: Int?): String {
    if (minutes == null) return "記録なし"
    val hours = minutes / 60
    val remainder = minutes % 60
    return if (remainder == 0) {
        "${hours}時間"
    } else {
        "${hours}時間${remainder}分"
    }
}

private fun formatLink(link: RecordLink): String {
    return buildString {
        append(link.url)
        link.description?.takeIf { it.isNotBlank() }?.let { desc ->
            append("（")
            append(desc)
            append("）")
        }
    }
}

private fun formatMonth(yearMonth: YearMonth): String =
    yearMonth.format(MONTH_FORMATTER)

private fun formatFullDate(date: LocalDate): String =
    date.format(FULL_DATE_FORMATTER)

private fun getFirstDayOfWeek(): DayOfWeek =
    WeekFields.of(Locale.getDefault()).firstDayOfWeek

private fun daysOfWeek(firstDayOfWeek: DayOfWeek): List<DayOfWeek> {
    val days = DayOfWeek.entries
    val startIndex = days.indexOf(firstDayOfWeek)
    if (startIndex == -1) return days
    return buildList {
        addAll(days.subList(startIndex, days.size))
        if (startIndex != 0) {
            addAll(days.subList(0, startIndex))
        }
    }
}

private fun Modifier.clickableWithRole(onClick: () -> Unit): Modifier =
    this.clickable(
        onClick = onClick,
        role = Role.Button
    )

private val MONTH_FORMATTER: DateTimeFormatter by lazy(LazyThreadSafetyMode.NONE) {
    DateTimeFormatter.ofPattern("uuuu年M月", Locale.getDefault())
}

private val FULL_DATE_FORMATTER: DateTimeFormatter by lazy(LazyThreadSafetyMode.NONE) {
    DateTimeFormatter.ofPattern("uuuu年M月d日 (EEE)", Locale.getDefault())
}

// CalendarScreenは絶対にPreviewしない
@Preview(showBackground = true)
@Composable
private fun CalendarContentsPreview() {
    HospimTheme {
        val today = LocalDate.of(2025, 1, 15)
        val records = mapOf(
            LocalDate.of(2025, 1, 14) to sampleRecord(date = LocalDate.of(2025, 1, 14), milestone = "デイサービス参加"),
            today to sampleRecord(date = today)
        )
        CalendarContents(
            uiState = CalendarUiState(
                calendarStartMonth = YearMonth.of(2025, 1),
                calendarEndMonth = YearMonth.of(2026, 1),
                currentMonth = YearMonth.of(2025, 1),
                selectedDate = today,
                recordsByDate = records,
                status = CalendarContentStatus.Success,
                medicineNames = mapOf(1 to "睡眠薬A", 2 to "整腸剤B"),
                hospitalInfos = mapOf(
                    10 to HospitalUiModel(name = "さくら内科", color = HospitalColor.Blue),
                    12 to HospitalUiModel(name = "ゆめクリニック", color = HospitalColor.Green)
                )
            ),
            onDayClick = {},
            onRetry = {},
            onMonthChanged = {},
            onEditRecord = {}
        )
    }
}

private fun sampleRecord(date: LocalDate, milestone: String? = null): DailyRecord {
    return DailyRecord(
        date = date,
        milestoneText = milestone,
        sleepMinutes = 420,
        medications = listOf(1, 2),
        visits = listOf(
            DailyRecordVisit(hospitalId = 10, note = "定期検診"),
            DailyRecordVisit(hospitalId = 12, note = null)
        ),
        note = "体調良好。散歩に行った。",
        link = RecordLink(url = "https://example.com", description = "共有メモ"),
        createdAt = Instant.parse("2025-01-01T09:00:00Z"),
        updatedAt = Instant.parse("2025-01-01T09:00:00Z")
    )
}

@Preview(showBackground = true)
@Composable
private fun CalendarLongValuePreview() {
    val today = LocalDate.of(2025, 1, 15)
    HospimTheme {
        val today = LocalDate.of(2025, 1, 15)
        val records = mapOf(
            LocalDate.of(2025, 1, 14) to sampleRecord2(date = LocalDate.of(2025, 1, 14), milestone = "デイサービス参加"),
            today to sampleRecord2(date = today)
        )
        CalendarContents(
            uiState = CalendarUiState(
                calendarStartMonth = YearMonth.of(2025, 1),
                calendarEndMonth = YearMonth.of(2026, 1),
                currentMonth = YearMonth.of(2025, 1),
                selectedDate = today,
                recordsByDate = records,
                status = CalendarContentStatus.Success,
                medicineNames = mapOf(
                    1 to "睡眠薬A",
                    2 to "整腸剤B",
                    3 to "整腸剤C",
                    4 to "整腸剤D",
                    5 to "整腸剤E"
                ),
                hospitalInfos = mapOf()
            ),
            onDayClick = {},
            onRetry = {},
            onMonthChanged = {},
            onEditRecord = {}
        )
    }
}

private fun sampleRecord2(date: LocalDate, milestone: String? = null): DailyRecord {
    return DailyRecord(
        date = date,
        milestoneText = milestone,
        sleepMinutes = 325,
        medications = listOf(1, 2, 3, 4, 5),
        visits = listOf(),
        note = "体調良好。散歩に行った。",
        link = RecordLink(url = "https://example.com", description = "共有メモ"),
        createdAt = Instant.parse("2025-01-01T09:00:00Z"),
        updatedAt = Instant.parse("2025-01-01T09:00:00Z")
    )
}

@Preview(showBackground = true)
@Composable
private fun CalendarNotSelectPreview() {
    val today = LocalDate.of(2025, 1, 15)
    HospimTheme {
        CalendarContents(
            uiState = CalendarUiState(
                calendarStartMonth = YearMonth.of(2025, 1),
                calendarEndMonth = YearMonth.of(2026, 1),
                currentMonth = YearMonth.of(2025, 1),
                selectedDate = today,
                recordsByDate = mapOf(),
                status = CalendarContentStatus.Success,
                medicineNames = mapOf(),
                hospitalInfos = mapOf()
            ),
            onDayClick = {},
            onRetry = {},
            onMonthChanged = {},
            onEditRecord = {}
        )
    }
}

