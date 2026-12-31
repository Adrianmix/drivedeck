package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.apps.InstalledApp
import com.example.data.DashboardTheme
import com.example.data.LauncherPreferences
import com.example.data.PerformanceMode
import com.example.data.RailAlignment
import com.example.data.RailPosition
import com.example.data.SpeedUnit
import com.example.data.SpeedometerStyle
import com.example.data.ThemeMode
import com.example.data.VisualizerColorMode
import com.example.data.VisualizerStyle
import com.example.media.VisualizerCaptureStatus
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.PureObsidian
import com.example.ui.theme.TabularFigures
import kotlin.math.roundToInt

@Composable
internal fun DisplaySettingsSection(
    themeMode: ThemeMode,
    fullscreenEnabled: Boolean,
    autoSunsetTheme: Boolean,
    railPosition: RailPosition,
    railAlignment: RailAlignment,
    sunriseTimeText: String?,
    sunsetTimeText: String?,
    compactHeight: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onToggleAutoSunsetTheme: (Boolean) -> Unit,
    onSelectRailPosition: (RailPosition) -> Unit,
    onSelectRailAlignment: (RailAlignment) -> Unit,
    onCustomizeRailOrder: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 14.dp)) {
        SettingsGroupCard(
            title = stringResource(R.string.app_settings_theme_label),
            description = stringResource(R.string.app_settings_section_theme_desc),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ThemeSwatchCard(
                    mode = ThemeMode.SYSTEM,
                    title = stringResource(R.string.theme_label_auto),
                    selected = themeMode == ThemeMode.SYSTEM,
                    onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                    modifier = Modifier.weight(1f),
                )
                ThemeSwatchCard(
                    mode = ThemeMode.LIGHT,
                    title = stringResource(R.string.theme_label_light),
                    selected = themeMode == ThemeMode.LIGHT,
                    onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                    modifier = Modifier.weight(1f),
                )
                ThemeSwatchCard(
                    mode = ThemeMode.DARK,
                    title = stringResource(R.string.theme_label_dark),
                    selected = themeMode == ThemeMode.DARK,
                    onClick = { onSelectThemeMode(ThemeMode.DARK) },
                    modifier = Modifier.weight(1f),
                )
            }

            SettingsHairlineDivider()

            val sunSubtitle = if (!sunriseTimeText.isNullOrBlank() && !sunsetTimeText.isNullOrBlank()) {
                stringResource(
                    R.string.app_settings_auto_sunset_times,
                    sunriseTimeText,
                    sunsetTimeText,
                )
            } else {
                stringResource(R.string.app_settings_auto_sunset_body)
            }
            SettingsRowItem(
                icon = Icons.Rounded.NightsStay,
                title = stringResource(R.string.app_settings_auto_sunset),
                subtitle = sunSubtitle,
            ) {
                Switch(
                    checked = autoSunsetTheme,
                    onCheckedChange = onToggleAutoSunsetTheme,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_auto_sunset_switch"),
                )
            }
        }

        SettingsGroupCard(title = stringResource(R.string.app_settings_section_layout)) {
            SettingsRowItem(
                icon = Icons.Rounded.Fullscreen,
                title = stringResource(R.string.app_settings_fullscreen),
                subtitle = stringResource(R.string.app_settings_fullscreen_body),
            ) {
                Switch(
                    checked = fullscreenEnabled,
                    onCheckedChange = onToggleFullscreen,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_fullscreen_switch"),
                )
            }
        }

        // Dedicated Sidebar Settings card (moved Position & Alignment from Themes + Sidebar Buttons)
        SettingsGroupCard(
            title = stringResource(R.string.app_settings_sidebar_section),
            description = stringResource(R.string.app_settings_rail_layout_desc),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.app_settings_rail_position_label),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    SettingsSegmentedControl(
                        options = listOf(
                            RailPosition.LEFT to stringResource(R.string.app_settings_rail_left),
                            RailPosition.RIGHT to stringResource(R.string.app_settings_rail_right),
                            RailPosition.TOP to stringResource(R.string.app_settings_rail_top),
                            RailPosition.BOTTOM to stringResource(R.string.app_settings_rail_bottom),
                        ),
                        selected = railPosition,
                        onSelect = onSelectRailPosition,
                        tagPrefix = "settings_rail_pos",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.app_settings_rail_alignment_label),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val isHorizontal = railPosition == RailPosition.TOP || railPosition == RailPosition.BOTTOM
                    SettingsSegmentedControl(
                        options = listOf(
                            RailAlignment.START to stringResource(
                                if (isHorizontal) R.string.app_settings_rail_align_left else R.string.app_settings_rail_align_top,
                            ),
                            RailAlignment.CENTER to stringResource(R.string.app_settings_rail_align_center),
                            RailAlignment.END to stringResource(
                                if (isHorizontal) R.string.app_settings_rail_align_right else R.string.app_settings_rail_align_bottom,
                            ),
                        ),
                        selected = railAlignment,
                        onSelect = onSelectRailAlignment,
                        tagPrefix = "settings_rail_align",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            SettingsHairlineDivider()

            SettingsRowItem(
                icon = Icons.AutoMirrored.Rounded.ViewSidebar,
                title = stringResource(R.string.app_settings_rail_order),
                subtitle = stringResource(R.string.app_settings_rail_order_body),
                onClick = onCustomizeRailOrder,
                testTag = "settings_rail_order_button",
            ) {
                ActionPillLabel(label = stringResource(R.string.app_settings_action_customize))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DrivingSettingsSection(
    speedUnit: SpeedUnit,
    speedometerStyle: SpeedometerStyle,
    speedLimitValue: Int,
    speedLimitAlertSound: Boolean,
    autoShowNavCard: Boolean,
    showMapModule: Boolean,
    showPhoneNotifications: Boolean,
    journalEntryCount: Int,
    onSelectSpeedUnit: (SpeedUnit) -> Unit,
    onSelectSpeedometerStyle: (SpeedometerStyle) -> Unit,
    onSetSpeedLimit: (Int) -> Unit,
    onToggleSpeedLimitAlertSound: (Boolean) -> Unit,
    onToggleAutoShowNavCard: (Boolean) -> Unit,
    onToggleShowMapModule: (Boolean) -> Unit,
    onToggleShowPhoneNotifications: (Boolean) -> Unit,
    onOpenJournal: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val unitLabel = stringResource(
        if (speedUnit == SpeedUnit.KMH) R.string.unit_kmh else R.string.unit_mph,
    )
    val maxLimit = if (speedUnit == SpeedUnit.KMH) 220 else 140
    val minStep = if (speedUnit == SpeedUnit.KMH) 30 else 20
    val cautionOffset = if (speedUnit == SpeedUnit.KMH) 20 else 12
    val presets = remember(speedUnit) {
        if (speedUnit == SpeedUnit.KMH) listOf(0, 50, 70, 90, 110, 130)
        else listOf(0, 30, 45, 55, 65, 75)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroupCard(
            title = stringResource(R.string.app_settings_speedometer_style),
            description = stringResource(R.string.app_settings_speedometer_style_desc),
        ) {
            SpeedometerStyleGallery(
                selectedStyle = speedometerStyle,
                onSelectStyle = onSelectSpeedometerStyle,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            )
        }

        // Stacked full-width Speed Unit card (avoids blank space beneath the selector)
        SettingsGroupCard(
            title = stringResource(R.string.app_settings_speed_unit),
            description = stringResource(R.string.app_settings_speed_unit_desc),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                SettingsSegmentedControl(
                    options = listOf(
                        SpeedUnit.KMH to stringResource(R.string.unit_kmh),
                        SpeedUnit.MPH to stringResource(R.string.unit_mph),
                    ),
                    selected = speedUnit,
                    onSelect = onSelectSpeedUnit,
                    tagPrefix = "settings_speed_unit",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Full-width Speed Limit Alert card with numeric scale under 3-zone bar & Speed Limit Chime inside
        SettingsGroupCard(
            title = stringResource(R.string.app_settings_speed_limit),
            description = stringResource(R.string.app_settings_speed_limit_desc),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        SpeedLimitSignPreview(
                            limitValue = speedLimitValue,
                            unitLabel = unitLabel,
                            onClick = { if (speedLimitValue > 0) onSetSpeedLimit(0) },
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (speedLimitValue > 0) {
                                    stringResource(
                                        R.string.app_settings_speed_limit_value,
                                        speedLimitValue,
                                        unitLabel,
                                    )
                                } else {
                                    stringResource(R.string.app_settings_speed_limit_off)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TabularFigures,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (speedLimitValue > 0) {
                                    stringResource(R.string.cd_speed_limit_reset)
                                } else {
                                    stringResource(R.string.app_settings_speed_presets)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(50))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                val next = when {
                                    speedLimitValue <= 0 -> 0
                                    speedLimitValue <= minStep -> 0
                                    else -> speedLimitValue - 5
                                }
                                onSetSpeedLimit(next)
                            },
                            enabled = speedLimitValue > 0,
                            modifier = Modifier.testTag("settings_speed_limit_decrease"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.cd_speed_limit_decrease),
                                tint = if (speedLimitValue > 0) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                },
                            )
                        }

                        Text(
                            text = if (speedLimitValue > 0) speedLimitValue.toString()
                            else stringResource(R.string.app_settings_speed_limit_off),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = if (speedLimitValue > 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = 40.dp),
                        )

                        IconButton(
                            onClick = {
                                val next = when {
                                    speedLimitValue <= 0 -> if (speedUnit == SpeedUnit.KMH) 60 else 40
                                    else -> (speedLimitValue + 5).coerceAtMost(maxLimit)
                                }
                                onSetSpeedLimit(next)
                            },
                            enabled = speedLimitValue < maxLimit,
                            modifier = Modifier.testTag("settings_speed_limit_increase"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_speed_limit_increase),
                                tint = if (speedLimitValue < maxLimit) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                },
                            )
                        }
                    }
                }

                // 3-zone visual alert indicator bar with numeric scale labels underneath
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.4f)
                                .fillMaxSize()
                                .background(autoColors.gaugeGlow.copy(alpha = if (speedLimitValue > 0) 0.7f else 0.25f)),
                        )
                        Box(
                            modifier = Modifier
                                .weight(0.75f)
                                .fillMaxSize()
                                .background(autoColors.speedCaution.copy(alpha = if (speedLimitValue > 0) 0.9f else 0.25f)),
                        )
                        Box(
                            modifier = Modifier
                                .weight(0.65f)
                                .fillMaxSize()
                                .background(autoColors.speedWarning.copy(alpha = if (speedLimitValue > 0) 0.95f else 0.25f)),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val cautionStart = (speedLimitValue - cautionOffset).coerceAtLeast(0)
                        val zoneLabelStyle = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = DisplayFontFamily,
                            fontFeatureSettings = TabularFigures,
                            fontSize = 10.sp,
                        )
                        if (speedLimitValue > 0) {
                            Text(
                                text = "0",
                                style = zoneLabelStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "$cautionStart",
                                style = zoneLabelStyle,
                                color = autoColors.speedCaution,
                            )
                            Text(
                                text = "$speedLimitValue $unitLabel",
                                style = zoneLabelStyle.copy(fontWeight = FontWeight.SemiBold),
                                color = autoColors.speedWarning,
                            )
                            Text(
                                text = "$speedLimitValue+",
                                style = zoneLabelStyle,
                                color = autoColors.speedWarning.copy(alpha = 0.85f),
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.app_settings_driving_zone_normal),
                                style = zoneLabelStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.app_settings_driving_zone_caution),
                                style = zoneLabelStyle,
                                color = autoColors.speedCaution.copy(alpha = 0.7f),
                            )
                            Text(
                                text = stringResource(R.string.app_settings_driving_zone_over),
                                style = zoneLabelStyle,
                                color = autoColors.speedWarning.copy(alpha = 0.7f),
                            )
                        }
                    }
                }

                // Hint inside Speed Limit Alert card
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(
                            if (speedUnit == SpeedUnit.KMH) R.string.app_settings_speed_limit_hint
                            else R.string.app_settings_speed_limit_hint_mph,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                SettingsHairlineDivider()

                // Quick Presets directly under Speed Limit Alert
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.app_settings_speed_presets),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presets.forEach { preset ->
                            val isSelected = speedLimitValue == preset
                            val label = if (preset == 0) {
                                stringResource(R.string.app_settings_speed_limit_off)
                            } else {
                                "$preset $unitLabel"
                            }
                            val isPerfMode = DriveDeckTheme.isPerformanceMode
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface,
                                animationSpec = tween(if (isPerfMode) 0 else 150),
                                label = "preset_bg",
                            )
                            val interaction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .widthIn(min = 68.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = ripple(bounded = true),
                                        onClick = { onSetSpeedLimit(preset) },
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontFeatureSettings = TabularFigures,
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            SettingsHairlineDivider()

            // Speed Limit Chime moved directly under Speed Limit Alert section
            SettingsRowItem(
                icon = if (speedLimitAlertSound) Icons.Rounded.VolumeUp else Icons.Rounded.NotificationsOff,
                title = stringResource(R.string.app_settings_speed_limit_sound),
                subtitle = stringResource(R.string.app_settings_speed_limit_sound_body),
            ) {
                Switch(
                    checked = speedLimitAlertSound,
                    onCheckedChange = onToggleSpeedLimitAlertSound,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_speed_limit_sound_switch"),
                )
            }
        }

        // Trip & Navigation Automations
        SettingsGroupCard(title = stringResource(R.string.app_settings_section_trip_nav)) {
            SettingsRowItem(
                icon = Icons.Rounded.Navigation,
                title = stringResource(R.string.app_settings_auto_show_nav),
                subtitle = stringResource(R.string.app_settings_auto_show_nav_body),
            ) {
                Switch(
                    checked = autoShowNavCard,
                    onCheckedChange = onToggleAutoShowNavCard,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_auto_show_nav_switch"),
                )
            }

            SettingsHairlineDivider()

            SettingsRowItem(
                icon = Icons.Rounded.Map,
                title = stringResource(R.string.app_settings_show_map_module),
                subtitle = stringResource(R.string.app_settings_show_map_module_body),
            ) {
                Switch(
                    checked = showMapModule,
                    onCheckedChange = onToggleShowMapModule,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_show_map_module_switch"),
                )
            }

            SettingsHairlineDivider()

            SettingsRowItem(
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(R.string.app_settings_phone_notifications),
                subtitle = stringResource(R.string.app_settings_phone_notifications_body),
            ) {
                Switch(
                    checked = showPhoneNotifications,
                    onCheckedChange = onToggleShowPhoneNotifications,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_phone_notifications_switch"),
                )
            }

            SettingsHairlineDivider()

            SettingsRowItem(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                title = stringResource(R.string.app_settings_drive_journal),
                subtitle = if (journalEntryCount == 1) {
                    stringResource(R.string.app_settings_drive_journal_count_single)
                } else {
                    stringResource(R.string.app_settings_drive_journal_count, journalEntryCount)
                },
                onClick = onOpenJournal,
                testTag = "settings_open_journal_button",
            ) {
                ActionPillLabel(label = stringResource(R.string.app_settings_action_open))
            }
        }
    }
}

