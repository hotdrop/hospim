package jp.hotdrop.hospim.ui.dailyrecord

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bathtub
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.HotTub
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Devices
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.ui.theme.HospimTheme

@Composable
fun DailyRecordScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onNavigateUp: () -> Unit,
    onSaved: (LocalDate) -> Unit,
    viewModel: DailyRecordViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is DailyRecordEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is DailyRecordEvent.SaveSuccess -> onSaved(event.date)
            }
        }
    }

    BackHandler { onNavigateUp() }

    DailyRecordScreenContent(
        modifier = modifier,
        contentPadding = contentPadding,
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateUp = onNavigateUp,
        onRetry = viewModel::retry,
        onSleepHourChange = viewModel::onSleepHourChange,
        onSleepMinuteChange = viewModel::onSleepMinuteChange,
        onNoteChange = viewModel::onNoteChange,
        onMedicationClick = viewModel::onMedicationClick,
        onToggleInactiveMedicines = viewModel::onToggleInactiveMedicines,
        onChangeHospitalMemo = viewModel::onChangeHospitalMemo,
        onTakeABathChange = viewModel::onTakeABathChange,
        onSaveClick = viewModel::onSaveClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyRecordScreenContent(
    uiState: DailyRecordUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateUp: () -> Unit,
    onRetry: () -> Unit,
    onSleepHourChange: (String) -> Unit,
    onSleepMinuteChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onMedicationClick: (Int) -> Unit,
    onToggleInactiveMedicines: () -> Unit,
    onChangeHospitalMemo: (String) -> Unit,
    onTakeABathChange: (Boolean) -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    val title = remember(uiState.date) { formatFullDate(uiState.date) }
    Scaffold(
        modifier = modifier,
        topBar = {
            DailyRecordTopAppBar(
                title = title,
                onNavigateUp = onNavigateUp
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            SaveButtonBar(
                isSaving = uiState.isSaving,
                onSaveClick = onSaveClick
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(contentPadding)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                uiState.errorMessage != null -> {
                    DailyRecordErrorContent(
                        message = uiState.errorMessage,
                        onRetry = onRetry,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                else -> {
                    DailyRecordForm(
                        uiState = uiState,
                        onSleepHourChange = onSleepHourChange,
                        onSleepMinuteChange = onSleepMinuteChange,
                        onNoteChange = onNoteChange,
                        onMedicationClick = onMedicationClick,
                        onToggleInactiveMedicines = onToggleInactiveMedicines,
                        onChangeHospitalMemo = onChangeHospitalMemo,
                        onTakeABathChange = onTakeABathChange,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyRecordTopAppBar(
    title: String,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(onClick = onNavigateUp) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(id = R.string.daily_record_navigate_up)
                )
            }
        }
    )
}

@Composable
private fun SaveButtonBar(
    isSaving: Boolean,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = onSaveClick,
            enabled = !isSaving
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(18.dp)
                        .padding(end = 8.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Text(text = stringResource(id = R.string.daily_record_save_button))
        }
    }
}

@Composable
private fun DailyRecordErrorContent(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Button(onClick = onRetry) {
            Text(text = stringResource(id = R.string.daily_record_retry))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyRecordForm(
    uiState: DailyRecordUiState,
    onSleepHourChange: (String) -> Unit,
    onSleepMinuteChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onMedicationClick: (Int) -> Unit,
    onToggleInactiveMedicines: () -> Unit,
    onChangeHospitalMemo: (String) -> Unit,
    onTakeABathChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            SleepDurationSection(
                hourInput = uiState.sleepHourInput,
                minuteInput = uiState.sleepMinuteInput,
                onHourChange = onSleepHourChange,
                onMinuteChange = onSleepMinuteChange
            )
        }

        item {
            MedicationSection(
                medicines = uiState.medicines,
                selectedMedicationIds = uiState.selectedMedicationIds,
                showInactive = uiState.showInactiveMedicines,
                onMedicationClick = onMedicationClick,
                onToggleInactiveMedicines = onToggleInactiveMedicines
            )
        }

        item {
            HospitalMemoSection(
                hospitalMemo = uiState.hospitalMemo,
                onChangeHospitalMemo = onChangeHospitalMemo
            )
        }

        item {
            TakeABathSection(
                checked = uiState.takeABath,
                onCheckedChange = onTakeABathChange
            )
        }

        item {
            NoteSection(
                note = uiState.note,
                onChangeNote = onNoteChange
            )
        }
    }
}

@Composable
private fun SleepDurationSection(
    hourInput: String,
    minuteInput: String,
    onHourChange: (String) -> Unit,
    onMinuteChange: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        SectionTitle(
            text = stringResource(id = R.string.daily_record_sleep_title),
            icon = painterResource(id = R.drawable.ic_sleep)
        )
        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = hourInput,
                onValueChange = onHourChange,
                modifier = Modifier.width(72.dp),
                label = { Text(text = stringResource(id = R.string.daily_record_sleep_hour_label)) },
                placeholder = { Text(text = stringResource(id = R.string.daily_record_sleep_hour_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                )
            )
            OutlinedTextField(
                value = minuteInput,
                onValueChange = onMinuteChange,
                modifier = Modifier.width(72.dp),
                label = { Text(text = stringResource(id = R.string.daily_record_sleep_minute_label)) },
                placeholder = { Text(text = stringResource(id = R.string.daily_record_sleep_minute_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MedicationSection(
    medicines: List<MedicineChipUiState>,
    selectedMedicationIds: Set<Int>,
    showInactive: Boolean,
    onMedicationClick: (Int) -> Unit,
    onToggleInactiveMedicines: () -> Unit
) {
    val activeMedicines = remember(medicines) { medicines.filter { it.isActive } }
    val inactiveMedicines = remember(medicines) { medicines.filterNot { it.isActive } }

    Column {
        SectionTitle(
            text = stringResource(id = R.string.daily_record_medication_title),
            icon = painterResource(id = R.drawable.ic_medicine)
        )
        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (activeMedicines.isEmpty() && inactiveMedicines.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.daily_record_medication_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeMedicines.forEach { medicine ->
                        MedicationChip(
                            medicine = medicine,
                            selected = selectedMedicationIds.contains(medicine.id),
                            onClick = { onMedicationClick(medicine.id) }
                        )
                    }
                }

                if (inactiveMedicines.isNotEmpty()) {
                    TextButton(onClick = onToggleInactiveMedicines) {
                        val icon = if (showInactive) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore
                        Icon(imageVector = icon, contentDescription = null)
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(text = stringResource(id = R.string.daily_record_medication_toggle_inactive))
                    }

                    AnimatedVisibility(visible = showInactive, enter = fadeIn(), exit = fadeOut()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            inactiveMedicines.forEach { medicine ->
                                MedicationChip(
                                    medicine = medicine,
                                    selected = selectedMedicationIds.contains(medicine.id),
                                    onClick = { onMedicationClick(medicine.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MedicationChip(
    medicine: MedicineChipUiState,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = medicine.label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
private fun NoteSection(
    note: String?,
    onChangeNote: (String) -> Unit
) {
    Column {
        SectionTitle(
            text = stringResource(id = R.string.daily_record_note_title),
            icon = painterResource(id = R.drawable.ic_note)
        )
        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = note ?: "",
            onValueChange = onChangeNote,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(text = stringResource(id = R.string.daily_record_note_label)) },
            minLines = 3,
            maxLines = 3
        )
    }
}

@Composable
private fun HospitalMemoSection(
    hospitalMemo: String?,
    onChangeHospitalMemo: (String) -> Unit,
) {
    Column {
        SectionTitle(
            text = stringResource(id = R.string.daily_record_hospital_title),
            icon = painterResource(id = R.drawable.ic_hospital)
        )
        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = hospitalMemo ?: "",
                onValueChange = onChangeHospitalMemo,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(id = R.string.daily_record_hospital_label)) },
                minLines = 1,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun TakeABathSection(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_bath),
            contentDescription = stringResource(id = R.string.daily_record_take_a_bath_label),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Text(
            text = stringResource(id = R.string.daily_record_take_a_bath_label)
        )
    }
}

@Composable
private fun SectionTitle(
    text: String,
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
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun formatFullDate(date: LocalDate): String {
    val formatter = DateTimeFormatter.ofPattern("yyyy年M月d日 (E)", Locale.JAPANESE)
    return date.format(formatter)
}

@Preview(showBackground = true)
@Composable
private fun DailyRecordScreenPreview() {
    val sampleUiState = DailyRecordUiState(
        date = LocalDate.of(2025, 1, 8),
        sleepHourInput = "6",
        sleepMinuteInput = "30",
        note = "日中は特に問題なく過ごした。夜に少し咳が出たが落ち着いた。",
        medicines = listOf(
            MedicineChipUiState(id = 1, label = "イブプロフェン", isActive = true),
            MedicineChipUiState(id = 2, label = "ビタミンC", isActive = true),
            MedicineChipUiState(id = 3, label = "睡眠導入剤", isActive = false)
        ),
        selectedMedicationIds = setOf(1, 3),
        showInactiveMedicines = true,
        hospitalMemo = "サンプル病院",
        takeABath = true
    )

    HospimTheme {
        DailyRecordScreenContent(
            uiState = sampleUiState,
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateUp = {},
            onRetry = {},
            onSleepHourChange = {},
            onSleepMinuteChange = {},
            onNoteChange = {},
            onMedicationClick = {},
            onToggleInactiveMedicines = {},
            onChangeHospitalMemo = {},
            onTakeABathChange = {},
            onSaveClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyPreview() {
    val sampleUiState = DailyRecordUiState(
        date = LocalDate.of(2025, 1, 8),
    )

    HospimTheme {
        DailyRecordScreenContent(
            uiState = sampleUiState,
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateUp = {},
            onRetry = {},
            onSleepHourChange = {},
            onSleepMinuteChange = {},
            onNoteChange = {},
            onMedicationClick = {},
            onToggleInactiveMedicines = {},
            onChangeHospitalMemo = {},
            onTakeABathChange = {},
            onSaveClick = {}
        )
    }
}
