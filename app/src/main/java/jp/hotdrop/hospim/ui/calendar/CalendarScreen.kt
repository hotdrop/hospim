package jp.hotdrop.hospim.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.SleepSession
import jp.hotdrop.hospim.model.SleepTime
import jp.hotdrop.hospim.ui.theme.AppBlue
import jp.hotdrop.hospim.ui.theme.AppGreen
import jp.hotdrop.hospim.ui.theme.AppPink
import jp.hotdrop.hospim.ui.theme.CalendarSelectColor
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

    val initialVisibleMonth = remember(uiState.calendarStartMonth, uiState.calendarEndMonth) {
        uiState.currentMonth
    }

    val calendarState = rememberCalendarState(
        startMonth = uiState.calendarStartMonth,
        endMonth = uiState.calendarEndMonth,
        firstVisibleMonth = initialVisibleMonth,
        firstDayOfWeek = firstDayOfWeek
    )

    var pendingScrollMonth by remember { mutableStateOf<YearMonth?>(null) }

    LaunchedEffect(calendarState) {
        snapshotFlow { calendarState.firstVisibleMonth.yearMonth }
            .distinctUntilChanged()
            .collect(onMonthChanged)
    }

    LaunchedEffect(uiState.currentMonth) {
        val visibleMonth = calendarState.firstVisibleMonth.yearMonth
        if (pendingScrollMonth == null && visibleMonth != uiState.currentMonth) {
            pendingScrollMonth = uiState.currentMonth
        }
    }

    LaunchedEffect(pendingScrollMonth) {
        val target = pendingScrollMonth ?: return@LaunchedEffect
        calendarState.animateScrollToMonth(target)
        pendingScrollMonth = null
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
                onClickPrevious = {
                    if (uiState.currentMonth > uiState.calendarStartMonth) {
                        val target = uiState.currentMonth.minusMonths(1)
                        pendingScrollMonth = target
                        onMonthChanged(target)
                    }
                },
                onClickNext = {
                    if (uiState.currentMonth < uiState.calendarEndMonth) {
                        val target = uiState.currentMonth.plusMonths(1)
                        pendingScrollMonth = target
                        onMonthChanged(target)
                    }
                }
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
                                onClick = { date ->
                                    val monthOfDate = YearMonth.from(date)
                                    if (monthOfDate != uiState.currentMonth) {
                                        pendingScrollMonth = monthOfDate
                                    }
                                    onDayClick(date)
                                }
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
    val indicatorState = remember(record) {
        CalendarIndicatorState(
            showHospitalIcon = record?.haveHospitalMemo() ?: false,
            showCheckIcon = record != null,
            showBathIcon = record?.takeABath == true
        )
    }
    val shouldShowIndicators = remember(indicatorState) {
        indicatorState.showHospitalIcon || indicatorState.showCheckIcon || indicatorState.showBathIcon
    }
    val dayTextColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        day.position != DayPosition.MonthDate -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.onSurface
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .semantics { this.selected = isSelected }
            .let { base ->
                if (day.position == DayPosition.MonthDate) {
                    base.clickableWithRole { onClick(day.date) }
                } else {
                    base
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            val minDimension = if (maxWidth < maxHeight) maxWidth else maxHeight
            val circleDiameter = (minDimension * 0.99f).coerceAtLeast(0.dp)
            Box(
                modifier = Modifier
                    .size(circleDiameter)
                    .background(CalendarSelectColor, CircleShape)
            )
        }

        Text(
            text = day.date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyLarge,
            color = dayTextColor
        )

        if (shouldShowIndicators && day.position == DayPosition.MonthDate) {
            CalendarIndicators(
                state = indicatorState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CalendarIndicators(
    state: CalendarIndicatorState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (state.showHospitalIcon) {
                CalendarIndicatorIcon(
                    painter = painterResource(id = R.drawable.ic_hospital),
                    contentDescription = stringResource(id = R.string.calendar_indicator_hospital_memo),
                    tint = AppPink
                )
            }
        }

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (state.showCheckIcon) {
                CalendarIndicatorIcon(
                    painter = painterResource(id = R.drawable.ic_check),
                    contentDescription = stringResource(id = R.string.calendar_indicator_has_record),
                    tint = AppGreen
                )
            }
        }

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (state.showBathIcon) {
                CalendarIndicatorIcon(
                    painter = painterResource(id = R.drawable.ic_bath),
                    contentDescription = stringResource(id = R.string.calendar_indicator_bath),
                    tint = AppBlue
                )
            }
        }
    }
}

