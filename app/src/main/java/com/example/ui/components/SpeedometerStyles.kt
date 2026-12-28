package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SpeedometerStyle
import com.example.system.SpeedLimitAlert
import com.example.ui.theme.AutomotiveColors
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal const val CLASSIC_START_ANGLE = 135f
internal const val CLASSIC_TOTAL_SWEEP = 270f
internal const val SPORT_START_ANGLE = 150f
internal const val SPORT_TOTAL_SWEEP = 240f
private const val SEGMENT_COUNT = 24
private const val REDLINE_START_FRACTION = 0.78f

@Composable
internal fun speedometerStyleLabel(style: SpeedometerStyle): String = when (style) {
    SpeedometerStyle.ARC_CLASSIC -> stringResource(R.string.speedometer_style_arc_classic)
    SpeedometerStyle.ANALOG_NEEDLE -> stringResource(R.string.speedometer_style_analog_needle)
    SpeedometerStyle.SEGMENTED_LED -> stringResource(R.string.speedometer_style_segmented_led)
    SpeedometerStyle.DIGITAL_MINIMAL -> stringResource(R.string.speedometer_style_digital_minimal)
    SpeedometerStyle.SPORT_TACH -> stringResource(R.string.speedometer_style_sport_tach)
    SpeedometerStyle.HORIZON_DUAL -> stringResource(R.string.speedometer_style_horizon_dual)
}

@Composable
internal fun StyledSpeedGaugeDial(
    style: SpeedometerStyle,
    gaugeSize: Dp,
    animatedFraction: Float,
    displaySpeed: Int,
    unitLabel: String,
    limitAlert: SpeedLimitAlert,
    ringHaloColor: Color,
    ringHaloAlpha: Float,
    arcStart: Color,
    arcEnd: Color,
    glowColor: Color,
    speedTextColor: Color,
) {
    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val hasLimitGlow = ringHaloAlpha > 0.01f
    val alertAccent = when (limitAlert) {
        SpeedLimitAlert.EXCEEDED -> autoColors.speedWarning
        SpeedLimitAlert.APPROACHING -> autoColors.speedCaution
        SpeedLimitAlert.NONE -> null
    }

    val speedFontSp = when (style) {
        SpeedometerStyle.DIGITAL_MINIMAL -> (gaugeSize.value * 0.37f).coerceIn(30f, 88f)
        SpeedometerStyle.ANALOG_NEEDLE -> (gaugeSize.value * 0.25f).coerceIn(22f, 60f)
        SpeedometerStyle.SPORT_TACH -> (gaugeSize.value * 0.31f).coerceIn(26f, 74f)
        SpeedometerStyle.SEGMENTED_LED -> (gaugeSize.value * 0.29f).coerceIn(25f, 70f)
        SpeedometerStyle.ARC_CLASSIC -> (gaugeSize.value * 0.30f).coerceIn(26f, 72f)
        SpeedometerStyle.HORIZON_DUAL -> (gaugeSize.value * 0.31f).coerceIn(26f, 74f)
    }
    val unitFontSp = when (style) {
        SpeedometerStyle.DIGITAL_MINIMAL -> (gaugeSize.value * 0.095f).coerceIn(10f, 19f)
        SpeedometerStyle.ANALOG_NEEDLE -> (gaugeSize.value * 0.080f).coerceIn(9f, 16f)
        else -> (gaugeSize.value * 0.088f).coerceIn(10f, 18f)
    }

    Box(
        modifier = Modifier.size(gaugeSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (style) {
                SpeedometerStyle.ARC_CLASSIC -> drawClassicArcGauge(
                    autoColors = autoColors,
                    animatedFraction = animatedFraction,
                    hasLimitGlow = hasLimitGlow,
                    ringHaloColor = ringHaloColor,
                    ringHaloAlpha = ringHaloAlpha,
                    arcStart = arcStart,
                    arcEnd = arcEnd,
                    glowColor = glowColor,
                    alertAccent = alertAccent,
                    isPerfMode = isPerfMode,
                )

                SpeedometerStyle.ANALOG_NEEDLE -> drawAnalogNeedleGauge(
                    autoColors = autoColors,
                    animatedFraction = animatedFraction,
                    hasLimitGlow = hasLimitGlow,
                    ringHaloColor = ringHaloColor,
                    ringHaloAlpha = ringHaloAlpha,
                    arcStart = arcStart,
                    arcEnd = arcEnd,
                    glowColor = glowColor,
                    alertAccent = alertAccent,
                    isPerfMode = isPerfMode,
                )

                SpeedometerStyle.SEGMENTED_LED -> drawSegmentedLedGauge(
                    autoColors = autoColors,
                    animatedFraction = animatedFraction,
                    hasLimitGlow = hasLimitGlow,
                    ringHaloColor = ringHaloColor,
                    ringHaloAlpha = ringHaloAlpha,
                    arcStart = arcStart,
                    arcEnd = arcEnd,
                    glowColor = glowColor,
                    alertAccent = alertAccent,
                    isPerfMode = isPerfMode,
                )

                SpeedometerStyle.DIGITAL_MINIMAL -> drawDigitalMinimalGauge(
                    autoColors = autoColors,
                    animatedFraction = animatedFraction,
                    hasLimitGlow = hasLimitGlow,
                    ringHaloColor = ringHaloColor,
                    ringHaloAlpha = ringHaloAlpha,
                    arcStart = arcStart,
                    arcEnd = arcEnd,
                    glowColor = glowColor,
                    alertAccent = alertAccent,
                    isPerfMode = isPerfMode,
                )

                SpeedometerStyle.SPORT_TACH -> drawSportTachGauge(
                    autoColors = autoColors,
                    animatedFraction = animatedFraction,
                    hasLimitGlow = hasLimitGlow,
                    ringHaloColor = ringHaloColor,
                    ringHaloAlpha = ringHaloAlpha,
                    arcStart = arcStart,
                    arcEnd = arcEnd,
                    glowColor = glowColor,
                    alertAccent = alertAccent,
                    isPerfMode = isPerfMode,
                )

                SpeedometerStyle.HORIZON_DUAL -> drawHorizonDualGauge(
                    autoColors = autoColors,
                    animatedFraction = animatedFraction,
                    hasLimitGlow = hasLimitGlow,
                    ringHaloColor = ringHaloColor,
                    ringHaloAlpha = ringHaloAlpha,
                    arcStart = arcStart,
                    arcEnd = arcEnd,
                    glowColor = glowColor,
                    alertAccent = alertAccent,
                    isPerfMode = isPerfMode,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(
                bottom = if (style == SpeedometerStyle.DIGITAL_MINIMAL) gaugeSize * 0.08f else 0.dp,
            ),
        ) {
            Text(
                text = displaySpeed.toString(),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = DisplayFontFamily,
                    fontSize = speedFontSp.sp,
                    lineHeight = (speedFontSp * 1.0f).sp,
                    fontWeight = if (style == SpeedometerStyle.DIGITAL_MINIMAL || style == SpeedometerStyle.SPORT_TACH) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Medium
                    },
                    letterSpacing = (-2).sp,
                    fontFeatureSettings = TabularFigures,
                ),
                color = speedTextColor,
                maxLines = 1,
                modifier = Modifier.testTag("speedometer_value"),
            )
            Text(
                text = unitLabel,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = unitFontSp.sp,
                    fontWeight = if (style == SpeedometerStyle.SPORT_TACH) FontWeight.SemiBold else FontWeight.Normal,
                    letterSpacing = if (style == SpeedometerStyle.DIGITAL_MINIMAL) 1.sp else 0.sp,
                ),
                color = if (style == SpeedometerStyle.DIGITAL_MINIMAL) {
                    (alertAccent ?: autoColors.gaugeArcEnd).copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                modifier = Modifier.testTag("speedometer_unit"),
            )
        }
    }
}

