package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.NightClockStyle
import com.example.data.SpeedUnit
import com.example.system.ShamsiDate
import com.example.system.WeatherState
import com.example.system.WeatherTracker
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.TabularFigures
import com.example.ui.theme.containsPersianOrArabic
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Returns the next clock style in rotation for the dashboard card's independent clock selector.
 */
internal fun nextDashboardClockStyle(current: NightClockStyle): NightClockStyle {
    val all = NightClockStyle.entries
    val idx = all.indexOf(current).coerceAtLeast(0)
    return all[(idx + 1) % all.size]
}

/**
 * Uniform theme-matched palette used by ALL 6 dashboard clock faces so switching styles
 * never changes the card's colors.
 */
@Composable
internal fun rememberDashboardClockPalette(): NightClockPalette {
    val autoColors = DriveDeckTheme.colors
    val scheme = MaterialTheme.colorScheme
    return NightClockPalette(
        background = scheme.surface,
        primaryText = scheme.onSurface,
        secondaryText = scheme.onSurfaceVariant,
        accent = scheme.primary,
        dialSurface = scheme.surfaceVariant.copy(alpha = if (autoColors.isDark) 0.55f else 0.72f),
        dialStroke = autoColors.cardBorder,
    )
}

/**
 * Clock, date, and weather face displayed inside SpeedometerCard when toggled on.
 * Uses native responsive sizing so faces never clip, strictly follows the active DriveDeck theme,
 * and keeps its style selection in Settings (independent from Night Clock).
 */
