package com.example.system

import androidx.compose.runtime.Immutable
import com.example.media.MediaDiagnosticsState
import com.example.media.formatMediaDiagnosticsReport
import java.util.Locale

@Immutable
data class SystemDiagnosticsState(
    val manufacturer: String = "",
    val model: String = "",
    val device: String = "",
    val androidRelease: String = "",
    val sdkInt: Int = 0,
    val totalRamMb: Long = 0L,
    val availableRamMb: Long = 0L,
    val isLowRamFlag: Boolean = false,
    val isLowRamDetected: Boolean = false,
    val performanceModeSetting: String = "AUTO",
    val isPerformanceModeActive: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val hasBluetoothPermission: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val isBatteryUnrestricted: Boolean = false,
    val isDefaultHomeApp: Boolean = false,
    val launchOnBootEnabled: Boolean = false,
    val autoWakePlayerEnabled: Boolean = false,
    val lastKnownMediaPackage: String = "",
    val legacyNotificationActive: Boolean = false,
    val legacyNotificationSummary: String = "",
    val legacyBroadcastActive: Boolean = false,
    val legacyBroadcastSummary: String = "",
    val networkStatusLabel: String = "Offline",
    val networkTypeLabel: String = "None",
    val gpsStatusLabel: String = "Searching",
    val hasGpsFix: Boolean = false,
    val gpsProvider: String = "",
    val gpsAccuracyMeters: Float? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val speedKmh: Int = 0,
    val weatherStatusLabel: String = "Idle",
    val weatherProvider: String = "",
    val weatherLocation: String = "",
    val weatherLastUpdatedMs: Long = 0L,
    val mapModuleEnabled: Boolean = false,
    val mapTileSource: String = "Idle",
    val mapTileCacheCount: Int = 0,
    val mapTileCacheBytes: Long = 0L,
    val mapMemoryTileLimit: Int = 0,
    val mapLastRouteDiagnostic: String = "",
    val selectedRouteProvider: RouteProviderOption = RouteProviderOption.AUTO,
    val selectedWeatherProvider: WeatherProviderOption = WeatherProviderOption.AUTO,
    val activeRouteProvider: String = "",
    val serviceHealth: ServiceHealthState = ServiceHealthState(),
    val offlineCityCount: Int = 0,
    val offlineWeatherHours: Int = 0,
    val autoCachedStreetCount: Int = 0,
    val lastCheckedTimeMs: Long = 0L,
)

