package com.example

import com.example.apps.InstalledApp
import com.example.apps.InstalledAppsRepository
import com.example.data.DashboardTheme
import com.example.data.LauncherPreferences
import com.example.data.RailButtonId
import com.example.data.VisualizerStyle
import com.example.media.AudioVisualizerMonitor
import com.example.media.MediaSessionHelper
import com.example.system.SpeedLimitAlert
import com.example.system.SpeedometerTracker
import com.example.system.SystemStatusMonitor
import com.example.system.WeatherCondition
import com.example.system.WeatherState
import android.app.Notification
import com.example.navigation.NavigationNotificationCandidate
import com.example.navigation.NavigationNotificationRepository
import com.example.system.WeatherTracker
import com.example.ui.theme.containsPersianOrArabic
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
    fun decodesAllFiveVisualizerStylesSafely() {
        assertEquals(5, VisualizerStyle.entries.size)
        assertEquals(VisualizerStyle.SILK_WAVES, LauncherPreferences.decodeVisualizerStyle(null))
        assertEquals(VisualizerStyle.SILK_WAVES, LauncherPreferences.decodeVisualizerStyle("UNKNOWN"))
        assertEquals(VisualizerStyle.PRISM_RGB, LauncherPreferences.decodeVisualizerStyle("PRISM_RGB"))
        assertEquals(VisualizerStyle.RADIAL_BARS, LauncherPreferences.decodeVisualizerStyle("RADIAL_BARS"))
        assertEquals(VisualizerStyle.AMBIENT_GLOW, LauncherPreferences.decodeVisualizerStyle("AMBIENT_GLOW"))
        assertEquals(VisualizerStyle.DUAL_PULSE, LauncherPreferences.decodeVisualizerStyle("DUAL_PULSE"))
        assertTrue(VisualizerStyle.SILK_WAVES.isCircularArtwork)
        assertTrue(VisualizerStyle.PRISM_RGB.isCircularArtwork)
        assertFalse(VisualizerStyle.AMBIENT_GLOW.isCircularArtwork)
    }

    @Test
    fun decodesAllFiveDashboardThemesSafely() {
        assertEquals(5, DashboardTheme.entries.size)
        assertEquals(DashboardTheme.CLASSIC, LauncherPreferences.decodeDashboardTheme(null))
        assertEquals(DashboardTheme.CLASSIC, LauncherPreferences.decodeDashboardTheme("UNKNOWN"))
        assertEquals(DashboardTheme.CLASSIC, LauncherPreferences.decodeDashboardTheme("CLASSIC"))
        assertEquals(DashboardTheme.PERFORMANCE, LauncherPreferences.decodeDashboardTheme("PERFORMANCE"))
        assertEquals(DashboardTheme.EMERALD_EV, LauncherPreferences.decodeDashboardTheme("EMERALD_EV"))
        assertEquals(DashboardTheme.AMBER_RETRO, LauncherPreferences.decodeDashboardTheme("AMBER_RETRO"))
        assertEquals(DashboardTheme.POLESTAR, LauncherPreferences.decodeDashboardTheme("POLESTAR"))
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
}
