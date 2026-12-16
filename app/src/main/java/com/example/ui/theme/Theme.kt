package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalAutomotiveColors = staticCompositionLocalOf { DarkAutomotiveColors }

private val ColorTokenDarkPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF102A3C)
private val ColorTokenLightPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFE0F2FE)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccentCyan,
    onPrimary = PureObsidian,
    primaryContainer = ColorTokenDarkPrimaryContainer,
    onPrimaryContainer = DarkAccentCyanSoft,
    secondary = DarkAccentBlue,
    onSecondary = PureWhite,
    background = DarkCanvas,
    onBackground = DarkOnSurface,
    surface = DarkCard,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkDivider,
)

private val LightColorScheme = lightColorScheme(
    primary = LightAccentCyan,
    onPrimary = PureWhite,
    primaryContainer = ColorTokenLightPrimaryContainer,
    onPrimaryContainer = LightAccentCyanDeep,
    secondary = LightAccentBlue,
    onSecondary = PureWhite,
    background = LightCanvas,
    onBackground = LightOnSurface,
    surface = LightCard,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightDivider,
)

val DriveDeckShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

object DriveDeckTheme {
    val colors: AutomotiveColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAutomotiveColors.current
}

@Composable
fun DriveDeckTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val automotiveColors = if (darkTheme) DarkAutomotiveColors else LightAutomotiveColors

    CompositionLocalProvider(LocalAutomotiveColors provides automotiveColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DriveDeckTypography,
            shapes = DriveDeckShapes,
            content = content,
        )
    }
}
