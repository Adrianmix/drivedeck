package com.example.ui.components

import android.graphics.RectF
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LauncherPreferences
import com.example.data.VisualizerColorMode
import com.example.data.VisualizerStyle
import com.example.media.AudioSpectrumState
import com.example.ui.theme.AutomotiveColors
import com.example.ui.theme.DriveDeckTheme
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TWO_PI = (PI * 2.0).toFloat()
private const val SILK_SEGMENTS = 64
private const val PRISM_SEGMENTS = 72
private const val DEFAULT_RADIAL_BARS = 44
private const val BAND_COUNT = 12
private const val NORMAL_VISUALIZER_STRENGTH = 0.85f
private const val IDLE_VISUALIZER_STRENGTH = 0.62f
private const val ONE_TWENTY_DEG = (TWO_PI / 3.0).toFloat()
private const val TWO_FORTY_DEG = (TWO_PI * 2.0 / 3.0).toFloat()

private val PURE_PRISM_RED = Color(0xFFFF0000)
private val PURE_PRISM_GREEN = Color(0xFF00FF00)
private val PURE_PRISM_BLUE = Color(0xFF0000FF)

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

private val AMBIENT_GLOW_LAYERS = floatArrayOf(1.0f, 0.18f, 0.68f, 0.34f, 0.40f, 0.48f, 0.18f, 0.64f)
private val PREVIEW_SAMPLE_BANDS = floatArrayOf(
    0.85f, 0.45f, 0.72f, 0.92f, 0.50f, 0.78f, 0.42f, 0.88f, 0.62f, 0.76f, 0.48f, 0.82f,
)

private class VisualizerDrawCache {
    val path = Path()
    val bandBuffer = FloatArray(BAND_COUNT)
    val layerRect = RectF()

    private var lastSweepCenter: Offset = Offset.Unspecified
    private var lastSweepHash: Int = 0
    private var cachedSweep: Brush? = null

    private var lastRadialCenter: Offset = Offset.Unspecified
    private var lastRadialRadius: Float = -1f
    private var lastEdgeStop: Float = -1f
    private var lastRadialHash: Int = 0
    private var cachedSilkRadial: Brush? = null

    private var lastPlumeColor: Color = Color.Unspecified
    private var cachedPlumeBrush: Brush? = null

    private var lastSilkStrokeW: Float = -1f
    private var cachedSilkStroke: Stroke? = null
    private var lastCollarStrokeW: Float = -1f
    private var cachedCollarStroke: Stroke? = null

