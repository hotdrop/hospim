package jp.hotdrop.hospim.ui.dailyrecord

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MenuAnchorType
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
import jp.hotdrop.hospim.model.HospitalColor
import jp.hotdrop.hospim.model.toComposeColor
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
        onMilestoneChange = viewModel::onMilestoneChange,
        onNoteChange = viewModel::onNoteChange,
        onLinkUrlChange = viewModel::onLinkUrlChange,
        onLinkDescriptionChange = viewModel::onLinkDescriptionChange,
        onMedicationClick = viewModel::onMedicationClick,
        onToggleInactiveMedicines = viewModel::onToggleInactiveMedicines,
        onAddVisitClick = viewModel::onAddVisitClick,
        onEditVisitClick = viewModel::onEditVisitClick,
        onDeleteVisitClick = viewModel::onDeleteVisitClick,
        onVisitDialogDismiss = viewModel::onVisitDialogDismiss,
        onVisitDialogHospitalSelect = viewModel::onVisitDialogHospitalSelect,
        onVisitDialogNoteChange = viewModel::onVisitDialogNoteChange,
        onVisitDialogConfirm = viewModel::onVisitDialogConfirm,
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
    onMilestoneChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onLinkUrlChange: (String) -> Unit,
    onLinkDescriptionChange: (String) -> Unit,
    onMedicationClick: (Int) -> Unit,
    onToggleInactiveMedicines: () -> Unit,
    onAddVisitClick: () -> Unit,
    onEditVisitClick: (Long) -> Unit,
    onDeleteVisitClick: (Long) -> Unit,
    onVisitDialogDismiss: () -> Unit,
    onVisitDialogHospitalSelect: (Int) -> Unit,
    onVisitDialogNoteChange: (String) -> Unit,
    onVisitDialogConfirm: () -> Unit,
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
                        onMilestoneChange = onMilestoneChange,
                        onNoteChange = onNoteChange,
                        onLinkUrlChange = onLinkUrlChange,
                        onLinkDescriptionChange = onLinkDescriptionChange,
                        onMedicationClick = onMedicationClick,
                        onToggleInactiveMedicines = onToggleInactiveMedicines,
                        onAddVisitClick = onAddVisitClick,
                        onEditVisitClick = onEditVisitClick,
                        onDeleteVisitClick = onDeleteVisitClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (uiState.visitDialogState != null) {
                VisitEditorDialog(
                    dialogState = uiState.visitDialogState,
                    hospitalOptions = uiState.hospitalOptions,
                    onDismiss = onVisitDialogDismiss,
                    onHospitalSelect = onVisitDialogHospitalSelect,
                    onNoteChange = onVisitDialogNoteChange,
                    onConfirm = onVisitDialogConfirm
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyRecordForm(
    uiState: DailyRecordUiState,
    onSleepHourChange: (String) -> Unit,
    onSleepMinuteChange: (String) -> Unit,
    onMilestoneChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onLinkUrlChange: (String) -> Unit,
    onLinkDescriptionChange: (String) -> Unit,
    onMedicationClick: (Int) -> Unit,
    onToggleInactiveMedicines: () -> Unit,
    onAddVisitClick: () -> Unit,
    onEditVisitClick: (Long) -> Unit,
    onDeleteVisitClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            SectionTitle(
                text = stringResource(id = R.string.daily_record_sleep_title),
                icon = painterResource(id = R.drawable.ic_sleep)
            )
            Spacer(modifier = Modifier.height(12.dp))
            SleepDurationSection(
                hourInput = uiState.sleepHourInput,
                minuteInput = uiState.sleepMinuteInput,
                onHourChange = onSleepHourChange,
                onMinuteChange = onSleepMinuteChange
            )
        }

        item {
            SectionTitle(
                text = stringResource(id = R.string.daily_record_medication_title),
                icon = painterResource(id = R.drawable.ic_medicine)
            )
            Spacer(modifier = Modifier.height(12.dp))
            MedicationSection(
                medicines = uiState.medicines,
                selectedMedicationIds = uiState.selectedMedicationIds,
                showInactive = uiState.showInactiveMedicines,
                onMedicationClick = onMedicationClick,
                onToggleInactiveMedicines = onToggleInactiveMedicines
            )
        }

        item {
            SectionHeaderWithAction(
                title = stringResource(id = R.string.daily_record_visit_title),
                actionLabel = stringResource(id = R.string.daily_record_visit_add),
                onActionClick = onAddVisitClick
            )
            Spacer(modifier = Modifier.height(12.dp))
            VisitSection(
                visits = uiState.visitItems,
                onEditVisitClick = onEditVisitClick,
                onDeleteVisitClick = onDeleteVisitClick
            )
        }

        item {
            SectionTitle(
                text = stringResource(id = R.string.daily_record_milestone_title),
                icon = painterResource(id = R.drawable.ic_milestone)
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = uiState.milestoneText,
                onValueChange = onMilestoneChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(id = R.string.daily_record_milestone_label)) },
                minLines = 2,
                maxLines = 2
            )
        }

        item {
            SectionTitle(
                text = stringResource(id = R.string.daily_record_note_title),
                icon = painterResource(R.drawable.ic_note)
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = uiState.note,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(id = R.string.daily_record_note_label)) },
                minLines = 5,
                maxLines = 5
            )
        }

        item {
            SectionTitle(
                text = stringResource(id = R.string.daily_record_link_title),
                icon = painterResource(R.drawable.ic_video)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uiState.linkUrl,
                    onValueChange = onLinkUrlChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(id = R.string.daily_record_link_url_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    )
                )
                OutlinedTextField(
                    value = uiState.linkDescription,
                    onValueChange = onLinkDescriptionChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(id = R.string.daily_record_link_description_label)) },
                    singleLine = true
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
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