internal fun formatFullDiagnosticsReport(
    system: SystemDiagnosticsState,
    media: MediaDiagnosticsState,
    visualizerStatus: String,
    appVersion: String,
    buildNumber: Int,
    nowMs: Long = System.currentTimeMillis(),
): String = buildString {
    appendLine("DriveDeck Full Diagnostics v$appVersion (Build $buildNumber)")
    appendLine("--- Device & Performance ---")
    val deviceLabel = listOf(system.manufacturer, system.model)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "Unknown" }
    appendLine("Device: $deviceLabel${if (system.device.isNotBlank()) " (${system.device})" else ""}")
    appendLine("Android: ${system.androidRelease.ifBlank { "?" }} (API ${system.sdkInt})")
    if (system.totalRamMb > 0L) {
        appendLine("RAM: ${system.availableRamMb} MB free / ${system.totalRamMb} MB total")
    }
    appendLine("Low-RAM detected: ${if (system.isLowRamDetected) "Yes" else "No"}${if (system.isLowRamFlag) " (OS flag)" else ""}")
    appendLine("Performance Mode: ${system.performanceModeSetting} (${if (system.isPerformanceModeActive) "Active" else "Off"})")

    appendLine("--- Head-Unit Health & Permissions ---")
    appendLine("Notification access: ${if (system.hasNotificationAccess) "Granted" else "Missing"}")
    appendLine("Battery optimization: ${if (system.isBatteryUnrestricted) "Unrestricted" else "Optimized"}")
    appendLine("Default Home app: ${if (system.isDefaultHomeApp) "Yes" else "No"}")
    appendLine("Launch on Boot: ${if (system.launchOnBootEnabled) "Enabled" else "Disabled"}")
    appendLine("Location permission: ${if (system.hasLocationPermission) "Granted" else "Missing"}")
    appendLine("Bluetooth permission: ${if (system.hasBluetoothPermission) "Granted" else "Missing"}")
    appendLine("Audio visualizer permission: ${if (system.hasAudioPermission) "Granted" else "Missing"}")

    appendLine("--- GPS, Network & Weather ---")
    appendLine("Network: ${system.networkStatusLabel} (${system.networkTypeLabel})")
    appendLine("GPS status: ${system.gpsStatusLabel}${if (system.hasGpsFix) " (Fix)" else ""}")
    val gpsSource = formatGpsSourceLabel(system.gpsProvider, system.gpsAccuracyMeters)
    if (gpsSource.isNotBlank()) {
        appendLine("GPS source: $gpsSource")
    }
    if (system.latitude != null && system.longitude != null) {
        appendLine(
            String.format(
                Locale.US,
                "Coordinates: %.4f, %.4f",
                system.latitude,
                system.longitude,
            ),
        )
    }
    if (system.altitudeMeters != null) {
        appendLine(String.format(Locale.US, "Altitude: %.0f m", system.altitudeMeters))
    }
    appendLine("Weather status: ${system.weatherStatusLabel}")
    if (system.weatherProvider.isNotBlank()) {
        appendLine("Weather provider: ${system.weatherProvider}")
    }
    if (system.weatherLocation.isNotBlank()) {
        appendLine("Resolved location: ${system.weatherLocation}")
    }
    if (system.weatherLastUpdatedMs > 0L) {
        appendLine("Weather age: ${formatDiagnosticsAge(system.weatherLastUpdatedMs, nowMs)}")
    }

    appendLine("--- Map & Offline Cache ---")
    appendLine("Built-in Map Module: ${if (system.mapModuleEnabled) "Enabled" else "Disabled"}")
    appendLine("Active tile source: ${system.mapTileSource.ifBlank { "Idle" }}")
    appendLine(
        "Map tile cache: ${system.mapTileCacheCount} tiles (${OfflineAreaUtils.formatStorageSize(system.mapTileCacheBytes)})",
    )
    if (system.mapMemoryTileLimit > 0) {
        appendLine("Map memory tile cap: ${system.mapMemoryTileLimit} tiles")
    }
    if (system.mapLastRouteDiagnostic.isNotBlank()) {
        appendLine("Last route check: ${system.mapLastRouteDiagnostic}")
    }
    appendLine("Routing service mode: ${system.selectedRouteProvider.label}${if (system.activeRouteProvider.isNotBlank()) " (active: ${system.activeRouteProvider})" else ""}")
    appendLine("Weather service mode: ${system.selectedWeatherProvider.label}${if (system.weatherProvider.isNotBlank()) " (active: ${system.weatherProvider})" else ""}")
    if (system.serviceHealth.routePings.isNotEmpty()) {
        appendLine(
            "Routing pings: " + RouteProviderOption.concreteProviders.joinToString(" | ") { opt ->
                val p = system.serviceHealth.routePings[opt.id]
                "${opt.label}=${p?.statusLabel ?: "Untested"}"
            },
        )
    }
    if (system.serviceHealth.weatherPings.isNotEmpty()) {
        appendLine(
            "Weather pings: " + WeatherProviderOption.concreteProviders.joinToString(" | ") { opt ->
                val p = system.serviceHealth.weatherPings[opt.id]
                "${opt.label}=${p?.statusLabel ?: "Untested"}"
            },
        )
    }
    appendLine("Offline city packs: ${system.offlineCityCount}")
    appendLine("Offline weather cache: ${system.offlineWeatherHours}h remaining")
    appendLine("Auto-cached streets: ${system.autoCachedStreetCount}")

    appendLine("--- Legacy Media Fallbacks ---")
    appendLine("Auto-wake closed player: ${if (system.autoWakePlayerEnabled) "Enabled" else "Disabled"}")
    appendLine("Last known player: ${system.lastKnownMediaPackage.ifBlank { "None" }}")
    appendLine(
        "Notification fallback: ${
            if (system.legacyNotificationActive) system.legacyNotificationSummary.ifBlank { "Active" }
            else "Inactive"
        }",
    )
    appendLine(
        "Legacy broadcast fallback: ${
            if (system.legacyBroadcastActive) system.legacyBroadcastSummary.ifBlank { "Active" }
            else "Inactive"
        }",
    )

    appendLine()
    append(
        formatMediaDiagnosticsReport(
            state = media,
            visualizerStatus = visualizerStatus,
            appVersion = appVersion,
            buildNumber = buildNumber,
        ),
    )
}.trimEnd()

internal fun formatDiagnosticsAge(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "Never"
    val diffSec = ((nowMs - timestampMs).coerceAtLeast(0L)) / 1_000L
    return when {
        diffSec < 60L -> "${diffSec}s ago"
        diffSec < 3_600L -> "${diffSec / 60L}m ago"
        else -> "${diffSec / 3_600L}h ago"
    }
}

internal fun formatGpsSourceLabel(provider: String, accuracyMeters: Float?): String {
    val cleanProvider = provider.trim()
    val cleanAccuracy = accuracyMeters
        ?.takeIf { it.isFinite() && it >= 0f }
        ?.let { String.format(Locale.US, "±%.0f m", it) }
    return listOfNotNull(
        cleanProvider.takeIf { it.isNotBlank() },
        cleanAccuracy,
    ).joinToString(" · ")
}
