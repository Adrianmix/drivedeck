package com.example

import com.example.data.ActiveTrip
import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
import com.example.data.NightClockConfig
import com.example.data.NightClockStyle
import com.example.data.NightClockTint
import com.example.data.SpeedUnit
import com.example.navigation.ActiveOsmRoute
import com.example.navigation.GeoPoint
import com.example.navigation.ManeuverType
import com.example.navigation.NavigationNotificationState
import com.example.navigation.OsmMapUiState
import com.example.navigation.RouteStep
import com.example.ui.components.applyNightClockTint
import com.example.ui.components.computeNightClockPixelShiftDp
import com.example.ui.components.formatCompassHeading
import com.example.ui.components.formatNightClockTripDistance
import com.example.ui.components.nightClockPaletteFor
import com.example.ui.components.resolveNightClockTurnByTurn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
class NightClockTest {

    @Test
    fun clockOnlyAndAllVisiblePresetsToggleAllElements() {
        val base = NightClockConfig(hudMirror = true, idleAutoOpenMinutes = 5, tintMode = NightClockTint.AMBER)
        val minimal = NightClockConfig.clockOnly(base)
        assertFalse(minimal.showDate)
        assertFalse(minimal.showSeconds)
        assertFalse(minimal.showSpeed)
        assertFalse(minimal.showSpeedLimitAlert)
        assertFalse(minimal.showWeather)
        assertFalse(minimal.showLocation)
        assertFalse(minimal.showCompassHeading)
        assertFalse(minimal.showTripInfo)
        assertFalse(minimal.showStatusDots)
        assertFalse(minimal.showMediaPanel)
        assertFalse(minimal.showTurnByTurnPanel)
        // Preserves display/automation fields
        assertTrue(minimal.hudMirror)
        assertEquals(5, minimal.idleAutoOpenMinutes)
        assertEquals(NightClockTint.AMBER, minimal.tintMode)

        val full = NightClockConfig.allVisible(minimal)
        assertTrue(full.showDate)
        assertTrue(full.showSeconds)
        assertTrue(full.showSpeed)
        assertTrue(full.showSpeedLimitAlert)
        assertTrue(full.showWeather)
        assertTrue(full.showLocation)
        assertTrue(full.showCompassHeading)
        assertTrue(full.showTripInfo)
        assertTrue(full.showStatusDots)
        assertTrue(full.showMediaPanel)
        assertTrue(full.showTurnByTurnPanel)
    }

    @Test
    fun configClampsBrightnessAndIdleMinutesAndRoundTripsJson() {
        assertEquals(NightClockConfig.MIN_BRIGHTNESS, NightClockConfig.clampBrightness(-0.5f), 0.0001f)
        assertEquals(NightClockConfig.MAX_BRIGHTNESS, NightClockConfig.clampBrightness(2.0f), 0.0001f)
        assertEquals(0, NightClockConfig.normalizeIdleMinutes(-1))
        assertEquals(2, NightClockConfig.normalizeIdleMinutes(2))
        assertEquals(5, NightClockConfig.normalizeIdleMinutes(4))
        assertEquals(10, NightClockConfig.normalizeIdleMinutes(15))

        val original = NightClockConfig(
            showDate = false,
            showSeconds = true,
            showSpeed = false,
            showCompassHeading = true,
            showTripInfo = true,
            showStatusDots = true,
            showMediaPanel = false,
            showTurnByTurnPanel = true,
            hudMirror = true,
            pixelShiftEnabled = false,
            doubleTapToExit = true,
            useCustomBrightness = true,
            brightnessLevel = 0.42f,
            tintMode = NightClockTint.NIGHT_RED,
            idleAutoOpenMinutes = 5,
            autoOpenAtSunset = true,
        )
        val encoded = LauncherPreferences.encodeNightClockConfig(original)
        val decoded = LauncherPreferences.decodeNightClockConfig(encoded)
        assertEquals(original, decoded)

        val settings = LauncherSettings(nightClockConfig = original)
        val settingsJson = LauncherPreferences.encodeSettingsJson(settings)
        val decodedSettings = LauncherPreferences.decodeSettingsJson(settingsJson)
        assertNotNull(decodedSettings)
        assertEquals(original, decodedSettings?.nightClockConfig)
    }