@Composable
private fun CalendarIndicatorIcon(
    painter: Painter,
    contentDescription: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        painter = painter,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(16.dp)
    )
}

private data class CalendarIndicatorState(
    val showHospitalIcon: Boolean,
    val showCheckIcon: Boolean,
    val showBathIcon: Boolean
)

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun DailyRecordSection(
    selectedDate: LocalDate,
    record: DailyRecord?,
    status: CalendarContentStatus,
    onRetry: () -> Unit,
    medicineNames: Map<Int, String>,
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
                        medicineNames = medicineNames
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
    medicineNames: Map<Int, String>
) {
    if (record == null) {
        Text(text = stringResource(R.string.calendar_not_register_record))
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DetailRow(
            value = formatSleep(record.sleepSessions),
            icon = painterResource(R.drawable.ic_sleep)
        )
        DetailRow(
            value = formatMedicationNames(record.medications, medicineNames),
            icon = painterResource(R.drawable.ic_medicine)
        )
        if (record.haveHospitalMemo()) {
            DetailRow(
                value = record.hospitalMemo,
                icon = painterResource(R.drawable.ic_hospital)
            )
        }
        if (record.takeABath) {
            DetailRow(
                value = stringResource(R.string.daily_record_take_a_bath_label),
                icon = painterResource(R.drawable.ic_bath)
            )
        }
        if (record.haveNote()) {
            DetailRow(
                value = record.note,
                icon = painterResource(R.drawable.ic_note)
            )
        }
    }
}

@Composable
private fun DetailRow(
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
            text = value ?: "ー",
        )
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
        medicineNames[id] ?: "ー"
    }
}

private fun formatSleep(sessions: List<SleepSession>): String {
    if (sessions.isEmpty()) return "記録なし"
    val totalMinutes = sessions.sumOf { it.durationMinutes }
    val hours = totalMinutes / 60
    val remainder = totalMinutes % 60
    return if (remainder == 0) {
        "${hours}時間"
    } else {
        "${hours}時間${remainder}分"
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
            LocalDate.of(2025, 1, 14) to sampleRecord(date = LocalDate.of(2025, 1, 14)),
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
                medicineNames = mapOf(1 to "睡眠薬A", 2 to "整腸剤B")
            ),
            onDayClick = {},
            onRetry = {},
            onMonthChanged = {},
            onEditRecord = {}
        )
    }
}

private fun sampleRecord(date: LocalDate): DailyRecord =
    DailyRecord(
        date = date,
        sleepSessions = listOf(
            SleepSession(
                start = SleepTime(23, 0),
                end = SleepTime(1, 30)
            ),
            SleepSession(
                start = SleepTime(14, 0),
                end = SleepTime(15, 0)
            )
        ),
        medications = listOf(1, 2),
        takeABath = false,
        hospitalMemo = null,
        note = "体調良好。散歩に行った。",
        createdAt = Instant.parse("2025-01-01T09:00:00Z"),
        updatedAt = Instant.parse("2025-01-01T09:00:00Z")
    )

@Preview(showBackground = true)
@Composable
private fun CalendarLongValuePreview() {
    HospimTheme {
        val today = LocalDate.of(2025, 1, 15)
        val records = mapOf(
            LocalDate.of(2025, 1, 14) to sampleRecord2(date = LocalDate.of(2025, 1, 14)),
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
                )
            ),
            onDayClick = {},
            onRetry = {},
            onMonthChanged = {},
            onEditRecord = {}
        )
    }
}

private fun sampleRecord2(date: LocalDate): DailyRecord {
    return DailyRecord(
        date = date,
        sleepSessions = listOf(
            SleepSession(
                start = SleepTime(2, 30),
                end = SleepTime(5, 55)
            )
        ),
        medications = listOf(1, 2, 3, 4, 5),
        takeABath = true,
        hospitalMemo = "サンプル病院",
        note = "体調良好。散歩に行って色々みて回った。商店街にも言って昔の馴染みと話した。",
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
                medicineNames = mapOf()
            ),
            onDayClick = {},
            onRetry = {},
            onMonthChanged = {},
            onEditRecord = {}
        )
    }
}
