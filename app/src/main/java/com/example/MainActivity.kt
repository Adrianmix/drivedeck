package com.example

import android.Manifest
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apps.InstalledApp
import com.example.data.ThemeMode
import com.example.system.DevicePerformance
import com.example.system.GpsStatus
import com.example.media.MediaSessionHelper
import com.example.ui.DriveDeckDashboard
import com.example.ui.components.PermissionsStatusSnapshot
import com.example.ui.theme.DriveDeckTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val launcherViewModel: LauncherViewModel by viewModels()
    private var currentFullscreenEnabled: Boolean = true
    private var currentDarkTheme: Boolean = true
    private var wasImeVisible: Boolean = false
    private val rehideSystemBarsRunnable = Runnable {
        if (currentFullscreenEnabled) {
            applySystemBarsAppearance(
                isDarkTheme = currentDarkTheme,
                fullscreenEnabled = true,
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        installImeFullscreenListener()

        setContent {
            val uiState by launcherViewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = resolveEffectiveDarkTheme(
                themeMode = uiState.settings.themeMode,
                autoSunsetTheme = uiState.settings.autoSunsetTheme,
                weather = uiState.weather,
                systemDark = systemDark,
            )

            val fullscreenEnabled = uiState.settings.fullscreenEnabled
            LaunchedEffect(isDarkTheme, fullscreenEnabled) {
                currentDarkTheme = isDarkTheme
                currentFullscreenEnabled = fullscreenEnabled
                applySystemBarsAppearance(
                    isDarkTheme = isDarkTheme,
                    fullscreenEnabled = fullscreenEnabled,
                )
            }

            var permissionsRevision by remember { mutableIntStateOf(0) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> launcherViewModel.onStart()
                        Lifecycle.Event.ON_RESUME -> {
                            permissionsRevision++
                            launcherViewModel.onResume()
                        }
                        Lifecycle.Event.ON_STOP -> launcherViewModel.onStop()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    launcherViewModel.onStop()
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions(),
            ) {
                permissionsRevision++
                launcherViewModel.onPermissionsUpdated()
            }

            val homeRoleLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
            ) { }

            val permissionsStatus = remember(permissionsRevision) {
                val hasLoc = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                val hasMusic = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    com.example.media.LocalMusicScanner.requiredAudioPermission(),
                ) == PackageManager.PERMISSION_GRANTED
                val hasMic = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                val hasBt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.BLUETOOTH_CONNECT,
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
                val hasNotif = MediaSessionHelper.hasNotificationListenerAccess(this@MainActivity)
                PermissionsStatusSnapshot(
                    hasLocation = hasLoc,
                    hasMusicLibrary = hasMusic,
                    hasAudioVisualizer = hasMic,
                    hasBluetooth = hasBt,
                    hasNotificationAccess = hasNotif,
                )
            }

            val snackbarHostState = remember { SnackbarHostState() }
            val coroutineScope = rememberCoroutineScope()

            fun showMessage(message: String) {
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(message)
                }
            }

            val settingsImportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    coroutineScope.launch {
                        val content = runCatching {
                            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        }.getOrNull()
                        val ok = !content.isNullOrBlank() && launcherViewModel.importSettingsJson(content)
                        showMessage(
                            getString(
                                if (ok) R.string.settings_backup_import_success else R.string.settings_backup_import_failed,
                            ),
                        )
                    }
                }
            }

            val musicFolderPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree(),
            ) { uri ->
                if (uri != null) {
                    runCatching {
                        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                        contentResolver.takePersistableUriPermission(uri, flags)
                    }
                    launcherViewModel.setLocalMusicFolderUri(uri.toString())
                    showMessage(getString(R.string.music_folder_added))
                }
            }

            val keepScreenOn = uiState.settings.keepScreenOn
            LaunchedEffect(keepScreenOn) {
                if (keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val isLowRamDevice = remember { DevicePerformance.isLowRamDevice(this@MainActivity) }
            val isPerformanceMode = DevicePerformance.resolvePerformanceMode(
                mode = uiState.settings.performanceMode,
                isLowRamDevice = isLowRamDevice,
            )

            DriveDeckTheme(
                darkTheme = isDarkTheme,
                dashboardTheme = uiState.settings.dashboardTheme,
                performanceMode = isPerformanceMode,
            ) {
                DriveDeckDashboard(
                    state = uiState,
                    audioSpectrumFlow = launcherViewModel.audioSpectrum,
                    mediaPositionMsFlow = launcherViewModel.mediaPositionMs,
                    localMusicLibraryFlow = launcherViewModel.localMusicLibrary,
                    localMusicPlaybackFlow = launcherViewModel.localMusicPlayback,
                    onToggleMusicPanel = launcherViewModel::toggleMusicPanel,
                    onOpenMusicPanel = launcherViewModel::openMusicPanel,
                    onCloseMusicPanel = launcherViewModel::closeMusicPanel,
                    onPlayLocalTrack = launcherViewModel::playLocalTrack,
                    onPlayAllLocalTracks = launcherViewModel::playAllLocalTracks,
                    onJumpToLocalQueueIndex = launcherViewModel::jumpToLocalQueueIndex,
                    onRescanLocalMusic = { launcherViewModel.rescanLocalMusicLibrary() },
                    onToggleUsbMusicMode = launcherViewModel::toggleUsbMusicMode,
                    onRequestLocalAudioPermission = {
                        val missing = missingRuntimePermissions(
                            includeLocation = false,
                            includeBluetooth = false,
                            includeLocalAudio = true,
                        )
                        if (missing.isNotEmpty()) {
                            permissionLauncher.launch(missing.toTypedArray())
                        } else {
                            launcherViewModel.onPermissionsUpdated()
                            launcherViewModel.rescanLocalMusicLibrary()
                        }
                    },
                    onPickLocalMusicFolder = { musicFolderPickerLauncher.launch(null) },
                    onClearLocalMusicFolder = {
                        launcherViewModel.setLocalMusicFolderUri("")
                        showMessage(getString(R.string.music_folder_removed))
                    },
                    onToggleLocalFadeOnPlayPause = launcherViewModel::setLocalFadeOnPlayPause,
                    onSelectLocalCrossfadeSeconds = launcherViewModel::setLocalCrossfadeSeconds,
                    systemDiagnosticsFlow = launcherViewModel.systemDiagnostics,
                    mediaDiagnosticsFlow = launcherViewModel.mediaDiagnostics,
                    navigationNotificationFlow = launcherViewModel.navigationNotification,
                    phoneNotificationsFlow = launcherViewModel.phoneNotifications,
                    offlineCitiesFlow = launcherViewModel.offlineCities,
                    offlineWeatherCacheFlow = launcherViewModel.offlineWeatherCache,
                    autoCachedStreetCountFlow = launcherViewModel.autoCachedStreetCount,
                    offlineDownloadStateFlow = launcherViewModel.offlineDownloadState,
                    osmMapStateFlow = launcherViewModel.osmMapState,
                    osmTileVersionFlow = launcherViewModel.osmTileVersion,
                    osmTilePrefetchStateFlow = launcherViewModel.osmTilePrefetchState,
                    savedPlacesFlow = launcherViewModel.savedPlaces,
                    getCachedOsmTile = launcherViewModel::getCachedOsmTile,
                    onRequestOsmTile = launcherViewModel::requestOsmTile,
                    onSetHomePlace = launcherViewModel::setHomePlace,
                    onSetWorkPlace = launcherViewModel::setWorkPlace,
                    onClearHomePlace = launcherViewModel::clearHomePlace,
                    onClearWorkPlace = launcherViewModel::clearWorkPlace,
                    onClearRecentPlaces = launcherViewModel::clearRecentPlaces,
                    onPrecacheAreaTiles = {
                        if (!launcherViewModel.precacheCurrentAreaTiles()) {
                            showMessage(getString(R.string.offline_error_no_gps))
                        }
                    },
                    onCancelTilePrefetch = launcherViewModel::cancelTilePrefetch,
                    onClearOsmTileCache = {
                        launcherViewModel.clearOsmTileCache()
                        showMessage(getString(R.string.diagnostics_map_cache_cleared))
                    },
                    onOsmQueryChange = launcherViewModel::updateOsmSearchQuery,
                    onOsmSearchSubmit = launcherViewModel::searchOsmPlaces,
                    onOsmClearSearch = launcherViewModel::clearOsmSearch,
                    onOsmSelectSearchResult = launcherViewModel::selectOsmSearchResult,
                    onOsmLongPressMap = { point -> launcherViewModel.routeOnMapTo(point) },
                    onOsmToggleSteps = launcherViewModel::toggleOsmRouteSteps,
                    onOsmClearRoute = launcherViewModel::clearOsmRoute,
                    onSelectOfflineRadius = launcherViewModel::setOfflineDownloadRadius,
                    onDownloadOfflineArea = {
                        if (!launcherViewModel.downloadCurrentOfflineArea()) {
                            showMessage(getString(R.string.offline_error_no_gps))
                        }
                    },
                    onRefreshOfflineCity = launcherViewModel::refreshOfflineCity,
                    onDeleteOfflineCity = launcherViewModel::deleteOfflineCity,
                    onClearAutoCachedStreets = launcherViewModel::clearAutoCachedStreets,
                    snackbarHostState = snackbarHostState,
                    onSelectThemeMode = launcherViewModel::setThemeMode,
                    onSelectPerformanceMode = launcherViewModel::setPerformanceMode,
                    onSelectDashboardTheme = launcherViewModel::setDashboardTheme,
                    onSelectRailPosition = launcherViewModel::setRailPosition,
                    onSelectRailAlignment = launcherViewModel::setRailAlignment,
                    onSelectNightClockStyle = launcherViewModel::setNightClockStyle,
                    onUpdateNightClockConfig = launcherViewModel::updateNightClockConfig,
                    onToggleSpeedometerClockMode = launcherViewModel::toggleSpeedometerClockMode,
                    onSelectDashboardClockStyle = launcherViewModel::setDashboardClockStyle,
                    onSelectSpeedometerStyle = launcherViewModel::setSpeedometerStyle,
                    onToggleOpenNightClockOnStart = launcherViewModel::setOpenNightClockOnStart,
                    onToggleShowShamsiDate = launcherViewModel::setShowShamsiDate,
                    onToggleShamsiOnlyDate = launcherViewModel::setShamsiOnlyDate,
                    onToggleShowPhoneNotifications = launcherViewModel::setShowPhoneNotifications,
                    onToggleAppDrawer = launcherViewModel::toggleAppDrawer,
                    onCloseAppDrawer = launcherViewModel::closeAppDrawer,
                    onAppSearchQueryChange = launcherViewModel::updateAppSearchQuery,
                    onToggleDrawerAppHidden = launcherViewModel::toggleDrawerAppHidden,
                    onLaunchApp = { app ->
                        if (launchInstalledApp(app)) {
                            launcherViewModel.closeAppDrawer()
                        } else {
                            showMessage(getString(R.string.error_launch_app_failed, app.label))
                        }
                    },
                    onOpenSystemSettings = {
                        if (!launchExternalIntent(Intent(Settings.ACTION_SETTINGS))) {
                            showMessage(getString(R.string.error_no_settings_app))
                        }
                    },
                    onOpenAppSettings = launcherViewModel::openAppSettings,
                    onCloseAppSettings = launcherViewModel::closeAppSettings,
                    onOpenDefaultLauncherSettings = {
                        val launchedRole = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            runCatching {
                                val roleManager = getSystemService(RoleManager::class.java)
                                if (roleManager != null &&
                                    roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                                    !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                                ) {
                                    homeRoleLauncher.launch(
                                        roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME),
                                    )
                                    true
                                } else {
                                    false
                                }
                            }.getOrDefault(false)
                        } else {
                            false
                        }
                        if (!launchedRole) {
                            val homeSettings = Intent(Settings.ACTION_HOME_SETTINGS)
                            if (!launchExternalIntent(homeSettings) &&
                                !launchExternalIntent(Intent(Settings.ACTION_SETTINGS))
                            ) {
                                showMessage(getString(R.string.error_no_settings_app))
                            }
                        }
                    },
                    onOpenBatterySettings = {
                        val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        if (!launchExternalIntent(batteryIntent) &&
                            !launchExternalIntent(Intent(Settings.ACTION_SETTINGS))
                        ) {
                            showMessage(getString(R.string.error_no_settings_app))
                        }
                    },
                    onReturnHome = launcherViewModel::returnHome,
                    onOpenNavigation = {
                        val navApp = launcherViewModel.resolveNavigationAppOrOpenPicker()
                        if (navApp != null && !launchInstalledApp(navApp)) {
                            showMessage(getString(R.string.error_launch_app_failed, navApp.label))
                        }
                    },
                    onChangeNavigationApp = launcherViewModel::openNavigationAppPickerFromSettings,
                    onSelectNavigationApp = { app ->
                        val shouldLaunch = launcherViewModel.selectNavigationApp(app)
                        if (shouldLaunch && !launchInstalledApp(app)) {
                            showMessage(getString(R.string.error_launch_app_failed, app.label))
                        }
                    },
                    onCloseNavigationAppPicker = launcherViewModel::closeNavigationAppPicker,
                    onOpenBluetoothPlayer = {
                        val btApp = launcherViewModel.resolveBluetoothPlayerOrOpenPicker()
                        if (btApp != null && !launchInstalledApp(btApp)) {
                            showMessage(getString(R.string.error_launch_app_failed, btApp.label))
                        }
                    },
                    onChangeBluetoothPlayerApp = launcherViewModel::openBluetoothPlayerPickerFromSettings,
                    onSelectBluetoothPlayerApp = { app ->
                        val shouldLaunch = launcherViewModel.selectBluetoothPlayerApp(app)
                        if (shouldLaunch && !launchInstalledApp(app)) {
                            showMessage(getString(R.string.error_launch_app_failed, app.label))
                        }
                    },
                    onCloseBluetoothPlayerPicker = launcherViewModel::closeBluetoothPlayerPicker,
                    onOpenPhone = {
                        if (!launchExternalIntent(Intent(Intent.ACTION_DIAL))) {
                            showMessage(getString(R.string.error_no_dialer_app))
                        }
                    },
                    onVolumeChange = launcherViewModel::setVolume,
                    onRefreshVolume = launcherViewModel::refreshVolume,
                    onToggleMute = launcherViewModel::toggleMute,
                    onToggleSpeedUnit = launcherViewModel::toggleSpeedUnit,
                    onSelectSpeedUnit = launcherViewModel::setSpeedUnit,
                    onSetSpeedLimit = launcherViewModel::setSpeedLimitValue,
                    onSelectVisualizerStyle = launcherViewModel::setVisualizerStyle,
                    onToggleVisualizerIdleMode = launcherViewModel::setVisualizerIdleMode,
                    onChangeVisualizerIntensity = launcherViewModel::setVisualizerIntensity,
                    onChangeVisualizerScale = launcherViewModel::setVisualizerScale,
                    onSelectVisualizerColorMode = launcherViewModel::setVisualizerColorMode,
                    onSelectVisualizerManualColor = launcherViewModel::setVisualizerManualColorArgb,
                    onResetTrip = {
                        if (launcherViewModel.resetTrip()) {
                            showMessage(getString(R.string.journal_trip_saved))
                        }
                    },
                    onSwitchActiveTrip = launcherViewModel::switchActiveTrip,
                    onOpenJournal = launcherViewModel::openJournal,
                    onCloseJournal = launcherViewModel::closeJournal,
                    onSaveCurrentTripToJournal = {
                        if (launcherViewModel.saveCurrentTripToJournal()) {
                            showMessage(getString(R.string.journal_trip_saved))
                        } else {
                            showMessage(getString(R.string.journal_trip_too_short))
                        }
                    },
                    onAddManualJournalEntry = launcherViewModel::addManualJournalEntry,
                    onUpdateJournalEntry = launcherViewModel::updateJournalEntry,
                    onExportJournalCsv = {
                        val csv = launcherViewModel.exportJournalCsv()
                        if (csv.lines().size <= 2) {
                            showMessage(getString(R.string.journal_export_empty))
                        } else if (!sharePlainText(
                                subject = getString(R.string.journal_export_subject),
                                text = csv,
                                mimeType = "text/csv",
                            )
                        ) {
                            showMessage(getString(R.string.diagnostics_report_copied))
                        }
                    },
                    onDeleteJournalEntry = launcherViewModel::deleteJournalEntry,
                    onOpenNightClock = launcherViewModel::openNightClock,
                    onCloseNightClock = launcherViewModel::closeNightClock,
                    onToggleAutoSunsetTheme = launcherViewModel::setAutoSunsetTheme,
                    onToggleAutoShowNavCard = launcherViewModel::setAutoShowNavCard,
                    onToggleShowMapModule = launcherViewModel::setShowMapModule,
                    onToggleBtAutoPlay = launcherViewModel::setBtAutoPlay,
                    onToggleAutoPlayOnStart = launcherViewModel::setAutoPlayOnStart,
                    onToggleAutoWakePlayer = launcherViewModel::setAutoWakePlayer,
                    onToggleLaunchOnBoot = launcherViewModel::setLaunchOnBoot,
                    onToggleKeepScreenOn = launcherViewModel::setKeepScreenOn,
                    onToggleSpeedLimitAlertSound = launcherViewModel::setSpeedLimitAlertSound,
                    onDismissSetupChecklist = launcherViewModel::dismissSetupChecklist,
                    onExportSettings = {
                        coroutineScope.launch {
                            val json = launcherViewModel.exportSettingsJson()
                            if (!sharePlainText(
                                    subject = getString(R.string.settings_backup_export_subject),
                                    text = json,
                                    mimeType = "application/json",
                                )
                            ) {
                                showMessage(getString(R.string.diagnostics_report_copied))
                            }
                        }
                    },
                    onImportSettings = {
                        settingsImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onResetSettings = {
                        launcherViewModel.resetSettingsToDefaults()
                        showMessage(getString(R.string.settings_backup_reset_done))
                    },
                    onRequestAudioPermission = {
                        val missing = missingRuntimePermissions(
                            includeLocation = false,
                            includeBluetooth = false,
                            includeAudioVisualizer = true,
                        )
                        if (missing.isNotEmpty()) {
                            permissionLauncher.launch(missing.toTypedArray())
                        } else {
                            launcherViewModel.onPermissionsUpdated()
                        }
                    },
                    onToggleClockFormat = launcherViewModel::toggleClockFormat,
                    onNetworkClick = {
                        val panelIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                        } else {
                            Intent(Settings.ACTION_WIFI_SETTINGS)
                        }
                        if (!launchExternalIntent(panelIntent) &&
                            !launchExternalIntent(Intent(Settings.ACTION_WIFI_SETTINGS))
                        ) {
                            showMessage(getString(R.string.error_no_settings_app))
                        }
                    },
                    onBluetoothClick = {
                        val missing = missingRuntimePermissions(includeLocation = false, includeBluetooth = true)
                        if (missing.isNotEmpty()) {
                            permissionLauncher.launch(missing.toTypedArray())
                        } else if (!launchExternalIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))) {
                            showMessage(getString(R.string.error_no_settings_app))
                        }
                    },
                    onTogglePlayPause = launcherViewModel::togglePlayPause,
                    onSkipPrevious = launcherViewModel::skipToPrevious,
                    onSkipNext = launcherViewModel::skipToNext,
                    onRewind10s = launcherViewModel::rewind10s,
                    onForward10s = launcherViewModel::forward10s,
                    onSeekTo = launcherViewModel::seekTo,
                    onSkipQueueItem = launcherViewModel::skipToQueueItem,
                    onSelectHistoryTrack = { item ->
                        if (!launcherViewModel.playTrackHistoryItem(item)) {
                            val intent = launcherViewModel.buildPackageLaunchIntent(item.sourcePackage)
                            if (intent == null || !launchExternalIntent(intent)) {
                                showMessage(getString(R.string.error_no_active_player))
                            }
                        }
                    },
                    onOpenBrowseItem = launcherViewModel::openMediaBrowseItem,
                    onBrowseBack = launcherViewModel::browseMediaBack,
                    onPlayAllFromBrowse = launcherViewModel::playAllFromBrowsePage,
                    onEnsureBrowseLoaded = launcherViewModel::ensureMediaBrowseLoaded,
                    onRequestPowerampAccess = {
                        launcherViewModel.requestPowerampAccess()
                        showMessage(getString(R.string.diagnostics_poweramp_requested))
                    },
                    onRunMediaDiagnostics = launcherViewModel::runMediaDiagnostics,
                    onSelectRouteProvider = launcherViewModel::selectRouteProvider,
                    onSelectWeatherProvider = launcherViewModel::selectWeatherProvider,
                    onPingServices = launcherViewModel::pingAllServices,
                    onCopyDiagnosticsReport = { report ->
                        copyTextToClipboard("DriveDeck Diagnostics", report)
                        showMessage(getString(R.string.diagnostics_report_copied))
                    },
                    onRefreshQueue = launcherViewModel::refreshMediaQueue,
                    onPlayAllQueue = launcherViewModel::playAllFromQueue,
                    onShuffleQueue = launcherViewModel::shuffleAndPlayQueue,
                    onToggleShuffle = launcherViewModel::toggleShuffle,
                    onCycleRepeat = launcherViewModel::cycleRepeatMode,
                    onSelectMediaSession = launcherViewModel::selectMediaSession,
                    onOpenActivePlayer = {
                        if (launcherViewModel.isLocalPlayerActive()) {
                            launcherViewModel.openMusicPanel()
                        } else {
                            val intent = launcherViewModel.buildActivePlayerLaunchIntent()
                            if (intent == null || !launchExternalIntent(intent)) {
                                showMessage(getString(R.string.error_no_active_player))
                            }
                        }
                    },
                    onOpenMusicPlayerPicker = launcherViewModel::openMusicPlayerPicker,
                    onCloseMusicPlayerPicker = launcherViewModel::closeMusicPlayerPicker,
                    onLaunchMusicPlayerApp = { app ->
                        if (app.packageName == com.example.media.LocalMusicConstants.LOCAL_SOURCE_PACKAGE) {
                            launcherViewModel.selectMediaSession(app.packageName)
                            launcherViewModel.closeMusicPlayerPicker()
                            launcherViewModel.openMusicPanel()
                        } else if (launchInstalledApp(app)) {
                            launcherViewModel.closeMusicPlayerPicker()
                        } else {
                            showMessage(getString(R.string.error_launch_app_failed, app.label))
                        }
                    },
                    onToggleDefaultMusicApp = { app ->
                        launcherViewModel.toggleDefaultMusicApp(app.packageName)
                    },
                    onOpenEqualizer = {
                        val eqApp = launcherViewModel.resolveEqAppOrOpenPicker()
                        if (eqApp != null) {
                            val launchIntent = launcherViewModel.buildAppLaunchIntent(eqApp).apply {
                                val sessionId = launcherViewModel.getLocalAudioSessionId()
                                if (launcherViewModel.isLocalPlayerActive() && sessionId > 0) {
                                    putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
                                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                                    putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                                }
                            }
                            if (!launchExternalIntent(launchIntent)) {
                                showMessage(getString(R.string.error_launch_app_failed, eqApp.label))
                            }
                        }
                    },
                    onChangeEqApp = launcherViewModel::openEqAppPickerFromSettings,
                    onSelectEqApp = { app ->
                        val shouldLaunch = launcherViewModel.selectEqApp(app)
                        if (shouldLaunch && !launchInstalledApp(app)) {
                            showMessage(getString(R.string.error_launch_app_failed, app.label))
                        }
                    },
                    onOpenSystemEqualizer = {
                        val eqIntent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                            val sessionId = launcherViewModel.getLocalAudioSessionId()
                            if (launcherViewModel.isLocalPlayerActive() && sessionId > 0) {
                                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
                            }
                        }
                        if (!launchExternalIntent(eqIntent) &&
                            !launchExternalIntent(Intent(Settings.ACTION_SOUND_SETTINGS))
                        ) {
                            showMessage(getString(R.string.error_no_eq_app))
                        }
                    },
                    onCloseEqAppPicker = launcherViewModel::closeEqAppPicker,
                    onOpenPlaylist = launcherViewModel::openPlaylist,
                    onClosePlaylist = launcherViewModel::closePlaylist,
                    onOpenQuickAppsPicker = launcherViewModel::openQuickAppsPicker,
                    onCloseQuickAppsPicker = launcherViewModel::closeQuickAppsPicker,
                    onToggleQuickApp = launcherViewModel::toggleQuickApp,
                    onOpenNotificationAccess = {
                        if (!launchExternalIntent(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))) {
                            showMessage(getString(R.string.error_no_settings_app))
                        }
                    },
                    onRequestBluetoothPermission = {
                        val missing = missingRuntimePermissions(includeLocation = false, includeBluetooth = true)
                        if (missing.isNotEmpty()) {
                            permissionLauncher.launch(missing.toTypedArray())
                        } else {
                            launcherViewModel.onPermissionsUpdated()
                        }
                    },
                    onWeatherClick = {
                        if (uiState.locationSpeed.gpsStatus == GpsStatus.PERMISSION_DENIED) {
                            val missing = missingRuntimePermissions(includeLocation = true, includeBluetooth = false)
                            if (missing.isNotEmpty()) {
                                permissionLauncher.launch(missing.toTypedArray())
                            } else {
                                launcherViewModel.onPermissionsUpdated()
                            }
                        } else {
                            launcherViewModel.refreshWeather()
                        }
                    },
                    onToggleFullscreen = launcherViewModel::setFullscreenEnabled,
                    onToggleShowMediaSeekBar = launcherViewModel::setShowMediaSeekBar,
                    onToggleShowMediaShuffle = launcherViewModel::setShowMediaShuffle,
                    onToggleShowMediaPrevious = launcherViewModel::setShowMediaPrevious,
                    onToggleShowMediaRewind10 = launcherViewModel::setShowMediaRewind10,
                    onToggleShowMediaForward10 = launcherViewModel::setShowMediaForward10,
                    onToggleShowMediaNext = launcherViewModel::setShowMediaNext,
                    onToggleShowMediaRepeat = launcherViewModel::setShowMediaRepeat,
                    onToggleShowMediaEqButton = launcherViewModel::setShowMediaEqButton,
                    onReorderRailButtons = launcherViewModel::setRailButtonOrder,
                    onOpenRailOrder = launcherViewModel::openRailOrderOverlay,
                    onCloseRailOrder = launcherViewModel::closeRailOrderOverlay,
                    onMoveRailButton = launcherViewModel::moveRailButton,
                    onToggleRailButtonVisibility = launcherViewModel::toggleRailButtonVisibility,
                    onResetRailOrder = launcherViewModel::resetRailButtonOrder,
                    onOpenGitHubRepo = {
                        val repoUrl = getString(R.string.github_repo_url)
                        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(repoUrl))
                        if (!launchExternalIntent(browserIntent)) {
                            copyTextToClipboard("GitHub Repository", repoUrl)
                            showMessage(getString(R.string.app_settings_github_copied))
                        }
                    },
                    onCopyGitHubRepo = {
                        copyTextToClipboard("GitHub Repository", getString(R.string.github_repo_url))
                        showMessage(getString(R.string.app_settings_github_copied))
                    },
                    permissionsStatus = permissionsStatus,
                    onGrantAllPermissions = {
                        val missing = missingRuntimePermissions(
                            includeLocation = true,
                            includeBluetooth = true,
                            includeAudioVisualizer = true,
                            includeLocalAudio = true,
                        )
                        if (missing.isNotEmpty()) {
                            permissionLauncher.launch(missing.toTypedArray())
                        } else {
                            permissionsRevision++
                            launcherViewModel.onPermissionsUpdated()
                        }
                    },
                    onRequestLocationPermission = {
                        val missing = missingRuntimePermissions(
                            includeLocation = true,
                            includeBluetooth = false,
                        )
                        if (missing.isNotEmpty()) {
                            permissionLauncher.launch(missing.toTypedArray())
                        } else {
                            permissionsRevision++
                            launcherViewModel.onPermissionsUpdated()
                        }
                    },
                    onDismissPermissionsOnboarding = launcherViewModel::dismissPermissionsOnboarding,
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val state = launcherViewModel.uiState.value
            val systemDark = (resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            val isDark = resolveEffectiveDarkTheme(
                themeMode = state.settings.themeMode,
                autoSunsetTheme = state.settings.autoSunsetTheme,
                weather = state.weather,
                systemDark = systemDark,
            )
            currentDarkTheme = isDark
            applySystemBarsAppearance(
                isDarkTheme = isDark,
                fullscreenEnabled = currentFullscreenEnabled,
            )
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE) {
            val critical = level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level >= android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE
            launcherViewModel.onTrimMemory(isCritical = critical)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        super.onLowMemory()
        launcherViewModel.onTrimMemory(isCritical = true)
    }

    override fun onDestroy() {
        window.decorView.removeCallbacks(rehideSystemBarsRunnable)
        super.onDestroy()
    }

    /**
     * Car head-unit SystemUI often leaves the status bar visible after closing the keyboard
     * without re-firing onWindowFocusChanged. Watch IME visibility transitions and re-hide
     * system bars immediately and after the closing animation settles.
     */
    private fun installImeFullscreenListener() {
        val decorView = window.decorView
        ViewCompat.setOnApplyWindowInsetsListener(decorView) { view, insets ->
            val isImeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            val statusVisible = insets.isVisible(WindowInsetsCompat.Type.statusBars())
            if (wasImeVisible && !isImeVisible && currentFullscreenEnabled) {
                view.removeCallbacks(rehideSystemBarsRunnable)
                view.post(rehideSystemBarsRunnable)
                view.postDelayed(rehideSystemBarsRunnable, IME_REHIDE_DELAY_MS)
            } else if (!isImeVisible && statusVisible && currentFullscreenEnabled) {
                view.removeCallbacks(rehideSystemBarsRunnable)
                view.postDelayed(rehideSystemBarsRunnable, STATUS_BAR_STUCK_REHIDE_DELAY_MS)
            }
            wasImeVisible = isImeVisible
            ViewCompat.onApplyWindowInsets(view, insets)
        }
    }

    private fun applySystemBarsAppearance(isDarkTheme: Boolean, fullscreenEnabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val params = window.attributes
            val desiredMode = if (fullscreenEnabled) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
            }
            if (params.layoutInDisplayCutoutMode != desiredMode) {
                params.layoutInDisplayCutoutMode = desiredMode
                window.attributes = params
            }
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDarkTheme
        controller.isAppearanceLightNavigationBars = !isDarkTheme
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreenEnabled) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    companion object {
        private const val IME_REHIDE_DELAY_MS = 220L
        private const val STATUS_BAR_STUCK_REHIDE_DELAY_MS = 2_600L
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (Intent.ACTION_MAIN == intent.action) {
            launcherViewModel.returnHome()
        }
    }

    private fun missingRuntimePermissions(
        includeLocation: Boolean,
        includeBluetooth: Boolean,
        includeAudioVisualizer: Boolean = false,
        includeLocalAudio: Boolean = false,
    ): List<String> = buildList {
        if (includeLocation) {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (includeBluetooth && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        if (includeAudioVisualizer) {
            add(Manifest.permission.RECORD_AUDIO)
        }
        if (includeLocalAudio) {
            add(com.example.media.LocalMusicScanner.requiredAudioPermission())
        }
    }.filter { permission ->
        ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED
    }

    private fun launchInstalledApp(app: InstalledApp): Boolean = runCatching {
        startActivity(launcherViewModel.buildAppLaunchIntent(app))
        true
    }.getOrDefault(false)

    private fun launchExternalIntent(intent: Intent): Boolean = runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        true
    }.getOrDefault(false)

    private fun resolveEffectiveDarkTheme(
        themeMode: ThemeMode,
        autoSunsetTheme: Boolean,
        weather: com.example.system.WeatherState,
        systemDark: Boolean,
    ): Boolean = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> {
            if (autoSunsetTheme) {
                val sunrise = weather.sunriseMs
                val sunset = weather.sunsetMs
                if (sunrise != null && sunset != null) {
                    val now = System.currentTimeMillis()
                    now !in sunrise until sunset
                } else {
                    !weather.isDay
                }
            } else {
                systemDark
            }
        }
    }

    private fun copyTextToClipboard(label: String, text: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun sharePlainText(subject: String, text: String, mimeType: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, subject)
        if (!launchExternalIntent(chooser)) {
            copyTextToClipboard(subject, text)
            return false
        }
        return true
    }
}