    fun sweepBrush(center: Offset, colors: AutomotiveColors): Brush {
        val hash = ((colors.vizCyan.hashCode() * 31 + colors.vizBlue.hashCode()) * 31 +
            colors.vizViolet.hashCode()) * 31 + colors.vizMagenta.hashCode()
        val existing = cachedSweep
        if (existing != null && center == lastSweepCenter && hash == lastSweepHash) {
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
        lastSweepCenter = center
        lastSweepHash = hash
        cachedSweep = created
        return created
    }

    fun silkRadialBrush(
        center: Offset,
        radius: Float,
        edgeStop: Float,
        colors: AutomotiveColors,
    ): Brush {
        val hash = ((colors.vizViolet.hashCode() * 31 + colors.vizBlue.hashCode()) * 31 +
            colors.vizMagenta.hashCode()) * 31 + colors.vizCyan.hashCode()
        val existing = cachedSilkRadial
        if (existing != null &&
            center == lastRadialCenter &&
            radius == lastRadialRadius &&
            edgeStop == lastEdgeStop &&
            hash == lastRadialHash
        ) {
            return existing
        }
        val created = Brush.radialGradient(
            0f to colors.vizViolet.copy(alpha = 0.30f),
            edgeStop to colors.vizBlue.copy(alpha = 0.24f),
            (edgeStop + (1f - edgeStop) * 0.55f) to colors.vizMagenta.copy(alpha = 0.11f),
            1f to colors.vizCyan.copy(alpha = 0f),
            center = center,
            radius = radius,
        )
        lastRadialCenter = center
        lastRadialRadius = radius
        lastEdgeStop = edgeStop
        lastRadialHash = hash
        cachedSilkRadial = created
        return created
    }

    fun unitPlumeBrush(color: Color): Brush {
        val existing = cachedPlumeBrush
        if (existing != null && color == lastPlumeColor) return existing
        val created = Brush.radialGradient(
            colors = listOf(
                color,
                color.copy(alpha = 0.34f),
                color.copy(alpha = 0f),
            ),
            center = Offset.Zero,
            radius = 1f,
        )
        lastPlumeColor = color
        cachedPlumeBrush = created
        return created
    }

    fun silkStroke(widthPx: Float): Stroke {
        val existing = cachedSilkStroke
        if (existing != null && widthPx == lastSilkStrokeW) return existing
        return Stroke(width = widthPx).also {
            lastSilkStrokeW = widthPx
            cachedSilkStroke = it
        }
    }

    fun collarStroke(widthPx: Float): Stroke {
        val existing = cachedCollarStroke
        if (existing != null && widthPx == lastCollarStrokeW) return existing
        return Stroke(width = widthPx).also {
            lastCollarStrokeW = widthPx
            cachedCollarStroke = it
        }
    }
}

/**
 * Renders the selected audio-reactive visualizer frame around album artwork.
 * Collects [audioSpectrumFlow] and reads animation phase inside the draw scope
 * so the 60 fps visualizer loop never triggers parent/sibling recompositions.
 * When [isActive] is false (hidden under a full-screen overlay), animations pause.
 */
@Composable
fun AlbumVisualizerBackdrop(
    style: VisualizerStyle,
    audioSpectrumFlow: StateFlow<AudioSpectrumState>,
    isPlaying: Boolean,
    accentColor: Color,
    peakHighlightColor: Color,
    artworkSize: Dp,
    cornerRadiusDp: Dp,
    intensity: Float = LauncherPreferences.DEFAULT_VISUALIZER_INTENSITY,
    visualizerScale: Float = LauncherPreferences.DEFAULT_VISUALIZER_SCALE,
    colorMode: VisualizerColorMode = VisualizerColorMode.AUTO,
    manualColorArgb: Long = LauncherPreferences.DEFAULT_VISUALIZER_MANUAL_COLOR_ARGB,
    idleModeEnabled: Boolean = true,
    isActive: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val spectrumState = audioSpectrumFlow.collectAsStateWithLifecycle()

    val staticZero = remember { mutableFloatStateOf(0f) }
    val phaseState: State<Float>
    val pulsePhaseState: State<Float>
    val shouldAnimate = isActive && (isPlaying || (idleModeEnabled && !isPerfMode))

    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "visualizer_clock")
        phaseState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = TWO_PI,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "visualizer_phase_angle",
        )
        pulsePhaseState = if (style == VisualizerStyle.DUAL_PULSE) {
            infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "visualizer_pulse_progress",
            )
        } else {
            staticZero
        }
    } else {
        phaseState = staticZero
        pulsePhaseState = staticZero
    }

    val safeIntensity = LauncherPreferences.clampVisualizerIntensity(intensity)
    val safeScale = LauncherPreferences.clampVisualizerScale(visualizerScale)
    val manualColor = remember(manualColorArgb) { Color(manualColorArgb) }
    val resolvedAccent = if (colorMode == VisualizerColorMode.MANUAL) manualColor else accentColor
    val resolvedPulseSecondary = if (colorMode == VisualizerColorMode.MANUAL) {
        lerp(manualColor, Color.White, 0.35f)
    } else {
        autoColors.vizMagenta
    }
    val baseStrength = when {
        isPlaying -> NORMAL_VISUALIZER_STRENGTH
        idleModeEnabled -> IDLE_VISUALIZER_STRENGTH
        else -> 0.35f
    }
    val strength = (baseStrength * safeIntensity).coerceIn(0.28f, 1.75f)
    val drawCache = remember { VisualizerDrawCache() }

    Canvas(modifier = modifier.graphicsLayer { }) {
        val phase = phaseState.value
        val pulsePhase = pulsePhaseState.value
        val spectrum = spectrumState.value
        val liveActive = isPlaying && spectrum.isLiveActive

        val center = Offset(size.width / 2f, size.height / 2f)
        val artPx = artworkSize.toPx()
        val artRadius = artPx / 2f
        val bandBuffer = drawCache.bandBuffer

        fillBandsInto(
            out = bandBuffer,
            spectrum = spectrum,
            liveActive = liveActive,
            isPlaying = isPlaying,
            phase = phase,
            intensity = safeIntensity,
        )
        val harmonics = computeVisualizerHarmonics(
            phase = phase,
            isPlaying = isPlaying,
            intensity = safeIntensity,
        )
        val energy = if (liveActive) {
            (spectrum.overallEnergy * safeIntensity).coerceIn(0.08f, 1.4f)
        } else {
            harmonics.energy
        }
        val bass = if (liveActive) {
            (spectrum.bassEnergy * safeIntensity).coerceIn(0.08f, 1.4f)
        } else {
            harmonics.bass
        }
        val mid = if (liveActive) {
            (spectrum.midEnergy * safeIntensity).coerceIn(0.08f, 1.4f)
        } else {
            harmonics.mid
        }
        val treble = if (liveActive) {
            (spectrum.trebleEnergy * safeIntensity).coerceIn(0.08f, 1.4f)
        } else {
            harmonics.treble
        }

        val maxOutset = ((size.minDimension / 2f) - artRadius - 2.dp.toPx()).coerceAtLeast(4.dp.toPx())

        when (style) {
            VisualizerStyle.SILK_WAVES -> drawSilkWaves(
                center = center,
                baseRadius = artRadius,
                maxOutset = maxOutset,
                bands = bandBuffer,
                phase = phase,
                volume = strength,
                colors = autoColors,
                drawCache = drawCache,
            )

            VisualizerStyle.PRISM_RGB -> drawPrismRgb(
                center = center,
                baseRadius = artRadius,
                maxOutset = maxOutset,
                bass = bass,
                mid = mid,
                treble = treble,
                phase = phase,
                volume = strength,
                colors = autoColors,
                path = drawCache.path,
                layerRect = drawCache.layerRect,
                ringThicknessPx = (maxOutset * 0.26f * (0.85f + 0.15f * safeScale))
                    .coerceIn(4.dp.toPx(), 10.dp.toPx()),
                skipSaveLayer = isPerfMode,
            )

            VisualizerStyle.RADIAL_BARS -> drawRadialBars(
                center = center,
                baseRadius = artRadius,
                maxOutset = maxOutset,
                bands = bandBuffer,
                volume = strength,
                accentColor = accentColor,
                colors = autoColors,
                collarStroke = drawCache.collarStroke(3.dp.toPx()),
            )

            VisualizerStyle.AMBIENT_GLOW -> drawAmbientGlowHalo(
                artSizePx = artPx,
                cornerPx = cornerRadiusDp.toPx(),
                maxOutset = maxOutset,
                bands = bandBuffer,
                overallEnergy = energy,
                bassEnergy = bass,
                accentColor = resolvedAccent,
                peakHighlightColor = if (colorMode == VisualizerColorMode.MANUAL) resolvedPulseSecondary else peakHighlightColor,
                volume = strength,
                liveActive = liveActive,
                drawCache = drawCache,
            )

            VisualizerStyle.DUAL_PULSE -> drawPulseRings(
                center = center,
                baseRadius = artRadius,
                maxOutset = maxOutset,
                bands = bandBuffer,
                pulseProgress = pulsePhase,
                phase = phase,
                bass = bass,
                volume = strength,
                accentColor = resolvedAccent,
                ringPrimaryColor = if (colorMode == VisualizerColorMode.MANUAL) resolvedAccent else autoColors.vizCyan,
                ringSecondaryColor = resolvedPulseSecondary,
                colors = autoColors,
                collarStroke = drawCache.collarStroke(3.2.dp.toPx()),
            )

            VisualizerStyle.SPECTRUM_DOTS -> drawSpectrumDots(
                center = center,
                baseRadius = artRadius,
                maxOutset = maxOutset,
                bands = bandBuffer,
                phase = phase,
                volume = strength,
                accentColor = resolvedAccent,
                colors = autoColors,
                collarStroke = drawCache.collarStroke(2.6.dp.toPx()),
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
    val drawCache = remember { VisualizerDrawCache() }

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
                    colors = autoColors,
                    drawCache = drawCache,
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
                    bass = 0.92f,
                    mid = 0.88f,
                    treble = 0.90f,
                    phase = 0.55f,
                    volume = 1.0f,
                    colors = autoColors,
                    path = drawCache.path,
                    layerRect = drawCache.layerRect,
                    ringThicknessPx = 3.2.dp.toPx(),
                )
                drawCircle(color = autoColors.cardSurfaceTop, radius = innerR, center = center)
            }

            VisualizerStyle.RADIAL_BARS -> {
                drawRadialBars(
                    center = center,
                    baseRadius = innerR,
                    maxOutset = previewOutset,
                    bands = PREVIEW_SAMPLE_BANDS,
                    volume = 0.9f,
                    accentColor = accentColor,
                    colors = autoColors,
                    collarStroke = drawCache.collarStroke(3.dp.toPx()),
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
                    liveActive = true,
                    drawCache = drawCache,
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
                    accentColor = accentColor,
                    colors = autoColors,
                    collarStroke = drawCache.collarStroke(3.2.dp.toPx()),
                )
                drawCircle(color = autoColors.cardSurfaceTop, radius = innerR, center = center)
            }

            VisualizerStyle.SPECTRUM_DOTS -> {
                drawSpectrumDots(
                    center = center,
                    baseRadius = innerR,
                    maxOutset = previewOutset,
                    bands = PREVIEW_SAMPLE_BANDS,
                    phase = 0.4f,
                    volume = 0.95f,
                    accentColor = accentColor,
                    colors = autoColors,
                    collarStroke = drawCache.collarStroke(2.4.dp.toPx()),
                    rayCount = 20,
                    maxDotsPerRay = 3,
                )
                drawCircle(color = autoColors.cardSurfaceTop, radius = innerR, center = center)
            }
        }
    }
}

