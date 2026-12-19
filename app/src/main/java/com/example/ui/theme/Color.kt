package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Core Automotive Dark Palette
val DarkCanvas = Color(0xFF0D1117)
val DarkRail = Color(0xFF0A0D12)
val DarkCard = Color(0xFF161B22)
val DarkCardTop = Color(0xFF1A212B)
val DarkCardBottom = Color(0xFF13181F)
val DarkSurfaceElevated = Color(0xFF1E2530)
val DarkRailCapsule = Color(0xFF192029)
val DarkDivider = Color(0xFF252D38)
val DarkOnSurface = Color(0xFFF0F4F8)
val DarkOnSurfaceMuted = Color(0xFF8B949E)
val DarkAccentCyan = Color(0xFF38BDF8)
val DarkAccentCyanSoft = Color(0xFFE0F2FE)
val DarkAccentBlue = Color(0xFF3B82F6)

// Core Automotive Light Palette
val LightCanvas = Color(0xFFF3F5F8)
val LightRail = Color(0xFFE9EEF4)
val LightCard = Color(0xFFFFFFFF)
val LightCardTop = Color(0xFFFFFFFF)
val LightCardBottom = Color(0xFFFAFBFD)
val LightSurfaceElevated = Color(0xFFE5EBF2)
val LightRailCapsule = Color(0xFFDCE4ED)
val LightDivider = Color(0xFFCCD5E0)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceMuted = Color(0xFF64748B)
val LightAccentCyan = Color(0xFF0284C7)
val LightAccentCyanDeep = Color(0xFF0369A1)
val LightAccentBlue = Color(0xFF2563EB)

// Shared Semantic Tokens
val CompassRed = Color(0xFFEF4444)
val SpeedYellowDark = Color(0xFFFACC15)
val SpeedYellowLight = Color(0xFFEAB308)
val StatusGreen = Color(0xFF22C55E)
val StatusAmber = Color(0xFFF59E0B)
val PureWhite = Color(0xFFFFFFFF)
val PureObsidian = Color(0xFF0D1117)

// Visualizer Spectral Tokens
val VizCyan = Color(0xFF22D3EE)
val VizBlue = Color(0xFF3B82F6)
val VizViolet = Color(0xFF8B5CF6)
val VizMagenta = Color(0xFFEC4899)
val VizRgbRed = Color(0xFFFF1744)
val VizRgbGreen = Color(0xFF00E676)
val VizRgbBlue = Color(0xFF2979FF)
val VizRgbRedLight = Color(0xFFE11D48)
val VizRgbGreenLight = Color(0xFF16A34A)
val VizRgbBlueLight = Color(0xFF2563EB)

@Immutable
data class AutomotiveColors(
    val railBackground: Color,
    val railCapsuleBackground: Color,
    val railDivider: Color,
    val railActiveIndicator: Color,
    val cardBorder: Color,
    val cardSurfaceTop: Color,
    val cardSurfaceBottom: Color,
    val gaugeTrack: Color,
    val gaugeTick: Color,
    val gaugeTickActive: Color,
    val gaugeArcStart: Color,
    val gaugeArcEnd: Color,
    val gaugeGlow: Color,
    val gaugeOuterRim: Color,
    val volumeActive: Color,
    val volumeTrack: Color,
    val volumeThumb: Color,
    val volumeThumbRing: Color,
    val playButtonContainer: Color,
    val playButtonContent: Color,
    val seekTrack: Color,
    val seekActive: Color,
    val seekThumb: Color,
    val overlaySurface: Color,
    val overlayBorder: Color,
    val statusSuccess: Color,
    val statusWarning: Color,
    val speedCaution: Color,
    val speedWarning: Color,
    val artFallbackStart: Color,
    val artFallbackEnd: Color,
    val artFallbackAccent: Color,
    val drawerScrim: Color,
    val vizCyan: Color,
    val vizBlue: Color,
    val vizViolet: Color,
    val vizMagenta: Color,
    val vizRed: Color,
    val vizGreen: Color,
    val vizRgbBlue: Color,
    val isDark: Boolean,
)

