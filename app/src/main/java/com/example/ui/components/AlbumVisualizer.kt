package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.VisualizerStyle
import com.example.media.AudioSpectrumState
import com.example.ui.theme.AutomotiveColors
import com.example.ui.theme.DriveDeckTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TWO_PI = (PI * 2.0).toFloat()
private const val SILK_SEGMENTS = 64
private const val PRISM_SEGMENTS = 60
private const val DEFAULT_RADIAL_BARS = 44
private const val BAND_COUNT = 12

private val SILK_THETA = FloatArray(SILK_SEGMENTS + 1) { s -> (s.toFloat() / SILK_SEGMENTS) * TWO_PI }
private val SILK_COS = FloatArray(SILK_SEGMENTS + 1) { s -> cos(SILK_THETA[s]) }
private val SILK_SIN = FloatArray(SILK_SEGMENTS + 1) { s -> sin(SILK_THETA[s]) }

private val PRISM_THETA = FloatArray(PRISM_SEGMENTS + 1) { s -> (s.toFloat() / PRISM_SEGMENTS) * TWO_PI }
private val PRISM_COS = FloatArray(PRISM_SEGMENTS + 1) { s -> cos(PRISM_THETA[s]) }
private val PRISM_SIN = FloatArray(PRISM_SEGMENTS + 1) { s -> sin(PRISM_THETA[s]) }

private val RADIAL_COS = FloatArray(DEFAULT_RADIAL_BARS) { i ->
    cos((i.toFloat() / DEFAULT_RADIAL_BARS) * TWO_PI - (PI / 2.0).toFloat())
}
private val RADIAL_SIN = FloatArray(DEFAULT_RADIAL_BARS) { i ->
    sin((i.toFloat() / DEFAULT_RADIAL_BARS) * TWO_PI - (PI / 2.0).toFloat())
}

private val AMBIENT_GLOW_LAYERS = floatArrayOf(1.0f, 0.20f, 0.66f, 0.34f, 0.38f, 0.56f)
private val PREVIEW_SAMPLE_BANDS = floatArrayOf(
    0.85f, 0.45f, 0.72f, 0.92f, 0.50f, 0.78f, 0.42f, 0.88f, 0.62f, 0.76f, 0.48f, 0.82f,
)

private class SilkBrushCache {
    private var lastCenter: Offset = Offset.Unspecified
    private var lastColorsHash: Int = 0
    private var cachedSweep: Brush? = null

    fun sweepBrush(center: Offset, colors: AutomotiveColors): Brush {
        val hash = ((colors.vizCyan.hashCode() * 31 + colors.vizBlue.hashCode()) * 31 +
            colors.vizViolet.hashCode()) * 31 + colors.vizMagenta.hashCode()
        val existing = cachedSweep
        if (existing != null && center == lastCenter && hash == lastColorsHash) {
            return existing
        }
        val created = Brush.sweepGradient(
            0.00f to colors.vizCyan,
            0.22f to colors.vizBlue,
            0.48f to colors.vizViolet,
            0.74f to colors.vizMagenta,
            1.00f to colors.vizCyan,
            center = center,
        )
        lastCenter = center
        lastColorsHash = hash
        cachedSweep = created
        return created
    }
}

/**
 * Renders the selected audio-reactive visualizer frame around album artwork.
 * When live FFT capture is unavailable on restricted devices/emulators, a subtle
 * volume-scaled harmonic breath keeps the selected visualizer style visibly alive
 * during playback while settling completely calm when paused or muted.
 */