@Composable
private fun SectionHeaderWithAction(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionTitle(
            text = title,
            icon = painterResource(R.drawable.ic_hospital)
        )
        TextButton(onClick = onActionClick) {
            Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
            Spacer(modifier = Modifier.size(4.dp))
            Text(text = actionLabel)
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = hourInput,
                    onValueChange = onHourChange,
                    modifier = Modifier.width(96.dp),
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
                    modifier = Modifier.width(96.dp),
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
private fun VisitSection(
    visits: List<VisitItemUiState>,
    onEditVisitClick: (Long) -> Unit,
    onDeleteVisitClick: (Long) -> Unit
) {
    if (visits.isEmpty()) {
        Text(
            text = stringResource(id = R.string.daily_record_visit_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        visits.forEach { visit ->
            VisitItem(
                visit = visit,
                onEditClick = { onEditVisitClick(visit.localId) },
                onDeleteClick = { onDeleteVisitClick(visit.localId) }
            )
        }
    }
}

@Composable
private fun VisitItem(
    visit: VisitItemUiState,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(visit.hospitalColor.toComposeColor())
                    )
                    Text(
                        text = visit.hospitalName.ifBlank { stringResource(id = R.string.daily_record_visit_unknown_hospital) },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row {
                    IconButton(onClick = onEditClick) {
                        Icon(imageVector = Icons.Outlined.Edit, contentDescription = stringResource(id = R.string.daily_record_visit_edit_icon))
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(imageVector = Icons.Outlined.Delete, contentDescription = stringResource(id = R.string.daily_record_visit_delete_icon))
                    }
                }
            }
            Text(
                text = visit.note.ifBlank { stringResource(id = R.string.daily_record_visit_no_note) },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitEditorDialog(
    dialogState: VisitDialogState,
    hospitalOptions: List<HospitalOptionUiState>,
    onDismiss: () -> Unit,
    onHospitalSelect: (Int) -> Unit,
    onNoteChange: (String) -> Unit,
    onConfirm: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedHospital = hospitalOptions.firstOrNull { it.id == dialogState.selectedHospitalId }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (dialogState.isNew) {
                    stringResource(id = R.string.daily_record_visit_add_title)
                } else {
                    stringResource(id = R.string.daily_record_visit_edit_title)
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ExposedDropdownMenuField(
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    selectedHospital = selectedHospital,
                    hospitalOptions = hospitalOptions,
                    onHospitalSelect = {
                        onHospitalSelect(it)
                        expanded = false
                    },
                    errorMessage = dialogState.errorMessage
                )

                OutlinedTextField(
                    value = dialogState.note,
                    onValueChange = onNoteChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(id = R.string.daily_record_visit_note_label)) },
                    minLines = 3,
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(id = R.string.daily_record_dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.daily_record_dialog_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExposedDropdownMenuField(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    selectedHospital: HospitalOptionUiState?,
    hospitalOptions: List<HospitalOptionUiState>,
    onHospitalSelect: (Int) -> Unit,
    errorMessage: String?
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = onExpandedChange
        ) {
            OutlinedTextField(
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryEditable, true)
                    .fillMaxWidth(),
                value = selectedHospital?.name ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text(text = stringResource(id = R.string.daily_record_visit_hospital_label)) },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) }
            ) {
                hospitalOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(text = option.name) },
                        onClick = { onHospitalSelect(option.id) }
                    )
                }
            }
        }
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun formatFullDate(date: LocalDate): String {
    val formatter = DateTimeFormatter.ofPattern("yyyy年M月d日 (E)", Locale.JAPANESE)
    return date.format(formatter)
}

