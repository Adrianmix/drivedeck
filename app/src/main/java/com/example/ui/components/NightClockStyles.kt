package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NightClockStyle
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.TabularFigures
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Fixed theme-independent obsidian palettes for Night Clock so changing the
 * dashboard theme or light/dark mode never alters glare-free night clock colors.
 */
internal data class NightClockPalette(
    val background: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val dialSurface: Color,
    val dialStroke: Color,
)

internal fun nightClockPaletteFor(style: NightClockStyle): NightClockPalette = when (style) {
    NightClockStyle.DIGITAL_CLEAN -> NightClockPalette(
        background = Color(0xFF030407),
        primaryText = Color(0xFF9EA7B8),
        secondaryText = Color(0xFF5D6677),
        accent = Color(0xFF4CA8D8),
        dialSurface = Color(0xFF090C12),
        dialStroke = Color(0xFF1E2633),
    )

    NightClockStyle.ANALOG_CHRONO -> NightClockPalette(
        background = Color(0xFF040507),
        primaryText = Color(0xFFD6CEBE),
        secondaryText = Color(0xFF7B766B),
        accent = Color(0xFFD47B3E),
        dialSurface = Color(0xFF0B0D12),
        dialStroke = Color(0xFF282D36),
    )

    NightClockStyle.ANALOG_MINIMAL -> NightClockPalette(
        background = Color(0xFF020305),
        primaryText = Color(0xFFACB6C6),
        secondaryText = Color(0xFF586274),
        accent = Color(0xFF6DA6C2),
        dialSurface = Color(0xFF07090E),
        dialStroke = Color(0xFF1B212D),
    )

    NightClockStyle.FLIP_RETRO -> NightClockPalette(
        background = Color(0xFF050403),
        primaryText = Color(0xFFE0A458),
        secondaryText = Color(0xFF836846),
        accent = Color(0xFFC87D2F),
        dialSurface = Color(0xFF12100E),
        dialStroke = Color(0xFF2C251E),
    )

    NightClockStyle.DASH_HUD -> NightClockPalette(
        background = Color(0xFF020406),
        primaryText = Color(0xFF7FD9CE),
        secondaryText = Color(0xFF4A7E78),
        accent = Color(0xFF42B8AA),
        dialSurface = Color(0xFF071012),
        dialStroke = Color(0xFF153230),
    )

    NightClockStyle.NIGHT_RED -> NightClockPalette(
        background = Color(0xFF050101),
        primaryText = Color(0xFFC94B4B),
        secondaryText = Color(0xFF7B3232),
        accent = Color(0xFFD84343),
        dialSurface = Color(0xFF130505),
        dialStroke = Color(0xFF341414),
    )
}

@Composable
internal fun NightClockDigitalCleanFace(
    formattedTime: String,
    palette: NightClockPalette,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = formattedTime,
            style = TextStyle(
                fontFamily = DisplayFontFamily,
                fontSize = 86.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-2).sp,
                fontFeatureSettings = TabularFigures,
            ),
            color = palette.primaryText,
            maxLines = 1,
            modifier = modifier.testTag("night_clock_time"),
        )
    }
}

