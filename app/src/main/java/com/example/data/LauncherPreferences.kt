package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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

enum class SpeedUnit {
    KMH,
    MPH,
}

data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
)

class LauncherPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launcherDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { raw ->
            ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.SYSTEM
        val unit = prefs[Keys.SPEED_UNIT]?.let { raw ->
            SpeedUnit.entries.firstOrNull { it.name == raw }
        } ?: SpeedUnit.KMH
        LauncherSettings(themeMode = theme, speedUnit = unit)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setSpeedUnit(unit: SpeedUnit) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SPEED_UNIT] = unit.name
        }
    }
}
