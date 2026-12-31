package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.LauncherUiState
import com.example.R
import com.example.apps.InstalledApp
import com.example.data.ActiveTrip
import com.example.data.DashboardTheme
import com.example.data.JournalEntry
import com.example.data.JournalTag
import com.example.data.NightClockConfig
import com.example.data.NightClockStyle
import com.example.data.SpeedometerStyle
import com.example.data.PerformanceMode
import com.example.data.RailAlignment
import com.example.data.RailButtonId
import com.example.data.RailPosition
import com.example.data.SpeedUnit
import com.example.data.ThemeMode
import com.example.data.VisualizerColorMode
import com.example.data.VisualizerStyle
import com.example.media.AudioSpectrumState
import com.example.media.MediaBrowsePage
import com.example.media.MediaBrowserItemState
import com.example.media.MediaDiagnosticsState
import com.example.media.MediaPlaybackState
import com.example.media.MediaTrackHistoryItem
import com.example.navigation.GeoPoint
import com.example.navigation.NavigationNotificationState
import com.example.navigation.OsmCachedTile
import com.example.navigation.OsmMapUiState
import com.example.navigation.OsmSearchResult
import com.example.navigation.OsmTilePrefetchState
import com.example.navigation.PhoneNotificationState
import com.example.navigation.SavedPlacesState
import com.example.system.LocationSpeedState
import com.example.system.NetworkType
import com.example.system.OfflineCityPack
import com.example.system.AppUpdateManager
import com.example.system.OfflineDownloadState
import com.example.system.OfflineWeatherCache
import com.example.system.RouteProviderOption
import com.example.system.ShamsiDate
import com.example.system.SystemDiagnosticsState
import com.example.system.WeatherProviderOption
import com.example.system.WeatherTracker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import com.example.ui.components.AppDrawerOverlay
import com.example.ui.components.AppSettingsOverlay
import com.example.ui.components.AppUpdateBanner
import com.example.ui.components.BluetoothPlayerPickerOverlay
import com.example.ui.components.DriveJournalOverlay
import com.example.ui.components.EqAppPickerOverlay
import com.example.media.LocalLibraryState
import com.example.media.LocalMusicConstants
import com.example.media.LocalMusicPlaybackState
import com.example.media.LocalTrack
import com.example.ui.components.MediaCard
import com.example.ui.components.MediaSourcesCard
import com.example.ui.components.MusicPanelOverlay
import com.example.ui.components.MusicPlayerPickerOverlay
import com.example.ui.components.NavigationAppPickerOverlay
import com.example.ui.components.NavigationDockBar
import com.example.ui.components.NavigationRailBar
import com.example.ui.components.NightClockOverlay
import com.example.ui.components.resolveNightClockTurnByTurn
import com.example.ui.components.PermissionsOnboardingModal
import com.example.ui.components.PermissionsStatusSnapshot
import com.example.ui.components.PlayerMapPagerCard
import com.example.ui.components.PlaylistOverlay
import com.example.ui.components.QuickAppsPickerOverlay
import com.example.ui.components.RailOrderOverlay
import com.example.ui.components.SpeedometerCard
import com.example.ui.components.TopStatusBar
import com.example.ui.components.VolumeSliderPopover
import com.example.ui.theme.DriveDeckTheme

