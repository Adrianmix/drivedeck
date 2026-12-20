package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.media.formatMediaDiagnosticsReport
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures

@Composable
internal fun DiagnosticsSettingsSection(
    diagnostics: MediaDiagnosticsState,
    visualizerCaptureStatus: VisualizerCaptureStatus,
    onRunDiagnostics: () -> Unit,
    onRequestPowerampAccess: () -> Unit,
    onCopyReport: (String) -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val visualizerLabel = when (visualizerCaptureStatus) {
        VisualizerCaptureStatus.ACTIVE -> stringResource(R.string.visualizer_status_active)
        VisualizerCaptureStatus.PERMISSION_NEEDED -> stringResource(R.string.visualizer_status_permission)
        VisualizerCaptureStatus.UNAVAILABLE -> stringResource(R.string.visualizer_status_unavailable)
        VisualizerCaptureStatus.IDLE -> stringResource(R.string.visualizer_status_idle)
    }

    LaunchedEffect(Unit) {
        onRunDiagnostics()
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                    val report = formatMediaDiagnosticsReport(
                        state = diagnostics,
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

        // Active Media Session & Queue Summary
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
                        value = diagnostics.activeAppName.ifBlank { stringResource(R.string.diagnostics_none) },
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
                    value = diagnostics.activePackage.ifBlank { stringResource(R.string.diagnostics_none) },
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_notification_access),
                    value = if (diagnostics.hasNotificationAccess) {
                        stringResource(R.string.app_settings_media_granted)
                    } else {
                        stringResource(R.string.app_settings_media_missing)
                    },
                )
                DiagnosticInfoRow(
                    label = stringResource(R.string.diagnostics_label_visualizer),
                    value = visualizerLabel,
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
                        .ifEmpty { listOf(stringResource(R.string.diagnostics_none)) }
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
                        .ifEmpty { listOf(stringResource(R.string.diagnostics_none)) }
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