private fun DrawScope.drawAnalogNeedleGauge(
    autoColors: AutomotiveColors,
    animatedFraction: Float,
    hasLimitGlow: Boolean,
    ringHaloColor: Color,
    ringHaloAlpha: Float,
    arcStart: Color,
    arcEnd: Color,
    glowColor: Color,
    alertAccent: Color?,
    isPerfMode: Boolean,
) {
    val diameter = size.minDimension
    val center = Offset(size.width / 2f, size.height / 2f)
    val outerBezelR = diameter * 0.455f
    val trackR = diameter * 0.395f
    val innerRingR = diameter * 0.305f
    val bezelTopLeft = Offset(center.x - outerBezelR, center.y - outerBezelR)
    val bezelSize = Size(outerBezelR * 2f, outerBezelR * 2f)
    val trackTopLeft = Offset(center.x - trackR, center.y - trackR)
    val trackSize = Size(trackR * 2f, trackR * 2f)

    // Subtle metallic dial plate background
    drawCircle(
        color = autoColors.gaugeTrack.copy(alpha = if (hasLimitGlow) 0.24f else 0.16f),
        radius = outerBezelR,
        center = center,
    )

    // Full ambient halo on speed limit alert
    if (hasLimitGlow) {
        drawArc(
            color = ringHaloColor.copy(alpha = 0.22f * ringHaloAlpha),
            startAngle = CLASSIC_START_ANGLE,
            sweepAngle = CLASSIC_TOTAL_SWEEP,
            useCenter = false,
            topLeft = bezelTopLeft,
            size = bezelSize,
            style = Stroke(width = if (isPerfMode) 5.dp.toPx() else 12.dp.toPx(), cap = StrokeCap.Round),
        )
    }

    // Outer instrument bezel ring
    drawCircle(
        color = if (hasLimitGlow) ringHaloColor.copy(alpha = 0.65f * ringHaloAlpha) else autoColors.gaugeTrack,
        radius = outerBezelR,
        center = center,
        style = Stroke(width = 2.dp.toPx()),
    )

    // Inner subtle ring framing the digital speed
    drawCircle(
        color = autoColors.gaugeTrack.copy(alpha = 0.45f),
        radius = innerRingR,
        center = center,
        style = Stroke(width = 1.dp.toPx()),
    )

    // Active progress trail inside outer track
    val activeSweep = (CLASSIC_TOTAL_SWEEP * animatedFraction).coerceIn(0f, CLASSIC_TOTAL_SWEEP)
    if (activeSweep >= 0.8f) {
        val sweepRatio = (activeSweep / 360f).coerceIn(0.01f, 0.99f)
        rotate(degrees = CLASSIC_START_ANGLE, pivot = center) {
            drawArc(
                brush = Brush.sweepGradient(
                    0f to arcStart.copy(alpha = 0.18f),
                    sweepRatio to arcEnd.copy(alpha = 0.58f),
                    1f to arcEnd.copy(alpha = 0.58f),
                    center = center,
                ),
                startAngle = 0f,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = trackTopLeft,
                size = trackSize,
                style = Stroke(width = diameter * 0.055f, cap = StrokeCap.Butt),
            )
        }
    }

    // Classic motorsport scale ticks (0..36, major every 3)
    val tickCount = 36
    for (i in 0..tickCount) {
        val frac = i.toFloat() / tickCount.toFloat()
        val angleRad = (CLASSIC_START_ANGLE + CLASSIC_TOTAL_SWEEP * frac) * (PI / 180.0)
        val isMajor = i % 3 == 0
        val isRedline = frac >= REDLINE_START_FRACTION
        val isLit = animatedFraction > 0.002f && frac <= animatedFraction
        val outerTickR = outerBezelR - diameter * 0.018f
        val innerTickR = outerBezelR - diameter * (if (isMajor) 0.095f else 0.055f)
        val color = when {
            isLit && alertAccent != null -> alertAccent
            isLit && isRedline -> autoColors.speedWarning
            isLit -> autoColors.gaugeTickActive
            isRedline -> autoColors.speedWarning.copy(alpha = if (isMajor) 0.65f else 0.35f)
            else -> autoColors.gaugeTick.copy(alpha = if (isMajor) 0.85f else 0.42f)
        }
        drawLine(
            color = color,
            start = Offset(
                x = center.x + (innerTickR * cos(angleRad)).toFloat(),
                y = center.y + (innerTickR * sin(angleRad)).toFloat(),
            ),
            end = Offset(
                x = center.x + (outerTickR * cos(angleRad)).toFloat(),
                y = center.y + (outerTickR * sin(angleRad)).toFloat(),
            ),
            strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    // Ring-mounted tapered precision needle (never blocks center speed digits)
    val needleAngleRad = (CLASSIC_START_ANGLE + activeSweep) * (PI / 180.0)
    val needleColor = alertAccent ?: if (animatedFraction >= REDLINE_START_FRACTION) {
        autoColors.speedWarning
    } else {
        autoColors.gaugeArcEnd
    }
    val tipR = outerBezelR - diameter * 0.015f
    val baseR = innerRingR - diameter * 0.012f
    val halfBaseAngle = 0.048
    val needlePath = Path().apply {
        moveTo(
            center.x + (tipR * cos(needleAngleRad)).toFloat(),
            center.y + (tipR * sin(needleAngleRad)).toFloat(),
        )
        lineTo(
            center.x + (baseR * cos(needleAngleRad + halfBaseAngle)).toFloat(),
            center.y + (baseR * sin(needleAngleRad + halfBaseAngle)).toFloat(),
        )
        lineTo(
            center.x + (baseR * cos(needleAngleRad - halfBaseAngle)).toFloat(),
            center.y + (baseR * sin(needleAngleRad - halfBaseAngle)).toFloat(),
        )
        close()
    }
    if (!isPerfMode) {
        drawCircle(
            color = needleColor.copy(alpha = 0.24f),
            radius = diameter * 0.075f,
            center = Offset(
                center.x + ((tipR * 0.92f) * cos(needleAngleRad)).toFloat(),
                center.y + ((tipR * 0.92f) * sin(needleAngleRad)).toFloat(),
            ),
        )
    }
    drawPath(path = needlePath, color = needleColor)
    // Bright needle spine highlight
    drawLine(
        color = glowColor.copy(alpha = 0.92f),
        start = Offset(
            center.x + (baseR * cos(needleAngleRad)).toFloat(),
            center.y + (baseR * sin(needleAngleRad)).toFloat(),
        ),
        end = Offset(
            center.x + ((tipR * 0.98f) * cos(needleAngleRad)).toFloat(),
            center.y + ((tipR * 0.98f) * sin(needleAngleRad)).toFloat(),
        ),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawSegmentedLedGauge(
    autoColors: AutomotiveColors,
    animatedFraction: Float,
    hasLimitGlow: Boolean,
    ringHaloColor: Color,
    ringHaloAlpha: Float,
    arcStart: Color,
    arcEnd: Color,
    glowColor: Color,
    alertAccent: Color?,
    isPerfMode: Boolean,
) {
    val diameter = size.minDimension
    val center = Offset(size.width / 2f, size.height / 2f)
    val bandWidth = (diameter * 0.088f).coerceIn(7.dp.toPx(), 18.dp.toPx())
    val arcRadius = (diameter * 0.435f) - (bandWidth / 2f)
    val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

    if (hasLimitGlow) {
        drawArc(
            color = ringHaloColor.copy(alpha = 0.22f * ringHaloAlpha),
            startAngle = CLASSIC_START_ANGLE,
            sweepAngle = CLASSIC_TOTAL_SWEEP,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = bandWidth * if (isPerfMode) 1.6f else 2.6f, cap = StrokeCap.Round),
        )
    }

    val stepAngle = CLASSIC_TOTAL_SWEEP / SEGMENT_COUNT.toFloat()
    val gapAngle = stepAngle * 0.28f
    val segmentSweep = stepAngle - gapAngle
    val litCount = if (animatedFraction <= 0.002f) 0 else {
        (animatedFraction * SEGMENT_COUNT).toInt().coerceAtLeast(1)
    }

    for (i in 0 until SEGMENT_COUNT) {
        val segFrac = (i + 0.5f) / SEGMENT_COUNT.toFloat()
        val startAngle = CLASSIC_START_ANGLE + i * stepAngle + gapAngle / 2f
        val isLit = i < litCount
        val isRedline = segFrac >= REDLINE_START_FRACTION
        val segColor = when {
            isLit && alertAccent != null -> alertAccent
            isLit && isRedline -> autoColors.speedWarning
            isLit -> lerpColor(arcStart, arcEnd, (segFrac / REDLINE_START_FRACTION).coerceIn(0f, 1f))
            hasLimitGlow -> ringHaloColor.copy(alpha = 0.22f * ringHaloAlpha)
            isRedline -> autoColors.speedWarning.copy(alpha = 0.22f)
            else -> autoColors.gaugeTrack.copy(alpha = 0.68f)
        }

        if (isLit && !isPerfMode) {
            drawArc(
                color = (alertAccent ?: if (isRedline) autoColors.speedWarning else glowColor)
                    .copy(alpha = 0.24f),
                startAngle = startAngle,
                sweepAngle = segmentSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = bandWidth * 1.48f, cap = StrokeCap.Butt),
            )
        }

        drawArc(
            color = segColor,
            startAngle = startAngle,
            sweepAngle = segmentSweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = bandWidth, cap = StrokeCap.Butt),
        )
    }

    // Crisp inner hairline ring for instrument structure
    val innerHairlineR = arcRadius - bandWidth * 0.72f
    drawArc(
        color = if (hasLimitGlow) {
            ringHaloColor.copy(alpha = 0.48f * ringHaloAlpha)
        } else {
            autoColors.gaugeTrack.copy(alpha = 0.55f)
        },
        startAngle = CLASSIC_START_ANGLE,
        sweepAngle = CLASSIC_TOTAL_SWEEP,
        useCenter = false,
        topLeft = Offset(center.x - innerHairlineR, center.y - innerHairlineR),
        size = Size(innerHairlineR * 2f, innerHairlineR * 2f),
        style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawDigitalMinimalGauge(
    autoColors: AutomotiveColors,
    animatedFraction: Float,
    hasLimitGlow: Boolean,
    ringHaloColor: Color,
    ringHaloAlpha: Float,
    arcStart: Color,
    arcEnd: Color,
    glowColor: Color,
    alertAccent: Color?,
    isPerfMode: Boolean,
) {
    val diameter = size.minDimension
    val center = Offset(size.width / 2f, size.height / 2f)

    // Soft ambient backdrop on alert or motion
    if (hasLimitGlow) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to ringHaloColor.copy(alpha = 0.22f * ringHaloAlpha),
                0.7f to ringHaloColor.copy(alpha = 0.08f * ringHaloAlpha),
                1f to Color.Transparent,
                center = center,
                radius = diameter * 0.54f,
            ),
            radius = diameter * 0.54f,
            center = center,
        )
    } else if (!isPerfMode && animatedFraction > 0.02f) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to glowColor.copy(alpha = 0.05f + animatedFraction * 0.12f),
                1f to Color.Transparent,
                center = center,
                radius = diameter * 0.5f,
            ),
            radius = diameter * 0.5f,
            center = center,
        )
    }

    // Minimalist HUD corner brackets framing the readout
    val bracketColor = if (hasLimitGlow) {
        ringHaloColor.copy(alpha = 0.72f * ringHaloAlpha)
    } else {
        autoColors.gaugeTrack.copy(alpha = 0.85f)
    }
    val bx = diameter * 0.37f
    val byTop = diameter * 0.25f
    val byBot = diameter * 0.21f
    val leg = diameter * 0.085f
    val strokeW = 1.6.dp.toPx()

    // Top-left
    drawLine(bracketColor, Offset(center.x - bx, center.y - byTop), Offset(center.x - bx + leg, center.y - byTop), strokeW, StrokeCap.Round)
    drawLine(bracketColor, Offset(center.x - bx, center.y - byTop), Offset(center.x - bx, center.y - byTop + leg), strokeW, StrokeCap.Round)
    // Top-right
    drawLine(bracketColor, Offset(center.x + bx, center.y - byTop), Offset(center.x + bx - leg, center.y - byTop), strokeW, StrokeCap.Round)
    drawLine(bracketColor, Offset(center.x + bx, center.y - byTop), Offset(center.x + bx, center.y - byTop + leg), strokeW, StrokeCap.Round)
    // Bottom-left
    drawLine(bracketColor, Offset(center.x - bx, center.y + byBot), Offset(center.x - bx + leg, center.y + byBot), strokeW, StrokeCap.Round)
    drawLine(bracketColor, Offset(center.x - bx, center.y + byBot), Offset(center.x - bx, center.y + byBot - leg), strokeW, StrokeCap.Round)
    // Bottom-right
    drawLine(bracketColor, Offset(center.x + bx, center.y + byBot), Offset(center.x + bx - leg, center.y + byBot), strokeW, StrokeCap.Round)
    drawLine(bracketColor, Offset(center.x + bx, center.y + byBot), Offset(center.x + bx, center.y + byBot - leg), strokeW, StrokeCap.Round)

    // Sleek horizontal speed bar along the lower third
    val barWidth = diameter * 0.80f
    val barHeight = (diameter * 0.052f).coerceIn(5.dp.toPx(), 10.dp.toPx())
    val barLeft = center.x - barWidth / 2f
    val barTop = center.y + diameter * 0.30f
    val corner = CornerRadius(barHeight / 2f, barHeight / 2f)

    // Track
    drawRoundRect(
        color = autoColors.gaugeTrack.copy(alpha = 0.85f),
        topLeft = Offset(barLeft, barTop),
        size = Size(barWidth, barHeight),
        cornerRadius = corner,
    )

    // Subtle quarter-scale ticks underneath the bar
    for (i in 0..4) {
        val tx = barLeft + (barWidth * (i / 4f))
        drawLine(
            color = autoColors.gaugeTick.copy(alpha = 0.45f),
            start = Offset(tx, barTop + barHeight + 3.dp.toPx()),
            end = Offset(tx, barTop + barHeight + (if (i % 2 == 0) 7.dp.toPx() else 5.dp.toPx())),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    val fillW = (barWidth * animatedFraction).coerceIn(0f, barWidth)
    if (fillW > 2f) {
        if (!isPerfMode) {
            drawRoundRect(
                color = (alertAccent ?: glowColor).copy(alpha = 0.28f),
                topLeft = Offset(barLeft, barTop - barHeight * 0.4f),
                size = Size(fillW, barHeight * 1.8f),
                cornerRadius = corner,
            )
        }
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(arcStart.copy(alpha = 0.8f), arcEnd),
                startX = barLeft,
                endX = barLeft + barWidth,
            ),
            topLeft = Offset(barLeft, barTop),
            size = Size(fillW, barHeight),
            cornerRadius = corner,
        )
        // Bright leading pip
        drawCircle(
            color = alertAccent ?: autoColors.gaugeOuterRim,
            radius = barHeight * 0.62f,
            center = Offset(barLeft + fillW, barTop + barHeight / 2f),
        )
    }
}