internal data class VisualizerHarmonics(
    val energy: Float,
    val bass: Float,
    val mid: Float,
    val treble: Float,
)

/**
 * Computes periodic harmonic energies using exact integer multipliers of [phase]
 * so the 0..2π animation loop wraps seamlessly without any jump or derivative flip.
 */
internal fun computeVisualizerHarmonics(
    phase: Float,
    isPlaying: Boolean,
    intensity: Float,
): VisualizerHarmonics {
    val energy = (
        if (isPlaying) {
            (0.46f + 0.34f * sin(phase * 2f)) * intensity
        } else {
            (0.28f + 0.16f * sin(phase)) * intensity
        }
        ).coerceIn(0.08f, 1.4f)
    val bass = (
        if (isPlaying) {
            (0.52f + 0.38f * sin(phase * 2f)) * intensity
        } else {
            (0.32f + 0.18f * sin(phase)) * intensity
        }
        ).coerceIn(0.08f, 1.4f)
    val mid = (
        if (isPlaying) {
            (0.44f + 0.32f * sin(phase * 3f + 1.2f)) * intensity
        } else {
            (0.28f + 0.16f * sin(phase * 2f + 1.2f)) * intensity
        }
        ).coerceIn(0.08f, 1.4f)
    val treble = (
        if (isPlaying) {
            (0.38f + 0.28f * sin(phase * 4f + 2.4f)) * intensity
        } else {
            (0.24f + 0.14f * sin(phase * 2f + 2.4f)) * intensity
        }
        ).coerceIn(0.08f, 1.4f)
    return VisualizerHarmonics(energy = energy, bass = bass, mid = mid, treble = treble)
}

