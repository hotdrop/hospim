package jp.hotdrop.hospim.ui.graph

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.continuous
import com.patrykandpatrick.vico.compose.cartesian.layer.point
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.ui.theme.HospimTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GraphScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: GraphViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        GraphContent(
            uiState = uiState,
            onRangeSelected = viewModel::onRangeSelected,
            onChartTabSelected = viewModel::onChartTabSelected,
            onRetry = viewModel::retry
        )
    }
}

@Composable
private fun GraphContent(
    uiState: GraphUiState,
    onRangeSelected: (GraphRange) -> Unit,
    onChartTabSelected: (GraphDisplayTab) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val chartData = uiState.chartData
    val distributionData = uiState.distributionData

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(
            text = stringResource(
                id = R.string.graph_header_format,
                stringResource(uiState.selectedRange.labelResId)
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        GraphRangeSelector(
            selectedRange = uiState.selectedRange,
            onRangeSelected = onRangeSelected,
            modifier = Modifier.fillMaxWidth()
        )

        when {
            uiState.isLoading -> GraphLoading(modifier = Modifier.fillMaxWidth())
            uiState.errorMessage != null -> GraphError(
                message = uiState.errorMessage,
                onRetry = onRetry,
                modifier = Modifier.fillMaxWidth()
            )
            uiState.isEmpty -> GraphEmpty(modifier = Modifier.fillMaxWidth())
            else -> GraphChartSection(
                chartData = chartData,
                distributionData = distributionData,
                selectedTab = uiState.selectedTab,
                onTabSelected = onChartTabSelected,
                range = uiState.selectedRange,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GraphRangeSelector(
    selectedRange: GraphRange,
    onRangeSelected: (GraphRange) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        GraphRange.entries.forEachIndexed { index, option ->
            val isSelected = option == selectedRange
            SegmentedButton(
                selected = isSelected,
                onClick = { onRangeSelected(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = GraphRange.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(text = stringResource(id = option.labelResId))
            }
        }
    }
}

@Composable
private fun GraphChartSection(
    chartData: GraphChartUiState?,
    distributionData: SleepDistributionUiState?,
    selectedTab: GraphDisplayTab,
    onTabSelected: (GraphDisplayTab) -> Unit,
    range: GraphRange,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GraphTabSelector(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            modifier = Modifier.fillMaxWidth()
        )

        when (selectedTab) {
            GraphDisplayTab.DailyTrend -> {
                if (chartData != null) {
                    DailySleepSection(
                        chartData = chartData,
                        range = range,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    GraphUnavailableMessage(
                        text = stringResource(R.string.graph_daily_chart_unavailable),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            GraphDisplayTab.TimeSlotDistribution -> {
                if (distributionData != null && distributionData.hasData) {
                    SleepDistributionSection(
                        data = distributionData,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    GraphUnavailableMessage(
                        text = stringResource(R.string.graph_distribution_chart_unavailable),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun GraphTabSelector(
    selectedTab: GraphDisplayTab,
    onTabSelected: (GraphDisplayTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = GraphDisplayTab.entries.toTypedArray()
    TabRow(selectedTabIndex = tabs.indexOf(selectedTab), modifier = modifier) {
        tabs.forEach { tab ->
            Tab(
                selected = tab == selectedTab,
                onClick = { onTabSelected(tab) },
                text = { Text(text = stringResource(id = tab.labelResId)) }
            )
        }
    }
}

@Composable
private fun DailySleepSection(
    chartData: GraphChartUiState,
    range: GraphRange,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        chartData.averageSleepHours?.let { average ->
            Text(
                text = stringResource(
                    id = R.string.graph_average_sleep_summary,
                    formatHours(average)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                SleepChart(
                    chartData = chartData,
                    range = range,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CHART_HEIGHT)
                )

                GraphLegend(chartData = chartData)
            }
        }
    }
}

@Composable
private fun SleepDistributionSection(
    data: SleepDistributionUiState,
    modifier: Modifier = Modifier
) {
    val totalHours = data.totalMinutes.toFloat() / MINUTES_PER_HOUR
    val averageHoursPerDay = if (data.dayCount > 0) {
        data.totalMinutes.toFloat() / data.dayCount / MINUTES_PER_HOUR
    } else {
        0f
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(
                id = R.string.graph_distribution_total_summary,
                data.dayCount,
                formatHours(totalHours)
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = stringResource(
                id = R.string.graph_distribution_average_summary,
                formatHours(averageHoursPerDay)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                SleepDistributionChart(
                    data = data,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DISTRIBUTION_CHART_HEIGHT)
                )

                SleepDistributionLegend()
            }
        }
    }
}

@Composable
private fun SleepDistributionLegend(modifier: Modifier = Modifier) {
    LegendItem(
        indicator = {
            Box(
                modifier = Modifier
                    .size(width = 26.dp, height = 12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        },
        label = stringResource(R.string.graph_distribution_bar_label),
        modifier = modifier
    )
}

@Composable
private fun GraphUnavailableMessage(
    text: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SleepDistributionChart(
    data: SleepDistributionUiState,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val modelProducer = remember { CartesianChartModelProducer() }

    val maxHours = maxOf(
        data.maxSlotMinutes.toFloat() / MINUTES_PER_HOUR,
        DISTRIBUTION_MIN_CHART_MAX_HOURS
    )

    val columnComponent = rememberLineComponent(
        fill = fill(barColor),
        thickness = DISTRIBUTION_COLUMN_WIDTH
    )
    val columnLayer = rememberColumnCartesianLayer(
        columnProvider = ColumnCartesianLayer.ColumnProvider.series(columnComponent),
        rangeProvider = CartesianLayerRangeProvider.fixed(
            minY = 0.0,
            maxY = maxHours.toDouble()
        )
    )

    val verticalAxisFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            formatAxisHours(value)
        }
    }

    val bottomAxisFormatter = remember(data.slots) {
        CartesianValueFormatter { _, value, _ ->
            val index = value.toInt().coerceIn(data.slots.indices)
            val hour = data.slots[index].hour
            if (hour % DISTRIBUTION_BOTTOM_AXIS_LABEL_STEP == 0) {
                formatHourLabel(hour)
            } else {
                ""
            }
        }
    }

    val chart = rememberCartesianChart(
        columnLayer,
        startAxis = VerticalAxis.rememberStart(
            valueFormatter = verticalAxisFormatter,
            itemPlacer = VerticalAxis.ItemPlacer.step(step = { DISTRIBUTION_VERTICAL_AXIS_STEP.toDouble() })
        ),
        bottomAxis = HorizontalAxis.rememberBottom(
            valueFormatter = bottomAxisFormatter,
            itemPlacer = HorizontalAxis.ItemPlacer.aligned(
                spacing = { DISTRIBUTION_AXIS_SPACING }
            )
        )
    )

    LaunchedEffect(data) {
        withContext(Dispatchers.Default) {
            modelProducer.runTransaction {
                val hours = data.slots.map { it.hour }
                val values = data.slots.map { slot -> slot.totalMinutes.toFloat() / MINUTES_PER_HOUR }
                columnSeries {
                    series(hours, values)
                }
            }
        }
    }

    CartesianChartHost(
        chart = chart,
        modelProducer = modelProducer,
        scrollState = rememberVicoScrollState(),
        modifier = modifier
    )
}

@Composable
private fun SleepChart(
    chartData: GraphChartUiState,
    range: GraphRange,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val averageColor = MaterialTheme.colorScheme.secondary
    val sleepMarkerColor = SleepMarkerColor
    val otherMarkerColor = OtherMarkerColor

    val modelProducer = remember { CartesianChartModelProducer() }

    val columnComponent = rememberLineComponent(
        fill = fill(barColor),
        thickness = COLUMN_WIDTH
    )
    val columnLayer = rememberColumnCartesianLayer(
        columnProvider = ColumnCartesianLayer.ColumnProvider.series(columnComponent),
        rangeProvider = CartesianLayerRangeProvider.fixed(
            minY = 0.0,
            maxY = chartData.maxSleepHours.toDouble()
        )
    )

    val averageLine = rememberLineCartesianLayer(
        lineProvider = LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.rememberLine(
                fill = LineCartesianLayer.LineFill.single(fill(averageColor)),
                stroke = LineCartesianLayer.LineStroke.continuous(thickness = 3.dp),
                pointProvider = null
            )
        ),
        rangeProvider = CartesianLayerRangeProvider.fixed(
            minY = 0.0,
            maxY = chartData.maxSleepHours.toDouble()
        )
    )

    val sleepPoint = rememberShapeComponent(fill = fill(sleepMarkerColor))
    val otherPoint = rememberShapeComponent(fill = fill(otherMarkerColor))
    val markerLines = rememberLineCartesianLayer(
        lineProvider = LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.rememberLine(
                fill = LineCartesianLayer.LineFill.single(fill(Color.Transparent)),
                stroke = LineCartesianLayer.LineStroke.continuous(thickness = 0.dp),
                pointProvider = LineCartesianLayer.PointProvider.single(
                    LineCartesianLayer.point(component = sleepPoint, size = 12.dp)
                )
            ),
            LineCartesianLayer.rememberLine(
                fill = LineCartesianLayer.LineFill.single(fill(Color.Transparent)),
                stroke = LineCartesianLayer.LineStroke.continuous(thickness = 0.dp),
                pointProvider = LineCartesianLayer.PointProvider.single(
                    LineCartesianLayer.point(component = otherPoint, size = 12.dp)
                )
            )
        ),
        rangeProvider = CartesianLayerRangeProvider.fixed(
            minY = 0.0,
            maxY = chartData.maxSleepHours.toDouble()
        )
    )

    val verticalAxisFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            formatAxisHours(value)
        }
    }

    val bottomAxisFormatter = remember(chartData.dates) {
        CartesianValueFormatter { _, value, _ ->
            val index = value.toInt().coerceIn(chartData.dates.indices)
            axisDateFormatter.format(chartData.dates[index])
        }
    }

    val chart = rememberCartesianChart(
        columnLayer,
        averageLine,
        markerLines,
        startAxis = VerticalAxis.rememberStart(
            valueFormatter = verticalAxisFormatter,
            itemPlacer = VerticalAxis.ItemPlacer.step(step = { VERTICAL_AXIS_STEP.toDouble() })
        ),
        bottomAxis = HorizontalAxis.rememberBottom(
            valueFormatter = bottomAxisFormatter,
            itemPlacer = HorizontalAxis.ItemPlacer.aligned(
                spacing = { range.axisLabelSpacing }
            )
        )
    )

    LaunchedEffect(chartData) {
        withContext(Dispatchers.Default) {
            modelProducer.runTransaction {
                val sleepEntries = chartData.sleepHours.mapIndexedNotNull { index, value ->
                    value?.let { index to it }
                }
                if (sleepEntries.isNotEmpty()) {
                    columnSeries {
                        series(
                            sleepEntries.map { it.first },
                            sleepEntries.map { it.second }
                        )
                    }
                }

                val movingAverageEntries = chartData.movingAverageHours.mapIndexedNotNull { index, value ->
                    value?.let { index to it }
                }
                if (movingAverageEntries.isNotEmpty()) {
                    lineSeries {
                        series(
                            movingAverageEntries.map { it.first },
                            movingAverageEntries.map { it.second }
                        )
                    }
                }

                val sleepMedicationEntries = chartData.medicationMarkers.mapIndexedNotNull { index, marker ->
                    if (marker.hasSleepMedicine) index to SLEEP_MARKER_LEVEL else null
                }
                val otherMedicationEntries = chartData.medicationMarkers.mapIndexedNotNull { index, marker ->
                    if (marker.hasOtherMedicine) index to OTHER_MARKER_LEVEL else null
                }
                if (sleepMedicationEntries.isNotEmpty() || otherMedicationEntries.isNotEmpty()) {
                    lineSeries {
                        if (sleepMedicationEntries.isNotEmpty()) {
                            series(
                                sleepMedicationEntries.map { it.first },
                                sleepMedicationEntries.map { it.second }
                            )
                        }
                        if (otherMedicationEntries.isNotEmpty()) {
                            series(
                                otherMedicationEntries.map { it.first },
                                otherMedicationEntries.map { it.second }
                            )
                        }
                    }
                }
            }
        }
    }

    CartesianChartHost(
        chart = chart,
        modelProducer = modelProducer,
        scrollState = rememberVicoScrollState(),
        modifier = modifier
    )
}

@Composable
private fun GraphLegend(
    chartData: GraphChartUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.graph_legend_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (chartData.hasSleepData) {
                LegendItem(
                    indicator = {
                        Box(
                            modifier = Modifier
                                .size(width = 26.dp, height = 12.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    },
                    label = stringResource(R.string.graph_sleep_hours_label)
                )
            }

            if (chartData.movingAverageHours.any { it != null }) {
                LegendItem(
                    indicator = {
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    },
                    label = stringResource(
                        R.string.graph_moving_average_label,
                        chartData.averageWindowDays
                    )
                )
            }

            if (chartData.medicationMarkers.any { it.hasSleepMedicine }) {
                LegendItem(
                    indicator = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(SleepMarkerColor)
                        )
                    },
                    label = stringResource(R.string.graph_sleep_medication_label)
                )
            }

            if (chartData.medicationMarkers.any { it.hasOtherMedicine }) {
                LegendItem(
                    indicator = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(OtherMarkerColor)
                        )
                    },
                    label = stringResource(R.string.graph_other_medication_label)
                )
            }
        }
    }
}

@Composable
private fun LegendItem(
    indicator: @Composable () -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        indicator()
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun GraphLoading(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.graph_loading_label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GraphError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.graph_error_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.error
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(onClick = onRetry) {
            Text(text = stringResource(R.string.graph_retry))
        }
    }
}

@Composable
private fun GraphEmpty(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.graph_empty_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.graph_empty_supporting),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatHours(value: Float): String {
    return String.format(Locale.getDefault(), HOURS_FORMAT_PATTERN, value)
}

private fun formatAxisHours(value: Double): String {
    val numeric = String.format(Locale.getDefault(), HOURS_FORMAT_PATTERN, value)
    return "${numeric}h"
}

private fun formatHourLabel(hour: Int): String {
    return String.format(Locale.getDefault(), "%02d:00", (hour % 24 + 24) % 24)
}
private val axisDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")

@Preview(showBackground = true)
@Composable
private fun GraphScreenPreview() {
    HospimTheme {
        GraphContent(
            uiState = previewUiState(),
            onRangeSelected = {},
            onChartTabSelected = {},
            onRetry = {}
        )
    }
}

private fun previewUiState(): GraphUiState {
    val today = LocalDate.now()
    val dates = (0 until 30).map { offset -> today.minusDays((29 - offset).toLong()) }
    val sleepHours = dates.mapIndexed { index, _ ->
        when {
            index % 7 == 0 -> null
            index % 5 == 0 -> 7.5f
            else -> 6f + (index % 3) * 0.5f
        }
    }
    val movingAverage = sleepHours.mapIndexed { index, value ->
        if (value == null) {
            null
        } else {
            val start = (index - 6).coerceAtLeast(0)
            val samples = sleepHours.subList(start, index + 1).mapNotNull { it }
            samples.average().toFloat()
        }
    }
    val markers = dates.mapIndexed { index, _ ->
        MedicationMarkerUiState(
            hasSleepMedicine = index % 6 == 0,
            hasOtherMedicine = index % 4 == 0 && index % 6 != 0
        )
    }
    val averageSleep = sleepHours.filterNotNull().average().toFloat()
    val maxSleep = maxOf(
        sleepHours.filterNotNull().maxOrNull() ?: 0f,
        movingAverage.filterNotNull().maxOrNull() ?: 0f,
        MIN_CHART_MAX_FOR_PREVIEW
    ) + CHART_TOP_PADDING_HOURS

    val chartData = GraphChartUiState(
        dates = dates,
        sleepHours = sleepHours,
        movingAverageHours = movingAverage,
        medicationMarkers = markers,
        hasSleepData = sleepHours.any { it != null },
        hasMedicationData = markers.any { it.hasSleepMedicine || it.hasOtherMedicine },
        maxSleepHours = maxSleep,
        averageSleepHours = averageSleep,
        averageWindowDays = 7
    )

    val distributionDayCount = 14
    val distributionSlots = (0 until 24).map { hour ->
        val minutes = when {
            hour in 6..8 -> 40
            hour in 22..23 || hour in 0..2 -> 55
            hour == 3 -> 10
            else -> 5
        }
        SleepDistributionSlotUiState(
            hour = hour,
            totalMinutes = minutes * distributionDayCount,
            averageMinutesPerDay = minutes.toFloat()
        )
    }
    val distribution = SleepDistributionUiState(
        slots = distributionSlots,
        maxSlotMinutes = distributionSlots.maxOf { it.totalMinutes },
        totalMinutes = distributionSlots.sumOf { it.totalMinutes },
        dayCount = distributionDayCount,
        slotDurationMinutes = 60
    )

    return GraphUiState(
        selectedRange = GraphRange.OneMonth,
        selectedTab = GraphDisplayTab.DailyTrend,
        isLoading = false,
        errorMessage = null,
        chartData = chartData,
        distributionData = distribution,
        isEmpty = false
    )
}

private const val HOURS_FORMAT_PATTERN = "%.1f"
private const val CHART_TOP_PADDING_HOURS = 1f
private const val MIN_CHART_MAX_FOR_PREVIEW = 6f
private val CHART_HEIGHT: Dp = 320.dp
private val COLUMN_WIDTH: Dp = 20.dp
private const val VERTICAL_AXIS_STEP = 2f
private const val SLEEP_MARKER_LEVEL = 0.8f
private const val OTHER_MARKER_LEVEL = 1.4f
private val SleepMarkerColor = Color(0xFF2E7D32)
private val OtherMarkerColor = Color(0xFFF57C00)
private const val MINUTES_PER_HOUR = 60f
private const val DISTRIBUTION_VERTICAL_AXIS_STEP = 0.5f
private const val DISTRIBUTION_MIN_CHART_MAX_HOURS = 1f
private const val DISTRIBUTION_AXIS_SPACING = 1
private const val DISTRIBUTION_BOTTOM_AXIS_LABEL_STEP = 3
private val DISTRIBUTION_CHART_HEIGHT: Dp = 280.dp
private val DISTRIBUTION_COLUMN_WIDTH: Dp = 20.dp
