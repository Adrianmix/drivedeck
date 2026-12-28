package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.data.DashboardTheme

val LocalAutomotiveColors = staticCompositionLocalOf { DarkAutomotiveColors }
val LocalDashboardTheme = staticCompositionLocalOf { DashboardTheme.CLASSIC }
val LocalPerformanceMode = staticCompositionLocalOf { false }

private val ColorTokenDarkPrimaryContainer = Color(0xFF102A3C)
private val ColorTokenLightPrimaryContainer = Color(0xFFE0F2FE)

/**
 * Ensures Material 3 container, outlineVariant, and error roles match the active cockpit palette
 * instead of falling back to Material's default purple/neutral tones.
 */
private fun ColorScheme.withDerivedContainers(
    darkTheme: Boolean,
    canvas: Color,
    card: Color,
    elevated: Color,
    outlineColor: Color,
): ColorScheme {
    val errorColor = if (darkTheme) Color(0xFFF87171) else Color(0xFFDC2626)
    val onErrorColor = if (darkTheme) Color(0xFF2B0A0A) else PureWhite
    val errorContainerColor = if (darkTheme) Color(0xFF471618) else Color(0xFFFEE2E2)
    val onErrorContainerColor = if (darkTheme) Color(0xFFFECACA) else Color(0xFF7F1D1D)
    return copy(
        surfaceContainerLowest = if (darkTheme) lerp(canvas, Color.Black, 0.25f) else PureWhite,
        surfaceContainerLow = lerp(canvas, card, if (darkTheme) 0.55f else 0.65f),
        surfaceContainer = card,
        surfaceContainerHigh = lerp(card, elevated, 0.55f),
        surfaceContainerHighest = elevated,
        outlineVariant = lerp(card, outlineColor, if (darkTheme) 0.65f else 0.72f),
        error = errorColor,
        onError = onErrorColor,
        errorContainer = errorContainerColor,
        onErrorContainer = onErrorContainerColor,
    )
}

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
).withDerivedContainers(
    darkTheme = true,
    canvas = DarkCanvas,
    card = DarkCard,
    elevated = DarkSurfaceElevated,
    outlineColor = DarkDivider,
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
).withDerivedContainers(
    darkTheme = false,
    canvas = LightCanvas,
    card = LightCard,
    elevated = LightSurfaceElevated,
    outlineColor = LightDivider,
)