internal fun fillBandsInto(
    out: FloatArray,
    spectrum: AudioSpectrumState,
    liveActive: Boolean,
    isPlaying: Boolean,
    phase: Float,
    intensity: Float = 1f,
) {
    if (liveActive && spectrum.bands.isNotEmpty()) {
        val src = spectrum.bands
        val srcSize = src.size
        for (i in out.indices) {
            val raw = if (i < srcSize) src[i] else 0f
            out[i] = (raw * intensity).coerceIn(0f, 1.35f)
        }
        return
    }
    // Smooth harmonic flow using exact integer phase multipliers so 0 and 2π match seamlessly
    val beat = 0.5f + 0.5f * sin(phase * 2f)
    val countFloat = out.size.toFloat()
    val base = if (isPlaying) 0.24f else 0.18f
    val beatAmp = if (isPlaying) 0.28f else 0.18f
    val sinAmp = if (isPlaying) 0.22f else 0.16f
    val cosAmp = if (isPlaying) 0.16f else 0.12f
    val maxBand = (if (isPlaying) 0.96f else 0.70f) * intensity.coerceAtMost(1.35f)
    for (i in out.indices) {
        val angle = (i / countFloat) * TWO_PI
        val wave = (
            base +
                beatAmp * beat +
                sinAmp * sin(angle * 2f + phase * 2f) +
                cosAmp * cos(angle * 3f - phase * 3f)
            ) * intensity
        out[i] = wave.coerceIn(0.08f, maxBand)
    }
}

