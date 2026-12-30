package com.example.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme

data class PermissionsStatusSnapshot(
    val hasLocation: Boolean,
    val hasMusicLibrary: Boolean,
    val hasAudioVisualizer: Boolean,
    val hasBluetooth: Boolean,
    val hasNotificationAccess: Boolean,
) {
    val allRuntimeGranted: Boolean
        get() = hasLocation && hasMusicLibrary && hasAudioVisualizer && hasBluetooth
    val allGranted: Boolean
        get() = allRuntimeGranted && hasNotificationAccess
}

@Composable
fun PermissionsOnboardingModal(
    status: PermissionsStatusSnapshot,
    onGrantAllRuntime: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestMusicLibrary: () -> Unit,
    onRequestAudioVisualizer: () -> Unit,
    onRequestBluetooth: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onSkipOrDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true, onBack = onSkipOrDone)

    val autoColors = DriveDeckTheme.colors
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val panelShape = RoundedCornerShape(24.dp)
    val needsBluetoothRuntime = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(autoColors.drawerScrim.copy(alpha = 0.88f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = {},
            )
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("permissions_onboarding_modal"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .clip(panelShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, autoColors.cardBorder, panelShape)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.permissions_modal_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.permissions_modal_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Scrollable permission items
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PermissionRow(
                    icon = Icons.Rounded.LocationOn,
                    title = stringResource(R.string.perm_location_title),
                    subtitle = stringResource(R.string.perm_location_desc),
                    granted = status.hasLocation,
                    actionLabel = stringResource(R.string.music_panel_allow_access),
                    onAction = onRequestLocation,
                    testTag = "perm_row_location",
                )
                PermissionRow(
                    icon = Icons.Rounded.LibraryMusic,
                    title = stringResource(R.string.perm_music_title),
                    subtitle = stringResource(R.string.perm_music_desc),
                    granted = status.hasMusicLibrary,
                    actionLabel = stringResource(R.string.music_panel_allow_access),
                    onAction = onRequestMusicLibrary,
                    testTag = "perm_row_music",
                )
                PermissionRow(
                    icon = Icons.Rounded.Mic,
                    title = stringResource(R.string.perm_mic_title),
                    subtitle = stringResource(R.string.perm_mic_desc),
                    granted = status.hasAudioVisualizer,
                    actionLabel = stringResource(R.string.music_panel_allow_access),
                    onAction = onRequestAudioVisualizer,
                    testTag = "perm_row_mic",
                )
                if (needsBluetoothRuntime) {
                    PermissionRow(
                        icon = Icons.Rounded.Bluetooth,
                        title = stringResource(R.string.perm_bluetooth_title),
                        subtitle = stringResource(R.string.perm_bluetooth_desc),
                        granted = status.hasBluetooth,
                        actionLabel = stringResource(R.string.music_panel_allow_access),
                        onAction = onRequestBluetooth,
                        testTag = "perm_row_bluetooth",
                    )
                }
                PermissionRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = stringResource(R.string.perm_notifications_title),
                    subtitle = stringResource(R.string.perm_notifications_desc),
                    granted = status.hasNotificationAccess,
                    actionLabel = stringResource(R.string.app_settings_action_open),
                    onAction = onOpenNotificationAccess,
                    testTag = "perm_row_notifications",
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Footer buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = onSkipOrDone,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("permissions_modal_skip_button"),
                ) {
                    Text(
                        text = stringResource(
                            if (status.allGranted) R.string.permissions_modal_start_driving
                            else R.string.permissions_modal_later,
                        ),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!status.allRuntimeGranted) {
                        Button(
                            onClick = onGrantAllRuntime,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("permissions_modal_grant_all_button"),
                        ) {
                            Text(stringResource(R.string.permissions_modal_grant_all))
                        }
                    } else {
                        Button(
                            onClick = onSkipOrDone,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("permissions_modal_done_button"),
                        ) {
                            Text(stringResource(R.string.permissions_modal_start_driving))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
) {
    val autoColors = DriveDeckTheme.colors
    val rowShape = RoundedCornerShape(14.dp)
    Surface(
        shape = rowShape,
        color = if (granted) {
            autoColors.statusSuccess.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (granted) autoColors.statusSuccess.copy(alpha = 0.38f) else autoColors.cardBorder,
                shape = rowShape,
            )
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (granted) autoColors.statusSuccess.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) autoColors.statusSuccess else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (granted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = autoColors.statusSuccess,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.permissions_status_granted),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = autoColors.statusSuccess,
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTag}_button"),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
