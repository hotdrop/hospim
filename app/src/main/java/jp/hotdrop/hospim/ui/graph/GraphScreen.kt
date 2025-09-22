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
            onRetry = viewModel::retry
        )
    }
}

@Composable
private fun GraphContent(
    uiState: GraphUiState,
    onRangeSelected: (GraphRange) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val chartData = uiState.chartData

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
            uiState.isEmpty || chartData == null -> GraphEmpty(modifier = Modifier.fillMaxWidth())
            else -> GraphChartSection(
                chartData = chartData,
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
private val axisDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")

@Preview(showBackground = true)
@Composable
private fun GraphScreenPreview() {
    HospimTheme {
        GraphContent(
            uiState = previewUiState(),
            onRangeSelected = {},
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

    return GraphUiState(
        selectedRange = GraphRange.OneMonth,
        isLoading = false,
        errorMessage = null,
        chartData = chartData,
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
