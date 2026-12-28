package com.example

import com.example.data.DashboardTheme
import com.example.data.DriveJournalUtils
import com.example.data.JournalEntry
import com.example.data.JournalTag
import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
import com.example.data.PerformanceMode
import com.example.data.SpeedUnit
import com.example.data.ThemeMode
import com.example.media.MediaDiagnosticsState
import com.example.navigation.EndpointCooldownTracker
import com.example.navigation.GeoPoint
import com.example.navigation.OsmMapMath
import com.example.navigation.SavedPlace
import com.example.navigation.SavedPlacesRepository
import com.example.navigation.SavedPlacesState
import com.example.system.SystemDiagnosticsState
import com.example.system.formatDiagnosticsAge
import com.example.system.formatFullDiagnosticsReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DriveDeckAuditFeaturesTest {

    @Test
    fun endpointCooldownTrackerTracksExpiryAndFallback() {
        var nowMs = 10_000L
        val tracker = EndpointCooldownTracker(
            defaultCooldownMs = 60_000L,
            nowProvider = { nowMs },
        )

        val endpoints = listOf("m1", "m2", "m3")
        assertEquals(endpoints, tracker.prioritize(endpoints) { it })

        tracker.recordFailure("m1")
        assertTrue(tracker.isCoolingDown("m1"))
        assertEquals(listOf("m2", "m3"), tracker.prioritize(endpoints) { it })

        // When all endpoints are cooling down, fallback returns full list to avoid deadlock
        tracker.recordFailure("m2")
        tracker.recordFailure("m3")
        assertEquals(endpoints, tracker.prioritize(endpoints) { it })

        // Success clears only that endpoint
        tracker.recordSuccess("m2")
        assertFalse(tracker.isCoolingDown("m2"))
        assertEquals(listOf("m2"), tracker.prioritize(endpoints) { it })

        // Cooldown expires after elapsed time
        nowMs += 60_001L
        assertFalse(tracker.isCoolingDown("m1"))
        assertFalse(tracker.isCoolingDown("m3"))
        assertEquals(endpoints, tracker.prioritize(endpoints) { it })
    }

    @Test
    fun savedPlacesJsonRoundTripsAndEnforcesCap() {
        val recents = (1..8).map { i ->
            SavedPlace(
                label = "Place $i",
                point = GeoPoint(35.68 + i * 0.01, 51.38 + i * 0.01),
                updatedAtMs = 1_000L * i,
            )
        }
        val original = SavedPlacesState(
            home = SavedPlace("Home Sweet Home", GeoPoint(35.70, 51.40), 500L),
            work = SavedPlace("Office", GeoPoint(35.75, 51.42), 600L),
            recents = recents,
        )

        val encoded = SavedPlacesRepository.encodeJson(original)
        val decoded = SavedPlacesRepository.decodeJson(encoded)

        assertEquals("Home Sweet Home", decoded.home?.label)
        assertEquals(35.70, decoded.home!!.point.lat, 0.0001)
        assertEquals("Office", decoded.work?.label)
        assertEquals(6, decoded.recents.size)
        assertEquals("Place 1", decoded.recents.first().label)
        assertEquals("Place 6", decoded.recents.last().label)

        // Blank and invalid JSON safely return empty state
        assertEquals(SavedPlacesState(), SavedPlacesRepository.decodeJson("   "))
        assertEquals(SavedPlacesState(), SavedPlacesRepository.decodeJson("{not-json"))
    }

    @Test
    fun driveJournalUtilsComputesSummaryStatsAndEscapesCsv() {
        val nowMs = 100L * 24L * 60L * 60L * 1_000L
        val tenDaysAgo = nowMs - 10L * 24L * 60L * 60L * 1_000L
        val fortyDaysAgo = nowMs - 40L * 24L * 60L * 60L * 1_000L

        val entries = listOf(
            JournalEntry(
                id = "1",
                timestampMs = tenDaysAgo,
                tag = JournalTag.DRIVE,
                title = "Morning, \"Fast\" Commute",
                locationLabel = "Valiasr St\nTehran",
                distanceMeters = 12_500.0,
                durationMs = 1_200_000L,
                maxSpeedKmh = 95,
                avgSpeedKmh = 38,
                odometerMeters = 100_500.0,
                note = "Smooth traffic",
            ),
            JournalEntry(
                id = "2",
                timestampMs = fortyDaysAgo,
                tag = JournalTag.DRIVE,
                title = "Old Road Trip",
                locationLabel = "Karaj",
                distanceMeters = 50_000.0,
                durationMs = 3_600_000L,
                maxSpeedKmh = 120,
                avgSpeedKmh = 50,
                odometerMeters = 88_000.0,
                note = "",
            ),
            JournalEntry(
                id = "3",
                timestampMs = tenDaysAgo,
                tag = JournalTag.FUEL,
                title = "Refuel",
                locationLabel = "Station A",
                note = "40L",
            ),
            JournalEntry(
                id = "4",
                timestampMs = fortyDaysAgo,
                tag = JournalTag.FUEL,
                title = "Old Refuel",
                locationLabel = "Station B",
                note = "35L",
            ),
            JournalEntry(
                id = "5",
                timestampMs = tenDaysAgo,
                tag = JournalTag.SERVICE,
                title = "Oil Change",
                locationLabel = "Garage",
                note = "5W-30",
            ),
        )

        val stats = DriveJournalUtils.computeSummaryStats(entries, nowMs = nowMs)
        assertEquals(5, stats.totalEntries)
        assertEquals(2, stats.totalDrives)
        assertEquals(2, stats.totalFuelStops)
        assertEquals(1, stats.totalServiceLogs)
        assertEquals(62_500.0, stats.totalDistanceMeters, 0.1)
        assertEquals(120, stats.maxSpeedKmh)
        assertEquals(12_500.0, stats.last30DaysDistanceMeters, 0.1)
        assertEquals(1, stats.last30DaysFuelStops)

        assertEquals("plain", DriveJournalUtils.escapeCsv("plain"))
        assertEquals("\"a, b\"", DriveJournalUtils.escapeCsv("a, b"))
        assertEquals("\"say \"\"hi\"\"\"", DriveJournalUtils.escapeCsv("say \"hi\""))
        assertEquals("line1 line2", DriveJournalUtils.escapeCsv("line1\nline2"))

        val csv = DriveJournalUtils.exportToCsv(entries)
        val lines = csv.trim().lines()
        assertEquals(6, lines.size) // header + 5 entries
        assertTrue(lines[0].startsWith("Date,Tag,Title,Location,Distance_km"))
        assertTrue(lines[1].contains("\"Morning, \"\"Fast\"\" Commute\""))
        assertTrue(lines[1].contains("Valiasr St Tehran"))
    }

    @Test
    fun osmMapMathComputesDistanceEtaAutoZoomAndBoundedTiles() {
        val polyline = listOf(
            GeoPoint(35.6892, 51.3890),
            GeoPoint(35.6892, 51.3990),
        )
        // Point directly on segment -> ~0 m
        assertTrue(OsmMapMath.distanceToPolylineMeters(GeoPoint(35.6892, 51.3940), polyline) < 1.0)
        // Point ~111 m north of segment
        val northOffset = OsmMapMath.distanceToPolylineMeters(GeoPoint(35.6902, 51.3940), polyline)
        assertTrue(northOffset in 100.0..125.0)
        assertTrue(OsmMapMath.distanceToPolylineMeters(GeoPoint(0.0, 0.0), emptyList()).isInfinite())

        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            // 2026-06-01 12:00:00 UTC + 35 minutes -> 12:35
            val baseUtcMs = 1_780_315_200_000L
            assertEquals(
                "12:35",
                OsmMapMath.formatArrivalClock(remainingSeconds = 2_100.0, nowMs = baseUtcMs, use24HourClock = true),
            )
            assertEquals(
                "12:35 PM",
                OsmMapMath.formatArrivalClock(remainingSeconds = 2_100.0, nowMs = baseUtcMs, use24HourClock = false),
            )
        } finally {
            TimeZone.setDefault(originalTz)
        }

        // Hysteresis checks for Driving Mode auto-zoom
        assertEquals(17, OsmMapMath.recommendedDrivingZoom(speedKmh = 25, currentZoom = 17))
        assertEquals(16, OsmMapMath.recommendedDrivingZoom(speedKmh = 55, currentZoom = 17))
        assertEquals(16, OsmMapMath.recommendedDrivingZoom(speedKmh = 46, currentZoom = 16))
        assertEquals(17, OsmMapMath.recommendedDrivingZoom(speedKmh = 35, currentZoom = 16))
        assertEquals(15, OsmMapMath.recommendedDrivingZoom(speedKmh = 95, currentZoom = 16))
        assertEquals(15, OsmMapMath.recommendedDrivingZoom(speedKmh = 84, currentZoom = 15))
        assertEquals(16, OsmMapMath.recommendedDrivingZoom(speedKmh = 75, currentZoom = 15))

        // Tile list respects maxTiles cap and valid Mercator bounds
        val tiles = OsmMapMath.estimateAreaTileCoords(
            center = GeoPoint(35.6892, 51.3890),
            radiusKm = 15,
            zooms = 12..14,
            maxTiles = 96,
        )
        assertTrue(tiles.isNotEmpty())
        assertTrue(tiles.size <= 96)
        tiles.forEach { (z, x, y) ->
            val maxIdx = 1 shl z
            assertTrue(z in 12..14)
            assertTrue(x in 0 until maxIdx)
            assertTrue(y in 0 until maxIdx)
        }
    }

    @Test
    fun launcherSettingsBackupJsonRoundTripsNewV322Fields() {
        val custom = LauncherSettings(
            themeMode = ThemeMode.LIGHT,
            dashboardTheme = DashboardTheme.EMERALD_EV,
            speedUnit = SpeedUnit.MPH,
            speedLimitValue = 70,
            performanceMode = PerformanceMode.ON,
            showMapModule = true,
            keepScreenOn = true,
            speedLimitAlertSound = true,
            use24HourClock = true,
            autoWakePlayer = false,
            launchOnBoot = false,
            showMediaEqButton = false,
        )

        val json = LauncherPreferences.encodeSettingsJson(custom)
        val decoded = LauncherPreferences.decodeSettingsJson(json)
        assertNotNull(decoded)
        decoded!!

        assertEquals(ThemeMode.LIGHT, decoded.themeMode)
        assertEquals(DashboardTheme.EMERALD_EV, decoded.dashboardTheme)
        assertEquals(SpeedUnit.MPH, decoded.speedUnit)
        assertEquals(70, decoded.speedLimitValue)
        assertEquals(PerformanceMode.ON, decoded.performanceMode)
        assertTrue(decoded.showMapModule)
        assertTrue(decoded.keepScreenOn)
        assertTrue(decoded.speedLimitAlertSound)
        assertTrue(decoded.use24HourClock)
        assertFalse(decoded.autoWakePlayer)
        assertFalse(decoded.launchOnBoot)
        assertFalse(decoded.showMediaEqButton)

        assertNull(LauncherPreferences.decodeSettingsJson(""))
        assertNull(LauncherPreferences.decodeSettingsJson("{\"unrelated\": true}"))
        assertNull(LauncherPreferences.decodeSettingsJson("{broken"))
    }

    @Test
    fun systemDiagnosticsFormatsAgeAndFullReport() {
        val nowMs = 1_780_315_200_000L
        assertEquals("Never", formatDiagnosticsAge(0L, nowMs))
        assertEquals("45s ago", formatDiagnosticsAge(nowMs - 45_000L, nowMs))
        assertEquals("12m ago", formatDiagnosticsAge(nowMs - 12L * 60_000L, nowMs))
        assertEquals("3h ago", formatDiagnosticsAge(nowMs - 3L * 3_600_000L, nowMs))

        val report = formatFullDiagnosticsReport(
            system = SystemDiagnosticsState(
                manufacturer = "BYD",
                model = "DiLink",
                androidRelease = "12",
                sdkInt = 31,
                totalRamMb = 4096L,
                availableRamMb = 1800L,
                performanceModeSetting = "AUTO",
                isPerformanceModeActive = false,
                hasNotificationAccess = true,
                hasLocationPermission = true,
                isDefaultHomeApp = true,
                mapModuleEnabled = true,
                mapTileCacheCount = 42,
                mapTileCacheBytes = 512_000L,
                weatherLastUpdatedMs = nowMs - 120_000L,
            ),
            media = MediaDiagnosticsState(activeAppName = "Spotify"),
            visualizerStatus = "Permission needed",
            appVersion = "3.22",
            buildNumber = 34,
            nowMs = nowMs,
        )

        assertTrue(report.contains("DriveDeck Full Diagnostics v3.22 (Build 34)"))
        assertTrue(report.contains("BYD DiLink"))
        assertTrue(report.contains("Weather age: 2m ago"))
        assertTrue(report.contains("Map tile cache: 42 tiles"))
        assertTrue(report.contains("Built-in Map Module: Enabled"))
    }

    @Test
    fun tilePyramidFallbackComputesExactAncestorCropsAndChildCoords() {
        // One level up: odd (x, y) maps to bottom-right quadrant (0.5, 0.5, 0.5)
        val parent1 = OsmMapMath.computeAncestorTileCrop(targetZoom = 16, targetX = 21, targetY = 15, levelsUp = 1)
        assertNotNull(parent1)
        assertEquals(15, parent1!!.zoom)
        assertEquals(10, parent1.x)
        assertEquals(7, parent1.y)
        assertEquals(0.5f, parent1.srcLeftFraction, 0.0001f)
        assertEquals(0.5f, parent1.srcTopFraction, 0.0001f)
        assertEquals(0.5f, parent1.srcSizeFraction, 0.0001f)

        // Two levels up: remainder (2, 1) out of 4 maps to (0.5, 0.25, 0.25)
        val parent2 = OsmMapMath.computeAncestorTileCrop(targetZoom = 16, targetX = 42, targetY = 29, levelsUp = 2)
        assertNotNull(parent2)
        assertEquals(14, parent2!!.zoom)
        assertEquals(10, parent2.x)
        assertEquals(7, parent2.y)
        assertEquals(0.5f, parent2.srcLeftFraction, 0.0001f)
        assertEquals(0.25f, parent2.srcTopFraction, 0.0001f)
        assertEquals(0.25f, parent2.srcSizeFraction, 0.0001f)

        // Out-of-range zoom returns null safely
        assertNull(OsmMapMath.computeAncestorTileCrop(targetZoom = OsmMapMath.MIN_ZOOM, targetX = 0, targetY = 0, levelsUp = 1))
        assertNull(OsmMapMath.computeAncestorTileCrop(targetZoom = 15, targetX = 10, targetY = 10, levelsUp = 0))

        // Child coords at depth 1 produce 2x2 grid covering parent slot
        val children = OsmMapMath.computeChildTileCoords(targetZoom = 15, targetX = 10, targetY = 7, levelsDown = 1)
        assertEquals(4, children.size)
        assertEquals(16, children[0].zoom)
        assertEquals(20, children[0].x)
        assertEquals(14, children[0].y)
        assertEquals(21, children[3].x)
        assertEquals(15, children[3].y)
        assertEquals(2, children[0].gridSpan)

        // Child coords at depth 2 produce 4x4 grid
        val grandChildren = OsmMapMath.computeChildTileCoords(targetZoom = 15, targetX = 10, targetY = 7, levelsDown = 2)
        assertEquals(16, grandChildren.size)
        assertEquals(17, grandChildren[0].zoom)
        assertEquals(4, grandChildren[0].gridSpan)

        // Out-of-range child zoom returns empty list
        assertTrue(OsmMapMath.computeChildTileCoords(targetZoom = OsmMapMath.MAX_ZOOM, targetX = 0, targetY = 0, levelsDown = 1).isEmpty())
    }

    @Test
    fun interpolateGeoPointHandlesMidpointClampingAndAntimeridian() {
        val from = GeoPoint(lat = 35.68, lon = 51.38)
        val to = GeoPoint(lat = 35.72, lon = 51.42)
        val mid = OsmMapMath.interpolateGeoPoint(from, to, 0.5f)
        assertEquals(35.70, mid.lat, 0.00001)
        assertEquals(51.40, mid.lon, 0.00001)

        // Clamps out-of-range fraction
        assertEquals(from.lat, OsmMapMath.interpolateGeoPoint(from, to, -0.5f).lat, 0.00001)
        assertEquals(to.lon, OsmMapMath.interpolateGeoPoint(from, to, 1.5f).lon, 0.00001)

        // Crosses ±180° along the shortest arc
        val east = GeoPoint(lat = 0.0, lon = 179.0)
        val west = GeoPoint(lat = 0.0, lon = -179.0)
        val wrapMid = OsmMapMath.interpolateGeoPoint(east, west, 0.5f)
        assertEquals(180.0, kotlin.math.abs(wrapMid.lon), 0.00001)
    }
}
