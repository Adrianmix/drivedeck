package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.RailButtonId
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import kotlin.math.roundToInt

@Composable
fun NavigationRailBar(
    buttonOrder: List<RailButtonId>,
    hiddenButtons: Set<RailButtonId>,
    isAppDrawerOpen: Boolean,
    isSettingsActive: Boolean,
    isNightClockOpen: Boolean,
    isVolumeOpen: Boolean,
    volume: Int,
    minVolume: Int,
    maxVolume: Int,
    isMuted: Boolean,
    onOpenNightClock: () -> Unit,
    onToggleAppDrawer: () -> Unit,
    onToggleSettingsMenu: () -> Unit,
    onReturnHome: () -> Unit,
    onOpenNavigation: () -> Unit,
    onOpenPhone: () -> Unit,
    onToggleVolume: () -> Unit,
    onReorderButtons: (List<RailButtonId>) -> Unit,
    onDragReorderStart: () -> Unit,
    modifier: Modifier = Modifier,
    railWidth: Dp = 78.dp,
) {
    val autoColors = DriveDeckTheme.colors
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val visibleOrder = remember(buttonOrder, hiddenButtons) {
        buttonOrder.filter { it !in hiddenButtons || it == RailButtonId.SETTINGS }
    }

    var displayedOrder by remember { mutableStateOf(visibleOrder) }
    var draggingId by remember { mutableStateOf<RailButtonId?>(null) }
    var dragFingerY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(visibleOrder) {
        if (draggingId == null) {
            displayedOrder = visibleOrder
        }
    }

    val latestOnReorder by rememberUpdatedState(onReorderButtons)
    val latestOnDragStart by rememberUpdatedState(onDragReorderStart)
    val latestButtonOrder by rememberUpdatedState(buttonOrder)
    val latestVisibleOrder by rememberUpdatedState(visibleOrder)

    BoxWithConstraints(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .background(autoColors.railBackground),
    ) {
        val ultraTight = maxHeight < 370.dp
        val tightHeight = maxHeight < 440.dp
        val compactHeight = maxHeight < 520.dp
        val padV = when {
            ultraTight -> 6.dp
            tightHeight -> 8.dp
            else -> 12.dp
        }
        val itemGap = when {
            ultraTight -> 4.dp
            tightHeight -> 6.dp
            compactHeight -> 10.dp
            else -> 12.dp
        }
        val buttonSize = if (compactHeight) 48.dp else 54.dp
        val buttonSizePx = with(density) { buttonSize.toPx() }
        val slotStepDp = buttonSize + itemGap
        val slotStepPx = with(density) { slotStepDp.toPx() }
        val totalItemsHeight = buttonSize * displayedOrder.size +
            itemGap * (displayedOrder.size - 1).coerceAtLeast(0)
        val totalItemsHeightPx = with(density) { totalItemsHeight.toPx() }

        val speakerIcon = volumeSpeakerIcon(
            volume = volume,
            minVolume = minVolume,
            maxVolume = maxVolume,
            isMuted = isMuted,
        )

        val nightClockCd = stringResource(R.string.cd_open_night_clock)
        val appsCd = stringResource(R.string.cd_open_app_drawer)
        val settingsCd = stringResource(R.string.cd_open_settings)
        val homeCd = stringResource(R.string.cd_return_home)
        val navCd = stringResource(R.string.cd_open_navigation)
        val phoneCd = stringResource(R.string.cd_open_phone)
        val volumeCd = stringResource(
            if (isVolumeOpen) R.string.cd_close_volume else R.string.cd_open_volume,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(
                    state = rememberScrollState(),
                    enabled = draggingId == null,
                )
                .padding(vertical = padV, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalItemsHeight)
                    .pointerInput(slotStepPx, buttonSizePx, totalItemsHeightPx) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { startOffset ->
                                val orderSnapshot = displayedOrder
                                if (orderSnapshot.isEmpty()) return@detectDragGesturesAfterLongPress
                                val index = (startOffset.y / slotStepPx).toInt()
                                    .coerceIn(0, orderSnapshot.lastIndex)
                                latestOnDragStart()
                                draggingId = orderSnapshot[index]
                                dragFingerY = (startOffset.y - buttonSizePx / 2f)
                                    .coerceIn(0f, (totalItemsHeightPx - buttonSizePx).coerceAtLeast(0f))
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDrag = { change, _ ->
                                val activeId = draggingId ?: return@detectDragGesturesAfterLongPress
                                change.consume()
                                val maxTop = (totalItemsHeightPx - buttonSizePx).coerceAtLeast(0f)
                                dragFingerY = (change.position.y - buttonSizePx / 2f).coerceIn(0f, maxTop)

                                val orderSnapshot = displayedOrder
                                val fromIndex = orderSnapshot.indexOf(activeId)
                                if (fromIndex == -1) return@detectDragGesturesAfterLongPress

                                val targetIndex = (change.position.y / slotStepPx).toInt()
                                    .coerceIn(0, orderSnapshot.lastIndex)
                                if (targetIndex != fromIndex) {
                                    val updated = orderSnapshot.toMutableList()
                                    updated.removeAt(fromIndex)
                                    updated.add(targetIndex, activeId)
                                    displayedOrder = updated
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = {
                                val finalVisible = displayedOrder
                                draggingId = null
                                if (finalVisible != latestVisibleOrder) {
                                    latestOnReorder(mergeVisibleOrder(latestButtonOrder, finalVisible))
                                }
                            },
                            onDragCancel = {
                                val finalVisible = displayedOrder
                                draggingId = null
                                if (finalVisible != latestVisibleOrder) {
                                    latestOnReorder(mergeVisibleOrder(latestButtonOrder, finalVisible))
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.TopCenter,
            ) {
                for (id in visibleOrder) {
                    key(id) {
                        val index = displayedOrder.indexOf(id).takeIf { it >= 0 } ?: 0
                        val isDragging = draggingId == id
                        val targetY = index * slotStepPx
                        val animatedBaseY by animateFloatAsState(
                            targetValue = targetY,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "rail_slot_y_${id.name}",
                        )
                        val dragScale by animateFloatAsState(
                            targetValue = if (isDragging) 1.12f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "rail_scale_${id.name}",
                        )

                        val icon = when (id) {
                            RailButtonId.NIGHT_CLOCK -> Icons.Rounded.Bedtime
                            RailButtonId.APPS -> Icons.Rounded.Apps
                            RailButtonId.SETTINGS -> Icons.Rounded.Settings
                            RailButtonId.HOME -> Icons.Rounded.Home
                            RailButtonId.NAVIGATION -> Icons.Rounded.Navigation
                            RailButtonId.PHONE -> Icons.Rounded.Call
                            RailButtonId.VOLUME -> speakerIcon
                        }
                        val cd = when (id) {
                            RailButtonId.NIGHT_CLOCK -> nightClockCd
                            RailButtonId.APPS -> appsCd
                            RailButtonId.SETTINGS -> settingsCd
                            RailButtonId.HOME -> homeCd
                            RailButtonId.NAVIGATION -> navCd
                            RailButtonId.PHONE -> phoneCd
                            RailButtonId.VOLUME -> volumeCd
                        }
                        val selected = when (id) {
                            RailButtonId.NIGHT_CLOCK -> isNightClockOpen
                            RailButtonId.APPS -> isAppDrawerOpen
                            RailButtonId.SETTINGS -> isSettingsActive
                            RailButtonId.HOME -> !isAppDrawerOpen && !isSettingsActive && !isNightClockOpen
                            RailButtonId.NAVIGATION -> false
                            RailButtonId.PHONE -> false
                            RailButtonId.VOLUME -> isVolumeOpen
                        }
                        val testTag = when (id) {
                            RailButtonId.NIGHT_CLOCK -> "rail_night_clock_button"
                            RailButtonId.APPS -> "rail_app_drawer_button"
                            RailButtonId.SETTINGS -> "rail_settings_button"
                            RailButtonId.HOME -> "rail_home_button"
                            RailButtonId.NAVIGATION -> "rail_navigation_button"
                            RailButtonId.PHONE -> "rail_phone_button"
                            RailButtonId.VOLUME -> "rail_volume_button"
                        }
                        val onClickAction = when (id) {
                            RailButtonId.NIGHT_CLOCK -> onOpenNightClock
                            RailButtonId.APPS -> onToggleAppDrawer
                            RailButtonId.SETTINGS -> onToggleSettingsMenu
                            RailButtonId.HOME -> onReturnHome
                            RailButtonId.NAVIGATION -> onOpenNavigation
                            RailButtonId.PHONE -> onOpenPhone
                            RailButtonId.VOLUME -> onToggleVolume
                        }

                        RailIconButton(
                            icon = icon,
                            contentDescription = cd,
                            selected = selected,
                            isDragging = isDragging,
                            size = buttonSize,
                            onClick = onClickAction,
                            testTag = testTag,
                            modifier = Modifier
                                .zIndex(if (isDragging) 10f else 1f)
                                .offset {
                                    IntOffset(
                                        x = 0,
                                        y = (if (isDragging) dragFingerY else animatedBaseY).roundToInt(),
                                    )
                                }
                                .graphicsLayer {
                                    scaleX = dragScale
                                    scaleY = dragScale
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NavigationDockBar(
    buttonOrder: List<RailButtonId>,
    hiddenButtons: Set<RailButtonId>,
    isAppDrawerOpen: Boolean,
    isSettingsActive: Boolean,
    isNightClockOpen: Boolean,
    isVolumeOpen: Boolean,
    volume: Int,
    minVolume: Int,
    maxVolume: Int,
    isMuted: Boolean,
    onOpenNightClock: () -> Unit,
    onToggleAppDrawer: () -> Unit,
    onToggleSettingsMenu: () -> Unit,
    onReturnHome: () -> Unit,
    onOpenNavigation: () -> Unit,
    onOpenPhone: () -> Unit,
    onToggleVolume: () -> Unit,
    modifier: Modifier = Modifier,
    dockHeight: Dp = 62.dp,
) {
    val autoColors = DriveDeckTheme.colors
    val visibleOrder = remember(buttonOrder, hiddenButtons) {
        buttonOrder.filter { it !in hiddenButtons || it == RailButtonId.SETTINGS }
    }
    val speakerIcon = volumeSpeakerIcon(
        volume = volume,
        minVolume = minVolume,
        maxVolume = maxVolume,
        isMuted = isMuted,
    )
    val nightClockCd = stringResource(R.string.cd_open_night_clock)
    val appsCd = stringResource(R.string.cd_open_app_drawer)
    val settingsCd = stringResource(R.string.cd_open_settings)
    val homeCd = stringResource(R.string.cd_return_home)
    val navCd = stringResource(R.string.cd_open_navigation)
    val phoneCd = stringResource(R.string.cd_open_phone)
    val volumeCd = stringResource(
        if (isVolumeOpen) R.string.cd_close_volume else R.string.cd_open_volume,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(autoColors.railBackground)
            .testTag("navigation_dock_bar"),
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = autoColors.railDivider.copy(alpha = 0.7f),
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(dockHeight)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            val buttonSize = if (maxWidth < 420.dp || dockHeight < 58.dp) 48.dp else 52.dp
            val horizontalGap = when {
                maxWidth < 420.dp -> 4.dp
                maxWidth < 680.dp -> 14.dp
                else -> 24.dp
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(horizontalGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (id in visibleOrder) {
                    val icon = when (id) {
                        RailButtonId.NIGHT_CLOCK -> Icons.Rounded.Bedtime
                        RailButtonId.APPS -> Icons.Rounded.Apps
                        RailButtonId.SETTINGS -> Icons.Rounded.Settings
                        RailButtonId.HOME -> Icons.Rounded.Home
                        RailButtonId.NAVIGATION -> Icons.Rounded.Navigation
                        RailButtonId.PHONE -> Icons.Rounded.Call
                        RailButtonId.VOLUME -> speakerIcon
                    }
                    val cd = when (id) {
                        RailButtonId.NIGHT_CLOCK -> nightClockCd
                        RailButtonId.APPS -> appsCd
                        RailButtonId.SETTINGS -> settingsCd
                        RailButtonId.HOME -> homeCd
                        RailButtonId.NAVIGATION -> navCd
                        RailButtonId.PHONE -> phoneCd
                        RailButtonId.VOLUME -> volumeCd
                    }
                    val selected = when (id) {
                        RailButtonId.NIGHT_CLOCK -> isNightClockOpen
                        RailButtonId.APPS -> isAppDrawerOpen
                        RailButtonId.SETTINGS -> isSettingsActive
                        RailButtonId.HOME -> !isAppDrawerOpen && !isSettingsActive && !isNightClockOpen
                        RailButtonId.NAVIGATION -> false
                        RailButtonId.PHONE -> false
                        RailButtonId.VOLUME -> isVolumeOpen
                    }
                    val testTag = when (id) {
                        RailButtonId.NIGHT_CLOCK -> "rail_night_clock_button"
                        RailButtonId.APPS -> "rail_app_drawer_button"
                        RailButtonId.SETTINGS -> "rail_settings_button"
                        RailButtonId.HOME -> "rail_home_button"
                        RailButtonId.NAVIGATION -> "rail_navigation_button"
                        RailButtonId.PHONE -> "rail_phone_button"
                        RailButtonId.VOLUME -> "rail_volume_button"
                    }
                    val onClickAction = when (id) {
                        RailButtonId.NIGHT_CLOCK -> onOpenNightClock
                        RailButtonId.APPS -> onToggleAppDrawer
                        RailButtonId.SETTINGS -> onToggleSettingsMenu
                        RailButtonId.HOME -> onReturnHome
                        RailButtonId.NAVIGATION -> onOpenNavigation
                        RailButtonId.PHONE -> onOpenPhone
                        RailButtonId.VOLUME -> onToggleVolume
                    }

                    RailIconButton(
                        icon = icon,
                        contentDescription = cd,
                        selected = selected,
                        isDragging = false,
                        size = buttonSize,
                        onClick = onClickAction,
                        testTag = testTag,
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsMenuPopover(
    onOpenSystemSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(22.dp)
    val consumeInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .shadow(elevation = 16.dp, shape = shape, clip = false)
            .clip(shape)
            .background(autoColors.overlaySurface)
            .border(1.dp, autoColors.overlayBorder, shape)
            .clickable(
                interactionSource = consumeInteraction,
                indication = null,
                onClick = {},
            )
            .padding(8.dp)
            .testTag("settings_menu_popover"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SettingsMenuItemRow(
            icon = Icons.Rounded.Tune,
            label = stringResource(R.string.settings_menu_app),
            subtitle = stringResource(R.string.settings_menu_app_sub),
            onClick = onOpenAppSettings,
            testTag = "settings_menu_app_button",
            emphasize = true,
        )
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 12.dp),
            thickness = 1.dp,
            color = autoColors.railDivider.copy(alpha = 0.55f),
        )
        SettingsMenuItemRow(
            icon = Icons.Rounded.SettingsApplications,
            label = stringResource(R.string.settings_menu_system),
            subtitle = stringResource(R.string.settings_menu_system_sub),
            onClick = onOpenSystemSettings,
            testTag = "settings_menu_system_button",
            emphasize = false,
        )
    }
}

@Composable
private fun SettingsMenuItemRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    emphasize: Boolean,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(15.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    if (emphasize) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

private fun volumeSpeakerIcon(
    volume: Int,
    minVolume: Int,
    maxVolume: Int,
    isMuted: Boolean,
): ImageVector {
    val range = (maxVolume - minVolume).coerceAtLeast(1)
    val clamped = if (isMuted) minVolume else volume.coerceIn(minVolume, maxVolume)
    val fraction = ((clamped - minVolume).toFloat() / range.toFloat()).coerceIn(0f, 1f)
    return when {
        isMuted || clamped <= minVolume -> Icons.AutoMirrored.Rounded.VolumeOff
        fraction < 0.25f -> Icons.AutoMirrored.Rounded.VolumeMute
        fraction < 0.65f -> Icons.AutoMirrored.Rounded.VolumeDown
        else -> Icons.AutoMirrored.Rounded.VolumeUp
    }
}

@Composable
private fun RailIconButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    isDragging: Boolean,
    size: Dp,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val targetBg by animateColorAsState(
        targetValue = when {
            isDragging -> MaterialTheme.colorScheme.primaryContainer
            selected -> autoColors.railActiveIndicator
            else -> autoColors.railBackground.copy(alpha = 0f)
        },
        animationSpec = spring(),
        label = "rail_item_bg",
    )
    val targetTint by animateColorAsState(
        targetValue = when {
            isDragging -> MaterialTheme.colorScheme.primary
            selected -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(),
        label = "rail_item_tint",
    )
    val shape = remember(autoColors.cardSmallCornerRadius) {
        RoundedCornerShape(autoColors.cardSmallCornerRadius.coerceIn(6.dp, 18.dp))
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(size.coerceAtLeast(48.dp))
            .then(
                if (isDragging) {
                    Modifier.shadow(elevation = 10.dp, shape = shape, clip = false)
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(targetBg)
            .then(
                if (isDragging) {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = targetTint,
            modifier = Modifier.size(25.dp),
        )
    }
}

@Composable
fun VolumeSliderPopover(
    volume: Int,
    minVolume: Int,
    maxVolume: Int,
    isMuted: Boolean,
    onVolumeChange: (Int, Boolean) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(28.dp)
    val range = (maxVolume - minVolume).coerceAtLeast(1)
    val systemVolume = if (isMuted) minVolume else volume.coerceIn(minVolume, maxVolume)
    val systemFraction = ((systemVolume - minVolume).toFloat() / range.toFloat()).coerceIn(0f, 1f)

    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var dragVolume by remember { mutableStateOf<Int?>(null) }
    val isDragging = dragFraction != null
    val displayedVolume = dragVolume ?: systemVolume

    val animatedSystemFraction by animateFloatAsState(
        targetValue = systemFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "volume_fraction",
    )
    val fraction = dragFraction ?: animatedSystemFraction

    val thumbHaloRadius by animateDpAsState(
        targetValue = if (isDragging) 19.dp else 14.dp,
        animationSpec = spring(),
        label = "volume_thumb_halo",
    )

    val latestOnVolumeChange by rememberUpdatedState(onVolumeChange)
    val latestDisplayedVolume by rememberUpdatedState(displayedVolume)
    val sliderDescription = stringResource(R.string.cd_volume_slider)
    val consumeInteraction = remember { MutableInteractionSource() }

    val speakerIcon = volumeSpeakerIcon(
        volume = displayedVolume,
        minVolume = minVolume,
        maxVolume = maxVolume,
        isMuted = isMuted && !isDragging,
    )

    Column(
        modifier = modifier
            .shadow(elevation = 14.dp, shape = shape, clip = false)
            .clip(shape)
            .background(autoColors.overlaySurface)
            .border(1.dp, autoColors.overlayBorder, shape)
            .clickable(
                interactionSource = consumeInteraction,
                indication = null,
                onClick = {},
            )
            .padding(top = 12.dp, bottom = 6.dp)
            .testTag("volume_slider_popover"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = displayedVolume.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = TabularFigures,
                ),
                color = if (isMuted && !isDragging) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.testTag("rail_volume_value"),
            )
            Text(
                text = stringResource(R.string.volume_max_suffix, maxVolume),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontFeatureSettings = TabularFigures,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1,
            )
        }

        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 10.dp)
                .semantics {
                    contentDescription = sliderDescription
                    stateDescription = displayedVolume.toString()
                }
                .pointerInput(minVolume, maxVolume) {
                    fun updateFromY(y: Float, lastEmitted: Int, forceEmit: Boolean = false): Int {
                        val thumbPadPx = 12.dp.toPx().coerceAtMost(size.height / 4f)
                        val usableHeight = (size.height - thumbPadPx * 2f).coerceAtLeast(1f)
                        val clampedY = (y - thumbPadPx).coerceIn(0f, usableHeight)
                        val normalized = (1f - (clampedY / usableHeight)).coerceIn(0f, 1f)
                        val target = (minVolume + normalized * range).roundToInt()
                            .coerceIn(minVolume, maxVolume)
                        dragFraction = normalized
                        dragVolume = target
                        if (forceEmit || target != lastEmitted) {
                            latestOnVolumeChange(target, false)
                            return target
                        }
                        return lastEmitted
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastEmitted = updateFromY(down.position.y, latestDisplayedVolume, forceEmit = true)
                        down.consume()
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.firstOrNull { it.pressed } ?: break
                                lastEmitted = updateFromY(pressed.position.y, lastEmitted)
                                pressed.consume()
                            }
                        } finally {
                            latestOnVolumeChange(lastEmitted, true)
                            dragFraction = null
                            dragVolume = null
                        }
                    }
                }
                .testTag("rail_volume_slider"),
        ) {
            val centerX = size.width / 2f
            val padY = 12.dp.toPx().coerceAtMost(size.height / 4f)
            val topY = padY
            val bottomY = (size.height - padY).coerceAtLeast(topY + 1f)
            val thumbY = bottomY - (bottomY - topY) * fraction
            val trackStroke = 6.dp.toPx()

            drawLine(
                color = autoColors.volumeTrack,
                start = Offset(centerX, topY),
                end = Offset(centerX, bottomY),
                strokeWidth = trackStroke,
                cap = StrokeCap.Round,
            )

            if (fraction > 0f) {
                drawLine(
                    color = autoColors.volumeActive,
                    start = Offset(centerX, bottomY),
                    end = Offset(centerX, thumbY),
                    strokeWidth = trackStroke,
                    cap = StrokeCap.Round,
                )
            }

            drawCircle(
                color = autoColors.volumeThumbRing,
                radius = thumbHaloRadius.toPx(),
                center = Offset(centerX, thumbY),
            )

            drawCircle(
                color = autoColors.volumeThumb,
                radius = 10.5.dp.toPx(),
                center = Offset(centerX, thumbY),
            )
        }

        IconButton(
            onClick = onToggleMute,
            modifier = Modifier.testTag("rail_volume_mute_button"),
        ) {
            Icon(
                imageVector = speakerIcon,
                contentDescription = stringResource(R.string.cd_toggle_mute),
                tint = if (isMuted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Merges a reordered slice of visible rail buttons back into the full order while keeping hidden
 * buttons anchored in their existing slots.
 */
private fun mergeVisibleOrder(
    fullOrder: List<RailButtonId>,
    newVisibleOrder: List<RailButtonId>,
): List<RailButtonId> {
    val visibleSet = newVisibleOrder.toSet()
    val iterator = newVisibleOrder.iterator()
    return fullOrder.map { id ->
        if (id in visibleSet && iterator.hasNext()) iterator.next() else id
    }
}

