package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.SignalCellularOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ThemeMode
import com.example.system.BluetoothStatus
import com.example.system.NetworkType
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures

@Composable
fun TopStatusBar(
    formattedTime: String,
    networkType: NetworkType,
    signalBars: Int,
    bluetoothStatus: BluetoothStatus,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = 4.dp, end = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = formattedTime,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
                fontFeatureSettings = TabularFigures,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            modifier = Modifier.testTag("status_bar_clock"),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NetworkStatusCluster(
                networkType = networkType,
                signalBars = signalBars,
            )

            BluetoothStatusIndicator(
                status = bluetoothStatus,
                onRequestPermission = onRequestBluetoothPermission,
            )

            val themeIcon = when (themeMode) {
                ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                ThemeMode.DARK -> Icons.Rounded.DarkMode
            }
            val themeLabel = stringResource(
                when (themeMode) {
                    ThemeMode.SYSTEM -> R.string.theme_label_auto
                    ThemeMode.LIGHT -> R.string.theme_label_light
                    ThemeMode.DARK -> R.string.theme_label_dark
                },
            )
            val themeCd = stringResource(
                when (themeMode) {
                    ThemeMode.SYSTEM -> R.string.cd_theme_mode_auto
                    ThemeMode.LIGHT -> R.string.cd_theme_mode_light
                    ThemeMode.DARK -> R.string.cd_theme_mode_dark
                },
            )
            val themeInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = themeInteraction,
                        indication = ripple(bounded = true),
                        onClick = onToggleTheme,
                    )
                    .padding(horizontal = 8.dp)
                    .semantics(mergeDescendants = true) { contentDescription = themeCd }
                    .testTag("status_bar_theme_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = themeIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = themeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun NetworkStatusCluster(
    networkType: NetworkType,
    signalBars: Int,
) {
    val activeColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    val networkCd = stringResource(R.string.cd_network_status)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .semantics(mergeDescendants = true) { contentDescription = networkCd }
            .testTag("status_bar_network"),
    ) {
        when (networkType) {
            NetworkType.WIFI -> {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = activeColor,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = stringResource(R.string.network_wifi),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            NetworkType.CELLULAR -> {
                SignalBarsGlyph(
                    bars = signalBars,
                    activeColor = activeColor,
                    inactiveColor = mutedColor,
                )
                Text(
                    text = stringResource(R.string.network_cell),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            NetworkType.ETHERNET -> {
                Icon(
                    imageVector = Icons.Rounded.SettingsEthernet,
                    contentDescription = null,
                    tint = activeColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.network_ethernet),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            NetworkType.OFFLINE -> {
                Icon(
                    imageVector = Icons.Rounded.SignalCellularOff,
                    contentDescription = null,
                    tint = mutedColor,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun SignalBarsGlyph(
    bars: Int,
    activeColor: Color,
    inactiveColor: Color,
) {
    Canvas(
        modifier = Modifier
            .width(18.dp)
            .height(14.dp),
    ) {
        val barCount = 4
        val gap = 2.dp.toPx()
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

        for (index in 0 until barCount) {
            val heightFraction = 0.32f + (index * 0.226f)
            val barHeight = size.height * heightFraction
            val left = index * (barWidth + gap)
            val top = size.height - barHeight
            drawRoundRect(
                color = if (index < bars) activeColor else inactiveColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun BluetoothStatusIndicator(
    status: BluetoothStatus,
    onRequestPermission: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    when (status) {
        BluetoothStatus.NO_PERMISSION -> {
            IconButton(
                onClick = onRequestPermission,
                modifier = Modifier.testTag("status_bar_bluetooth_permission"),
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = stringResource(R.string.cd_bluetooth_permission_needed),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Canvas(modifier = Modifier.size(6.dp)) {
                        drawCircle(color = autoColors.statusWarning)
                    }
                }
            }
        }

        BluetoothStatus.CONNECTED -> {
            Icon(
                imageVector = Icons.Rounded.BluetoothConnected,
                contentDescription = stringResource(R.string.cd_bluetooth_active),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(20.dp)
                    .testTag("status_bar_bluetooth"),
            )
        }

        BluetoothStatus.ON -> {
            Icon(
                imageVector = Icons.Rounded.Bluetooth,
                contentDescription = stringResource(R.string.cd_bluetooth_active),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .size(20.dp)
                    .testTag("status_bar_bluetooth"),
            )
        }

        BluetoothStatus.OFF,
        BluetoothStatus.UNAVAILABLE -> {
            Icon(
                imageVector = Icons.Rounded.BluetoothDisabled,
                contentDescription = stringResource(R.string.cd_bluetooth_off),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .size(19.dp)
                    .testTag("status_bar_bluetooth"),
            )
        }
    }
}
