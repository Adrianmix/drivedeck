package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.NightClockConfig
import com.example.data.NightClockTint
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import kotlin.math.roundToInt

/**
 * Full Night Clock customization controls inside Settings → Themes:
 * Quick presets (Clock Only / All Visible), per-element visibility toggles,
 * color tint + custom brightness + HUD mirror + pixel shift, and automation rules.
 */
@Composable
internal fun NightClockSettingsExtras(
    config: NightClockConfig,
    openNightClockOnStart: Boolean,
    onToggleOpenNightClockOnStart: (Boolean) -> Unit,
    onUpdateConfig: (NightClockConfig) -> Unit,
) {
    val autoColors = DriveDeckTheme.colors

    // Quick presets row: Clock Only / All Visible
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        NightClockPresetButton(
            label = stringResource(R.string.night_clock_preset_clock_only),
            selected = isClockOnlyPreset(config),
            onClick = { onUpdateConfig(NightClockConfig.clockOnly(config)) },
            testTag = "nc_preset_clock_only",
            modifier = Modifier.weight(1f),
        )
        NightClockPresetButton(
            label = stringResource(R.string.night_clock_preset_all_visible),
            selected = isAllVisiblePreset(config),
            onClick = { onUpdateConfig(NightClockConfig.allVisible(config)) },
            testTag = "nc_preset_all_visible",
            modifier = Modifier.weight(1f),
        )
    }

    SettingsHairlineDivider()
    NightClockSectionHeader(title = stringResource(R.string.night_clock_section_visibility))

    NightClockToggleRow(
        icon = Icons.Rounded.CalendarMonth,
        title = stringResource(R.string.night_clock_opt_date),
        subtitle = stringResource(R.string.night_clock_opt_date_sub),
        checked = config.showDate,
        onCheckedChange = { onUpdateConfig(config.copy(showDate = it)) },
        testTag = "nc_opt_date",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.Schedule,
        title = stringResource(R.string.night_clock_opt_seconds),
        subtitle = stringResource(R.string.night_clock_opt_seconds_sub),
        checked = config.showSeconds,
        onCheckedChange = { onUpdateConfig(config.copy(showSeconds = it)) },
        testTag = "nc_opt_seconds",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.Speed,
        title = stringResource(R.string.night_clock_opt_speed),
        subtitle = stringResource(R.string.night_clock_opt_speed_sub),
        checked = config.showSpeed,
        onCheckedChange = { onUpdateConfig(config.copy(showSpeed = it)) },
        testTag = "nc_opt_speed",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.Warning,
        title = stringResource(R.string.night_clock_opt_speed_alert),
        subtitle = stringResource(R.string.night_clock_opt_speed_alert_sub),
        checked = config.showSpeedLimitAlert,
        onCheckedChange = { onUpdateConfig(config.copy(showSpeedLimitAlert = it)) },
        testTag = "nc_opt_speed_alert",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.WbSunny,
        title = stringResource(R.string.night_clock_opt_weather),
        subtitle = stringResource(R.string.night_clock_opt_weather_sub),
        checked = config.showWeather,
        onCheckedChange = { onUpdateConfig(config.copy(showWeather = it)) },
        testTag = "nc_opt_weather",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.Place,
        title = stringResource(R.string.night_clock_opt_location),
        subtitle = stringResource(R.string.night_clock_opt_location_sub),
        checked = config.showLocation,
        onCheckedChange = { onUpdateConfig(config.copy(showLocation = it)) },
        testTag = "nc_opt_location",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.Explore,
        title = stringResource(R.string.night_clock_opt_compass),
        subtitle = stringResource(R.string.night_clock_opt_compass_sub),
        checked = config.showCompassHeading,
        onCheckedChange = { onUpdateConfig(config.copy(showCompassHeading = it)) },
        testTag = "nc_opt_compass",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.Route,
        title = stringResource(R.string.night_clock_opt_trip),
        subtitle = stringResource(R.string.night_clock_opt_trip_sub),
        checked = config.showTripInfo,
        onCheckedChange = { onUpdateConfig(config.copy(showTripInfo = it)) },
        testTag = "nc_opt_trip",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.Circle,
        title = stringResource(R.string.night_clock_opt_status_dots),
        subtitle = stringResource(R.string.night_clock_opt_status_dots_sub),
        checked = config.showStatusDots,
        onCheckedChange = { onUpdateConfig(config.copy(showStatusDots = it)) },
        testTag = "nc_opt_status_dots",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.MusicNote,
        title = stringResource(R.string.night_clock_opt_media_panel),
        subtitle = stringResource(R.string.night_clock_opt_media_panel_sub),
        checked = config.showMediaPanel,
        onCheckedChange = { onUpdateConfig(config.copy(showMediaPanel = it)) },
        testTag = "nc_opt_media_panel",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.Navigation,
        title = stringResource(R.string.night_clock_opt_nav_panel),
        subtitle = stringResource(R.string.night_clock_opt_nav_panel_sub),
        checked = config.showTurnByTurnPanel,
        onCheckedChange = { onUpdateConfig(config.copy(showTurnByTurnPanel = it)) },
        testTag = "nc_opt_nav_panel",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.VisibilityOff,
        title = stringResource(R.string.night_clock_opt_auto_fade_hint),
        subtitle = stringResource(R.string.night_clock_opt_auto_fade_hint_sub),
        checked = config.autoFadeHint,
        onCheckedChange = { onUpdateConfig(config.copy(autoFadeHint = it)) },
        testTag = "nc_opt_auto_fade_hint",
    )

    SettingsHairlineDivider()
    NightClockSectionHeader(title = stringResource(R.string.night_clock_section_display))

    // Color Tint selector chips
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 2.dp),
            )
            Text(
                text = stringResource(R.string.night_clock_opt_tint),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NightClockTint.entries.forEach { tint ->
                val label = when (tint) {
                    NightClockTint.DEFAULT -> stringResource(R.string.night_clock_tint_default)
                    NightClockTint.NIGHT_RED -> stringResource(R.string.night_clock_tint_red)
                    NightClockTint.AMBER -> stringResource(R.string.night_clock_tint_amber)
                }
                NightClockChipButton(
                    label = label,
                    selected = config.tintMode == tint,
                    onClick = { onUpdateConfig(config.copy(tintMode = tint)) },
                    testTag = "nc_tint_${tint.name.lowercase()}",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.BrightnessMedium,
        title = stringResource(R.string.night_clock_opt_custom_brightness),
        subtitle = stringResource(R.string.night_clock_opt_custom_brightness_sub),
        checked = config.useCustomBrightness,
        onCheckedChange = { onUpdateConfig(config.copy(useCustomBrightness = it)) },
        testTag = "nc_opt_custom_brightness",
    )
    if (config.useCustomBrightness) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.night_clock_brightness_label,
                        (config.brightnessLevel * 100f).roundToInt(),
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DisplayFontFamily,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                value = NightClockConfig.clampBrightness(config.brightnessLevel),
                onValueChange = { level ->
                    onUpdateConfig(
                        config.copy(
                            brightnessLevel = NightClockConfig.clampBrightness(level),
                        ),
                    )
                },
                valueRange = NightClockConfig.MIN_BRIGHTNESS..NightClockConfig.MAX_BRIGHTNESS,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.testTag("nc_brightness_slider"),
            )
        }
    }

    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.DirectionsCar,
        title = stringResource(R.string.night_clock_opt_pixel_shift),
        subtitle = stringResource(R.string.night_clock_opt_pixel_shift_sub),
        checked = config.pixelShiftEnabled,
        onCheckedChange = { onUpdateConfig(config.copy(pixelShiftEnabled = it)) },
        testTag = "nc_opt_pixel_shift",
    )
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.Flip,
        title = stringResource(R.string.night_clock_opt_hud_mirror),
        subtitle = stringResource(R.string.night_clock_opt_hud_mirror_sub),
        checked = config.hudMirror,
        onCheckedChange = { onUpdateConfig(config.copy(hudMirror = it)) },
        testTag = "nc_opt_hud_mirror",
    )

    SettingsHairlineDivider()
    NightClockSectionHeader(title = stringResource(R.string.night_clock_section_automation))

    NightClockToggleRow(
        icon = Icons.Rounded.TouchApp,
        title = stringResource(R.string.night_clock_opt_double_tap),
        subtitle = stringResource(R.string.night_clock_opt_double_tap_sub),
        checked = config.doubleTapToExit,
        onCheckedChange = { onUpdateConfig(config.copy(doubleTapToExit = it)) },
        testTag = "nc_opt_double_tap",
    )
    SettingsHairlineDivider()
    SettingsRowItem(
        icon = Icons.Rounded.PowerSettingsNew,
        title = stringResource(R.string.app_settings_night_clock_on_start),
        subtitle = stringResource(R.string.app_settings_night_clock_on_start_body),
    ) {
        Switch(
            checked = openNightClockOnStart,
            onCheckedChange = onToggleOpenNightClockOnStart,
            colors = driveDeckSwitchColors(),
            modifier = Modifier.testTag("settings_night_clock_on_start_switch"),
        )
    }
    SettingsHairlineDivider()
    NightClockToggleRow(
        icon = Icons.Rounded.NightsStay,
        title = stringResource(R.string.night_clock_opt_auto_sunset),
        subtitle = stringResource(R.string.night_clock_opt_auto_sunset_sub),
        checked = config.autoOpenAtSunset,
        onCheckedChange = { onUpdateConfig(config.copy(autoOpenAtSunset = it)) },
        testTag = "nc_opt_auto_sunset",
    )
    SettingsHairlineDivider()

    // Idle auto-open timer chips
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.night_clock_opt_idle_open),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NightClockConfig.IDLE_OPTIONS_MINUTES.forEach { mins ->
                val label = if (mins == 0) {
                    stringResource(R.string.night_clock_idle_off)
                } else {
                    stringResource(R.string.night_clock_idle_minutes, mins)
                }
                NightClockChipButton(
                    label = label,
                    selected = config.idleAutoOpenMinutes == mins,
                    onClick = { onUpdateConfig(config.copy(idleAutoOpenMinutes = mins)) },
                    testTag = "nc_idle_$mins",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NightClockSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            fontSize = 10.sp,
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
    )
}

@Composable
private fun NightClockToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    SettingsRowItem(
        icon = icon,
        title = title,
        subtitle = subtitle,
    ) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = driveDeckSwitchColors(),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun NightClockPresetButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    NightClockChipButton(
        label = label,
        selected = selected,
        onClick = onClick,
        testTag = testTag,
        modifier = modifier,
    )
}

@Composable
private fun NightClockChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface,
            )
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun isClockOnlyPreset(c: NightClockConfig): Boolean =
    !c.showDate && !c.showSeconds && !c.showSpeed && !c.showSpeedLimitAlert &&
        !c.showWeather && !c.showLocation && !c.showCompassHeading &&
        !c.showTripInfo && !c.showStatusDots && !c.showMediaPanel && !c.showTurnByTurnPanel

private fun isAllVisiblePreset(c: NightClockConfig): Boolean =
    c.showDate && c.showSeconds && c.showSpeed && c.showSpeedLimitAlert &&
        c.showWeather && c.showLocation && c.showCompassHeading &&
        c.showTripInfo && c.showStatusDots && c.showMediaPanel && c.showTurnByTurnPanel