private fun DrawScope.drawSportTachGauge(
    autoColors: AutomotiveColors,
    animatedFraction: Float,
    hasLimitGlow: Boolean,
    ringHaloColor: Color,
    ringHaloAlpha: Float,
    arcStart: Color,
    arcEnd: Color,
    glowColor: Color,
    alertAccent: Color?,
    isPerfMode: Boolean,
) {
    val diameter = size.minDimension
    val center = Offset(size.width / 2f, size.height / 2f)
    val outerBand = (diameter * 0.095f).coerceIn(8.dp.toPx(), 19.dp.toPx())
    val arcRadius = (diameter * 0.44f) - outerBand / 2f
    val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
    val activeSweep = (SPORT_TOTAL_SWEEP * animatedFraction).coerceIn(0f, SPORT_TOTAL_SWEEP)

    if (hasLimitGlow) {
        drawArc(
            color = ringHaloColor.copy(alpha = 0.24f * ringHaloAlpha),
            startAngle = SPORT_START_ANGLE,
            sweepAngle = SPORT_TOTAL_SWEEP,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = outerBand * if (isPerfMode) 1.5f else 2.5f, cap = StrokeCap.Butt),
        )
    }

    // Thick base racing track
    drawArc(
        color = autoColors.gaugeTrack.copy(alpha = 0.78f),
        startAngle = SPORT_START_ANGLE,
        sweepAngle = SPORT_TOTAL_SWEEP,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = outerBand, cap = StrokeCap.Butt),
    )

    // Upper redline band along outer edge
    val redlineStartAngle = SPORT_START_ANGLE + SPORT_TOTAL_SWEEP * REDLINE_START_FRACTION
    val redlineSweep = SPORT_TOTAL_SWEEP * (1f - REDLINE_START_FRACTION)
    val outerEdgeR = arcRadius + outerBand * 0.56f
    drawArc(
        color = autoColors.speedWarning.copy(
            alpha = if (animatedFraction >= REDLINE_START_FRACTION) 0.95f else 0.50f,
        ),
        startAngle = redlineStartAngle,
        sweepAngle = redlineSweep,
        useCenter = false,
        topLeft = Offset(center.x - outerEdgeR, center.y - outerEdgeR),
        size = Size(outerEdgeR * 2f, outerEdgeR * 2f),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Butt),
    )

    // Active bold sweep
    if (activeSweep >= 0.8f) {
        val sweepRatio = (activeSweep / 360f).coerceIn(0.01f, 0.99f)
        rotate(degrees = SPORT_START_ANGLE, pivot = center) {
            if (!isPerfMode) {
                drawArc(
                    color = (alertAccent ?: glowColor).copy(alpha = 0.24f),
                    startAngle = 0f,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = outerBand * 1.55f, cap = StrokeCap.Butt),
                )
            }
            drawArc(
                brush = Brush.sweepGradient(
                    0f to arcStart.copy(alpha = 0.7f),
                    sweepRatio to (alertAccent ?: if (animatedFraction >= REDLINE_START_FRACTION) autoColors.speedWarning else arcEnd),
                    1f to (alertAccent ?: if (animatedFraction >= REDLINE_START_FRACTION) autoColors.speedWarning else arcEnd),
                    center = center,
                ),
                startAngle = 0f,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = outerBand, cap = StrokeCap.Butt),
            )
        }
    }

    // Inner sport accent ring with short radial hash marks
    val innerR = arcRadius - outerBand * 0.76f
    val hashCount = 24
    for (i in 0..hashCount) {
        val frac = i.toFloat() / hashCount.toFloat()
        val angleRad = (SPORT_START_ANGLE + SPORT_TOTAL_SWEEP * frac) * (PI / 180.0)
        val isLit = animatedFraction > 0.002f && frac <= animatedFraction
        val isMajor = i % 4 == 0
        drawLine(
            color = when {
                isLit && alertAccent != null -> alertAccent
                isLit && frac >= REDLINE_START_FRACTION -> autoColors.speedWarning
                isLit -> autoColors.gaugeTickActive
                else -> autoColors.gaugeTick.copy(alpha = if (isMajor) 0.65f else 0.28f)
            },
            start = Offset(
                center.x + ((innerR - (if (isMajor) 4.dp.toPx() else 2.dp.toPx())) * cos(angleRad)).toFloat(),
                center.y + ((innerR - (if (isMajor) 4.dp.toPx() else 2.dp.toPx())) * sin(angleRad)).toFloat(),
            ),
            end = Offset(
                center.x + ((innerR + 2.dp.toPx()) * cos(angleRad)).toFloat(),
                center.y + ((innerR + 2.dp.toPx()) * sin(angleRad)).toFloat(),
            ),
            strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    // Sharp sport baseline chord underneath the digits
    val chordHalf = diameter * 0.24f
    val chordY = center.y + diameter * 0.28f
    drawLine(
        color = (alertAccent ?: arcEnd).copy(alpha = 0.55f),
        start = Offset(center.x - chordHalf, chordY),
        end = Offset(center.x + chordHalf, chordY),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawHorizonDualGauge(
    autoColors: AutomotiveColors,
    animatedFraction: Float,
    hasLimitGlow: Boolean,
    ringHaloColor: Color,
    ringHaloAlpha: Float,
    arcStart: Color,
    arcEnd: Color,
    glowColor: Color,
    alertAccent: Color?,
    isPerfMode: Boolean,
) {
    val diameter = size.minDimension
    val center = Offset(size.width / 2f, size.height / 2f)
    val bandWidth = (diameter * 0.068f).coerceIn(3.5.dp.toPx(), 13.dp.toPx())
    val arcR = (diameter * 0.44f) - bandWidth / 2f
    val arcTopLeft = Offset(center.x - arcR, center.y - arcR)
    val arcSize = Size(arcR * 2f, arcR * 2f)
    val wingSweep = 112f
    val leftBaseStart = 124f // sweeps clockwise to 236° (bottom-left up to top-left)
    val rightBaseStart = 56f // sweeps counter-clockwise via negative sweep to -56°
    val clamped = animatedFraction.coerceIn(0f, 1f)
    val activeColor = alertAccent ?: arcEnd

    if (hasLimitGlow) {
        drawArc(
            color = ringHaloColor.copy(alpha = 0.24f * ringHaloAlpha),
            startAngle = leftBaseStart,
            sweepAngle = wingSweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = bandWidth * if (isPerfMode) 1.5f else 2.2f, cap = StrokeCap.Round),
        )
        drawArc(
            color = ringHaloColor.copy(alpha = 0.24f * ringHaloAlpha),
            startAngle = rightBaseStart,
            sweepAngle = -wingSweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = bandWidth * if (isPerfMode) 1.5f else 2.2f, cap = StrokeCap.Round),
        )
    }

    // Track wings (mirrored left & right)
    drawArc(
        color = autoColors.gaugeTrack.copy(alpha = 0.78f),
        startAngle = leftBaseStart,
        sweepAngle = wingSweep,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = bandWidth, cap = StrokeCap.Round),
    )
    drawArc(
        color = autoColors.gaugeTrack.copy(alpha = 0.78f),
        startAngle = rightBaseStart,
        sweepAngle = -wingSweep,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = bandWidth, cap = StrokeCap.Round),
    )

    // Active mirrored progress wings rising symmetrically
    val activeSweep = wingSweep * clamped
    if (activeSweep >= 0.8f) {
        val wingBrush = Brush.verticalGradient(
            colors = listOf(activeColor, glowColor, arcStart),
            startY = center.y - arcR,
            endY = center.y + arcR,
        )
        if (!isPerfMode) {
            drawArc(
                color = (alertAccent ?: glowColor).copy(alpha = 0.22f),
                startAngle = leftBaseStart,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = bandWidth * 1.65f, cap = StrokeCap.Round),
            )
            drawArc(
                color = (alertAccent ?: glowColor).copy(alpha = 0.22f),
                startAngle = rightBaseStart,
                sweepAngle = -activeSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = bandWidth * 1.65f, cap = StrokeCap.Round),
            )
        }
        drawArc(
            brush = wingBrush,
            startAngle = leftBaseStart,
            sweepAngle = activeSweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = bandWidth, cap = StrokeCap.Round),
        )
        drawArc(
            brush = wingBrush,
            startAngle = rightBaseStart,
            sweepAngle = -activeSweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = bandWidth, cap = StrokeCap.Round),
        )
    }

    // Inner dot scale along both wings
    val dotR = arcR - bandWidth * 0.95f
    val dotRadius = (diameter * 0.011f).coerceIn(1.2.dp.toPx(), 2.8.dp.toPx())
    val steps = 8
    for (i in 0..steps) {
        val f = i.toFloat() / steps.toFloat()
        val lit = clamped > 0.005f && f <= clamped
        val dotColor = if (lit) (alertAccent ?: autoColors.gaugeTickActive) else autoColors.gaugeTick.copy(alpha = 0.35f)
        val leftRad = (leftBaseStart + wingSweep * f) * (PI / 180.0)
        val rightRad = (rightBaseStart - wingSweep * f) * (PI / 180.0)
        drawCircle(
            color = dotColor,
            radius = if (i % 4 == 0) dotRadius * 1.25f else dotRadius,
            center = Offset(center.x + (dotR * cos(leftRad)).toFloat(), center.y + (dotR * sin(leftRad)).toFloat()),
        )
        drawCircle(
            color = dotColor,
            radius = if (i % 4 == 0) dotRadius * 1.25f else dotRadius,
            center = Offset(center.x + (dotR * cos(rightRad)).toFloat(), center.y + (dotR * sin(rightRad)).toFloat()),
        )
    }

    // Subtle top & bottom horizon bars framing the speed readout
    val barHalf = diameter * 0.14f
    val barOffset = diameter * 0.36f
    val barColor = (alertAccent ?: arcEnd).copy(alpha = 0.42f)
    drawLine(barColor, Offset(center.x - barHalf, center.y - barOffset), Offset(center.x + barHalf, center.y - barOffset), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
    drawLine(barColor, Offset(center.x - barHalf, center.y + barOffset), Offset(center.x + barHalf, center.y + barOffset), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
}

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * t,
        green = start.green + (end.green - start.green) * t,
        blue = start.blue + (end.blue - start.blue) * t,
        alpha = start.alpha + (end.alpha - start.alpha) * t,
    )
}

