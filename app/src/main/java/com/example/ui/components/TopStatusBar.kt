package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SpeedUnit
import com.example.system.BluetoothStatus
import com.example.system.GpsStatus
import com.example.system.NetworkType
import com.example.system.WeatherCondition
import com.example.system.WeatherState
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.TabularFigures

@Composable
fun TopStatusBar(
    formattedTime: String,
    formattedDate: String,
    weather: WeatherState,
    speedUnit: SpeedUnit,
    gpsStatus: GpsStatus,
    networkType: NetworkType,
    wifiName: String,
    signalBars: Int,
    bluetoothStatus: BluetoothStatus,
    bluetoothDeviceName: String,
    onClockClick: () -> Unit,
    onWeatherClick: () -> Unit,
    onNetworkClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    modifier: Modifier = Modifier,
    isShamsiDate: Boolean = false,
) {
    val clockCd = stringResource(R.string.cd_toggle_clock_format)
    val clockInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = clockInteraction,
                        indication = ripple(bounded = true),
                        onClick = onClockClick,
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .semantics(mergeDescendants = true) { contentDescription = clockCd }
                    .testTag("status_bar_clock"),
                verticalArrangement = Arrangement.Center,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.2.sp,
                            fontFeatureSettings = TabularFigures,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                }
                if (formattedDate.isNotBlank()) {
                    Text(
                        text = formattedDate,
                        style = if (isShamsiDate) {
                            MaterialTheme.typography.labelSmall.copy(
                                fontFamily = PersianFontFamily,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                textDirection = TextDirection.Rtl,
                            )
                        } else {
                            MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                            )
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("status_bar_date"),
                    )
                }
            }

            WeatherChip(
                weather = weather,
                useFahrenheit = speedUnit == SpeedUnit.MPH,
                gpsStatus = gpsStatus,
                networkType = networkType,
                onClick = onWeatherClick,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            NetworkStatusCluster(
                networkType = networkType,
                wifiName = wifiName,
                signalBars = signalBars,
                onClick = onNetworkClick,
            )

            BluetoothStatusIndicator(
                status = bluetoothStatus,
                deviceName = bluetoothDeviceName,
                onClick = onBluetoothClick,
                onRequestPermission = onRequestBluetoothPermission,
            )
        }
    }
}

@Composable
private fun WeatherChip(
    weather: WeatherState,
    useFahrenheit: Boolean,
    gpsStatus: GpsStatus,
    networkType: NetworkType,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val temperature = weather.temperatureIn(useFahrenheit)

    val needsLocationPermission = !weather.hasData && gpsStatus == GpsStatus.PERMISSION_DENIED
    val icon: ImageVector
    val iconTint: Color
    val primaryText: String?
    val statusText: String
    val cdText: String

    when {
        temperature != null -> {
            val conditionLabel = weatherConditionLabel(weather.condition)
            icon = weatherConditionIcon(weather.condition, weather.isDay)
            iconTint = when (weather.condition) {
                WeatherCondition.CLEAR -> if (weather.isDay) autoColors.statusWarning else MaterialTheme.colorScheme.primary
                WeatherCondition.RAIN,
                WeatherCondition.DRIZZLE,
                WeatherCondition.THUNDERSTORM,
                -> MaterialTheme.colorScheme.primary
                WeatherCondition.SNOW -> MaterialTheme.colorScheme.onBackground
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            primaryText = "$temperature°"
            val cachedTag = if (weather.isOfflineCache) stringResource(R.string.weather_cached_tag) else ""
            statusText = when {
                weather.cityName.isNotBlank() && cachedTag.isNotBlank() ->
                    "$conditionLabel · ${weather.cityName} · $cachedTag"
                weather.cityName.isNotBlank() -> "$conditionLabel · ${weather.cityName}"
                cachedTag.isNotBlank() -> "$conditionLabel · $cachedTag"
                else -> conditionLabel
            }
            cdText = if (weather.cityName.isNotBlank()) {
                stringResource(R.string.cd_weather_status_city, weather.cityName, temperature, conditionLabel)
            } else {
                stringResource(R.string.cd_weather_status, temperature, conditionLabel)
            }
        }

        needsLocationPermission -> {
            icon = Icons.Rounded.LocationOff
            iconTint = autoColors.statusWarning
            primaryText = null
            statusText = stringResource(R.string.weather_enable_location)
            cdText = stringResource(R.string.cd_weather_permission)
        }

        weather.isLoading -> {
            icon = Icons.Rounded.CloudQueue
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant
            primaryText = null
            statusText = stringResource(R.string.weather_loading)
            cdText = stringResource(R.string.cd_weather_refresh)
        }

        networkType == NetworkType.OFFLINE || weather.hasError -> {
            icon = Icons.Rounded.CloudOff
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            primaryText = null
            statusText = stringResource(R.string.weather_unavailable)
            cdText = stringResource(R.string.cd_weather_refresh)
        }

        else -> {
            icon = Icons.Rounded.CloudQueue
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            primaryText = null
            statusText = stringResource(R.string.weather_unknown)
            cdText = stringResource(R.string.cd_weather_refresh)
        }
    }

    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = cdText }
            .testTag("status_bar_weather"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
        if (primaryText != null) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = primaryText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!needsLocationPermission) {
            val spinAngle = if (weather.isLoading) {
                val spinTransition = rememberInfiniteTransition(label = "weather_refresh_spin")
                val angle by spinTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 900, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "weather_refresh_angle",
                )
                angle
            } else {
                0f
            }
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = if (weather.isLoading) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                },
                modifier = Modifier
                    .size(14.dp)
                    .rotate(spinAngle)
                    .testTag("status_bar_weather_refresh_icon"),
            )
        }
    }
}

