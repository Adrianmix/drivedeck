package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.system.SystemDiagnosticsState
import com.example.ui.theme.DriveDeckTheme

@Composable
internal fun HeadUnitSetupChecklistCard(
    systemDiagnostics: SystemDiagnosticsState,
    onOpenNotificationAccess: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val allDone = systemDiagnostics.hasNotificationAccess &&
        systemDiagnostics.isDefaultHomeApp &&
        systemDiagnostics.hasLocationPermission &&
        systemDiagnostics.isBatteryUnrestricted

    SettingsGroupCard(
        title = stringResource(R.string.setup_checklist_title),
        description = stringResource(R.string.setup_checklist_desc),
    ) {
        SetupChecklistItem(
            icon = Icons.Rounded.NotificationsActive,
            label = stringResource(R.string.diagnostics_label_notification_access),
            isDone = systemDiagnostics.hasNotificationAccess,
            testTag = "setup_item_notifications",
            onClick = onOpenNotificationAccess,
        )
        SettingsHairlineDivider()
        SetupChecklistItem(
            icon = Icons.Rounded.Home,
            label = stringResource(R.string.diagnostics_label_default_home),
            isDone = systemDiagnostics.isDefaultHomeApp,
            testTag = "setup_item_home",
            onClick = onOpenDefaultLauncherSettings,
        )
        SettingsHairlineDivider()
        SetupChecklistItem(
            icon = Icons.Rounded.LocationOn,
            label = stringResource(R.string.diagnostics_label_location_perm),
            isDone = systemDiagnostics.hasLocationPermission,
            testTag = "setup_item_location",
            onClick = onRequestLocationPermission,
        )
        SettingsHairlineDivider()
        SetupChecklistItem(
            icon = Icons.Rounded.BatteryChargingFull,
            label = stringResource(R.string.diagnostics_label_battery),
            isDone = systemDiagnostics.isBatteryUnrestricted,
            testTag = "setup_item_battery",
            onClick = onOpenBatterySettings,
        )
        if (allDone || !systemDiagnostics.hasNotificationAccess) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("setup_checklist_dismiss_button"),
                ) {
                    Text(stringResource(R.string.setup_checklist_dismiss))
                }
            }
        }
    }
}

@Composable
private fun SetupChecklistItem(
    icon: ImageVector,
    label: String,
    isDone: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    SettingsRowItem(
        icon = icon,
        title = label,
        subtitle = stringResource(if (isDone) R.string.setup_checklist_done else R.string.setup_checklist_fix),
        onClick = if (isDone) null else onClick,
        testTag = testTag,
    ) {
        if (isDone) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = stringResource(R.string.setup_checklist_done),
                tint = autoColors.statusSuccess,
                modifier = Modifier.size(22.dp),
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = autoColors.statusWarning,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                ActionPillLabel(label = stringResource(R.string.setup_checklist_fix))
            }
        }
    }
}

@Composable
internal fun SettingsBackupCard(
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onResetSettings: () -> Unit,
) {
    var showResetConfirm by remember { mutableStateOf(false) }

    SettingsGroupCard(title = stringResource(R.string.settings_backup_section)) {
        SettingsRowItem(
            icon = Icons.Rounded.CloudUpload,
            title = stringResource(R.string.settings_backup_export),
            subtitle = stringResource(R.string.settings_backup_export_body),
            onClick = onExportSettings,
            testTag = "settings_export_backup_button",
        ) {
            ActionPillLabel(label = stringResource(R.string.app_settings_action_open))
        }
        SettingsHairlineDivider()
        SettingsRowItem(
            icon = Icons.Rounded.CloudDownload,
            title = stringResource(R.string.settings_backup_import),
            subtitle = stringResource(R.string.settings_backup_import_body),
            onClick = onImportSettings,
            testTag = "settings_import_backup_button",
        ) {
            ActionPillLabel(label = stringResource(R.string.app_settings_action_open))
        }
        SettingsHairlineDivider()
        SettingsRowItem(
            icon = Icons.Rounded.RestartAlt,
            title = stringResource(R.string.settings_backup_reset),
            subtitle = stringResource(R.string.settings_backup_reset_body),
            onClick = { showResetConfirm = true },
            testTag = "settings_reset_defaults_button",
        ) {
            Text(
                text = stringResource(R.string.settings_backup_reset_confirm_action),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.error.copy(alpha = 0.30f),
                        RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.settings_backup_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_backup_reset_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetSettings()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settings_reset_confirm_button"),
                ) {
                    Text(stringResource(R.string.settings_backup_reset_confirm_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.settings_backup_reset_cancel))
                }
            },
        )
    }
}