@Composable
internal fun SpeedometerStyleGallery(
    selectedStyle: SpeedometerStyle,
    onSelectStyle: (SpeedometerStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 2 rows x 3 cols grid for all 6 speedometer styles
    val styles = SpeedometerStyle.entries
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        styles.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { style ->
                    SpeedometerStylePreviewCard(
                        style = style,
                        label = speedometerStyleLabel(style),
                        selected = style == selectedStyle,
                        onClick = { onSelectStyle(style) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SpeedometerStylePreviewCard(
    style: SpeedometerStyle,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val shape = RoundedCornerShape(14.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
        animationSpec = tween(if (isPerfMode) 0 else 150),
        label = "speedometer_style_border",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(if (isPerfMode) 0 else 150),
        label = "speedometer_style_bg",
    )
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .heightIn(min = 92.dp)
            .clip(shape)
            .background(bgColor)
            .border(width = if (selected) 1.5.dp else 1.dp, color = borderColor, shape = shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag("settings_speedometer_style_${style.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val previewFraction = 0.62f
                when (style) {
                    SpeedometerStyle.ARC_CLASSIC -> drawClassicArcGauge(
                        autoColors = autoColors,
                        animatedFraction = previewFraction,
                        hasLimitGlow = false,
                        ringHaloColor = autoColors.gaugeGlow,
                        ringHaloAlpha = 0f,
                        arcStart = autoColors.gaugeArcStart,
                        arcEnd = autoColors.gaugeArcEnd,
                        glowColor = autoColors.gaugeGlow,
                        alertAccent = null,
                        isPerfMode = true,
                    )

                    SpeedometerStyle.ANALOG_NEEDLE -> drawAnalogNeedleGauge(
                        autoColors = autoColors,
                        animatedFraction = previewFraction,
                        hasLimitGlow = false,
                        ringHaloColor = autoColors.gaugeGlow,
                        ringHaloAlpha = 0f,
                        arcStart = autoColors.gaugeArcStart,
                        arcEnd = autoColors.gaugeArcEnd,
                        glowColor = autoColors.gaugeGlow,
                        alertAccent = null,
                        isPerfMode = true,
                    )

                    SpeedometerStyle.SEGMENTED_LED -> drawSegmentedLedGauge(
                        autoColors = autoColors,
                        animatedFraction = previewFraction,
                        hasLimitGlow = false,
                        ringHaloColor = autoColors.gaugeGlow,
                        ringHaloAlpha = 0f,
                        arcStart = autoColors.gaugeArcStart,
                        arcEnd = autoColors.gaugeArcEnd,
                        glowColor = autoColors.gaugeGlow,
                        alertAccent = null,
                        isPerfMode = true,
                    )

                    SpeedometerStyle.DIGITAL_MINIMAL -> drawDigitalMinimalGauge(
                        autoColors = autoColors,
                        animatedFraction = previewFraction,
                        hasLimitGlow = false,
                        ringHaloColor = autoColors.gaugeGlow,
                        ringHaloAlpha = 0f,
                        arcStart = autoColors.gaugeArcStart,
                        arcEnd = autoColors.gaugeArcEnd,
                        glowColor = autoColors.gaugeGlow,
                        alertAccent = null,
                        isPerfMode = true,
                    )

                    SpeedometerStyle.SPORT_TACH -> drawSportTachGauge(
                        autoColors = autoColors,
                        animatedFraction = previewFraction,
                        hasLimitGlow = false,
                        ringHaloColor = autoColors.gaugeGlow,
                        ringHaloAlpha = 0f,
                        arcStart = autoColors.gaugeArcStart,
                        arcEnd = autoColors.gaugeArcEnd,
                        glowColor = autoColors.gaugeGlow,
                        alertAccent = null,
                        isPerfMode = true,
                    )

                    SpeedometerStyle.HORIZON_DUAL -> drawHorizonDualGauge(
                        autoColors = autoColors,
                        animatedFraction = previewFraction,
                        hasLimitGlow = false,
                        ringHaloColor = autoColors.gaugeGlow,
                        ringHaloAlpha = 0f,
                        arcStart = autoColors.gaugeArcStart,
                        arcEnd = autoColors.gaugeArcEnd,
                        glowColor = autoColors.gaugeGlow,
                        alertAccent = null,
                        isPerfMode = true,
                    )
                }
            }
            Text(
                text = "88",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = DisplayFontFamily,
                    fontSize = if (style == SpeedometerStyle.DIGITAL_MINIMAL) 17.sp else 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = TabularFigures,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(
                    bottom = if (style == SpeedometerStyle.DIGITAL_MINIMAL) 5.dp else 0.dp,
                ),
            )
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