@Composable
fun DriveDeckDashboard(
    state: LauncherUiState,
    audioSpectrumFlow: StateFlow<AudioSpectrumState>,
    mediaPositionMsFlow: StateFlow<Long>,
    systemDiagnosticsFlow: StateFlow<SystemDiagnosticsState>,
    mediaDiagnosticsFlow: StateFlow<MediaDiagnosticsState>,
    navigationNotificationFlow: StateFlow<NavigationNotificationState>,
    phoneNotificationsFlow: StateFlow<List<PhoneNotificationState>>,
    offlineCitiesFlow: StateFlow<List<OfflineCityPack>>,
    offlineWeatherCacheFlow: StateFlow<OfflineWeatherCache>,
    autoCachedStreetCountFlow: StateFlow<Int>,
    offlineDownloadStateFlow: StateFlow<OfflineDownloadState>,
    osmMapStateFlow: StateFlow<OsmMapUiState>,
    osmTileVersionFlow: StateFlow<Long>,
    osmTilePrefetchStateFlow: StateFlow<OsmTilePrefetchState>,
    savedPlacesFlow: StateFlow<SavedPlacesState>,
    getCachedOsmTile: (Int, Int, Int, Boolean) -> OsmCachedTile?,
    onRequestOsmTile: (Int, Int, Int, Boolean) -> Unit,
    onSetHomePlace: (String, GeoPoint) -> Unit,
    onSetWorkPlace: (String, GeoPoint) -> Unit,
    onClearHomePlace: () -> Unit,
    onClearWorkPlace: () -> Unit,
    onClearRecentPlaces: () -> Unit,
    onPrecacheAreaTiles: () -> Unit,
    onCancelTilePrefetch: () -> Unit,
    onClearOsmTileCache: () -> Unit,
    onOsmQueryChange: (String) -> Unit,
    onOsmSearchSubmit: () -> Unit,
    onOsmClearSearch: () -> Unit,
    onOsmSelectSearchResult: (OsmSearchResult) -> Unit,
    onOsmLongPressMap: (GeoPoint) -> Unit,
    onOsmToggleSteps: () -> Unit,
    onOsmClearRoute: () -> Unit,
    onSelectOfflineRadius: (Int) -> Unit,
    onDownloadOfflineArea: () -> Unit,
    onRefreshOfflineCity: (String) -> Unit,
    onDeleteOfflineCity: (String) -> Unit,
    onClearAutoCachedStreets: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectDashboardTheme: (DashboardTheme) -> Unit,
    onSelectRailPosition: (RailPosition) -> Unit,
    onSelectRailAlignment: (RailAlignment) -> Unit,
    onSelectNightClockStyle: (NightClockStyle) -> Unit,
    onUpdateNightClockConfig: (NightClockConfig) -> Unit = {},
    onToggleSpeedometerClockMode: () -> Unit = {},
    onSelectDashboardClockStyle: (NightClockStyle) -> Unit = {},
    onSelectSpeedometerStyle: (SpeedometerStyle) -> Unit,
    onToggleOpenNightClockOnStart: (Boolean) -> Unit,
    onToggleShowShamsiDate: (Boolean) -> Unit,
    onToggleShamsiOnlyDate: (Boolean) -> Unit = {},
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleShowPhoneNotifications: (Boolean) -> Unit,
    onToggleAppDrawer: () -> Unit,
    onCloseAppDrawer: () -> Unit,
    localMusicLibraryFlow: StateFlow<LocalLibraryState>,
    localMusicPlaybackFlow: StateFlow<LocalMusicPlaybackState>,
    onToggleMusicPanel: () -> Unit,
    onOpenMusicPanel: () -> Unit,
    onCloseMusicPanel: () -> Unit,
    onPlayLocalTrack: (LocalTrack, List<LocalTrack>) -> Unit,
    onPlayAllLocalTracks: (List<LocalTrack>, Boolean) -> Unit,
    onJumpToLocalQueueIndex: (Int) -> Unit,
    onRescanLocalMusic: () -> Unit,
    onToggleUsbMusicMode: () -> Unit,
    onRequestLocalAudioPermission: () -> Unit,
    onPickLocalMusicFolder: () -> Unit,
    onClearLocalMusicFolder: () -> Unit,
    onToggleLocalFadeOnPlayPause: (Boolean) -> Unit,
    onSelectLocalCrossfadeSeconds: (Int) -> Unit,
    onAppSearchQueryChange: (String) -> Unit,
    onToggleDrawerAppHidden: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onCloseAppSettings: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onReturnHome: () -> Unit,
    onOpenNavigation: () -> Unit,
    onChangeNavigationApp: () -> Unit,
    onSelectNavigationApp: (InstalledApp) -> Unit,
    onCloseNavigationAppPicker: () -> Unit,
    onOpenBluetoothPlayer: () -> Unit,
    onChangeBluetoothPlayerApp: () -> Unit,
    onSelectBluetoothPlayerApp: (InstalledApp) -> Unit,
    onCloseBluetoothPlayerPicker: () -> Unit,
    onOpenPhone: () -> Unit,
    onVolumeChange: (Int, Boolean) -> Unit,
    onRefreshVolume: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeedUnit: () -> Unit,
    onSelectSpeedUnit: (SpeedUnit) -> Unit,
    onSetSpeedLimit: (Int) -> Unit,
    onSelectVisualizerStyle: (VisualizerStyle) -> Unit,
    onToggleVisualizerIdleMode: (Boolean) -> Unit,
    onChangeVisualizerIntensity: (Float) -> Unit,
    onChangeVisualizerScale: (Float) -> Unit,
    onSelectVisualizerColorMode: (VisualizerColorMode) -> Unit,
    onSelectVisualizerManualColor: (Long) -> Unit,
    onResetTrip: () -> Unit,
    onSwitchActiveTrip: (ActiveTrip) -> Unit,
    onOpenJournal: () -> Unit,
    onCloseJournal: () -> Unit,
    onSaveCurrentTripToJournal: () -> Unit,
    onAddManualJournalEntry: (JournalTag, String, String) -> Unit,
    onUpdateJournalEntry: (JournalEntry) -> Unit,
    onExportJournalCsv: () -> Unit,
    onDeleteJournalEntry: (String) -> Unit,
    onOpenNightClock: () -> Unit,
    onCloseNightClock: () -> Unit,
    onToggleAutoSunsetTheme: (Boolean) -> Unit,
    onToggleAutoShowNavCard: (Boolean) -> Unit,
    onToggleShowMapModule: (Boolean) -> Unit,
    onToggleBtAutoPlay: (Boolean) -> Unit,
    onToggleAutoPlayOnStart: (Boolean) -> Unit,
    onToggleAutoWakePlayer: (Boolean) -> Unit,
    onToggleLaunchOnBoot: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleSpeedLimitAlertSound: (Boolean) -> Unit,
    onDismissSetupChecklist: () -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onResetSettings: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onToggleClockFormat: () -> Unit,
    onNetworkClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onRewind10s: () -> Unit,
    onForward10s: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipQueueItem: (Long) -> Unit,
    onSelectHistoryTrack: (MediaTrackHistoryItem) -> Unit,
    onOpenBrowseItem: (MediaBrowserItemState) -> Unit,
    onBrowseBack: () -> Boolean,
    onPlayAllFromBrowse: (MediaBrowsePage, Boolean) -> Unit,
    onEnsureBrowseLoaded: () -> Unit,
    onRequestPowerampAccess: () -> Unit,
    onRunMediaDiagnostics: () -> Unit,
    onSelectRouteProvider: (RouteProviderOption) -> Unit,
    onSelectWeatherProvider: (WeatherProviderOption) -> Unit,
    onPingServices: () -> Unit,
    onCopyDiagnosticsReport: (String) -> Unit,
    onRefreshQueue: () -> Unit,
    onPlayAllQueue: () -> Unit,
    onShuffleQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSelectMediaSession: (String) -> Unit,
    onOpenActivePlayer: () -> Unit,
    onOpenMusicPlayerPicker: () -> Unit,
    onCloseMusicPlayerPicker: () -> Unit,
    onLaunchMusicPlayerApp: (InstalledApp) -> Unit,
    onToggleDefaultMusicApp: (InstalledApp) -> Unit,
    onOpenEqualizer: () -> Unit,
    onChangeEqApp: () -> Unit,
    onSelectEqApp: (InstalledApp) -> Unit,
    onOpenSystemEqualizer: () -> Unit,
    onCloseEqAppPicker: () -> Unit,
    onOpenPlaylist: () -> Unit,
    onClosePlaylist: () -> Unit,
    onOpenQuickAppsPicker: () -> Unit,
    onCloseQuickAppsPicker: () -> Unit,
    onToggleQuickApp: (String) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onWeatherClick: () -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onToggleShowMediaSeekBar: (Boolean) -> Unit,
    onToggleShowMediaShuffle: (Boolean) -> Unit,
    onToggleShowMediaPrevious: (Boolean) -> Unit,
    onToggleShowMediaRewind10: (Boolean) -> Unit,
    onToggleShowMediaForward10: (Boolean) -> Unit,
    onToggleShowMediaNext: (Boolean) -> Unit,
    onToggleShowMediaRepeat: (Boolean) -> Unit,
    onToggleShowMediaEqButton: (Boolean) -> Unit,
    onReorderRailButtons: (List<RailButtonId>) -> Unit,
    onOpenRailOrder: () -> Unit,
    onCloseRailOrder: () -> Unit,
    onMoveRailButton: (RailButtonId, Int) -> Unit,
    onToggleRailButtonVisibility: (RailButtonId) -> Unit,
    onResetRailOrder: () -> Unit,
    onOpenGitHubRepo: () -> Unit,
    onCopyGitHubRepo: () -> Unit,
    permissionsStatus: PermissionsStatusSnapshot,
    onGrantAllPermissions: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onDismissPermissionsOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isVolumeOpen by remember { mutableStateOf(false) }
    var openMapPageNonce by remember { mutableIntStateOf(0) }
    var openMapSearchNonce by remember { mutableIntStateOf(0) }
    var isBuiltInNavigating by remember { mutableStateOf(false) }
    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val overlayEnter = remember(isPerfMode) { fadeIn(tween(if (isPerfMode) 60 else 130)) }
    val overlayExit = remember(isPerfMode) { fadeOut(tween(if (isPerfMode) 40 else 100)) }

    val rootInsets = if (state.settings.fullscreenEnabled) {
        WindowInsets.displayCutout
    } else {
        WindowInsets.systemBars.union(WindowInsets.displayCutout)
    }

    val nightClockCfg = state.settings.nightClockConfig
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var previousIsDay by remember { mutableStateOf<Boolean?>(null) }
    var sunsetAutoOpened by remember { mutableStateOf(false) }

    val anyOverlayOpen = state.isNightClockOpen ||
        state.isAppSettingsOpen ||
        state.isAppDrawerOpen ||
        state.isMusicPanelOpen ||
        state.isJournalOpen ||
        state.showPermissionsOnboarding

    // Idle auto-open timer (only fires when home dashboard is visible with no overlays open)
    LaunchedEffect(nightClockCfg.idleAutoOpenMinutes, anyOverlayOpen) {
        val idleMinutes = nightClockCfg.idleAutoOpenMinutes
        if (idleMinutes <= 0 || anyOverlayOpen) return@LaunchedEffect
        val thresholdMs = idleMinutes * 60_000L
        while (true) {
            val elapsed = System.currentTimeMillis() - lastInteractionMs
            if (elapsed >= thresholdMs) {
                onOpenNightClock()
                break
            }
            val remaining = (thresholdMs - elapsed).coerceIn(1_000L, 15_000L)
            delay(remaining)
        }
    }

    // Sunset auto-open when daylight transitions to night
    LaunchedEffect(nightClockCfg.autoOpenAtSunset, state.weather.isDay, state.isNightClockOpen) {
        if (!nightClockCfg.autoOpenAtSunset) {
            previousIsDay = state.weather.isDay
            sunsetAutoOpened = false
            return@LaunchedEffect
        }
        val wasDay = previousIsDay
        val nowDay = state.weather.isDay
        if (nowDay) {
            sunsetAutoOpened = false
        } else if (wasDay == true && !sunsetAutoOpened && !state.isNightClockOpen) {
            sunsetAutoOpened = true
            onOpenNightClock()
        }
        previousIsDay = nowDay
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(rootInsets)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            lastInteractionMs = System.currentTimeMillis()
                        }
                    }
                }
            },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val availableHeight = maxHeight
            val isLandscapeSplit = maxWidth >= 560.dp
            val veryCompactHeight = maxHeight < 440.dp
            val compactSpacing = maxWidth < 760.dp || maxHeight < 480.dp
            val cardGap = when {
                veryCompactHeight -> 8.dp
                compactSpacing -> 10.dp
                else -> 14.dp
            }
            val railWidth = when {
                maxWidth < 600.dp || veryCompactHeight -> 70.dp
                maxWidth < 900.dp -> 76.dp
                else -> 82.dp
            }
            val topPad = if (veryCompactHeight) 0.dp else 4.dp
            val heroWeight = if (maxWidth >= 960.dp) 0.56f else 0.55f
            val sideWeight = 1f - heroWeight
            val buttonSize = if (availableHeight < 520.dp) 48.dp else 54.dp
            val railItemGap = when {
                availableHeight < 370.dp -> 4.dp
                availableHeight < 440.dp -> 6.dp
                availableHeight < 520.dp -> 10.dp
                else -> 12.dp
            }
            val railButtonOrder = state.settings.railButtonOrder
            val hiddenRailButtons = state.settings.hiddenRailButtons
            val visibleRailOrder = remember(railButtonOrder, hiddenRailButtons) {
                railButtonOrder.filter { it !in hiddenRailButtons || it == RailButtonId.SETTINGS }
            }
            val railCount = visibleRailOrder.size
            val volumeIndex = visibleRailOrder.indexOf(RailButtonId.VOLUME).coerceAtLeast(0)
            val volumeAnchorTop = volumeIndex < railCount / 2

            val dashboardTheme = state.settings.dashboardTheme
            val railPosition = state.settings.railPosition
            val railAlignment = state.settings.railAlignment
            val isRightRail = railPosition == RailPosition.RIGHT
            val isTopDock = railPosition == RailPosition.TOP
            val isBottomDock = railPosition == RailPosition.BOTTOM
            val isHorizontalDock = isTopDock || isBottomDock
            val dockHeight = if (veryCompactHeight) 56.dp else 62.dp

            val onRailOpenNightClock: () -> Unit = {
                isVolumeOpen = false
                onOpenNightClock()
            }
            val onRailToggleApps: () -> Unit = {
                isVolumeOpen = false
                onToggleAppDrawer()
            }
            val onRailToggleMusic: () -> Unit = {
                isVolumeOpen = false
                onToggleMusicPanel()
            }
            val onRailToggleSettings: () -> Unit = {
                isVolumeOpen = false
                if (state.isAppSettingsOpen) onCloseAppSettings() else onOpenAppSettings()
            }
            val onRailReturnHome: () -> Unit = {
                isVolumeOpen = false
                onReturnHome()
            }
            val onRailOpenNav: () -> Unit = {
                isVolumeOpen = false
                onOpenNavigation()
            }
            val onRailOpenPhone: () -> Unit = {
                isVolumeOpen = false
                onOpenPhone()
            }
            val onRailOpenBluetoothPlayer: () -> Unit = {
                isVolumeOpen = false
                onOpenBluetoothPlayer()
            }
            val onRailToggleVolume: () -> Unit = {
                val opening = !isVolumeOpen
                if (opening) onRefreshVolume()
                isVolumeOpen = opening
            }

            val volumeAnchorStart = volumeIndex < railCount / 2

            val isHomeVisible = !state.isNightClockOpen &&
                !state.isAppSettingsOpen &&
                !state.isAppDrawerOpen &&
                !state.isJournalOpen

            val mediaCardContent: @Composable (Modifier) -> Unit = { cardMod ->
                ReactiveMediaCard(
                    media = state.media,
                    locationSpeed = state.locationSpeed,
                    isOnline = state.systemStatus.networkType != NetworkType.OFFLINE,
                    showMapModule = state.settings.showMapModule,
                    audioSpectrumFlow = audioSpectrumFlow,
                    mediaPositionMsFlow = mediaPositionMsFlow,
                    osmMapStateFlow = osmMapStateFlow,
                    osmTileVersionFlow = osmTileVersionFlow,
                    savedPlacesFlow = savedPlacesFlow,
                    use24HourClock = state.settings.use24HourClock,
                    isHomeVisible = isHomeVisible,
                    visualizerStyle = state.settings.visualizerStyle,
                    visualizerIdleMode = state.settings.visualizerIdleMode,
                    visualizerIntensity = state.settings.visualizerIntensity,
                    visualizerScale = state.settings.visualizerScale,
                    visualizerColorMode = state.settings.visualizerColorMode,
                    visualizerManualColorArgb = state.settings.visualizerManualColorArgb,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onRewind10s = onRewind10s,
                    onForward10s = onForward10s,
                    onSeekTo = onSeekTo,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onSelectSession = onSelectMediaSession,
                    onOpenActivePlayer = onOpenActivePlayer,
                    onOpenMusicPlayerPicker = {
                        isVolumeOpen = false
                        onOpenMusicPlayerPicker()
                    },
                    onOpenEqualizer = {
                        isVolumeOpen = false
                        onOpenEqualizer()
                    },
                    isPlaylistOpen = state.isPlaylistOpen,
                    onTogglePlaylist = {
                        isVolumeOpen = false
                        if (state.isPlaylistOpen) onClosePlaylist() else onOpenPlaylist()
                    },
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    hasLocalAudioPermission = permissionsStatus.hasMusicLibrary,
                    onRequestLocalAudioPermission = onRequestLocalAudioPermission,
                    showSeekBar = state.settings.showMediaSeekBar,
                    showShuffle = state.settings.showMediaShuffle,
                    showPrevious = state.settings.showMediaPrevious,
                    showRewind10 = state.settings.showMediaRewind10,
                    showForward10 = state.settings.showMediaForward10,
                    showNext = state.settings.showMediaNext,
                    showRepeat = state.settings.showMediaRepeat,
                    showEqButton = state.settings.showMediaEqButton,
                    getCachedOsmTile = getCachedOsmTile,
                    onRequestOsmTile = onRequestOsmTile,
                    onOsmQueryChange = onOsmQueryChange,
                    onOsmSearchSubmit = onOsmSearchSubmit,
                    onOsmClearSearch = onOsmClearSearch,
                    onOsmSelectSearchResult = onOsmSelectSearchResult,
                    onOsmLongPressMap = onOsmLongPressMap,
                    onOsmToggleSteps = onOsmToggleSteps,
                    onOsmClearRoute = onOsmClearRoute,
                    onSetHomePlace = onSetHomePlace,
                    onSetWorkPlace = onSetWorkPlace,
                    onClearHomePlace = onClearHomePlace,
                    onClearWorkPlace = onClearWorkPlace,
                    onClearRecentPlaces = onClearRecentPlaces,
                    onOpenExternalNav = onOpenNavigation,
                    openMapPageNonce = openMapPageNonce,
                    openMapSearchNonce = openMapSearchNonce,
                    onNavigatingChanged = { isBuiltInNavigating = it },
                    modifier = cardMod,
                )
            }

            val speedometerCardContent: @Composable (Modifier) -> Unit = { cardMod ->
                SpeedometerCard(
                    locationSpeed = state.locationSpeed,
                    speedUnit = state.settings.speedUnit,
                    speedometerStyle = state.settings.speedometerStyle,
                    speedLimitValue = state.settings.speedLimitValue,
                    streetName = state.weather.streetName,
                    weather = state.weather,
                    use24HourClock = state.settings.use24HourClock,
                    showShamsiDate = state.settings.showShamsiDate,
                    shamsiOnlyDate = state.settings.shamsiOnlyDate,
                    showClockMode = state.settings.showClockOnSpeedometer,
                    dashboardClockStyle = state.settings.dashboardClockStyle,
                    onToggleClockMode = onToggleSpeedometerClockMode,
                    onSwitchTrip = onSwitchActiveTrip,
                    onOpenJournal = {
                        isVolumeOpen = false
                        onOpenJournal()
                    },
                    onResetTrip = onResetTrip,
                    modifier = cardMod,
                )
            }

            val quickAppsCardContent: @Composable (Modifier) -> Unit = { cardMod ->
                ReactiveMediaSourcesCard(
                    quickApps = state.quickApps,
                    activeSourcePackage = state.media.sourcePackage,
                    isPlaying = state.media.isPlaying,
                    navigationNotificationFlow = navigationNotificationFlow,
                    osmMapStateFlow = osmMapStateFlow,
                    isBuiltInNavigating = isBuiltInNavigating,
                    use24HourClock = state.settings.use24HourClock,
                    phoneNotificationsFlow = phoneNotificationsFlow,
                    showPhoneNotifications = state.settings.showPhoneNotifications,
                    hasNotificationAccess = state.media.hasNotificationAccess,
                    autoShowNavCard = state.settings.autoShowNavCard,
                    onLaunchApp = onLaunchApp,
                    onAddQuickAppClick = {
                        isVolumeOpen = false
                        onOpenQuickAppsPicker()
                    },
                    onOpenNavigationNotification = onOpenNavigation,
                    onOpenBuiltInMap = {
                        if (state.settings.showMapModule) {
                            openMapPageNonce++
                        } else {
                            onOpenNavigation()
                        }
                    },
                    onOpenBuiltInSearch = {
                        if (state.settings.showMapModule) {
                            openMapPageNonce++
                            openMapSearchNonce++
                        }
                    },
                    onToggleBuiltInSteps = {
                        if (state.settings.showMapModule) {
                            openMapPageNonce++
                        }
                        onOsmToggleSteps()
                    },
                    onClearBuiltInRoute = onOsmClearRoute,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    modifier = cardMod,
                )
            }

            val playlistPanel: @Composable (Boolean) -> Unit = { slideFromLeft ->
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.isPlaylistOpen,
                    enter = fadeIn(tween(160)) +
                        slideInHorizontally(tween(190)) { if (slideFromLeft) -it / 4 else it / 4 },
                    exit = fadeOut(tween(130)) +
                        slideOutHorizontally(tween(140)) { if (slideFromLeft) -it / 5 else it / 5 },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    PlaylistOverlay(
                        queue = state.media.queue,
                        trackHistory = state.media.trackHistory,
                        browseStack = state.media.browseStack,
                        powerampNeedsPermission = state.media.powerampNeedsPermission,
                        sourceAppName = state.media.sourceAppName,
                        hasActiveSession = state.media.hasActiveSession,
                        isPlaying = state.media.isPlaying,
                        isShuffleEnabled = state.media.isShuffleEnabled,
                        onPlayAll = onPlayAllQueue,
                        onShuffleAll = onShuffleQueue,
                        onSelectTrack = onSkipQueueItem,
                        onSelectHistoryTrack = onSelectHistoryTrack,
                        onOpenBrowseItem = onOpenBrowseItem,
                        onBrowseBack = onBrowseBack,
                        onPlayAllFromBrowse = onPlayAllFromBrowse,
                        onEnsureBrowseLoaded = onEnsureBrowseLoaded,
                        onRequestPowerampAccess = onRequestPowerampAccess,
                        onRefreshQueue = onRefreshQueue,
                        onOpenPlayer = onOpenActivePlayer,
                        onDismiss = onClosePlaylist,
                    )
                }
            }

            val verticalRailContent: @Composable () -> Unit = {
                NavigationRailBar(
                    buttonOrder = railButtonOrder,
                    hiddenButtons = hiddenRailButtons,
                    isAppDrawerOpen = state.isAppDrawerOpen,
                    isMusicPanelOpen = state.isMusicPanelOpen,
                    isSettingsActive = state.isAppSettingsOpen,
                    isNightClockOpen = state.isNightClockOpen,
                    isVolumeOpen = isVolumeOpen,
                    volume = state.systemStatus.volume,
                    minVolume = state.systemStatus.minVolume,
                    maxVolume = state.systemStatus.maxVolume,
                    isMuted = state.systemStatus.isMuted,
                    onOpenNightClock = onRailOpenNightClock,
                    onToggleAppDrawer = onRailToggleApps,
                    onToggleMusicPanel = onRailToggleMusic,
                    onToggleSettingsMenu = onRailToggleSettings,
                    onReturnHome = onRailReturnHome,
                    onOpenNavigation = onRailOpenNav,
                    onOpenPhone = onRailOpenPhone,
                    onOpenBluetoothPlayer = onRailOpenBluetoothPlayer,
                    onToggleVolume = onRailToggleVolume,
                    onReorderButtons = onReorderRailButtons,
                    onDragReorderStart = {
                        isVolumeOpen = false
                    },
                    railWidth = railWidth,
                    railAlignment = railAlignment,
                )
            }

            val mainWorkspace: @Composable (Modifier) -> Unit = { workspaceMod ->
                Box(modifier = workspaceMod) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = cardGap,
                                end = cardGap,
                                top = topPad,
                                bottom = cardGap,
                            ),
                    ) {
                        val homeFormattedDate = remember(
                            state.settings.showShamsiDate,
                            state.systemStatus.formattedDate,
                        ) {
                            if (state.settings.showShamsiDate) {
                                ShamsiDate.today().formatPersian()
                            } else {
                                state.systemStatus.formattedDate
                            }
                        }
                        TopStatusBar(
                            formattedTime = state.systemStatus.formattedTime,
                            formattedDate = homeFormattedDate,
                            isShamsiDate = state.settings.showShamsiDate,
                            weather = state.weather,
                            speedUnit = state.settings.speedUnit,
                            gpsStatus = state.locationSpeed.gpsStatus,
                            networkType = state.systemStatus.networkType,
                            wifiName = state.systemStatus.wifiName,
                            signalBars = state.systemStatus.signalBars,
                            bluetoothStatus = state.systemStatus.bluetoothStatus,
                            bluetoothDeviceName = state.systemStatus.bluetoothDeviceName,
                            onClockClick = onToggleClockFormat,
                            onWeatherClick = onWeatherClick,
                            onNetworkClick = onNetworkClick,
                            onBluetoothClick = onBluetoothClick,
                            onRequestBluetoothPermission = onRequestBluetoothPermission,
                        )

                        Spacer(modifier = Modifier.height(if (veryCompactHeight) 2.dp else if (compactSpacing) 4.dp else 8.dp))

                        if (isLandscapeSplit) {
                            when (dashboardTheme) {
                                DashboardTheme.PERFORMANCE -> {
                                    // Sport GT: Full-height Speedometer on the left, Media + Quick Apps stacked on the right
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(cardGap),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(0.46f)
                                                .fillMaxHeight(),
                                        ) {
                                            speedometerCardContent(Modifier.fillMaxSize())
                                            playlistPanel(true)
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(0.54f)
                                                .fillMaxHeight(),
                                            verticalArrangement = Arrangement.spacedBy(cardGap),
                                        ) {
                                            mediaCardContent(
                                                Modifier
                                                    .weight(0.62f)
                                                    .fillMaxWidth(),
                                            )
                                            quickAppsCardContent(
                                                Modifier
                                                    .weight(0.38f)
                                                    .fillMaxWidth(),
                                            )
                                        }
                                    }
                                }

                                DashboardTheme.EMERALD_EV -> {
                                    // Riviera EV: Quick Apps top-left + Media bottom-left, tall Speedometer on the right (rail on right)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(cardGap),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(0.56f)
                                                .fillMaxHeight(),
                                            verticalArrangement = Arrangement.spacedBy(cardGap),
                                        ) {
                                            quickAppsCardContent(
                                                Modifier
                                                    .weight(0.36f)
                                                    .fillMaxWidth(),
                                            )
                                            mediaCardContent(
                                                Modifier
                                                    .weight(0.64f)
                                                    .fillMaxWidth(),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(0.44f)
                                                .fillMaxHeight(),
                                        ) {
                                            speedometerCardContent(Modifier.fillMaxSize())
                                            playlistPanel(false)
                                        }
                                    }
                                }

                                DashboardTheme.POLESTAR -> {
                                    // Nordic: Media + Speedometer top split, full-width Quick Apps & Nav strip across bottom
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(cardGap),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(0.70f)
                                                .fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(cardGap),
                                        ) {
                                            mediaCardContent(
                                                Modifier
                                                    .weight(0.62f)
                                                    .fillMaxHeight(),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(0.38f)
                                                    .fillMaxHeight(),
                                            ) {
                                                speedometerCardContent(Modifier.fillMaxSize())
                                                playlistPanel(false)
                                            }
                                        }
                                        quickAppsCardContent(
                                            Modifier
                                                .weight(0.30f)
                                                .fillMaxWidth(),
                                        )
                                    }
                                }

                                DashboardTheme.TITANIUM -> {
                                    // Titanium: Speedometer top-left + Media top-right, full-width Quick Apps & Nav strip across bottom
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(cardGap),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(0.70f)
                                                .fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(cardGap),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(0.38f)
                                                    .fillMaxHeight(),
                                            ) {
                                                speedometerCardContent(Modifier.fillMaxSize())
                                                playlistPanel(true)
                                            }
                                            mediaCardContent(
                                                Modifier
                                                    .weight(0.62f)
                                                    .fillMaxHeight(),
                                            )
                                        }
                                        quickAppsCardContent(
                                            Modifier
                                                .weight(0.30f)
                                                .fillMaxWidth(),
                                        )
                                    }
                                }

                                DashboardTheme.AMBER_RETRO -> {
                                    // Amber Deck: Wide Media console left + Speed/Quick Apps right above bottom dock
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(cardGap),
                                    ) {
                                        mediaCardContent(
                                            Modifier
                                                .weight(0.58f)
                                                .fillMaxHeight(),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(0.42f)
                                                .fillMaxHeight(),
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.spacedBy(cardGap),
                                            ) {
                                                speedometerCardContent(
                                                    Modifier
                                                        .weight(0.58f)
                                                        .fillMaxWidth(),
                                                )
                                                quickAppsCardContent(
                                                    Modifier
                                                        .weight(0.42f)
                                                        .fillMaxWidth(),
                                                )
                                            }
                                            playlistPanel(false)
                                        }
                                    }
                                }

                                DashboardTheme.CLASSIC -> {
                                    // Classic: Full-height Media left + Speedometer/Quick Apps right
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(cardGap),
                                    ) {
                                        mediaCardContent(
                                            Modifier
                                                .weight(heroWeight)
                                                .fillMaxHeight(),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(sideWeight)
                                                .fillMaxHeight(),
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.spacedBy(cardGap),
                                            ) {
                                                speedometerCardContent(
                                                    Modifier
                                                        .weight(0.58f)
                                                        .fillMaxWidth(),
                                                )
                                                quickAppsCardContent(
                                                    Modifier
                                                        .weight(0.42f)
                                                        .fillMaxWidth(),
                                                )
                                            }
                                            playlistPanel(false)
                                        }
                                    }
                                }
                            }
                        } else {
                            // Narrow split-screen fallback layout
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(cardGap),
                            ) {
                                if (dashboardTheme == DashboardTheme.PERFORMANCE || dashboardTheme == DashboardTheme.TITANIUM) {
                                    Box(
                                        modifier = Modifier
                                            .weight(if (state.isPlaylistOpen) 0.50f else 0.32f)
                                            .fillMaxWidth(),
                                    ) {
                                        speedometerCardContent(Modifier.fillMaxSize())
                                        playlistPanel(false)
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(if (state.isPlaylistOpen) 0.50f else 0.68f)
                                            .fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(cardGap),
                                    ) {
                                        mediaCardContent(
                                            Modifier
                                                .weight(0.62f)
                                                .fillMaxWidth(),
                                        )
                                        quickAppsCardContent(
                                            Modifier
                                                .weight(0.38f)
                                                .fillMaxWidth(),
                                        )
                                    }
                                } else {
                                    mediaCardContent(
                                        Modifier
                                            .weight(0.50f)
                                            .fillMaxWidth(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(0.50f)
                                            .fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.spacedBy(cardGap),
                                        ) {
                                            speedometerCardContent(
                                                Modifier
                                                    .weight(0.56f)
                                                    .fillMaxWidth(),
                                            )
                                            quickAppsCardContent(
                                                Modifier
                                                    .weight(0.44f)
                                                    .fillMaxWidth(),
                                            )
                                        }
                                        playlistPanel(false)
                                    }
                                }
                            }
                        }
                    }

                    // Overlay keeps the Navigation Rail/Dock persistent (volume, Settings & Home stay reachable)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isAppDrawerOpen,
                        enter = overlayEnter,
                        exit = overlayExit,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        AppDrawerOverlay(
                            apps = state.installedApps,
                            hiddenAppIds = state.settings.hiddenDrawerAppIds,
                            isLoading = state.isLoadingApps,
                            searchQuery = state.appSearchQuery,
                            onSearchQueryChange = onAppSearchQueryChange,
                            onAppClick = onLaunchApp,
                            onToggleAppHidden = onToggleDrawerAppHidden,
                            onDismiss = onCloseAppDrawer,
                        )
                    }

                    // Built-in local Music Panel overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isMusicPanelOpen,
                        enter = overlayEnter,
                        exit = overlayExit,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        val localLibrary by localMusicLibraryFlow.collectAsStateWithLifecycle()
                        val localPlayback by localMusicPlaybackFlow.collectAsStateWithLifecycle()
                        MusicPanelOverlay(
                            library = localLibrary,
                            playback = localPlayback,
                            showEqButton = state.settings.showMediaEqButton,
                            onPlayTrack = onPlayLocalTrack,
                            onPlayAll = onPlayAllLocalTracks,
                            onJumpToQueueIndex = onJumpToLocalQueueIndex,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipPrevious = onSkipPrevious,
                            onSkipNext = onSkipNext,
                            onOpenEqualizer = onOpenEqualizer,
                            onRescanLibrary = onRescanLocalMusic,
                            onToggleUsbMusicMode = onToggleUsbMusicMode,
                            onRequestAudioPermission = onRequestLocalAudioPermission,
                            onPickMusicFolder = onPickLocalMusicFolder,
                            onClearCustomFolder = onClearLocalMusicFolder,
                            onDismiss = onCloseMusicPanel,
                        )
                    }

                    // DriveDeck App Settings panel
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isAppSettingsOpen,
                        enter = overlayEnter,
                        exit = overlayExit,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        val sunriseText = state.weather.sunriseMs?.let {
                            WeatherTracker.formatClockTime(it, state.settings.use24HourClock)
                        }
                        val sunsetText = state.weather.sunsetMs?.let {
                            WeatherTracker.formatClockTime(it, state.settings.use24HourClock)
                        }
                        AppSettingsOverlay(
                            themeMode = state.settings.themeMode,
                            dashboardTheme = state.settings.dashboardTheme,
                            railPosition = state.settings.railPosition,
                            railAlignment = state.settings.railAlignment,
                            nightClockStyle = state.settings.nightClockStyle,
                            nightClockConfig = state.settings.nightClockConfig,
                            openNightClockOnStart = state.settings.openNightClockOnStart,
                            showClockOnSpeedometer = state.settings.showClockOnSpeedometer,
                            dashboardClockStyle = state.settings.dashboardClockStyle,
                            showShamsiDate = state.settings.showShamsiDate,
                            shamsiOnlyDate = state.settings.shamsiOnlyDate,
                            performanceMode = state.settings.performanceMode,
                            speedUnit = state.settings.speedUnit,
                            speedometerStyle = state.settings.speedometerStyle,
                            speedLimitValue = state.settings.speedLimitValue,
                            speedLimitAlertSound = state.settings.speedLimitAlertSound,
                            visualizerStyle = state.settings.visualizerStyle,
                            visualizerIdleMode = state.settings.visualizerIdleMode,
                            visualizerIntensity = state.settings.visualizerIntensity,
                            visualizerScale = state.settings.visualizerScale,
                            visualizerColorMode = state.settings.visualizerColorMode,
                            visualizerManualColorArgb = state.settings.visualizerManualColorArgb,
                            audioSpectrumFlow = audioSpectrumFlow,
                            systemDiagnosticsFlow = systemDiagnosticsFlow,
                            mediaDiagnosticsFlow = mediaDiagnosticsFlow,
                            offlineCitiesFlow = offlineCitiesFlow,
                            offlineWeatherCacheFlow = offlineWeatherCacheFlow,
                            autoCachedStreetCountFlow = autoCachedStreetCountFlow,
                            offlineDownloadStateFlow = offlineDownloadStateFlow,
                            osmTilePrefetchStateFlow = osmTilePrefetchStateFlow,
                            use24HourClock = state.settings.use24HourClock,
                            fullscreenEnabled = state.settings.fullscreenEnabled,
                            keepScreenOn = state.settings.keepScreenOn,
                            setupChecklistDismissed = state.settings.setupChecklistDismissed,
                            autoSunsetTheme = state.settings.autoSunsetTheme,
                            sunriseTimeText = sunriseText,
                            sunsetTimeText = sunsetText,
                            autoShowNavCard = state.settings.autoShowNavCard,
                            showMapModule = state.settings.showMapModule,
                            showPhoneNotifications = state.settings.showPhoneNotifications,
                            btAutoPlay = state.settings.btAutoPlay,
                            autoPlayOnStart = state.settings.autoPlayOnStart,
                            autoWakePlayer = state.settings.autoWakePlayer,
                            launchOnBoot = state.settings.launchOnBoot,
                            journalEntryCount = state.journalEntries.size,
                            selectedNavigationApp = state.selectedNavigationApp,
                            selectedDefaultMusicApp = state.selectedDefaultMusicApp,
                            selectedEqApp = state.selectedEqApp,
                            selectedBluetoothPlayerApp = state.selectedBluetoothPlayerApp,
                            quickAppsCount = state.quickApps.size,
                            hasNotificationAccess = state.media.hasNotificationAccess,
                            showMediaSeekBar = state.settings.showMediaSeekBar,
                            showMediaShuffle = state.settings.showMediaShuffle,
                            showMediaPrevious = state.settings.showMediaPrevious,
                            showMediaRewind10 = state.settings.showMediaRewind10,
                            showMediaForward10 = state.settings.showMediaForward10,
                            showMediaNext = state.settings.showMediaNext,
                            showMediaRepeat = state.settings.showMediaRepeat,
                            showMediaEqButton = state.settings.showMediaEqButton,
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectDashboardTheme = onSelectDashboardTheme,
                            onSelectRailPosition = onSelectRailPosition,
                            onSelectRailAlignment = onSelectRailAlignment,
                            onSelectNightClockStyle = onSelectNightClockStyle,
                            onUpdateNightClockConfig = onUpdateNightClockConfig,
                            onToggleOpenNightClockOnStart = onToggleOpenNightClockOnStart,
                            onToggleShowClockOnSpeedometer = { enabled ->
                                if (enabled != state.settings.showClockOnSpeedometer) {
                                    onToggleSpeedometerClockMode()
                                }
                            },
                            onSelectDashboardClockStyle = onSelectDashboardClockStyle,
                            onToggleShowShamsiDate = onToggleShowShamsiDate,
                            onToggleShamsiOnlyDate = onToggleShamsiOnlyDate,
                            onSelectPerformanceMode = onSelectPerformanceMode,
                            onSelectSpeedUnit = onSelectSpeedUnit,
                            onSelectSpeedometerStyle = onSelectSpeedometerStyle,
                            onSetSpeedLimit = onSetSpeedLimit,
                            onToggleSpeedLimitAlertSound = onToggleSpeedLimitAlertSound,
                            onSelectVisualizerStyle = onSelectVisualizerStyle,
                            onToggleVisualizerIdleMode = onToggleVisualizerIdleMode,
                            onChangeVisualizerIntensity = onChangeVisualizerIntensity,
                            onChangeVisualizerScale = onChangeVisualizerScale,
                            onSelectVisualizerColorMode = onSelectVisualizerColorMode,
                            onSelectVisualizerManualColor = onSelectVisualizerManualColor,
                            onToggleFullscreen = onToggleFullscreen,
                            onToggleKeepScreenOn = onToggleKeepScreenOn,
                            onToggleAutoSunsetTheme = onToggleAutoSunsetTheme,
                            onToggleAutoShowNavCard = onToggleAutoShowNavCard,
                            onToggleShowMapModule = onToggleShowMapModule,
                            onToggleShowPhoneNotifications = onToggleShowPhoneNotifications,
                            onToggleBtAutoPlay = onToggleBtAutoPlay,
                            onToggleAutoPlayOnStart = onToggleAutoPlayOnStart,
                            onToggleAutoWakePlayer = onToggleAutoWakePlayer,
                            onToggleLaunchOnBoot = onToggleLaunchOnBoot,
                            onToggleShowMediaSeekBar = onToggleShowMediaSeekBar,
                            onToggleShowMediaShuffle = onToggleShowMediaShuffle,
                            onToggleShowMediaPrevious = onToggleShowMediaPrevious,
                            onToggleShowMediaRewind10 = onToggleShowMediaRewind10,
                            onToggleShowMediaForward10 = onToggleShowMediaForward10,
                            onToggleShowMediaNext = onToggleShowMediaNext,
                            onToggleShowMediaRepeat = onToggleShowMediaRepeat,
                            onToggleShowMediaEqButton = onToggleShowMediaEqButton,
                            localFadeOnPlayPause = state.settings.localFadeOnPlayPause,
                            localCrossfadeSeconds = state.settings.localCrossfadeSeconds,
                            onToggleLocalFadeOnPlayPause = onToggleLocalFadeOnPlayPause,
                            onSelectLocalCrossfadeSeconds = onSelectLocalCrossfadeSeconds,
                            onOpenMusicPanel = {
                                onCloseAppSettings()
                                onOpenMusicPanel()
                            },
                            onRescanLocalMusic = onRescanLocalMusic,
                            onOpenJournal = {
                                onCloseAppSettings()
                                onOpenJournal()
                            },
                            onOpenNightClock = {
                                onCloseAppSettings()
                                onOpenNightClock()
                            },
                            onCustomizeRailOrder = onOpenRailOrder,
                            onChangeNavigationApp = onChangeNavigationApp,
                            onChangeDefaultMusicApp = onOpenMusicPlayerPicker,
                            onChangeEqApp = onChangeEqApp,
                            onChangeBluetoothPlayerApp = onChangeBluetoothPlayerApp,
                            onManageQuickApps = onOpenQuickAppsPicker,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                            onRequestLocationPermission = onWeatherClick,
                            onRequestAudioPermission = onRequestAudioPermission,
                            onDismissSetupChecklist = onDismissSetupChecklist,
                            onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                            onOpenBatterySettings = onOpenBatterySettings,
                            onOpenSystemSettings = onOpenSystemSettings,
                            onRunMediaDiagnostics = onRunMediaDiagnostics,
                            onSelectRouteProvider = onSelectRouteProvider,
                            onSelectWeatherProvider = onSelectWeatherProvider,
                            onPingServices = onPingServices,
                            onRequestPowerampAccess = onRequestPowerampAccess,
                            onClearMapCache = onClearOsmTileCache,
                            onCopyDiagnosticsReport = onCopyDiagnosticsReport,
                            onSelectOfflineRadius = onSelectOfflineRadius,
                            onDownloadOfflineArea = onDownloadOfflineArea,
                            onPrecacheAreaTiles = onPrecacheAreaTiles,
                            onCancelTilePrefetch = onCancelTilePrefetch,
                            onRefreshOfflineCity = onRefreshOfflineCity,
                            onDeleteOfflineCity = onDeleteOfflineCity,
                            onClearAutoCachedStreets = onClearAutoCachedStreets,
                            onExportSettings = onExportSettings,
                            onImportSettings = onImportSettings,
                            onResetSettings = onResetSettings,
                            onOpenGitHubRepo = onOpenGitHubRepo,
                            onCopyGitHubRepo = onCopyGitHubRepo,
                            onDismiss = onCloseAppSettings,
                        )
                    }

                    // Drive Journal overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isJournalOpen,
                        enter = overlayEnter,
                        exit = overlayExit,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        DriveJournalOverlay(
                            entries = state.journalEntries,
                            odometerMeters = state.locationSpeed.odometerMeters,
                            activeTripDistanceMeters = state.locationSpeed.tripDistanceMeters,
                            speedUnit = state.settings.speedUnit,
                            onSaveCurrentTrip = onSaveCurrentTripToJournal,
                            onAddManualEntry = onAddManualJournalEntry,
                            onUpdateEntry = onUpdateJournalEntry,
                            onExportCsv = onExportJournalCsv,
                            onDeleteEntry = onDeleteJournalEntry,
                            onDismiss = onCloseJournal,
                        )
                    }

                    // Sidebar button order customization overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isRailOrderOpen,
                        enter = overlayEnter,
                        exit = overlayExit,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        RailOrderOverlay(
                            buttonOrder = state.settings.railButtonOrder,
                            hiddenButtons = hiddenRailButtons,
                            onMoveButton = onMoveRailButton,
                            onToggleVisibility = onToggleRailButtonVisibility,
                            onResetOrder = onResetRailOrder,
                            onDismiss = onCloseRailOrder,
                        )
                    }

                    // Quick Apps picker overlay (can be opened from dashboard or App Settings)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isQuickAppsPickerOpen,
                        enter = overlayEnter,
                        exit = overlayExit,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        QuickAppsPickerOverlay(
                            allApps = state.installedApps,
                            selectedPackages = state.quickAppIds,
                            onToggleApp = onToggleQuickApp,
                            onDismiss = onCloseQuickAppsPicker,
                        )
                    }

                    // Navigation App picker overlay (can be opened from rail or App Settings)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isNavAppPickerOpen,
                        enter = overlayEnter,
                        exit = overlayExit,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        NavigationAppPickerOverlay(
                            allApps = state.installedApps,
                            selectedPackage = state.settings.navigationAppPackage,
                            onSelectApp = onSelectNavigationApp,
                            onDismiss = onCloseNavigationAppPicker,
                        )
                    }

                    // Music Player picker overlay (opened from idle album art or App Settings)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isMusicPlayerPickerOpen,
                        enter = overlayEnter,
                        exit = overlayExit,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        MusicPlayerPickerOverlay(
                            allApps = state.installedApps,
                            defaultPackage = state.settings.defaultMusicAppPackage,
                            onLaunchApp = onLaunchMusicPlayerApp,
                            onToggleDefaultApp = onToggleDefaultMusicApp,
                            onOpenSettings = {
                                onCloseMusicPlayerPicker()
                                onOpenAppSettings()
                            },
                            onDismiss = onCloseMusicPlayerPicker,
                        )
                    }

                    // Equalizer / DSP app picker overlay (opened from EQ button or App Settings)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isEqAppPickerOpen,
                        enter = overlayEnter,
                        exit = overlayExit,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        EqAppPickerOverlay(
                            allApps = state.installedApps,
                            selectedAppId = state.settings.eqAppId,
                            onSelectApp = onSelectEqApp,
                            onOpenSystemEq = {
                                onCloseEqAppPicker()
                                onOpenSystemEqualizer()
                            },
                            onDismiss = onCloseEqAppPicker,
                        )
                    }

                    // Bluetooth Player picker overlay (opened from rail/dock or App Settings)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isBluetoothPlayerPickerOpen,
                        enter = overlayEnter,
                        exit = overlayExit,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        BluetoothPlayerPickerOverlay(
                            allApps = state.installedApps,
                            selectedAppId = state.settings.bluetoothPlayerAppId,
                            onSelectApp = onSelectBluetoothPlayerApp,
                            onDismiss = onCloseBluetoothPlayerPicker,
                        )
                    }

                    // Tap-outside backdrop for the floating volume slider (works above all overlays)
                    if (isVolumeOpen) {
                        BackHandler { isVolumeOpen = false }
                        val dismissCd = stringResource(R.string.cd_dismiss_volume)
                        val dismissInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = dismissInteraction,
                                    indication = null,
                                    onClick = { isVolumeOpen = false },
                                )
                                .semantics { contentDescription = dismissCd },
                        )
                    }

                    val popoverMaxHeight = (availableHeight - cardGap * 2 - if (isHorizontalDock) dockHeight else 0.dp)
                        .coerceAtLeast(180.dp)
                    val popoverHeight = (availableHeight * 0.72f).coerceIn(200.dp, 310.dp)
                        .coerceAtMost(popoverMaxHeight)

                    val dockAlignEnd = railAlignment == RailAlignment.END ||
                        (railAlignment == RailAlignment.CENTER && !volumeAnchorStart)
                    val volumeEnter = when {
                        isTopDock -> fadeIn(tween(150)) +
                            slideInVertically(tween(170)) { -it / 3 } +
                            scaleIn(
                                initialScale = 0.92f,
                                transformOrigin = TransformOrigin(if (dockAlignEnd) 1f else 0f, 0f),
                                animationSpec = tween(170),
                            )
                        isBottomDock -> fadeIn(tween(150)) +
                            slideInVertically(tween(170)) { it / 3 } +
                            scaleIn(
                                initialScale = 0.92f,
                                transformOrigin = TransformOrigin(if (dockAlignEnd) 1f else 0f, 1f),
                                animationSpec = tween(170),
                            )
                        isRightRail -> fadeIn(tween(150)) +
                            slideInHorizontally(tween(170)) { it / 3 } +
                            scaleIn(
                                initialScale = 0.92f,
                                transformOrigin = TransformOrigin(1f, if (volumeAnchorTop) 0f else 1f),
                                animationSpec = tween(170),
                            )
                        else -> fadeIn(tween(150)) +
                            slideInHorizontally(tween(170)) { -it / 3 } +
                            scaleIn(
                                initialScale = 0.92f,
                                transformOrigin = TransformOrigin(0f, if (volumeAnchorTop) 0f else 1f),
                                animationSpec = tween(170),
                            )
                    }
                    val volumeExit = when {
                        isTopDock -> fadeOut(tween(120)) +
                            slideOutVertically(tween(120)) { -it / 4 } +
                            scaleOut(
                                targetScale = 0.94f,
                                transformOrigin = TransformOrigin(if (dockAlignEnd) 1f else 0f, 0f),
                                animationSpec = tween(120),
                            )
                        isBottomDock -> fadeOut(tween(120)) +
                            slideOutVertically(tween(120)) { it / 4 } +
                            scaleOut(
                                targetScale = 0.94f,
                                transformOrigin = TransformOrigin(if (dockAlignEnd) 1f else 0f, 1f),
                                animationSpec = tween(120),
                            )
                        isRightRail -> fadeOut(tween(120)) +
                            slideOutHorizontally(tween(120)) { it / 4 } +
                            scaleOut(
                                targetScale = 0.94f,
                                transformOrigin = TransformOrigin(1f, if (volumeAnchorTop) 0f else 1f),
                                animationSpec = tween(120),
                            )
                        else -> fadeOut(tween(120)) +
                            slideOutHorizontally(tween(120)) { -it / 4 } +
                            scaleOut(
                                targetScale = 0.94f,
                                transformOrigin = TransformOrigin(0f, if (volumeAnchorTop) 0f else 1f),
                                animationSpec = tween(120),
                            )
                    }
                    val volumeMod = when {
                        isTopDock -> Modifier
                            .align(if (dockAlignEnd) Alignment.TopEnd else Alignment.TopStart)
                            .padding(
                                start = if (dockAlignEnd) 0.dp else cardGap,
                                end = if (dockAlignEnd) cardGap else 0.dp,
                                top = cardGap,
                            )
                        isBottomDock -> Modifier
                            .align(if (dockAlignEnd) Alignment.BottomEnd else Alignment.BottomStart)
                            .padding(
                                start = if (dockAlignEnd) 0.dp else cardGap,
                                end = if (dockAlignEnd) cardGap else 0.dp,
                                bottom = cardGap,
                            )
                        isRightRail -> Modifier
                            .align(if (volumeAnchorTop) Alignment.TopEnd else Alignment.BottomEnd)
                            .padding(
                                end = cardGap,
                                top = if (volumeAnchorTop) cardGap else 0.dp,
                                bottom = if (volumeAnchorTop) 0.dp else cardGap,
                            )
                        else -> Modifier
                            .align(if (volumeAnchorTop) Alignment.TopStart else Alignment.BottomStart)
                            .padding(
                                start = cardGap,
                                top = if (volumeAnchorTop) cardGap else 0.dp,
                                bottom = if (volumeAnchorTop) 0.dp else cardGap,
                            )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = isVolumeOpen,
                        enter = volumeEnter,
                        exit = volumeExit,
                        modifier = volumeMod,
                    ) {
                        VolumeSliderPopover(
                            volume = state.systemStatus.volume,
                            minVolume = state.systemStatus.minVolume,
                            maxVolume = state.systemStatus.maxVolume,
                            isMuted = state.systemStatus.isMuted,
                            onVolumeChange = onVolumeChange,
                            onToggleMute = onToggleMute,
                            modifier = Modifier
                                .width(72.dp)
                                .height(popoverHeight),
                        )
                    }

                    // Floating new-version update banner with in-app APK download & install
                    val appUpdateState by AppUpdateManager.state.collectAsStateWithLifecycle()
                    val bannerContext = androidx.compose.ui.platform.LocalContext.current
                    androidx.compose.animation.AnimatedVisibility(
                        visible = appUpdateState.shouldShowBanner &&
                            !state.isAppSettingsOpen &&
                            !state.isNightClockOpen,
                        enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { -it / 2 },
                        exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = cardGap, vertical = cardGap),
                    ) {
                        AppUpdateBanner(
                            updateState = appUpdateState,
                            onActionClick = { AppUpdateManager.startDownloadOrInstall(bannerContext) },
                            onCancelClick = { AppUpdateManager.cancelDownload() },
                            onDismissClick = { AppUpdateManager.dismissBanner(bannerContext) },
                        )
                    }
                }
            }

            when {
                isTopDock -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        NavigationDockBar(
                            buttonOrder = railButtonOrder,
                            hiddenButtons = hiddenRailButtons,
                            isAppDrawerOpen = state.isAppDrawerOpen,
                            isMusicPanelOpen = state.isMusicPanelOpen,
                            isSettingsActive = state.isAppSettingsOpen,
                            isNightClockOpen = state.isNightClockOpen,
                            isVolumeOpen = isVolumeOpen,
                            volume = state.systemStatus.volume,
                            minVolume = state.systemStatus.minVolume,
                            maxVolume = state.systemStatus.maxVolume,
                            isMuted = state.systemStatus.isMuted,
                            onOpenNightClock = onRailOpenNightClock,
                            onToggleAppDrawer = onRailToggleApps,
                            onToggleMusicPanel = onRailToggleMusic,
                            onToggleSettingsMenu = onRailToggleSettings,
                            onReturnHome = onRailReturnHome,
                            onOpenNavigation = onRailOpenNav,
                            onOpenPhone = onRailOpenPhone,
                            onOpenBluetoothPlayer = onRailOpenBluetoothPlayer,
                            onToggleVolume = onRailToggleVolume,
                            dockHeight = dockHeight,
                            railAlignment = railAlignment,
                            isTopDock = true,
                        )
                        mainWorkspace(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }
                }

                isBottomDock -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        mainWorkspace(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                        NavigationDockBar(
                            buttonOrder = railButtonOrder,
                            hiddenButtons = hiddenRailButtons,
                            isAppDrawerOpen = state.isAppDrawerOpen,
                            isMusicPanelOpen = state.isMusicPanelOpen,
                            isSettingsActive = state.isAppSettingsOpen,
                            isNightClockOpen = state.isNightClockOpen,
                            isVolumeOpen = isVolumeOpen,
                            volume = state.systemStatus.volume,
                            minVolume = state.systemStatus.minVolume,
                            maxVolume = state.systemStatus.maxVolume,
                            isMuted = state.systemStatus.isMuted,
                            onOpenNightClock = onRailOpenNightClock,
                            onToggleAppDrawer = onRailToggleApps,
                            onToggleMusicPanel = onRailToggleMusic,
                            onToggleSettingsMenu = onRailToggleSettings,
                            onReturnHome = onRailReturnHome,
                            onOpenNavigation = onRailOpenNav,
                            onOpenPhone = onRailOpenPhone,
                            onOpenBluetoothPlayer = onRailOpenBluetoothPlayer,
                            onToggleVolume = onRailToggleVolume,
                            dockHeight = dockHeight,
                            railAlignment = railAlignment,
                            isTopDock = false,
                        )
                    }
                }

                isRightRail -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        mainWorkspace(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        VerticalDivider(
                            thickness = 1.dp,
                            color = autoColors.railDivider.copy(alpha = 0.5f),
                        )
                        verticalRailContent()
                    }
                }

                else -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        verticalRailContent()
                        VerticalDivider(
                            thickness = 1.dp,
                            color = autoColors.railDivider.copy(alpha = 0.5f),
                        )
                        mainWorkspace(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }

        // Full-screen glare-free dimmed Night Clock overlay
        androidx.compose.animation.AnimatedVisibility(
            visible = state.isNightClockOpen,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            ReactiveNightClockOverlay(
                state = state,
                mediaPositionMsFlow = mediaPositionMsFlow,
                navigationNotificationFlow = navigationNotificationFlow,
                osmMapStateFlow = osmMapStateFlow,
                onSelectClockStyle = onSelectNightClockStyle,
                onUpdateConfig = onUpdateNightClockConfig,
                onTogglePlayPause = onTogglePlayPause,
                onSkipPrevious = onSkipPrevious,
                onSkipNext = onSkipNext,
                onOpenNav = {},
                onDismiss = onCloseNightClock,
            )
        }

        // First-launch permissions setup modal
        androidx.compose.animation.AnimatedVisibility(
            visible = state.showPermissionsOnboarding,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize(),
        ) {
            PermissionsOnboardingModal(
                status = permissionsStatus,
                onGrantAllRuntime = onGrantAllPermissions,
                onRequestLocation = onRequestLocationPermission,
                onRequestMusicLibrary = onRequestLocalAudioPermission,
                onRequestAudioVisualizer = onRequestAudioPermission,
                onRequestBluetooth = onRequestBluetoothPermission,
                onOpenNotificationAccess = onOpenNotificationAccess,
                onSkipOrDone = onDismissPermissionsOnboarding,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}

@Composable
private fun ReactiveMediaCard(
    media: MediaPlaybackState,
    locationSpeed: LocationSpeedState,
    isOnline: Boolean,
    showMapModule: Boolean,
    audioSpectrumFlow: StateFlow<AudioSpectrumState>,
    mediaPositionMsFlow: StateFlow<Long>,
    osmMapStateFlow: StateFlow<OsmMapUiState>,
    osmTileVersionFlow: StateFlow<Long>,
    savedPlacesFlow: StateFlow<SavedPlacesState>,
    use24HourClock: Boolean,
    isHomeVisible: Boolean,
    visualizerStyle: VisualizerStyle,
    visualizerIdleMode: Boolean,
    visualizerIntensity: Float,
    visualizerScale: Float,
    visualizerColorMode: VisualizerColorMode,
    visualizerManualColorArgb: Long,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onRewind10s: () -> Unit,
    onForward10s: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSelectSession: (String) -> Unit,
    onOpenActivePlayer: () -> Unit,
    onOpenMusicPlayerPicker: () -> Unit,
    onOpenEqualizer: () -> Unit,
    isPlaylistOpen: Boolean,
    onTogglePlaylist: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    hasLocalAudioPermission: Boolean = true,
    onRequestLocalAudioPermission: () -> Unit = {},
    showSeekBar: Boolean,
    showShuffle: Boolean,
    showPrevious: Boolean,
    showRewind10: Boolean,
    showForward10: Boolean,
    showNext: Boolean,
    showRepeat: Boolean,
    showEqButton: Boolean,
    getCachedOsmTile: (Int, Int, Int, Boolean) -> OsmCachedTile?,
    onRequestOsmTile: (Int, Int, Int, Boolean) -> Unit,
    onOsmQueryChange: (String) -> Unit,
    onOsmSearchSubmit: () -> Unit,
    onOsmClearSearch: () -> Unit,
    onOsmSelectSearchResult: (OsmSearchResult) -> Unit,
    onOsmLongPressMap: (GeoPoint) -> Unit,
    onOsmToggleSteps: () -> Unit,
    onOsmClearRoute: () -> Unit,
    onSetHomePlace: (String, GeoPoint) -> Unit,
    onSetWorkPlace: (String, GeoPoint) -> Unit,
    onClearHomePlace: () -> Unit,
    onClearWorkPlace: () -> Unit,
    onClearRecentPlaces: () -> Unit,
    onOpenExternalNav: () -> Unit,
    openMapPageNonce: Int,
    openMapSearchNonce: Int,
    onNavigatingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    PlayerMapPagerCard(
        media = media,
        locationSpeed = locationSpeed,
        isOnline = isOnline,
        showMapModule = showMapModule,
        audioSpectrumFlow = audioSpectrumFlow,
        mediaPositionMsFlow = mediaPositionMsFlow,
        osmMapStateFlow = osmMapStateFlow,
        osmTileVersionFlow = osmTileVersionFlow,
        savedPlacesFlow = savedPlacesFlow,
        use24HourClock = use24HourClock,
        isHomeVisible = isHomeVisible,
        visualizerStyle = visualizerStyle,
        visualizerIdleMode = visualizerIdleMode,
        visualizerIntensity = visualizerIntensity,
        visualizerScale = visualizerScale,
        visualizerColorMode = visualizerColorMode,
        visualizerManualColorArgb = visualizerManualColorArgb,
        onTogglePlayPause = onTogglePlayPause,
        onSkipPrevious = onSkipPrevious,
        onSkipNext = onSkipNext,
        onRewind10s = onRewind10s,
        onForward10s = onForward10s,
        onSeekTo = onSeekTo,
        onToggleShuffle = onToggleShuffle,
        onCycleRepeat = onCycleRepeat,
        onSelectSession = onSelectSession,
        onOpenActivePlayer = onOpenActivePlayer,
        onOpenMusicPlayerPicker = onOpenMusicPlayerPicker,
        onOpenEqualizer = onOpenEqualizer,
        isPlaylistOpen = isPlaylistOpen,
        onTogglePlaylist = onTogglePlaylist,
        onOpenNotificationAccess = onOpenNotificationAccess,
        hasLocalAudioPermission = hasLocalAudioPermission,
        onRequestLocalAudioPermission = onRequestLocalAudioPermission,
        showSeekBar = showSeekBar,
        showShuffle = showShuffle,
        showPrevious = showPrevious,
        showRewind10 = showRewind10,
        showForward10 = showForward10,
        showNext = showNext,
        showRepeat = showRepeat,
        showEqButton = showEqButton,
        getCachedOsmTile = getCachedOsmTile,
        onRequestOsmTile = onRequestOsmTile,
        onOsmQueryChange = onOsmQueryChange,
        onOsmSearchSubmit = onOsmSearchSubmit,
        onOsmClearSearch = onOsmClearSearch,
        onOsmSelectSearchResult = onOsmSelectSearchResult,
        onOsmLongPressMap = onOsmLongPressMap,
        onOsmToggleSteps = onOsmToggleSteps,
        onOsmClearRoute = onOsmClearRoute,
        onSetHomePlace = onSetHomePlace,
        onSetWorkPlace = onSetWorkPlace,
        onClearHomePlace = onClearHomePlace,
        onClearWorkPlace = onClearWorkPlace,
        onClearRecentPlaces = onClearRecentPlaces,
        onOpenExternalNav = onOpenExternalNav,
        openMapPageNonce = openMapPageNonce,
        openMapSearchNonce = openMapSearchNonce,
        onNavigatingChanged = onNavigatingChanged,
        modifier = modifier,
    )
}

@Composable
private fun ReactiveMediaSourcesCard(
    quickApps: List<InstalledApp>,
    activeSourcePackage: String,
    isPlaying: Boolean,
    navigationNotificationFlow: StateFlow<NavigationNotificationState>,
    osmMapStateFlow: StateFlow<OsmMapUiState>,
    isBuiltInNavigating: Boolean,
    use24HourClock: Boolean,
    phoneNotificationsFlow: StateFlow<List<PhoneNotificationState>>,
    showPhoneNotifications: Boolean,
    hasNotificationAccess: Boolean,
    autoShowNavCard: Boolean,
    onLaunchApp: (InstalledApp) -> Unit,
    onAddQuickAppClick: () -> Unit,
    onOpenNavigationNotification: () -> Unit,
    onOpenBuiltInMap: () -> Unit,
    onOpenBuiltInSearch: () -> Unit,
    onToggleBuiltInSteps: () -> Unit,
    onClearBuiltInRoute: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navNotification by navigationNotificationFlow.collectAsStateWithLifecycle()
    val osmMapState by osmMapStateFlow.collectAsStateWithLifecycle()
    val phoneNotifications by phoneNotificationsFlow.collectAsStateWithLifecycle()
    MediaSourcesCard(
        quickApps = quickApps,
        activeSourcePackage = activeSourcePackage,
        isPlaying = isPlaying,
        navigationNotification = navNotification,
        hasNotificationAccess = hasNotificationAccess,
        autoShowNavCard = autoShowNavCard,
        osmMapState = osmMapState,
        isBuiltInNavigating = isBuiltInNavigating,
        use24HourClock = use24HourClock,
        phoneNotifications = phoneNotifications,
        showPhoneNotifications = showPhoneNotifications,
        onLaunchApp = onLaunchApp,
        onAddQuickAppClick = onAddQuickAppClick,
        onOpenNavigationNotification = {
            val pendingIntent = navNotification.contentIntent
            if (pendingIntent != null) {
                runCatching { pendingIntent.send() }
                    .onFailure { onOpenNavigationNotification() }
            } else {
                onOpenNavigationNotification()
            }
        },
        onOpenBuiltInMap = onOpenBuiltInMap,
        onOpenBuiltInSearch = onOpenBuiltInSearch,
        onToggleBuiltInSteps = onToggleBuiltInSteps,
        onClearBuiltInRoute = onClearBuiltInRoute,
        onOpenPhoneNotification = { notification ->
            notification.contentIntent?.let { pi -> runCatching { pi.send() } }
        },
        onOpenNotificationAccess = onOpenNotificationAccess,
        modifier = modifier,
    )
}

@Composable
private fun ReactiveNightClockOverlay(
    state: LauncherUiState,
    mediaPositionMsFlow: StateFlow<Long>,
    navigationNotificationFlow: StateFlow<NavigationNotificationState>,
    osmMapStateFlow: StateFlow<OsmMapUiState>,
    onSelectClockStyle: (NightClockStyle) -> Unit,
    onUpdateConfig: (NightClockConfig) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenNav: () -> Unit,
    onDismiss: () -> Unit,
) {
    val mediaPositionMs by mediaPositionMsFlow.collectAsStateWithLifecycle()
    val navNotification by navigationNotificationFlow.collectAsStateWithLifecycle()
    val osmMapState by osmMapStateFlow.collectAsStateWithLifecycle()
    val turnByTurn = remember(osmMapState, navNotification) {
        resolveNightClockTurnByTurn(osmMapState, navNotification)
    }
    NightClockOverlay(
        formattedTime = state.systemStatus.formattedTime,
        formattedDate = state.systemStatus.formattedDate,
        locationSpeed = state.locationSpeed,
        weather = state.weather,
        systemStatus = state.systemStatus,
        speedUnit = state.settings.speedUnit,
        speedLimitValue = state.settings.speedLimitValue,
        clockStyle = state.settings.nightClockStyle,
        config = state.settings.nightClockConfig,
        showShamsiDate = state.settings.showShamsiDate,
        shamsiOnlyDate = state.settings.shamsiOnlyDate,
        mediaTitle = state.media.title,
        mediaArtist = state.media.artist,
        mediaAlbumArt = state.media.albumArt,
        isMediaPlaying = state.media.isPlaying,
        mediaPositionMs = mediaPositionMs,
        mediaDurationMs = state.media.durationMs,
        turnByTurn = turnByTurn,
        onSelectClockStyle = onSelectClockStyle,
        onUpdateConfig = onUpdateConfig,
        onTogglePlayPause = onTogglePlayPause,
        onSkipPrevious = onSkipPrevious,
        onSkipNext = onSkipNext,
        onOpenNav = {
            if (turnByTurn?.isBuiltIn == false && navNotification.contentIntent != null) {
                runCatching { navNotification.contentIntent?.send() }
                    .onFailure { onOpenNav() }
            } else {
                onOpenNav()
            }
        },
        onDismiss = onDismiss,
    )
}