    @Test
    fun applyNightClockTintOverridesPaletteCleanly() {
        val base = nightClockPaletteFor(NightClockStyle.DIGITAL_CLEAN, NightClockTint.DEFAULT)
        assertEquals(base, applyNightClockTint(base, NightClockTint.DEFAULT))

        val red = applyNightClockTint(base, NightClockTint.NIGHT_RED)
        assertTrue(red.primaryText.red > red.primaryText.blue)
        assertTrue(red.accent.red > red.accent.green)

        val amber = applyNightClockTint(base, NightClockTint.AMBER)
        assertTrue(amber.primaryText.red > amber.primaryText.green)
        assertTrue(amber.primaryText.green > amber.primaryText.blue)
    }

    @Test
    fun pixelShiftStaysWithinSafeBounds() {
        for (step in 0..120) {
            val (dx, dy) = computeNightClockPixelShiftDp(step)
            assertTrue("dx out of bounds: $dx", abs(dx) <= 9.01f)
            assertTrue("dy out of bounds: $dy", abs(dy) <= 6.01f)
        }
    }

    @Test
    fun compassHeadingAndTripFormatting() {
        assertEquals("N 0°", formatCompassHeading(0f))
        assertEquals("NE 45°", formatCompassHeading(45f))
        assertEquals("E 90°", formatCompassHeading(90f))
        assertEquals("W 270°", formatCompassHeading(270f))
        assertEquals("N 0°", formatCompassHeading(360f))
        assertEquals("W 270°", formatCompassHeading(-90f))

        val (tripLabelKm, distKm) = formatNightClockTripDistance(ActiveTrip.TRIP_A, 12_340.0, SpeedUnit.KMH)
        assertEquals("Trip A", tripLabelKm)
        assertEquals("12.3 km", distKm)

        val (tripLabelMi, distMi) = formatNightClockTripDistance(ActiveTrip.TRIP_B, 16_093.44, SpeedUnit.MPH)
        assertEquals("Trip B", tripLabelMi)
        assertEquals("10.0 mi", distMi)
    }

    @Test
    fun resolveTurnByTurnPrioritizesBuiltInRouteOverExternalNotification() {
        val empty = resolveNightClockTurnByTurn(OsmMapUiState(), NavigationNotificationState())
        assertNull(empty)

        val externalOnly = NavigationNotificationState(
            isActive = true,
            appName = "Maps",
            title = "500 m",
            text = "Turn left onto Main St",
            subText = "12 min · 4.2 km",
        )
        val fromExt = resolveNightClockTurnByTurn(OsmMapUiState(), externalOnly)
        assertNotNull(fromExt)
        assertFalse(fromExt!!.isBuiltIn)
        assertEquals("500 m", fromExt.primaryText)
        assertEquals("Turn left onto Main St", fromExt.secondaryText)

        val builtInRoute = ActiveOsmRoute(
            destinationName = "Airport",
            destination = GeoPoint(35.0, 51.0),
            totalDistanceMeters = 8000.0,
            totalDurationSeconds = 600.0,
            polyline = listOf(GeoPoint(35.0, 51.0)),
            steps = listOf(
                RouteStep(
                    instruction = "Turn right onto Highway 1",
                    roadName = "Highway 1",
                    distanceMeters = 250.0,
                    durationSeconds = 30.0,
                    maneuver = ManeuverType.TURN_RIGHT,
                    location = GeoPoint(35.0, 51.0),
                ),
            ),
        )
        val osmActive = OsmMapUiState(
            activeRoute = builtInRoute,
            nextStepIndex = 0,
            distanceToNextTurnMeters = 250.0,
            remainingDistanceMeters = 8000.0,
            remainingDurationSeconds = 600.0,
        )
        val fromBuiltIn = resolveNightClockTurnByTurn(osmActive, externalOnly)
        assertNotNull(fromBuiltIn)
        assertTrue(fromBuiltIn!!.isBuiltIn)
        assertEquals("Turn right onto Highway 1", fromBuiltIn.secondaryText)
        assertEquals(ManeuverType.TURN_RIGHT, fromBuiltIn.maneuver)
    }
}
