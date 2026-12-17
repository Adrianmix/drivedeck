package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SpeedUnit
import com.example.system.GpsStatus
import com.example.system.SpeedometerTracker
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val GAUGE_START_ANGLE = 135f
private const val GAUGE_TOTAL_SWEEP = 270f
private const val GAUGE_TICK_COUNT = 40

@Composable
fun SpeedometerCard(
    speedKmh: Int,
    speedMph: Int,
    speedUnit: SpeedUnit,
    gpsStatus: GpsStatus,
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val cardShape = RoundedCornerShape(20.dp)
    val displaySpeed = if (speedUnit == SpeedUnit.KMH) speedKmh else speedMph
    val maxScale = if (speedUnit == SpeedUnit.KMH) {
        SpeedometerTracker.MAX_GAUGE_KMH
    } else {
        SpeedometerTracker.MAX_GAUGE_MPH
    }
    val unitLabel = stringResource(
        if (speedUnit == SpeedUnit.KMH) R.string.unit_kmh else R.string.unit_mph,
    )
    val gaugeCd = stringResource(R.string.cd_speedometer_gauge, displaySpeed, unitLabel)

    val targetFraction = (displaySpeed.toFloat() / maxScale).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 210f),
        label = "speedometer_fraction",
    )

    val interactionSource = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = modifier
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(autoColors.cardSurfaceTop, autoColors.cardSurfaceBottom),
                ),
            )
            .border(1.dp, autoColors.cardBorder, cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onToggleUnit,
            )
            .semantics(mergeDescendants = true) { contentDescription = gaugeCd }
            .testTag("speedometer_card"),
        contentAlignment = Alignment.Center,
    ) {
        val minSide = min(maxWidth, maxHeight)
        val gaugeSize = (minSide * 0.84f)
            .coerceAtMost((minSide - 8.dp).coerceAtLeast(72.dp))
            .coerceAtMost(320.dp)
        val speedFontSp = (gaugeSize.value * 0.30f).coerceIn(28f, 82f)
        val unitFontSp = (gaugeSize.value * 0.088f).coerceIn(10f, 20f)
        val statusFontSp = (gaugeSize.value * 0.056f).coerceIn(9f, 13f)

        Box(
            modifier = Modifier.size(gaugeSize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val diameter = size.minDimension
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerPad = diameter * 0.065f
                val bandWidth = (diameter * 0.068f).coerceIn(8.dp.toPx(), 18.dp.toPx())
                val arcRadius = (diameter / 2f) - outerPad - (bandWidth / 2f)
                val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

                val outerRimRadius = arcRadius + bandWidth / 2f
                val outerRimTopLeft = Offset(center.x - outerRimRadius, center.y - outerRimRadius)
                val outerRimSize = Size(outerRimRadius * 2f, outerRimRadius * 2f)

                val innerRimRadius = arcRadius - bandWidth / 2f
                val innerRimTopLeft = Offset(center.x - innerRimRadius, center.y - innerRimRadius)
                val innerRimSize = Size(innerRimRadius * 2f, innerRimRadius * 2f)

                val activeSweep = (GAUGE_TOTAL_SWEEP * animatedFraction).coerceIn(0f, GAUGE_TOTAL_SWEEP)

                // Soft ambient radial glow beneath the dial that brightens with speed
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            autoColors.gaugeGlow.copy(alpha = 0.04f + animatedFraction * 0.14f),
                            autoColors.gaugeGlow.copy(alpha = 0.01f),
                            autoColors.gaugeGlow.copy(alpha = 0f),
                        ),
                        center = center,
                        radius = diameter * 0.56f,
                    ),
                    radius = diameter * 0.56f,
                    center = center,
                )

                // Recessed inactive outer rim and subtle inner rim
                drawArc(
                    color = autoColors.gaugeTrack,
                    startAngle = GAUGE_START_ANGLE,
                    sweepAngle = GAUGE_TOTAL_SWEEP,
                    useCenter = false,
                    topLeft = outerRimTopLeft,
                    size = outerRimSize,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Butt),
                )
                drawArc(
                    color = autoColors.gaugeTrack.copy(alpha = 0.65f),
                    startAngle = GAUGE_START_ANGLE,
                    sweepAngle = GAUGE_TOTAL_SWEEP,
                    useCenter = false,
                    topLeft = innerRimTopLeft,
                    size = innerRimSize,
                    style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Butt),
                )

                // Precision micro-ticks around the track ring
                for (i in 0..GAUGE_TICK_COUNT) {
                    val tickFraction = i.toFloat() / GAUGE_TICK_COUNT.toFloat()
                    val angleDeg = GAUGE_START_ANGLE + GAUGE_TOTAL_SWEEP * tickFraction
                    val angleRad = angleDeg * (PI / 180.0)
                    val isMajor = i % 5 == 0
                    val isActive = animatedFraction > 0.002f && tickFraction <= animatedFraction

                    val startR = innerRimRadius + (bandWidth * if (isMajor) 0.14f else 0.42f)
                    val endR = outerRimRadius - (bandWidth * 0.18f)

                    val start = Offset(
                        x = center.x + (startR * cos(angleRad)).toFloat(),
                        y = center.y + (startR * sin(angleRad)).toFloat(),
                    )
                    val end = Offset(
                        x = center.x + (endR * cos(angleRad)).toFloat(),
                        y = center.y + (endR * sin(angleRad)).toFloat(),
                    )

                    drawLine(
                        color = if (isActive) {
                            autoColors.gaugeTickActive.copy(alpha = if (isMajor) 0.9f else 0.55f)
                        } else {
                            autoColors.gaugeTick.copy(alpha = if (isMajor) 0.72f else 0.34f)
                        },
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Active luminous speed sweep
                if (activeSweep >= 0.8f) {
                    val sweepRatio = (activeSweep / 360f).coerceIn(0.01f, 0.99f)
                    val activeBrush = Brush.sweepGradient(
                        0f to autoColors.gaugeArcStart.copy(alpha = 0.55f),
                        sweepRatio to autoColors.gaugeArcEnd,
                        1f to autoColors.gaugeArcEnd,
                        center = center,
                    )

                    // Multi-pass soft halo around active arc
                    rotate(degrees = GAUGE_START_ANGLE, pivot = center) {
                        drawArc(
                            color = autoColors.gaugeGlow.copy(alpha = 0.14f),
                            startAngle = 0f,
                            sweepAngle = activeSweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = bandWidth * 2.0f, cap = StrokeCap.Butt),
                        )
                        drawArc(
                            color = autoColors.gaugeGlow.copy(alpha = 0.24f),
                            startAngle = 0f,
                            sweepAngle = activeSweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = bandWidth * 1.25f, cap = StrokeCap.Butt),
                        )
                        // Primary active band gradient
                        drawArc(
                            brush = activeBrush,
                            startAngle = 0f,
                            sweepAngle = activeSweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = bandWidth * 0.88f, cap = StrokeCap.Butt),
                        )
                    }

                    // Crisp luminous outer rim along active arc
                    drawArc(
                        color = autoColors.gaugeOuterRim,
                        startAngle = GAUGE_START_ANGLE,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = outerRimTopLeft,
                        size = outerRimSize,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Butt),
                    )
                }

                // Precision radial marker at resting/leading tip
                val tipAngleRad = (GAUGE_START_ANGLE + activeSweep) * (PI / 180.0)
                val tipInnerR = innerRimRadius - 1.dp.toPx()
                val tipOuterR = outerRimRadius + 1.5.dp.toPx()
                drawLine(
                    color = if (activeSweep >= 0.8f) autoColors.gaugeOuterRim else autoColors.gaugeArcStart,
                    start = Offset(
                        center.x + (tipInnerR * cos(tipAngleRad)).toFloat(),
                        center.y + (tipInnerR * sin(tipAngleRad)).toFloat(),
                    ),
                    end = Offset(
                        center.x + (tipOuterR * cos(tipAngleRad)).toFloat(),
                        center.y + (tipOuterR * sin(tipAngleRad)).toFloat(),
                    ),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Centered digital speed readout and unit
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = displaySpeed.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = DisplayFontFamily,
                        fontSize = speedFontSp.sp,
                        lineHeight = (speedFontSp * 1.02f).sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-2).sp,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.testTag("speedometer_value"),
                )
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = unitFontSp.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.testTag("speedometer_unit"),
                )
            }

            // Minimal bottom-gap GPS indicator only when not locked
            if (gpsStatus != GpsStatus.ACTIVE) {
                val (statusText, statusColor) = when (gpsStatus) {
                    GpsStatus.SEARCHING ->
                        stringResource(R.string.speed_gps_searching) to MaterialTheme.colorScheme.onSurfaceVariant
                    GpsStatus.PERMISSION_DENIED ->
                        stringResource(R.string.speed_gps_permission) to autoColors.statusWarning
                    GpsStatus.PROVIDER_DISABLED ->
                        stringResource(R.string.speed_gps_off) to autoColors.statusWarning
                    GpsStatus.ACTIVE -> "" to MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = statusFontSp.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = statusColor,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = (gaugeSize * 0.04f).coerceAtLeast(4.dp))
                        .testTag("speedometer_gps_status"),
                )
            }
        }
    }
}
