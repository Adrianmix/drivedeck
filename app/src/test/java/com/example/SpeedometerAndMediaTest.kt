package com.example

import com.example.apps.InstalledApp
import com.example.apps.InstalledAppsRepository
import com.example.data.DashboardTheme
import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
import com.example.data.NightClockStyle
import com.example.data.RailAlignment
import com.example.data.RailButtonId
import com.example.data.RailPosition
import com.example.data.ThemeMode
import com.example.data.VisualizerColorMode
import com.example.data.VisualizerStyle
import com.example.media.AudioSpectrumState
import com.example.media.AudioVisualizerMonitor
import com.example.media.LegacyMediaActionKind
import com.example.media.LegacyMediaFallback
import com.example.media.MediaDiagnosticsState
import com.example.media.MediaPlaybackState
import com.example.media.MediaQueueSource
import com.example.media.MediaSessionHelper
import com.example.media.PowerampApiHelper
import com.example.media.computePreferredQueueSource
import com.example.media.formatMediaDiagnosticsReport
import com.example.system.ShamsiDate
import com.example.system.SpeedLimitAlert
import com.example.system.SpeedometerTracker
import com.example.system.SystemStatusMonitor
import com.example.system.WeatherCondition
import com.example.system.WeatherState
import android.app.Notification
import com.example.navigation.NavigationNotificationCandidate
import com.example.navigation.NavigationNotificationRepository
import com.example.navigation.OsmMapMath
import com.example.system.SystemDiagnosticsState
import com.example.system.WeatherTracker
import com.example.system.formatFullDiagnosticsReport
import com.example.ui.components.computeVisualizerHaloFactor
import com.example.ui.components.computeVisualizerHarmonics
import com.example.ui.components.fillBandsInto
import com.example.ui.components.formatNightClockTrackLine
import com.example.ui.theme.containsPersianOrArabic
import java.time.LocalDate
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedometerAndMediaTest {

    @Test
    fun speedBelowDeadzoneReturnsZero() {
        assertEquals(0, SpeedometerTracker.computeKmh(-3f))
        assertEquals(0, SpeedometerTracker.computeKmh(0f))
        assertEquals(0, SpeedometerTracker.computeKmh(0.41f)) // 1.476 km/h
        assertEquals(0, SpeedometerTracker.computeMph(0.41f))
    }

    @Test
    fun speedAboveDeadzoneConvertsAccurately() {
        assertEquals(2, SpeedometerTracker.computeKmh(0.5f)) // 1.8 km/h -> 2
        assertEquals(72, SpeedometerTracker.computeKmh(20f)) // 20 m/s = 72 km/h
        assertEquals(45, SpeedometerTracker.computeMph(20f)) // 44.74 mph -> 45
        assertEquals(108, SpeedometerTracker.computeKmh(30f))
    }

    @Test
    fun mediaDurationFormatsCorrectly() {
        assertEquals("0:00", MediaSessionHelper.formatDuration(-500L))
        assertEquals("0:00", MediaSessionHelper.formatDuration(0L))
        assertEquals("1:45", MediaSessionHelper.formatDuration(105_000L))
        assertEquals("3:42", MediaSessionHelper.formatDuration(222_000L))
        assertEquals("1:02:05", MediaSessionHelper.formatDuration(3_725_000L))
    }

    @Test
    fun mediaRemainingFormatsCorrectly() {
        assertEquals("0:00", MediaSessionHelper.formatRemaining(10_000L, 0L))
        assertEquals("-2:00", MediaSessionHelper.formatRemaining(60_000L, 180_000L))
        assertEquals("-0:00", MediaSessionHelper.formatRemaining(200_000L, 180_000L))
        assertEquals("-1:00:00", MediaSessionHelper.formatRemaining(125_000L, 3_725_000L))
    }

    @Test
    fun detectsLikelyMediaAppsAccurately() {
        assertTrue(
            InstalledAppsRepository.isLikelyMediaApp(
                packageName = "com.example.custom",
                label = "Drive Tunes",
                systemMediaPackages = setOf("com.example.custom"),
            ),
        )
        assertTrue(
            InstalledAppsRepository.isLikelyMediaApp(
                packageName = "com.spotify.music",
                label = "Spotify",
                systemMediaPackages = emptySet(),
            ),
        )
        assertTrue(
            InstalledAppsRepository.isLikelyMediaApp(
                packageName = "com.vendor.app",
                label = "FM Radio",
                systemMediaPackages = emptySet(),
            ),
        )
        assertFalse(
            InstalledAppsRepository.isLikelyMediaApp(
                packageName = "com.android.calculator2",
                label = "Calculator",
                systemMediaPackages = emptySet(),
            ),
        )
    }

    @Test
    fun quickAppsPackageListRoundTrips() {
        val encoded = LauncherPreferences.encodePackageList(
            listOf("com.spotify.music", " ", "com.spotify.music", "org.videolan.vlc"),
        )
        assertEquals("com.spotify.music,org.videolan.vlc", encoded)
        assertEquals(
            listOf("com.spotify.music", "org.videolan.vlc"),
            LauncherPreferences.decodePackageList(encoded),
        )
        assertEquals(emptyList<String>(), LauncherPreferences.decodePackageList("   "))
    }

    @Test
    fun detectsLikelyNavigationAppsAccurately() {
        assertTrue(
            InstalledAppsRepository.isLikelyNavigationApp(
                packageName = "org.rajman.neshan.traffic.tehran.navigator",
                label = "Neshan",
                systemNavigationPackages = emptySet(),
            ),
        )
        assertTrue(
            InstalledAppsRepository.isLikelyNavigationApp(
                packageName = "com.custom.drive",
                label = "Drive",
                systemNavigationPackages = setOf("com.custom.drive"),
            ),
        )
        assertTrue(
            InstalledAppsRepository.isLikelyNavigationApp(
                packageName = "com.waze",
                label = "Waze",
                systemNavigationPackages = emptySet(),
            ),
        )
        assertFalse(
            InstalledAppsRepository.isLikelyNavigationApp(
                packageName = "com.android.calculator2",
                label = "Calculator",
                systemNavigationPackages = emptySet(),
            ),
        )
    }

    @Test
    fun mapsWmoWeatherCodesAndConvertsUnits() {
        assertEquals(WeatherCondition.CLEAR, WeatherTracker.mapWmoCode(0))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherTracker.mapWmoCode(2))
        assertEquals(WeatherCondition.CLOUDY, WeatherTracker.mapWmoCode(3))
        assertEquals(WeatherCondition.FOG, WeatherTracker.mapWmoCode(45))
        assertEquals(WeatherCondition.DRIZZLE, WeatherTracker.mapWmoCode(53))
        assertEquals(WeatherCondition.RAIN, WeatherTracker.mapWmoCode(61))
        assertEquals(WeatherCondition.SNOW, WeatherTracker.mapWmoCode(73))
        assertEquals(WeatherCondition.THUNDERSTORM, WeatherTracker.mapWmoCode(95))
        assertEquals(WeatherCondition.UNKNOWN, WeatherTracker.mapWmoCode(999))
        assertEquals(32.0, WeatherTracker.celsiusToFahrenheit(0.0), 0.01)
        assertEquals(68.0, WeatherTracker.celsiusToFahrenheit(20.0), 0.01)
    }

    @Test
    fun weatherRefreshThrottlingWorks() {
        val fresh = WeatherState(
            temperatureCelsius = 21.5,
            condition = WeatherCondition.PARTLY_CLOUDY,
            lastUpdatedMs = 1_000_000L,
            lastLatitude = 35.6892,
            lastLongitude = 51.3890,
        )
        // Same location, within 15 min -> no refresh
        assertFalse(WeatherTracker.shouldRefresh(fresh, 35.6895, 51.3893, 1_060_000L))
        // After 15 min -> refresh
        assertTrue(WeatherTracker.shouldRefresh(fresh, 35.6892, 51.3890, 1_000_000L + WeatherTracker.REFRESH_INTERVAL_MS))
        // Moved more than 2 km -> refresh
        assertTrue(WeatherTracker.shouldRefresh(fresh, 35.7200, 51.3890, 1_060_000L))
        // Empty state -> always refresh
        assertTrue(WeatherTracker.shouldRefresh(WeatherState(), 35.6892, 51.3890, 1_000L))
    }

    @Test
    fun railButtonOrderNormalizesAndRoundTrips() {
        val partial = "VOLUME,APPS,UNKNOWN,APPS"
        val decoded = LauncherPreferences.decodeRailOrder(partial)
        assertEquals(RailButtonId.DEFAULT_ORDER.size, decoded.size)
        assertEquals(RailButtonId.VOLUME, decoded[0])
        assertEquals(RailButtonId.APPS, decoded[1])
        assertTrue(decoded.containsAll(RailButtonId.DEFAULT_ORDER))

        val reencoded = LauncherPreferences.encodeRailOrder(decoded)
        assertEquals(decoded, LauncherPreferences.decodeRailOrder(reencoded))
        assertEquals(RailButtonId.DEFAULT_ORDER, LauncherPreferences.decodeRailOrder("   "))
    }

    @Test
    fun selectsBestAvailableCityName() {
        assertEquals(
            "Tehran",
            WeatherTracker.selectBestCityName(" Tehran ", "District 6", "Tehran Province"),
        )
        assertEquals(
            "Shiraz",
            WeatherTracker.selectBestCityName("  ", "Shiraz", "Fars"),
        )
        assertEquals(
            "California",
            WeatherTracker.selectBestCityName(null, "", "California"),
        )
        assertEquals(
            "",
            WeatherTracker.selectBestCityName(null, " ", ""),
        )
    }

    @Test
    fun formatsCompassDistanceDurationAndSpeedLimit() {
        assertEquals("N", SpeedometerTracker.bearingToCardinal(0f))
        assertEquals("N", SpeedometerTracker.bearingToCardinal(355f))
        assertEquals("NE", SpeedometerTracker.bearingToCardinal(45f))
        assertEquals("E", SpeedometerTracker.bearingToCardinal(90f))
        assertEquals("SW", SpeedometerTracker.bearingToCardinal(225f))
        assertEquals("W", SpeedometerTracker.bearingToCardinal(-90f))

        assertEquals("12.4", SpeedometerTracker.formatDistanceValue(12_400.0, useMiles = false))
        assertEquals("1.0", SpeedometerTracker.formatDistanceValue(1609.344, useMiles = true))
        assertEquals("0:00", SpeedometerTracker.formatTripDuration(45_000L))
        assertEquals("1:25", SpeedometerTracker.formatTripDuration((85 * 60_000L)))

        assertEquals(SpeedLimitAlert.NONE, SpeedometerTracker.evaluateSpeedLimitAlert(80, 0))
        assertEquals(SpeedLimitAlert.NONE, SpeedometerTracker.evaluateSpeedLimitAlert(0, 20))
        assertEquals(SpeedLimitAlert.NONE, SpeedometerTracker.evaluateSpeedLimitAlert(39, 60))
        assertEquals(SpeedLimitAlert.APPROACHING, SpeedometerTracker.evaluateSpeedLimitAlert(40, 60))
        assertEquals(SpeedLimitAlert.APPROACHING, SpeedometerTracker.evaluateSpeedLimitAlert(55, 60))
        assertEquals(SpeedLimitAlert.APPROACHING, SpeedometerTracker.evaluateSpeedLimitAlert(60, 60))
        assertEquals(SpeedLimitAlert.EXCEEDED, SpeedometerTracker.evaluateSpeedLimitAlert(61, 60))

        // Imperial equivalent (~20 km/h = 12 mph)
        assertEquals(SpeedLimitAlert.NONE, SpeedometerTracker.evaluateSpeedLimitAlert(37, 50, useImperial = true))
        assertEquals(SpeedLimitAlert.APPROACHING, SpeedometerTracker.evaluateSpeedLimitAlert(38, 50, useImperial = true))
        assertEquals(SpeedLimitAlert.EXCEEDED, SpeedometerTracker.evaluateSpeedLimitAlert(51, 50, useImperial = true))

        assertEquals(0f, SpeedometerTracker.speedLimitProximityFraction(30, 60), 0.01f)
        assertEquals(0.5f, SpeedometerTracker.speedLimitProximityFraction(50, 60), 0.01f)
        assertEquals(1f, SpeedometerTracker.speedLimitProximityFraction(65, 60), 0.01f)

        assertFalse(SpeedometerTracker.isOverSpeedLimit(80, 0))
        assertFalse(SpeedometerTracker.isOverSpeedLimit(80, 80))
        assertTrue(SpeedometerTracker.isOverSpeedLimit(81, 80))

        assertEquals(
            "Valiasr St",
            WeatherTracker.selectBestStreetName("Valiasr St", "Vanak", "Tehran"),
        )
        assertEquals(
            "Vanak",
            WeatherTracker.selectBestStreetName("", "Vanak", "Tehran"),
        )
    }

    @Test
    fun cleansWifiSsidAndComputesVolumeFraction() {
        assertEquals("HomeNet", SystemStatusMonitor.cleanWifiSsid("\"HomeNet\""))
        assertEquals("Car Hotspot", SystemStatusMonitor.cleanWifiSsid("  Car Hotspot  "))
        assertEquals("", SystemStatusMonitor.cleanWifiSsid("<unknown ssid>"))
        assertEquals("", SystemStatusMonitor.cleanWifiSsid("\"0x\""))
        assertEquals("", SystemStatusMonitor.cleanWifiSsid(null))
        assertEquals("", SystemStatusMonitor.cleanWifiSsid("   "))

        assertEquals(0f, SystemStatusMonitor.computeVolumeFraction(10, 0, 15, isMuted = true), 0.001f)
        assertEquals(0f, SystemStatusMonitor.computeVolumeFraction(0, 0, 15, isMuted = false), 0.001f)
        assertEquals(0.5f, SystemStatusMonitor.computeVolumeFraction(5, 0, 10, isMuted = false), 0.001f)
        assertEquals(1f, SystemStatusMonitor.computeVolumeFraction(15, 0, 15, isMuted = false), 0.001f)
    }

    @Test
    fun extractsNormalizedFftEqualizerBandsAndWaveformEnergy() {
        val silent = ByteArray(128) { 0 }
        val silentBands = AudioVisualizerMonitor.extractFftBands(silent, bandCount = 12)
        assertEquals(12, silentBands.size)
        assertTrue(silentBands.all { it == 0f })

        // Tiny quantization noise below gate stays at 0
        val noise = ByteArray(128) { 0 }
        noise[2] = 1
        assertTrue(AudioVisualizerMonitor.extractFftBands(noise, bandCount = 12).all { it == 0f })

        val sample = ByteArray(128) { 0 }
        // Realistic moderate low-frequency energy into bin 1 (indices 2, 3)
        sample[2] = 16
        sample[3] = 8
        // Moderate high-frequency energy near top bin
        sample[100] = 20
        sample[101] = 10
        val activeBands = AudioVisualizerMonitor.extractFftBands(sample, bandCount = 12)
        assertEquals(12, activeBands.size)
        assertTrue(activeBands.first() > 0.45f)
        assertTrue(activeBands.last() > 0.45f)
        assertTrue(activeBands.all { it in 0f..1f })

        // Unsigned 8-bit PCM waveform centered at 128
        val silentWave = ByteArray(64) { 128.toByte() }
        assertEquals(0f, AudioVisualizerMonitor.computeWaveformEnergy(silentWave), 0.001f)
        val loudWave = ByteArray(64) { idx -> if (idx % 2 == 0) 200.toByte() else 56.toByte() }
        assertTrue(AudioVisualizerMonitor.computeWaveformEnergy(loudWave) > 0.7f)
    }

    @Test
    fun decodesAllSixVisualizerStylesSafely() {
        assertEquals(6, VisualizerStyle.entries.size)
        assertEquals(VisualizerStyle.SILK_WAVES, LauncherPreferences.decodeVisualizerStyle(null))
        assertEquals(VisualizerStyle.SILK_WAVES, LauncherPreferences.decodeVisualizerStyle("UNKNOWN"))
        assertEquals(VisualizerStyle.PRISM_RGB, LauncherPreferences.decodeVisualizerStyle("PRISM_RGB"))
        assertEquals(VisualizerStyle.RADIAL_BARS, LauncherPreferences.decodeVisualizerStyle("RADIAL_BARS"))
        assertEquals(VisualizerStyle.AMBIENT_GLOW, LauncherPreferences.decodeVisualizerStyle("AMBIENT_GLOW"))
        assertEquals(VisualizerStyle.DUAL_PULSE, LauncherPreferences.decodeVisualizerStyle("DUAL_PULSE"))
        assertEquals(VisualizerStyle.SPECTRUM_DOTS, LauncherPreferences.decodeVisualizerStyle("SPECTRUM_DOTS"))
        assertTrue(VisualizerStyle.SILK_WAVES.isCircularArtwork)
        assertTrue(VisualizerStyle.PRISM_RGB.isCircularArtwork)
        assertFalse(VisualizerStyle.AMBIENT_GLOW.isCircularArtwork)
    }

    @Test
    fun decodesAllSixDashboardThemesSafely() {
        assertEquals(6, DashboardTheme.entries.size)
        assertEquals(DashboardTheme.CLASSIC, LauncherPreferences.decodeDashboardTheme(null))
        assertEquals(DashboardTheme.CLASSIC, LauncherPreferences.decodeDashboardTheme("UNKNOWN"))
        assertEquals(DashboardTheme.CLASSIC, LauncherPreferences.decodeDashboardTheme("CLASSIC"))
        assertEquals(DashboardTheme.PERFORMANCE, LauncherPreferences.decodeDashboardTheme("PERFORMANCE"))
        assertEquals(DashboardTheme.EMERALD_EV, LauncherPreferences.decodeDashboardTheme("EMERALD_EV"))
        assertEquals(DashboardTheme.AMBER_RETRO, LauncherPreferences.decodeDashboardTheme("AMBER_RETRO"))
        assertEquals(DashboardTheme.POLESTAR, LauncherPreferences.decodeDashboardTheme("POLESTAR"))
        assertEquals(DashboardTheme.TITANIUM, LauncherPreferences.decodeDashboardTheme("TITANIUM"))
    }

    @Test
    fun detectsPersianAndArabicScriptForFontSelection() {
        assertTrue(containsPersianOrArabic("خیابان ولیعصر"))
        assertTrue(containsPersianOrArabic("200 متر - خیابان انقلاب"))
        assertFalse(containsPersianOrArabic("Valiasr St"))
        assertFalse(containsPersianOrArabic("120 m"))
        assertFalse(containsPersianOrArabic(""))
    }

    @Test
    fun matchesAndPrioritizesNavigationNotifications() {
        assertTrue(
            NavigationNotificationRepository.isNavigationCandidate(
                packageName = "org.rajman.neshan.traffic.tehran.navigator",
                category = null,
                preferredNavPackage = "",
            ),
        )
        assertTrue(
            NavigationNotificationRepository.isNavigationCandidate(
                packageName = "com.custom.routeapp",
                category = Notification.CATEGORY_NAVIGATION,
                preferredNavPackage = "",
            ),
        )
        assertTrue(
            NavigationNotificationRepository.isNavigationCandidate(
                packageName = "com.custom.mygps",
                category = null,
                preferredNavPackage = "com.custom.mygps",
            ),
        )
        assertFalse(
            NavigationNotificationRepository.isNavigationCandidate(
                packageName = "com.whatsapp",
                category = Notification.CATEGORY_MESSAGE,
                preferredNavPackage = "com.google.android.apps.maps",
            ),
        )

        val candidates = listOf(
            NavigationNotificationCandidate(
                key = "waze",
                packageName = "com.waze",
                category = Notification.CATEGORY_NAVIGATION,
                isOngoing = true,
                hasContent = true,
                postedTimeMs = 200L,
            ),
            NavigationNotificationCandidate(
                key = "neshan",
                packageName = "org.rajman.neshan.traffic.tehran.navigator",
                category = null,
                isOngoing = true,
                hasContent = true,
                postedTimeMs = 100L,
            ),
        )
        assertEquals(
            "neshan",
            NavigationNotificationRepository.selectBestCandidateKey(
                candidates = candidates,
                preferredNavPackage = "org.rajman.neshan.traffic.tehran.navigator",
            ),
        )
        assertEquals(
            "waze",
            NavigationNotificationRepository.selectBestCandidateKey(
                candidates = candidates,
                preferredNavPackage = "",
            ),
        )
    }

    @Test
    fun mapsFallbackWeatherCodesAndComputesSolarTimes() {
        assertEquals(WeatherCondition.CLEAR, WeatherTracker.mapWwoCode(113))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherTracker.mapWwoCode(116))
        assertEquals(WeatherCondition.CLOUDY, WeatherTracker.mapWwoCode(119))
        assertEquals(WeatherCondition.FOG, WeatherTracker.mapWwoCode(248))
        assertEquals(WeatherCondition.RAIN, WeatherTracker.mapWwoCode(296))
        assertEquals(WeatherCondition.SNOW, WeatherTracker.mapWwoCode(332))
        assertEquals(WeatherCondition.THUNDERSTORM, WeatherTracker.mapWwoCode(389))

        assertEquals(WeatherCondition.CLEAR, WeatherTracker.mapMetNoSymbol("clearsky_day"))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherTracker.mapMetNoSymbol("partlycloudy_night"))
        assertEquals(WeatherCondition.CLOUDY, WeatherTracker.mapMetNoSymbol("cloudy"))
        assertEquals(WeatherCondition.FOG, WeatherTracker.mapMetNoSymbol("fog"))
        assertEquals(WeatherCondition.RAIN, WeatherTracker.mapMetNoSymbol("lightrain"))
        assertEquals(WeatherCondition.SNOW, WeatherTracker.mapMetNoSymbol("heavysnow"))
        assertEquals(WeatherCondition.THUNDERSTORM, WeatherTracker.mapMetNoSymbol("rainshowersandthunder_day"))

        val tehranTz = java.util.TimeZone.getTimeZone("Asia/Tehran")
        // 2026-06-21 12:00 UTC -> midday in Tehran (summer solstice)
        val middayEpoch = 1_782_043_200_000L
        val solar = WeatherTracker.computeSolarTimes(35.6892, 51.3890, middayEpoch, tehranTz)
        assertTrue(solar != null)
        assertTrue(solar!!.sunsetMs > solar.sunriseMs)
        assertTrue(solar.isDayAt(middayEpoch))
        val sunrise24 = WeatherTracker.formatClockTime(solar.sunriseMs, use24Hour = true, timeZone = tehranTz)
        val sunrise12 = WeatherTracker.formatClockTime(solar.sunriseMs, use24Hour = false, timeZone = tehranTz)
        assertTrue(sunrise24.matches(Regex("\\d{2}:\\d{2}")))
        assertTrue(sunrise12.endsWith("AM"))
    }

    @Test
    fun computesAverageSpeedAndKmhToMph() {
        assertEquals(0, SpeedometerTracker.computeAverageSpeedKmh(0.0, 60_000L))
        assertEquals(0, SpeedometerTracker.computeAverageSpeedKmh(500.0, 500L))
        // 10 km in 10 minutes = 60 km/h
        assertEquals(60, SpeedometerTracker.computeAverageSpeedKmh(10_000.0, 600_000L))
        assertEquals(62, SpeedometerTracker.kmhToMph(100))
        assertEquals(0, SpeedometerTracker.kmhToMph(-10))
    }

    @Test
    fun hiddenRailButtonsAndNightClockOrderWorkProperly() {
        val nightClockIndex = RailButtonId.DEFAULT_ORDER.indexOf(RailButtonId.NIGHT_CLOCK)
        val appsIndex = RailButtonId.DEFAULT_ORDER.indexOf(RailButtonId.APPS)
        assertTrue(nightClockIndex >= 0 && appsIndex > nightClockIndex)

        val encoded = LauncherPreferences.encodeHiddenRailButtons(
            setOf(RailButtonId.PHONE, RailButtonId.SETTINGS, RailButtonId.VOLUME),
        )
        assertFalse(encoded.contains("SETTINGS"))

        val decoded = LauncherPreferences.decodeHiddenRailButtons("PHONE,SETTINGS,UNKNOWN,NIGHT_CLOCK")
        assertEquals(setOf(RailButtonId.PHONE, RailButtonId.NIGHT_CLOCK), decoded)
        assertFalse(RailButtonId.SETTINGS in decoded)
        assertEquals(emptySet<RailButtonId>(), LauncherPreferences.decodeHiddenRailButtons("  "))
    }

    @Test
    fun supportsCarVolumeScalesAndEchoSuppression() {
        // 30-step and 40-step head-unit scales
        assertEquals(0.5f, SystemStatusMonitor.computeVolumeFraction(15, 0, 30, isMuted = false), 0.001f)
        assertEquals(0.5f, SystemStatusMonitor.computeVolumeFraction(20, 0, 40, isMuted = false), 0.001f)
        assertEquals(0.75f, SystemStatusMonitor.computeVolumeFraction(30, 0, 40, isMuted = false), 0.001f)
        assertEquals(1f, SystemStatusMonitor.computeVolumeFraction(40, 0, 40, isMuted = false), 0.001f)

        assertEquals(android.media.AudioManager.ADJUST_RAISE, SystemStatusMonitor.computeStepDirection(10, 28))
        assertEquals(android.media.AudioManager.ADJUST_LOWER, SystemStatusMonitor.computeStepDirection(30, 12))
        assertEquals(0, SystemStatusMonitor.computeStepDirection(20, 20))

        // Suppress stale echo within window when received value differs from target
        assertTrue(SystemStatusMonitor.shouldSuppressBroadcast(1_200L, 1_000L, receivedVolume = 10, lastUserSetTarget = 25))
        // Do not suppress once target is reached
        assertFalse(SystemStatusMonitor.shouldSuppressBroadcast(1_200L, 1_000L, receivedVolume = 25, lastUserSetTarget = 25))
        // Do not suppress after window expires
        assertFalse(SystemStatusMonitor.shouldSuppressBroadcast(1_600L, 1_000L, receivedVolume = 10, lastUserSetTarget = 25))
    }

    @Test
    fun resolvesMultiIconQuickAppsIndependentlyAndSupportsLegacyKeys() {
        val radioIcon = InstalledApp(
            label = "Car Radio",
            packageName = "com.car.media",
            activityName = "com.car.media.RadioActivity",
            icon = null,
            isMediaApp = true,
        )
        val musicIcon = InstalledApp(
            label = "Car Music",
            packageName = "com.car.media",
            activityName = "com.car.media.MusicActivity",
            icon = null,
            isMediaApp = true,
        )
        val mapsIcon = InstalledApp(
            label = "Maps",
            packageName = "com.google.android.apps.maps",
            activityName = "com.google.android.maps.MapsActivity",
            icon = null,
            isNavigationApp = true,
        )
        val allApps = listOf(radioIcon, musicIcon, mapsIcon)

        // Selecting only one activity icon returns ONLY that icon
        val single = LauncherViewModel.resolveQuickApps(listOf(musicIcon.id), allApps)
        assertEquals(listOf(musicIcon), single)

        // Selecting both activity icons keeps both independently
        val both = LauncherViewModel.resolveQuickApps(listOf(radioIcon.id, musicIcon.id), allApps)
        assertEquals(listOf(radioIcon, musicIcon), both)

        // Legacy packageName-only key resolves cleanly to the first activity
        val legacy = LauncherViewModel.resolveQuickApps(listOf("com.car.media"), allApps)
        assertEquals(listOf(radioIcon), legacy)

        // Hidden drawer app IDs (containing '/') round-trip cleanly through comma encoder
        val encodedHidden = LauncherPreferences.encodePackageList(listOf(radioIcon.id, mapsIcon.id))
        assertEquals(
            setOf(radioIcon.id, mapsIcon.id),
            LauncherPreferences.decodePackageList(encodedHidden).toSet(),
        )
    }

    @Test
    fun detectsEqAndBluetoothPlayersAndResolvesByKey() {
        assertTrue(RailButtonId.BLUETOOTH_PLAYER in RailButtonId.DEFAULT_ORDER)

        assertTrue(
            InstalledAppsRepository.isLikelyEqApp(
                packageName = "com.car.dsp",
                label = "DSP",
                systemEqPackages = emptySet(),
            ),
        )
        assertTrue(
            InstalledAppsRepository.isLikelyEqApp(
                packageName = "com.example.custom",
                label = "Audio Console",
                systemEqPackages = setOf("com.example.custom"),
            ),
        )
        assertTrue(
            InstalledAppsRepository.isLikelyEqApp(
                packageName = "com.vendor.tool",
                label = "Car EQ",
                systemEqPackages = emptySet(),
            ),
        )
        assertFalse(
            InstalledAppsRepository.isLikelyEqApp(
                packageName = "com.android.calculator2",
                label = "Calculator",
                systemEqPackages = emptySet(),
            ),
        )

        assertTrue(
            InstalledAppsRepository.isLikelyBluetoothPlayerApp(
                packageName = "com.syu.btmusic",
                label = "BT Music",
                activityName = "com.syu.btmusic.MainActivity",
                isMediaApp = true,
            ),
        )
        assertTrue(
            InstalledAppsRepository.isLikelyBluetoothPlayerApp(
                packageName = "com.car.suite",
                label = "Music",
                activityName = "com.car.suite.BluetoothAudioActivity",
                isMediaApp = true,
            ),
        )
        assertFalse(
            InstalledAppsRepository.isLikelyBluetoothPlayerApp(
                packageName = "com.android.calculator2",
                label = "Calculator",
                activityName = "com.android.calculator2.Calculator",
                isMediaApp = false,
            ),
        )

        val dspApp = InstalledApp(
            label = "DSP",
            packageName = "com.car.audio",
            activityName = "com.car.audio.DspActivity",
            icon = null,
            isEqApp = true,
        )
        val btApp = InstalledApp(
            label = "BT Music",
            packageName = "com.car.audio",
            activityName = "com.car.audio.BtMusicActivity",
            icon = null,
            isBluetoothPlayerApp = true,
        )
        val apps = listOf(dspApp, btApp)

        assertEquals(btApp, LauncherViewModel.resolveAppByKey(btApp.id, apps))
        assertEquals(dspApp, LauncherViewModel.resolveAppByKey("com.car.audio", apps))
        assertEquals(null, LauncherViewModel.resolveAppByKey("   ", apps))
    }

    @Test
    fun defaultsToDarkModeAndDecodesV3PreferencesSafely() {
        val defaults = LauncherSettings()
        assertEquals(ThemeMode.DARK, defaults.themeMode)
        assertEquals(RailPosition.LEFT, defaults.railPosition)
        assertEquals(RailAlignment.CENTER, defaults.railAlignment)
        assertEquals(NightClockStyle.DIGITAL_CLEAN, defaults.nightClockStyle)
        assertEquals(VisualizerColorMode.AUTO, defaults.visualizerColorMode)
        assertEquals(false, defaults.showShamsiDate)
        assertEquals(false, defaults.showPhoneNotifications)

        assertEquals(RailPosition.TOP, LauncherPreferences.decodeRailPosition("TOP"))
        assertEquals(RailPosition.LEFT, LauncherPreferences.decodeRailPosition("INVALID"))
        assertEquals(RailAlignment.END, LauncherPreferences.decodeRailAlignment("END"))
        assertEquals(RailAlignment.CENTER, LauncherPreferences.decodeRailAlignment(null))
        assertEquals(6, NightClockStyle.entries.size)
        assertEquals(NightClockStyle.ANALOG_CHRONO, LauncherPreferences.decodeNightClockStyle("ANALOG_CHRONO"))
        assertEquals(NightClockStyle.NIGHT_RED, LauncherPreferences.decodeNightClockStyle("NIGHT_RED"))
        assertEquals(NightClockStyle.DIGITAL_CLEAN, LauncherPreferences.decodeNightClockStyle("UNKNOWN"))
        assertEquals(VisualizerColorMode.MANUAL, LauncherPreferences.decodeVisualizerColorMode("MANUAL"))
        assertEquals(VisualizerColorMode.AUTO, LauncherPreferences.decodeVisualizerColorMode("NOPE"))

        assertEquals(
            LauncherPreferences.MIN_VISUALIZER_INTENSITY,
            LauncherPreferences.clampVisualizerIntensity(0.05f),
            0.001f,
        )
        assertEquals(
            LauncherPreferences.MAX_VISUALIZER_INTENSITY,
            LauncherPreferences.clampVisualizerIntensity(3.5f),
            0.001f,
        )
    }

    @Test
    fun convertsGregorianToShamsiDatesAccurately() {
        // Nowruz 1405 (2026-03-21)
        val nowruz = ShamsiDate.fromGregorian(LocalDate.of(2026, 3, 21))
        assertEquals("1405/01/01", nowruz.formatNumeric())

        // Persian leap year day (Esfand 30, 1403 = 2025-03-20)
        val leapDay = ShamsiDate.fromGregorian(LocalDate.of(2025, 3, 20))
        assertEquals("1403/12/30", leapDay.formatNumeric())

        // 2026-12-20 = 29 Azar 1405
        val dec20 = ShamsiDate.fromGregorian(LocalDate.of(2026, 12, 20))
        assertEquals("1405/09/29", dec20.formatNumeric())
        assertTrue(dec20.formatPersian().contains("آذر"))
    }

    @Test
    fun deduplicatesAndOrdersMediaTrackHistory() {
        val h1 = MediaSessionHelper.appendTrackHistory(
            existing = emptyList(),
            title = "Track One",
            artist = "Artist A",
            sourcePackage = "com.maxmpz.audioplayer",
            sourceAppName = "Poweramp",
            timestampMs = 1_000L,
        )
        assertEquals(1, h1.size)

        // Repeating the top item is a no-op
        val h1Dup = MediaSessionHelper.appendTrackHistory(
            existing = h1,
            title = "track one",
            artist = "artist a",
            sourcePackage = "com.maxmpz.audioplayer",
            sourceAppName = "Poweramp",
            timestampMs = 2_000L,
        )
        assertEquals(1, h1Dup.size)

        val h2 = MediaSessionHelper.appendTrackHistory(
            existing = h1Dup,
            title = "Track Two",
            artist = "Artist B",
            sourcePackage = "com.jetappfactory.jetaudio",
            sourceAppName = "jetAudio",
            timestampMs = 3_000L,
        )
        assertEquals(2, h2.size)
        assertEquals("Track Two", h2.first().title)

        // Re-playing Track One promotes it back to top without duplicating
        val h3 = MediaSessionHelper.appendTrackHistory(
            existing = h2,
            title = "Track One",
            artist = "Artist A",
            sourcePackage = "com.maxmpz.audioplayer",
            sourceAppName = "Poweramp",
            timestampMs = 4_000L,
        )
        assertEquals(2, h3.size)
        assertEquals("Track One", h3.first().title)
    }

    @Test
    fun filtersPhoneNotificationCandidatesCorrectly() {
        assertTrue(
            NavigationNotificationRepository.isPhoneNotificationCandidate(
                packageName = "com.android.mms",
                ownPackageName = "com.aistudio.drivedeck.vrmkpx",
                category = Notification.CATEGORY_MESSAGE,
                isOngoing = false,
                isGroupSummary = false,
                hasMediaSession = false,
                isNavCandidate = false,
            ),
        )
        // Own app ignored
        assertFalse(
            NavigationNotificationRepository.isPhoneNotificationCandidate(
                packageName = "com.aistudio.drivedeck.vrmkpx",
                ownPackageName = "com.aistudio.drivedeck.vrmkpx",
                category = null,
                isOngoing = false,
                isGroupSummary = false,
                hasMediaSession = false,
                isNavCandidate = false,
            ),
        )
        // Ongoing, media session, transport, and navigation excluded
        assertFalse(
            NavigationNotificationRepository.isPhoneNotificationCandidate(
                packageName = "com.spotify.music",
                ownPackageName = "com.aistudio.drivedeck.vrmkpx",
                category = Notification.CATEGORY_TRANSPORT,
                isOngoing = true,
                isGroupSummary = false,
                hasMediaSession = true,
                isNavCandidate = false,
            ),
        )
        assertFalse(
            NavigationNotificationRepository.isPhoneNotificationCandidate(
                packageName = "com.google.android.apps.maps",
                ownPackageName = "com.aistudio.drivedeck.vrmkpx",
                category = Notification.CATEGORY_NAVIGATION,
                isOngoing = true,
                isGroupSummary = false,
                hasMediaSession = false,
                isNavCandidate = true,
            ),
        )
    }

    @Test
    fun clampsVisualizerScaleAndGrowsHaloFactorAcrossStyles() {
        assertEquals(
            LauncherPreferences.DEFAULT_VISUALIZER_SCALE,
            LauncherSettings().visualizerScale,
            0.001f,
        )
        assertEquals(
            LauncherPreferences.MIN_VISUALIZER_SCALE,
            LauncherPreferences.clampVisualizerScale(0.2f),
            0.001f,
        )
        assertEquals(
            LauncherPreferences.MAX_VISUALIZER_SCALE,
            LauncherPreferences.clampVisualizerScale(4.0f),
            0.001f,
        )

        val smallCircular = computeVisualizerHaloFactor(VisualizerStyle.PRISM_RGB, 0.75f)
        val defaultCircular = computeVisualizerHaloFactor(VisualizerStyle.PRISM_RGB, 1.25f)
        val largeCircular = computeVisualizerHaloFactor(VisualizerStyle.PRISM_RGB, 1.85f)
        assertTrue(smallCircular > 1.2f)
        assertTrue(defaultCircular > smallCircular)
        assertTrue(largeCircular > defaultCircular)

        val smallRect = computeVisualizerHaloFactor(VisualizerStyle.AMBIENT_GLOW, 0.75f)
        val largeRect = computeVisualizerHaloFactor(VisualizerStyle.AMBIENT_GLOW, 1.85f)
        assertTrue(largeRect > smallRect)
    }

    @Test
    fun prioritizesFullPlaylistBrowseFoldersAndFormatsNightClockTrackLine() {
        assertTrue(MediaSessionHelper.MAX_QUEUE_ITEMS >= 500)

        val folders = listOf(
            "artists" to "Artists",
            "recent" to "Recently Played",
            "playlists" to "Playlists",
            "songs" to "All Songs",
            "queue" to "Current Queue",
        )
        val preferred = MediaSessionHelper.selectPreferredBrowseNodeIds(folders, maxBranches = 3)
        assertEquals(listOf("queue", "playlists", "songs"), preferred)

        assertEquals(
            "Zemestan - Alireza Ghorbani",
            formatNightClockTrackLine(" Zemestan ", " Alireza Ghorbani "),
        )
        assertEquals(
            "Zemestan",
            formatNightClockTrackLine("Zemestan", "   "),
        )
        assertEquals("", formatNightClockTrackLine("  ", "Alireza Ghorbani"))
    }

    @Test
    fun visualizerHarmonicsAndBandsWrapSeamlesslyAtTwoPi() {
        val twoPi = (PI * 2.0).toFloat()
        val eps = 0.005f
        val emptySpectrum = AudioSpectrumState()

        for (isPlaying in listOf(false, true)) {
            val hStart = computeVisualizerHarmonics(0f, isPlaying = isPlaying, intensity = 1f)
            val hEnd = computeVisualizerHarmonics(twoPi, isPlaying = isPlaying, intensity = 1f)
            assertEquals(hStart.energy, hEnd.energy, 0.001f)
            assertEquals(hStart.bass, hEnd.bass, 0.001f)
            assertEquals(hStart.mid, hEnd.mid, 0.001f)
            assertEquals(hStart.treble, hEnd.treble, 0.001f)

            // Verify matching slope across wrap seam (no derivative flip)
            val hAfter = computeVisualizerHarmonics(eps, isPlaying = isPlaying, intensity = 1f)
            val hBefore = computeVisualizerHarmonics(twoPi - eps, isPlaying = isPlaying, intensity = 1f)
            assertEquals(hAfter.energy - hStart.energy, hEnd.energy - hBefore.energy, 0.001f)
            assertEquals(hAfter.bass - hStart.bass, hEnd.bass - hBefore.bass, 0.001f)
            assertEquals(hAfter.mid - hStart.mid, hEnd.mid - hBefore.mid, 0.001f)
            assertEquals(hAfter.treble - hStart.treble, hEnd.treble - hBefore.treble, 0.001f)

            val bandsStart = FloatArray(12)
            val bandsEnd = FloatArray(12)
            val bandsAfter = FloatArray(12)
            val bandsBefore = FloatArray(12)
            fillBandsInto(bandsStart, emptySpectrum, liveActive = false, isPlaying = isPlaying, phase = 0f, intensity = 1f)
            fillBandsInto(bandsEnd, emptySpectrum, liveActive = false, isPlaying = isPlaying, phase = twoPi, intensity = 1f)
            fillBandsInto(bandsAfter, emptySpectrum, liveActive = false, isPlaying = isPlaying, phase = eps, intensity = 1f)
            fillBandsInto(bandsBefore, emptySpectrum, liveActive = false, isPlaying = isPlaying, phase = twoPi - eps, intensity = 1f)

            for (i in bandsStart.indices) {
                assertEquals(bandsStart[i], bandsEnd[i], 0.001f)
                assertEquals(bandsAfter[i] - bandsStart[i], bandsEnd[i] - bandsBefore[i], 0.001f)
            }
        }
    }

    @Test
    fun buildsPowerampVirtualRootAndFormatsMediaDiagnosticsReport() {
        assertTrue(PowerampApiHelper.isPowerampPackage("com.maxmpz.audioplayer"))
        assertFalse(PowerampApiHelper.isPowerampPackage("com.spotify.music"))

        assertEquals(
            "Zemestan",
            PowerampApiHelper.cleanTrackTitle("Zemestan", "/music/01_old.mp3"),
        )
        assertEquals(
            "01_old",
            PowerampApiHelper.cleanTrackTitle("<unknown>", "/storage/music/01_old.mp3"),
        )

        val rootItems = PowerampApiHelper.buildRootBrowseItems(queueCount = 12, playlistCount = 4)
        assertEquals(3, rootItems.size)
        assertEquals(PowerampApiHelper.NODE_QUEUE, rootItems[0].id)
        assertEquals(PowerampApiHelper.NODE_PLAYLISTS, rootItems[1].id)
        assertEquals(PowerampApiHelper.NODE_ALL_FILES, rootItems[2].id)

        assertEquals(
            MediaQueueSource.MEDIA_SESSION,
            computePreferredQueueSource(sessionQueueCount = 5, powerampQueueCount = 10, browserTrackCount = 8, historyCount = 3),
        )
        assertEquals(
            MediaQueueSource.POWERAMP_API,
            computePreferredQueueSource(sessionQueueCount = 0, powerampQueueCount = 10, browserTrackCount = 8, historyCount = 3),
        )
        assertEquals(
            MediaQueueSource.MEDIA_BROWSER,
            computePreferredQueueSource(sessionQueueCount = 0, powerampQueueCount = 0, browserTrackCount = 8, historyCount = 3),
        )
        assertEquals(
            MediaQueueSource.RECENT_HISTORY,
            computePreferredQueueSource(sessionQueueCount = 0, powerampQueueCount = 0, browserTrackCount = 0, historyCount = 3),
        )

        val report = formatMediaDiagnosticsReport(
            state = MediaDiagnosticsState(
                activePackage = "com.maxmpz.audioplayer",
                activeAppName = "Poweramp",
                hasNotificationAccess = true,
                sessionQueueCount = 0,
                platformQueueCount = 0,
                browserServicesFound = listOf(".player.PlayerService"),
                browserConnectionStatus = "Connected (3 items)",
                browserRootFolders = listOf("Queue", "Playlists"),
                powerampInstalled = true,
                powerampStatus = "Access granted",
                powerampQueueCount = 12,
                powerampPlaylistCount = 4,
                activeQueueSource = MediaQueueSource.POWERAMP_API,
            ),
            visualizerStatus = "Animated flow",
            appVersion = "3.3",
            buildNumber = 15,
        )
        assertTrue(report.contains("DriveDeck Media Diagnostics v3.3 (Build 15)"))
        assertTrue(report.contains("Active queue source: POWERAMP_API"))
        assertTrue(report.contains("Poweramp queue tracks: 12"))
        assertTrue(report.contains("Root folders: Queue, Playlists"))
    }

    @Test
    fun parsesLegacyMediaBroadcastsClassifiesActionsAndPreservesPausedSnapshot() {
        val meta = LegacyMediaFallback.parseLegacyMediaFields(
            action = "com.mediatek.music.metachanged",
            rawTitle = "Night Drive",
            rawArtist = "Tehran Synth",
            rawAlbum = "<unknown>",
            rawDurationMs = 210_000L,
            rawPositionMs = 45_000L,
            rawPlaying = true,
            rawPackage = null,
            previous = null,
            nowMs = 1_000L,
        )
        assertTrue(meta != null)
        assertEquals("Night Drive", meta!!.title)
        assertEquals("Tehran Synth", meta.artist)
        assertEquals("", meta.album)
        assertEquals("com.android.music", meta.sourcePackage)
        assertEquals(true, meta.isPlaying)

        // playstatechanged with no track metadata preserves previous track info
        val paused = LegacyMediaFallback.parseLegacyMediaFields(
            action = "com.android.music.playstatechanged",
            rawTitle = null,
            rawArtist = null,
            rawAlbum = null,
            rawDurationMs = null,
            rawPositionMs = 90_000L,
            rawPlaying = false,
            rawPackage = null,
            previous = meta,
            nowMs = 2_000L,
        )
        assertTrue(paused != null)
        assertEquals("Night Drive", paused!!.title)
        assertEquals("Tehran Synth", paused.artist)
        assertEquals(90_000L, paused.positionMs)
        assertEquals(false, paused.isPlaying)

        // playbackcomplete resets position and stops playback
        val done = LegacyMediaFallback.parseLegacyMediaFields(
            action = "com.android.music.playbackcomplete",
            rawTitle = null,
            rawArtist = null,
            rawAlbum = null,
            rawDurationMs = null,
            rawPositionMs = null,
            rawPlaying = true,
            rawPackage = null,
            previous = paused,
            nowMs = 3_000L,
        )
        assertEquals(0L, done!!.positionMs)
        assertEquals(false, done.isPlaying)

        // Notification action classification (English & Persian)
        assertEquals(LegacyMediaActionKind.PLAY, LegacyMediaFallback.classifyNotificationAction("Play"))
        assertEquals(LegacyMediaActionKind.PAUSE, LegacyMediaFallback.classifyNotificationAction("توقف"))
        assertEquals(LegacyMediaActionKind.NEXT, LegacyMediaFallback.classifyNotificationAction("بعدی"))
        assertEquals(LegacyMediaActionKind.PREVIOUS, LegacyMediaFallback.classifyNotificationAction("Previous"))
        assertEquals(null, LegacyMediaFallback.classifyNotificationAction("Close"))

        // Legacy command mapping
        assertEquals("play", LegacyMediaFallback.mapKeyCodeToLegacyCommand(android.view.KeyEvent.KEYCODE_MEDIA_PLAY))
        assertEquals("pause", LegacyMediaFallback.mapKeyCodeToLegacyCommand(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE))
        assertEquals("togglepause", LegacyMediaFallback.mapKeyCodeToLegacyCommand(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        assertEquals("next", LegacyMediaFallback.mapKeyCodeToLegacyCommand(android.view.KeyEvent.KEYCODE_MEDIA_NEXT))
        assertEquals("previous", LegacyMediaFallback.mapKeyCodeToLegacyCommand(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS))

        // Snapshot preservation keeps track & source package while clearing active/playing state
        val previous = MediaPlaybackState(
            hasNotificationAccess = true,
            hasActiveSession = true,
            title = "Zemestan",
            artist = "Alireza Ghorbani",
            sourcePackage = "com.jetappfactory.jetaudio",
            isPlaying = true,
            isBuffering = true,
            canSeek = true,
            positionMs = 30_000L,
            durationMs = 240_000L,
        )
        assertTrue(LegacyMediaFallback.shouldPreserveSnapshot(previous))
        val preserved = LegacyMediaFallback.buildPreservedIdleState(previous, emptyList())
        assertEquals("Zemestan", preserved.title)
        assertEquals("com.jetappfactory.jetaudio", preserved.sourcePackage)
        assertEquals(false, preserved.hasActiveSession)
        assertEquals(false, preserved.isPlaying)
        assertEquals(false, preserved.isBuffering)
        assertEquals(false, preserved.canSeek)
        assertEquals(30_000L, preserved.positionMs)

        // New v3.8 defaults
        val defaults = LauncherSettings()
        assertTrue(defaults.autoWakePlayer)
        assertTrue(defaults.launchOnBoot)
    }

    @Test
    fun remapsOsmDarkTilePixelsAndBuildsStyledCacheKeys() {
        assertEquals("odark_15_100_200", OsmMapMath.buildStyledTileCacheKey("odark", 15, 100, 200))
        assertEquals("olight_12_34_56", OsmMapMath.buildStyledTileCacheKey("olight", 12, 34, 56))
        assertEquals("osm_10_5_6", OsmMapMath.buildStyledTileCacheKey("osm", 10, 5, 6))

        fun lumOf(argb: Int): Int {
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            return (r * 3 + g * 4 + b) ushr 3
        }

        // Transparent pixel stays untouched
        assertEquals(0x00112233, OsmMapMath.transformOsmDarkTilePixel(0x00112233))

        // Land (#F2EFE9) becomes dark slate; white road fill/halo (#FFFFFF) becomes sleek dark asphalt
        // so dark street labels on white roads fade smoothly with zero black-outline ringing.
        val landOut = OsmMapMath.transformOsmDarkTilePixel(0xFFF2EFE9.toInt())
        val roadOut = OsmMapMath.transformOsmDarkTilePixel(0xFFFFFFFF.toInt())
        assertTrue(lumOf(landOut) < 45)
        assertTrue(lumOf(roadOut) < lumOf(landOut))

        // River/water (#AAD3DF) remains blue-dominant instead of turning brown
        val waterOut = OsmMapMath.transformOsmDarkTilePixel(0xFFAAD3DF.toInt())
        val waterR = (waterOut ushr 16) and 0xFF
        val waterB = waterOut and 0xFF
        assertTrue(waterB > waterR + 40)

        // Dark map label (#333333) inverts into readable light slate
        val labelOut = OsmMapMath.transformOsmDarkTilePixel(0xFF333333.toInt())
        assertTrue(lumOf(labelOut) > 150)

        // River label stays brighter than river water fill, and park label brighter than park fill
        val riverLabelOut = OsmMapMath.transformOsmDarkTilePixel(0xFF4B78A5.toInt())
        assertTrue(lumOf(riverLabelOut) > lumOf(waterOut) + 35)
        val parkFillOut = OsmMapMath.transformOsmDarkTilePixel(0xFFC8FACC.toInt())
        val parkLabelOut = OsmMapMath.transformOsmDarkTilePixel(0xFF2A5C34.toInt())
        assertTrue(lumOf(parkLabelOut) > lumOf(parkFillOut) + 45)

        // Road casing (#C6C6C6) stays visibly brighter than both land and dark asphalt lane
        val casingOut = OsmMapMath.transformOsmDarkTilePixel(0xFFC6C6C6.toInt())
        assertTrue(lumOf(casingOut) > lumOf(landOut) + 20)
        assertTrue(lumOf(casingOut) > lumOf(roadOut) + 30)

        // Strictly monotonic & smooth anti-aliasing across all grayscale values (no black trench!)
        var prevLum = lumOf(OsmMapMath.transformOsmDarkTilePixel(0xFF000000.toInt()))
        for (v in 1..255) {
            val curLum = lumOf(OsmMapMath.transformOsmDarkTilePixel((0xFF shl 24) or (v shl 16) or (v shl 8) or v))
            assertTrue("Non-monotonic at gray=$v: $prevLum -> $curLum", curLum <= prevLum)
            assertTrue("Step jump at gray=$v: $prevLum -> $curLum", prevLum - curLum <= 4)
            prevLum = curLum
        }
    }

    @Test
    fun formatsFullSystemAndMediaDiagnosticsReport() {
        val report = formatFullDiagnosticsReport(
            system = SystemDiagnosticsState(
                manufacturer = "Alps",
                model = "K80_bsp",
                device = "k80",
                androidRelease = "10",
                sdkInt = 29,
                totalRamMb = 2048L,
                availableRamMb = 712L,
                isLowRamFlag = false,
                isLowRamDetected = true,
                performanceModeSetting = "AUTO",
                isPerformanceModeActive = true,
                hasNotificationAccess = true,
                hasLocationPermission = true,
                hasBluetoothPermission = true,
                hasAudioPermission = false,
                isBatteryUnrestricted = true,
                isDefaultHomeApp = true,
                launchOnBootEnabled = true,
                autoWakePlayerEnabled = true,
                lastKnownMediaPackage = "com.android.music",
                legacyNotificationActive = true,
                legacyNotificationSummary = "Stock Music",
                legacyBroadcastActive = false,
                networkStatusLabel = "Online",
                networkTypeLabel = "Wi-Fi",
                gpsStatusLabel = "Fix",
                hasGpsFix = true,
                latitude = 35.6892,
                longitude = 51.3890,
                altitudeMeters = 1200.0,
                weatherStatusLabel = "Ready",
                weatherProvider = "wttr.in",
                weatherLocation = "Tehran",
                weatherLastUpdatedMs = 1_000L,
                mapModuleEnabled = true,
                mapTileSource = "OpenStreetMap (dark remapped)",
                mapTileCacheCount = 42,
                mapTileCacheBytes = 1_048_576L,
                mapMemoryTileLimit = 48,
                offlineCityCount = 2,
                offlineWeatherHours = 18,
                autoCachedStreetCount = 15,
            ),
            media = MediaDiagnosticsState(
                activePackage = "com.android.music",
                activeAppName = "Music",
                hasNotificationAccess = true,
                activeQueueSource = MediaQueueSource.NONE,
            ),
            visualizerStatus = "Mic permission",
            appVersion = "3.16",
            buildNumber = 28,
            nowMs = 61_000L,
        )
        assertTrue(report.contains("DriveDeck Full Diagnostics v3.16 (Build 28)"))
        assertTrue(report.contains("--- Device & Performance ---"))
        assertTrue(report.contains("RAM: 712 MB free / 2048 MB total"))
        assertTrue(report.contains("--- Head-Unit Health & Permissions ---"))
        assertTrue(report.contains("Battery optimization: Unrestricted"))
        assertTrue(report.contains("--- GPS, Network & Weather ---"))
        assertTrue(report.contains("Network: Online (Wi-Fi)"))
        assertTrue(report.contains("Weather age: 1m ago"))
        assertTrue(report.contains("--- Map & Offline Cache ---"))
        assertTrue(report.contains("Active tile source: OpenStreetMap (dark remapped)"))
        assertTrue(report.contains("Map memory tile cap: 48 tiles"))
        assertTrue(report.contains("--- Legacy Media Fallbacks ---"))
        assertTrue(report.contains("Notification fallback: Stock Music"))
        assertTrue(report.contains("DriveDeck Media Diagnostics v3.16 (Build 28)"))
    }

    @Test
    fun sortsOsmSearchResultsNearestFirstAndLimitsCount() {
        val origin = com.example.navigation.GeoPoint(lat = 35.6892, lon = 51.3890)
        val raw = listOf(
            com.example.navigation.OsmSearchResult("Far Place", "Far", com.example.navigation.GeoPoint(36.0, 51.9)),
            com.example.navigation.OsmSearchResult("Near Place", "Near", com.example.navigation.GeoPoint(35.6910, 51.3900)),
            com.example.navigation.OsmSearchResult("Mid Place", "Mid", com.example.navigation.GeoPoint(35.7200, 51.4100)),
        )

        val sorted = com.example.navigation.OsmMapMath.sortSearchResultsByNearest(raw, origin, maxResults = 2)
        assertEquals(2, sorted.size)
        assertEquals("Near Place", sorted[0].displayName)
        assertEquals("Mid Place", sorted[1].displayName)
        assertTrue((sorted[0].distanceMeters ?: Double.MAX_VALUE) < (sorted[1].distanceMeters ?: 0.0))

        val noOrigin = com.example.navigation.OsmMapMath.sortSearchResultsByNearest(raw, null, maxResults = 2)
        assertEquals("Far Place", noOrigin[0].displayName)
        assertEquals(null, noOrigin[0].distanceMeters)
    }
}