@Composable
internal fun SpeedometerClockFace(
    clockStyle: NightClockStyle,
    use24HourClock: Boolean,
    showShamsiDate: Boolean,
    shamsiOnlyDate: Boolean = false,
    weather: WeatherState,
    speedUnit: SpeedUnit,
    displaySpeed: Int,
    unitLabel: String,
    streetName: String,
    onSwitchToSpeedometer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val palette = rememberDashboardClockPalette()
    val needsSecondTick = clockStyle == NightClockStyle.ANALOG_CHRONO ||
        clockStyle == NightClockStyle.ANALOG_MINIMAL

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(needsSecondTick) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMs = current
            val sleepMs = if (needsSecondTick) {
                (1_000L - (current % 1_000L)).coerceIn(100L, 1_000L)
            } else {
                (60_000L - (current % 60_000L)).coerceIn(500L, 60_000L)
            }
            delay(sleepMs)
        }
    }

    val zoned = remember(nowMs / 1_000L) {
        Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault())
    }
    val formattedTime = remember(zoned.hour, zoned.minute, use24HourClock) {
        val pattern = if (use24HourClock) "HH:mm" else "h:mm"
        zoned.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }
    val hourText = remember(zoned.hour, use24HourClock) {
        val pattern = if (use24HourClock) "HH" else "hh"
        zoned.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }
    val minuteText = remember(zoned.minute) {
        String.format(Locale.getDefault(), "%02d", zoned.minute)
    }
    val amPmText = remember(zoned.hour, use24HourClock) {
        if (use24HourClock) "" else zoned.format(DateTimeFormatter.ofPattern("a", Locale.getDefault()))
    }
    val localDate = zoned.toLocalDate()
    val weekdayText = remember(localDate) {
        zoned.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
    }
    val dateText = remember(localDate) {
        zoned.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
    }
    val shamsiDate = remember(localDate, showShamsiDate) {
        if (showShamsiDate) ShamsiDate.fromGregorian(localDate) else null
    }
    val onlyShamsi = showShamsiDate && shamsiOnlyDate && shamsiDate != null

    val useImperial = speedUnit == SpeedUnit.MPH
    val tempText = weather.temperatureCelsius?.let { celsius ->
        val value = if (useImperial) WeatherTracker.celsiusToFahrenheit(celsius) else celsius
        val unit = if (useImperial) "°F" else "°C"
        "${value.roundToInt()}$unit"
    }
    val conditionText = weatherConditionLabel(weather.condition)
    val locationLabel = remember(streetName, weather.cityName) {
        when {
            streetName.isNotBlank() -> streetName
            weather.cityName.isNotBlank() -> weather.cityName
            else -> ""
        }
    }
    val backCd = stringResource(R.string.cd_dashboard_clock_switch_to_speed)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onSwitchToSpeedometer,
            )
            .semantics(mergeDescendants = true) { contentDescription = backCd }
            .testTag("speedometer_clock_face"),
    ) {
        val wideLayout = maxWidth >= 260.dp
        val compactHeight = maxHeight < 210.dp

        if (wideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = if (compactHeight) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: Responsive clock face sized directly to available width & height (no clipping)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                        .padding(end = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DashboardResponsiveClockFace(
                        clockStyle = clockStyle,
                        maxWidth = maxWidth,
                        maxHeight = maxHeight,
                        formattedTime = formattedTime,
                        hourText = hourText,
                        minuteText = minuteText,
                        amPmText = amPmText,
                        hour = zoned.hour,
                        minute = zoned.minute,
                        second = zoned.second,
                        displaySpeed = displaySpeed,
                        unitLabel = unitLabel,
                        palette = palette,
                    )
                }

                VerticalDivider(
                    modifier = Modifier
                        .fillMaxHeight(0.76f)
                        .padding(horizontal = 8.dp),
                    thickness = 1.dp,
                    color = autoColors.railDivider.copy(alpha = 0.55f),
                )

                // Right: Live speed chip, Date (Gregorian / Shamsi / Shamsi Only), and Weather
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .padding(start = 2.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "$displaySpeed $unitLabel",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)

                    // Date block
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (onlyShamsi && shamsiDate != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = shamsiDate.weekdayPersian(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = PersianFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        textDirection = TextDirection.Rtl,
                                    ),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = shamsiDate.formatCompactPersian(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = PersianFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    textDirection = TextDirection.Rtl,
                                ),
                                color = palette.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = weekdayText,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = DisplayFontFamily,
                                    fontFeatureSettings = TabularFigures,
                                ),
                                color = palette.secondaryText,
                                maxLines = 1,
                            )
                            if (shamsiDate != null) {
                                Text(
                                    text = shamsiDate.formatCompactPersian(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = PersianFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        textDirection = TextDirection.Rtl,
                                    ),
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)

                    DashboardWeatherSummary(
                        weather = weather,
                        tempText = tempText,
                        conditionText = conditionText,
                        locationLabel = locationLabel,
                        accent = palette.accent,
                        compact = compactHeight,
                    )
                }
            }
        } else {
            // Compact vertical layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "$displaySpeed $unitLabel",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DisplayFontFamily,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = palette.secondaryText,
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    DashboardResponsiveClockFace(
                        clockStyle = clockStyle,
                        maxWidth = maxWidth,
                        maxHeight = maxHeight,
                        formattedTime = formattedTime,
                        hourText = hourText,
                        minuteText = minuteText,
                        amPmText = amPmText,
                        hour = zoned.hour,
                        minute = zoned.minute,
                        second = zoned.second,
                        displaySpeed = displaySpeed,
                        unitLabel = unitLabel,
                        palette = palette,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val combinedDate = when {
                        onlyShamsi && shamsiDate != null -> shamsiDate.formatPersian()
                        shamsiDate != null -> "$weekdayText · ${shamsiDate.formatCompactPersian()}"
                        else -> "$weekdayText · $dateText"
                    }
                    Text(
                        text = combinedDate,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = if (shamsiDate != null) PersianFontFamily else DisplayFontFamily,
                            textDirection = if (onlyShamsi) TextDirection.Rtl else TextDirection.Content,
                        ),
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = weatherConditionIcon(weather.condition, weather.isDay),
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (tempText != null) "$tempText · $conditionText" else conditionText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardResponsiveClockFace(
    clockStyle: NightClockStyle,
    maxWidth: Dp,
    maxHeight: Dp,
    formattedTime: String,
    hourText: String,
    minuteText: String,
    amPmText: String,
    hour: Int,
    minute: Int,
    second: Int,
    displaySpeed: Int,
    unitLabel: String,
    palette: NightClockPalette,
) {
    when (clockStyle) {
        NightClockStyle.DIGITAL_CLEAN -> {
            val fontSp = (min(maxWidth * 0.30f, maxHeight * 0.50f).value).coerceIn(32f, 76f)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.testTag("dashboard_clock_time"),
                ) {
                    Text(
                        text = formattedTime,
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontSize = fontSp.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2).sp,
                            fontFeatureSettings = TabularFigures,
                        ),
                        color = palette.primaryText,
                        maxLines = 1,
                    )
                    if (amPmText.isNotBlank()) {
                        Text(
                            text = amPmText,
                            style = TextStyle(
                                fontFamily = DisplayFontFamily,
                                fontSize = (fontSp * 0.24f).coerceIn(11f, 18f).sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.accent,
                            modifier = Modifier.padding(bottom = (fontSp * 0.14f).dp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        NightClockStyle.ANALOG_CHRONO -> DashboardAnalogClock(
            hour = hour,
            minute = minute,
            second = second,
            minimal = false,
            dialSize = min(maxWidth, maxHeight).coerceIn(72.dp, 220.dp),
            palette = palette,
        )

        NightClockStyle.ANALOG_MINIMAL -> DashboardAnalogClock(
            hour = hour,
            minute = minute,
            second = second,
            minimal = true,
            dialSize = min(maxWidth, maxHeight).coerceIn(72.dp, 220.dp),
            palette = palette,
        )

        NightClockStyle.FLIP_RETRO -> DashboardFlipRetroClock(
            hourText = hourText,
            minuteText = minuteText,
            amPmText = amPmText,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            palette = palette,
        )

        NightClockStyle.DASH_HUD -> DashboardHudClock(
            formattedTime = formattedTime,
            amPmText = amPmText,
            displaySpeed = displaySpeed,
            unitLabel = unitLabel,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            palette = palette,
        )

        NightClockStyle.NIGHT_RED -> DashboardFramedDigitalClock(
            formattedTime = formattedTime,
            amPmText = amPmText,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            palette = palette,
        )
    }
}

@Composable
private fun DashboardAnalogClock(
    hour: Int,
    minute: Int,
    second: Int,
    minimal: Boolean,
    dialSize: Dp,
    palette: NightClockPalette,
) {
    Box(
        modifier = Modifier
            .size(dialSize)
            .aspectRatio(1f)
            .testTag("dashboard_clock_time"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = minOf(size.width, size.height) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(color = palette.dialSurface, radius = radius - 2.dp.toPx(), center = center)
            drawCircle(
                color = palette.dialStroke,
                radius = radius - 2.dp.toPx(),
                center = center,
                style = Stroke(width = if (minimal) 1.5.dp.toPx() else 2.dp.toPx()),
            )
            if (!minimal) {
                drawCircle(
                    color = palette.dialStroke.copy(alpha = 0.65f),
                    radius = radius * 0.72f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            val tickCount = if (minimal) 12 else 60
            for (i in 0 until tickCount) {
                val isMajor = if (minimal) i % 3 == 0 else i % 5 == 0
                val rad = ((i * (360f / tickCount)) - 90f) * (PI / 180.0)
                val outer = radius - 7.dp.toPx()
                val inner = when {
                    minimal && isMajor -> outer - (radius * 0.13f)
                    minimal -> outer - (radius * 0.06f)
                    isMajor -> outer - (radius * 0.13f)
                    else -> outer - (radius * 0.05f)
                }
                drawLine(
                    color = if (isMajor) palette.primaryText.copy(alpha = 0.85f) else palette.secondaryText.copy(alpha = 0.45f),
                    start = Offset(center.x + (cos(rad) * inner).toFloat(), center.y + (sin(rad) * inner).toFloat()),
                    end = Offset(center.x + (cos(rad) * outer).toFloat(), center.y + (sin(rad) * outer).toFloat()),
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            val hourAngle = (((hour % 12) + minute / 60f) * 30f - 90f) * (PI / 180.0)
            val minuteAngle = ((minute + second / 60f) * 6f - 90f) * (PI / 180.0)
            val secondAngle = (second * 6f - 90f) * (PI / 180.0)

            drawLine(
                color = palette.primaryText,
                start = center,
                end = Offset(
                    center.x + (cos(hourAngle) * radius * 0.48f).toFloat(),
                    center.y + (sin(hourAngle) * radius * 0.48f).toFloat(),
                ),
                strokeWidth = if (minimal) 3.2.dp.toPx() else 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = palette.primaryText.copy(alpha = 0.92f),
                start = center,
                end = Offset(
                    center.x + (cos(minuteAngle) * radius * 0.68f).toFloat(),
                    center.y + (sin(minuteAngle) * radius * 0.68f).toFloat(),
                ),
                strokeWidth = if (minimal) 2.3.dp.toPx() else 2.8.dp.toPx(),
                cap = StrokeCap.Round,
            )
            if (!minimal) {
                drawLine(
                    color = palette.accent,
                    start = Offset(
                        center.x - (cos(secondAngle) * radius * 0.14f).toFloat(),
                        center.y - (sin(secondAngle) * radius * 0.14f).toFloat(),
                    ),
                    end = Offset(
                        center.x + (cos(secondAngle) * radius * 0.78f).toFloat(),
                        center.y + (sin(secondAngle) * radius * 0.78f).toFloat(),
                    ),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(color = palette.accent, radius = 4.dp.toPx(), center = center)
            drawCircle(color = palette.background, radius = 1.6.dp.toPx(), center = center)
        }
    }
}

@Composable
private fun DashboardFlipRetroClock(
    hourText: String,
    minuteText: String,
    amPmText: String,
    maxWidth: Dp,
    maxHeight: Dp,
    palette: NightClockPalette,
) {
    val hasAmPm = amPmText.isNotBlank()
    val gap = 8.dp
    val colonSlot = 10.dp
    val amPmReserveH = if (hasAmPm) 22.dp else 0.dp
    val usableHeight = (maxHeight - amPmReserveH).coerceAtLeast(48.dp)
    val tileW = ((maxWidth - colonSlot - (gap * 2) - 4.dp) / 2f).coerceIn(44.dp, 118.dp)
    val tileH = min(usableHeight * 0.86f, tileW * 1.18f).coerceIn(52.dp, 134.dp)
    val fontSp = (min(tileW * 0.56f, tileH * 0.52f).value).coerceIn(22f, 62f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag("dashboard_clock_time"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                DashboardFlipTile(value = hourText, width = tileW, height = tileH, fontSp = fontSp, palette = palette)
                Column(verticalArrangement = Arrangement.spacedBy((tileH * 0.14f).coerceIn(6.dp, 14.dp))) {
                    Box(
                        modifier = Modifier
                            .size((tileW * 0.085f).coerceIn(5.dp, 8.dp))
                            .clip(RoundedCornerShape(50))
                            .background(palette.accent),
                    )
                    Box(
                        modifier = Modifier
                            .size((tileW * 0.085f).coerceIn(5.dp, 8.dp))
                            .clip(RoundedCornerShape(50))
                            .background(palette.accent),
                    )
                }
                DashboardFlipTile(value = minuteText, width = tileW, height = tileH, fontSp = fontSp, palette = palette)
            }
            if (hasAmPm) {
                Text(
                    text = amPmText,
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                    ),
                    color = palette.secondaryText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DashboardFlipTile(
    value: String,
    width: Dp,
    height: Dp,
    fontSp: Float,
    palette: NightClockPalette,
) {
    var displayedValue by remember { mutableStateOf(value) }
    val flipProgress = remember { Animatable(1f) }

    LaunchedEffect(value) {
        if (value != displayedValue) {
            flipProgress.snapTo(0f)
            flipProgress.animateTo(0.5f, animationSpec = tween(durationMillis = 150))
            displayedValue = value
            flipProgress.animateTo(1f, animationSpec = tween(durationMillis = 180))
        }
    }

    val p = flipProgress.value
    val rotationDeg = if (p < 0.5f) -90f * (p * 2f) else 90f * ((1f - p) * 2f)
    val corner = (width * 0.16f).coerceIn(10.dp, 18.dp)
    val shape = RoundedCornerShape(corner)

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                rotationX = rotationDeg
                cameraDistance = 12f * density
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.dialSurface, palette.background.copy(alpha = 0.9f)),
                ),
            )
            .border(1.25.dp, palette.dialStroke, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = displayedValue,
            style = TextStyle(
                fontFamily = DisplayFontFamily,
                fontSize = fontSp.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = TabularFigures,
            ),
            color = palette.primaryText,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .height(1.5.dp)
                .background(palette.background.copy(alpha = 0.85f)),
        )
    }
}

@Composable
private fun DashboardHudClock(
    formattedTime: String,
    amPmText: String,
    displaySpeed: Int,
    unitLabel: String,
    maxWidth: Dp,
    maxHeight: Dp,
    palette: NightClockPalette,
) {
    val gaugeSize = min(maxWidth * 0.36f, maxHeight * 0.72f).coerceIn(58.dp, 108.dp)
    val remainingW = (maxWidth - gaugeSize - 14.dp).coerceAtLeast(60.dp)
    val fontSp = (min(remainingW * 0.36f, maxHeight * 0.44f).value).coerceIn(26f, 60f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.testTag("dashboard_clock_time"),
        ) {
            Box(
                modifier = Modifier.size(gaugeSize),
                contentAlignment = Alignment.Center,
            ) {
                val progress = (displaySpeed / 160f).coerceIn(0f, 1f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 5.dp.toPx()
                    val inset = stroke / 2f + 2.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = palette.dialStroke,
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    if (progress > 0f) {
                        drawArc(
                            color = palette.accent,
                            startAngle = 140f,
                            sweepAngle = 260f * progress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = displaySpeed.toString(),
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontSize = (gaugeSize.value * 0.30f).coerceIn(16f, 32f).sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = TabularFigures,
                        ),
                        color = palette.primaryText,
                    )
                    Text(
                        text = unitLabel,
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = palette.secondaryText,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.Start) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = formattedTime,
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontSize = fontSp.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-1.5).sp,
                            fontFeatureSettings = TabularFigures,
                        ),
                        color = palette.primaryText,
                        maxLines = 1,
                    )
                    if (amPmText.isNotBlank()) {
                        Text(
                            text = amPmText,
                            style = TextStyle(
                                fontFamily = DisplayFontFamily,
                                fontSize = (fontSp * 0.25f).coerceIn(10f, 15f).sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.accent,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .width((remainingW * 0.85f).coerceAtLeast(56.dp))
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(palette.accent.copy(alpha = 0.75f), Color.Transparent),
                            ),
                        ),
                )
            }
        }
    }
}

@Composable
private fun DashboardFramedDigitalClock(
    formattedTime: String,
    amPmText: String,
    maxWidth: Dp,
    maxHeight: Dp,
    palette: NightClockPalette,
) {
    val boxW = (maxWidth * 0.94f).coerceIn(120.dp, 260.dp)
    val boxH = (maxHeight * 0.78f).coerceIn(72.dp, 150.dp)
    val fontSp = (min(boxW * 0.28f, boxH * 0.48f).value).coerceIn(26f, 64f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .size(width = boxW, height = boxH)
                .testTag("dashboard_clock_time"),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val corner = 20.dp.toPx()
                drawRoundRect(color = palette.dialSurface, cornerRadius = CornerRadius(corner, corner))
                drawRoundRect(
                    color = palette.dialStroke,
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
                val pad = 12.dp.toPx()
                val seg = 11.dp.toPx()
                val stroke = 2.dp.toPx()
                val c = palette.accent.copy(alpha = 0.65f)
                drawLine(c, Offset(pad, pad), Offset(pad + seg, pad), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(c, Offset(pad, pad), Offset(pad, pad + seg), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad - seg, pad), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad, pad + seg), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(c, Offset(pad, size.height - pad), Offset(pad + seg, size.height - pad), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(c, Offset(pad, size.height - pad), Offset(pad, size.height - pad - seg), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(c, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - seg, size.height - pad), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(c, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - seg), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = formattedTime,
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontSize = fontSp.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-1.5).sp,
                            fontFeatureSettings = TabularFigures,
                        ),
                        color = palette.primaryText,
                        maxLines = 1,
                    )
                    if (amPmText.isNotBlank()) {
                        Text(
                            text = amPmText,
                            style = TextStyle(
                                fontFamily = DisplayFontFamily,
                                fontSize = (fontSp * 0.25f).coerceIn(10f, 15f).sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.accent,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.accent.copy(alpha = 0.7f)),
                )
            }
        }
    }
}

@Composable
private fun DashboardWeatherSummary(
    weather: WeatherState,
    tempText: String?,
    conditionText: String,
    locationLabel: String,
    accent: Color,
    compact: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = weatherConditionIcon(weather.condition, weather.isDay),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(if (compact) 26.dp else 30.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tempText ?: if (weather.isLoading) "…" else "—",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (compact) 20.sp else 24.sp,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = when {
                        tempText != null -> conditionText
                        weather.isLoading -> stringResource(R.string.dashboard_clock_weather_loading)
                        else -> stringResource(R.string.dashboard_clock_weather_unavailable)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (locationLabel.isNotBlank()) {
            val isPersian = remember(locationLabel) { containsPersianOrArabic(locationLabel) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Place,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = locationLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = if (isPersian) PersianFontFamily else DisplayFontFamily,
                        textDirection = TextDirection.Content,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