private fun resolveColorScheme(
    dashboardTheme: DashboardTheme,
    darkTheme: Boolean,
): ColorScheme = when (dashboardTheme) {
    DashboardTheme.CLASSIC -> if (darkTheme) DarkColorScheme else LightColorScheme

    DashboardTheme.PERFORMANCE -> if (darkTheme) {
        val outline = Color(0xFF33292B)
        darkColorScheme(
            primary = SportDarkAccent,
            onPrimary = PureWhite,
            primaryContainer = Color(0xFF3E1818),
            onPrimaryContainer = Color(0xFFFFDAD6),
            secondary = SportDarkSecondary,
            onSecondary = PureWhite,
            background = SportDarkCanvas,
            onBackground = DarkOnSurface,
            surface = SportDarkCard,
            onSurface = DarkOnSurface,
            surfaceVariant = SportDarkElevated,
            onSurfaceVariant = Color(0xFFAD9D9D),
            outline = outline,
        ).withDerivedContainers(
            darkTheme = true,
            canvas = SportDarkCanvas,
            card = SportDarkCard,
            elevated = SportDarkElevated,
            outlineColor = outline,
        )
    } else {
        val elevated = Color(0xFFEDE4E4)
        val outline = Color(0xFFD6C7C7)
        lightColorScheme(
            primary = SportLightAccent,
            onPrimary = PureWhite,
            primaryContainer = Color(0xFFFEE2E2),
            onPrimaryContainer = Color(0xFF7F1D1D),
            secondary = SportLightSecondary,
            onSecondary = PureWhite,
            background = SportLightCanvas,
            onBackground = LightOnSurface,
            surface = SportLightCard,
            onSurface = LightOnSurface,
            surfaceVariant = elevated,
            onSurfaceVariant = Color(0xFF6B5A5A),
            outline = outline,
        ).withDerivedContainers(
            darkTheme = false,
            canvas = SportLightCanvas,
            card = SportLightCard,
            elevated = elevated,
            outlineColor = outline,
        )
    }

    DashboardTheme.EMERALD_EV -> if (darkTheme) {
        val outline = Color(0xFF213C34)
        darkColorScheme(
            primary = EmeraldDarkAccent,
            onPrimary = Color(0xFF05291E),
            primaryContainer = Color(0xFF133A2E),
            onPrimaryContainer = Color(0xFFD1FAE5),
            secondary = EmeraldDarkSecondary,
            onSecondary = Color(0xFF05291E),
            background = EmeraldDarkCanvas,
            onBackground = Color(0xFFECFDF5),
            surface = EmeraldDarkCard,
            onSurface = Color(0xFFECFDF5),
            surfaceVariant = EmeraldDarkElevated,
            onSurfaceVariant = Color(0xFF8FB0A5),
            outline = outline,
        ).withDerivedContainers(
            darkTheme = true,
            canvas = EmeraldDarkCanvas,
            card = EmeraldDarkCard,
            elevated = EmeraldDarkElevated,
            outlineColor = outline,
        )
    } else {
        val elevated = Color(0xFFDDECE5)
        val outline = Color(0xFFBDD4CA)
        lightColorScheme(
            primary = EmeraldLightAccent,
            onPrimary = PureWhite,
            primaryContainer = Color(0xFFD1FAE5),
            onPrimaryContainer = Color(0xFF064E3B),
            secondary = EmeraldLightSecondary,
            onSecondary = PureWhite,
            background = EmeraldLightCanvas,
            onBackground = Color(0xFF0A241C),
            surface = EmeraldLightCard,
            onSurface = Color(0xFF0A241C),
            surfaceVariant = elevated,
            onSurfaceVariant = Color(0xFF4B6D62),
            outline = outline,
        ).withDerivedContainers(
            darkTheme = false,
            canvas = EmeraldLightCanvas,
            card = EmeraldLightCard,
            elevated = elevated,
            outlineColor = outline,
        )
    }

    DashboardTheme.AMBER_RETRO -> if (darkTheme) {
        val outline = Color(0xFF3D3124)
        darkColorScheme(
            primary = AmberDarkAccent,
            onPrimary = Color(0xFF241400),
            primaryContainer = Color(0xFF3E2B11),
            onPrimaryContainer = Color(0xFFFEF3C7),
            secondary = AmberDarkSecondary,
            onSecondary = Color(0xFF241400),
            background = AmberDarkCanvas,
            onBackground = Color(0xFFFCF4E8),
            surface = AmberDarkCard,
            onSurface = Color(0xFFFCF4E8),
            surfaceVariant = AmberDarkElevated,
            onSurfaceVariant = Color(0xFFB5A188),
            outline = outline,
        ).withDerivedContainers(
            darkTheme = true,
            canvas = AmberDarkCanvas,
            card = AmberDarkCard,
            elevated = AmberDarkElevated,
            outlineColor = outline,
        )
    } else {
        val elevated = Color(0xFFEBE1D3)
        val outline = Color(0xFFD2C1AA)
        lightColorScheme(
            primary = AmberLightAccent,
            onPrimary = PureWhite,
            primaryContainer = Color(0xFFFEF3C7),
            onPrimaryContainer = Color(0xFF78350F),
            secondary = AmberLightSecondary,
            onSecondary = PureWhite,
            background = AmberLightCanvas,
            onBackground = Color(0xFF261C12),
            surface = AmberLightCard,
            onSurface = Color(0xFF261C12),
            surfaceVariant = elevated,
            onSurfaceVariant = Color(0xFF73624E),
            outline = outline,
        ).withDerivedContainers(
            darkTheme = false,
            canvas = AmberLightCanvas,
            card = AmberLightCard,
            elevated = elevated,
            outlineColor = outline,
        )
    }

    DashboardTheme.POLESTAR -> if (darkTheme) {
        val outline = Color(0xFF2B2F3D)
        darkColorScheme(
            primary = NordicDarkAccent,
            onPrimary = Color(0xFF14162E),
            primaryContainer = Color(0xFF262A4C),
            onPrimaryContainer = Color(0xFFE0E7FF),
            secondary = NordicDarkSecondary,
            onSecondary = Color(0xFF14162E),
            background = NordicDarkCanvas,
            onBackground = Color(0xFFF3F4F8),
            surface = NordicDarkCard,
            onSurface = Color(0xFFF3F4F8),
            surfaceVariant = NordicDarkElevated,
            onSurfaceVariant = Color(0xFF9399AE),
            outline = outline,
        ).withDerivedContainers(
            darkTheme = true,
            canvas = NordicDarkCanvas,
            card = NordicDarkCard,
            elevated = NordicDarkElevated,
            outlineColor = outline,
        )
    } else {
        val elevated = Color(0xFFE4E7F0)
        val outline = Color(0xFFC9CDD9)
        lightColorScheme(
            primary = NordicLightAccent,
            onPrimary = PureWhite,
            primaryContainer = Color(0xFFE0E7FF),
            onPrimaryContainer = Color(0xFF312E81),
            secondary = NordicLightSecondary,
            onSecondary = PureWhite,
            background = NordicLightCanvas,
            onBackground = Color(0xFF141621),
            surface = NordicLightCard,
            onSurface = Color(0xFF141621),
            surfaceVariant = elevated,
            onSurfaceVariant = Color(0xFF5D6478),
            outline = outline,
        ).withDerivedContainers(
            darkTheme = false,
            canvas = NordicLightCanvas,
            card = NordicLightCard,
            elevated = elevated,
            outlineColor = outline,
        )
    }

    DashboardTheme.TITANIUM -> if (darkTheme) {
        val outline = Color(0xFF2D3643)
        darkColorScheme(
            primary = TitaniumDarkAccent,
            onPrimary = Color(0xFF0A1628),
            primaryContainer = Color(0xFF1A2D46),
            onPrimaryContainer = Color(0xFFDBEAFE),
            secondary = TitaniumDarkSecondary,
            onSecondary = Color(0xFF0F172A),
            background = TitaniumDarkCanvas,
            onBackground = Color(0xFFF1F5F9),
            surface = TitaniumDarkCard,
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = TitaniumDarkElevated,
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = outline,
        ).withDerivedContainers(
            darkTheme = true,
            canvas = TitaniumDarkCanvas,
            card = TitaniumDarkCard,
            elevated = TitaniumDarkElevated,
            outlineColor = outline,
        )
    } else {
        val elevated = Color(0xFFE2E8F0)
        val outline = Color(0xFFC1CCD9)
        lightColorScheme(
            primary = TitaniumLightAccent,
            onPrimary = PureWhite,
            primaryContainer = Color(0xFFDBEAFE),
            onPrimaryContainer = Color(0xFF1E3A8A),
            secondary = TitaniumLightSecondary,
            onSecondary = PureWhite,
            background = TitaniumLightCanvas,
            onBackground = Color(0xFF0F172A),
            surface = TitaniumLightCard,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = elevated,
            onSurfaceVariant = Color(0xFF526071),
            outline = outline,
        ).withDerivedContainers(
            darkTheme = false,
            canvas = TitaniumLightCanvas,
            card = TitaniumLightCard,
            elevated = elevated,
            outlineColor = outline,
        )
    }
}

