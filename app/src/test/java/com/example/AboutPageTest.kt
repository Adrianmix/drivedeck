package com.example

import com.example.system.AboutDeviceInfo
import com.example.system.AboutDeviceSnapshot
import com.example.system.AppUpdateChecker
import com.example.system.AppUpdateStatus
import com.example.ui.components.generateQrCodeBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AboutPageTest {

    @Test
    fun versionComparisonHandlesPrefixesAndPatchSegments() {
        assertTrue(AppUpdateChecker.compareVersions("3.41", "3.42") < 0)
        assertTrue(AppUpdateChecker.compareVersions("3.41", "v3.42.1") < 0)
        assertEquals(0, AppUpdateChecker.compareVersions("3.42", "v3.42.0"))
        assertTrue(AppUpdateChecker.compareVersions("3.43", "3.42") > 0)
        assertTrue(AppUpdateChecker.compareVersions("3.9", "3.10") < 0)
    }

    @Test
    fun parseReleaseResponseDetectsUpdateAndUpToDate() {
        val newerJson = """
            {"tag_name":"v3.50","html_url":"https://github.com/Adrianmix/drivedeck/releases/tag/v3.50","body":"Bug fixes"}
        """.trimIndent()
        val update = AppUpdateChecker.parseReleaseResponse(newerJson, "3.42")
        assertTrue(update is AppUpdateStatus.UpdateAvailable)
        val avail = update as AppUpdateStatus.UpdateAvailable
        assertEquals("3.50", avail.latestVersion)
        assertEquals("https://github.com/Adrianmix/drivedeck/releases/tag/v3.50", avail.releaseUrl)

        val sameJson = """{"tag_name":"v3.42","html_url":"https://example.com","body":""}"""
        val same = AppUpdateChecker.parseReleaseResponse(sameJson, "3.42")
        assertTrue(same is AppUpdateStatus.UpToDate)
    }

    @Test
    fun debugReportIncludesKeyDeviceAndAppFields() {
        val snapshot = AboutDeviceSnapshot(
            deviceModel = "AC8257 Head Unit",
            androidVersion = "12",
            apiLevel = 31,
            screenResolution = "1280 × 720",
            totalRamGb = "4.0 GB",
        )
        val report = AboutDeviceInfo.formatDebugReport(
            appVersion = "3.42",
            versionCode = 54,
            device = snapshot,
            themeName = "Classic",
            speedUnitLabel = "km/h",
            notificationSyncActive = true,
        )
        assertTrue(report.contains("DriveDeck v3.42 (Build 54)"))
        assertTrue(report.contains("AC8257 Head Unit"))
        assertTrue(report.contains("1280 × 720"))
        assertTrue(report.contains("4.0 GB"))
        assertTrue(report.contains("Active"))
    }

    @Test
    fun qrCodeBitmapGeneratesSuccessfully() {
        val bitmap = generateQrCodeBitmap("https://github.com/Adrianmix/drivedeck", sizePx = 256)
        assertNotNull(bitmap)
        assertEquals(256, bitmap!!.width)
        assertEquals(256, bitmap.height)
    }
}