@Composable
fun AlbumVisualizerBackdrop(
    style: VisualizerStyle,
    spectrum: AudioSpectrumState,
    volumeFraction: Float,
    isPlaying: Boolean,
    accentColor: Color,
    peakHighlightColor: Color,
    artworkSize: Dp,
    cornerRadiusDp: Dp,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val clampedVol = volumeFraction.coerceIn(0f, 1f)
    val shouldAnimatePhase = isPlaying && clampedVol > 0.01f

    val infinite = if (shouldAnimatePhase) {
        rememberInfiniteTransition(label = "visualizer_clock")
    } else {
        null
    }

    val phase = if (infinite != null) {
        val animatedPhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = TWO_PI,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "visualizer_phase_angle",
        )
        animatedPhase
    } else {
        0f
    }

    // Only animate pulsePhase when the Pulse Rings style is active
    val pulsePhase = if (infinite != null && style == VisualizerStyle.DUAL_PULSE) {
        val animatedPulse by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "visualizer_pulse_progress",
        )
        animatedPulse
    } else {
        0f
    }

    val liveActive = isPlaying && spectrum.isLiveActive && clampedVol > 0.01f
    val pathCache = remember { Path() }
    val bandBuffer = remember { FloatArray(BAND_COUNT) }
    val silkBrushCache = remember { SilkBrushCache() }

    Canvas(modifier = modifier.graphicsLayer { }) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val artPx = artworkSize.toPx()
        val artRadius = artPx / 2f
        fillBandsInto(
            out = bandBuffer,
            spectrum = spectrum,
            liveActive = liveActive,
            isPlaying = isPlaying,
            phase = phase,
            volume = clampedVol,
        )
        val effectiveBands = bandBuffer
        val energy = if (liveActive) {
            spectrum.overallEnergy
        } else if (isPlaying && clampedVol > 0.01f) {
            0.42f + 0.28f * sin(phase * 2.5f)
        } else {
            0f
        }
        val bass = if (liveActive) {
            spectrum.bassEnergy
        } else if (isPlaying && clampedVol > 0.01f) {
            0.48f + 0.34f * sin(phase * 2f)
        } else {
            0f
        }
        val mid = if (liveActive) {
            spectrum.midEnergy
        } else if (isPlaying && clampedVol > 0.01f) {
            0.42f + 0.30f * sin(phase * 3f + 1.2f)
        } else {
            0f
        }
        val treble = if (liveActive) {
            spectrum.trebleEnergy
        } else if (isPlaying && clampedVol > 0.01f) {
            0.36f + 0.28f * sin(phase * 4f + 2.4f)
        } else {
            0f
        }

        val maxOutset = ((size.minDimension / 2f) - artRadius - 2.dp.toPx()).coerceAtLeast(4.dp.toPx())

        when (style) {
            VisualizerStyle.SILK_WAVES -> drawSilkWaves(
                center = center,
                baseRadius = artRadius,
                maxOutset = maxOutset,
                bands = effectiveBands,
                phase = phase,
                volume = clampedVol,
                isPlaying = isPlaying,
                colors = autoColors,
                path = pathCache,
                brushCache = silkBrushCache,
            )

            VisualizerStyle.PRISM_RGB -> drawPrismRgb(
                center = center,
                baseRadius = artRadius,
                maxOutset = maxOutset,
                bass = bass,
                mid = mid,
                treble = treble,
                phase = phase,
                volume = clampedVol,
                isPlaying = isPlaying,
                colors = autoColors,
                path = pathCache,
                highlightColor = peakHighlightColor,
            )

            VisualizerStyle.RADIAL_BARS -> drawRadialBars(
                center = center,
                baseRadius = artRadius,
                maxOutset = maxOutset,
                bands = effectiveBands,
                volume = clampedVol,
                isPlaying = isPlaying,
                accentColor = accentColor,
                colors = autoColors,
            )

            VisualizerStyle.AMBIENT_GLOW -> drawAmbientGlowHalo(
                artSizePx = artPx,
                cornerPx = cornerRadiusDp.toPx(),
                maxOutset = maxOutset,
                bands = effectiveBands,
                overallEnergy = energy,
                bassEnergy = bass,
                accentColor = accentColor,
                peakHighlightColor = peakHighlightColor,
                volume = clampedVol,
                isPlaying = isPlaying,
                liveActive = liveActive,
            )

            VisualizerStyle.DUAL_PULSE -> drawPulseRings(
                center = center,
                baseRadius = artRadius,
                maxOutset = maxOutset,
                bands = effectiveBands,
                pulseProgress = pulsePhase,
                phase = phase,
                bass = bass,
                volume = clampedVol,
                isPlaying = isPlaying,
                accentColor = accentColor,
                colors = autoColors,
            )
        }
    }
}

/**
 * Compact static preview rendered inside each style choice card in App Settings.
 */
