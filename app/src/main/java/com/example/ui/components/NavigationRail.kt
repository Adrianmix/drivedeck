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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import kotlin.math.roundToInt

@Composable
fun NavigationRailBar(
    isAppDrawerOpen: Boolean,
    isVolumeOpen: Boolean,
    volume: Int,
    minVolume: Int,
    maxVolume: Int,
    isMuted: Boolean,
    onToggleAppDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onReturnHome: () -> Unit,
    onOpenPhone: () -> Unit,
    onToggleVolume: () -> Unit,
    modifier: Modifier = Modifier,
    railWidth: Dp = 78.dp,
) {
    val autoColors = DriveDeckTheme.colors

    BoxWithConstraints(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .background(autoColors.railBackground)
            .padding(
                vertical = if (railWidth < 74.dp) 8.dp else 12.dp,
                horizontal = 8.dp,
            ),
    ) {
        val tightHeight = maxHeight < 420.dp
        val compactHeight = maxHeight < 520.dp
        val itemGap = when {
            tightHeight -> 4.dp
            compactHeight -> 6.dp
            else -> 12.dp
        }
        val dividerGap = when {
            tightHeight -> 6.dp
            compactHeight -> 10.dp
            else -> 16.dp
        }
        val buttonSize = if (compactHeight) 48.dp else 54.dp
        val speakerIcon = volumeSpeakerIcon(
            volume = volume,
            minVolume = minVolume,
            maxVolume = maxVolume,
            isMuted = isMuted,
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RailIconButton(
                icon = Icons.Rounded.Apps,
                contentDescription = stringResource(R.string.cd_open_app_drawer),
                selected = isAppDrawerOpen,
                size = buttonSize,
                onClick = onToggleAppDrawer,
                testTag = "rail_app_drawer_button",
            )

            Spacer(modifier = Modifier.height(itemGap))

            RailIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_open_settings),
                selected = false,
                size = buttonSize,
                onClick = onOpenSettings,
                testTag = "rail_settings_button",
            )

            Spacer(modifier = Modifier.height(dividerGap))

            HorizontalDivider(
                modifier = Modifier.width(34.dp),
                thickness = 1.dp,
                color = autoColors.railDivider,
            )

            Spacer(modifier = Modifier.height(dividerGap))

            RailIconButton(
                icon = Icons.Rounded.Home,
                contentDescription = stringResource(R.string.cd_return_home),
                selected = !isAppDrawerOpen,
                size = buttonSize,
                onClick = onReturnHome,
                testTag = "rail_home_button",
            )

            Spacer(modifier = Modifier.height(itemGap))

            RailIconButton(
                icon = Icons.Rounded.Call,
                contentDescription = stringResource(R.string.cd_open_phone),
                selected = false,
                size = buttonSize,
                onClick = onOpenPhone,
                testTag = "rail_phone_button",
            )

            Spacer(modifier = Modifier.weight(1f))

            RailIconButton(
                icon = speakerIcon,
                contentDescription = stringResource(
                    if (isVolumeOpen) R.string.cd_close_volume else R.string.cd_open_volume,
                ),
                selected = isVolumeOpen,
                size = buttonSize,
                onClick = onToggleVolume,
                testTag = "rail_volume_button",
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
    size: Dp,
    onClick: () -> Unit,
    testTag: String,
) {
    val autoColors = DriveDeckTheme.colors
    val targetBg by animateColorAsState(
        targetValue = if (selected) autoColors.railActiveIndicator else autoColors.railBackground.copy(alpha = 0f),
        animationSpec = spring(),
        label = "rail_item_bg",
    )
    val targetTint by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(),
        label = "rail_item_tint",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(size.coerceAtLeast(48.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(targetBg)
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
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
fun VolumeSliderPopover(
    volume: Int,
    minVolume: Int,
    maxVolume: Int,
    isMuted: Boolean,
    onVolumeChange: (Int) -> Unit,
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
            .background(autoColors.mapOverlaySurface)
            .border(1.dp, autoColors.mapOverlayBorder, shape)
            .clickable(
                interactionSource = consumeInteraction,
                indication = null,
                onClick = {},
            )
            .padding(top = 14.dp, bottom = 6.dp)
            .testTag("volume_slider_popover"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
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
                    fun updateFromY(y: Float, lastEmitted: Int): Int {
                        val thumbPadPx = 12.dp.toPx().coerceAtMost(size.height / 4f)
                        val usableHeight = (size.height - thumbPadPx * 2f).coerceAtLeast(1f)
                        val clampedY = (y - thumbPadPx).coerceIn(0f, usableHeight)
                        val normalized = (1f - (clampedY / usableHeight)).coerceIn(0f, 1f)
                        val target = (minVolume + normalized * range).roundToInt()
                            .coerceIn(minVolume, maxVolume)
                        dragFraction = normalized
                        dragVolume = target
                        if (target != lastEmitted) {
                            latestOnVolumeChange(target)
                            return target
                        }
                        return lastEmitted
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastEmitted = updateFromY(down.position.y, latestDisplayedVolume)
                        down.consume()
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.firstOrNull { it.pressed } ?: break
                                lastEmitted = updateFromY(pressed.position.y, lastEmitted)
                                pressed.consume()
                            }
                        } finally {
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

            // Inactive background track
            drawLine(
                color = autoColors.volumeTrack,
                start = Offset(centerX, topY),
                end = Offset(centerX, bottomY),
                strokeWidth = trackStroke,
                cap = StrokeCap.Round,
            )

            // Active fill bar from bottom up to thumb
            if (fraction > 0f) {
                drawLine(
                    color = autoColors.volumeActive,
                    start = Offset(centerX, bottomY),
                    end = Offset(centerX, thumbY),
                    strokeWidth = trackStroke,
                    cap = StrokeCap.Round,
                )
            }

            // Soft thumb halo for high visibility and light-mode contrast
            drawCircle(
                color = autoColors.volumeThumbRing,
                radius = thumbHaloRadius.toPx(),
                center = Offset(centerX, thumbY),
            )

            // Crisp circular thumb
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
