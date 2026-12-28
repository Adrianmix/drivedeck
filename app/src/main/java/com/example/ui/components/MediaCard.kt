package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LauncherPreferences
import com.example.data.VisualizerColorMode
import com.example.data.VisualizerStyle
import com.example.media.AudioSpectrumState
import com.example.media.MediaPlaybackState
import com.example.media.MediaSessionHelper
import com.example.media.MediaSessionSummary
import com.example.media.RepeatModeState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import kotlin.math.roundToLong

private val MIN_TRANSPORT_BUTTON_SIZE = 48.dp
private val COMPACT_TRANSPORT_ROW_HEIGHT = 56.dp
private val LARGE_TRANSPORT_ROW_HEIGHT = 68.dp
private val SEVEN_BUTTONS_MIN_WIDTH = 368.dp
private val FIVE_BUTTONS_MIN_WIDTH = 258.dp

@Composable
fun MediaCard(
    media: MediaPlaybackState,
    audioSpectrumFlow: StateFlow<AudioSpectrumState>,
    visualizerStyle: VisualizerStyle,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onRewind10s: () -> Unit,
    onForward10s: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSelectSession: (String) -> Unit,
    onOpenActivePlayer: () -> Unit,
    onOpenMusicPlayerPicker: () -> Unit,
    onOpenEqualizer: () -> Unit,
    isPlaylistOpen: Boolean,
    onTogglePlaylist: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    showSeekBar: Boolean = true,
    showShuffle: Boolean = true,
    showPrevious: Boolean = true,
    showRewind10: Boolean = true,
    showForward10: Boolean = true,
    showNext: Boolean = true,
    showRepeat: Boolean = true,
    showEqButton: Boolean = true,
    visualizerIdleMode: Boolean = true,
    visualizerIntensity: Float = LauncherPreferences.DEFAULT_VISUALIZER_INTENSITY,
    visualizerScale: Float = LauncherPreferences.DEFAULT_VISUALIZER_SCALE,
    visualizerColorMode: VisualizerColorMode = VisualizerColorMode.AUTO,
    visualizerManualColorArgb: Long = LauncherPreferences.DEFAULT_VISUALIZER_MANUAL_COLOR_ARGB,
    mediaPositionMsFlow: StateFlow<Long>? = null,
    isHomeVisible: Boolean = true,
    showCardFrame: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val cardShape = remember(autoColors.cardCornerRadius) { RoundedCornerShape(autoColors.cardCornerRadius) }
    val safeIntensity = LauncherPreferences.clampVisualizerIntensity(visualizerIntensity)
    val safeVisualizerScale = LauncherPreferences.clampVisualizerScale(visualizerScale)

    val useManualGlow = visualizerColorMode == VisualizerColorMode.MANUAL &&
        (visualizerStyle == VisualizerStyle.AMBIENT_GLOW || visualizerStyle == VisualizerStyle.DUAL_PULSE)
    val rawAccent = remember(media.artAccentColorArgb, autoColors.artFallbackAccent, useManualGlow, visualizerManualColorArgb) {
        when {
            useManualGlow -> Color(visualizerManualColorArgb)
            else -> media.artAccentColorArgb?.let { Color(it) } ?: autoColors.artFallbackAccent
        }
    }
    val ambientAccent by animateColorAsState(
        targetValue = rawAccent,
        animationSpec = tween(durationMillis = if (isPerfMode) 0 else 500),
        label = "media_ambient_accent",
    )

    val frameModifier = if (showCardFrame) {
        modifier
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(autoColors.cardSurfaceTop, autoColors.cardSurfaceBottom),
                ),
            )
            .border(autoColors.cardBorderWidth, autoColors.cardBorder, cardShape)
            .testTag("media_card")
    } else {
        modifier.testTag("media_card")
    }

    BoxWithConstraints(
        modifier = frameModifier,
    ) {
        // Isolated draw-only ambient glow layer so FFT frames never recompose MediaCard content
        MediaAmbientGlowBackdrop(
            audioSpectrumFlow = audioSpectrumFlow,
            ambientAccent = ambientAccent,
            isPlaying = media.isPlaying,
            hasActiveSession = media.hasActiveSession,
            hasVisualTint = media.albumArt != null || useManualGlow,
            intensity = safeIntensity,
            isActive = isHomeVisible,
            modifier = Modifier.fillMaxSize(),
        )
        if (!media.hasNotificationAccess) {
            NotificationAccessPrompt(
                onGrantClick = onOpenNotificationAccess,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val inlinePlaylist = maxHeight < 270.dp
            val inlineTimestamps = maxHeight < 340.dp
            val spacious = maxHeight >= 400.dp && maxWidth >= 500.dp
            val ultraCompact = maxHeight < 230.dp

            val padH = when {
                inlinePlaylist -> 14.dp
                spacious -> 28.dp
                else -> 20.dp
            }
            val padV = when {
                ultraCompact -> 8.dp
                inlinePlaylist -> 10.dp
                spacious -> 20.dp
                else -> 12.dp
            }
            val usableWidth = (maxWidth - padH * 2).coerceAtLeast(180.dp)
            val usableHeight = (maxHeight - padV * 2).coerceAtLeast(120.dp)

            val hasMultipleSessions = media.activeSessions.size > 1
            val showTopBar = !inlinePlaylist || (hasMultipleSessions && usableHeight >= 198.dp)
            val reservedTopBarH = if (showTopBar) 48.dp else 0.dp
            val sectionGap = when {
                ultraCompact -> 2.dp
                inlinePlaylist -> 4.dp
                spacious -> 10.dp
                else -> 6.dp
            }

            val transportRowHeight = when {
                spacious -> LARGE_TRANSPORT_ROW_HEIGHT
                ultraCompact -> 50.dp
                else -> COMPACT_TRANSPORT_ROW_HEIGHT
            }
            val playButtonSize = when {
                spacious -> 66.dp
                ultraCompact -> 48.dp
                inlinePlaylist -> 52.dp
                else -> 56.dp
            }
            val secondaryButtonSize = if (spacious) 52.dp else MIN_TRANSPORT_BUTTON_SIZE

            // Reserve exact height for seekbar + tight timestamps so bottom dock hugs the card bottom
            val seekSectionHeight = when {
                !showSeekBar -> 0.dp
                inlineTimestamps -> 48.dp
                else -> 50.dp
            }
            val gapCount = (if (showTopBar) 1 else 0) + (if (showSeekBar) 2 else 1)
            val remainingHeroHeight = (
                usableHeight -
                    reservedTopBarH -
                    seekSectionHeight -
                    transportRowHeight -
                    sectionGap * gapCount
                ).coerceAtLeast(48.dp)

            val haloFactor = computeVisualizerHaloFactor(visualizerStyle, safeVisualizerScale)
            val maxArtByHeight = (remainingHeroHeight / haloFactor).coerceAtLeast(36.dp)
            val maxArtByWidth = (
                usableWidth * when {
                    inlinePlaylist -> 0.23f
                    spacious -> 0.34f
                    else -> 0.30f
                }
                ).coerceAtLeast(40.dp)
            val artSizeAdjusted = minOf(maxArtByHeight, maxArtByWidth).coerceIn(
                minimumValue = 36.dp,
                maximumValue = when {
                    spacious -> 200.dp
                    inlinePlaylist -> 100.dp
                    else -> 148.dp
                },
            )

            val showSkip10ByWidth = usableWidth >= SEVEN_BUTTONS_MIN_WIDTH
            val showSecondaryByWidth = usableWidth >= FIVE_BUTTONS_MIN_WIDTH
            val renderShuffle = showSecondaryByWidth && showShuffle
            val renderPrevious = showPrevious
            val renderRewind10 = showSkip10ByWidth && showRewind10
            val renderForward10 = showSkip10ByWidth && showForward10
            val renderNext = showNext
            val renderRepeat = showSecondaryByWidth && showRepeat
            val visibleTransportCount = 1 +
                (if (renderShuffle) 1 else 0) +
                (if (renderPrevious) 1 else 0) +
                (if (renderRewind10) 1 else 0) +
                (if (renderForward10) 1 else 0) +
                (if (renderNext) 1 else 0) +
                (if (renderRepeat) 1 else 0)
            val iconOnlyPlaylist = inlinePlaylist && usableWidth < 340.dp

            val titleText = media.title.ifBlank { stringResource(R.string.media_no_track) }
            val artistText = if (media.hasActiveSession) {
                media.artist.ifBlank { stringResource(R.string.media_unknown_artist) }
            } else {
                stringResource(R.string.media_idle_subtitle)
            }
            val albumText = media.album.takeIf { media.hasActiveSession && it.isNotBlank() && it != artistText }
            val timeToggleCd = stringResource(R.string.cd_toggle_time_mode)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                verticalArrangement = Arrangement.spacedBy(sectionGap),
            ) {
                // Dedicated top actions bar when there is vertical headroom (or multiple sessions)
                if (showTopBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (hasMultipleSessions) {
                            Arrangement.SpaceBetween
                        } else {
                            Arrangement.End
                        },
                    ) {
                        if (hasMultipleSessions) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                media.activeSessions.forEach { session ->
                                    SessionChip(
                                        session = session,
                                        onClick = {
                                            if (session.isSelected) {
                                                onOpenActivePlayer()
                                            } else {
                                                onSelectSession(session.packageName)
                                            }
                                        },
                                    )
                                }
                            }
                            if (!inlinePlaylist) {
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                        }

                        if (!inlinePlaylist) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (showEqButton) {
                                    EqButton(
                                        compact = false,
                                        iconOnly = false,
                                        onClick = onOpenEqualizer,
                                    )
                                }
                                PlaylistButton(
                                    queueCount = media.queue.size,
                                    selected = isPlaylistOpen,
                                    compact = false,
                                    iconOnly = false,
                                    onClick = onTogglePlaylist,
                                )
                            }
                        }
                    }
                }

                // Music info sits cleanly at the top; seekbar & controls dock to the bottom
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = if (inlinePlaylist) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (!inlinePlaylist && spacious) 4.dp else 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val artCd = if (media.hasActiveSession && media.sourceAppName.isNotBlank()) {
                            stringResource(R.string.cd_open_player, media.sourceAppName)
                        } else {
                            stringResource(R.string.cd_album_art)
                        }
                        val latestTogglePlay by rememberUpdatedState(onTogglePlayPause)
                        val latestSkipNext by rememberUpdatedState(onSkipNext)
                        val latestSkipPrev by rememberUpdatedState(onSkipPrevious)
                        val latestOpenPlayer by rememberUpdatedState(onOpenActivePlayer)
                        val latestOpenMusicPicker by rememberUpdatedState(onOpenMusicPlayerPicker)
                        val canOpenPlayer = media.hasActiveSession && media.sourcePackage.isNotBlank()
                        var artDragAccumulator by remember { mutableFloatStateOf(0f) }
                        val artFrameSize = (artSizeAdjusted * haloFactor).coerceAtMost(remainingHeroHeight)
                        Box(
                            modifier = Modifier
                                .size(width = artFrameSize, height = artFrameSize)
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { artDragAccumulator = 0f },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            artDragAccumulator += dragAmount
                                        },
                                        onDragEnd = {
                                            val thresholdPx = 42.dp.toPx()
                                            if (artDragAccumulator <= -thresholdPx) {
                                                latestSkipNext()
                                            } else if (artDragAccumulator >= thresholdPx) {
                                                latestSkipPrev()
                                            }
                                            artDragAccumulator = 0f
                                        },
                                        onDragCancel = { artDragAccumulator = 0f },
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            AlbumArtwork(
                                bitmap = media.albumArt,
                                size = artSizeAdjusted,
                                visualizerStyle = visualizerStyle,
                                visualizerIdleMode = visualizerIdleMode,
                                visualizerIntensity = safeIntensity,
                                visualizerScale = safeVisualizerScale,
                                visualizerColorMode = visualizerColorMode,
                                visualizerManualColorArgb = visualizerManualColorArgb,
                                haloContainerSize = artFrameSize,
                                isPlaying = media.isPlaying,
                                isHomeVisible = isHomeVisible,
                                accentColor = ambientAccent,
                                audioSpectrumFlow = audioSpectrumFlow,
                                contentDescription = artCd,
                                modifier = Modifier.pointerInput(canOpenPlayer) {
                                    detectTapGestures(
                                        onDoubleTap = { latestTogglePlay() },
                                        onTap = {
                                            if (canOpenPlayer) {
                                                latestOpenPlayer()
                                            } else {
                                                latestOpenMusicPicker()
                                            }
                                        },
                                    )
                                },
                            )
                        }

                        Spacer(
                            modifier = Modifier.width(
                                when {
                                    spacious -> 22.dp
                                    inlinePlaylist -> 10.dp
                                    else -> 16.dp
                                },
                            ),
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            key(titleText) {
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = DisplayFontFamily,
                                        fontSize = when {
                                            ultraCompact -> 16.sp
                                            inlinePlaylist -> 18.sp
                                            spacious -> 32.sp
                                            else -> 23.sp
                                        },
                                        lineHeight = when {
                                            ultraCompact -> 20.sp
                                            inlinePlaylist -> 22.sp
                                            spacious -> 38.sp
                                            else -> 28.sp
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.4).sp,
                                        textDirection = TextDirection.Content,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = if (!isHomeVisible || isPerfMode) TextOverflow.Ellipsis else TextOverflow.Clip,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isHomeVisible && !isPerfMode) {
                                                Modifier.basicMarquee(
                                                    iterations = Int.MAX_VALUE,
                                                    repeatDelayMillis = 2200,
                                                    initialDelayMillis = 1200,
                                                    velocity = 28.dp,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .testTag("media_title"),
                                )
                            }

                            Spacer(modifier = Modifier.height(if (ultraCompact) 2.dp else if (spacious) 6.dp else 4.dp))

                            key(artistText) {
                                Text(
                                    text = artistText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = when {
                                            ultraCompact -> 12.sp
                                            inlinePlaylist -> 13.sp
                                            spacious -> 19.sp
                                            else -> 15.sp
                                        },
                                        lineHeight = when {
                                            ultraCompact -> 15.sp
                                            inlinePlaylist -> 17.sp
                                            spacious -> 24.sp
                                            else -> 19.sp
                                        },
                                        fontWeight = FontWeight.Normal,
                                        textDirection = TextDirection.Content,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = if (!isHomeVisible || isPerfMode) TextOverflow.Ellipsis else TextOverflow.Clip,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isHomeVisible && !isPerfMode) {
                                                Modifier.basicMarquee(
                                                    iterations = Int.MAX_VALUE,
                                                    repeatDelayMillis = 2400,
                                                    initialDelayMillis = 1600,
                                                    velocity = 24.dp,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .testTag("media_artist"),
                                )
                            }

                            if (albumText != null && !inlinePlaylist && remainingHeroHeight >= 108.dp) {
                                Spacer(modifier = Modifier.height(if (spacious) 4.dp else 3.dp))
                                key(albumText) {
                                    Text(
                                        text = albumText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = if (spacious) 14.sp else 12.sp,
                                            textDirection = TextDirection.Content,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = if (!isHomeVisible || isPerfMode) TextOverflow.Ellipsis else TextOverflow.Clip,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isHomeVisible && !isPerfMode) {
                                                    Modifier.basicMarquee(
                                                        iterations = Int.MAX_VALUE,
                                                        repeatDelayMillis = 2600,
                                                        initialDelayMillis = 2000,
                                                        velocity = 22.dp,
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .testTag("media_album"),
                                    )
                                }
                            }
                        }

                        if (inlinePlaylist) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (showEqButton) {
                                    EqButton(
                                        compact = true,
                                        iconOnly = true,
                                        onClick = onOpenEqualizer,
                                    )
                                }
                                PlaylistButton(
                                    queueCount = media.queue.size,
                                    selected = isPlaylistOpen,
                                    compact = true,
                                    iconOnly = iconOnlyPlaylist,
                                    onClick = onTogglePlaylist,
                                )
                            }
                        }
                    }
                }

                // Playback progress stays strictly LTR universally across locales
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (showSeekBar) {
                        MediaSeekSection(
                            mediaPositionMsFlow = mediaPositionMsFlow,
                            fallbackPositionMs = media.positionMs,
                            durationMs = media.durationMs,
                            canSeek = media.canSeek && media.durationMs > 0L,
                            inlineTimestamps = inlineTimestamps,
                            spacious = spacious,
                            seekSectionHeight = seekSectionHeight,
                            accentColor = ambientAccent,
                            timeToggleCd = timeToggleCd,
                            onSeekTo = onSeekTo,
                        )
                    }

                    // Bottom playback transport bar (fixed height, LTR universally across locales)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(transportRowHeight),
                        horizontalArrangement = if (visibleTransportCount >= 6) {
                            Arrangement.SpaceBetween
                        } else {
                            Arrangement.SpaceEvenly
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (renderShuffle) {
                            val shuffleTint by animateColorAsState(
                                targetValue = when {
                                    !media.hasActiveSession -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
                                    media.isShuffleEnabled -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = tween(180),
                                label = "shuffle_tint",
                            )
                            AnimatedMediaIconButton(
                                onClick = onToggleShuffle,
                                enabled = media.hasActiveSession,
                                icon = Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.cd_shuffle),
                                tint = shuffleTint,
                                buttonSize = secondaryButtonSize,
                                iconSize = if (spacious) 24.dp else 21.dp,
                                popOnClick = true,
                                testTag = "media_shuffle_button",
                            )
                        }

                        if (renderPrevious) {
                            AnimatedMediaIconButton(
                                onClick = onSkipPrevious,
                                enabled = true,
                                icon = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_previous_track),
                                tint = MaterialTheme.colorScheme.onSurface,
                                buttonSize = secondaryButtonSize,
                                iconSize = if (spacious) 34.dp else 28.dp,
                                clickNudgeX = -5f,
                                testTag = "media_prev_button",
                            )
                        }

                        if (renderRewind10) {
                            val seekEnabled = media.canSeek && media.durationMs > 0L
                            AnimatedMediaIconButton(
                                onClick = onRewind10s,
                                enabled = seekEnabled,
                                icon = Icons.Rounded.Replay10,
                                contentDescription = stringResource(R.string.cd_rewind_10s),
                                tint = if (seekEnabled) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
                                },
                                buttonSize = secondaryButtonSize,
                                iconSize = if (spacious) 28.dp else 23.dp,
                                clickRotationDeg = -28f,
                                testTag = "media_rewind_button",
                            )
                        }

                        val playInteraction = remember { MutableInteractionSource() }
                        val isPlayPressed by playInteraction.collectIsPressedAsState()
                        val playScale by animateFloatAsState(
                            targetValue = if (isPlayPressed) 0.88f else 1f,
                            animationSpec = spring(dampingRatio = 0.48f, stiffness = 620f),
                            label = "play_button_scale",
                        )
                        Box(
                            modifier = Modifier
                                .size(playButtonSize)
                                .graphicsLayer {
                                    scaleX = playScale
                                    scaleY = playScale
                                }
                                .then(
                                    if (isPerfMode) {
                                        Modifier
                                    } else {
                                        Modifier.shadow(elevation = if (media.isPlaying) 12.dp else 4.dp, shape = CircleShape, clip = false)
                                    },
                                )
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
                            AnimatedContent(
                                targetState = media.isPlaying,
                                transitionSpec = {
                                    (fadeIn(tween(140)) + scaleIn(initialScale = 0.65f, animationSpec = spring(dampingRatio = 0.6f, stiffness = 550f))) togetherWith
                                        (fadeOut(tween(100)) + scaleOut(targetScale = 0.65f, animationSpec = tween(100)))
                                },
                                label = "play_pause_icon_morph",
                            ) { playing ->
                                Icon(
                                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(
                                        if (playing) R.string.cd_pause else R.string.cd_play,
                                    ),
                                    tint = autoColors.playButtonContent,
                                    modifier = Modifier.size(
                                        when {
                                            spacious -> 38.dp
                                            ultraCompact -> 28.dp
                                            else -> 32.dp
                                        },
                                    ),
                                )
                            }
                        }

                        if (renderForward10) {
                            val seekEnabled = media.canSeek && media.durationMs > 0L
                            AnimatedMediaIconButton(
                                onClick = onForward10s,
                                enabled = seekEnabled,
                                icon = Icons.Rounded.Forward10,
                                contentDescription = stringResource(R.string.cd_forward_10s),
                                tint = if (seekEnabled) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
                                },
                                buttonSize = secondaryButtonSize,
                                iconSize = if (spacious) 28.dp else 23.dp,
                                clickRotationDeg = 28f,
                                testTag = "media_forward_button",
                            )
                        }

                        if (renderNext) {
                            AnimatedMediaIconButton(
                                onClick = onSkipNext,
                                enabled = true,
                                icon = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next_track),
                                tint = MaterialTheme.colorScheme.onSurface,
                                buttonSize = secondaryButtonSize,
                                iconSize = if (spacious) 34.dp else 28.dp,
                                clickNudgeX = 5f,
                                testTag = "media_next_button",
                            )
                        }

                        if (renderRepeat) {
                            val repeatIcon = if (media.repeatMode == RepeatModeState.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            }
                            val repeatTint by animateColorAsState(
                                targetValue = when {
                                    !media.hasActiveSession -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
                                    media.repeatMode != RepeatModeState.NONE -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = tween(180),
                                label = "repeat_tint",
                            )
                            AnimatedMediaIconButton(
                                onClick = onCycleRepeat,
                                enabled = media.hasActiveSession,
                                icon = repeatIcon,
                                contentDescription = stringResource(R.string.cd_repeat),
                                tint = repeatTint,
                                buttonSize = secondaryButtonSize,
                                iconSize = if (spacious) 24.dp else 21.dp,
                                popOnClick = true,
                                testTag = "media_repeat_button",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EqButton(
    compact: Boolean,
    iconOnly: Boolean,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(50)
    val cd = stringResource(R.string.cd_open_equalizer)
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 620f),
        label = "eq_button_scale",
    )

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .border(width = 1.dp, color = autoColors.cardBorder, shape = shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(
                horizontal = if (iconOnly) 10.dp else if (compact) 11.dp else 13.dp,
                vertical = if (compact) 7.dp else 9.dp,
            )
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .testTag("media_eq_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (iconOnly) 0.dp else 5.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Equalizer,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(if (compact) 18.dp else 19.dp),
        )
        if (!iconOnly) {
            Text(
                text = stringResource(R.string.media_eq_button),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 12.sp else 13.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlaylistButton(
    queueCount: Int,
    selected: Boolean,
    compact: Boolean,
    iconOnly: Boolean,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(50)
    val cd = stringResource(R.string.cd_open_playlist)
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 620f),
        label = "playlist_button_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        animationSpec = tween(160),
        label = "playlist_button_bg",
    )

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else autoColors.cardBorder,
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(
                horizontal = when {
                    iconOnly -> 10.dp
                    compact -> 11.dp
                    else -> 14.dp
                },
                vertical = if (compact) 7.dp else 9.dp,
            )
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .testTag("media_playlist_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (iconOnly && queueCount <= 0) 0.dp else 6.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(if (compact) 18.dp else 20.dp),
        )
        if (!iconOnly) {
            Text(
                text = if (queueCount > 0) {
                    "${stringResource(R.string.media_playlist_button)} ($queueCount)"
                } else {
                    stringResource(R.string.media_playlist_button)
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 12.sp else 13.sp,
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        } else if (queueCount > 0) {
            Text(
                text = queueCount.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    fontFeatureSettings = TabularFigures,
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SessionChip(
    session: MediaSessionSummary,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(50)
    val bgColor by animateColorAsState(
        targetValue = if (session.isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        animationSpec = tween(180),
        label = "session_chip_bg",
    )
    val cd = stringResource(R.string.cd_switch_source, session.appName)

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (session.isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else autoColors.cardBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .testTag("media_session_chip_${session.packageName}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (session.appIcon != null) {
            Image(
                bitmap = session.appIcon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(5.dp)),
            )
        }
        Text(
            text = session.appName,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (session.isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (session.isSelected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (session.isPlaying) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(autoColors.statusSuccess),
            )
        }
    }
}

@Composable
private fun MediaAmbientGlowBackdrop(
    audioSpectrumFlow: StateFlow<AudioSpectrumState>,
    ambientAccent: Color,
    isPlaying: Boolean,
    hasActiveSession: Boolean,
    hasVisualTint: Boolean,
    intensity: Float,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val spectrumState = audioSpectrumFlow.collectAsStateWithLifecycle()
    val staticZero = remember { mutableFloatStateOf(0f) }
    val pulseState: State<Float> = if (isActive && isPlaying && !isPerfMode) {
        val transition = rememberInfiniteTransition(label = "media_glow_pulse")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "media_glow_pulse_value",
        )
    } else {
        staticZero
    }

    Box(
        modifier = modifier.drawWithCache {
            val center = Offset(size.width * 0.24f, size.height * 0.42f)
            val baseRadius = size.maxDimension * 0.84f
            val brush = Brush.radialGradient(
                colors = listOf(
                    ambientAccent,
                    ambientAccent.copy(alpha = 0.38f),
                    ambientAccent.copy(alpha = 0f),
                ),
                center = center,
                radius = baseRadius.coerceAtLeast(1f),
            )
            onDrawBehind {
                val spectrum = spectrumState.value
                val musicEnergy = when {
                    isPlaying && spectrum.isLiveActive -> {
                        (spectrum.overallEnergy * 0.85f + spectrum.bassEnergy * 0.35f) * intensity
                    }
                    isPlaying -> {
                        (0.28f + 0.42f * pulseState.value) * intensity
                    }
                    else -> {
                        0.08f * intensity
                    }
                }
                val baseAlpha = if (hasActiveSession && hasVisualTint) {
                    if (isPlaying) 0.16f * intensity else 0.10f * intensity
                } else {
                    0.07f * intensity
                }
                val glowAlpha = (baseAlpha + musicEnergy * 0.28f).coerceIn(0.05f, 0.54f)
                drawCircle(
                    brush = brush,
                    radius = baseRadius,
                    center = center,
                    alpha = glowAlpha,
                )
            }
        },
    )
}

@Composable
private fun AlbumArtwork(
    bitmap: ImageBitmap?,
    size: Dp,
    visualizerStyle: VisualizerStyle,
    visualizerIdleMode: Boolean,
    visualizerIntensity: Float,
    visualizerScale: Float,
    visualizerColorMode: VisualizerColorMode,
    visualizerManualColorArgb: Long,
    haloContainerSize: Dp,
    isPlaying: Boolean,
    isHomeVisible: Boolean,
    accentColor: Color,
    audioSpectrumFlow: StateFlow<AudioSpectrumState>,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val cornerDp = if (size >= 140.dp) 22.dp else 16.dp
    val shape = if (visualizerStyle.isCircularArtwork) CircleShape else RoundedCornerShape(cornerDp)
    val peakHighlightColor = MaterialTheme.colorScheme.onSurface
    val resolvedHaloSize = haloContainerSize.coerceAtLeast(size)

    // Outer container reserves the full halo bounds so Compose never clamps the visualizer canvas down to `size`
    Box(
        modifier = Modifier.size(resolvedHaloSize),
        contentAlignment = Alignment.Center,
    ) {
        AlbumVisualizerBackdrop(
            style = visualizerStyle,
            audioSpectrumFlow = audioSpectrumFlow,
            isPlaying = isPlaying,
            isActive = isHomeVisible,
            accentColor = accentColor,
            peakHighlightColor = peakHighlightColor,
            artworkSize = size,
            cornerRadiusDp = cornerDp,
            intensity = visualizerIntensity,
            visualizerScale = visualizerScale,
            colorMode = visualizerColorMode,
            manualColorArgb = visualizerManualColorArgb,
            idleModeEnabled = visualizerIdleMode,
            modifier = Modifier
                .size(resolvedHaloSize)
                .graphicsLayer { }
                .testTag("media_album_visualizer_${visualizerStyle.name.lowercase()}"),
        )

        val innerElevation = when {
            visualizerStyle == VisualizerStyle.PRISM_RGB -> 0.dp
            isPlaying -> 12.dp
            else -> 4.dp
        }
        val innerBorderModifier = if (visualizerStyle.isCircularArtwork) {
            Modifier
        } else {
            Modifier.border(
                width = if (isPlaying) 1.5.dp else 1.dp,
                color = if (isPlaying) {
                    accentColor.copy(alpha = 0.58f)
                } else {
                    autoColors.cardBorder
                },
                shape = shape,
            )
        }
        val isPerfMode = DriveDeckTheme.isPerformanceMode
        Box(
            modifier = modifier
                .size(size)
                .then(
                    if (isPerfMode || innerElevation == 0.dp) {
                        Modifier
                    } else {
                        Modifier.shadow(
                            elevation = innerElevation,
                            shape = shape,
                            clip = false,
                        )
                    },
                )
                .clip(shape)
                .then(innerBorderModifier),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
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
                    for (factor in listOf(0.46f, 0.68f, 0.90f, 1.08f)) {
                        drawCircle(
                            color = autoColors.artFallbackAccent.copy(alpha = if (isPlaying) 0.16f else 0.10f),
                            radius = maxR * factor,
                            center = center,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = contentDescription,
                    tint = autoColors.artFallbackAccent,
                    modifier = Modifier.size(size * 0.36f),
                )
            }
        }
    }
}

internal fun computeVisualizerHaloFactor(style: VisualizerStyle, scale: Float): Float {
    val clamped = LauncherPreferences.clampVisualizerScale(scale)
    val delta = clamped - LauncherPreferences.MIN_VISUALIZER_SCALE
    return if (style.isCircularArtwork) {
        1.28f + delta * 0.56f
    } else {
        1.18f + delta * 0.36f
    }
}

@Composable
private fun MediaSeekSection(
    mediaPositionMsFlow: StateFlow<Long>?,
    fallbackPositionMs: Long,
    durationMs: Long,
    canSeek: Boolean,
    inlineTimestamps: Boolean,
    spacious: Boolean,
    seekSectionHeight: Dp,
    accentColor: Color,
    timeToggleCd: String,
    onSeekTo: (Long) -> Unit,
) {
    val livePositionMs = if (mediaPositionMsFlow != null) {
        mediaPositionMsFlow.collectAsStateWithLifecycle().value
    } else {
        fallbackPositionMs
    }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var showRemaining by remember { mutableStateOf(false) }

    val liveFraction = if (durationMs > 0L) {
        (livePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedFraction = if (isScrubbing) scrubFraction else liveFraction
    val displayedPositionMs = if (isScrubbing) {
        (scrubFraction * durationMs).roundToLong()
    } else {
        livePositionMs
    }
    val rightTime = if (showRemaining && durationMs > 0L) {
        MediaSessionHelper.formatRemaining(displayedPositionMs, durationMs)
    } else {
        MediaSessionHelper.formatDuration(durationMs)
    }

    if (inlineTimestamps) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(seekSectionHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = MediaSessionHelper.formatDuration(displayedPositionMs),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    fontFeatureSettings = TabularFigures,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.testTag("media_time_elapsed"),
            )

            MediaSeekBar(
                fraction = displayedFraction,
                enabled = canSeek,
                isScrubbing = isScrubbing,
                accentColor = accentColor,
                onScrubStart = { frac ->
                    isScrubbing = true
                    scrubFraction = frac
                },
                onScrubMove = { frac -> scrubFraction = frac },
                onScrubEnd = { frac ->
                    isScrubbing = false
                    if (durationMs > 0L) {
                        onSeekTo((frac * durationMs).roundToLong())
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("media_seek_bar"),
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showRemaining = !showRemaining }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .semantics { contentDescription = timeToggleCd }
                    .testTag("media_time"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = rightTime,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        fontFeatureSettings = TabularFigures,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(seekSectionHeight),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(width = 76.dp, height = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showRemaining = !showRemaining }
                    .semantics { contentDescription = timeToggleCd }
                    .testTag("media_time"),
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Top,
            ) {
                MediaSeekBar(
                    fraction = displayedFraction,
                    enabled = canSeek,
                    isScrubbing = isScrubbing,
                    accentColor = accentColor,
                    onScrubStart = { frac ->
                        isScrubbing = true
                        scrubFraction = frac
                    },
                    onScrubMove = { frac -> scrubFraction = frac },
                    onScrubEnd = { frac ->
                        isScrubbing = false
                        if (durationMs > 0L) {
                            onSeekTo((frac * durationMs).roundToLong())
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .testTag("media_seek_bar"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = MediaSessionHelper.formatDuration(displayedPositionMs),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (spacious) 13.sp else 11.sp,
                            fontFeatureSettings = TabularFigures,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.testTag("media_time_elapsed"),
                    )
                    Text(
                        text = rightTime,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (spacious) 13.sp else 11.sp,
                            fontFeatureSettings = TabularFigures,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaSeekBar(
    fraction: Float,
    enabled: Boolean,
    isScrubbing: Boolean,
    accentColor: Color,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val seekCd = stringResource(R.string.cd_media_seek)
    val thumbRadius by animateDpAsState(
        targetValue = if (isScrubbing) 9.dp else 6.5.dp,
        animationSpec = spring(),
        label = "media_seek_thumb",
    )

    val latestStart by rememberUpdatedState(onScrubStart)
    val latestMove by rememberUpdatedState(onScrubMove)
    val latestEnd by rememberUpdatedState(onScrubEnd)

    Spacer(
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
            }
            .drawWithCache {
                val padX = 8.dp.toPx()
                val centerY = size.height / 2f
                val startX = padX
                val endX = (size.width - padX).coerceAtLeast(startX + 1f)
                val stroke = 4.5.dp.toPx()
                val activeBrush = Brush.horizontalGradient(
                    colors = listOf(autoColors.seekActive, accentColor),
                    startX = startX,
                    endX = endX,
                )
                onDrawBehind {
                    val clamped = fraction.coerceIn(0f, 1f)
                    val thumbX = startX + (endX - startX) * clamped
                    drawLine(
                        color = autoColors.seekTrack,
                        start = Offset(startX, centerY),
                        end = Offset(endX, centerY),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                    if (clamped > 0f) {
                        drawLine(
                            brush = activeBrush,
                            start = Offset(startX, centerY),
                            end = Offset(thumbX, centerY),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                    }
                    if (enabled && size.height >= stroke) {
                        val clampedRadius = thumbRadius.toPx()
                            .coerceAtMost((size.height / 2f).coerceAtLeast(stroke * 0.75f))
                        drawCircle(
                            color = autoColors.seekThumb,
                            radius = clampedRadius,
                            center = Offset(thumbX, centerY),
                        )
                    }
                }
            },
    )
}

@Composable
private fun NotificationAccessPrompt(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxHeight < 290.dp
        val ultraCompact = maxHeight < 225.dp
        val hideIcon = maxHeight < 200.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (ultraCompact) 16.dp else 28.dp,
                    vertical = when {
                        ultraCompact -> 8.dp
                        compact -> 12.dp
                        else -> 24.dp
                    },
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (!hideIcon) {
                Box(
                    modifier = Modifier
                        .size(if (ultraCompact) 38.dp else if (compact) 46.dp else 64.dp)
                        .clip(RoundedCornerShape(if (ultraCompact) 12.dp else 18.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(if (ultraCompact) 20.dp else if (compact) 24.dp else 32.dp),
                    )
                }
                Spacer(modifier = Modifier.height(if (ultraCompact) 6.dp else if (compact) 10.dp else 16.dp))
            }
            Text(
                text = stringResource(R.string.media_permission_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = DisplayFontFamily,
                    fontSize = if (ultraCompact) 17.sp else if (compact) 20.sp else 24.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(if (ultraCompact) 3.dp else 6.dp))
            Text(
                text = stringResource(R.string.media_permission_body),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = if (ultraCompact) 11.5.sp else if (compact) 13.sp else 15.sp,
                    lineHeight = if (ultraCompact) 15.sp else if (compact) 18.sp else 22.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = if (ultraCompact) 2 else 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(if (ultraCompact) 8.dp else if (compact) 12.dp else 20.dp))
            Button(
                onClick = onGrantClick,
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(
                    horizontal = if (ultraCompact) 22.dp else 28.dp,
                    vertical = 10.dp,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("media_grant_access_button"),
            ) {
                Text(
                    text = stringResource(R.string.media_permission_action),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (ultraCompact) 14.sp else 15.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AnimatedMediaIconButton(
    onClick: () -> Unit,
    enabled: Boolean,
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    buttonSize: Dp,
    iconSize: Dp,
    testTag: String,
    clickNudgeX: Float = 0f,
    clickRotationDeg: Float = 0f,
    popOnClick: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 650f),
        label = "media_btn_press_scale",
    )
    val scope = rememberCoroutineScope()
    val nudgeAnim = remember { Animatable(0f) }
    val rotateAnim = remember { Animatable(0f) }
    val popAnim = remember { Animatable(1f) }

    IconButton(
        onClick = {
            if (clickNudgeX != 0f) {
                scope.launch {
                    nudgeAnim.snapTo(0f)
                    nudgeAnim.animateTo(clickNudgeX, tween(durationMillis = 75))
                    nudgeAnim.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 520f))
                }
            }
            if (clickRotationDeg != 0f) {
                scope.launch {
                    rotateAnim.snapTo(0f)
                    rotateAnim.animateTo(clickRotationDeg, tween(durationMillis = 90))
                    rotateAnim.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = 460f))
                }
            }
            if (popOnClick) {
                scope.launch {
                    popAnim.snapTo(1f)
                    popAnim.animateTo(1.26f, tween(durationMillis = 90))
                    popAnim.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 520f))
                }
            }
            onClick()
        },
        enabled = enabled,
        interactionSource = interaction,
        modifier = Modifier
            .size(buttonSize)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val combinedScale = pressScale * popAnim.value
                    scaleX = combinedScale
                    scaleY = combinedScale
                    translationX = nudgeAnim.value
                    rotationZ = rotateAnim.value
                },
        )
    }
}

