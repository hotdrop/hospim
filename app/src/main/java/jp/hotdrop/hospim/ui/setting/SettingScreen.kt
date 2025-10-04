package jp.hotdrop.hospim.ui.setting

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.hotdrop.hospim.R
import jp.hotdrop.hospim.ui.components.ErrorDialog
import jp.hotdrop.hospim.ui.theme.HospimTheme

@Composable
fun SettingScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onNavigateToMedicine: () -> Unit = {},
    viewModel: SettingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingScreenContent(
        modifier = modifier,
        contentPadding = contentPadding,
        uiState = uiState,
        onLoginClick = viewModel::onLoginClick,
        onLogoutClick = viewModel::onLogoutClick,
        onNavigateToMedicine = onNavigateToMedicine,
        onRestoreClick = viewModel::onRestoreClick,
        onRestoreExecute = viewModel::onExecRestoreData,
        onRestoreDismiss = viewModel::onRestoreDialogDismiss,
        onDismissErrorDialog = viewModel::onDismissErrorDialog
    )
}

@Composable
private fun SettingScreenContent(
    uiState: SettingUiState,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onNavigateToMedicine: () -> Unit,
    onRestoreClick: () -> Unit,
    onRestoreExecute: () -> Unit,
    onRestoreDismiss: () -> Unit,
    onDismissErrorDialog: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        if (uiState.isLoading) {
            LoadingView()
        } else {
            LoadedView(
                uiState = uiState,
                onLoginClick = onLoginClick,
                onLogoutClick = onLogoutClick,
                onNavigateToMedicine = onNavigateToMedicine,
                onRestoreClick = onRestoreClick,
                onRestoreExecute = onRestoreExecute,
                onRestoreDismiss = onRestoreDismiss,
                onDismissErrorDialog = onDismissErrorDialog
            )
        }
    }
}

@Composable
private fun LoadingView() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun LoadedView(
    uiState: SettingUiState,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onNavigateToMedicine: () -> Unit,
    onRestoreClick: () -> Unit,
    onRestoreExecute: () -> Unit,
    onRestoreDismiss: () -> Unit,
    onDismissErrorDialog: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingAccountCard(
                account = uiState.account,
                onLoginClick = onLoginClick,
                onLogoutClick = onLogoutClick
            )
        }
        item {
            RestoreMenuCard(
                lastSyncedDateLabel = uiState.lastDailyRecordSyncedDateLabel,
                onClick = onRestoreClick
            )
        }
        item {
            SettingNavigationCard(
                medicineCount = uiState.medicineCount,
                onNavigateToMedicine = onNavigateToMedicine
            )
        }
    }

    uiState.errorMessage?.let {
        ErrorDialog(
            errorMessage = it,
            onDismiss = onDismissErrorDialog
        )
    }

    if (uiState.isRestoreConfirmDialogVisible) {
        RestoreConfirmDialog(
            onExecRestore = onRestoreExecute,
            onDismiss = onRestoreDismiss
        )
    }
}

@Composable
private fun SettingAccountCard(
    account: AccountUiState,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth()
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = if (account.isLoggedIn) {
                        account.email?.takeIf { it.isNotBlank() }
                            ?: stringResource(id = R.string.setting_account_email_not_set)
                    } else {
                        stringResource(id = R.string.setting_account_not_logged_in)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            supportingContent = {
                Text(
                    text = if (account.isLoggedIn) {
                        account.nickname?.takeIf { it.isNotBlank() }
                            ?: stringResource(id = R.string.setting_account_nickname_placeholder)
                    } else {
                        stringResource(id = R.string.setting_account_nickname_placeholder)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingContent = {
                Icon(
                    imageVector = Icons.Outlined.People,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingContent = {
                if (account.isLoggedIn) {
                    OutlinedButton(onClick = onLogoutClick) {
                        Text(text = stringResource(id = R.string.setting_logout_button))
                    }
                } else {
                    Button(onClick = onLoginClick) {
                        Text(text = stringResource(id = R.string.setting_login_button))
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
private fun RestoreMenuCard(
    lastSyncedDateLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        ListItem(
            modifier = Modifier.semantics { role = Role.Button },
            headlineContent = {
                Text(
                    text = stringResource(id = R.string.setting_restore_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            supportingContent = {
                Text(
                    text = stringResource(
                        id = R.string.setting_restore_last_update_date_label,
                        lastSyncedDateLabel
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            leadingContent = {
                Icon(
                    imageVector = Icons.Outlined.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
private fun SettingNavigationCard(
    medicineCount: Int?,
    onNavigateToMedicine: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth()
    ) {
        SettingNavigationItem(
            iconRes = R.drawable.ic_medicine,
            title = stringResource(id = R.string.setting_navigation_medicine_title),
            subtitle = countLabel(medicineCount),
            onClick = onNavigateToMedicine
        )
    }
}

@Composable
private fun SettingNavigationItem(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ListItem(
        modifier = modifier
            .clickable(onClick = onClick, role = Role.Button)
            .semantics { contentDescription = title },
        headlineContent = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        leadingContent = {
            Icon(
                modifier = Modifier.size(24.dp),
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        trailingContent = {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
private fun RestoreConfirmDialog(
    onExecRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.setting_restore_dialog_title)) },
        text = {
            Text(
                text = stringResource(id = R.string.setting_restore_dialog_message)
            )
        },
        confirmButton = {
            TextButton(onClick = onExecRestore) {
                Text(text = stringResource(id = R.string.setting_restore_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.setting_restore_dialog_cancel))
            }
        }
    )
}

@Composable
private fun countLabel(count: Int?): String =
    if (count == null) {
        stringResource(id = R.string.setting_navigation_medicine_count_unknown)
    } else {
        stringResource(id = R.string.setting_navigation_medicine_count, count)
    }

@Preview(showBackground = true)
@Composable
private fun SettingScreenPreview() {
    HospimTheme {
        SettingScreenContent(
            uiState = SettingUiState(
                account = AccountUiState(
                    email = "caregiver@example.com",
                    nickname = "山田 花子",
                    isLoggedIn = true
                ),
                medicineCount = 5,
                isLoading = false,
                errorMessage = null,
                isRestoreConfirmDialogVisible = false,
                lastDailyRecordSyncedDateLabel = "2025年5月1日"
            ),
            onLoginClick = {},
            onLogoutClick = {},
            onNavigateToMedicine = {},
            onRestoreClick = {},
            onRestoreExecute = {},
            onRestoreDismiss = {},
            onDismissErrorDialog = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoadingErrorPreview() {
    HospimTheme {
        SettingScreenContent(
            uiState = SettingUiState(
                account = AccountUiState(),
                errorMessage = "お薬のデータを読み込めませんでした",
            ),
            onLoginClick = {},
            onLogoutClick = {},
            onNavigateToMedicine = {},
            onRestoreClick = {},
            onRestoreExecute = {},
            onRestoreDismiss = {},
            onDismissErrorDialog = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RestoreDialogPreview() {
    HospimTheme {
        SettingScreenContent(
            uiState = SettingUiState(
                account = AccountUiState(),
                isRestoreConfirmDialogVisible = true
            ),
            onLoginClick = {},
            onLogoutClick = {},
            onNavigateToMedicine = {},
            onRestoreClick = {},
            onRestoreExecute = {},
            onRestoreDismiss = {},
            onDismissErrorDialog = {}
        )
    }
}
