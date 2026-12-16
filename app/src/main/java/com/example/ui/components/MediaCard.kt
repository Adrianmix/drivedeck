package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.media.MediaPlaybackState
import com.example.media.MediaSessionHelper
import com.example.media.RepeatModeState
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import kotlin.math.roundToLong

@Composable
fun MediaCard(
    media: MediaPlaybackState,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val cardShape = RoundedCornerShape(20.dp)

    BoxWithConstraints(
        modifier = modifier
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(autoColors.cardSurfaceTop, autoColors.cardSurfaceBottom),
                ),
            )
            .border(1.dp, autoColors.cardBorder, cardShape)
            .testTag("media_card"),
    ) {
        if (!media.hasNotificationAccess) {
            NotificationAccessPrompt(
                compact = maxHeight < 210.dp,
                onGrantClick = onOpenNotificationAccess,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val compact = maxHeight < 220.dp
            val padH = if (compact) 16.dp else 22.dp
            val padV = if (compact) 12.dp else 18.dp
            val artSize = (maxHeight * 0.37f).coerceIn(58.dp, 108.dp)
            val playButtonSize = if (compact) 50.dp else 56.dp

            var isScrubbing by remember { mutableStateOf(false) }
            var scrubFraction by remember { mutableFloatStateOf(0f) }

            val liveFraction = if (media.durationMs > 0L) {
                (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val displayedFraction = if (isScrubbing) scrubFraction else liveFraction
            val displayedPositionMs = if (isScrubbing) {
                (scrubFraction * media.durationMs).roundToLong()
            } else {
                media.positionMs
            }

            val titleText = media.title.ifBlank { stringResource(R.string.media_no_track) }
            val subtitleText = if (media.hasActiveSession) {
                media.artist.ifBlank { stringResource(R.string.media_unknown_artist) }
            } else {
                stringResource(R.string.media_idle_subtitle)
            }
            val timeText = stringResource(
                R.string.media_time_format,
                MediaSessionHelper.formatDuration(displayedPositionMs),
                MediaSessionHelper.formatDuration(media.durationMs),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top row: album artwork + track info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArtwork(
                        bitmap = media.albumArt,
                        size = artSize,
                    )

                    Spacer(modifier = Modifier.width(if (compact) 12.dp else 16.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (compact) 17.sp else 21.sp,
                                lineHeight = if (compact) 21.sp else 26.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("media_title"),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = if (compact) 13.sp else 15.sp,
                                lineHeight = if (compact) 17.sp else 20.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("media_artist"),
                        )
                        Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = if (compact) 12.sp else 13.sp,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.testTag("media_time"),
                        )
                    }
                }

                // Middle: interactive seek/progress bar with 48.dp touch target
                MediaSeekBar(
                    fraction = displayedFraction,
                    enabled = media.canSeek && media.durationMs > 0L,
                    isScrubbing = isScrubbing,
                    onScrubStart = { frac ->
                        isScrubbing = true
                        scrubFraction = frac
                    },
                    onScrubMove = { frac ->
                        scrubFraction = frac
                    },
                    onScrubEnd = { frac ->
                        isScrubbing = false
                        if (media.durationMs > 0L) {
                            onSeekTo((frac * media.durationMs).roundToLong())
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("media_seek_bar"),
                )

                // Bottom row: driver-friendly playback transport buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        enabled = media.hasActiveSession,
                        modifier = Modifier.testTag("media_shuffle_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.cd_shuffle),
                            tint = when {
                                !media.hasActiveSession -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                media.isShuffleEnabled -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    IconButton(
                        onClick = onSkipPrevious,
                        modifier = Modifier.testTag("media_prev_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_previous_track),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(29.dp),
                        )
                    }

                    val playInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(playButtonSize)
                            .clip(CircleShape)
                            .background(autoColors.playButtonContainer)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = ripple(bounded = true),
                                onClick = onTogglePlayPause,
                            )
                            .testTag("media_play_pause_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                if (media.isPlaying) R.string.cd_pause else R.string.cd_play,
                            ),
                            tint = autoColors.playButtonContent,
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier.testTag("media_next_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_track),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(29.dp),
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        enabled = media.hasActiveSession,
                        modifier = Modifier.testTag("media_repeat_button"),
                    ) {
                        val repeatIcon = if (media.repeatMode == RepeatModeState.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        }
                        Icon(
                            imageVector = repeatIcon,
                            contentDescription = stringResource(R.string.cd_repeat),
                            tint = when {
                                !media.hasActiveSession -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                media.repeatMode != RepeatModeState.NONE -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumArtwork(
    bitmap: ImageBitmap?,
    size: Dp,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .border(1.dp, autoColors.cardBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.cd_album_art),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(autoColors.artFallbackStart, autoColors.artFallbackEnd),
                    ),
                )
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val maxR = this.size.minDimension * 0.42f
                for (factor in listOf(0.55f, 0.78f, 1.0f)) {
                    drawCircle(
                        color = autoColors.artFallbackAccent.copy(alpha = 0.10f),
                        radius = maxR * factor,
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = stringResource(R.string.cd_album_art),
                tint = autoColors.artFallbackAccent,
                modifier = Modifier.size(size * 0.38f),
            )
        }
    }
}

@Composable
private fun MediaSeekBar(
    fraction: Float,
    enabled: Boolean,
    isScrubbing: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val seekCd = stringResource(R.string.cd_media_seek)
    val thumbRadius by animateDpAsState(
        targetValue = if (isScrubbing) 8.5.dp else 6.dp,
        animationSpec = spring(),
        label = "media_seek_thumb",
    )

    val latestStart by rememberUpdatedState(onScrubStart)
    val latestMove by rememberUpdatedState(onScrubMove)
    val latestEnd by rememberUpdatedState(onScrubEnd)

    Canvas(
        modifier = modifier
            .semantics { contentDescription = seekCd }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val padX = 8.dp.toPx()
                fun toFraction(x: Float): Float {
                    val usable = (size.width - padX * 2f).coerceAtLeast(1f)
                    return ((x - padX) / usable).coerceIn(0f, 1f)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var lastFrac = toFraction(down.position.x)
                    latestStart(lastFrac)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.firstOrNull { it.pressed } ?: break
                        lastFrac = toFraction(pressed.position.x)
                        latestMove(lastFrac)
                        pressed.consume()
                    }
                    latestEnd(lastFrac)
                }
            },
    ) {
        val padX = 8.dp.toPx()
        val centerY = size.height / 2f
        val startX = padX
        val endX = (size.width - padX).coerceAtLeast(startX + 1f)
        val clamped = fraction.coerceIn(0f, 1f)
        val thumbX = startX + (endX - startX) * clamped
        val stroke = 3.5.dp.toPx()

        drawLine(
            color = autoColors.seekTrack,
            start = Offset(startX, centerY),
            end = Offset(endX, centerY),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )

        if (clamped > 0f) {
            drawLine(
                color = autoColors.seekActive,
                start = Offset(startX, centerY),
                end = Offset(thumbX, centerY),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }

        if (enabled) {
            drawCircle(
                color = autoColors.seekThumb,
                radius = thumbRadius.toPx(),
                center = Offset(thumbX, centerY),
            )
        }
    }
}

@Composable
private fun NotificationAccessPrompt(
    compact: Boolean,
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = if (compact) 12.dp else 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!compact) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        Text(
            text = stringResource(R.string.media_permission_title),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = if (compact) 16.sp else 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.media_permission_body),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = if (compact) 12.sp else 13.sp,
                lineHeight = if (compact) 16.sp else 18.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(if (compact) 12.dp else 16.dp))
        Button(
            onClick = onGrantClick,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("media_grant_access_button"),
        ) {
            Text(
                text = stringResource(R.string.media_permission_action),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}
