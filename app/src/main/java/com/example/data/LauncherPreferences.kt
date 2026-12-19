package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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

enum class DashboardTheme {
    CLASSIC,
    PERFORMANCE,
    EMERALD_EV,
    AMBER_RETRO,
    POLESTAR,
}

enum class SpeedUnit {
    KMH,
    MPH,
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
    DUAL_PULSE;

    val isCircularArtwork: Boolean
        get() = this != AMBIENT_GLOW
}

enum class RailButtonId {
    NIGHT_CLOCK,
    APPS,
    SETTINGS,
    HOME,
    NAVIGATION,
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
            PHONE,
            BLUETOOTH_PLAYER,
            VOLUME,
        )
    }
}

data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dashboardTheme: DashboardTheme = DashboardTheme.CLASSIC,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val speedLimitValue: Int = 0,
    val quickAppPackages: List<String> = emptyList(),
    val hasCustomizedQuickApps: Boolean = false,
    val navigationAppPackage: String = "",
    val defaultMusicAppPackage: String = "",
    val eqAppId: String = "",
    val bluetoothPlayerAppId: String = "",
    val fullscreenEnabled: Boolean = true,
    val railButtonOrder: List<RailButtonId> = RailButtonId.DEFAULT_ORDER,
    val hiddenRailButtons: Set<RailButtonId> = emptySet(),
    val visualizerStyle: VisualizerStyle = VisualizerStyle.SILK_WAVES,
    val autoSunsetTheme: Boolean = false,
    val autoShowNavCard: Boolean = true,
    val btAutoPlay: Boolean = false,
    val autoPlayOnStart: Boolean = false,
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
        val SPEED_LIMIT = intPreferencesKey("speed_limit_value")
        val QUICK_APPS = stringPreferencesKey("quick_apps_packages")
        val QUICK_APPS_CUSTOMIZED = booleanPreferencesKey("quick_apps_customized")
        val NAVIGATION_APP = stringPreferencesKey("navigation_app_package")
        val DEFAULT_MUSIC_APP = stringPreferencesKey("default_music_app_package")
        val EQ_APP = stringPreferencesKey("eq_app_id")
        val BLUETOOTH_PLAYER_APP = stringPreferencesKey("bluetooth_player_app_id")
        val FULLSCREEN_ENABLED = booleanPreferencesKey("fullscreen_enabled")
        val RAIL_BUTTON_ORDER = stringPreferencesKey("rail_button_order")
        val HIDDEN_RAIL_BUTTONS = stringPreferencesKey("hidden_rail_buttons")
        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
        val AUTO_SUNSET_THEME = booleanPreferencesKey("auto_sunset_theme")
        val AUTO_SHOW_NAV_CARD = booleanPreferencesKey("auto_show_nav_card")
        val BT_AUTO_PLAY = booleanPreferencesKey("bt_auto_play")
        val AUTO_PLAY_ON_START = booleanPreferencesKey("auto_play_on_start")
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
        } ?: ThemeMode.SYSTEM
        val dashboardTheme = decodeDashboardTheme(prefs[Keys.DASHBOARD_THEME])
        val unit = prefs[Keys.SPEED_UNIT]?.let { raw ->
            SpeedUnit.entries.firstOrNull { it.name == raw }
        } ?: SpeedUnit.KMH
        val speedLimit = (prefs[Keys.SPEED_LIMIT] ?: 0).coerceIn(0, 300)
        val quickApps = decodePackageList(prefs[Keys.QUICK_APPS].orEmpty())
        val customized = prefs[Keys.QUICK_APPS_CUSTOMIZED] ?: false
        val navApp = prefs[Keys.NAVIGATION_APP].orEmpty()
        val defaultMusicApp = prefs[Keys.DEFAULT_MUSIC_APP].orEmpty()
        val eqApp = prefs[Keys.EQ_APP].orEmpty()
        val btPlayerApp = prefs[Keys.BLUETOOTH_PLAYER_APP].orEmpty()
        val fullscreen = prefs[Keys.FULLSCREEN_ENABLED] ?: true
        val railOrder = decodeRailOrder(prefs[Keys.RAIL_BUTTON_ORDER].orEmpty())
        val hiddenRailButtons = decodeHiddenRailButtons(prefs[Keys.HIDDEN_RAIL_BUTTONS].orEmpty())
        val visualizerStyle = decodeVisualizerStyle(prefs[Keys.VISUALIZER_STYLE])
        val autoSunset = prefs[Keys.AUTO_SUNSET_THEME] ?: false
        val autoShowNav = prefs[Keys.AUTO_SHOW_NAV_CARD] ?: true
        val btAutoPlay = prefs[Keys.BT_AUTO_PLAY] ?: false
        val autoPlayOnStart = prefs[Keys.AUTO_PLAY_ON_START] ?: false
        val use24h = prefs[Keys.USE_24_HOUR_CLOCK] ?: false
        val hiddenDrawerApps = decodePackageList(prefs[Keys.HIDDEN_DRAWER_APPS].orEmpty()).toSet()
        val activeTrip = prefs[Keys.ACTIVE_TRIP]?.let { raw ->
            ActiveTrip.entries.firstOrNull { it.name == raw }
        } ?: ActiveTrip.TRIP_A
        LauncherSettings(
            themeMode = theme,
            dashboardTheme = dashboardTheme,
            speedUnit = unit,
            speedLimitValue = speedLimit,
            quickAppPackages = quickApps,
            hasCustomizedQuickApps = customized,
            navigationAppPackage = navApp,
            defaultMusicAppPackage = defaultMusicApp,
            eqAppId = eqApp,
            bluetoothPlayerAppId = btPlayerApp,
            fullscreenEnabled = fullscreen,
            railButtonOrder = railOrder,
            hiddenRailButtons = hiddenRailButtons,
            visualizerStyle = visualizerStyle,
            autoSunsetTheme = autoSunset,
            autoShowNavCard = autoShowNav,
            btAutoPlay = btAutoPlay,
            autoPlayOnStart = autoPlayOnStart,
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

    suspend fun setVisualizerStyle(style: VisualizerStyle) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.VISUALIZER_STYLE] = style.name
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

    companion object {
        fun decodeDashboardTheme(raw: String?): DashboardTheme =
            raw?.let { token ->
                DashboardTheme.entries.firstOrNull { it.name == token.trim() }
            } ?: DashboardTheme.CLASSIC

        fun decodeVisualizerStyle(raw: String?): VisualizerStyle =
            raw?.let { token ->
                VisualizerStyle.entries.firstOrNull { it.name == token.trim() }
            } ?: VisualizerStyle.SILK_WAVES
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
    }
}
