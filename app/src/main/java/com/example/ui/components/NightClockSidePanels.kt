package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ActiveTrip
import com.example.data.SpeedUnit
import com.example.navigation.ManeuverType
import com.example.navigation.NavigationNotificationState
import com.example.navigation.OsmMapMath
import com.example.navigation.OsmMapUiState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.TabularFigures
import com.example.ui.theme.containsPersianOrArabic
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Unified turn-by-turn snapshot for the right side of Night Clock, sourced from DriveDeck's
 * built-in OSM route when active or from an external navigation app notification otherwise.
 */
data class NightClockTurnByTurn(
    val primaryText: String,
    val secondaryText: String,
    val metaText: String = "",
    val maneuver: ManeuverType = ManeuverType.STRAIGHT,
    val iconBitmap: ImageBitmap? = null,
    val isBuiltIn: Boolean = false,
)

internal fun resolveNightClockTurnByTurn(
    osmMapState: OsmMapUiState,
    navNotification: NavigationNotificationState,
): NightClockTurnByTurn? {
    val route = osmMapState.activeRoute
    if (route != null) {
        val step = route.steps.getOrNull(osmMapState.nextStepIndex) ?: route.steps.firstOrNull()
        val distText = if (osmMapState.distanceToNextTurnMeters > 0.0) {
            OsmMapMath.formatDistance(osmMapState.distanceToNextTurnMeters)
        } else {
            step?.let { OsmMapMath.formatDistance(it.distanceMeters) }.orEmpty()
        }
        val instruction = step?.instruction?.ifBlank { step.roadName }.orEmpty()
            .ifBlank { route.destinationName }
        val remainParts = buildList {
            if (osmMapState.remainingDistanceMeters > 0.0) {
                add(OsmMapMath.formatDistance(osmMapState.remainingDistanceMeters))
            }
            if (osmMapState.remainingDurationSeconds > 0.0) {
                add(OsmMapMath.formatDuration(osmMapState.remainingDurationSeconds))
            }
        }
        return NightClockTurnByTurn(
            primaryText = distText.ifBlank { route.destinationName },
            secondaryText = instruction,
            metaText = remainParts.joinToString(" · "),
            maneuver = step?.maneuver ?: ManeuverType.STRAIGHT,
            isBuiltIn = true,
        )
    }

    if (navNotification.isActive) {
        val primary = navNotification.title.ifBlank { navNotification.appName }
        val secondary = navNotification.text.ifBlank { navNotification.subText }
        val meta = if (navNotification.text.isNotBlank()) navNotification.subText else ""
        if (primary.isNotBlank() || secondary.isNotBlank()) {
            return NightClockTurnByTurn(
                primaryText = primary,
                secondaryText = secondary,
                metaText = meta,
                iconBitmap = navNotification.icon,
                isBuiltIn = false,
            )
        }
    }
    return null
}

internal fun formatCompassHeading(bearingDegrees: Float): String {
    val normalized = ((bearingDegrees % 360f) + 360f) % 360f
    val cardinals = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val index = (((normalized + 22.5f) / 45f).toInt()) % 8
    return "${cardinals[index]} ${normalized.roundToInt()}°"
}

internal fun formatNightClockTripDistance(
    activeTrip: ActiveTrip,
    distanceMeters: Double,
    speedUnit: SpeedUnit,
): Pair<String, String> {
    val tripLabel = if (activeTrip == ActiveTrip.TRIP_A) "Trip A" else "Trip B"
    val distValue = if (speedUnit == SpeedUnit.MPH) {
        String.format(Locale.US, "%.1f mi", (distanceMeters / 1609.344).coerceAtLeast(0.0))
    } else {
        String.format(Locale.US, "%.1f km", (distanceMeters / 1000.0).coerceAtLeast(0.0))
    }
    return tripLabel to distValue
}

