package jp.hotdrop.hospim.ui.medicine

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.ui.theme.HospimTheme

@Composable
fun MedicineScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onNavigateUp: (Boolean) -> Unit,
    viewModel: MedicineViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is MedicineEvent.ShowSnackbar ->
                    snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    BackHandler {
        onNavigateUp(uiState.hasUnsavedChanges)
        viewModel.consumeHasUnsavedChanges()
    }

    MedicineScreenContent(
        modifier = modifier,
        contentPadding = contentPadding,
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateUp = {
            onNavigateUp(uiState.hasUnsavedChanges)
            viewModel.consumeHasUnsavedChanges()
        },
        onRetry = viewModel::refreshMedicines,
        onAddClick = viewModel::onAddClick,
        onEditClick = viewModel::onEditClick,
        onNameChange = viewModel::onNameChange,
        onNoteChange = viewModel::onNoteChange,
        onActiveChange = viewModel::onActiveChange,
        onFormDismiss = viewModel::onFormDismiss,
        onSaveClick = {
            if (!uiState.formState.isSaving) {
                viewModel.onSaveClick()
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MedicineScreenContent(
    uiState: MedicineUiState,
    onNavigateUp: () -> Unit,
    onRetry: () -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (Int) -> Unit,
    onNameChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onFormDismiss: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    snackbarHostState: SnackbarHostState
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            MedicineTopAppBar(onNavigateUp = onNavigateUp)
        },
        floatingActionButton = {
            MedicineFab(onClick = onAddClick)
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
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
                    MedicineErrorContent(
                        message = uiState.errorMessage,
                        onRetry = onRetry,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                uiState.medicines.isEmpty() -> {
                    MedicineEmptyContent(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                else -> {
                    MedicineList(
                        medicines = uiState.medicines,
                        onEditClick = onEditClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    if (uiState.isFormDialogVisible) {
        MedicineFormDialog(
            formState = uiState.formState,
            onDismiss = onFormDismiss,
            onNameChange = onNameChange,
            onNoteChange = onNoteChange,
            onActiveChange = onActiveChange,
            onSaveClick = onSaveClick
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MedicineTopAppBar(
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        modifier = modifier,
        title = { Text(text = stringResource(id = R.string.medicine_screen_title)) },
        navigationIcon = {
            IconButton(onClick = onNavigateUp) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(id = R.string.medicine_screen_navigate_up)
                )
            }
        }
    )
}

@Composable
private fun MedicineFab(onClick: () -> Unit) {
    FloatingActionButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = stringResource(id = R.string.medicine_screen_add)
        )
    }
}

@Composable
private fun MedicineList(
    medicines: List<MedicineItemUiState>,
    onEditClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = medicines,
            key = { it.id }
        ) { medicine ->
            MedicineListItem(
                medicine = medicine,
                onEditClick = { onEditClick(medicine.id) }
            )
        }
    }
}

@Composable
private fun MedicineListItem(
    medicine: MedicineItemUiState,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onEditClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = medicine.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                MedicineActiveIndicator(isActive = medicine.isActive)
            }
            medicine.note?.takeIf { it.isNotBlank() }?.let { note ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun MedicineActiveIndicator(isActive: Boolean, modifier: Modifier = Modifier) {
    val label = if (isActive) "アクティブ" else "非アクティブ"
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isActive) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    AssistChip(
        modifier = modifier,
        onClick = {},
        enabled = false,
        label = { Text(text = label) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = containerColor,
            disabledContainerColor = containerColor,
            disabledLabelColor = contentColor
        )
    )
}

@Composable
private fun MedicineErrorContent(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge
        )
        Button(onClick = onRetry) {
            Text(text = stringResource(id = R.string.medicine_screen_retry))
        }
    }
}

@Composable
private fun MedicineEmptyContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(id = R.string.medicine_screen_empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = stringResource(id = R.string.medicine_screen_empty_supporting),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun MedicineFormDialog(
    formState: MedicineFormState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onSaveClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (formState.isEditMode) {
                    stringResource(id = R.string.medicine_screen_edit_title)
                } else {
                    stringResource(id = R.string.medicine_screen_add_title)
                }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MedicineNameField(
                    value = formState.name,
                    onValueChange = onNameChange,
                    isError = formState.nameError != null,
                    supportingText = formState.nameError
                )
                MedicineNoteField(
                    value = formState.note,
                    onValueChange = onNoteChange
                )
                MedicineActiveSwitch(
                    checked = formState.isActive,
                    onCheckedChange = onActiveChange
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSaveClick,
                enabled = !formState.isSaving
            ) {
                Text(text = stringResource(id = R.string.medicine_screen_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.medicine_screen_cancel))
            }
        }
    )
}

@Composable
private fun MedicineNameField(
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
    supportingText: String?
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(id = R.string.medicine_screen_name_label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            isError = isError,
            supportingText = supportingText?.let { text ->
                { Text(text = text, style = MaterialTheme.typography.bodySmall) }
            }
        )
    }
}

@Composable
private fun MedicineNoteField(
    value: String,
    onValueChange: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(id = R.string.medicine_screen_note_label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            minLines = 3
        )
    }
}

@Composable
private fun MedicineActiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(id = R.string.medicine_screen_active_label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MedicineScreenPreview() {
    HospimTheme {
        MedicineScreenContent(
            uiState = MedicineUiState(
                medicines = listOf(
                    MedicineItemUiState(1, "睡眠薬A", "就寝前に服用", true),
                    MedicineItemUiState(2, "ビタミンC", null, false)
                )
            ),
            onNavigateUp = {},
            onRetry = {},
            onAddClick = {},
            onEditClick = {},
            onNameChange = {},
            onNoteChange = {},
            onActiveChange = {},
            onFormDismiss = {},
            onSaveClick = {},
            snackbarHostState = SnackbarHostState()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MedicineEmptyPreview() {
    HospimTheme {
        MedicineScreenContent(
            uiState = MedicineUiState(),
            onNavigateUp = {},
            onRetry = {},
            onAddClick = {},
            onEditClick = {},
            onNameChange = {},
            onNoteChange = {},
            onActiveChange = {},
            onFormDismiss = {},
            onSaveClick = {},
            snackbarHostState = SnackbarHostState()
        )
    }
}