@Composable
internal fun NightClockAnalogFace(
    hour: Int,
    minute: Int,
    second: Int,
    minimal: Boolean,
    palette: NightClockPalette,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(if (minimal) 196.dp else 212.dp)
            .aspectRatio(1f)
            .testTag(if (minimal) "night_clock_analog_minimal" else "night_clock_analog_chrono"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = min(size.width, size.height)
            val radius = diameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Subtle dial base
            drawCircle(
                color = palette.dialSurface,
                radius = radius - 2.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = palette.dialStroke,
                radius = radius - 2.dp.toPx(),
                center = center,
                style = Stroke(width = if (minimal) 1.5.dp.toPx() else 2.dp.toPx()),
            )

            // Inner ring for classic chrono look
            if (!minimal) {
                drawCircle(
                    color = palette.dialStroke.copy(alpha = 0.65f),
                    radius = radius * 0.72f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // Hour & minute ticks
            val tickCount = if (minimal) 12 else 60
            for (i in 0 until tickCount) {
                val isMajor = if (minimal) i % 3 == 0 else i % 5 == 0
                val angleDeg = (i * (360f / tickCount)) - 90f
                val rad = angleDeg * (PI / 180.0)
                val outer = radius - 9.dp.toPx()
                val inner = when {
                    minimal && isMajor -> outer - 12.dp.toPx()
                    minimal -> outer - 5.dp.toPx()
                    isMajor -> outer - 13.dp.toPx()
                    else -> outer - 5.dp.toPx()
                }
                val start = Offset(
                    x = center.x + (cos(rad) * inner).toFloat(),
                    y = center.y + (sin(rad) * inner).toFloat(),
                )
                val end = Offset(
                    x = center.x + (cos(rad) * outer).toFloat(),
                    y = center.y + (sin(rad) * outer).toFloat(),
                )
                drawLine(
                    color = if (isMajor) palette.primaryText.copy(alpha = 0.78f) else palette.secondaryText.copy(alpha = 0.45f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Clock hands
            val hourAngle = (((hour % 12) + minute / 60f) * 30f - 90f) * (PI / 180.0)
            val minuteAngle = ((minute + second / 60f) * 6f - 90f) * (PI / 180.0)
            val secondAngle = (second * 6f - 90f) * (PI / 180.0)

            // Hour hand
            drawLine(
                color = palette.primaryText,
                start = center,
                end = Offset(
                    x = center.x + (cos(hourAngle) * radius * 0.48f).toFloat(),
                    y = center.y + (sin(hourAngle) * radius * 0.48f).toFloat(),
                ),
                strokeWidth = if (minimal) 3.5.dp.toPx() else 4.5.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Minute hand
            drawLine(
                color = palette.primaryText.copy(alpha = 0.92f),
                start = center,
                end = Offset(
                    x = center.x + (cos(minuteAngle) * radius * 0.68f).toFloat(),
                    y = center.y + (sin(minuteAngle) * radius * 0.68f).toFloat(),
                ),
                strokeWidth = if (minimal) 2.5.dp.toPx() else 3.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Accent sweep second hand (dimmer in minimal mode)
            if (!minimal) {
                drawLine(
                    color = palette.accent.copy(alpha = 0.85f),
                    start = Offset(
                        x = center.x - (cos(secondAngle) * radius * 0.14f).toFloat(),
                        y = center.y - (sin(secondAngle) * radius * 0.14f).toFloat(),
                    ),
                    end = Offset(
                        x = center.x + (cos(secondAngle) * radius * 0.78f).toFloat(),
                        y = center.y + (sin(secondAngle) * radius * 0.78f).toFloat(),
                    ),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Center cap
            drawCircle(
                color = palette.accent,
                radius = if (minimal) 4.dp.toPx() else 5.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = palette.background,
                radius = if (minimal) 1.6.dp.toPx() else 2.dp.toPx(),
                center = center,
            )
        }
    }
}

@Composable
internal fun NightClockFlipRetroFace(
    hourText: String,
    minuteText: String,
    amPmText: String,
    palette: NightClockPalette,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.testTag("night_clock_time"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FlipTile(value = hourText, palette = palette)
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.accent.copy(alpha = 0.75f)),
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.accent.copy(alpha = 0.75f)),
                )
            }
            FlipTile(value = minuteText, palette = palette)
            if (amPmText.isNotBlank()) {
                Text(
                    text = amPmText,
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    ),
                    color = palette.secondaryText,
                    modifier = Modifier
                        .align(Alignment.Bottom)
                        .padding(bottom = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun FlipTile(
    value: String,
    palette: NightClockPalette,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .width(114.dp)
            .height(126.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.dialSurface.copy(alpha = 0.98f),
                        palette.background.copy(alpha = 0.95f),
                    ),
                ),
            )
            .border(1.5.dp, palette.dialStroke, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = value,
            style = TextStyle(
                fontFamily = DisplayFontFamily,
                fontSize = 68.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = TabularFigures,
            ),
            color = palette.primaryText,
            maxLines = 1,
        )
        // Classic split-flap hinge divider
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .height(2.dp)
                    .width(110.dp)
                    .background(palette.background.copy(alpha = 0.85f)),
            )
        }
    }
}

@Composable
internal fun NightClockDashHudFace(
    formattedTime: String,
    displaySpeed: Int,
    unitLabel: String,
    palette: NightClockPalette,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.testTag("night_clock_time"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            // Compact HUD speed arc gauge
            Box(
                modifier = Modifier.size(136.dp),
                contentAlignment = Alignment.Center,
            ) {
                val progress = (displaySpeed / 160f).coerceIn(0f, 1f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 7.dp.toPx()
                    val inset = stroke / 2f + 4.dp.toPx()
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
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = TabularFigures,
                        ),
                        color = palette.primaryText,
                    )
                    Text(
                        text = unitLabel,
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.sp,
                        ),
                        color = palette.secondaryText,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = formattedTime,
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontSize = 74.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-2).sp,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = palette.primaryText,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .width(140.dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(palette.accent.copy(alpha = 0.7f), Color.Transparent),
                            ),
                        ),
                )
            }
        }
    }
}

@Composable
internal fun NightClockNightRedFace(
    formattedTime: String,
    palette: NightClockPalette,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .size(width = 296.dp, height = 166.dp)
                .testTag("night_clock_time"),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val corner = 26.dp.toPx()
                drawRoundRect(
                    color = palette.dialSurface,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
                )
                drawRoundRect(
                    color = palette.dialStroke,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                // Inner night-vision crosshair corner ticks
                val pad = 16.dp.toPx()
                val seg = 14.dp.toPx()
                val stroke = 2.dp.toPx()
                val c = palette.accent.copy(alpha = 0.55f)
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
                Text(
                    text = formattedTime,
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-1.5).sp,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = palette.primaryText,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(88.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.accent.copy(alpha = 0.6f)),
                )
            }
        }
    }
}

