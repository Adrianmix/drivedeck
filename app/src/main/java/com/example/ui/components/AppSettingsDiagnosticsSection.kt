package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.media.MediaDiagnosticsState
import com.example.media.MediaQueueSource
import com.example.media.VisualizerCaptureStatus
import com.example.system.OfflineAreaUtils
import com.example.system.RouteProviderOption
import com.example.system.ServicePingResult
import com.example.system.SystemDiagnosticsState
import com.example.system.WeatherProviderOption
import com.example.system.formatDiagnosticsAge
import com.example.system.formatFullDiagnosticsReport
import com.example.system.formatGpsSourceLabel
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import java.util.Locale

@Composable
internal fun DiagnosticsSettingsSection(
    systemDiagnostics: SystemDiagnosticsState,
    diagnostics: MediaDiagnosticsState,
    visualizerCaptureStatus: VisualizerCaptureStatus,
    setupChecklistDismissed: Boolean,
    onOpenNotificationAccess: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onDismissSetupChecklist: () -> Unit,
    onRunDiagnostics: () -> Unit,
    onRequestPowerampAccess: () -> Unit,
    onClearMapCache: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onCopyReport: (String) -> Unit,
    onSelectRouteProvider: (RouteProviderOption) -> Unit,
    onSelectWeatherProvider: (WeatherProviderOption) -> Unit,
    onPingServices: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val visualizerLabel = when (visualizerCaptureStatus) {
        VisualizerCaptureStatus.ACTIVE -> stringResource(R.string.visualizer_status_active)
        VisualizerCaptureStatus.PERMISSION_NEEDED -> stringResource(R.string.visualizer_status_permission)
        VisualizerCaptureStatus.UNAVAILABLE -> stringResource(R.string.visualizer_status_unavailable)
        VisualizerCaptureStatus.IDLE -> stringResource(R.string.visualizer_status_idle)
    }
    val grantedText = stringResource(R.string.app_settings_media_granted)
    val missingText = stringResource(R.string.app_settings_media_missing)
    val enabledText = stringResource(R.string.diagnostics_enabled)
    val disabledText = stringResource(R.string.diagnostics_disabled)
    val noneText = stringResource(R.string.diagnostics_none)

    LaunchedEffect(Unit) {
        onRunDiagnostics()
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (!setupChecklistDismissed) {
            HeadUnitSetupChecklistCard(
                systemDiagnostics = systemDiagnostics,
                onOpenNotificationAccess = onOpenNotificationAccess,
                onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                onRequestLocationPermission = onRequestLocationPermission,
                onOpenBatterySettings = onOpenBatterySettings,
                onDismiss = onDismissSetupChecklist,
            )
        }

        // Quick actions bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onRunDiagnostics,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("diagnostics_run_check_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.diagnostics_run_check),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                )
            }

            FilledTonalButton(
                onClick = {
                    val report = formatFullDiagnosticsReport(
                        system = systemDiagnostics,
                        media = diagnostics,
                        visualizerStatus = visualizerLabel,
                        appVersion = BuildConfig.VERSION_NAME,
                        buildNumber = BuildConfig.VERSION_CODE,
                    )
                    onCopyReport(report)
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("diagnostics_copy_report_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.diagnostics_copy_report),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                )
            }
        }

        // Routing & Weather Services (manual selection + live ping)
        ServiceProvidersCard(
            systemDiagnostics = systemDiagnostics,
            onSelectRouteProvider = onSelectRouteProvider,
            onSelectWeatherProvider = onSelectWeatherProvider,
            onPingServices = onPingServices,
        )

        // Device & Performance
        SettingsGroupCard(title = stringResource(R.string.diagnostics_section_device)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DiagnosticPill(
                        label = stringResource(R.string.diagnostics_label_ram),
                        value = if (systemDiagnostics.totalRamMb > 0L) {
                            "${systemDiagnostics.availableRamMb}/${systemDiagnostics.totalRamMb} MB"
                        } else {
                            noneText
                        },
                        accent = if (systemDiagnostics.isLowRamDetected) autoColors.statusWarning else autoColors.statusSuccess,
                        modifier = Modifier.weight(1f),
                    )
                    DiagnosticPill(
                        label = stringResource(R.string.diagnostics_label_perf_mode),
                        value = "${systemDiagnostics.performanceModeSetting} · ${if (systemDiagnostics.isPerformanceModeActive) enabledText else disabledText}",
                        accent = if (systemDiagnostics.isPerformanceModeActive) MaterialTheme.colorScheme.primary else autoColors.gaugeGlow,
                        modifier = Modifier.weight(1f),
                    )
                    DiagnosticPill(
                        label = stringResource(R.string.diagnostics_label_android),
                        value = "API ${systemDiagnostics.sdkInt.takeIf { it > 0 } ?: "?"}",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)

                val deviceName = listOf(systemDiagnostics.manufacturer, systemDiagnostics.model)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { noneText }
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_device),
                    value = deviceName,
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_low_ram),
                    value = buildString {
                        append(if (systemDiagnostics.isLowRamDetected) enabledText else disabledText)
                        if (systemDiagnostics.isLowRamFlag) append(" (OS flag)")
                    },
                )
                if (systemDiagnostics.mapMemoryTileLimit > 0) {
                    DiagnosticInfoRow(
                        label = stringResource(R.string.diagnostics_label_tile_ram_cap),
                        value = stringResource(
                            R.string.diagnostics_tile_cap_value,
                            systemDiagnostics.mapMemoryTileLimit,
                        ),
                    )
                }
            }
        }

        // Head-Unit Health & Permissions
        SettingsGroupCard(title = stringResource(R.string.diagnostics_section_health)) {
            SettingsRowItem(
                icon = Icons.Rounded.Home,
                title = stringResource(R.string.diagnostics_label_default_home),
                subtitle = if (systemDiagnostics.isDefaultHomeApp) enabledText else missingText,
                onClick = onOpenDefaultLauncherSettings,
                testTag = "diagnostics_default_home_row",
            ) {
                ActionPillLabel(label = stringResource(R.string.app_settings_action_open))
            }
            SettingsHairlineDivider()
            SettingsRowItem(
                icon = Icons.Rounded.BatteryChargingFull,
                title = stringResource(R.string.diagnostics_label_battery),
                subtitle = if (systemDiagnostics.isBatteryUnrestricted) {
                    stringResource(R.string.diagnostics_battery_unrestricted)
                } else {
                    stringResource(R.string.diagnostics_battery_optimized)
                },
                onClick = onOpenBatterySettings,
                testTag = "diagnostics_battery_row",
            ) {
                ActionPillLabel(label = stringResource(R.string.app_settings_action_open))
            }
            HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_launch_on_boot),
                    value = if (systemDiagnostics.launchOnBootEnabled) enabledText else disabledText,
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_notification_access),
                    value = if (systemDiagnostics.hasNotificationAccess) grantedText else missingText,
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_location_perm),
                    value = if (systemDiagnostics.hasLocationPermission) grantedText else missingText,
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_bluetooth_perm),
                    value = if (systemDiagnostics.hasBluetoothPermission) grantedText else missingText,
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_audio_perm),
                    value = if (systemDiagnostics.hasAudioPermission) grantedText else missingText,
                )
            }
        }

        // GPS, Network & Weather
        SettingsGroupCard(title = stringResource(R.string.diagnostics_section_gps_network)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DiagnosticPill(
                        label = stringResource(R.string.diagnostics_label_gps),
                        value = systemDiagnostics.gpsStatusLabel,
                        accent = if (systemDiagnostics.hasGpsFix) autoColors.statusSuccess else autoColors.statusWarning,
                        modifier = Modifier.weight(1f),
                    )
                    DiagnosticPill(
                        label = stringResource(R.string.diagnostics_label_network),
                        value = systemDiagnostics.networkStatusLabel,
                        accent = if (systemDiagnostics.networkStatusLabel.equals("Online", ignoreCase = true)) {
                            autoColors.statusSuccess
                        } else {
                            autoColors.statusWarning
                        },
                        modifier = Modifier.weight(1f),
                    )
                    DiagnosticPill(
                        label = stringResource(R.string.diagnostics_label_weather),
                        value = systemDiagnostics.weatherStatusLabel,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)

                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_network_type),
                    value = systemDiagnostics.networkTypeLabel,
                )
                val gpsSourceLabel = remember(systemDiagnostics.gpsProvider, systemDiagnostics.gpsAccuracyMeters) {
                    formatGpsSourceLabel(systemDiagnostics.gpsProvider, systemDiagnostics.gpsAccuracyMeters)
                }
                if (gpsSourceLabel.isNotBlank()) {
                    DiagnosticInfoRow(
                        label = stringResource(R.string.diagnostics_label_gps_source),
                        value = gpsSourceLabel,
                    )
                }
                if (systemDiagnostics.latitude != null && systemDiagnostics.longitude != null) {
                    DiagnosticInfoRow(
                        label = stringResource(R.string.diagnostics_label_coordinates),
                        value = String.format(
                            Locale.US,
                            "%.4f, %.4f",
                            systemDiagnostics.latitude,
                            systemDiagnostics.longitude,
                        ),
                    )
                }
                if (systemDiagnostics.altitudeMeters != null) {
                    DiagnosticInfoRow(
                        label = stringResource(R.string.diagnostics_label_altitude),
                        value = String.format(Locale.US, "%.0f m", systemDiagnostics.altitudeMeters),
                    )
                }
                if (systemDiagnostics.weatherProvider.isNotBlank()) {
                    DiagnosticInfoRow(
                        label = stringResource(R.string.diagnostics_label_weather_provider),
                        value = systemDiagnostics.weatherProvider,
                    )
                }
                if (systemDiagnostics.weatherLocation.isNotBlank()) {
                    DiagnosticInfoRow(
                        label = stringResource(R.string.diagnostics_label_weather_location),
                        value = systemDiagnostics.weatherLocation,
                    )
                }
                if (systemDiagnostics.weatherLastUpdatedMs > 0L) {
                    DiagnosticInfoRow(
                        label = stringResource(R.string.diagnostics_label_weather_age),
                        value = formatDiagnosticsAge(systemDiagnostics.weatherLastUpdatedMs),
                    )
                }
            }
        }

        // Map & Offline Cache
        SettingsGroupCard(title = stringResource(R.string.diagnostics_section_map_cache)) {
            SettingsRowItem(
                icon = Icons.Rounded.DeleteSweep,
                title = stringResource(R.string.diagnostics_map_cache_title),
                subtitle = stringResource(
                    R.string.diagnostics_map_cache_subtitle,
                    systemDiagnostics.mapTileCacheCount,
                    OfflineAreaUtils.formatStorageSize(systemDiagnostics.mapTileCacheBytes),
                ),
                onClick = onClearMapCache,
                testTag = "diagnostics_clear_map_cache_row",
            ) {
                ActionPillLabel(label = stringResource(R.string.diagnostics_clear_cache_action))
            }
            HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_map_module),
                    value = if (systemDiagnostics.mapModuleEnabled) enabledText else disabledText,
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_tile_source),
                    value = systemDiagnostics.mapTileSource.ifBlank { noneText },
                )
                if (systemDiagnostics.mapLastRouteDiagnostic.isNotBlank()) {
                    DiagnosticInfoRow(
                        label = stringResource(R.string.diagnostics_label_last_route),
                        value = systemDiagnostics.mapLastRouteDiagnostic,
                    )
                }
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_offline_packs),
                    value = "${systemDiagnostics.offlineCityCount} · ${systemDiagnostics.offlineWeatherHours}h weather · ${systemDiagnostics.autoCachedStreetCount} streets",
                )
            }
        }

        // Active Media Session & Queue Summary + Legacy Fallbacks
        SettingsGroupCard(title = stringResource(R.string.diagnostics_section_session)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DiagnosticPill(
                        label = stringResource(R.string.diagnostics_label_player),
                        value = diagnostics.activeAppName.ifBlank { noneText },
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    DiagnosticPill(
                        label = stringResource(R.string.diagnostics_label_source),
                        value = queueSourceLabel(diagnostics.activeQueueSource),
                        accent = if (diagnostics.activeQueueSource == MediaQueueSource.POWERAMP_API ||
                            diagnostics.activeQueueSource == MediaQueueSource.MEDIA_SESSION
                        ) {
                            autoColors.statusSuccess
                        } else {
                            autoColors.statusWarning
                        },
                        modifier = Modifier.weight(1f),
                    )
                    DiagnosticPill(
                        label = stringResource(R.string.diagnostics_label_session_queue),
                        value = "${diagnostics.sessionQueueCount} / ${diagnostics.platformQueueCount}",
                        accent = autoColors.gaugeGlow,
                        modifier = Modifier.weight(1f),
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)

                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_package),
                    value = diagnostics.activePackage.ifBlank { noneText },
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_visualizer),
                    value = visualizerLabel,
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_auto_wake),
                    value = if (systemDiagnostics.autoWakePlayerEnabled) enabledText else disabledText,
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_last_player),
                    value = systemDiagnostics.lastKnownMediaPackage.ifBlank { noneText },
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_notif_fallback),
                    value = if (systemDiagnostics.legacyNotificationActive) {
                        systemDiagnostics.legacyNotificationSummary.ifBlank { enabledText }
                    } else {
                        disabledText
                    },
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_broadcast_fallback),
                    value = if (systemDiagnostics.legacyBroadcastActive) {
                        systemDiagnostics.legacyBroadcastSummary.ifBlank { enabledText }
                    } else {
                        disabledText
                    },
                )
            }
        }

        // Poweramp API Status
        SettingsGroupCard(title = stringResource(R.string.diagnostics_section_poweramp)) {
            SettingsRowItem(
                icon = Icons.Rounded.Album,
                title = stringResource(R.string.diagnostics_poweramp_title),
                subtitle = "${diagnostics.powerampStatus} · ${diagnostics.powerampQueueCount} queued · ${diagnostics.powerampPlaylistCount} playlists",
                onClick = if (diagnostics.powerampInstalled) onRequestPowerampAccess else onRunDiagnostics,
                testTag = "diagnostics_poweramp_request_row",
            ) {
                ActionPillLabel(
                    label = if (diagnostics.powerampInstalled) {
                        stringResource(R.string.diagnostics_grant_access)
                    } else {
                        stringResource(R.string.diagnostics_not_installed)
                    },
                )
            }
            if (diagnostics.powerampInstalled) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 1.dp,
                    color = autoColors.cardBorder,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.diagnostics_poweramp_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // MediaBrowserService (Android Auto protocol — Spotify, YouTube Music, Poweramp, etc.)
        SettingsGroupCard(title = stringResource(R.string.diagnostics_section_browser)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = diagnostics.browserConnectionStatus,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_services),
                    value = diagnostics.browserServicesFound
                        .ifEmpty { listOf(noneText) }
                        .joinToString("\n"),
                )
                if (diagnostics.browserRootId.isNotBlank()) {
                    DiagnosticInfoRow(
                        label = stringResource(R.string.diagnostics_label_root_id),
                        value = diagnostics.browserRootId,
                    )
                }
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_root_folders),
                    value = diagnostics.browserRootFolders
                        .ifEmpty { listOf(noneText) }
                        .joinToString(" · "),
                )
                if (diagnostics.lastError.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(autoColors.statusWarning.copy(alpha = 0.12f))
                            .border(1.dp, autoColors.statusWarning.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = autoColors.statusWarning,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = diagnostics.lastError,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticInfoRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(142.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = TabularFigures,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun queueSourceLabel(source: MediaQueueSource): String = when (source) {
    MediaQueueSource.MEDIA_SESSION -> "Session"
    MediaQueueSource.POWERAMP_API -> "Poweramp"
    MediaQueueSource.MEDIA_BROWSER -> "Browser"
    MediaQueueSource.RECENT_HISTORY -> "Recent"
    MediaQueueSource.NONE -> "None"
}

@Composable
private fun ServiceProvidersCard(
    systemDiagnostics: SystemDiagnosticsState,
    onSelectRouteProvider: (RouteProviderOption) -> Unit,
    onSelectWeatherProvider: (WeatherProviderOption) -> Unit,
    onPingServices: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val health = systemDiagnostics.serviceHealth
    val untestedText = stringResource(R.string.diagnostics_service_untested)
    val autoSubtitle = stringResource(R.string.diagnostics_service_auto_subtitle)

    SettingsGroupCard(title = stringResource(R.string.diagnostics_section_services)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.diagnostics_services_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(
                    onClick = onPingServices,
                    enabled = !health.isPinging,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("diagnostics_ping_services_button"),
                ) {
                    if (health.isPinging) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (health.isPinging) R.string.diagnostics_pinging else R.string.diagnostics_ping_all,
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                    )
                }
            }

            // Routing Providers
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Route,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.diagnostics_services_route_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RouteProviderOption.entries.forEach { option ->
                    val isSelected = systemDiagnostics.selectedRouteProvider == option
                    val ping = if (option == RouteProviderOption.AUTO) null else health.routePings[option.id]
                    val subtitle = if (option == RouteProviderOption.AUTO) {
                        if (systemDiagnostics.activeRouteProvider.isNotBlank()) {
                            stringResource(R.string.diagnostics_service_auto_active, systemDiagnostics.activeRouteProvider)
                        } else {
                            autoSubtitle
                        }
                    } else {
                        option.hostLabel
                    }
                    SelectableServiceRow(
                        label = option.label,
                        subtitle = subtitle,
                        isSelected = isSelected,
                        pingResult = ping,
                        isAuto = option == RouteProviderOption.AUTO,
                        isPinging = health.isPinging,
                        untestedText = untestedText,
                        onClick = { onSelectRouteProvider(option) },
                        testTag = "diagnostics_route_provider_${option.id.lowercase(Locale.US)}",
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)

            // Weather Providers
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cloud,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.diagnostics_services_weather_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                WeatherProviderOption.entries.forEach { option ->
                    val isSelected = systemDiagnostics.selectedWeatherProvider == option
                    val ping = if (option == WeatherProviderOption.AUTO) null else health.weatherPings[option.id]
                    val subtitle = if (option == WeatherProviderOption.AUTO) {
                        if (systemDiagnostics.weatherProvider.isNotBlank() &&
                            !systemDiagnostics.weatherProvider.equals("Offline Cache", ignoreCase = true)
                        ) {
                            stringResource(R.string.diagnostics_service_auto_active, systemDiagnostics.weatherProvider)
                        } else {
                            autoSubtitle
                        }
                    } else {
                        option.hostLabel
                    }
                    SelectableServiceRow(
                        label = option.label,
                        subtitle = subtitle,
                        isSelected = isSelected,
                        pingResult = ping,
                        isAuto = option == WeatherProviderOption.AUTO,
                        isPinging = health.isPinging,
                        untestedText = untestedText,
                        onClick = { onSelectWeatherProvider(option) },
                        testTag = "diagnostics_weather_provider_${option.id.lowercase(Locale.US)}",
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableServiceRow(
    label: String,
    subtitle: String,
    isSelected: Boolean,
    pingResult: ServicePingResult?,
    isAuto: Boolean,
    isPinging: Boolean,
    untestedText: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        autoColors.cardBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!isAuto) {
            val (badgeText, badgeColor) = when {
                isPinging && pingResult == null -> "…" to MaterialTheme.colorScheme.onSurfaceVariant
                pingResult == null -> untestedText to MaterialTheme.colorScheme.onSurfaceVariant
                pingResult.isReachable && (pingResult.pingMs ?: Long.MAX_VALUE) < 550L ->
                    pingResult.statusLabel to autoColors.statusSuccess
                pingResult.isReachable ->
                    pingResult.statusLabel to autoColors.statusWarning
                else ->
                    pingResult.statusLabel to autoColors.statusWarning
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = badgeColor,
                    maxLines = 1,
                )
            }
        }
    }
}