@Preview(showBackground = true, device = Devices.PIXEL_7)
@Composable
private fun DailyRecordScreenPreview() {
    val sampleUiState = DailyRecordUiState(
        date = LocalDate.of(2025, 1, 8),
        sleepHourInput = "6",
        sleepMinuteInput = "30",
        milestoneText = "初めて夜通し眠れた",
        note = "日中は特に問題なく過ごした。夜に少し咳が出たが落ち着いた。",
        linkUrl = "https://example.com",
        linkDescription = "検査結果",
        medicines = listOf(
            MedicineChipUiState(id = 1, label = "イブプロフェン", isActive = true),
            MedicineChipUiState(id = 2, label = "ビタミンC", isActive = true),
            MedicineChipUiState(id = 3, label = "睡眠導入剤", isActive = false)
        ),
        selectedMedicationIds = setOf(1, 3),
        showInactiveMedicines = true,
        visitItems = listOf(
            VisitItemUiState(
                localId = 1,
                hospitalId = 1,
                hospitalName = "さくら内科クリニック",
                hospitalColor = HospitalColor.Green,
                note = "血圧測定と薬の処方"
            ),
            VisitItemUiState(
                localId = 2,
                hospitalId = 2,
                hospitalName = "あおば眼科",
                hospitalColor = HospitalColor.Blue,
                note = "定期検査。特に異常なし"
            )
        ),
        hospitalOptions = listOf(
            HospitalOptionUiState(id = 1, name = "さくら内科クリニック", color = HospitalColor.Green),
            HospitalOptionUiState(id = 2, name = "あおば眼科", color = HospitalColor.Blue)
        )
    )

    HospimTheme {
        DailyRecordScreenContent(
            uiState = sampleUiState,
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateUp = {},
            onRetry = {},
            onSleepHourChange = {},
            onSleepMinuteChange = {},
            onMilestoneChange = {},
            onNoteChange = {},
            onLinkUrlChange = {},
            onLinkDescriptionChange = {},
            onMedicationClick = {},
            onToggleInactiveMedicines = {},
            onAddVisitClick = {},
            onEditVisitClick = {},
            onDeleteVisitClick = {},
            onVisitDialogDismiss = {},
            onVisitDialogHospitalSelect = {},
            onVisitDialogNoteChange = {},
            onVisitDialogConfirm = {},
            onSaveClick = {}
        )
    }
}