private fun DrawScope.drawSilkWaves(
    center: Offset,
    baseRadius: Float,
    maxOutset: Float,
    bands: FloatArray,
    phase: Float,
    volume: Float,
    colors: AutomotiveColors,
    drawCache: VisualizerDrawCache,
    layerCount: Int = 12,
    strokeWidthPx: Float = 1.15.dp.toPx(),
) {
    val activeFactor = volume
    val rawMaxReach = maxOutset * (0.52f + 0.46f * activeFactor.coerceAtMost(1.15f))
    val safeMaxReach = ((maxOutset - strokeWidthPx).coerceAtLeast(2f)) / 1.38f
    val maxReach = minOf(rawMaxReach, safeMaxReach)
    val sweepBrush = drawCache.sweepBrush(center, colors)

    // Soft ambient radial glow starting flush behind the artwork edge with cached brush
    if (activeFactor > 0.02f) {
        val ambientRadius = (baseRadius + maxReach * 1.18f).coerceAtMost(baseRadius + maxOutset)
        val edgeStop = (baseRadius / ambientRadius.coerceAtLeast(1f)).coerceIn(0.28f, 0.84f)
        drawCircle(
            brush = drawCache.silkRadialBrush(center, ambientRadius, edgeStop, colors),
            radius = ambientRadius,
            center = center,
            alpha = activeFactor.coerceIn(0f, 1f),
        )
    }

    // Flush inner collar overlapping baseRadius so zero gap ever appears under the artwork
    drawCircle(
        brush = sweepBrush,
        radius = baseRadius,
        center = center,
        alpha = (0.48f + 0.44f * activeFactor).coerceIn(0f, 0.94f),
        style = drawCache.collarStroke(3.2.dp.toPx()),
    )

    val path = drawCache.path
    val bandCount = bands.size.coerceAtLeast(1)
    val stroke = drawCache.silkStroke(strokeWidthPx)

    for (layer in 0 until layerCount) {
        val layerFrac = (layer + 1).toFloat() / layerCount.toFloat()
        val baseOffset = (baseRadius - 0.5.dp.toPx()).coerceAtLeast(0f) + (layerFrac * maxReach * 0.52f)
        val waveAmp = maxReach * (0.18f + 0.58f * layerFrac)
        val layerPhase = phase + (layer * 0.18f)
        val alpha = ((0.80f - layerFrac * 0.54f) * (0.30f + 0.70f * activeFactor))
            .coerceIn(0.06f, 0.88f)

        path.reset()
        for (s in 0..SILK_SEGMENTS) {
            val theta = SILK_THETA[s]
            val bandPos = (s.toFloat() / SILK_SEGMENTS.toFloat()) * bandCount
            val b0Idx = bandPos.toInt() % bandCount
            val b1Idx = (b0Idx + 1) % bandCount
            val b0 = bands[b0Idx]
            val interpBand = b0 + (bands[b1Idx] - b0) * (bandPos - bandPos.toInt())

            val lobe = (0.5f + 0.5f * sin(theta * 7f + layerPhase)) * 0.55f +
                (0.5f + 0.5f * cos(theta * 4f - phase - layer * 0.144f)) * 0.45f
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
    colors: AutomotiveColors,
    path: Path,
    layerRect: RectF,
    ringThicknessPx: Float = 8.dp.toPx(),
    skipSaveLayer: Boolean = false,
) {
    val activeFactor = volume
    val effectiveCore = ringThicknessPx.coerceIn(
        2.8.dp.toPx(),
        (maxOutset * 0.34f).coerceAtLeast(3.dp.toPx()),
    )
    val baseRingR = baseRadius + effectiveCore
    val budget = (maxOutset - effectiveCore - 1.dp.toPx()).coerceAtLeast(2f)
    // Cap drift below half the core thickness so all 3 channels always cover baseRadius,
    // guaranteeing an unbroken solid white ring hugging the artwork with zero gap.
    val maxDrift = minOf(budget * 0.24f, effectiveCore * 0.44f)
    val maxLobe = (budget - maxDrift).coerceAtLeast(1.5f)
    val useAdditive = colors.isDark && !skipSaveLayer
    val blendMode = if (useAdditive) BlendMode.Plus else BlendMode.SrcOver
    val channelAlpha = if (useAdditive) 1f else 0.74f

    fun drawRgbChannel(
        color: Color,
        energy: Float,
        phaseOffset: Float,
        primaryHarmonic: Float,
        secondaryHarmonic: Float,
        primaryDir: Float,
    ) {
        val energyFactor = (0.34f + 0.66f * energy.coerceAtMost(1.15f) * activeFactor.coerceAtMost(1.15f))
            .coerceIn(0.28f, 1.0f)
        val driftAmp = maxDrift * (0.55f + 0.45f * energyFactor)
        val lobeAmp = maxLobe * energyFactor
        val offsetX = cos(phase + phaseOffset) * driftAmp
        val offsetY = sin(phase + phaseOffset) * driftAmp

        path.reset()
        for (s in 0..PRISM_SEGMENTS) {
            val theta = PRISM_THETA[s]
            // Exact integer multipliers (±1f) on phase keep the 0..2π loop completely seamless.
            val wobble = 0.5f + 0.5f * (
                0.62f * sin(theta * primaryHarmonic + primaryDir * phase + phaseOffset) +
                    0.38f * cos(theta * secondaryHarmonic - primaryDir * phase + phaseOffset)
                )
            val r = baseRingR + lobeAmp * wobble
            val x = center.x + offsetX + r * PRISM_COS[s]
            val y = center.y + offsetY + r * PRISM_SIN[s]
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path = path,
            color = if (channelAlpha == 1f) color else color.copy(alpha = channelAlpha),
            blendMode = blendMode,
        )
    }

    if (colors.isDark && !skipSaveLayer) {
        val bound = baseRadius + maxOutset + 2f
        layerRect.set(
            (center.x - bound).coerceAtLeast(0f),
            (center.y - bound).coerceAtLeast(0f),
            (center.x + bound).coerceAtMost(size.width),
            (center.y + bound).coerceAtMost(size.height),
        )
        drawIntoCanvas { canvas ->
            val saved = canvas.nativeCanvas.saveLayer(layerRect, null)
            drawRgbChannel(PURE_PRISM_RED, bass, 0f, 2f, 3f, 1f)
            drawRgbChannel(PURE_PRISM_GREEN, mid, ONE_TWENTY_DEG, 2f, 3f, -1f)
            drawRgbChannel(PURE_PRISM_BLUE, treble, TWO_FORTY_DEG, 3f, 2f, 1f)
            canvas.nativeCanvas.restoreToCount(saved)
        }
    } else {
        drawRgbChannel(PURE_PRISM_RED, bass, 0f, 2f, 3f, 1f)
        drawRgbChannel(PURE_PRISM_GREEN, mid, ONE_TWENTY_DEG, 2f, 3f, -1f)
        drawRgbChannel(PURE_PRISM_BLUE, treble, TWO_FORTY_DEG, 3f, 2f, 1f)
        drawCircle(
            color = Color.White.copy(alpha = if (colors.isDark) 0.90f else 0.92f),
            radius = baseRadius + effectiveCore * 0.42f,
            center = center,
            style = Stroke(width = effectiveCore * 0.84f),
        )
    }
}

private fun DrawScope.drawRadialBars(
    center: Offset,
    baseRadius: Float,
    maxOutset: Float,
    bands: FloatArray,
    volume: Float,
    accentColor: Color,
    colors: AutomotiveColors,
    collarStroke: Stroke,
    barCount: Int = DEFAULT_RADIAL_BARS,
) {
    val activeFactor = volume
    val startR = (baseRadius - 1.5.dp.toPx()).coerceAtLeast(0f)
    val barWidth = (2.dp.toPx() * (if (barCount < 30) 1.0f else 1.3f))
    val rawMaxBarLen = maxOutset * (0.48f + 0.50f * activeFactor.coerceAtMost(1.15f))
    val safeMaxBarLen = (maxOutset - 1.dp.toPx() - barWidth * 0.5f).coerceAtLeast(2f)
    val maxBarLen = minOf(rawMaxBarLen, safeMaxBarLen)
    val bandCount = bands.size.coerceAtLeast(1)
    val useLookup = barCount == DEFAULT_RADIAL_BARS

    drawCircle(
        color = accentColor.copy(alpha = (0.36f + 0.42f * activeFactor).coerceIn(0f, 0.88f)),
        radius = baseRadius,
        center = center,
        style = collarStroke,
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
    liveActive: Boolean,
    drawCache: VisualizerDrawCache,
) {
    val volStrength = volume
    if (volStrength <= 0.01f) return

    val left = (size.width - artSizePx) / 2f
    val top = (size.height - artSizePx) / 2f
    val maxGlowLength = maxOutset.coerceAtLeast(6.dp.toPx())
    val dynamicSpread = (maxGlowLength * (0.28f + 0.42f * volStrength + overallEnergy * 0.38f * volStrength))
        .coerceAtMost(maxOutset)
    val baseAlpha = (0.08f + 0.30f * volStrength + bassEnergy * 0.24f * volStrength)
        .coerceIn(0f, 0.68f)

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

    if (bands.isNotEmpty() && (liveActive || volStrength > 0.05f)) {
        val bandCount = bands.size
        val plumeBaseReach = maxGlowLength * (0.34f + 0.40f * volume)
        val plumeDynamicReach = maxGlowLength * (0.82f * volume)
        val cornerInset = cornerPx * 0.55f
        val usable = (artSizePx - cornerInset * 2f).coerceAtLeast(1f)
        // Single cached unit-radius radial shader transformed per plume (zero per-frame allocations)
        val basePlumeBrush = drawCache.unitPlumeBrush(accentColor)
        val topPlumeBrush = drawCache.unitPlumeBrush(lerp(accentColor, peakHighlightColor, 0.14f))

        fun drawGlowPlume(anchorX: Float, anchorY: Float, bandValue: Float, brush: Brush) {
            val amplitude = bandValue.coerceIn(0f, 1f)
            val radius = (plumeBaseReach + plumeDynamicReach * amplitude).coerceAtMost(maxOutset)
            val alpha = ((0.08f + amplitude * 0.42f) * volume).coerceIn(0f, 0.56f)
            if (alpha <= 0.01f || radius <= 2f) return
            withTransform({
                translate(left = anchorX, top = anchorY)
                scale(scaleX = radius, scaleY = radius, pivot = Offset.Zero)
            }) {
                drawCircle(
                    brush = brush,
                    radius = 1f,
                    center = Offset.Zero,
                    alpha = alpha,
                )
            }
        }

        val perEdge = 4
        for (i in 0 until perEdge) {
            val t = (i + 0.5f) / perEdge.toFloat()
            drawGlowPlume(left + cornerInset + usable * t, top + artSizePx, bands[i % bandCount], basePlumeBrush)
            drawGlowPlume(left, top + cornerInset + usable * (1f - t), bands[(i + 1) % bandCount], basePlumeBrush)
            drawGlowPlume(left + cornerInset + usable * t, top, bands[(bandCount - 1 - i).coerceAtLeast(0)], topPlumeBrush)
            drawGlowPlume(left + artSizePx, top + cornerInset + usable * (1f - t), bands[(bandCount - 2 - i).coerceAtLeast(0)], topPlumeBrush)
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
    accentColor: Color,
    colors: AutomotiveColors,
    collarStroke: Stroke,
    ringPrimaryColor: Color = colors.vizCyan,
    ringSecondaryColor: Color = colors.vizMagenta,
) {
    val activeFactor = volume
    val rawMaxExpansion = maxOutset * (0.50f + 0.46f * activeFactor.coerceAtMost(1.15f))
    val safeMaxExpansion = ((maxOutset - 2.dp.toPx()).coerceAtLeast(2f)) / 1.12f
    val maxExpansion = minOf(rawMaxExpansion, safeMaxExpansion)

    // Flush glowing collar tucked under baseRadius so rings emerge with zero gap
    drawCircle(
        color = ringPrimaryColor.copy(alpha = (0.34f + 0.40f * activeFactor).coerceIn(0f, 0.86f)),
        radius = baseRadius,
        center = center,
        style = collarStroke,
    )

    // 3 expanding sonar pulse rings driven by bass + playback progress
    for (ring in 0 until 3) {
        val progress = (pulseProgress + ring / 3f) % 1f
        val r = (baseRadius - 1.dp.toPx()).coerceAtLeast(0f) + progress * maxExpansion * (0.55f + 0.55f * bass)
        val alpha = ((1f - progress) * (0.28f + 0.62f * activeFactor * (0.65f + 0.35f * bass))).coerceIn(0f, 0.94f)
        val ringColor = lerp(ringPrimaryColor, ringSecondaryColor, progress)
        drawCircle(
            color = ringColor.copy(alpha = alpha),
            radius = r,
            center = center,
            style = Stroke(width = ((2.4f + 1.5f * bass) - progress * 1.2f).coerceAtLeast(1f).dp.toPx()),
        )
    }

    // 6 orbiting frequency arcs tightly hugging the circular artwork
    val bandCount = bands.size.coerceAtLeast(1)
    val arcRadius = baseRadius + 2.dp.toPx() + bass * maxExpansion * 0.16f
    val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
    val rotationDeg = (phase / TWO_PI) * 360f
    for (i in 0 until 6) {
        val band = bands[(i * 2) % bandCount]
        val sweep = (18f + 28f * band * activeFactor).coerceAtMost(48f)
        val startAngle = rotationDeg + i * 60f - sweep / 2f
        val color = lerp(accentColor, ringPrimaryColor, (i / 5f))
        drawArc(
            color = color.copy(alpha = (0.30f + 0.60f * activeFactor * (0.4f + band * 0.6f)).coerceIn(0f, 0.94f)),
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = collarStroke,
        )
    }
}

private fun DrawScope.drawSpectrumDots(
    center: Offset,
    baseRadius: Float,
    maxOutset: Float,
    bands: FloatArray,
    phase: Float,
    volume: Float,
    accentColor: Color,
    colors: AutomotiveColors,
    collarStroke: Stroke,
    rayCount: Int = 28,
    maxDotsPerRay: Int = 4,
) {
    val bandCount = bands.size.coerceAtLeast(1)
    drawCircle(
        color = accentColor.copy(alpha = (0.28f + 0.36f * volume).coerceIn(0f, 0.82f)),
        radius = baseRadius,
        center = center,
        style = collarStroke,
    )

    val usableReach = (maxOutset - 2.dp.toPx()).coerceAtLeast(6.dp.toPx())
    val stepPx = usableReach / (maxDotsPerRay + 0.6f)
    val baseDotR = (stepPx * 0.34f).coerceIn(1.5.dp.toPx(), 3.6.dp.toPx())
    val startR = baseRadius + 3.dp.toPx()

    for (i in 0 until rayCount) {
        val angle = (i.toFloat() / rayCount.toFloat()) * TWO_PI + phase * 0.14f
        val cosA = cos(angle)
        val sinA = sin(angle)
        val band = bands[i % bandCount]
        val energy = (band * volume).coerceIn(0.10f, 1.0f)
        val activeDots = (energy * maxDotsPerRay + 0.55f).toInt().coerceIn(1, maxDotsPerRay)
        val tRay = i.toFloat() / rayCount.toFloat()
        val rayBaseColor = when {
            tRay < 0.33f -> lerp(colors.vizCyan, colors.vizBlue, tRay / 0.33f)
            tRay < 0.66f -> lerp(colors.vizBlue, colors.vizViolet, (tRay - 0.33f) / 0.33f)
            else -> lerp(colors.vizViolet, colors.vizMagenta, (tRay - 0.66f) / 0.34f)
        }
        for (d in 0 until activeDots) {
            val r = startR + d * stepPx
            val isPeak = d == activeDots - 1
            val dotColor = if (isPeak) lerp(rayBaseColor, Color.White, 0.45f) else rayBaseColor
            val alpha = ((0.35f + 0.58f * ((d + 1).toFloat() / maxDotsPerRay)) * volume.coerceAtLeast(0.45f))
                .coerceIn(0.18f, 0.96f)
            drawCircle(
                color = dotColor.copy(alpha = alpha),
                radius = baseDotR * (0.85f + 0.15f * (d.toFloat() / maxDotsPerRay)),
                center = Offset(center.x + cosA * r, center.y + sinA * r),
            )
        }
    }
}