internal fun weatherConditionIcon(condition: WeatherCondition, isDay: Boolean): ImageVector =
    when (condition) {
        WeatherCondition.CLEAR -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
        WeatherCondition.PARTLY_CLOUDY -> Icons.Rounded.WbCloudy
        WeatherCondition.CLOUDY -> Icons.Rounded.Cloud
        WeatherCondition.FOG -> Icons.Rounded.CloudQueue
        WeatherCondition.DRIZZLE -> Icons.Rounded.Grain
        WeatherCondition.RAIN -> Icons.Rounded.WaterDrop
        WeatherCondition.SNOW -> Icons.Rounded.AcUnit
        WeatherCondition.THUNDERSTORM -> Icons.Rounded.Thunderstorm
        WeatherCondition.UNKNOWN -> Icons.Rounded.CloudQueue
    }

@Composable
internal fun weatherConditionLabel(condition: WeatherCondition): String = stringResource(
    when (condition) {
        WeatherCondition.CLEAR -> R.string.weather_clear
        WeatherCondition.PARTLY_CLOUDY -> R.string.weather_partly_cloudy
        WeatherCondition.CLOUDY -> R.string.weather_cloudy
        WeatherCondition.FOG -> R.string.weather_fog
        WeatherCondition.DRIZZLE -> R.string.weather_drizzle
        WeatherCondition.RAIN -> R.string.weather_rain
        WeatherCondition.SNOW -> R.string.weather_snow
        WeatherCondition.THUNDERSTORM -> R.string.weather_thunderstorm
        WeatherCondition.UNKNOWN -> R.string.weather_unknown
    },
)

@Composable
private fun NetworkStatusCluster(
    networkType: NetworkType,
    wifiName: String,
    signalBars: Int,
    onClick: () -> Unit,
) {
    val activeColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
    val networkCd = if (networkType == NetworkType.WIFI && wifiName.isNotBlank()) {
        stringResource(R.string.cd_network_wifi_name, wifiName)
    } else {
        stringResource(R.string.cd_network_status)
    }
    val interaction = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp)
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
                    text = wifiName.ifBlank { stringResource(R.string.network_wifi) },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = if (wifiName.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                    ),
                    color = if (wifiName.isNotBlank()) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 128.dp),
                )
            }

            NetworkType.CELLULAR -> {
                SignalBarsGlyph(
                    bars = signalBars,
                    activeColor = activeColor,
                    inactiveColor = mutedColor.copy(alpha = 0.35f),
                )
                Text(
                    text = stringResource(R.string.network_cell),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = mutedColor,
                    modifier = Modifier.size(17.dp),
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
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = mutedColor,
                    modifier = Modifier.size(17.dp),
                )
            }

            NetworkType.OFFLINE -> {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = mutedColor,
                    modifier = Modifier.size(19.dp),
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
    deviceName: String,
    onClick: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val interaction = remember { MutableInteractionSource() }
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
            val cd = if (deviceName.isNotBlank()) {
                stringResource(R.string.cd_bluetooth_connected_device, deviceName)
            } else {
                stringResource(R.string.cd_bluetooth_active)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true),
                        onClick = onClick,
                    )
                    .padding(horizontal = 8.dp)
                    .semantics(mergeDescendants = true) { contentDescription = cd }
                    .testTag("status_bar_bluetooth"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BluetoothConnected,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                if (deviceName.isNotBlank()) {
                    Text(
                        text = deviceName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 128.dp)
                            .testTag("status_bar_bluetooth_name"),
                    )
                }
            }
        }

        BluetoothStatus.ON -> {
            IconButton(
                onClick = onClick,
                modifier = Modifier.testTag("status_bar_bluetooth"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = stringResource(R.string.cd_bluetooth_active),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        BluetoothStatus.OFF,
        BluetoothStatus.UNAVAILABLE -> {
            IconButton(
                onClick = onClick,
                modifier = Modifier.testTag("status_bar_bluetooth"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BluetoothDisabled,
                    contentDescription = stringResource(R.string.cd_bluetooth_off),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
