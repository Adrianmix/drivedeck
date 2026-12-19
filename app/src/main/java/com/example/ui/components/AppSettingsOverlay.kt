package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.SpeedUnit
import com.example.data.ThemeMode
import com.example.data.VisualizerStyle
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme

@Composable
fun AppSettingsOverlay(
    themeMode: ThemeMode,
    speedUnit: SpeedUnit,
    speedLimitValue: Int,
    visualizerStyle: VisualizerStyle,
    fullscreenEnabled: Boolean,
    selectedNavigationApp: InstalledApp?,
    quickAppsCount: Int,
    hasNotificationAccess: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectSpeedUnit: (SpeedUnit) -> Unit,
    onSetSpeedLimit: (Int) -> Unit,
    onSelectVisualizerStyle: (VisualizerStyle) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onCustomizeRailOrder: () -> Unit,
    onChangeNavigationApp: () -> Unit,
    onManageQuickApps: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true, onBack = onDismiss)

    val autoColors = DriveDeckTheme.colors
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val panelShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(autoColors.drawerScrim.copy(alpha = 0.85f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onDismiss,
            )
            .padding(18.dp)
            .testTag("app_settings_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .clip(panelShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, autoColors.cardBorder, panelShape)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(R.string.app_settings_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("app_settings_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_app_settings),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Theme selector
                SettingsCardRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.app_settings_theme_label),
                    subtitle = null,
                ) {
                    SegmentedChoiceRow(
                        options = listOf(
                            ThemeMode.SYSTEM to stringResource(R.string.theme_label_auto),
                            ThemeMode.LIGHT to stringResource(R.string.theme_label_light),
                            ThemeMode.DARK to stringResource(R.string.theme_label_dark),
                        ),
                        selected = themeMode,
                        onSelect = onSelectThemeMode,
                        tagPrefix = "settings_theme",
                    )
                }

                // Speed unit selector
                SettingsCardRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.app_settings_speed_unit),
                    subtitle = null,
                ) {
                    SegmentedChoiceRow(
                        options = listOf(
                            SpeedUnit.KMH to stringResource(R.string.unit_kmh),
                            SpeedUnit.MPH to stringResource(R.string.unit_mph),
                        ),
                        selected = speedUnit,
                        onSelect = onSelectSpeedUnit,
                        tagPrefix = "settings_speed_unit",
                    )
                }

                // Speed limit alert stepper
                val unitLabel = stringResource(
                    if (speedUnit == SpeedUnit.KMH) R.string.unit_kmh else R.string.unit_mph,
                )
                SettingsCardRow(
                    icon = Icons.Rounded.WarningAmber,
                    title = stringResource(R.string.app_settings_speed_limit),
                    subtitle = if (speedLimitValue > 0) {
                        stringResource(R.string.app_settings_speed_limit_value, speedLimitValue, unitLabel)
                    } else {
                        stringResource(R.string.app_settings_speed_limit_off)
                    },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(
                            onClick = {
                                val minStep = if (speedUnit == SpeedUnit.KMH) 30 else 20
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

                        TextButton(
                            onClick = { if (speedLimitValue > 0) onSetSpeedLimit(0) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_speed_limit_value"),
                        ) {
                            Text(
                                text = if (speedLimitValue > 0) {
                                    speedLimitValue.toString()
                                } else {
                                    stringResource(R.string.app_settings_speed_limit_off)
                                },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (speedLimitValue > 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }

                        val maxLimit = if (speedUnit == SpeedUnit.KMH) 220 else 140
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

                // Visualizer style picker (5 selectable models with mini previews)
                VisualizerStylePickerCard(
                    selected = visualizerStyle,
                    onSelect = onSelectVisualizerStyle,
                )

                // Fullscreen mode toggle
                SettingsCardRow(
                    icon = Icons.Rounded.Fullscreen,
                    title = stringResource(R.string.app_settings_fullscreen),
                    subtitle = stringResource(R.string.app_settings_fullscreen_body),
                ) {
                    Switch(
                        checked = fullscreenEnabled,
                        onCheckedChange = onToggleFullscreen,
                        modifier = Modifier.testTag("settings_fullscreen_switch"),
                    )
                }

                // Left sidebar buttons order
                SettingsCardRow(
                    icon = Icons.Rounded.ViewSidebar,
                    title = stringResource(R.string.app_settings_rail_order),
                    subtitle = stringResource(R.string.app_settings_rail_order_body),
                ) {
                    TextButton(
                        onClick = onCustomizeRailOrder,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_rail_order_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.app_settings_action_customize),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 2.dp),
                    thickness = 1.dp,
                    color = autoColors.railDivider.copy(alpha = 0.5f),
                )

                // Default navigation app
                SettingsCardRow(
                    icon = Icons.Rounded.Navigation,
                    leadingAppIcon = selectedNavigationApp,
                    title = stringResource(R.string.app_settings_navigation),
                    subtitle = selectedNavigationApp?.label ?: stringResource(R.string.app_settings_navigation_none),
                ) {
                    TextButton(
                        onClick = onChangeNavigationApp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_change_nav_app_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.app_settings_action_change),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }

                // Quick apps manager
                SettingsCardRow(
                    icon = Icons.Rounded.Apps,
                    title = stringResource(R.string.app_settings_quick_apps),
                    subtitle = stringResource(R.string.app_settings_quick_apps_count, quickAppsCount),
                ) {
                    TextButton(
                        onClick = onManageQuickApps,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_manage_quick_apps_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.app_settings_action_manage),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }

                // Media listener access
                SettingsCardRow(
                    icon = Icons.Rounded.LibraryMusic,
                    title = stringResource(R.string.app_settings_media_access),
                    subtitle = stringResource(
                        if (hasNotificationAccess) R.string.app_settings_media_granted
                        else R.string.app_settings_media_missing,
                    ),
                    subtitleColor = if (hasNotificationAccess) {
                        autoColors.statusSuccess
                    } else {
                        autoColors.statusWarning
                    },
                ) {
                    TextButton(
                        onClick = onOpenNotificationAccess,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_media_access_button"),
                    ) {
                        Text(
                            text = stringResource(
                                if (hasNotificationAccess) R.string.app_settings_action_open
                                else R.string.app_settings_action_grant,
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }

                // Default Home Launcher shortcut
                SettingsCardRow(
                    icon = Icons.Rounded.Home,
                    title = stringResource(R.string.app_settings_default_launcher),
                    subtitle = stringResource(R.string.app_settings_default_launcher_body),
                ) {
                    TextButton(
                        onClick = onOpenDefaultLauncherSettings,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_default_launcher_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.app_settings_action_open),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun SettingsCardRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    subtitleColor: androidx.compose.ui.graphics.Color? = null,
    leadingAppIcon: InstalledApp? = null,
    trailing: @Composable () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .border(1.dp, autoColors.cardBorder, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leadingAppIcon?.icon != null) {
            Image(
                bitmap = leadingAppIcon.icon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = subtitleColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        trailing()
    }
}

@Composable
private fun <T> SegmentedChoiceRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tagPrefix: String,
) {
    val autoColors = DriveDeckTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(50))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true),
                        onClick = { onSelect(value) },
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("${tagPrefix}_${value.toString().lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun VisualizerStylePickerCard(
    selected: VisualizerStyle,
    onSelect: (VisualizerStyle) -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val cardShape = RoundedCornerShape(16.dp)
    val silkLabel = stringResource(R.string.visualizer_style_silk)
    val prismLabel = stringResource(R.string.visualizer_style_prism)
    val barsLabel = stringResource(R.string.visualizer_style_bars)
    val haloLabel = stringResource(R.string.visualizer_style_halo)
    val pulseLabel = stringResource(R.string.visualizer_style_pulse)
    val options = remember(silkLabel, prismLabel, barsLabel, haloLabel, pulseLabel) {
        listOf(
            VisualizerStyle.SILK_WAVES to silkLabel,
            VisualizerStyle.PRISM_RGB to prismLabel,
            VisualizerStyle.RADIAL_BARS to barsLabel,
            VisualizerStyle.AMBIENT_GLOW to haloLabel,
            VisualizerStyle.DUAL_PULSE to pulseLabel,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .border(1.dp, autoColors.cardBorder, cardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_settings_visualizer),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.app_settings_visualizer_body),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            options.forEach { (style, label) ->
                val isSelected = style == selected
                val tileShape = RoundedCornerShape(14.dp)
                val interaction = remember { MutableInteractionSource() }
                val cd = stringResource(R.string.cd_select_visualizer_style, label)

                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .heightIn(min = 96.dp)
                        .clip(tileShape)
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                        )
                        .border(
                            width = if (isSelected) 1.75.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                autoColors.cardBorder
                            },
                            shape = tileShape,
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true),
                            onClick = { onSelect(style) },
                        )
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                        .semantics(mergeDescendants = true) { contentDescription = cd }
                        .testTag("settings_visualizer_${style.name.lowercase()}"),
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(16.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        VisualizerStylePreview(
                            style = style,
                            accentColor = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
