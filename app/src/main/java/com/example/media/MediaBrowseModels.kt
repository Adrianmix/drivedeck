package com.example.media

import androidx.compose.runtime.Immutable

enum class MediaQueueSource {
    NONE,
    MEDIA_SESSION,
    POWERAMP_API,
    MEDIA_BROWSER,
    RECENT_HISTORY,
}

@Immutable
data class MediaBrowserItemState(
    val id: String,
    val title: String,
    val subtitle: String,
    val isBrowsable: Boolean,
    val isPlayable: Boolean,
    val queueId: Long = -1L,
    val isActive: Boolean = false,
    val powerampUri: String? = null,
)

@Immutable
data class MediaBrowsePage(
    val nodeId: String,
    val title: String,
    val items: List<MediaBrowserItemState> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

@Immutable
data class MediaDiagnosticsState(
    val activePackage: String = "",
    val activeAppName: String = "",
    val hasNotificationAccess: Boolean = false,
    val sessionQueueCount: Int = 0,
    val platformQueueCount: Int = 0,
    val browserServicesFound: List<String> = emptyList(),
    val browserConnectionStatus: String = "Not checked",
    val browserRootId: String = "",
    val browserRootFolders: List<String> = emptyList(),
    val powerampInstalled: Boolean = false,
    val powerampStatus: String = "Not checked",
    val powerampQueueCount: Int = 0,
    val powerampPlaylistCount: Int = 0,
    val activeQueueSource: MediaQueueSource = MediaQueueSource.NONE,
    val lastError: String = "",
    val lastCheckedTimeMs: Long = 0L,
)

internal fun formatMediaDiagnosticsReport(
    state: MediaDiagnosticsState,
    visualizerStatus: String,
    appVersion: String,
    buildNumber: Int,
): String = buildString {
    appendLine("DriveDeck Media Diagnostics v$appVersion (Build $buildNumber)")
    appendLine("Notification access: ${if (state.hasNotificationAccess) "Granted" else "Missing"}")
    appendLine("Active player: ${state.activeAppName.ifBlank { "None" }} (${state.activePackage.ifBlank { "none" }})")
    appendLine("Active queue source: ${state.activeQueueSource.name}")
    appendLine("MediaSession queue: ${state.sessionQueueCount}")
    appendLine("Platform MediaController queue: ${state.platformQueueCount}")
    appendLine("Visualizer capture: $visualizerStatus")
    appendLine("--- MediaBrowserService (Android Auto) ---")
    appendLine("Services found: ${state.browserServicesFound.ifEmpty { listOf("None") }.joinToString(", ")}")
    appendLine("Connection status: ${state.browserConnectionStatus}")
    if (state.browserRootId.isNotBlank()) {
        appendLine("Root ID: ${state.browserRootId}")
    }
    appendLine("Root folders: ${state.browserRootFolders.ifEmpty { listOf("None") }.joinToString(", ")}")
    appendLine("--- Poweramp API ---")
    appendLine("Installed: ${if (state.powerampInstalled) "Yes" else "No"}")
    appendLine("Status: ${state.powerampStatus}")
    appendLine("Poweramp queue tracks: ${state.powerampQueueCount}")
    appendLine("Poweramp playlists: ${state.powerampPlaylistCount}")
    if (state.lastError.isNotBlank()) {
        appendLine("Last detail: ${state.lastError}")
    }
}.trimEnd()

internal fun computePreferredQueueSource(
    sessionQueueCount: Int,
    powerampQueueCount: Int,
    browserTrackCount: Int,
    historyCount: Int,
): MediaQueueSource = when {
    sessionQueueCount > 0 -> MediaQueueSource.MEDIA_SESSION
    powerampQueueCount > 0 -> MediaQueueSource.POWERAMP_API
    browserTrackCount > 0 -> MediaQueueSource.MEDIA_BROWSER
    historyCount > 0 -> MediaQueueSource.RECENT_HISTORY
    else -> MediaQueueSource.NONE
}