internal fun resolveAutomotiveColors(
    dashboardTheme: DashboardTheme,
    darkTheme: Boolean,
): AutomotiveColors = when (dashboardTheme) {
    DashboardTheme.CLASSIC -> if (darkTheme) DarkAutomotiveColors else LightAutomotiveColors
    DashboardTheme.PERFORMANCE -> if (darkTheme) SportDarkAutomotiveColors else SportLightAutomotiveColors
    DashboardTheme.EMERALD_EV -> if (darkTheme) EmeraldDarkAutomotiveColors else EmeraldLightAutomotiveColors
    DashboardTheme.AMBER_RETRO -> if (darkTheme) AmberDarkAutomotiveColors else AmberLightAutomotiveColors
    DashboardTheme.POLESTAR -> if (darkTheme) NordicDarkAutomotiveColors else NordicLightAutomotiveColors
    DashboardTheme.TITANIUM -> if (darkTheme) TitaniumDarkAutomotiveColors else TitaniumLightAutomotiveColors
}

private fun resolveShapes(dashboardTheme: DashboardTheme): Shapes = when (dashboardTheme) {
    DashboardTheme.CLASSIC -> Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(24.dp),
    )
    DashboardTheme.PERFORMANCE -> Shapes(
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(10.dp),
        extraLarge = RoundedCornerShape(12.dp),
    )
    DashboardTheme.EMERALD_EV -> Shapes(
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )
    DashboardTheme.AMBER_RETRO -> Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(16.dp),
    )
    DashboardTheme.POLESTAR -> Shapes(
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(5.dp),
        large = RoundedCornerShape(6.dp),
        extraLarge = RoundedCornerShape(8.dp),
    )
    DashboardTheme.TITANIUM -> Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(14.dp),
    )
}

object DriveDeckTheme {
    val colors: AutomotiveColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAutomotiveColors.current

    val dashboardTheme: DashboardTheme
        @Composable
        @ReadOnlyComposable
        get() = LocalDashboardTheme.current

    val isPerformanceMode: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalPerformanceMode.current
}

@Composable
fun DriveDeckTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dashboardTheme: DashboardTheme = DashboardTheme.CLASSIC,
    performanceMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(dashboardTheme, darkTheme) {
        resolveColorScheme(dashboardTheme, darkTheme)
    }
    val automotiveColors = remember(dashboardTheme, darkTheme) {
        resolveAutomotiveColors(dashboardTheme, darkTheme)
    }
    val shapes = remember(dashboardTheme) {
        resolveShapes(dashboardTheme)
    }

    CompositionLocalProvider(
        LocalAutomotiveColors provides automotiveColors,
        LocalDashboardTheme provides dashboardTheme,
        LocalPerformanceMode provides performanceMode,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DriveDeckTypography,
            shapes = shapes,
            content = content,
        )
    }
}
