package com.example

import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
import com.example.data.NightClockStyle
import com.example.system.ShamsiDate
import com.example.ui.components.nextDashboardClockStyle
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DashboardClockTest {

    @Test
    fun dashboardClockStylePersistsIndependentlyFromNightClockStyle() {
        val original = LauncherSettings(
            nightClockStyle = NightClockStyle.NIGHT_RED,
            showClockOnSpeedometer = true,
            dashboardClockStyle = NightClockStyle.FLIP_RETRO,
            showShamsiDate = true,
            shamsiOnlyDate = true,
        )
        val encoded = LauncherPreferences.encodeSettingsJson(original)
        val decoded = LauncherPreferences.decodeSettingsJson(encoded)
        assertNotNull(decoded)
        assertEquals(NightClockStyle.NIGHT_RED, decoded!!.nightClockStyle)
        assertTrue(decoded.showClockOnSpeedometer)
        assertEquals(NightClockStyle.FLIP_RETRO, decoded.dashboardClockStyle)
        assertTrue(decoded.showShamsiDate)
        assertTrue(decoded.shamsiOnlyDate)
    }

    @Test
    fun legacyBackupJsonDefaultsDashboardClockModeAndShamsiOnlyOff() {
        val legacy = """{"dashboardTheme":"CLASSIC","nightClockStyle":"ANALOG_CHRONO"}"""
        val decoded = LauncherPreferences.decodeSettingsJson(legacy)
        assertNotNull(decoded)
        assertFalse(decoded!!.showClockOnSpeedometer)
        assertFalse(decoded.shamsiOnlyDate)
        assertEquals(NightClockStyle.ANALOG_CHRONO, decoded.nightClockStyle)
        assertEquals(NightClockStyle.DIGITAL_CLEAN, decoded.dashboardClockStyle)
    }

    @Test
    fun shamsiDateReturnsExpectedPersianWeekday() {
        val thursday = ShamsiDate.fromGregorian(2026, 12, 31, DayOfWeek.THURSDAY)
        assertEquals("پنجشنبه", thursday.weekdayPersian())
        assertEquals("10 دی 1405", thursday.formatCompactPersian())
    }

    @Test
    fun nextDashboardClockStyleCyclesThroughAllFacesAndWraps() {
        var current = NightClockStyle.entries.first()
        val seen = mutableListOf(current)
        repeat(NightClockStyle.entries.size - 1) {
            current = nextDashboardClockStyle(current)
            seen.add(current)
        }
        assertEquals(NightClockStyle.entries, seen)
        assertEquals(NightClockStyle.entries.first(), nextDashboardClockStyle(current))
    }
}
