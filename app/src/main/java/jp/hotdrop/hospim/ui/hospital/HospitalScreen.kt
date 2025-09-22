package jp.hotdrop.hospim.ui.hospital

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.model.HospitalColor
import jp.hotdrop.hospim.model.toComposeColor
import jp.hotdrop.hospim.ui.theme.HospimTheme
import androidx.compose.foundation.shape.CircleShape

@Composable
fun HospitalScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onNavigateUp: (Boolean) -> Unit,
    viewModel: HospitalViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is HospitalEvent.ShowSnackbar ->
                    snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    BackHandler {
        onNavigateUp(uiState.hasUnsavedChanges)
        viewModel.consumeHasUnsavedChanges()
    }

    HospitalScreenContent(
        modifier = modifier,
        contentPadding = contentPadding,
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateUp = {
            onNavigateUp(uiState.hasUnsavedChanges)
            viewModel.consumeHasUnsavedChanges()
        },
        onRetry = viewModel::refreshHospitals,
        onAddClick = viewModel::onAddClick,
        onEditClick = viewModel::onEditClick,
        onNameChange = viewModel::onNameChange,
        onNoteChange = viewModel::onNoteChange,
        onColorChange = viewModel::onColorChange,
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
private fun HospitalScreenContent(
    uiState: HospitalUiState,
    onNavigateUp: () -> Unit,
    onRetry: () -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (Int) -> Unit,
    onNameChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onColorChange: (HospitalColor) -> Unit,
    onFormDismiss: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    snackbarHostState: SnackbarHostState
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            HospitalTopAppBar(onNavigateUp = onNavigateUp)
        },
        floatingActionButton = {
            HospitalFab(onClick = onAddClick)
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
                    HospitalErrorContent(
                        message = uiState.errorMessage,
                        onRetry = onRetry,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                uiState.hospitals.isEmpty() -> {
                    HospitalEmptyContent(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                else -> {
                    HospitalList(
                        hospitals = uiState.hospitals,
                        onEditClick = onEditClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    if (uiState.isFormDialogVisible) {
        HospitalFormDialog(
            formState = uiState.formState,
            onDismiss = onFormDismiss,
            onNameChange = onNameChange,
            onNoteChange = onNoteChange,
            onColorChange = onColorChange,
            onSaveClick = onSaveClick
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HospitalTopAppBar(
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        modifier = modifier,
        title = { Text(text = stringResource(id = R.string.hospital_screen_title)) },
        navigationIcon = {
            IconButton(onClick = onNavigateUp) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(id = R.string.hospital_screen_navigate_up)
                )
            }
        }
    )
}

@Composable
private fun HospitalFab(onClick: () -> Unit) {
    FloatingActionButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = stringResource(id = R.string.hospital_screen_add)
        )
    }
}

@Composable
private fun HospitalList(
    hospitals: List<HospitalItemUiState>,
    onEditClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = hospitals,
            key = { it.id }
        ) { hospital ->
            HospitalListItem(
                hospital = hospital,
                onEditClick = { onEditClick(hospital.id) }
            )
        }
    }
}

@Composable
private fun HospitalListItem(
    hospital: HospitalItemUiState,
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
            Text(
                text = hospital.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = hospital.color.toComposeColor()
            )
            hospital.note?.takeIf { it.isNotBlank() }?.let { note ->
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
private fun HospitalErrorContent(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge
        )
        Button(onClick = onRetry) {
            Text(text = stringResource(id = R.string.hospital_screen_retry))
        }
    }
}

@Composable
private fun HospitalEmptyContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(id = R.string.hospital_screen_empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = stringResource(id = R.string.hospital_screen_empty_supporting),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun HospitalFormDialog(
    formState: HospitalFormState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onColorChange: (HospitalColor) -> Unit,
    onSaveClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (formState.isEditMode) {
                    stringResource(id = R.string.hospital_screen_edit_title)
                } else {
                    stringResource(id = R.string.hospital_screen_add_title)
                }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HospitalNameField(
                    value = formState.name,
                    onValueChange = onNameChange,
                    isError = formState.nameError != null,
                    supportingText = formState.nameError
                )
                HospitalNoteField(
                    value = formState.note,
                    onValueChange = onNoteChange
                )
                HospitalColorField(
                    selectedColor = formState.color,
                    onColorSelected = onColorChange
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSaveClick,
                enabled = !formState.isSaving
            ) {
                Text(text = stringResource(id = R.string.hospital_screen_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.hospital_screen_cancel))
            }
        }
    )
}

@Composable
private fun HospitalNameField(
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
    supportingText: String?
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(id = R.string.hospital_screen_name_label),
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
private fun HospitalNoteField(
    value: String,
    onValueChange: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(id = R.string.hospital_screen_note_label),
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
private fun HospitalColorField(
    selectedColor: HospitalColor,
    onColorSelected: (HospitalColor) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(id = R.string.hospital_screen_color_label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        HospitalColorSelector(
            selectedColor = selectedColor,
            onColorSelected = onColorSelected
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HospitalColorSelector(
    selectedColor: HospitalColor,
    onColorSelected: (HospitalColor) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HospitalColor.entries.forEach { color ->
            val isSelected = color == selectedColor
            FilterChip(
                selected = isSelected,
                onClick = { onColorSelected(color) },
                label = {
                    Text(text = stringResource(id = color.toLabelRes()))
                },
                leadingIcon = {
                    ColorIndicator(
                        color = color.toComposeColor(),
                        isSelected = isSelected
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }
    }
}

@Composable
private fun ColorIndicator(color: Color, isSelected: Boolean, modifier: Modifier = Modifier) {
    var indicatorModifier = modifier
        .size(20.dp)
        .clip(CircleShape)
        .background(color)

    if (isSelected) {
        indicatorModifier = indicatorModifier.border(
            width = 2.dp,
            color = MaterialTheme.colorScheme.primary,
            shape = CircleShape
        )
    }

    Box(modifier = indicatorModifier)
}

@Preview(showBackground = true)
@Composable
private fun HospitalScreenPreview() {
    HospimTheme {
        HospitalScreenContent(
            uiState = HospitalUiState(
                hospitals = listOf(
                    HospitalItemUiState(1, "中央病院", "内科へ定期受診", HospitalColor.Blue),
                    HospitalItemUiState(2, "地域クリニック", null, HospitalColor.Green),
                    HospitalItemUiState(3, "東クリニック", "東のクリニックです", HospitalColor.Red),
                    HospitalItemUiState(4, "サンプル歯科", "歯医者さんです", HospitalColor.Yellow),
                    HospitalItemUiState(5, "西クリニック", null, HospitalColor.Purple)
                )
            ),
            onNavigateUp = {},
            onRetry = {},
            onAddClick = {},
            onEditClick = {},
            onNameChange = {},
            onNoteChange = {},
            onColorChange = {},
            onFormDismiss = {},
            onSaveClick = {},
            snackbarHostState = SnackbarHostState()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HospitalEmptyPreview() {
    HospimTheme {
        HospitalScreenContent(
            uiState = HospitalUiState(),
            onNavigateUp = {},
            onRetry = {},
            onAddClick = {},
            onEditClick = {},
            onNameChange = {},
            onNoteChange = {},
            onColorChange = {},
            onFormDismiss = {},
            onSaveClick = {},
            snackbarHostState = SnackbarHostState()
        )
    }
}

private fun HospitalColor.toLabelRes(): Int = when (this) {
    HospitalColor.Blue -> R.string.hospital_color_blue
    HospitalColor.Green -> R.string.hospital_color_green
    HospitalColor.Red -> R.string.hospital_color_red
    HospitalColor.Yellow -> R.string.hospital_color_yellow
    HospitalColor.Purple -> R.string.hospital_color_purple
}