@Composable
internal fun NightClockMediaSideBox(
    title: String,
    artist: String,
    albumArt: ImageBitmap?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    expanded: Boolean,
    palette: NightClockPalette,
    onToggleExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetWidth by animateDpAsState(
        targetValue = if (expanded) 268.dp else 168.dp,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "nc_media_box_width",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (expanded) 0.96f else 0.56f,
        animationSpec = tween(220),
        label = "nc_media_box_alpha",
    )
    val artSize by animateDpAsState(
        targetValue = if (expanded) 52.dp else 36.dp,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "nc_media_art_size",
    )
    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val isPersianTitle = remember(title) { containsPersianOrArabic(title) }
    val isPersianArtist = remember(artist) { containsPersianOrArabic(artist) }
    val shape = RoundedCornerShape(if (expanded) 20.dp else 16.dp)
    val interaction = remember { MutableInteractionSource() }
    val expandCd = stringResource(
        if (expanded) R.string.night_clock_media_collapse_cd else R.string.night_clock_media_expand_cd,
    )

    Column(
        modifier = modifier
            .width(targetWidth)
            .alpha(contentAlpha)
            .clip(shape)
            .background(palette.dialSurface.copy(alpha = if (expanded) 0.94f else 0.72f))
            .border(
                width = if (expanded) 1.4.dp else 1.dp,
                color = if (expanded) palette.accent.copy(alpha = 0.55f) else palette.dialStroke,
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = palette.accent),
                onClick = onToggleExpand,
            )
            .semantics { contentDescription = expandCd }
            .padding(if (expanded) 14.dp else 10.dp)
            .testTag("night_clock_media_side_box"),
        verticalArrangement = Arrangement.spacedBy(if (expanded) 10.dp else 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(artSize)
                    .clip(RoundedCornerShape(if (expanded) 12.dp else 9.dp))
                    .background(palette.background)
                    .border(1.dp, palette.dialStroke, RoundedCornerShape(if (expanded) 12.dp else 9.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (albumArt != null) {
                    Image(
                        bitmap = albumArt,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(artSize),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = if (isPlaying) palette.accent else palette.secondaryText,
                        modifier = Modifier.size(if (expanded) 24.dp else 18.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = if (isPersianTitle) PersianFontFamily else DisplayFontFamily,
                        fontSize = if (expanded) 15.sp else 12.sp,
                        fontWeight = FontWeight.Medium,
                        textDirection = TextDirection.Content,
                    ),
                    color = palette.primaryText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = if (expanded) {
                        Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 2000,
                            velocity = 26.dp,
                        )
                    } else {
                        Modifier
                    },
                )
                if (artist.isNotBlank()) {
                    Text(
                        text = artist,
                        style = TextStyle(
                            fontFamily = if (isPersianArtist) PersianFontFamily else DisplayFontFamily,
                            fontSize = if (expanded) 12.sp else 10.sp,
                            textDirection = TextDirection.Content,
                        ),
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Hairline playback progress indicator
        if (durationMs > 0L) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (expanded) 3.dp else 2.dp)
                    .clip(CircleShape)
                    .background(palette.dialStroke),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(if (expanded) 3.dp else 2.dp)
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = if (isPlaying) 0.9f else 0.5f)),
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(180)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier.testTag("night_clock_media_prev"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous_track),
                        tint = palette.primaryText,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.22f))
                        .border(1.2.dp, palette.accent.copy(alpha = 0.7f), CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("night_clock_media_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                        tint = palette.primaryText,
                        modifier = Modifier.size(28.dp),
                    )
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.testTag("night_clock_media_next"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = palette.primaryText,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun NightClockTurnByTurnSideBox(
    turnByTurn: NightClockTurnByTurn,
    palette: NightClockPalette,
    dimmedForMedia: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val boxAlpha by animateFloatAsState(
        targetValue = if (dimmedForMedia) 0.26f else 0.72f,
        animationSpec = tween(220),
        label = "nc_nav_box_alpha",
    )
    val isPersianSecondary = remember(turnByTurn.secondaryText) {
        containsPersianOrArabic(turnByTurn.secondaryText)
    }
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .width(184.dp)
            .alpha(boxAlpha)
            .clip(shape)
            .background(palette.dialSurface.copy(alpha = 0.76f))
            .border(1.dp, palette.dialStroke, shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = palette.accent),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("night_clock_nav_side_box"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accent.copy(alpha = 0.16f))
                    .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (!turnByTurn.isBuiltIn && turnByTurn.iconBitmap != null) {
                    Image(
                        bitmap = turnByTurn.iconBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (turnByTurn.isBuiltIn) {
                            maneuverIcon(turnByTurn.maneuver)
                        } else {
                            Icons.Rounded.Navigation
                        },
                        contentDescription = stringResource(R.string.night_clock_nav_label),
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = turnByTurn.primaryText,
                style = TextStyle(
                    fontFamily = DisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = TabularFigures,
                ),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (turnByTurn.secondaryText.isNotBlank()) {
            Text(
                text = turnByTurn.secondaryText,
                style = TextStyle(
                    fontFamily = if (isPersianSecondary) PersianFontFamily else DisplayFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    textDirection = TextDirection.Content,
                ),
                color = palette.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (turnByTurn.metaText.isNotBlank()) {
            Text(
                text = turnByTurn.metaText,
                style = TextStyle(
                    fontFamily = DisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = TabularFigures,
                ),
                color = palette.accent.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
