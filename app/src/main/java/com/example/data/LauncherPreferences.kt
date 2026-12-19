package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
    APPS,
    SETTINGS,
    HOME,
    NAVIGATION,
    PHONE,
    VOLUME;

    companion object {
        val DEFAULT_ORDER: List<RailButtonId> = listOf(
            APPS,
            SETTINGS,
            HOME,
            NAVIGATION,
            PHONE,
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
    val fullscreenEnabled: Boolean = true,
    val railButtonOrder: List<RailButtonId> = RailButtonId.DEFAULT_ORDER,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.SILK_WAVES,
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
        val FULLSCREEN_ENABLED = booleanPreferencesKey("fullscreen_enabled")
        val RAIL_BUTTON_ORDER = stringPreferencesKey("rail_button_order")
        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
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
        val fullscreen = prefs[Keys.FULLSCREEN_ENABLED] ?: true
        val railOrder = decodeRailOrder(prefs[Keys.RAIL_BUTTON_ORDER].orEmpty())
        val visualizerStyle = decodeVisualizerStyle(prefs[Keys.VISUALIZER_STYLE])
        LauncherSettings(
            themeMode = theme,
            dashboardTheme = dashboardTheme,
            speedUnit = unit,
            speedLimitValue = speedLimit,
            quickAppPackages = quickApps,
            hasCustomizedQuickApps = customized,
            navigationAppPackage = navApp,
            fullscreenEnabled = fullscreen,
            railButtonOrder = railOrder,
            visualizerStyle = visualizerStyle,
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

    suspend fun setVisualizerStyle(style: VisualizerStyle) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.VISUALIZER_STYLE] = style.name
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
    }
}
