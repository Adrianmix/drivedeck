package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ActiveTrip
import com.example.data.NightClockStyle
import com.example.data.SpeedUnit
import com.example.data.SpeedometerStyle
import com.example.system.GpsStatus
import com.example.system.LocationSpeedState
import com.example.system.SpeedLimitAlert
import com.example.system.SpeedometerTracker
import com.example.system.WeatherState
import com.example.ui.theme.AutomotiveColors
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.TabularFigures
import com.example.ui.theme.containsPersianOrArabic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val GAUGE_START_ANGLE = 135f
private const val GAUGE_TOTAL_SWEEP = 270f
private const val GAUGE_TICK_COUNT = 40
private val SPEED_HALO_LAYERS = floatArrayOf(
    3.1f, 0.06f,
    2.25f, 0.11f,
    1.55f, 0.17f,
    1.05f, 0.24f,
)

@Composable
fun SpeedometerCard(
    locationSpeed: LocationSpeedState,
    speedUnit: SpeedUnit,
    speedometerStyle: SpeedometerStyle = SpeedometerStyle.ARC_CLASSIC,
    speedLimitValue: Int,
    streetName: String,
    weather: WeatherState = WeatherState(),
    use24HourClock: Boolean = false,
    showShamsiDate: Boolean = false,
    shamsiOnlyDate: Boolean = false,
    showClockMode: Boolean = false,
    dashboardClockStyle: NightClockStyle = NightClockStyle.DIGITAL_CLEAN,
    onToggleClockMode: () -> Unit = {},
    onSwitchTrip: (ActiveTrip) -> Unit,
    onOpenJournal: () -> Unit,
    onResetTrip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val cardShape = RoundedCornerShape(autoColors.cardSmallCornerRadius)
    val useImperial = speedUnit == SpeedUnit.MPH
    val displaySpeed = if (useImperial) locationSpeed.speedMph else locationSpeed.speedKmh
    val maxSpeed = if (useImperial) locationSpeed.maxSpeedMph else locationSpeed.maxSpeedKmh
    val maxScale = if (useImperial) {
        SpeedometerTracker.MAX_GAUGE_MPH
    } else {
        SpeedometerTracker.MAX_GAUGE_KMH
    }
    val unitLabel = stringResource(
        if (useImperial) R.string.unit_mph else R.string.unit_kmh,
    )
    val limitAlert = SpeedometerTracker.evaluateSpeedLimitAlert(
        displaySpeed = displaySpeed,
        speedLimitValue = speedLimitValue,
        useImperial = useImperial,
    )
    val proximityFraction = SpeedometerTracker.speedLimitProximityFraction(
        displaySpeed = displaySpeed,
        speedLimitValue = speedLimitValue,
        useImperial = useImperial,
    )
    val baseGaugeCd = stringResource(R.string.cd_speedometer_gauge, displaySpeed, unitLabel)
    val gaugeCd = when (limitAlert) {
        SpeedLimitAlert.APPROACHING ->
            "$baseGaugeCd ${stringResource(R.string.cd_speedometer_approaching_limit, speedLimitValue, unitLabel)}"
        SpeedLimitAlert.EXCEEDED ->
            "$baseGaugeCd ${stringResource(R.string.cd_speedometer_over_limit, speedLimitValue, unitLabel)}"
        SpeedLimitAlert.NONE -> baseGaugeCd
    }
    val contextSwitchClockCd = stringResource(R.string.cd_speedometer_switch_to_clock)

    val targetFraction = (displaySpeed.toFloat() / maxScale).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 210f),
        label = "speedometer_fraction",
    )

    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val pulseMultiplier = if (limitAlert == SpeedLimitAlert.EXCEEDED && !isPerfMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "speed_limit_pulse")
        val animatedPulse by infiniteTransition.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "speed_limit_glow_pulse",
        )
        animatedPulse
    } else {
        1f
    }

    val targetRingHaloAlpha = when (limitAlert) {
        SpeedLimitAlert.NONE -> 0f
        SpeedLimitAlert.APPROACHING -> 0.55f + (proximityFraction * 0.35f)
        SpeedLimitAlert.EXCEEDED -> 1f
    }
    val animatedRingHaloAlpha by animateFloatAsState(
        targetValue = targetRingHaloAlpha,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "ring_halo_alpha",
    )
    val effectiveHaloAlpha = (animatedRingHaloAlpha * pulseMultiplier).coerceIn(0f, 1f)

    val ringHaloColor by animateColorAsState(
        targetValue = when (limitAlert) {
            SpeedLimitAlert.EXCEEDED -> autoColors.speedWarning
            SpeedLimitAlert.APPROACHING -> autoColors.speedCaution
            SpeedLimitAlert.NONE -> autoColors.gaugeGlow
        },
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "ring_halo_color",
    )
    val activeArcStart by animateColorAsState(
        targetValue = when (limitAlert) {
            SpeedLimitAlert.EXCEEDED -> autoColors.speedWarning
            SpeedLimitAlert.APPROACHING -> autoColors.speedCaution
            SpeedLimitAlert.NONE -> autoColors.gaugeArcStart
        },
        animationSpec = spring(),
        label = "gauge_arc_start",
    )
    val activeArcEnd by animateColorAsState(
        targetValue = when (limitAlert) {
            SpeedLimitAlert.EXCEEDED -> autoColors.speedWarning
            SpeedLimitAlert.APPROACHING -> autoColors.speedCaution
            SpeedLimitAlert.NONE -> autoColors.gaugeArcEnd
        },
        animationSpec = spring(),
        label = "gauge_arc_end",
    )
    val activeGlow by animateColorAsState(
        targetValue = when (limitAlert) {
            SpeedLimitAlert.EXCEEDED -> autoColors.speedWarning
            SpeedLimitAlert.APPROACHING -> autoColors.speedCaution
            SpeedLimitAlert.NONE -> autoColors.gaugeGlow
        },
        animationSpec = spring(),
        label = "gauge_glow",
    )
    val activeSpeedTextColor by animateColorAsState(
        targetValue = when (limitAlert) {
            SpeedLimitAlert.EXCEEDED -> autoColors.speedWarning
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = spring(),
        label = "speed_text_color",
    )
    val activeBorderColor by animateColorAsState(
        targetValue = when (limitAlert) {
            SpeedLimitAlert.EXCEEDED -> autoColors.speedWarning.copy(alpha = 0.62f * pulseMultiplier)
            SpeedLimitAlert.APPROACHING -> autoColors.speedCaution.copy(alpha = 0.34f + proximityFraction * 0.2f)
            SpeedLimitAlert.NONE -> autoColors.cardBorder
        },
        animationSpec = tween(durationMillis = 280),
        label = "speedometer_border_color",
    )

    val compassText = if (locationSpeed.hasBearing) {
        val cardinal = SpeedometerTracker.bearingToCardinal(locationSpeed.bearing)
        "$cardinal · ${(((locationSpeed.bearing % 360f) + 360f) % 360f).roundToInt()}°"
    } else {
        "—"
    }
    val altitudeText = locationSpeed.altitudeMeters?.let { meters ->
        if (useImperial) {
            stringResource(R.string.speed_unit_feet, (meters * SpeedometerTracker.METERS_TO_FEET).roundToInt())
        } else {
            stringResource(R.string.speed_unit_meters, meters.roundToInt())
        }
    } ?: "—"
    val distanceFormatted = SpeedometerTracker.formatDistanceValue(
        distanceMeters = locationSpeed.tripDistanceMeters,
        useMiles = useImperial,
    )
    val odometerFormatted = SpeedometerTracker.formatDistanceValue(
        distanceMeters = locationSpeed.odometerMeters,
        useMiles = useImperial,
    )
    val tripDistanceText = stringResource(
        if (useImperial) R.string.speed_unit_mi_decimal else R.string.speed_unit_km_decimal,
        distanceFormatted,
    )
    val odometerText = stringResource(
        if (useImperial) R.string.speed_unit_mi_decimal else R.string.speed_unit_km_decimal,
        odometerFormatted,
    )
    val tripLabel = stringResource(
        if (locationSpeed.activeTrip == ActiveTrip.TRIP_A) R.string.speed_trip_a_label
        else R.string.speed_trip_b_label,
    )
    val tripTimeText = SpeedometerTracker.formatTripDuration(locationSpeed.tripDurationMs)
    val maxSpeedText = "$maxSpeed $unitLabel"

    BoxWithConstraints(
        modifier = modifier
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(autoColors.cardSurfaceTop, autoColors.cardSurfaceBottom),
                ),
            )
            .border(
                width = when (limitAlert) {
                    SpeedLimitAlert.EXCEEDED -> 1.5.dp
                    SpeedLimitAlert.APPROACHING -> 1.25.dp
                    SpeedLimitAlert.NONE -> 1.dp
                },
                color = activeBorderColor,
                shape = cardShape,
            )
            .testTag("speedometer_card"),
        contentAlignment = Alignment.Center,
    ) {
        val containerWidth = maxWidth
        val containerHeight = maxHeight
        val wideLayout = containerWidth >= 256.dp
        val compactHeight = containerHeight < 235.dp
        val tightHeight = containerHeight < 200.dp

        AnimatedContent(
            targetState = showClockMode,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                    .togetherWith(fadeOut(tween(170)) + scaleOut(targetScale = 0.96f, animationSpec = tween(170)))
            },
            label = "speedometer_clock_mode",
            modifier = Modifier.fillMaxSize(),
        ) { isClockMode ->
            if (isClockMode) {
                SpeedometerClockFace(
                    clockStyle = dashboardClockStyle,
                    use24HourClock = use24HourClock,
                    showShamsiDate = showShamsiDate,
                    shamsiOnlyDate = shamsiOnlyDate,
                    weather = weather,
                    speedUnit = speedUnit,
                    displaySpeed = displaySpeed,
                    unitLabel = unitLabel,
                    streetName = streetName,
                    onSwitchToSpeedometer = onToggleClockMode,
                )
            } else if (wideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = 12.dp,
                        vertical = if (tightHeight) 6.dp else if (compactHeight) 8.dp else 10.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: Gauge + street/GPS status (speed limit indicated softly via glowing ring)
                val hasFooter = streetName.isNotBlank() || locationSpeed.gpsStatus != GpsStatus.ACTIVE
                val isPersianStreet = remember(streetName) { containsPersianOrArabic(streetName) }
                val rowVerticalPadding = if (tightHeight) 6.dp else if (compactHeight) 8.dp else 10.dp
                val footerReserve = when {
                    !hasFooter -> 8.dp
                    isPersianStreet -> 40.dp
                    else -> 34.dp
                }
                val availableDialHeight = (containerHeight - (rowVerticalPadding * 2) - footerReserve)
                    .coerceAtLeast(64.dp)
                val gaugeSpace = min(
                    containerWidth * 0.50f,
                    availableDialHeight,
                ).coerceIn(68.dp, 260.dp)
                val gaugeInteraction = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(0.53f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = gaugeInteraction,
                            indication = ripple(bounded = true),
                            onClick = onToggleClockMode,
                        )
                        .semantics(mergeDescendants = true) {
                            contentDescription = "$gaugeCd. ${contextSwitchClockCd}"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(top = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            SpeedGaugeDial(
                                speedometerStyle = speedometerStyle,
                                gaugeSize = gaugeSpace,
                                animatedFraction = animatedFraction,
                                displaySpeed = displaySpeed,
                                unitLabel = unitLabel,
                                limitAlert = limitAlert,
                                ringHaloColor = ringHaloColor,
                                ringHaloAlpha = effectiveHaloAlpha,
                                arcStart = activeArcStart,
                                arcEnd = activeArcEnd,
                                glowColor = activeGlow,
                                speedTextColor = activeSpeedTextColor,
                            )
                        }

                        if (hasFooter) {
                            Spacer(modifier = Modifier.height(if (compactHeight) 2.dp else 4.dp))
                            GaugeFooterLine(
                                gpsStatus = locationSpeed.gpsStatus,
                                streetName = streetName,
                                compact = compactHeight,
                            )
                        }
                    }
                }

                VerticalDivider(
                    modifier = Modifier
                        .fillMaxHeight(0.78f)
                        .padding(horizontal = 8.dp),
                    thickness = 1.dp,
                    color = autoColors.railDivider.copy(alpha = 0.55f),
                )

                // Right: Compact automotive telemetry panel with Trip A/B, Odometer, and Journal
                Column(
                    modifier = Modifier
                        .weight(0.47f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(
                        if (tightHeight) 2.dp else if (compactHeight) 4.dp else 8.dp,
                        Alignment.CenterVertically,
                    ),
                ) {
                    TelemetryStatRow(
                        icon = if (locationSpeed.hasBearing) Icons.Rounded.Navigation else Icons.Rounded.Explore,
                        iconRotation = if (locationSpeed.hasBearing) locationSpeed.bearing else 0f,
                        label = stringResource(R.string.speed_compass_label),
                        value = compassText,
                        compact = compactHeight,
                    )
                    HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)
                    TelemetryStatRow(
                        icon = Icons.Rounded.Terrain,
                        label = stringResource(R.string.speed_altitude_label),
                        value = altitudeText,
                        compact = compactHeight,
                    )
                    HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)
                    TelemetryStatRow(
                        icon = Icons.Rounded.Route,
                        label = tripLabel,
                        value = tripDistanceText,
                        compact = compactHeight,
                        onClick = {
                            val next = if (locationSpeed.activeTrip == ActiveTrip.TRIP_A) {
                                ActiveTrip.TRIP_B
                            } else {
                                ActiveTrip.TRIP_A
                            }
                            onSwitchTrip(next)
                        },
                        testTag = "speedometer_trip_switch",
                    )
                    HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            MiniStatLine(
                                icon = Icons.Rounded.Schedule,
                                text = tripTimeText,
                            )
                            MiniStatLine(
                                icon = Icons.Rounded.Speed,
                                text = "${stringResource(R.string.speed_max_label)} $maxSpeedText",
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            MiniStatLine(
                                icon = Icons.Rounded.Straighten,
                                text = "${stringResource(R.string.speed_odo_label)} $odometerText",
                                modifier = Modifier.weight(1f),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onOpenJournal,
                                    modifier = Modifier.testTag("speedometer_journal_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MenuBook,
                                        contentDescription = stringResource(R.string.cd_open_journal),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = onResetTrip,
                                    modifier = Modifier.testTag("speedometer_reset_trip_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = stringResource(R.string.cd_reset_trip),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Narrow fallback: prominent gauge with compact telemetry pill strip underneath
            val gaugeInteraction = remember { MutableInteractionSource() }
            val hasFooter = streetName.isNotBlank() || locationSpeed.gpsStatus != GpsStatus.ACTIVE
            val isPersianStreet = remember(streetName) { containsPersianOrArabic(streetName) }
            val footerReserve = when {
                !hasFooter -> 4.dp
                isPersianStreet -> 30.dp
                else -> 24.dp
            }
            val chipStripReserve = 20.dp
            val verticalPadReserve = 16.dp
            val availableDialHeight = (containerHeight - verticalPadReserve - footerReserve - chipStripReserve)
                .coerceAtLeast(64.dp)
            val gaugeSpace = min(containerWidth - 20.dp, availableDialHeight)
                .coerceIn(64.dp, 240.dp)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                IconButton(
                    onClick = onOpenJournal,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .testTag("speedometer_journal_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = stringResource(R.string.cd_open_journal),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                IconButton(
                    onClick = onResetTrip,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("speedometer_reset_trip_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.cd_reset_trip),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = gaugeInteraction,
                                indication = ripple(bounded = true),
                                onClick = onToggleClockMode,
                            )
                            .semantics(mergeDescendants = true) {
                                contentDescription = "$gaugeCd. ${contextSwitchClockCd}"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        SpeedGaugeDial(
                            speedometerStyle = speedometerStyle,
                            gaugeSize = gaugeSpace,
                            animatedFraction = animatedFraction,
                            displaySpeed = displaySpeed,
                            unitLabel = unitLabel,
                            limitAlert = limitAlert,
                            ringHaloColor = ringHaloColor,
                            ringHaloAlpha = effectiveHaloAlpha,
                            arcStart = activeArcStart,
                            arcEnd = activeArcEnd,
                            glowColor = activeGlow,
                            speedTextColor = activeSpeedTextColor,
                        )
                    }

                    if (hasFooter) {
                        Spacer(modifier = Modifier.height(2.dp))
                        GaugeFooterLine(
                            gpsStatus = locationSpeed.gpsStatus,
                            streetName = streetName,
                            compact = compactHeight,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CompactChipText(compassText)
                            CompactChipText(altitudeText)
                            CompactChipText(tripDistanceText)
                            CompactChipText(maxSpeedText)
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SpeedGaugeDial(
    speedometerStyle: SpeedometerStyle,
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
    StyledSpeedGaugeDial(
        style = speedometerStyle,
        gaugeSize = gaugeSize,
        animatedFraction = animatedFraction,
        displaySpeed = displaySpeed,
        unitLabel = unitLabel,
        limitAlert = limitAlert,
        ringHaloColor = ringHaloColor,
        ringHaloAlpha = ringHaloAlpha,
        arcStart = arcStart,
        arcEnd = arcEnd,
        glowColor = glowColor,
        speedTextColor = speedTextColor,
    )
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawClassicArcGauge(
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
    val outerPad = diameter * 0.075f
    val bandWidth = (diameter * 0.068f).coerceIn(5.dp.toPx(), 16.dp.toPx())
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

    // Soft ambient radial glow beneath the dial
    val outerAmbientRadius = diameter * 0.56f
    if (hasLimitGlow) {
        val ringStop = (arcRadius / outerAmbientRadius).coerceIn(0.45f, 0.88f)
        drawCircle(
            brush = Brush.radialGradient(
                0f to ringHaloColor.copy(alpha = 0f),
                (ringStop * 0.62f) to ringHaloColor.copy(alpha = 0.03f * ringHaloAlpha),
                ringStop to ringHaloColor.copy(alpha = 0.22f * ringHaloAlpha),
                1f to ringHaloColor.copy(alpha = 0f),
                center = center,
                radius = outerAmbientRadius,
            ),
            radius = outerAmbientRadius,
            center = center,
        )

        if (!isPerfMode) {
            for (idx in 0 until SPEED_HALO_LAYERS.size step 2) {
                val strokeWidth = bandWidth * SPEED_HALO_LAYERS[idx]
                val alpha = SPEED_HALO_LAYERS[idx + 1] * ringHaloAlpha
                drawArc(
                    color = ringHaloColor.copy(alpha = alpha),
                    startAngle = GAUGE_START_ANGLE,
                    sweepAngle = GAUGE_TOTAL_SWEEP,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
    } else if (!isPerfMode) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = 0.04f + animatedFraction * 0.14f),
                    glowColor.copy(alpha = 0.02f),
                    glowColor.copy(alpha = 0f),
                ),
                center = center,
                radius = outerAmbientRadius,
            ),
            radius = outerAmbientRadius,
            center = center,
        )
    }

    // Outer and inner rims (softly tinted when approaching or exceeding limit)
    drawArc(
        color = if (hasLimitGlow) {
            ringHaloColor.copy(alpha = (0.38f + 0.34f * ringHaloAlpha).coerceIn(0f, 0.85f))
        } else {
            autoColors.gaugeTrack
        },
        startAngle = GAUGE_START_ANGLE,
        sweepAngle = GAUGE_TOTAL_SWEEP,
        useCenter = false,
        topLeft = outerRimTopLeft,
        size = outerRimSize,
        style = Stroke(width = if (hasLimitGlow) 3.2.dp.toPx() else 2.5.dp.toPx(), cap = StrokeCap.Butt),
    )
    drawArc(
        color = if (hasLimitGlow) {
            ringHaloColor.copy(alpha = (0.22f + 0.24f * ringHaloAlpha).coerceIn(0f, 0.6f))
        } else {
            autoColors.gaugeTrack.copy(alpha = 0.65f)
        },
        startAngle = GAUGE_START_ANGLE,
        sweepAngle = GAUGE_TOTAL_SWEEP,
        useCenter = false,
        topLeft = innerRimTopLeft,
        size = innerRimSize,
        style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Butt),
    )

    // Micro-ticks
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
                (alertAccent ?: autoColors.gaugeTickActive)
                    .copy(alpha = if (isMajor) 0.9f else 0.55f)
            } else {
                autoColors.gaugeTick.copy(alpha = if (isMajor) 0.72f else 0.34f)
            },
            start = start,
            end = end,
            strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    // Active luminous sweep
    if (activeSweep >= 0.8f) {
        val sweepRatio = (activeSweep / 360f).coerceIn(0.01f, 0.99f)
        val activeBrush = Brush.sweepGradient(
            0f to arcStart.copy(alpha = 0.55f),
            sweepRatio to arcEnd,
            1f to arcEnd,
            center = center,
        )

        rotate(degrees = GAUGE_START_ANGLE, pivot = center) {
            if (!isPerfMode) {
                drawArc(
                    color = glowColor.copy(alpha = if (hasLimitGlow) 0.24f * ringHaloAlpha.coerceAtLeast(0.6f) else 0.14f),
                    startAngle = 0f,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = bandWidth * 2.0f, cap = StrokeCap.Butt),
                )
                drawArc(
                    color = glowColor.copy(alpha = 0.26f),
                    startAngle = 0f,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = bandWidth * 1.25f, cap = StrokeCap.Butt),
                )
            }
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

        drawArc(
            color = alertAccent ?: autoColors.gaugeOuterRim,
            startAngle = GAUGE_START_ANGLE,
            sweepAngle = activeSweep,
            useCenter = false,
            topLeft = outerRimTopLeft,
            size = outerRimSize,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Butt),
        )
    }

    // Leading tip marker
    val tipAngleRad = (GAUGE_START_ANGLE + activeSweep) * (PI / 180.0)
    val tipInnerR = innerRimRadius - 1.dp.toPx()
    val tipOuterR = outerRimRadius + 1.5.dp.toPx()
    drawLine(
        color = when {
            alertAccent != null -> alertAccent
            activeSweep >= 0.8f -> autoColors.gaugeOuterRim
            else -> autoColors.gaugeArcStart
        },
        start = Offset(
            center.x + (tipInnerR * cos(tipAngleRad)).toFloat(),
            center.y + (tipInnerR * sin(tipAngleRad)).toFloat(),
        ),
        end = Offset(
            center.x + (tipOuterR * cos(tipAngleRad)).toFloat(),
            center.y + (tipOuterR * sin(tipAngleRad)).toFloat(),
        ),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round,
    )
}

@Composable
private fun GaugeFooterLine(
    gpsStatus: GpsStatus,
    streetName: String,
    compact: Boolean = false,
) {
    val autoColors = DriveDeckTheme.colors
    when {
        gpsStatus != GpsStatus.ACTIVE -> {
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
                    fontSize = if (compact) 10.sp else 11.sp,
                    lineHeight = if (compact) 14.sp else 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = statusColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .heightIn(min = 18.dp)
                    .testTag("speedometer_gps_status"),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }

        streetName.isNotBlank() -> {
            val isPersian = remember(streetName) { containsPersianOrArabic(streetName) }
            val textStyle = if (isPersian) {
                MaterialTheme.typography.labelSmall.copy(
                    fontFamily = PersianFontFamily,
                    fontSize = if (compact) 11.sp else 12.sp,
                    lineHeight = if (compact) 17.sp else 19.sp,
                    letterSpacing = 0.sp,
                    fontWeight = FontWeight.Medium,
                    textDirection = TextDirection.Content,
                )
            } else {
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    lineHeight = if (compact) 14.sp else 16.sp,
                    fontWeight = FontWeight.Medium,
                    textDirection = TextDirection.Content,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (isPersian) 26.dp else 22.dp)
                    .padding(start = 6.dp, end = 6.dp, top = 1.dp, bottom = 4.dp)
                    .testTag("speedometer_street_name"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (compact) 12.dp else 14.dp),
                )
                Text(
                    text = streetName,
                    style = textStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
}

@Composable
private fun TelemetryStatRow(
    icon: ImageVector,
    label: String,
    value: String,
    compact: Boolean,
    iconRotation: Float = 0f,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
) {
    val baseModifier = Modifier
        .fillMaxWidth()
        .let { m ->
            if (onClick != null) {
                m.minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClick)
            } else {
                m
            }
        }
        .let { m -> if (testTag != null) m.testTag(testTag) else m }
        .padding(vertical = if (compact) 1.dp else 3.dp)

    Row(
        modifier = baseModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(if (compact) 15.dp else 17.dp)
                .graphicsLayer { rotationZ = iconRotation },
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = if (onClick != null) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.weight(1f))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = TabularFigures,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MiniStatLine(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(12.dp),
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontFeatureSettings = TabularFigures,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CompactChipText(text: String) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = TabularFigures,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