@Composable
internal fun MediaSettingsSection(
    visualizerStyle: VisualizerStyle,
    visualizerIdleMode: Boolean,
    visualizerIntensity: Float,
    visualizerScale: Float,
    visualizerColorMode: VisualizerColorMode,
    visualizerManualColorArgb: Long,
    visualizerCaptureStatus: VisualizerCaptureStatus,
    btAutoPlay: Boolean,
    autoPlayOnStart: Boolean,
    autoWakePlayer: Boolean,
    hasNotificationAccess: Boolean,
    showMediaSeekBar: Boolean,
    showMediaShuffle: Boolean,
    showMediaPrevious: Boolean,
    showMediaRewind10: Boolean,
    showMediaForward10: Boolean,
    showMediaNext: Boolean,
    showMediaRepeat: Boolean,
    showMediaEqButton: Boolean,
    localFadeOnPlayPause: Boolean,
    localCrossfadeSeconds: Int,
    onSelectVisualizerStyle: (VisualizerStyle) -> Unit,
    onToggleVisualizerIdleMode: (Boolean) -> Unit,
    onChangeVisualizerIntensity: (Float) -> Unit,
    onChangeVisualizerScale: (Float) -> Unit,
    onSelectVisualizerColorMode: (VisualizerColorMode) -> Unit,
    onSelectVisualizerManualColor: (Long) -> Unit,
    onToggleBtAutoPlay: (Boolean) -> Unit,
    onToggleAutoPlayOnStart: (Boolean) -> Unit,
    onToggleAutoWakePlayer: (Boolean) -> Unit,
    onToggleShowMediaSeekBar: (Boolean) -> Unit,
    onToggleShowMediaShuffle: (Boolean) -> Unit,
    onToggleShowMediaPrevious: (Boolean) -> Unit,
    onToggleShowMediaRewind10: (Boolean) -> Unit,
    onToggleShowMediaForward10: (Boolean) -> Unit,
    onToggleShowMediaNext: (Boolean) -> Unit,
    onToggleShowMediaRepeat: (Boolean) -> Unit,
    onToggleShowMediaEqButton: (Boolean) -> Unit,
    onToggleLocalFadeOnPlayPause: (Boolean) -> Unit,
    onSelectLocalCrossfadeSeconds: (Int) -> Unit,
    onOpenMusicPanel: () -> Unit,
    onRescanLocalMusic: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestAudioPermission: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val silkLabel = stringResource(R.string.visualizer_style_silk)
    val prismLabel = stringResource(R.string.visualizer_style_prism)
    val barsLabel = stringResource(R.string.visualizer_style_bars)
    val haloLabel = stringResource(R.string.visualizer_style_halo)
    val pulseLabel = stringResource(R.string.visualizer_style_pulse)
    val dotsLabel = stringResource(R.string.visualizer_style_dots)
    val options = remember(silkLabel, prismLabel, barsLabel, haloLabel, pulseLabel, dotsLabel) {
        listOf(
            VisualizerStyle.SILK_WAVES to silkLabel,
            VisualizerStyle.PRISM_RGB to prismLabel,
            VisualizerStyle.RADIAL_BARS to barsLabel,
            VisualizerStyle.AMBIENT_GLOW to haloLabel,
            VisualizerStyle.DUAL_PULSE to pulseLabel,
            VisualizerStyle.SPECTRUM_DOTS to dotsLabel,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroupCard(
            title = stringResource(R.string.app_settings_visualizer),
            description = stringResource(R.string.app_settings_visualizer_body),
        ) {
            // 2 rows x 3 cols grid for all 6 visualizer styles
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                options.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { (style, label) ->
                            VisualizerShowcaseTile(
                                style = style,
                                label = label,
                                isSelected = style == visualizerStyle,
                                onClick = { onSelectVisualizerStyle(style) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            SettingsHairlineDivider()

            // Live audio spectrum status + intensity slider + Ambient Glow/Pulse color mode
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Capture status badge
                val (statusTextRes, statusTint) = when (visualizerCaptureStatus) {
                    VisualizerCaptureStatus.ACTIVE -> R.string.visualizer_status_active to autoColors.statusSuccess
                    VisualizerCaptureStatus.PERMISSION_NEEDED -> R.string.visualizer_status_permission to autoColors.statusWarning
                    VisualizerCaptureStatus.UNAVAILABLE -> R.string.visualizer_status_unavailable to MaterialTheme.colorScheme.onSurfaceVariant
                    VisualizerCaptureStatus.IDLE -> R.string.visualizer_status_idle to MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(statusTint.copy(alpha = 0.12f))
                        .border(1.dp, statusTint.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("settings_visualizer_capture_status"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusTint),
                    )
                    Text(
                        text = stringResource(statusTextRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (visualizerCaptureStatus == VisualizerCaptureStatus.PERMISSION_NEEDED) {
                        TextButton(
                            onClick = onRequestAudioPermission,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_visualizer_grant_mic_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.cd_request_audio_permission),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.app_settings_visualizer_grant_mic),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }

                // Idle Mode Active/Deactivated button; when deactivated, reveal Visualizer Intensity slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.app_settings_visualizer_idle_mode),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.app_settings_visualizer_idle_mode_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SettingsSegmentedControl(
                        options = listOf(
                            true to stringResource(R.string.app_settings_visualizer_idle_active),
                            false to stringResource(R.string.app_settings_visualizer_idle_inactive),
                        ),
                        selected = visualizerIdleMode,
                        onSelect = onToggleVisualizerIdleMode,
                        tagPrefix = "settings_visualizer_idle_mode",
                        modifier = Modifier.width(204.dp),
                    )
                }

                // Show Visualizer Intensity slider when Idle Mode is deactivated
                if (!visualizerIdleMode) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val percent = (visualizerIntensity * 100f).roundToInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.app_settings_visualizer_intensity),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TabularFigures,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("settings_visualizer_intensity_value"),
                            )
                        }
                        Slider(
                            value = visualizerIntensity,
                            onValueChange = onChangeVisualizerIntensity,
                            valueRange = LauncherPreferences.MIN_VISUALIZER_INTENSITY..LauncherPreferences.MAX_VISUALIZER_INTENSITY,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                            modifier = Modifier.testTag("settings_visualizer_intensity_slider"),
                        )
                    }
                }

                // Visualizer size slider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val sizePercent = (visualizerScale * 100f).roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.app_settings_visualizer_size),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "$sizePercent%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("settings_visualizer_size_value"),
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_settings_visualizer_size_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = visualizerScale,
                        onValueChange = onChangeVisualizerScale,
                        valueRange = LauncherPreferences.MIN_VISUALIZER_SCALE..LauncherPreferences.MAX_VISUALIZER_SCALE,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                        modifier = Modifier.testTag("settings_visualizer_size_slider"),
                    )
                }

                SettingsHairlineDivider()

                // Ambient Glow & Pulse Rings color mode (Auto by artwork / Manual swatch)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.app_settings_visualizer_color_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.app_settings_visualizer_color_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SettingsSegmentedControl(
                        options = listOf(
                            VisualizerColorMode.AUTO to stringResource(R.string.app_settings_visualizer_color_auto),
                            VisualizerColorMode.MANUAL to stringResource(R.string.app_settings_visualizer_color_manual),
                        ),
                        selected = visualizerColorMode,
                        onSelect = onSelectVisualizerColorMode,
                        tagPrefix = "settings_vis_color_mode",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (visualizerColorMode == VisualizerColorMode.MANUAL) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LauncherPreferences.VISUALIZER_COLOR_SWATCHES.forEach { argb ->
                                val selected = argb == visualizerManualColorArgb
                                val swatchColor = Color(argb.toInt())
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onSelectVisualizerManualColor(argb) }
                                        .testTag("settings_vis_color_swatch_${argb.toString(16)}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (selected) 34.dp else 28.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else autoColors.overlayBorder,
                                                shape = CircleShape,
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SettingsGroupCard(
            title = stringResource(R.string.app_settings_local_player_section),
            description = stringResource(R.string.app_settings_local_player_body),
        ) {
            SettingsRowItem(
                icon = Icons.Rounded.LibraryMusic,
                title = stringResource(R.string.music_panel_title),
                subtitle = stringResource(R.string.app_settings_local_open_panel),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onRescanLocalMusic,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_local_music_rescan_button"),
                    ) {
                        Text(stringResource(R.string.app_settings_local_rescan))
                    }
                    Button(
                        onClick = onOpenMusicPanel,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_local_music_open_panel_button"),
                    ) {
                        Text(stringResource(R.string.app_settings_action_open))
                    }
                }
            }
            SettingsHairlineDivider()
            SettingsRowItem(
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.app_settings_local_fade_title),
                subtitle = stringResource(R.string.app_settings_local_fade_body),
            ) {
                Switch(
                    checked = localFadeOnPlayPause,
                    onCheckedChange = onToggleLocalFadeOnPlayPause,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_local_fade_switch"),
                )
            }
            SettingsHairlineDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_settings_local_crossfade_title),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.app_settings_local_crossfade_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val offLabel = stringResource(R.string.app_settings_local_crossfade_off)
                SettingsSegmentedControl(
                    options = listOf(
                        0 to offLabel,
                        2 to stringResource(R.string.app_settings_local_crossfade_sec, 2),
                        4 to stringResource(R.string.app_settings_local_crossfade_sec, 4),
                        6 to stringResource(R.string.app_settings_local_crossfade_sec, 6),
                    ),
                    selected = localCrossfadeSeconds,
                    onSelect = onSelectLocalCrossfadeSeconds,
                    tagPrefix = "settings_local_crossfade",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        val statusColor = if (hasNotificationAccess) autoColors.statusSuccess else autoColors.statusWarning
        val shape = RoundedCornerShape(18.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(statusColor.copy(alpha = if (autoColors.isDark) 0.13f else 0.10f))
                .border(1.dp, statusColor.copy(alpha = 0.36f), shape)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(statusColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (hasNotificationAccess) Icons.Rounded.CheckCircle else Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_settings_media_access),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(
                        if (hasNotificationAccess) R.string.app_settings_media_status_ok_body
                        else R.string.app_settings_media_status_missing_body,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (hasNotificationAccess) MaterialTheme.colorScheme.surface else statusColor)
                    .border(
                        width = 1.dp,
                        color = if (hasNotificationAccess) autoColors.cardBorder else statusColor,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true),
                        onClick = onOpenNotificationAccess,
                    )
                    .padding(horizontal = 16.dp)
                    .testTag("settings_media_access_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (hasNotificationAccess) R.string.app_settings_action_open
                        else R.string.app_settings_action_grant,
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (hasNotificationAccess) MaterialTheme.colorScheme.onSurface else PureObsidian,
                )
            }
        }

        SettingsGroupCard(title = stringResource(R.string.app_settings_section_playback)) {
            SettingsRowItem(
                icon = Icons.Rounded.PlayArrow,
                title = stringResource(R.string.app_settings_auto_play_start),
                subtitle = stringResource(R.string.app_settings_auto_play_start_body),
            ) {
                Switch(
                    checked = autoPlayOnStart,
                    onCheckedChange = onToggleAutoPlayOnStart,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_auto_play_start_switch"),
                )
            }
            SettingsHairlineDivider()
            SettingsRowItem(
                icon = Icons.Rounded.BluetoothAudio,
                title = stringResource(R.string.app_settings_bt_auto_play),
                subtitle = stringResource(R.string.app_settings_bt_auto_play_body),
            ) {
                Switch(
                    checked = btAutoPlay,
                    onCheckedChange = onToggleBtAutoPlay,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_bt_auto_play_switch"),
                )
            }
            SettingsHairlineDivider()
            SettingsRowItem(
                icon = Icons.Rounded.RestartAlt,
                title = stringResource(R.string.app_settings_auto_wake_player),
                subtitle = stringResource(R.string.app_settings_auto_wake_player_body),
            ) {
                Switch(
                    checked = autoWakePlayer,
                    onCheckedChange = onToggleAutoWakePlayer,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_auto_wake_player_switch"),
                )
            }
        }

        SettingsGroupCard(
            title = stringResource(R.string.app_settings_section_player_controls),
            description = stringResource(R.string.app_settings_section_player_controls_body),
        ) {
            val controlItems = listOf(
                Triple(Icons.Rounded.LinearScale, R.string.app_settings_ctrl_seekbar, showMediaSeekBar to onToggleShowMediaSeekBar) to "settings_ctrl_seekbar_switch",
                Triple(Icons.Rounded.Shuffle, R.string.app_settings_ctrl_shuffle, showMediaShuffle to onToggleShowMediaShuffle) to "settings_ctrl_shuffle_switch",
                Triple(Icons.Rounded.SkipPrevious, R.string.app_settings_ctrl_previous, showMediaPrevious to onToggleShowMediaPrevious) to "settings_ctrl_previous_switch",
                Triple(Icons.Rounded.Replay10, R.string.app_settings_ctrl_rewind10, showMediaRewind10 to onToggleShowMediaRewind10) to "settings_ctrl_rewind10_switch",
                Triple(Icons.Rounded.Forward10, R.string.app_settings_ctrl_forward10, showMediaForward10 to onToggleShowMediaForward10) to "settings_ctrl_forward10_switch",
                Triple(Icons.Rounded.SkipNext, R.string.app_settings_ctrl_next, showMediaNext to onToggleShowMediaNext) to "settings_ctrl_next_switch",
                Triple(Icons.Rounded.Repeat, R.string.app_settings_ctrl_repeat, showMediaRepeat to onToggleShowMediaRepeat) to "settings_ctrl_repeat_switch",
                Triple(Icons.Rounded.Equalizer, R.string.app_settings_ctrl_eq, showMediaEqButton to onToggleShowMediaEqButton) to "settings_ctrl_eq_switch",
            )
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth >= 600.dp) {
                    val pairs = controlItems.chunked(2)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        pairs.forEachIndexed { rowIdx, pair ->
                            if (rowIdx > 0) SettingsHairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                            ) {
                                pair.forEachIndexed { colIdx, (triple, tag) ->
                                    val (icon, labelRes, stateAndCallback) = triple
                                    if (colIdx > 0) {
                                        Box(
                                            modifier = Modifier
                                                .padding(vertical = 12.dp)
                                                .fillMaxHeight()
                                                .width(1.dp)
                                                .background(autoColors.cardBorder),
                                        )
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        PlayerControlToggleRow(
                                            icon = icon,
                                            title = stringResource(labelRes),
                                            checked = stateAndCallback.first,
                                            onCheckedChange = stateAndCallback.second,
                                            testTag = tag,
                                        )
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        controlItems.forEachIndexed { idx, (triple, tag) ->
                            val (icon, labelRes, stateAndCallback) = triple
                            if (idx > 0) SettingsHairlineDivider()
                            PlayerControlToggleRow(
                                icon = icon,
                                title = stringResource(labelRes),
                                checked = stateAndCallback.first,
                                onCheckedChange = stateAndCallback.second,
                                testTag = tag,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared high-contrast Switch palette across all 6 cockpit themes in both light and dark modes
 * so OFF toggles stay clearly readable and tappable instead of blending into the card background.
 */
@Composable
internal fun driveDeckSwitchColors(): SwitchColors {
    val scheme = MaterialTheme.colorScheme
    return SwitchDefaults.colors(
        checkedThumbColor = scheme.onPrimary,
        checkedTrackColor = scheme.primary,
        checkedBorderColor = scheme.primary,
        uncheckedThumbColor = lerp(scheme.onSurfaceVariant, scheme.onSurface, 0.35f),
        uncheckedTrackColor = lerp(scheme.surface, scheme.onSurface, 0.12f),
        uncheckedBorderColor = lerp(scheme.onSurfaceVariant, scheme.onSurface, 0.15f).copy(alpha = 0.75f),
        disabledCheckedThumbColor = scheme.onPrimary.copy(alpha = 0.55f),
        disabledCheckedTrackColor = scheme.primary.copy(alpha = 0.35f),
        disabledCheckedBorderColor = scheme.primary.copy(alpha = 0.35f),
        disabledUncheckedThumbColor = scheme.onSurfaceVariant.copy(alpha = 0.38f),
        disabledUncheckedTrackColor = scheme.surfaceVariant.copy(alpha = 0.45f),
        disabledUncheckedBorderColor = scheme.outline.copy(alpha = 0.4f),
    )
}

@Composable
private fun PlayerControlToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    SettingsRowItem(
        icon = icon,
        title = title,
        subtitle = null,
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
internal fun SystemSettingsSection(
    selectedNavigationApp: InstalledApp?,
    selectedDefaultMusicApp: InstalledApp?,
    selectedEqApp: InstalledApp?,
    selectedBluetoothPlayerApp: InstalledApp?,
    quickAppsCount: Int,
    launchOnBoot: Boolean,
    keepScreenOn: Boolean,
    showShamsiDate: Boolean,
    shamsiOnlyDate: Boolean = false,
    performanceMode: PerformanceMode,
    offlineCities: List<com.example.system.OfflineCityPack>,
    offlineWeatherCache: com.example.system.OfflineWeatherCache,
    autoCachedStreetCount: Int,
    offlineDownloadState: com.example.system.OfflineDownloadState,
    tilePrefetchState: com.example.navigation.OsmTilePrefetchState,
    use24HourClock: Boolean,
    onToggleLaunchOnBoot: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleShowShamsiDate: (Boolean) -> Unit,
    onToggleShamsiOnlyDate: (Boolean) -> Unit = {},
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onChangeNavigationApp: () -> Unit,
    onChangeDefaultMusicApp: () -> Unit,
    onChangeEqApp: () -> Unit,
    onChangeBluetoothPlayerApp: () -> Unit,
    onManageQuickApps: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onSelectOfflineRadius: (Int) -> Unit,
    onDownloadOfflineArea: () -> Unit,
    onPrecacheAreaTiles: () -> Unit,
    onCancelTilePrefetch: () -> Unit,
    onRefreshOfflineCity: (String) -> Unit,
    onDeleteOfflineCity: (String) -> Unit,
    onClearAutoCachedStreets: () -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onResetSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Compact Default Apps row (4-across on wide screens, 2x2 on narrow)
        SettingsGroupCard(title = stringResource(R.string.app_settings_section_default_apps)) {
            val defaultAppItems = listOf(
                Triple(
                    Icons.Rounded.Navigation,
                    R.string.app_settings_navigation_short,
                    selectedNavigationApp,
                ) to ("settings_change_nav_app_button" to onChangeNavigationApp),
                Triple(
                    Icons.Rounded.LibraryMusic,
                    R.string.app_settings_music_app_short,
                    selectedDefaultMusicApp,
                ) to ("settings_change_music_app_button" to onChangeDefaultMusicApp),
                Triple(
                    Icons.Rounded.Equalizer,
                    R.string.app_settings_eq_app_short,
                    selectedEqApp,
                ) to ("settings_change_eq_app_button" to onChangeEqApp),
                Triple(
                    Icons.Rounded.BluetoothAudio,
                    R.string.app_settings_bt_player_app_short,
                    selectedBluetoothPlayerApp,
                ) to ("settings_change_bt_player_app_button" to onChangeBluetoothPlayerApp),
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                if (maxWidth >= 520.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        defaultAppItems.forEach { (triple, action) ->
                            DefaultAppCompactTile(
                                fallbackIcon = triple.first,
                                label = stringResource(triple.second),
                                selectedApp = triple.third,
                                testTag = action.first,
                                onClick = action.second,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        defaultAppItems.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                row.forEach { (triple, action) ->
                                    DefaultAppCompactTile(
                                        fallbackIcon = triple.first,
                                        label = stringResource(triple.second),
                                        selectedApp = triple.third,
                                        testTag = action.first,
                                        onClick = action.second,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SettingsGroupCard(title = stringResource(R.string.app_settings_section_home_device)) {
            SettingsRowItem(
                icon = Icons.Rounded.Apps,
                title = stringResource(R.string.app_settings_quick_apps),
                subtitle = stringResource(R.string.app_settings_quick_apps_count, quickAppsCount),
                onClick = onManageQuickApps,
                testTag = "settings_manage_quick_apps_button",
            ) {
                ActionPillLabel(label = stringResource(R.string.app_settings_action_manage))
            }

            SettingsHairlineDivider()

            SettingsRowItem(
                icon = Icons.Rounded.Home,
                title = stringResource(R.string.app_settings_default_launcher),
                subtitle = stringResource(R.string.app_settings_default_launcher_body),
                onClick = onOpenDefaultLauncherSettings,
                testTag = "settings_default_launcher_button",
            ) {
                ActionPillLabel(label = stringResource(R.string.app_settings_action_open))
            }

            SettingsHairlineDivider()

            SettingsRowItem(
                icon = Icons.Rounded.PowerSettingsNew,
                title = stringResource(R.string.app_settings_launch_on_boot),
                subtitle = stringResource(R.string.app_settings_launch_on_boot_body),
            ) {
                Switch(
                    checked = launchOnBoot,
                    onCheckedChange = onToggleLaunchOnBoot,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_launch_on_boot_switch"),
                )
            }

            SettingsHairlineDivider()

            SettingsRowItem(
                icon = Icons.Rounded.ScreenLockPortrait,
                title = stringResource(R.string.app_settings_keep_screen_on),
                subtitle = stringResource(R.string.app_settings_keep_screen_on_body),
            ) {
                Switch(
                    checked = keepScreenOn,
                    onCheckedChange = onToggleKeepScreenOn,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_keep_screen_on_switch"),
                )
            }

            SettingsHairlineDivider()

            // Unified Shamsi date toggle controlling both status bar clock & Night Clock
            SettingsRowItem(
                icon = Icons.Rounded.CalendarMonth,
                title = stringResource(R.string.app_settings_shamsi_date),
                subtitle = stringResource(R.string.app_settings_shamsi_date_unified_body),
            ) {
                Switch(
                    checked = showShamsiDate,
                    onCheckedChange = onToggleShowShamsiDate,
                    colors = driveDeckSwitchColors(),
                    modifier = Modifier.testTag("settings_shamsi_date_switch"),
                )
            }

            androidx.compose.animation.AnimatedVisibility(visible = showShamsiDate) {
                Column {
                    SettingsHairlineDivider()
                    SettingsRowItem(
                        icon = Icons.Rounded.CalendarMonth,
                        title = stringResource(R.string.app_settings_shamsi_only),
                        subtitle = stringResource(R.string.app_settings_shamsi_only_body),
                    ) {
                        Switch(
                            checked = shamsiOnlyDate,
                            onCheckedChange = onToggleShamsiOnlyDate,
                            colors = driveDeckSwitchColors(),
                            modifier = Modifier.testTag("settings_shamsi_only_switch"),
                        )
                    }
                }
            }

            SettingsHairlineDivider()

            SettingsRowItem(
                icon = Icons.Rounded.SettingsApplications,
                title = stringResource(R.string.settings_menu_system),
                subtitle = stringResource(R.string.settings_menu_system_sub),
                onClick = onOpenSystemSettings,
                testTag = "settings_open_system_settings_button",
            ) {
                ActionPillLabel(label = stringResource(R.string.app_settings_action_open))
            }
        }

        // Performance Mode (moved from Display)
        SettingsGroupCard(
            title = stringResource(R.string.app_settings_performance_mode),
            description = stringResource(R.string.app_settings_performance_mode_desc),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                SettingsSegmentedControl(
                    options = listOf(
                        PerformanceMode.AUTO to stringResource(R.string.app_settings_performance_auto),
                        PerformanceMode.ON to stringResource(R.string.app_settings_performance_on),
                        PerformanceMode.OFF to stringResource(R.string.app_settings_performance_off),
                    ),
                    selected = performanceMode,
                    onSelect = onSelectPerformanceMode,
                    tagPrefix = "settings_performance_mode",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Offline Areas (moved from Driving)
        OfflineAreasCard(
            cityPacks = offlineCities,
            weatherCache = offlineWeatherCache,
            autoCachedStreetCount = autoCachedStreetCount,
            downloadState = offlineDownloadState,
            tilePrefetchState = tilePrefetchState,
            use24HourClock = use24HourClock,
            onSelectRadius = onSelectOfflineRadius,
            onDownloadCurrentArea = onDownloadOfflineArea,
            onPrecacheAreaTiles = onPrecacheAreaTiles,
            onCancelTilePrefetch = onCancelTilePrefetch,
            onRefreshCity = onRefreshOfflineCity,
            onDeleteCity = onDeleteOfflineCity,
            onClearAutoCachedStreets = onClearAutoCachedStreets,
        )

        SettingsBackupCard(
            onExportSettings = onExportSettings,
            onImportSettings = onImportSettings,
            onResetSettings = onResetSettings,
        )
    }
}

@Composable
private fun DefaultAppCompactTile(
    fallbackIcon: ImageVector,
    label: String,
    selectedApp: InstalledApp?,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, autoColors.cardBorder, shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (selectedApp?.icon != null) {
            Image(
                bitmap = selectedApp.icon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = selectedApp?.label ?: stringResource(R.string.app_settings_action_change),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selectedApp != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun DiagnosticPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SettingsGroupCard(
    title: String? = null,
    description: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val cardShape = RoundedCornerShape(autoColors.cardSmallCornerRadius.coerceIn(12.dp, 20.dp))

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        if (!title.isNullOrBlank()) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant.copy(
                        alpha = if (autoColors.isDark) 0.34f else 0.45f,
                    ),
                )
                .border(1.dp, autoColors.cardBorder, cardShape),
            content = content,
        )
    }
}

@Composable
internal fun SettingsHairlineDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 68.dp, end = 16.dp),
        thickness = 1.dp,
        color = DriveDeckTheme.colors.cardBorder,
    )
}

@Composable
internal fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    leadingAppIcon: InstalledApp? = null,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    trailing: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val rowModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 64.dp)
        .let { base ->
            if (onClick != null) {
                base.clickable(
                    interactionSource = interaction,
                    indication = ripple(bounded = true),
                    onClick = onClick,
                )
            } else {
                base
            }
        }
        .let { base -> if (testTag != null) base.testTag(testTag) else base }
        .padding(horizontal = 16.dp, vertical = 11.dp)

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (leadingAppIcon?.icon != null) {
            Image(
                bitmap = leadingAppIcon.icon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        trailing()
    }
}

@Composable
internal fun ActionPillLabel(label: String) {
    val autoColors = DriveDeckTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(50))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun SpeedLimitSignPreview(
    limitValue: Int,
    unitLabel: String,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val isActive = limitValue > 0
    val interaction = remember { MutableInteractionSource() }
    val ringColor = if (isActive) autoColors.speedWarning else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Box(
        modifier = Modifier
            .size(62.dp)
            .clip(CircleShape)
            .background(
                if (isActive) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                enabled = isActive,
                onClick = onClick,
            )
            .testTag("settings_speed_limit_value"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = if (isActive) 5.dp.toPx() else 2.dp.toPx()
            val radius = (size.minDimension - strokePx) / 2f
            if (isActive) {
                drawCircle(
                    color = autoColors.speedWarning.copy(alpha = 0.16f),
                    radius = radius + 2.dp.toPx(),
                )
            }
            drawCircle(
                color = ringColor,
                radius = radius,
                style = if (isActive) Stroke(width = strokePx)
                else Stroke(
                    width = strokePx,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                ),
            )
        }

        if (isActive) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = limitValue.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        fontFeatureSettings = TabularFigures,
                        lineHeight = 18.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun VisualizerShowcaseTile(
    style: VisualizerStyle,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val tileShape = RoundedCornerShape(16.dp)
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
        animationSpec = tween(if (isPerfMode) 0 else 160),
        label = "viz_border",
    )
    val interaction = remember { MutableInteractionSource() }
    val cd = stringResource(R.string.cd_select_visualizer_style, label)

    Column(
        modifier = modifier
            .heightIn(min = 112.dp)
            .clip(tileShape)
            .background(
                if (isSelected) {
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
                            MaterialTheme.colorScheme.surface,
                        ),
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = if (autoColors.isDark) 0.72f else 0.94f),
                            MaterialTheme.colorScheme.surface.copy(alpha = if (autoColors.isDark) 0.62f else 0.90f),
                        ),
                    )
                },
            )
            .border(width = if (isSelected) 2.dp else 1.dp, color = borderColor, shape = tileShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .testTag("settings_visualizer_${style.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.background.copy(alpha = if (autoColors.isDark) 0.65f else 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            VisualizerStylePreview(
                style = style,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(17.dp)
                        .background(MaterialTheme.colorScheme.surface, CircleShape),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (isSelected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun <T> SettingsSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                animationSpec = tween(if (isPerfMode) 0 else 150),
                label = "seg_bg",
            )
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true),
                        onClick = { onSelect(value) },
                    )
                    .padding(horizontal = 16.dp)
                    .testTag("${tagPrefix}_${value.toString().lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
