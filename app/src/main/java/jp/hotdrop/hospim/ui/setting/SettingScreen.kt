package jp.hotdrop.hospim.ui.setting

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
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
import jp.hotdrop.hospim.ui.theme.HospimTheme

@Composable
fun SettingScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onNavigateToMedicine: () -> Unit = {},
    onNavigateToHospital: () -> Unit = {},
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
        onNavigateToHospital = onNavigateToHospital,
        onRestoreClick = viewModel::onRestoreClick,
        onRestoreConfirm = viewModel::onRestoreConfirm,
        onRestoreDismiss = viewModel::onRestoreDialogDismiss,
        onRetry = viewModel::refreshMasterCounts
    )
}

@Composable
private fun SettingScreenContent(
    uiState: SettingUiState,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onNavigateToMedicine: () -> Unit,
    onNavigateToHospital: () -> Unit,
    onRestoreClick: () -> Unit,
    onRestoreConfirm: () -> Unit,
    onRestoreDismiss: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (uiState.isLoading) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                    )
                }
            }

            uiState.errorMessage?.let { message ->
                item {
                    SettingErrorCard(
                        message = message,
                        onRetry = onRetry
                    )
                }
            }

            item {
                SettingAccountCard(
                    account = uiState.account,
                    onLoginClick = onLoginClick,
                    onLogoutClick = onLogoutClick
                )
            }

            item {
                RestoreMenuCard(onClick = onRestoreClick)
            }

            item {
                SettingNavigationCard(
                    medicineCount = uiState.medicineCount,
                    hospitalCount = uiState.hospitalCount,
                    onNavigateToMedicine = onNavigateToMedicine,
                    onNavigateToHospital = onNavigateToHospital
                )
            }
        }

        if (uiState.isRestoreConfirmDialogVisible) {
            RestoreConfirmDialog(
                onConfirm = onRestoreConfirm,
                onDismiss = onRestoreDismiss
            )
        }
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
                        account.email?.takeIf { it.isNotBlank() } ?: "メールアドレス未設定"
                    } else {
                        "未ログインです"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            supportingContent = {
                Text(
                    text = if (account.isLoggedIn) {
                        account.nickname?.takeIf { it.isNotBlank() } ?: "-"
                    } else {
                        "-"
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
                        Text(text = "ログアウト")
                    }
                } else {
                    Button(onClick = onLoginClick) {
                        Text(text = "ログイン")
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
private fun RestoreMenuCard(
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
                    text = "バックアップのリストア",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            supportingContent = {
                Text(
                    text = "Firestoreからデータを取得します。ネットワーク通信が発生します。",
                    style = MaterialTheme.typography.bodyMedium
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
    hospitalCount: Int?,
    onNavigateToMedicine: () -> Unit,
    onNavigateToHospital: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth()
    ) {
        SettingNavigationItem(
            iconRes = R.drawable.ic_medicine,
            title = "お薬情報の管理",
            subtitle = countLabel(medicineCount),
            onClick = onNavigateToMedicine
        )
        HorizontalDivider()
        SettingNavigationItem(
            iconRes = R.drawable.ic_hospital,
            title = "病院情報の管理",
            subtitle = countLabel(hospitalCount),
            onClick = onNavigateToHospital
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
private fun SettingErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "データの取得に失敗しました",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onRetry) {
                Text(text = "再読み込み")
            }
        }
    }
}

@Composable
private fun RestoreConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "リストアを実行しますか？") },
        text = {
            Text(
                text = "Firestoreのバックアップからデータを取得し、未存在の日付のみ端末に挿入します。ネットワーク通信が発生します。"
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = "実行する")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "キャンセル")
            }
        }
    )
}

private fun countLabel(count: Int?): String =
    if (count == null) {
        "登録数: - 件"
    } else {
        "登録数: ${count}件"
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
                hospitalCount = 3,
                isLoading = false,
                errorMessage = null,
                isRestoreConfirmDialogVisible = false
            ),
            onLoginClick = {},
            onLogoutClick = {},
            onNavigateToMedicine = {},
            onNavigateToHospital = {},
            onRestoreClick = {},
            onRestoreConfirm = {},
            onRestoreDismiss = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingScreenLoggedOutPreview() {
    HospimTheme {
        SettingScreenContent(
            uiState = SettingUiState(
                account = AccountUiState(),
                medicineCount = null,
                hospitalCount = null,
                isLoading = true,
                errorMessage = "お薬と病院のデータを読み込めませんでした",
                isRestoreConfirmDialogVisible = true
            ),
            onLoginClick = {},
            onLogoutClick = {},
            onNavigateToMedicine = {},
            onNavigateToHospital = {},
            onRestoreClick = {},
            onRestoreConfirm = {},
            onRestoreDismiss = {},
            onRetry = {}
        )
    }
}
