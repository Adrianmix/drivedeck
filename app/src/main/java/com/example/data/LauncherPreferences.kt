package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.example.system.RouteProviderOption
import com.example.system.WeatherProviderOption
import org.json.JSONObject

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "drivedeck_preferences"
)

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT;

    fun next(): ThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }
}

enum class PerformanceMode {
    AUTO,
    ON,
    OFF,
}

enum class DashboardTheme {
    CLASSIC,
    PERFORMANCE,
    EMERALD_EV,
    AMBER_RETRO,
    POLESTAR,
    TITANIUM,
}

enum class SpeedUnit {
    KMH,
    MPH,
}

enum class SpeedometerStyle {
    ARC_CLASSIC,
    ANALOG_NEEDLE,
    SEGMENTED_LED,
    DIGITAL_MINIMAL,
    SPORT_TACH,
    HORIZON_DUAL,
}

enum class ActiveTrip {
    TRIP_A,
    TRIP_B,
}

enum class VisualizerStyle {
    SILK_WAVES,
    PRISM_RGB,
    RADIAL_BARS,
    AMBIENT_GLOW,
    DUAL_PULSE,
    SPECTRUM_DOTS;

    val isCircularArtwork: Boolean
        get() = this != AMBIENT_GLOW
}

enum class VisualizerColorMode {
    AUTO,
    MANUAL,
}

enum class NightClockStyle {
    DIGITAL_CLEAN,
    ANALOG_CHRONO,
    ANALOG_MINIMAL,
    FLIP_RETRO,
    DASH_HUD,
    NIGHT_RED,
}

enum class NightClockTint {
    DEFAULT,
    NIGHT_RED,
    AMBER,
}

data class NightClockConfig(
    val showDate: Boolean = true,
    val showSeconds: Boolean = false,
    val showSpeed: Boolean = true,
    val showSpeedLimitAlert: Boolean = true,
    val showWeather: Boolean = true,
    val showLocation: Boolean = true,
    val showCompassHeading: Boolean = false,
    val showTripInfo: Boolean = false,
    val showStatusDots: Boolean = false,
    val showMediaPanel: Boolean = true,
    val showTurnByTurnPanel: Boolean = true,
    val autoFadeHint: Boolean = true,
    val hudMirror: Boolean = false,
    val pixelShiftEnabled: Boolean = true,
    val doubleTapToExit: Boolean = false,
    val useCustomBrightness: Boolean = false,
    val brightnessLevel: Float = 0.25f,
    val tintMode: NightClockTint = NightClockTint.DEFAULT,
    val idleAutoOpenMinutes: Int = 0,
    val autoOpenAtSunset: Boolean = false,
) {
    companion object {
        val IDLE_OPTIONS_MINUTES: List<Int> = listOf(0, 2, 5, 10)
        const val MIN_BRIGHTNESS = 0.02f
        const val MAX_BRIGHTNESS = 1.0f

        fun clampBrightness(value: Float): Float = value.coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS)

        fun normalizeIdleMinutes(minutes: Int): Int = when {
            minutes <= 0 -> 0
            minutes <= 2 -> 2
            minutes <= 5 -> 5
            else -> 10
        }

        fun clockOnly(base: NightClockConfig = NightClockConfig()): NightClockConfig = base.copy(
            showDate = false,
            showSeconds = false,
            showSpeed = false,
            showSpeedLimitAlert = false,
            showWeather = false,
            showLocation = false,
            showCompassHeading = false,
            showTripInfo = false,
            showStatusDots = false,
            showMediaPanel = false,
            showTurnByTurnPanel = false,
        )

        fun allVisible(base: NightClockConfig = NightClockConfig()): NightClockConfig = base.copy(
            showDate = true,
            showSeconds = true,
            showSpeed = true,
            showSpeedLimitAlert = true,
            showWeather = true,
            showLocation = true,
            showCompassHeading = true,
            showTripInfo = true,
            showStatusDots = true,
            showMediaPanel = true,
            showTurnByTurnPanel = true,
        )
    }
}

enum class RailPosition {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
}

enum class RailAlignment {
    START,
    CENTER,
    END,
}

enum class RailButtonId {
    NIGHT_CLOCK,
    APPS,
    SETTINGS,
    HOME,
    NAVIGATION,
    MUSIC,
    PHONE,
    BLUETOOTH_PLAYER,
    VOLUME;

    companion object {
        val DEFAULT_ORDER: List<RailButtonId> = listOf(
            NIGHT_CLOCK,
            APPS,
            SETTINGS,
            HOME,
            NAVIGATION,
            MUSIC,
            PHONE,
            BLUETOOTH_PLAYER,
            VOLUME,
        )
    }
}

data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dashboardTheme: DashboardTheme = DashboardTheme.CLASSIC,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val speedometerStyle: SpeedometerStyle = SpeedometerStyle.ARC_CLASSIC,
    val speedLimitValue: Int = 0,
    val quickAppPackages: List<String> = emptyList(),
    val hasCustomizedQuickApps: Boolean = false,
    val navigationAppPackage: String = "",
    val defaultMusicAppPackage: String = "",
    val eqAppId: String = "",
    val bluetoothPlayerAppId: String = "",
    val fullscreenEnabled: Boolean = true,
    val performanceMode: PerformanceMode = PerformanceMode.AUTO,
    val railButtonOrder: List<RailButtonId> = RailButtonId.DEFAULT_ORDER,
    val hiddenRailButtons: Set<RailButtonId> = emptySet(),
    val railPosition: RailPosition = RailPosition.LEFT,
    val railAlignment: RailAlignment = RailAlignment.CENTER,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.SILK_WAVES,
    val visualizerIdleMode: Boolean = true,
    val visualizerIntensity: Float = LauncherPreferences.DEFAULT_VISUALIZER_INTENSITY,
    val visualizerScale: Float = LauncherPreferences.DEFAULT_VISUALIZER_SCALE,
    val visualizerColorMode: VisualizerColorMode = VisualizerColorMode.AUTO,
    val visualizerManualColorArgb: Long = LauncherPreferences.DEFAULT_VISUALIZER_MANUAL_COLOR_ARGB,
    val nightClockStyle: NightClockStyle = NightClockStyle.DIGITAL_CLEAN,
    val showClockOnSpeedometer: Boolean = false,
    val dashboardClockStyle: NightClockStyle = NightClockStyle.DIGITAL_CLEAN,
    val openNightClockOnStart: Boolean = false,
    val nightClockConfig: NightClockConfig = NightClockConfig(),
    val showShamsiDate: Boolean = false,
    val shamsiOnlyDate: Boolean = false,
    val autoSunsetTheme: Boolean = false,
    val autoShowNavCard: Boolean = true,
    val showMapModule: Boolean = false,
    val showPhoneNotifications: Boolean = false,
    val btAutoPlay: Boolean = false,
    val autoPlayOnStart: Boolean = false,
    val autoWakePlayer: Boolean = true,
    val launchOnBoot: Boolean = true,
    val keepScreenOn: Boolean = false,
    val speedLimitAlertSound: Boolean = false,
    val setupChecklistDismissed: Boolean = false,
    val use24HourClock: Boolean = false,
    val hiddenDrawerAppIds: Set<String> = emptySet(),
    val showMediaSeekBar: Boolean = true,
    val showMediaShuffle: Boolean = true,
    val showMediaPrevious: Boolean = true,
    val showMediaRewind10: Boolean = true,
    val showMediaForward10: Boolean = true,
    val showMediaNext: Boolean = true,
    val showMediaRepeat: Boolean = true,
    val showMediaEqButton: Boolean = true,
    val localFadeOnPlayPause: Boolean = true,
    val localCrossfadeSeconds: Int = 0,
    val localMusicFolderUri: String = "",
    val permissionsOnboardingShown: Boolean = false,
    val routeProvider: RouteProviderOption = RouteProviderOption.AUTO,
    val weatherProvider: WeatherProviderOption = WeatherProviderOption.AUTO,
    val activeTrip: ActiveTrip = ActiveTrip.TRIP_A,
    val odometerMeters: Double = 0.0,
    val tripAMeters: Double = 0.0,
    val tripADurationMs: Long = 0L,
    val tripAMaxKmh: Int = 0,
    val tripBMeters: Double = 0.0,
    val tripBDurationMs: Long = 0L,
    val tripBMaxKmh: Int = 0,
)

class LauncherPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DASHBOARD_THEME = stringPreferencesKey("dashboard_theme")
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val SPEEDOMETER_STYLE = stringPreferencesKey("speedometer_style")
        val SPEED_LIMIT = intPreferencesKey("speed_limit_value")
        val QUICK_APPS = stringPreferencesKey("quick_apps_packages")
        val QUICK_APPS_CUSTOMIZED = booleanPreferencesKey("quick_apps_customized")
        val NAVIGATION_APP = stringPreferencesKey("navigation_app_package")
        val DEFAULT_MUSIC_APP = stringPreferencesKey("default_music_app_package")
        val EQ_APP = stringPreferencesKey("eq_app_id")
        val BLUETOOTH_PLAYER_APP = stringPreferencesKey("bluetooth_player_app_id")
        val FULLSCREEN_ENABLED = booleanPreferencesKey("fullscreen_enabled")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val RAIL_BUTTON_ORDER = stringPreferencesKey("rail_button_order")
        val HIDDEN_RAIL_BUTTONS = stringPreferencesKey("hidden_rail_buttons")
        val RAIL_POSITION = stringPreferencesKey("rail_position")
        val RAIL_ALIGNMENT = stringPreferencesKey("rail_alignment")
        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
        val VISUALIZER_IDLE_MODE = booleanPreferencesKey("visualizer_idle_mode")
        val VISUALIZER_INTENSITY = floatPreferencesKey("visualizer_intensity")
        val VISUALIZER_SCALE = floatPreferencesKey("visualizer_scale")
        val VISUALIZER_COLOR_MODE = stringPreferencesKey("visualizer_color_mode")
        val VISUALIZER_MANUAL_COLOR = longPreferencesKey("visualizer_manual_color_argb")
        val NIGHT_CLOCK_STYLE = stringPreferencesKey("night_clock_style")
        val SHOW_CLOCK_ON_SPEEDOMETER = booleanPreferencesKey("show_clock_on_speedometer")
        val DASHBOARD_CLOCK_STYLE = stringPreferencesKey("dashboard_clock_style")
        val OPEN_NIGHT_CLOCK_ON_START = booleanPreferencesKey("open_night_clock_on_start")
        val NIGHT_CLOCK_CONFIG_JSON = stringPreferencesKey("night_clock_config_json")
        val SHOW_SHAMSI_DATE = booleanPreferencesKey("show_shamsi_date")
        val SHAMSI_ONLY_DATE = booleanPreferencesKey("shamsi_only_date")
        val HOME_SHAMSI_DATE = booleanPreferencesKey("home_shamsi_date")
        val AUTO_SUNSET_THEME = booleanPreferencesKey("auto_sunset_theme")
        val AUTO_SHOW_NAV_CARD = booleanPreferencesKey("auto_show_nav_card")
        val SHOW_MAP_MODULE = booleanPreferencesKey("show_map_module")
        val SHOW_PHONE_NOTIFICATIONS = booleanPreferencesKey("show_phone_notifications")
        val BT_AUTO_PLAY = booleanPreferencesKey("bt_auto_play")
        val AUTO_PLAY_ON_START = booleanPreferencesKey("auto_play_on_start")
        val AUTO_WAKE_PLAYER = booleanPreferencesKey("auto_wake_player")
        val LAUNCH_ON_BOOT = booleanPreferencesKey("launch_on_boot")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SPEED_LIMIT_ALERT_SOUND = booleanPreferencesKey("speed_limit_alert_sound")
        val SETUP_CHECKLIST_DISMISSED = booleanPreferencesKey("setup_checklist_dismissed")
        val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock")
        val HIDDEN_DRAWER_APPS = stringPreferencesKey("hidden_drawer_apps")
        val SHOW_MEDIA_SEEKBAR = booleanPreferencesKey("show_media_seekbar")
        val SHOW_MEDIA_SHUFFLE = booleanPreferencesKey("show_media_shuffle")
        val SHOW_MEDIA_PREVIOUS = booleanPreferencesKey("show_media_previous")
        val SHOW_MEDIA_REWIND10 = booleanPreferencesKey("show_media_rewind10")
        val SHOW_MEDIA_FORWARD10 = booleanPreferencesKey("show_media_forward10")
        val SHOW_MEDIA_NEXT = booleanPreferencesKey("show_media_next")
        val SHOW_MEDIA_REPEAT = booleanPreferencesKey("show_media_repeat")
        val SHOW_MEDIA_EQ = booleanPreferencesKey("show_media_eq")
        val LOCAL_FADE_ON_PLAY_PAUSE = booleanPreferencesKey("local_fade_on_play_pause")
        val LOCAL_CROSSFADE_SECONDS = intPreferencesKey("local_crossfade_seconds")
        val LOCAL_MUSIC_FOLDER_URI = stringPreferencesKey("local_music_folder_uri")
        val PERMISSIONS_ONBOARDING_SHOWN = booleanPreferencesKey("permissions_onboarding_shown")
        val ROUTE_PROVIDER = stringPreferencesKey("route_provider")
        val WEATHER_PROVIDER = stringPreferencesKey("weather_provider")
        val ACTIVE_TRIP = stringPreferencesKey("active_trip")
        val ODOMETER_METERS = doublePreferencesKey("odometer_meters")
        val TRIP_A_METERS = doublePreferencesKey("trip_a_meters")
        val TRIP_A_DURATION_MS = longPreferencesKey("trip_a_duration_ms")
        val TRIP_A_MAX_KMH = intPreferencesKey("trip_a_max_kmh")
        val TRIP_B_METERS = doublePreferencesKey("trip_b_meters")
        val TRIP_B_DURATION_MS = longPreferencesKey("trip_b_duration_ms")
        val TRIP_B_MAX_KMH = intPreferencesKey("trip_b_max_kmh")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launcherDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { raw ->
            ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.DARK
        val dashboardTheme = decodeDashboardTheme(prefs[Keys.DASHBOARD_THEME])
        val unit = prefs[Keys.SPEED_UNIT]?.let { raw ->
            SpeedUnit.entries.firstOrNull { it.name == raw }
        } ?: SpeedUnit.KMH
        val speedometerStyle = decodeSpeedometerStyle(prefs[Keys.SPEEDOMETER_STYLE])
        val speedLimit = (prefs[Keys.SPEED_LIMIT] ?: 0).coerceIn(0, 300)
        val quickApps = decodePackageList(prefs[Keys.QUICK_APPS].orEmpty())
        val customized = prefs[Keys.QUICK_APPS_CUSTOMIZED] ?: false
        val navApp = prefs[Keys.NAVIGATION_APP].orEmpty()
        val defaultMusicApp = prefs[Keys.DEFAULT_MUSIC_APP].orEmpty()
        val eqApp = prefs[Keys.EQ_APP].orEmpty()
        val btPlayerApp = prefs[Keys.BLUETOOTH_PLAYER_APP].orEmpty()
        val fullscreen = prefs[Keys.FULLSCREEN_ENABLED] ?: true
        val railOrder = decodeRailOrder(prefs[Keys.RAIL_BUTTON_ORDER].orEmpty())
        val performanceMode = decodePerformanceMode(prefs[Keys.PERFORMANCE_MODE])
        val hiddenRailButtons = decodeHiddenRailButtons(prefs[Keys.HIDDEN_RAIL_BUTTONS].orEmpty())
        val railPosition = decodeRailPosition(prefs[Keys.RAIL_POSITION])
        val railAlignment = decodeRailAlignment(prefs[Keys.RAIL_ALIGNMENT])
        val visualizerStyle = decodeVisualizerStyle(prefs[Keys.VISUALIZER_STYLE])
        val visualizerIdleMode = prefs[Keys.VISUALIZER_IDLE_MODE] ?: true
        val visualizerIntensity = clampVisualizerIntensity(
            prefs[Keys.VISUALIZER_INTENSITY] ?: DEFAULT_VISUALIZER_INTENSITY,
        )
        val visualizerScale = clampVisualizerScale(
            prefs[Keys.VISUALIZER_SCALE] ?: DEFAULT_VISUALIZER_SCALE,
        )
        val visualizerColorMode = decodeVisualizerColorMode(prefs[Keys.VISUALIZER_COLOR_MODE])
        val visualizerManualColor = prefs[Keys.VISUALIZER_MANUAL_COLOR]
            ?.takeIf { it != 0L }
            ?: DEFAULT_VISUALIZER_MANUAL_COLOR_ARGB
        val nightClockStyle = decodeNightClockStyle(prefs[Keys.NIGHT_CLOCK_STYLE])
        val showClockOnSpeedometer = prefs[Keys.SHOW_CLOCK_ON_SPEEDOMETER] ?: false
        val dashboardClockStyle = decodeNightClockStyle(prefs[Keys.DASHBOARD_CLOCK_STYLE])
        val openNightClockOnStart = prefs[Keys.OPEN_NIGHT_CLOCK_ON_START] ?: false
        val nightClockConfig = decodeNightClockConfig(prefs[Keys.NIGHT_CLOCK_CONFIG_JSON])
        // Unified Shamsi date toggle; fall back to legacy home_shamsi_date if previously enabled.
        val showShamsiDate = prefs[Keys.SHOW_SHAMSI_DATE]
            ?: prefs[Keys.HOME_SHAMSI_DATE]
            ?: false
        val shamsiOnlyDate = prefs[Keys.SHAMSI_ONLY_DATE] ?: false
        val autoSunset = prefs[Keys.AUTO_SUNSET_THEME] ?: false
        val autoShowNav = prefs[Keys.AUTO_SHOW_NAV_CARD] ?: true
        val showMapModule = prefs[Keys.SHOW_MAP_MODULE] ?: false
        val showPhoneNotifications = prefs[Keys.SHOW_PHONE_NOTIFICATIONS] ?: false
        val btAutoPlay = prefs[Keys.BT_AUTO_PLAY] ?: false
        val autoPlayOnStart = prefs[Keys.AUTO_PLAY_ON_START] ?: false
        val autoWakePlayer = prefs[Keys.AUTO_WAKE_PLAYER] ?: true
        val launchOnBoot = prefs[Keys.LAUNCH_ON_BOOT] ?: true
        val keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false
        val speedLimitAlertSound = prefs[Keys.SPEED_LIMIT_ALERT_SOUND] ?: false
        val setupChecklistDismissed = prefs[Keys.SETUP_CHECKLIST_DISMISSED] ?: false
        val use24h = prefs[Keys.USE_24_HOUR_CLOCK] ?: false
        val hiddenDrawerApps = decodePackageList(prefs[Keys.HIDDEN_DRAWER_APPS].orEmpty()).toSet()
        val activeTrip = prefs[Keys.ACTIVE_TRIP]?.let { raw ->
            ActiveTrip.entries.firstOrNull { it.name == raw }
        } ?: ActiveTrip.TRIP_A
        LauncherSettings(
            themeMode = theme,
            dashboardTheme = dashboardTheme,
            speedUnit = unit,
            speedometerStyle = speedometerStyle,
            speedLimitValue = speedLimit,
            quickAppPackages = quickApps,
            hasCustomizedQuickApps = customized,
            navigationAppPackage = navApp,
            defaultMusicAppPackage = defaultMusicApp,
            eqAppId = eqApp,
            bluetoothPlayerAppId = btPlayerApp,
            fullscreenEnabled = fullscreen,
            performanceMode = performanceMode,
            railButtonOrder = railOrder,
            hiddenRailButtons = hiddenRailButtons,
            railPosition = railPosition,
            railAlignment = railAlignment,
            visualizerStyle = visualizerStyle,
            visualizerIdleMode = visualizerIdleMode,
            visualizerIntensity = visualizerIntensity,
            visualizerScale = visualizerScale,
            visualizerColorMode = visualizerColorMode,
            visualizerManualColorArgb = visualizerManualColor,
            nightClockStyle = nightClockStyle,
            showClockOnSpeedometer = showClockOnSpeedometer,
            dashboardClockStyle = dashboardClockStyle,
            openNightClockOnStart = openNightClockOnStart,
            nightClockConfig = nightClockConfig,
            showShamsiDate = showShamsiDate,
            shamsiOnlyDate = shamsiOnlyDate,
            autoSunsetTheme = autoSunset,
            autoShowNavCard = autoShowNav,
            showMapModule = showMapModule,
            showPhoneNotifications = showPhoneNotifications,
            btAutoPlay = btAutoPlay,
            autoPlayOnStart = autoPlayOnStart,
            autoWakePlayer = autoWakePlayer,
            launchOnBoot = launchOnBoot,
            keepScreenOn = keepScreenOn,
            speedLimitAlertSound = speedLimitAlertSound,
            setupChecklistDismissed = setupChecklistDismissed,
            use24HourClock = use24h,
            hiddenDrawerAppIds = hiddenDrawerApps,
            showMediaSeekBar = prefs[Keys.SHOW_MEDIA_SEEKBAR] ?: true,
            showMediaShuffle = prefs[Keys.SHOW_MEDIA_SHUFFLE] ?: true,
            showMediaPrevious = prefs[Keys.SHOW_MEDIA_PREVIOUS] ?: true,
            showMediaRewind10 = prefs[Keys.SHOW_MEDIA_REWIND10] ?: true,
            showMediaForward10 = prefs[Keys.SHOW_MEDIA_FORWARD10] ?: true,
            showMediaNext = prefs[Keys.SHOW_MEDIA_NEXT] ?: true,
            showMediaRepeat = prefs[Keys.SHOW_MEDIA_REPEAT] ?: true,
            showMediaEqButton = prefs[Keys.SHOW_MEDIA_EQ] ?: true,
            localFadeOnPlayPause = prefs[Keys.LOCAL_FADE_ON_PLAY_PAUSE] ?: true,
            localCrossfadeSeconds = com.example.media.LocalMusicConstants.normalizeCrossfadeSeconds(
                prefs[Keys.LOCAL_CROSSFADE_SECONDS] ?: 0,
            ),
            localMusicFolderUri = prefs[Keys.LOCAL_MUSIC_FOLDER_URI].orEmpty(),
            permissionsOnboardingShown = prefs[Keys.PERMISSIONS_ONBOARDING_SHOWN] ?: false,
            routeProvider = RouteProviderOption.fromId(prefs[Keys.ROUTE_PROVIDER]),
            weatherProvider = WeatherProviderOption.fromId(prefs[Keys.WEATHER_PROVIDER]),
            activeTrip = activeTrip,
            odometerMeters = (prefs[Keys.ODOMETER_METERS] ?: 0.0).coerceAtLeast(0.0),
            tripAMeters = (prefs[Keys.TRIP_A_METERS] ?: 0.0).coerceAtLeast(0.0),
            tripADurationMs = (prefs[Keys.TRIP_A_DURATION_MS] ?: 0L).coerceAtLeast(0L),
            tripAMaxKmh = (prefs[Keys.TRIP_A_MAX_KMH] ?: 0).coerceAtLeast(0),
            tripBMeters = (prefs[Keys.TRIP_B_METERS] ?: 0.0).coerceAtLeast(0.0),
            tripBDurationMs = (prefs[Keys.TRIP_B_DURATION_MS] ?: 0L).coerceAtLeast(0L),
            tripBMaxKmh = (prefs[Keys.TRIP_B_MAX_KMH] ?: 0).coerceAtLeast(0),
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setDashboardTheme(theme: DashboardTheme) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.DASHBOARD_THEME] = theme.name
        }
    }

    suspend fun setSpeedUnit(unit: SpeedUnit) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SPEED_UNIT] = unit.name
        }
    }

    suspend fun setSpeedLimitValue(limit: Int) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SPEED_LIMIT] = limit.coerceIn(0, 300)
        }
    }

    suspend fun setQuickAppPackages(packages: List<String>) {
        val cleaned = packages
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.QUICK_APPS] = encodePackageList(cleaned)
            prefs[Keys.QUICK_APPS_CUSTOMIZED] = true
        }
    }

    suspend fun setNavigationAppPackage(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.NAVIGATION_APP] = packageName.trim()
        }
    }

    suspend fun setDefaultMusicAppPackage(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_MUSIC_APP] = packageName.trim()
        }
    }

    suspend fun setEqAppId(appId: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.EQ_APP] = appId.trim()
        }
    }

    suspend fun setBluetoothPlayerAppId(appId: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.BLUETOOTH_PLAYER_APP] = appId.trim()
        }
    }

    suspend fun setFullscreenEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.FULLSCREEN_ENABLED] = enabled
        }
    }

    suspend fun setPerformanceMode(mode: PerformanceMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.PERFORMANCE_MODE] = mode.name
        }
    }

    suspend fun setRailButtonOrder(order: List<RailButtonId>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.RAIL_BUTTON_ORDER] = encodeRailOrder(order)
        }
    }

    suspend fun setHiddenRailButtons(hidden: Set<RailButtonId>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HIDDEN_RAIL_BUTTONS] = encodeHiddenRailButtons(hidden)
        }
    }

    suspend fun setRailPosition(position: RailPosition) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.RAIL_POSITION] = position.name
        }
    }

    suspend fun setRailAlignment(alignment: RailAlignment) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.RAIL_ALIGNMENT] = alignment.name
        }
    }

    suspend fun setVisualizerStyle(style: VisualizerStyle) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.VISUALIZER_STYLE] = style.name
        }
    }

    suspend fun setVisualizerIdleMode(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.VISUALIZER_IDLE_MODE] = enabled
        }
    }

    suspend fun setVisualizerIntensity(intensity: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.VISUALIZER_INTENSITY] = clampVisualizerIntensity(intensity)
        }
    }

    suspend fun setVisualizerScale(scale: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.VISUALIZER_SCALE] = clampVisualizerScale(scale)
        }
    }

    suspend fun setVisualizerColorMode(mode: VisualizerColorMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.VISUALIZER_COLOR_MODE] = mode.name
        }
    }

    suspend fun setVisualizerManualColorArgb(argb: Long) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.VISUALIZER_MANUAL_COLOR] = argb
        }
    }

    suspend fun setNightClockStyle(style: NightClockStyle) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.NIGHT_CLOCK_STYLE] = style.name
        }
    }

    suspend fun setShowClockOnSpeedometer(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_CLOCK_ON_SPEEDOMETER] = enabled
        }
    }

    suspend fun setDashboardClockStyle(style: NightClockStyle) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.DASHBOARD_CLOCK_STYLE] = style.name
        }
    }

    suspend fun setSpeedometerStyle(style: SpeedometerStyle) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SPEEDOMETER_STYLE] = style.name
        }
    }

    suspend fun setOpenNightClockOnStart(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.OPEN_NIGHT_CLOCK_ON_START] = enabled
        }
    }

    suspend fun setNightClockConfig(config: NightClockConfig) {
        val sanitized = config.copy(
            brightnessLevel = NightClockConfig.clampBrightness(config.brightnessLevel),
            idleAutoOpenMinutes = NightClockConfig.normalizeIdleMinutes(config.idleAutoOpenMinutes),
        )
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.NIGHT_CLOCK_CONFIG_JSON] = encodeNightClockConfig(sanitized)
        }
    }

    suspend fun setShowShamsiDate(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_SHAMSI_DATE] = enabled
            prefs[Keys.HOME_SHAMSI_DATE] = enabled
        }
    }

    suspend fun setShamsiOnlyDate(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHAMSI_ONLY_DATE] = enabled
        }
    }

    suspend fun setAutoSunsetTheme(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.AUTO_SUNSET_THEME] = enabled
        }
    }

    suspend fun setAutoShowNavCard(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.AUTO_SHOW_NAV_CARD] = enabled
        }
    }

    suspend fun setShowMapModule(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_MAP_MODULE] = enabled
        }
    }

    suspend fun setShowPhoneNotifications(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_PHONE_NOTIFICATIONS] = enabled
        }
    }

    suspend fun setBtAutoPlay(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.BT_AUTO_PLAY] = enabled
        }
    }

    suspend fun setAutoPlayOnStart(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.AUTO_PLAY_ON_START] = enabled
        }
    }

    suspend fun setAutoWakePlayer(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.AUTO_WAKE_PLAYER] = enabled
        }
    }

    suspend fun setLaunchOnBoot(enabled: Boolean) {
        com.example.system.BootPrefs.setLaunchOnBoot(context, enabled)
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.LAUNCH_ON_BOOT] = enabled
        }
    }

    suspend fun setHiddenDrawerAppIds(ids: Set<String>) {
        val cleaned = ids
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .sorted()
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HIDDEN_DRAWER_APPS] = encodePackageList(cleaned)
        }
    }

    suspend fun setUse24HourClock(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.USE_24_HOUR_CLOCK] = enabled
        }
    }

    suspend fun setShowMediaSeekBar(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_MEDIA_SEEKBAR] = enabled }
    }

    suspend fun setShowMediaShuffle(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_MEDIA_SHUFFLE] = enabled }
    }

    suspend fun setShowMediaPrevious(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_MEDIA_PREVIOUS] = enabled }
    }

    suspend fun setShowMediaRewind10(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_MEDIA_REWIND10] = enabled }
    }

    suspend fun setShowMediaForward10(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_MEDIA_FORWARD10] = enabled }
    }

    suspend fun setShowMediaNext(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_MEDIA_NEXT] = enabled }
    }

    suspend fun setShowMediaRepeat(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_MEDIA_REPEAT] = enabled }
    }

    suspend fun setShowMediaEqButton(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_MEDIA_EQ] = enabled }
    }

    suspend fun setLocalFadeOnPlayPause(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.LOCAL_FADE_ON_PLAY_PAUSE] = enabled }
    }

    suspend fun setLocalCrossfadeSeconds(seconds: Int) {
        val normalized = com.example.media.LocalMusicConstants.normalizeCrossfadeSeconds(seconds)
        context.launcherDataStore.edit { prefs -> prefs[Keys.LOCAL_CROSSFADE_SECONDS] = normalized }
    }

    suspend fun setLocalMusicFolderUri(uriString: String) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.LOCAL_MUSIC_FOLDER_URI] = uriString.trim() }
    }

    suspend fun setPermissionsOnboardingShown(shown: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.PERMISSIONS_ONBOARDING_SHOWN] = shown }
    }

    suspend fun setRouteProvider(provider: RouteProviderOption) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.ROUTE_PROVIDER] = provider.id }
    }

    suspend fun setWeatherProvider(provider: WeatherProviderOption) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.WEATHER_PROVIDER] = provider.id }
    }

    suspend fun setActiveTrip(trip: ActiveTrip) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_TRIP] = trip.name
        }
    }

    suspend fun saveTripStats(
        activeTrip: ActiveTrip,
        odometerMeters: Double,
        tripAMeters: Double,
        tripADurationMs: Long,
        tripAMaxKmh: Int,
        tripBMeters: Double,
        tripBDurationMs: Long,
        tripBMaxKmh: Int,
    ) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_TRIP] = activeTrip.name
            prefs[Keys.ODOMETER_METERS] = odometerMeters.coerceAtLeast(0.0)
            prefs[Keys.TRIP_A_METERS] = tripAMeters.coerceAtLeast(0.0)
            prefs[Keys.TRIP_A_DURATION_MS] = tripADurationMs.coerceAtLeast(0L)
            prefs[Keys.TRIP_A_MAX_KMH] = tripAMaxKmh.coerceAtLeast(0)
            prefs[Keys.TRIP_B_METERS] = tripBMeters.coerceAtLeast(0.0)
            prefs[Keys.TRIP_B_DURATION_MS] = tripBDurationMs.coerceAtLeast(0L)
            prefs[Keys.TRIP_B_MAX_KMH] = tripBMaxKmh.coerceAtLeast(0)
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setSpeedLimitAlertSound(enabled: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.SPEED_LIMIT_ALERT_SOUND] = enabled }
    }

    suspend fun setSetupChecklistDismissed(dismissed: Boolean) {
        context.launcherDataStore.edit { prefs -> prefs[Keys.SETUP_CHECKLIST_DISMISSED] = dismissed }
    }

    suspend fun exportSettingsJson(): String {
        val current = settingsFlow.first()
        return encodeSettingsJson(current)
    }

    suspend fun importSettingsJson(rawJson: String): Boolean {
        val parsed = decodeSettingsJson(rawJson) ?: return false
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = parsed.themeMode.name
            prefs[Keys.DASHBOARD_THEME] = parsed.dashboardTheme.name
            prefs[Keys.SPEED_UNIT] = parsed.speedUnit.name
            prefs[Keys.SPEEDOMETER_STYLE] = parsed.speedometerStyle.name
            prefs[Keys.SPEED_LIMIT] = parsed.speedLimitValue.coerceIn(0, 300)
            prefs[Keys.FULLSCREEN_ENABLED] = parsed.fullscreenEnabled
            prefs[Keys.PERFORMANCE_MODE] = parsed.performanceMode.name
            prefs[Keys.RAIL_BUTTON_ORDER] = encodeRailOrder(parsed.railButtonOrder)
            prefs[Keys.HIDDEN_RAIL_BUTTONS] = encodeHiddenRailButtons(parsed.hiddenRailButtons)
            prefs[Keys.RAIL_POSITION] = parsed.railPosition.name
            prefs[Keys.RAIL_ALIGNMENT] = parsed.railAlignment.name
            prefs[Keys.VISUALIZER_STYLE] = parsed.visualizerStyle.name
            prefs[Keys.VISUALIZER_IDLE_MODE] = parsed.visualizerIdleMode
            prefs[Keys.VISUALIZER_INTENSITY] = clampVisualizerIntensity(parsed.visualizerIntensity)
            prefs[Keys.VISUALIZER_SCALE] = clampVisualizerScale(parsed.visualizerScale)
            prefs[Keys.VISUALIZER_COLOR_MODE] = parsed.visualizerColorMode.name
            prefs[Keys.VISUALIZER_MANUAL_COLOR] = parsed.visualizerManualColorArgb
            prefs[Keys.NIGHT_CLOCK_STYLE] = parsed.nightClockStyle.name
            prefs[Keys.SHOW_CLOCK_ON_SPEEDOMETER] = parsed.showClockOnSpeedometer
            prefs[Keys.DASHBOARD_CLOCK_STYLE] = parsed.dashboardClockStyle.name
            prefs[Keys.OPEN_NIGHT_CLOCK_ON_START] = parsed.openNightClockOnStart
            prefs[Keys.NIGHT_CLOCK_CONFIG_JSON] = encodeNightClockConfig(parsed.nightClockConfig)
            prefs[Keys.SHOW_SHAMSI_DATE] = parsed.showShamsiDate
            prefs[Keys.SHAMSI_ONLY_DATE] = parsed.shamsiOnlyDate
            prefs[Keys.HOME_SHAMSI_DATE] = parsed.showShamsiDate
            prefs[Keys.AUTO_SUNSET_THEME] = parsed.autoSunsetTheme
            prefs[Keys.AUTO_SHOW_NAV_CARD] = parsed.autoShowNavCard
            prefs[Keys.SHOW_MAP_MODULE] = parsed.showMapModule
            prefs[Keys.SHOW_PHONE_NOTIFICATIONS] = parsed.showPhoneNotifications
            prefs[Keys.BT_AUTO_PLAY] = parsed.btAutoPlay
            prefs[Keys.AUTO_PLAY_ON_START] = parsed.autoPlayOnStart
            prefs[Keys.AUTO_WAKE_PLAYER] = parsed.autoWakePlayer
            prefs[Keys.LAUNCH_ON_BOOT] = parsed.launchOnBoot
            prefs[Keys.KEEP_SCREEN_ON] = parsed.keepScreenOn
            prefs[Keys.SPEED_LIMIT_ALERT_SOUND] = parsed.speedLimitAlertSound
            prefs[Keys.USE_24_HOUR_CLOCK] = parsed.use24HourClock
            prefs[Keys.SHOW_MEDIA_SEEKBAR] = parsed.showMediaSeekBar
            prefs[Keys.SHOW_MEDIA_SHUFFLE] = parsed.showMediaShuffle
            prefs[Keys.SHOW_MEDIA_PREVIOUS] = parsed.showMediaPrevious
            prefs[Keys.SHOW_MEDIA_REWIND10] = parsed.showMediaRewind10
            prefs[Keys.SHOW_MEDIA_FORWARD10] = parsed.showMediaForward10
            prefs[Keys.SHOW_MEDIA_NEXT] = parsed.showMediaNext
            prefs[Keys.SHOW_MEDIA_REPEAT] = parsed.showMediaRepeat
            prefs[Keys.SHOW_MEDIA_EQ] = parsed.showMediaEqButton
            prefs[Keys.LOCAL_FADE_ON_PLAY_PAUSE] = parsed.localFadeOnPlayPause
            prefs[Keys.LOCAL_CROSSFADE_SECONDS] =
                com.example.media.LocalMusicConstants.normalizeCrossfadeSeconds(parsed.localCrossfadeSeconds)
            prefs[Keys.ROUTE_PROVIDER] = parsed.routeProvider.id
            prefs[Keys.WEATHER_PROVIDER] = parsed.weatherProvider.id
            prefs[Keys.HIDDEN_DRAWER_APPS] = encodePackageList(parsed.hiddenDrawerAppIds.toList())
        }
        return true
    }

    /**
     * Resets visual and behavioral settings to defaults while preserving lifetime odometer & trips.
     */
    suspend fun resetToDefaults() {
        val d = LauncherSettings()
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = d.themeMode.name
            prefs[Keys.DASHBOARD_THEME] = d.dashboardTheme.name
            prefs[Keys.SPEED_UNIT] = d.speedUnit.name
            prefs[Keys.SPEEDOMETER_STYLE] = d.speedometerStyle.name
            prefs[Keys.SPEED_LIMIT] = d.speedLimitValue
            prefs[Keys.FULLSCREEN_ENABLED] = d.fullscreenEnabled
            prefs[Keys.PERFORMANCE_MODE] = d.performanceMode.name
            prefs[Keys.RAIL_BUTTON_ORDER] = encodeRailOrder(d.railButtonOrder)
            prefs[Keys.HIDDEN_RAIL_BUTTONS] = ""
            prefs[Keys.RAIL_POSITION] = d.railPosition.name
            prefs[Keys.RAIL_ALIGNMENT] = d.railAlignment.name
            prefs[Keys.VISUALIZER_STYLE] = d.visualizerStyle.name
            prefs[Keys.VISUALIZER_IDLE_MODE] = d.visualizerIdleMode
            prefs[Keys.VISUALIZER_INTENSITY] = d.visualizerIntensity
            prefs[Keys.VISUALIZER_SCALE] = d.visualizerScale
            prefs[Keys.VISUALIZER_COLOR_MODE] = d.visualizerColorMode.name
            prefs[Keys.VISUALIZER_MANUAL_COLOR] = d.visualizerManualColorArgb
            prefs[Keys.NIGHT_CLOCK_STYLE] = d.nightClockStyle.name
            prefs[Keys.SHOW_CLOCK_ON_SPEEDOMETER] = d.showClockOnSpeedometer
            prefs[Keys.DASHBOARD_CLOCK_STYLE] = d.dashboardClockStyle.name
            prefs[Keys.OPEN_NIGHT_CLOCK_ON_START] = d.openNightClockOnStart
            prefs[Keys.NIGHT_CLOCK_CONFIG_JSON] = encodeNightClockConfig(d.nightClockConfig)
            prefs[Keys.SHOW_SHAMSI_DATE] = d.showShamsiDate
            prefs[Keys.SHAMSI_ONLY_DATE] = d.shamsiOnlyDate
            prefs[Keys.HOME_SHAMSI_DATE] = d.showShamsiDate
            prefs[Keys.AUTO_SUNSET_THEME] = d.autoSunsetTheme
            prefs[Keys.AUTO_SHOW_NAV_CARD] = d.autoShowNavCard
            prefs[Keys.SHOW_MAP_MODULE] = d.showMapModule
            prefs[Keys.SHOW_PHONE_NOTIFICATIONS] = d.showPhoneNotifications
            prefs[Keys.BT_AUTO_PLAY] = d.btAutoPlay
            prefs[Keys.AUTO_PLAY_ON_START] = d.autoPlayOnStart
            prefs[Keys.AUTO_WAKE_PLAYER] = d.autoWakePlayer
            prefs[Keys.LAUNCH_ON_BOOT] = d.launchOnBoot
            prefs[Keys.KEEP_SCREEN_ON] = d.keepScreenOn
            prefs[Keys.SPEED_LIMIT_ALERT_SOUND] = d.speedLimitAlertSound
            prefs[Keys.SETUP_CHECKLIST_DISMISSED] = false
            prefs[Keys.USE_24_HOUR_CLOCK] = d.use24HourClock
            prefs[Keys.SHOW_MEDIA_SEEKBAR] = true
            prefs[Keys.SHOW_MEDIA_SHUFFLE] = true
            prefs[Keys.SHOW_MEDIA_PREVIOUS] = true
            prefs[Keys.SHOW_MEDIA_REWIND10] = true
            prefs[Keys.SHOW_MEDIA_FORWARD10] = true
            prefs[Keys.SHOW_MEDIA_NEXT] = true
            prefs[Keys.SHOW_MEDIA_REPEAT] = true
            prefs[Keys.SHOW_MEDIA_EQ] = true
            prefs[Keys.LOCAL_FADE_ON_PLAY_PAUSE] = d.localFadeOnPlayPause
            prefs[Keys.LOCAL_CROSSFADE_SECONDS] = d.localCrossfadeSeconds
            prefs[Keys.ROUTE_PROVIDER] = d.routeProvider.id
            prefs[Keys.WEATHER_PROVIDER] = d.weatherProvider.id
            prefs[Keys.HIDDEN_DRAWER_APPS] = ""
        }
    }

    companion object {
        const val MIN_VISUALIZER_INTENSITY = 0.4f
        const val MAX_VISUALIZER_INTENSITY = 1.8f
        const val DEFAULT_VISUALIZER_INTENSITY = 1.15f
        const val MIN_VISUALIZER_SCALE = 0.75f
        const val MAX_VISUALIZER_SCALE = 1.85f
        const val DEFAULT_VISUALIZER_SCALE = 1.25f
        const val DEFAULT_VISUALIZER_MANUAL_COLOR_ARGB = 0xFF00D4FFL

        val VISUALIZER_COLOR_SWATCHES: List<Long> = listOf(
            0xFF00D4FFL, // Electric Cyan
            0xFF38BDF8L, // Sky Blue
            0xFF6366F1L, // Indigo
            0xFFA855F7L, // Violet
            0xFFEC4899L, // Magenta Rose
            0xFFEF4444L, // Sport Red
            0xFFF59E0BL, // Amber Gold
            0xFF10B981L, // Emerald Green
        )

        fun clampVisualizerIntensity(value: Float): Float =
            value.coerceIn(MIN_VISUALIZER_INTENSITY, MAX_VISUALIZER_INTENSITY)

        fun clampVisualizerScale(value: Float): Float =
            value.coerceIn(MIN_VISUALIZER_SCALE, MAX_VISUALIZER_SCALE)

        fun decodeDashboardTheme(raw: String?): DashboardTheme =
            raw?.let { token ->
                DashboardTheme.entries.firstOrNull { it.name == token.trim() }
            } ?: DashboardTheme.CLASSIC

        fun decodeVisualizerStyle(raw: String?): VisualizerStyle =
            raw?.let { token ->
                VisualizerStyle.entries.firstOrNull { it.name == token.trim() }
            } ?: VisualizerStyle.SILK_WAVES

        fun decodeVisualizerColorMode(raw: String?): VisualizerColorMode =
            raw?.let { token ->
                VisualizerColorMode.entries.firstOrNull { it.name == token.trim() }
            } ?: VisualizerColorMode.AUTO

        fun decodeNightClockStyle(raw: String?): NightClockStyle =
            raw?.let { token ->
                NightClockStyle.entries.firstOrNull { it.name == token.trim() }
            } ?: NightClockStyle.DIGITAL_CLEAN

        fun decodeNightClockTint(raw: String?): NightClockTint =
            raw?.let { token ->
                NightClockTint.entries.firstOrNull { it.name == token.trim() }
            } ?: NightClockTint.DEFAULT

        fun encodeNightClockConfig(c: NightClockConfig): String = JSONObject().apply {
            put("showDate", c.showDate)
            put("showSeconds", c.showSeconds)
            put("showSpeed", c.showSpeed)
            put("showSpeedLimitAlert", c.showSpeedLimitAlert)
            put("showWeather", c.showWeather)
            put("showLocation", c.showLocation)
            put("showCompassHeading", c.showCompassHeading)
            put("showTripInfo", c.showTripInfo)
            put("showStatusDots", c.showStatusDots)
            put("showMediaPanel", c.showMediaPanel)
            put("showTurnByTurnPanel", c.showTurnByTurnPanel)
            put("autoFadeHint", c.autoFadeHint)
            put("hudMirror", c.hudMirror)
            put("pixelShiftEnabled", c.pixelShiftEnabled)
            put("doubleTapToExit", c.doubleTapToExit)
            put("useCustomBrightness", c.useCustomBrightness)
            put("brightnessLevel", NightClockConfig.clampBrightness(c.brightnessLevel).toDouble())
            put("tintMode", c.tintMode.name)
            put("idleAutoOpenMinutes", NightClockConfig.normalizeIdleMinutes(c.idleAutoOpenMinutes))
            put("autoOpenAtSunset", c.autoOpenAtSunset)
        }.toString()

        fun decodeNightClockConfig(raw: String?): NightClockConfig {
            if (raw.isNullOrBlank()) return NightClockConfig()
            val d = NightClockConfig()
            return runCatching {
                val obj = JSONObject(raw)
                NightClockConfig(
                    showDate = obj.optBoolean("showDate", d.showDate),
                    showSeconds = obj.optBoolean("showSeconds", d.showSeconds),
                    showSpeed = obj.optBoolean("showSpeed", d.showSpeed),
                    showSpeedLimitAlert = obj.optBoolean("showSpeedLimitAlert", d.showSpeedLimitAlert),
                    showWeather = obj.optBoolean("showWeather", d.showWeather),
                    showLocation = obj.optBoolean("showLocation", d.showLocation),
                    showCompassHeading = obj.optBoolean("showCompassHeading", d.showCompassHeading),
                    showTripInfo = obj.optBoolean("showTripInfo", d.showTripInfo),
                    showStatusDots = obj.optBoolean("showStatusDots", d.showStatusDots),
                    showMediaPanel = obj.optBoolean("showMediaPanel", d.showMediaPanel),
                    showTurnByTurnPanel = obj.optBoolean("showTurnByTurnPanel", d.showTurnByTurnPanel),
                    autoFadeHint = obj.optBoolean("autoFadeHint", d.autoFadeHint),
                    hudMirror = obj.optBoolean("hudMirror", d.hudMirror),
                    pixelShiftEnabled = obj.optBoolean("pixelShiftEnabled", d.pixelShiftEnabled),
                    doubleTapToExit = obj.optBoolean("doubleTapToExit", d.doubleTapToExit),
                    useCustomBrightness = obj.optBoolean("useCustomBrightness", d.useCustomBrightness),
                    brightnessLevel = NightClockConfig.clampBrightness(
                        obj.optDouble("brightnessLevel", d.brightnessLevel.toDouble()).toFloat(),
                    ),
                    tintMode = decodeNightClockTint(obj.optString("tintMode")),
                    idleAutoOpenMinutes = NightClockConfig.normalizeIdleMinutes(
                        obj.optInt("idleAutoOpenMinutes", d.idleAutoOpenMinutes),
                    ),
                    autoOpenAtSunset = obj.optBoolean("autoOpenAtSunset", d.autoOpenAtSunset),
                )
            }.getOrDefault(d)
        }

        fun decodeSpeedometerStyle(raw: String?): SpeedometerStyle =
            raw?.let { token ->
                SpeedometerStyle.entries.firstOrNull { it.name == token.trim() }
            } ?: SpeedometerStyle.ARC_CLASSIC

        fun decodeRailPosition(raw: String?): RailPosition =
            raw?.let { token ->
                RailPosition.entries.firstOrNull { it.name == token.trim() }
            } ?: RailPosition.LEFT

        fun decodeRailAlignment(raw: String?): RailAlignment =
            raw?.let { token ->
                RailAlignment.entries.firstOrNull { it.name == token.trim() }
            } ?: RailAlignment.CENTER

        fun decodePerformanceMode(raw: String?): PerformanceMode =
            raw?.let { token ->
                PerformanceMode.entries.firstOrNull { it.name == token.trim() }
            } ?: PerformanceMode.AUTO
        fun encodePackageList(packages: List<String>): String =
            packages
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(separator = ",")

        fun decodePackageList(raw: String): List<String> =
            if (raw.isBlank()) {
                emptyList()
            } else {
                raw.split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
            }

        fun normalizeRailOrder(order: List<RailButtonId>): List<RailButtonId> {
            val result = order.distinct().toMutableList()
            for (button in RailButtonId.DEFAULT_ORDER) {
                if (button !in result) {
                    result.add(button)
                }
            }
            return result
        }

        fun encodeRailOrder(order: List<RailButtonId>): String =
            normalizeRailOrder(order).joinToString(separator = ",") { it.name }

        fun decodeRailOrder(raw: String): List<RailButtonId> {
            if (raw.isBlank()) return RailButtonId.DEFAULT_ORDER
            val parsed = raw.split(',')
                .mapNotNull { token ->
                    val cleaned = token.trim()
                    RailButtonId.entries.firstOrNull { it.name == cleaned }
                }
            return normalizeRailOrder(parsed)
        }

        fun encodeHiddenRailButtons(hidden: Set<RailButtonId>): String =
            hidden
                .filterNot { it == RailButtonId.SETTINGS }
                .sortedBy { it.ordinal }
                .joinToString(separator = ",") { it.name }

        fun decodeHiddenRailButtons(raw: String): Set<RailButtonId> {
            if (raw.isBlank()) return emptySet()
            return raw.split(',')
                .mapNotNull { token ->
                    val cleaned = token.trim()
                    RailButtonId.entries.firstOrNull { it.name == cleaned && it != RailButtonId.SETTINGS }
                }
                .toSet()
        }

        fun encodeSettingsJson(s: LauncherSettings): String = JSONObject().apply {
            put("schema", 1)
            put("themeMode", s.themeMode.name)
            put("dashboardTheme", s.dashboardTheme.name)
            put("speedUnit", s.speedUnit.name)
            put("speedometerStyle", s.speedometerStyle.name)
            put("speedLimitValue", s.speedLimitValue)
            put("fullscreenEnabled", s.fullscreenEnabled)
            put("performanceMode", s.performanceMode.name)
            put("railButtonOrder", encodeRailOrder(s.railButtonOrder))
            put("hiddenRailButtons", encodeHiddenRailButtons(s.hiddenRailButtons))
            put("railPosition", s.railPosition.name)
            put("railAlignment", s.railAlignment.name)
            put("visualizerStyle", s.visualizerStyle.name)
            put("visualizerIdleMode", s.visualizerIdleMode)
            put("visualizerIntensity", s.visualizerIntensity.toDouble())
            put("visualizerScale", s.visualizerScale.toDouble())
            put("visualizerColorMode", s.visualizerColorMode.name)
            put("visualizerManualColorArgb", s.visualizerManualColorArgb)
            put("nightClockStyle", s.nightClockStyle.name)
            put("showClockOnSpeedometer", s.showClockOnSpeedometer)
            put("dashboardClockStyle", s.dashboardClockStyle.name)
            put("openNightClockOnStart", s.openNightClockOnStart)
            put("nightClockConfig", JSONObject(encodeNightClockConfig(s.nightClockConfig)))
            put("showShamsiDate", s.showShamsiDate)
            put("shamsiOnlyDate", s.shamsiOnlyDate)
            put("autoSunsetTheme", s.autoSunsetTheme)
            put("autoShowNavCard", s.autoShowNavCard)
            put("showMapModule", s.showMapModule)
            put("showPhoneNotifications", s.showPhoneNotifications)
            put("btAutoPlay", s.btAutoPlay)
            put("autoPlayOnStart", s.autoPlayOnStart)
            put("autoWakePlayer", s.autoWakePlayer)
            put("launchOnBoot", s.launchOnBoot)
            put("keepScreenOn", s.keepScreenOn)
            put("speedLimitAlertSound", s.speedLimitAlertSound)
            put("use24HourClock", s.use24HourClock)
            put("hiddenDrawerAppIds", encodePackageList(s.hiddenDrawerAppIds.toList()))
            put("showMediaSeekBar", s.showMediaSeekBar)
            put("showMediaShuffle", s.showMediaShuffle)
            put("showMediaPrevious", s.showMediaPrevious)
            put("showMediaRewind10", s.showMediaRewind10)
            put("showMediaForward10", s.showMediaForward10)
            put("showMediaNext", s.showMediaNext)
            put("showMediaRepeat", s.showMediaRepeat)
            put("showMediaEqButton", s.showMediaEqButton)
            put("localFadeOnPlayPause", s.localFadeOnPlayPause)
            put("localCrossfadeSeconds", s.localCrossfadeSeconds)
            put("routeProvider", s.routeProvider.id)
            put("weatherProvider", s.weatherProvider.id)
        }.toString(2)

        fun decodeSettingsJson(rawJson: String): LauncherSettings? {
            if (rawJson.isBlank()) return null
            return runCatching {
                val obj = JSONObject(rawJson)
                if (!obj.has("dashboardTheme") && !obj.has("themeMode")) return@runCatching null
                val d = LauncherSettings()
                val theme = obj.optString("themeMode").let { raw ->
                    ThemeMode.entries.firstOrNull { it.name == raw }
                } ?: d.themeMode
                val unit = obj.optString("speedUnit").let { raw ->
                    SpeedUnit.entries.firstOrNull { it.name == raw }
                } ?: d.speedUnit
                LauncherSettings(
                    themeMode = theme,
                    dashboardTheme = decodeDashboardTheme(obj.optString("dashboardTheme")),
                    speedUnit = unit,
                    speedometerStyle = decodeSpeedometerStyle(obj.optString("speedometerStyle")),
                    speedLimitValue = obj.optInt("speedLimitValue", d.speedLimitValue).coerceIn(0, 300),
                    fullscreenEnabled = obj.optBoolean("fullscreenEnabled", d.fullscreenEnabled),
                    performanceMode = decodePerformanceMode(obj.optString("performanceMode")),
                    railButtonOrder = decodeRailOrder(obj.optString("railButtonOrder")),
                    hiddenRailButtons = decodeHiddenRailButtons(obj.optString("hiddenRailButtons")),
                    railPosition = decodeRailPosition(obj.optString("railPosition")),
                    railAlignment = decodeRailAlignment(obj.optString("railAlignment")),
                    visualizerStyle = decodeVisualizerStyle(obj.optString("visualizerStyle")),
                    visualizerIdleMode = obj.optBoolean("visualizerIdleMode", d.visualizerIdleMode),
                    visualizerIntensity = clampVisualizerIntensity(
                        obj.optDouble("visualizerIntensity", d.visualizerIntensity.toDouble()).toFloat(),
                    ),
                    visualizerScale = clampVisualizerScale(
                        obj.optDouble("visualizerScale", d.visualizerScale.toDouble()).toFloat(),
                    ),
                    visualizerColorMode = decodeVisualizerColorMode(obj.optString("visualizerColorMode")),
                    visualizerManualColorArgb = obj.optLong("visualizerManualColorArgb", d.visualizerManualColorArgb)
                        .takeIf { it != 0L } ?: d.visualizerManualColorArgb,
                    nightClockStyle = decodeNightClockStyle(obj.optString("nightClockStyle")),
                    showClockOnSpeedometer = obj.optBoolean("showClockOnSpeedometer", d.showClockOnSpeedometer),
                    dashboardClockStyle = decodeNightClockStyle(obj.optString("dashboardClockStyle")),
                    openNightClockOnStart = obj.optBoolean("openNightClockOnStart", d.openNightClockOnStart),
                    nightClockConfig = obj.optJSONObject("nightClockConfig")
                        ?.let { decodeNightClockConfig(it.toString()) }
                        ?: decodeNightClockConfig(obj.optString("nightClockConfig")),
                    showShamsiDate = obj.optBoolean("showShamsiDate", obj.optBoolean("homeShamsiDate", d.showShamsiDate)),
                    shamsiOnlyDate = obj.optBoolean("shamsiOnlyDate", d.shamsiOnlyDate),
                    autoSunsetTheme = obj.optBoolean("autoSunsetTheme", d.autoSunsetTheme),
                    autoShowNavCard = obj.optBoolean("autoShowNavCard", d.autoShowNavCard),
                    showMapModule = obj.optBoolean("showMapModule", d.showMapModule),
                    showPhoneNotifications = obj.optBoolean("showPhoneNotifications", d.showPhoneNotifications),
                    btAutoPlay = obj.optBoolean("btAutoPlay", d.btAutoPlay),
                    autoPlayOnStart = obj.optBoolean("autoPlayOnStart", d.autoPlayOnStart),
                    autoWakePlayer = obj.optBoolean("autoWakePlayer", d.autoWakePlayer),
                    launchOnBoot = obj.optBoolean("launchOnBoot", d.launchOnBoot),
                    keepScreenOn = obj.optBoolean("keepScreenOn", d.keepScreenOn),
                    speedLimitAlertSound = obj.optBoolean("speedLimitAlertSound", d.speedLimitAlertSound),
                    use24HourClock = obj.optBoolean("use24HourClock", d.use24HourClock),
                    hiddenDrawerAppIds = decodePackageList(obj.optString("hiddenDrawerAppIds")).toSet(),
                    showMediaSeekBar = obj.optBoolean("showMediaSeekBar", true),
                    showMediaShuffle = obj.optBoolean("showMediaShuffle", true),
                    showMediaPrevious = obj.optBoolean("showMediaPrevious", true),
                    showMediaRewind10 = obj.optBoolean("showMediaRewind10", true),
                    showMediaForward10 = obj.optBoolean("showMediaForward10", true),
                    showMediaNext = obj.optBoolean("showMediaNext", true),
                    showMediaRepeat = obj.optBoolean("showMediaRepeat", true),
                    showMediaEqButton = obj.optBoolean("showMediaEqButton", true),
                    localFadeOnPlayPause = obj.optBoolean("localFadeOnPlayPause", d.localFadeOnPlayPause),
                    localCrossfadeSeconds = com.example.media.LocalMusicConstants.normalizeCrossfadeSeconds(
                        obj.optInt("localCrossfadeSeconds", d.localCrossfadeSeconds),
                    ),
                    routeProvider = RouteProviderOption.fromId(obj.optString("routeProvider")),
                    weatherProvider = WeatherProviderOption.fromId(obj.optString("weatherProvider")),
                )
            }.getOrNull()
        }
    }
}