@Composable
fun VisualizerStylePreview(
    style: VisualizerStyle,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val previewHighlight = MaterialTheme.colorScheme.onSurface
    val pathCache = remember { Path() }
    val silkBrushCache = remember { SilkBrushCache() }

    Canvas(modifier = modifier.size(56.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val innerR = size.minDimension * 0.24f
        val previewOutset = ((size.minDimension / 2f) - innerR - 1.dp.toPx()).coerceAtLeast(4.dp.toPx())

        when (style) {
            VisualizerStyle.SILK_WAVES -> {
                drawSilkWaves(
                    center = center,
                    baseRadius = innerR,
                    maxOutset = previewOutset,
                    bands = PREVIEW_SAMPLE_BANDS,
                    phase = 0.6f,
                    volume = 0.88f,
                    isPlaying = true,
                    colors = autoColors,
                    path = pathCache,
                    brushCache = silkBrushCache,
                    layerCount = 8,
                    strokeWidthPx = 1.0.dp.toPx(),
                )
                drawCircle(color = autoColors.cardSurfaceTop, radius = innerR, center = center)
            }

            VisualizerStyle.PRISM_RGB -> {
                drawPrismRgb(
                    center = center,
                    baseRadius = innerR,
                    maxOutset = previewOutset,
                    bass = 0.85f,
                    mid = 0.78f,
                    treble = 0.82f,
                    phase = 0.8f,
                    volume = 0.95f,
                    isPlaying = true,
                    colors = autoColors,
                    path = pathCache,
                    highlightColor = previewHighlight,
                    ringThicknessPx = 4.5.dp.toPx(),
                )
                drawCircle(color = autoColors.cardSurfaceTop, radius = innerR * 0.96f, center = center)
            }

            VisualizerStyle.RADIAL_BARS -> {
                drawRadialBars(
                    center = center,
                    baseRadius = innerR,
                    maxOutset = previewOutset,
                    bands = PREVIEW_SAMPLE_BANDS,
                    volume = 0.9f,
                    isPlaying = true,
                    accentColor = accentColor,
                    colors = autoColors,
                    barCount = 24,
                )
                drawCircle(color = autoColors.cardSurfaceTop, radius = innerR, center = center)
            }

            VisualizerStyle.AMBIENT_GLOW -> {
                val rectSize = innerR * 1.85f
                drawAmbientGlowHalo(
                    artSizePx = rectSize,
                    cornerPx = 6.dp.toPx(),
                    maxOutset = ((size.minDimension - rectSize) / 2f - 1.dp.toPx()).coerceAtLeast(4.dp.toPx()),
                    bands = PREVIEW_SAMPLE_BANDS,
                    overallEnergy = 0.75f,
                    bassEnergy = 0.82f,
                    accentColor = accentColor,
                    peakHighlightColor = autoColors.vizCyan,
                    volume = 0.9f,
                    isPlaying = true,
                    liveActive = true,
                )
                drawRoundRect(
                    color = autoColors.cardSurfaceTop,
                    topLeft = Offset(center.x - rectSize / 2f, center.y - rectSize / 2f),
                    size = Size(rectSize, rectSize),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
            }

            VisualizerStyle.DUAL_PULSE -> {
                drawPulseRings(
                    center = center,
                    baseRadius = innerR,
                    maxOutset = previewOutset,
                    bands = PREVIEW_SAMPLE_BANDS,
                    pulseProgress = 0.35f,
                    phase = 0.5f,
                    bass = 0.82f,
                    volume = 0.9f,
                    isPlaying = true,
                    accentColor = accentColor,
                    colors = autoColors,
                )
                drawCircle(color = autoColors.cardSurfaceTop, radius = innerR, center = center)
            }
        }
    }
}

private fun fillBandsInto(
    out: FloatArray,
    spectrum: AudioSpectrumState,
    liveActive: Boolean,
    isPlaying: Boolean,
    phase: Float,
    volume: Float,
) {
    if (liveActive && spectrum.bands.isNotEmpty()) {
        val src = spectrum.bands
        val srcSize = src.size
        for (i in out.indices) {
            out[i] = if (i < srcSize) src[i] else 0f
        }
        return
    }
    if (!isPlaying || volume <= 0.01f) {
        out.fill(0f)
        return
    }
    // Rhythmic harmonic ripple scaled by real volume when live Visualizer capture is unavailable
    val beat = 0.5f + 0.5f * sin(phase * 2f)
    val countFloat = out.size.toFloat()
    for (i in out.indices) {
        val angle = (i / countFloat) * TWO_PI
        val wave = 0.24f +
            0.28f * beat +
            0.22f * sin(angle * 2f + phase * 1.8f) +
            0.16f * cos(angle * 3f - phase * 2.4f)
        out[i] = wave.coerceIn(0.08f, 0.94f)
    }
}

private fun DrawScope.drawSilkWaves(
    center: Offset,
    baseRadius: Float,
    maxOutset: Float,
    bands: FloatArray,
    phase: Float,
    volume: Float,
    isPlaying: Boolean,
    colors: AutomotiveColors,
    path: Path,
    brushCache: SilkBrushCache,
    layerCount: Int = 12,
    strokeWidthPx: Float = 1.15.dp.toPx(),
) {
    val activeFactor = if (isPlaying) volume else volume * 0.22f
    val rawMaxReach = baseRadius * (0.14f + 0.58f * activeFactor)
    // Guarantee outermost silk contour stays strictly within canvas bounds (3dp offset + 0.56*reach + 0.76*1.1*reach)
    val safeMaxReach = ((maxOutset - 3.dp.toPx() - strokeWidthPx).coerceAtLeast(2f)) / 1.42f
    val maxReach = minOf(rawMaxReach, safeMaxReach)
    val sweepBrush = brushCache.sweepBrush(center, colors)

    // Soft ambient radial glow beneath the silk contours
    if (activeFactor > 0.02f) {
        val ambientRadius = (baseRadius + maxReach * 1.12f).coerceAtMost(baseRadius + maxOutset)
        drawCircle(
            brush = Brush.radialGradient(
                0f to colors.vizViolet.copy(alpha = 0f),
                0.58f to colors.vizBlue.copy(alpha = 0.14f * activeFactor),
                0.82f to colors.vizMagenta.copy(alpha = 0.09f * activeFactor),
                1f to colors.vizCyan.copy(alpha = 0f),
                center = center,
                radius = ambientRadius,
            ),
            radius = ambientRadius,
            center = center,
        )
    }

    // Crisp double inner border ring around the circular art (matches reference image)
    drawCircle(
        brush = sweepBrush,
        radius = baseRadius + 2.dp.toPx(),
        center = center,
        alpha = (0.35f + 0.55f * activeFactor).coerceIn(0f, 0.92f),
        style = Stroke(width = 1.6.dp.toPx()),
    )

    val bandCount = bands.size.coerceAtLeast(1)
    val stroke = Stroke(width = strokeWidthPx)

    for (layer in 0 until layerCount) {
        val layerFrac = (layer + 1).toFloat() / layerCount.toFloat()
        val baseOffset = baseRadius + 3.dp.toPx() + (layerFrac * maxReach * 0.56f)
        val waveAmp = maxReach * (0.18f + 0.58f * layerFrac)
        val layerPhase = phase + (layer * 0.18f)
        val alpha = ((0.76f - layerFrac * 0.56f) * (0.28f + 0.72f * activeFactor))
            .coerceIn(0.05f, 0.85f)

        path.reset()
        for (s in 0..SILK_SEGMENTS) {
            val theta = SILK_THETA[s]
            val bandPos = (s.toFloat() / SILK_SEGMENTS.toFloat()) * bandCount
            val b0Idx = bandPos.toInt() % bandCount
            val b1Idx = (b0Idx + 1) % bandCount
            val b0 = bands[b0Idx]
            val interpBand = b0 + (bands[b1Idx] - b0) * (bandPos - bandPos.toInt())

            val lobe = (0.5f + 0.5f * sin(theta * 7f + layerPhase)) * 0.55f +
                (0.5f + 0.5f * cos(theta * 4f - layerPhase * 0.8f)) * 0.45f
            val r = baseOffset + waveAmp * (interpBand * 0.88f + lobe * 0.22f * activeFactor)
            val x = center.x + r * SILK_COS[s]
            val y = center.y + r * SILK_SIN[s]
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        drawPath(
            path = path,
            brush = sweepBrush,
            alpha = alpha,
            style = stroke,
        )
    }
}

private fun DrawScope.drawPrismRgb(
    center: Offset,
    baseRadius: Float,
    maxOutset: Float,
    bass: Float,
    mid: Float,
    treble: Float,
    phase: Float,
    volume: Float,
    isPlaying: Boolean,
    colors: AutomotiveColors,
    path: Path,
    highlightColor: Color,
    ringThicknessPx: Float = 9.dp.toPx(),
) {
    val activeFactor = if (isPlaying) volume else volume * 0.25f
    val effectiveThickness = ringThicknessPx.coerceAtMost((maxOutset * 0.36f).coerceAtLeast(3.dp.toPx()))
    val rawMaxDeform = baseRadius * (0.06f + 0.24f * activeFactor)
    // Peak extent: ringThickness*0.38 + amp*0.72 + amp*0.28 + ringThickness*0.5 <= maxOutset (amp <= 1.43*maxDeform)
    val safeMaxDeform = ((maxOutset - effectiveThickness * 0.92f).coerceAtLeast(2f)) / 1.45f
    val maxDeform = minOf(rawMaxDeform, safeMaxDeform)
    val baseRingR = baseRadius + effectiveThickness * 0.38f
    val blendMode = if (colors.isDark) BlendMode.Plus else BlendMode.SrcOver
    val channelAlpha = if (colors.isDark) {
        (0.45f + 0.55f * activeFactor).coerceIn(0.25f, 1f)
    } else {
        (0.32f + 0.45f * activeFactor).coerceIn(0.2f, 0.78f)
    }

    val stroke = Stroke(width = effectiveThickness, cap = StrokeCap.Round)

    fun drawRgbChannel(color: Color, energy: Float, phaseOffset: Float, harmonic: Float) {
        val amp = maxDeform * (0.18f + 1.25f * energy)
        val offsetX = cos(phase * 0.8f + phaseOffset) * (amp * 0.28f)
        val offsetY = sin(phase * 0.8f + phaseOffset) * (amp * 0.28f)
        path.reset()
        for (s in 0..PRISM_SEGMENTS) {
            val theta = PRISM_THETA[s]
            val wobble = 0.55f * sin(theta * harmonic + phase + phaseOffset) +
                0.45f * cos(theta * 2f - phase * 0.9f + phaseOffset)
            val r = baseRingR + (amp * 0.72f * wobble).coerceAtLeast(-effectiveThickness * 0.2f)
            val x = center.x + offsetX + r * PRISM_COS[s]
            val y = center.y + offsetY + r * PRISM_SIN[s]
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path = path,
            color = color.copy(alpha = channelAlpha),
            style = stroke,
            blendMode = blendMode,
        )
    }

    if (colors.isDark) {
        // Cover the full canvas in the offscreen Plus layer so additive RGB overlaps never clip flat
        drawIntoCanvas { canvas ->
            val saved = canvas.nativeCanvas.saveLayer(
                0f,
                0f,
                size.width,
                size.height,
                null,
            )
            drawRgbChannel(colors.vizRed, bass, 0f, 3f)
            drawRgbChannel(colors.vizGreen, mid, 2.09f, 4f)
            drawRgbChannel(colors.vizRgbBlue, treble, 4.19f, 5f)
            canvas.nativeCanvas.restoreToCount(saved)
        }
    } else {
        drawRgbChannel(colors.vizRed, bass, 0f, 3f)
        drawRgbChannel(colors.vizGreen, mid, 2.09f, 4f)
        drawRgbChannel(colors.vizRgbBlue, treble, 4.19f, 5f)
    }

    // Crisp bright inner ring hugging the circular album art (matches image_245ee8ba.png)
    drawCircle(
        color = highlightColor.copy(alpha = (0.65f + 0.30f * activeFactor).coerceIn(0f, 0.95f)),
        radius = baseRadius + 1.5.dp.toPx(),
        center = center,
        style = Stroke(width = 2.6.dp.toPx()),
    )
}

private fun DrawScope.drawRadialBars(
    center: Offset,
    baseRadius: Float,
    maxOutset: Float,
    bands: FloatArray,
    volume: Float,
    isPlaying: Boolean,
    accentColor: Color,
    colors: AutomotiveColors,
    barCount: Int = DEFAULT_RADIAL_BARS,
) {
    val activeFactor = if (isPlaying) volume else volume * 0.22f
    val innerGap = 5.dp.toPx().coerceAtMost(maxOutset * 0.25f)
    val startR = baseRadius + innerGap
    val barWidth = (2.dp.toPx() * (if (barCount < 30) 1.0f else 1.3f))
    val rawMaxBarLen = baseRadius * (0.10f + 0.56f * activeFactor)
    val safeMaxBarLen = (maxOutset - innerGap - 3.dp.toPx() - barWidth * 0.5f).coerceAtLeast(2f)
    val maxBarLen = minOf(rawMaxBarLen, safeMaxBarLen)
    val bandCount = bands.size.coerceAtLeast(1)
    val useLookup = barCount == DEFAULT_RADIAL_BARS

    drawCircle(
        color = accentColor.copy(alpha = 0.22f + 0.35f * activeFactor),
        radius = baseRadius + 2.dp.toPx(),
        center = center,
        style = Stroke(width = 1.4.dp.toPx()),
    )

    for (i in 0 until barCount) {
        val mirroredIdx = if (i < barCount / 2) i else (barCount - 1 - i)
        val bandFrac = mirroredIdx.toFloat() / (barCount / 2f).coerceAtLeast(1f)
        val bandValue = bands[(bandFrac * bandCount).toInt().coerceIn(0, bandCount - 1)]
        val barLen = (3.dp.toPx() + maxBarLen * bandValue).coerceAtLeast(2.dp.toPx())

        val cosT: Float
        val sinT: Float
        if (useLookup) {
            cosT = RADIAL_COS[i]
            sinT = RADIAL_SIN[i]
        } else {
            val theta = (i.toFloat() / barCount.toFloat()) * TWO_PI - (PI / 2.0).toFloat()
            cosT = cos(theta)
            sinT = sin(theta)
        }
        val start = Offset(center.x + startR * cosT, center.y + startR * sinT)
        val end = Offset(center.x + (startR + barLen) * cosT, center.y + (startR + barLen) * sinT)

        val barColor = lerp(
            colors.vizCyan,
            colors.vizMagenta,
            bandFrac.coerceIn(0f, 1f),
        )
        drawLine(
            color = barColor.copy(alpha = (0.30f + 0.65f * activeFactor * (0.4f + bandValue * 0.6f)).coerceIn(0f, 0.95f)),
            start = start,
            end = end,
            strokeWidth = barWidth,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawAmbientGlowHalo(
    artSizePx: Float,
    cornerPx: Float,
    maxOutset: Float,
    bands: FloatArray,
    overallEnergy: Float,
    bassEnergy: Float,
    accentColor: Color,
    peakHighlightColor: Color,
    volume: Float,
    isPlaying: Boolean,
    liveActive: Boolean,
) {
    val volStrength = if (isPlaying) volume else volume * 0.25f
    if (volStrength <= 0.01f) return

    val left = (size.width - artSizePx) / 2f
    val top = (size.height - artSizePx) / 2f
    val maxGlowLength = (artSizePx * 0.28f)
        .coerceIn(14.dp.toPx(), 46.dp.toPx())
        .coerceAtMost(maxOutset.coerceAtLeast(4.dp.toPx()))
    val dynamicSpread = (maxGlowLength * (0.12f + 0.56f * volStrength + overallEnergy * 0.52f * volStrength))
        .coerceAtMost(maxOutset)
    val baseAlpha = ((0.08f + 0.30f * volStrength + bassEnergy * 0.24f * volStrength) *
        if (isPlaying) 1f else 0.45f).coerceIn(0f, 0.68f)

    for (idx in 0 until AMBIENT_GLOW_LAYERS.size step 2) {
        val outset = dynamicSpread * AMBIENT_GLOW_LAYERS[idx]
        val alpha = baseAlpha * AMBIENT_GLOW_LAYERS[idx + 1]
        drawRoundRect(
            color = accentColor.copy(alpha = alpha),
            topLeft = Offset(left - outset, top - outset),
            size = Size(artSizePx + outset * 2f, artSizePx + outset * 2f),
            cornerRadius = CornerRadius(cornerPx + outset * 0.72f, cornerPx + outset * 0.72f),
        )
    }

    if (isPlaying && bands.isNotEmpty() && (liveActive || volStrength > 0.05f)) {
        val bandCount = bands.size
        val plumeBaseReach = maxGlowLength * (0.34f + 0.40f * volume)
        val plumeDynamicReach = maxGlowLength * (0.82f * volume)
        val cornerInset = cornerPx * 0.55f
        val usable = (artSizePx - cornerInset * 2f).coerceAtLeast(1f)

        fun drawGlowPlume(anchor: Offset, bandValue: Float, brighten: Float) {
            val amplitude = bandValue.coerceIn(0f, 1f)
            val radius = (plumeBaseReach + plumeDynamicReach * amplitude).coerceAtMost(maxOutset)
            val alpha = ((0.08f + amplitude * 0.42f) * volume).coerceIn(0f, 0.56f)
            if (alpha <= 0.01f || radius <= 2f) return
            val plumeColor = lerp(accentColor, peakHighlightColor, brighten * amplitude * 0.22f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        plumeColor.copy(alpha = alpha),
                        plumeColor.copy(alpha = alpha * 0.34f),
                        plumeColor.copy(alpha = 0f),
                    ),
                    center = anchor,
                    radius = radius,
                ),
                radius = radius,
                center = anchor,
            )
        }

        val perEdge = 4
        for (i in 0 until perEdge) {
            val t = (i + 0.5f) / perEdge.toFloat()
            drawGlowPlume(Offset(left + cornerInset + usable * t, top + artSizePx), bands[i % bandCount], 0.25f)
            drawGlowPlume(Offset(left, top + cornerInset + usable * (1f - t)), bands[(i + 1) % bandCount], 0.35f)
            drawGlowPlume(Offset(left + cornerInset + usable * t, top), bands[(bandCount - 1 - i).coerceAtLeast(0)], 0.65f)
            drawGlowPlume(Offset(left + artSizePx, top + cornerInset + usable * (1f - t)), bands[(bandCount - 2 - i).coerceAtLeast(0)], 0.50f)
        }
    }
}

private fun DrawScope.drawPulseRings(
    center: Offset,
    baseRadius: Float,
    maxOutset: Float,
    bands: FloatArray,
    pulseProgress: Float,
    phase: Float,
    bass: Float,
    volume: Float,
    isPlaying: Boolean,
    accentColor: Color,
    colors: AutomotiveColors,
) {
    val activeFactor = if (isPlaying) volume else volume * 0.22f
    val rawMaxExpansion = baseRadius * (0.20f + 0.48f * activeFactor)
    val safeMaxExpansion = ((maxOutset - 5.dp.toPx()).coerceAtLeast(2f)) / 1.12f
    val maxExpansion = minOf(rawMaxExpansion, safeMaxExpansion)

    // 3 expanding sonar pulse rings driven by bass + playback progress
    for (ring in 0 until 3) {
        val progress = (pulseProgress + ring / 3f) % 1f
        val r = baseRadius + 3.dp.toPx() + progress * maxExpansion * (0.55f + 0.55f * bass)
        val alpha = ((1f - progress) * (0.20f + 0.60f * activeFactor * (0.65f + 0.35f * bass))).coerceIn(0f, 0.85f)
        val ringColor = lerp(colors.vizCyan, colors.vizMagenta, progress)
        drawCircle(
            color = ringColor.copy(alpha = alpha),
            radius = r,
            center = center,
            style = Stroke(width = ((2.2f + 1.4f * bass) - progress * 1.2f).coerceAtLeast(1f).dp.toPx()),
        )
    }

    // 6 orbiting frequency arcs around the circular artwork
    val bandCount = bands.size.coerceAtLeast(1)
    val arcRadius = baseRadius + 6.dp.toPx() + bass * maxExpansion * 0.18f
    val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
    val rotationDeg = (phase / TWO_PI) * 360f
    for (i in 0 until 6) {
        val band = bands[(i * 2) % bandCount]
        val sweep = (18f + 28f * band * activeFactor).coerceAtMost(48f)
        val startAngle = rotationDeg + i * 60f - sweep / 2f
        val color = lerp(accentColor, colors.vizCyan, (i / 5f))
        drawArc(
            color = color.copy(alpha = (0.28f + 0.58f * activeFactor * (0.4f + band * 0.6f)).coerceIn(0f, 0.9f)),
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