val DarkAutomotiveColors = AutomotiveColors(
    railBackground = DarkRail,
    railCapsuleBackground = DarkRailCapsule,
    railDivider = DarkDivider,
    railActiveIndicator = Color(0xFF232B36),
    cardBorder = Color(0x14FFFFFF),
    cardSurfaceTop = DarkCardTop,
    cardSurfaceBottom = DarkCardBottom,
    gaugeTrack = Color(0xFF26303D),
    gaugeTick = Color(0xFF4B5565),
    gaugeTickActive = Color(0xFFBAE6FD),
    gaugeArcStart = Color(0xFF0EA5E9),
    gaugeArcEnd = DarkAccentCyanSoft,
    gaugeGlow = DarkAccentCyan,
    gaugeOuterRim = Color(0xFFF1F5F9),
    volumeActive = DarkAccentBlue,
    volumeTrack = Color(0xFF333D4B),
    volumeThumb = PureWhite,
    volumeThumbRing = Color(0x333B82F6),
    playButtonContainer = PureWhite,
    playButtonContent = PureObsidian,
    seekTrack = Color(0xFF303947),
    seekActive = DarkOnSurface,
    seekThumb = PureWhite,
    overlaySurface = Color(0xEB1A212B),
    overlayBorder = Color(0x1FFFFFFF),
    statusSuccess = StatusGreen,
    statusWarning = StatusAmber,
    speedCaution = SpeedYellowDark,
    speedWarning = CompassRed,
    artFallbackStart = Color(0xFF1F2A3A),
    artFallbackEnd = Color(0xFF111822),
    artFallbackAccent = DarkAccentCyan,
    drawerScrim = Color(0xF50B0F15),
    vizCyan = VizCyan,
    vizBlue = VizBlue,
    vizViolet = VizViolet,
    vizMagenta = VizMagenta,
    vizRed = VizRgbRed,
    vizGreen = VizRgbGreen,
    vizRgbBlue = VizRgbBlue,
    isDark = true,
)

val LightAutomotiveColors = AutomotiveColors(
    railBackground = LightRail,
    railCapsuleBackground = LightRailCapsule,
    railDivider = LightDivider,
    railActiveIndicator = Color(0xFFD3DCE7),
    cardBorder = Color(0x140F172A),
    cardSurfaceTop = LightCardTop,
    cardSurfaceBottom = LightCardBottom,
    gaugeTrack = Color(0xFFDCE3EC),
    gaugeTick = Color(0xFF94A3B8),
    gaugeTickActive = LightAccentCyanDeep,
    gaugeArcStart = LightAccentCyan,
    gaugeArcEnd = Color(0xFF38BDF8),
    gaugeGlow = Color(0xFF0EA5E9),
    gaugeOuterRim = LightAccentCyanDeep,
    volumeActive = LightAccentBlue,
    volumeTrack = Color(0xFFBFCBD9),
    volumeThumb = PureWhite,
    volumeThumbRing = Color(0x402563EB),
    playButtonContainer = LightOnSurface,
    playButtonContent = PureWhite,
    seekTrack = Color(0xFFCBD5E1),
    seekActive = LightOnSurface,
    seekThumb = LightOnSurface,
    overlaySurface = Color(0xF2FFFFFF),
    overlayBorder = Color(0x1C0F172A),
    statusSuccess = StatusGreen,
    statusWarning = StatusAmber,
    speedCaution = SpeedYellowLight,
    speedWarning = CompassRed,
    artFallbackStart = Color(0xFFDBEAFE),
    artFallbackEnd = Color(0xFFE0F2FE),
    artFallbackAccent = LightAccentCyan,
    drawerScrim = Color(0xF7F1F4F8),
    vizCyan = LightAccentCyan,
    vizBlue = LightAccentBlue,
    vizViolet = Color(0xFF7C3AED),
    vizMagenta = Color(0xFFDB2777),
    vizRed = VizRgbRedLight,
    vizGreen = VizRgbGreenLight,
    vizRgbBlue = VizRgbBlueLight,
    isDark = false,
)
