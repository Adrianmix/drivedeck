package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.util.Locale

data class AboutDeviceSnapshot(
    val deviceModel: String,
    val androidVersion: String,
    val apiLevel: Int,
    val screenResolution: String,
    val totalRamGb: String,
)

object AboutDeviceInfo {
    fun read(context: Context): AboutDeviceSnapshot {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
        val model = Build.MODEL.orEmpty().trim()
        val deviceModel = when {
            model.isBlank() -> manufacturer.ifBlank { "Android Device" }
            manufacturer.isBlank() || model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model"
        }
        val dm = context.resources.displayMetrics
        val resolution = "${dm.widthPixels} × ${dm.heightPixels}"
        val ramGb = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val bytes = memInfo.totalMem
            if (bytes > 0L) {
                val gb = bytes / (1024.0 * 1024.0 * 1024.0)
                String.format(Locale.US, "%.1f GB", gb)
            } else {
                "Unknown"
            }
        }.getOrDefault("Unknown")

        return AboutDeviceSnapshot(
            deviceModel = deviceModel,
            androidVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { "Unknown" },
            apiLevel = Build.VERSION.SDK_INT,
            screenResolution = resolution,
            totalRamGb = ramGb,
        )
    }

    fun formatDebugReport(
        appVersion: String,
        versionCode: Int,
        device: AboutDeviceSnapshot,
        themeName: String,
        speedUnitLabel: String,
        notificationSyncActive: Boolean,
    ): String = buildString {
        appendLine("DriveDeck v$appVersion (Build $versionCode)")
        appendLine("Device: ${device.deviceModel}")
        appendLine("Android: ${device.androidVersion} (API ${device.apiLevel})")
        appendLine("Display: ${device.screenResolution}")
        appendLine("RAM: ${device.totalRamGb}")
        appendLine("Theme: $themeName")
        appendLine("Units: $speedUnitLabel")
        appendLine("Notification Sync: ${if (notificationSyncActive) "Active" else "Off"}")
    }.trim()
}
