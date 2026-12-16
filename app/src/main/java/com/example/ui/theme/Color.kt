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
val StatusGreen = Color(0xFF22C55E)
val StatusAmber = Color(0xFFF59E0B)
val PureWhite = Color(0xFFFFFFFF)
val PureObsidian = Color(0xFF0D1117)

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
    val mapOverlaySurface: Color,
    val mapOverlayBorder: Color,
    val compassBackground: Color,
    val compassNorth: Color,
    val compassSouth: Color,
    val navPuckBg: Color,
    val navPuckArrow: Color,
    val routeLineCore: Color,
    val routeLineCasing: Color,
    val routeDestinationPin: Color,
    val statusSuccess: Color,
    val statusWarning: Color,
    val mapFallbackBg: Color,
    val mapFallbackWater: Color,
    val mapFallbackRoadMajor: Color,
    val mapFallbackRoadMinor: Color,
    val mapFallbackRoadAccent: Color,
    val artFallbackStart: Color,
    val artFallbackEnd: Color,
    val artFallbackAccent: Color,
    val drawerScrim: Color,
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
    mapOverlaySurface = Color(0xEB1A212B),
    mapOverlayBorder = Color(0x1FFFFFFF),
    compassBackground = Color(0xEB11161D),
    compassNorth = CompassRed,
    compassSouth = Color(0xFFCBD5E1),
    navPuckBg = PureWhite,
    navPuckArrow = LightAccentBlue,
    routeLineCore = DarkAccentBlue,
    routeLineCasing = Color(0xFF1E3A8A),
    routeDestinationPin = CompassRed,
    statusSuccess = StatusGreen,
    statusWarning = StatusAmber,
    mapFallbackBg = Color(0xFF111822),
    mapFallbackWater = Color(0xFF0C2236),
    mapFallbackRoadMajor = Color(0xFF243041),
    mapFallbackRoadMinor = Color(0xFF1A2431),
    mapFallbackRoadAccent = Color(0xFF2F4460),
    artFallbackStart = Color(0xFF1F2A3A),
    artFallbackEnd = Color(0xFF111822),
    artFallbackAccent = DarkAccentCyan,
    drawerScrim = Color(0xF50B0F15),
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
    mapOverlaySurface = Color(0xF2FFFFFF),
    mapOverlayBorder = Color(0x1C0F172A),
    compassBackground = Color(0xF2FFFFFF),
    compassNorth = CompassRed,
    compassSouth = Color(0xFF64748B),
    navPuckBg = PureWhite,
    navPuckArrow = LightAccentBlue,
    routeLineCore = LightAccentBlue,
    routeLineCasing = Color(0xFF1E40AF),
    routeDestinationPin = CompassRed,
    statusSuccess = StatusGreen,
    statusWarning = StatusAmber,
    mapFallbackBg = Color(0xFFE7EDF3),
    mapFallbackWater = Color(0xFFC7DEF1),
    mapFallbackRoadMajor = PureWhite,
    mapFallbackRoadMinor = Color(0xFFF3F6FA),
    mapFallbackRoadAccent = Color(0xFFD1DCE8),
    artFallbackStart = Color(0xFFDBEAFE),
    artFallbackEnd = Color(0xFFE0F2FE),
    artFallbackAccent = LightAccentCyan,
    drawerScrim = Color(0xF7F1F4F8),
)
