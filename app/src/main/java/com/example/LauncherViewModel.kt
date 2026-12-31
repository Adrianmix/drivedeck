package com.example

import android.Manifest
import android.app.ActivityManager
import android.app.Application
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.apps.InstalledApp
import com.example.apps.InstalledAppsRepository
import com.example.data.ActiveTrip
import com.example.data.DashboardTheme
import com.example.data.DriveJournalRepository
import com.example.data.DriveJournalUtils
import com.example.data.JournalEntry
import com.example.data.JournalTag
import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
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
import com.example.media.AudioVisualizerMonitor
import com.example.media.HeadUnitNotificationListenerService
import com.example.media.LegacyMediaNotificationRepository
import com.example.media.LocalLibraryState
import com.example.media.LocalMusicConstants
import com.example.media.LocalMusicController
import com.example.media.LocalMusicPlaybackState
import com.example.media.LocalMusicRuntime
import com.example.media.LocalMusicScanner
import com.example.media.LocalTrack
import com.example.media.MediaBrowsePage
import com.example.media.MediaBrowserItemState
import com.example.media.MediaDiagnosticsState
import com.example.media.MediaPlaybackState
import com.example.media.MediaQueueItemState
import com.example.media.MediaQueueSource
import com.example.media.MediaSessionHelper
import com.example.media.MediaSessionSummary
import com.example.media.MediaTrackHistoryItem
import com.example.navigation.GeoPoint
import com.example.navigation.NavigationNotificationRepository
import com.example.navigation.NavigationNotificationState
import com.example.navigation.OsmCachedTile
import com.example.navigation.OsmMapMath
import com.example.navigation.OsmMapRepository
import com.example.navigation.OsmMapUiState
import com.example.navigation.OsmSearchResult
import com.example.navigation.OsmTilePrefetchState
import com.example.navigation.PhoneNotificationState
import com.example.navigation.SavedPlacesRepository
import com.example.navigation.SavedPlacesState
import com.example.system.AppUpdateManager
import com.example.system.BluetoothStatus
import com.example.system.DevicePerformance
import com.example.system.GpsStatus
import com.example.system.LocationSpeedState
import com.example.system.NetworkType
import com.example.system.OfflineAreaRepository
import com.example.system.OfflineAreaUtils
import com.example.system.OfflineCityPack
import com.example.system.OfflineDownloadState
import com.example.system.OfflineWeatherCache
import com.example.system.RouteProviderOption
import com.example.system.ServiceEndpointPinger
import com.example.system.ServiceHealthState
import com.example.system.SpeedometerTracker
import com.example.system.SystemDiagnosticsState
import com.example.system.SystemStatusMonitor
import com.example.system.SystemStatusState
import com.example.system.WeatherProviderOption
import com.example.system.WeatherState
import com.example.system.WeatherTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OverlayUiState(
    val isAppDrawerOpen: Boolean = false,
    val isMusicPanelOpen: Boolean = false,
    val appSearchQuery: String = "",
    val isPlaylistOpen: Boolean = false,
    val isQuickAppsPickerOpen: Boolean = false,
    val isAppSettingsOpen: Boolean = false,
    val isNavAppPickerOpen: Boolean = false,
    val isRailOrderOpen: Boolean = false,
    val isJournalOpen: Boolean = false,
    val isNightClockOpen: Boolean = false,
    val isMusicPlayerPickerOpen: Boolean = false,
    val isEqAppPickerOpen: Boolean = false,
    val isBluetoothPlayerPickerOpen: Boolean = false,
    val launchNavAfterPick: Boolean = false,
    val launchEqAfterPick: Boolean = false,
    val launchBtPlayerAfterPick: Boolean = false,
    val showPermissionsOnboarding: Boolean = false,
)

data class LauncherUiState(
    val systemStatus: SystemStatusState = SystemStatusState(),
    val locationSpeed: LocationSpeedState = LocationSpeedState(),
    val weather: WeatherState = WeatherState(),
    val media: MediaPlaybackState = MediaPlaybackState(),
    val settings: LauncherSettings = LauncherSettings(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val installedApps: List<InstalledApp> = emptyList(),
    val quickApps: List<InstalledApp> = emptyList(),
    val quickAppIds: Set<String> = emptySet(),
    val selectedNavigationApp: InstalledApp? = null,
    val selectedDefaultMusicApp: InstalledApp? = null,
    val selectedEqApp: InstalledApp? = null,
    val selectedBluetoothPlayerApp: InstalledApp? = null,
    val isLoadingApps: Boolean = true,
    val isAppDrawerOpen: Boolean = false,
    val isMusicPanelOpen: Boolean = false,
    val appSearchQuery: String = "",
    val isPlaylistOpen: Boolean = false,
    val isQuickAppsPickerOpen: Boolean = false,
    val isAppSettingsOpen: Boolean = false,
    val isNavAppPickerOpen: Boolean = false,
    val isRailOrderOpen: Boolean = false,
    val isJournalOpen: Boolean = false,
    val isNightClockOpen: Boolean = false,
    val isMusicPlayerPickerOpen: Boolean = false,
    val isEqAppPickerOpen: Boolean = false,
    val isBluetoothPlayerPickerOpen: Boolean = false,
    val showPermissionsOnboarding: Boolean = false,
)

private data class AppsUiSnapshot(
    val apps: List<InstalledApp>,
    val isLoading: Boolean,
)

private data class ResolvedAppsSnapshot(
    val apps: List<InstalledApp> = emptyList(),
    val isLoading: Boolean = true,
    val quickApps: List<InstalledApp> = emptyList(),
    val quickAppIds: Set<String> = emptySet(),
    val selectedNavigationApp: InstalledApp? = null,
    val selectedDefaultMusicApp: InstalledApp? = null,
    val selectedEqApp: InstalledApp? = null,
    val selectedBluetoothPlayerApp: InstalledApp? = null,
)

private data class HardwareSnapshot(
    val system: SystemStatusState,
    val location: LocationSpeedState,
    val weather: WeatherState,
    val media: MediaPlaybackState,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = LauncherPreferences(application)
    private val driveJournalRepository = DriveJournalRepository(application, viewModelScope)
    private val offlineAreaRepository = OfflineAreaRepository(application, viewModelScope)
    private val osmMapRepository = OsmMapRepository(application, viewModelScope)
    private val savedPlacesRepository = SavedPlacesRepository(application, viewModelScope)
    private val systemStatusMonitor = SystemStatusMonitor(application)
    private val speedometerTracker = SpeedometerTracker(application)
    private val weatherTracker = WeatherTracker(application, viewModelScope, offlineAreaRepository)
    private val mediaSessionHelper = MediaSessionHelper(application, viewModelScope)
    private val audioVisualizerMonitor = AudioVisualizerMonitor(application)
    private val installedAppsRepository = InstalledAppsRepository(application, viewModelScope)
    private val localMusicScanner = LocalMusicScanner(application)
    private val _localMusicLibrary = MutableStateFlow(
        localMusicScanner.detectUsbStorage().let { (connected, label) ->
            LocalLibraryState(
                hasAudioPermission = localMusicScanner.hasAudioPermission(),
                isUsbConnected = connected,
                usbDeviceLabel = label,
            )
        },
    )
    val localMusicLibrary: StateFlow<LocalLibraryState> = _localMusicLibrary.asStateFlow()
    private var usbReceiverRegistered = false
    private val usbStorageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val (connected, label) = localMusicScanner.detectUsbStorage()
            val wasUsbOnly = _localMusicLibrary.value.isUsbOnlyMode
            val hadUsbTracks = _localMusicLibrary.value.usbTrackCount > 0
            _localMusicLibrary.update { current ->
                current.copy(
                    isUsbConnected = connected,
                    usbDeviceLabel = label,
                    isUsbOnlyMode = if (connected) current.isUsbOnlyMode else false,
                )
            }
            when (action) {
                Intent.ACTION_MEDIA_MOUNTED -> {
                    if (overlayState.value.isMusicPanelOpen || wasUsbOnly || _localMusicLibrary.value.tracks.isEmpty()) {
                        rescanLocalMusicLibrary()
                    }
                }
                Intent.ACTION_MEDIA_UNMOUNTED,
                Intent.ACTION_MEDIA_REMOVED,
                Intent.ACTION_MEDIA_EJECT,
                Intent.ACTION_MEDIA_BAD_REMOVAL,
                -> {
                    if (wasUsbOnly || hadUsbTracks || overlayState.value.isMusicPanelOpen) {
                        rescanLocalMusicLibrary()
                    }
                }
            }
        }
    }
    private val useLocalPlayerSource = MutableStateFlow(true)
    private val localMusicController: LocalMusicController = LocalMusicRuntime.get(application)
    val localMusicPlayback: StateFlow<LocalMusicPlaybackState> = localMusicController.state
    private var localScanJob: Job? = null

    private val overlayState = MutableStateFlow(OverlayUiState())
    private var lastPersistedOdometerMeters: Double = 0.0
    private var lastPersistedAtMs: Long = 0L
    private var previousBluetoothStatus: BluetoothStatus? = null
    private var hasAttemptedStartupAutoPlay: Boolean = false
    private var hasAttemptedStartupNightClock: Boolean = false
    private var startupAutoPlayJob: Job? = null
    private var wasMovingInSession: Boolean = false
    private var stationarySinceMs: Long = 0L
    private var tripSessionStartLocationLabel: String = ""
    private var autoSaveStationaryJob: Job? = null
    private val lastAutoLoggedDistanceByTrip = mutableMapOf<ActiveTrip, Double>()
    @Volatile private var isMapModuleEnabled: Boolean = false
    @Volatile private var speedLimitAlertSoundEnabled: Boolean = false
    @Volatile private var currentSpeedLimitValue: Int = 0
    @Volatile private var currentSpeedUnit: SpeedUnit = SpeedUnit.KMH
    private var previousSpeedLimitAlert = com.example.system.SpeedLimitAlert.NONE
    private var lastSpeedChimeAtMs: Long = 0L

    init {
        registerUsbStorageReceiver()
        localMusicController.attachUiCallbacks(
            onAudioSessionIdChanged = { sessionId ->
                if (useLocalPlayerSource.value) {
                    audioVisualizerMonitor.setAudioSessionId(sessionId)
                }
            },
            onLocalPlaybackStarted = {
                useLocalPlayerSource.value = true
                audioVisualizerMonitor.setAudioSessionId(getLocalAudioSessionId())
                audioVisualizerMonitor.setPlaybackActive(true)
            },
        )
        mediaSessionHelper.onSessionChanged = { audioVisualizerMonitor.onMediaSessionChanged() }
        osmMapRepository.onRouteProbeUpdated = { probe ->
            _serviceHealth.update { current ->
                val updated = current.routePings + (probe.providerId to probe)
                osmMapRepository.updateMeasuredRoutePings(updated)
                current.copy(routePings = updated)
            }
            _systemDiagnostics.update { it.copy(serviceHealth = _serviceHealth.value) }
        }
        weatherTracker.onWeatherProbeUpdated = { probe ->
            _serviceHealth.update { current ->
                val updated = current.weatherPings + (probe.providerId to probe)
                weatherTracker.updateMeasuredPings(updated)
                current.copy(weatherPings = updated)
            }
            _systemDiagnostics.update { it.copy(serviceHealth = _serviceHealth.value) }
        }
        viewModelScope.launch {
            val initial = preferences.settingsFlow.first()
            speedometerTracker.hydratePersistedStats(
                activeTrip = initial.activeTrip,
                odometerMeters = initial.odometerMeters,
                tripAMeters = initial.tripAMeters,
                tripADurationMs = initial.tripADurationMs,
                tripAMaxKmh = initial.tripAMaxKmh,
                tripBMeters = initial.tripBMeters,
                tripBDurationMs = initial.tripBDurationMs,
                tripBMaxKmh = initial.tripBMaxKmh,
            )
            lastPersistedOdometerMeters = initial.odometerMeters
            systemStatusMonitor.setUse24HourClock(initial.use24HourClock)
            com.example.system.BootPrefs.setLaunchOnBoot(getApplication(), initial.launchOnBoot)
            mediaSessionHelper.setDefaultMusicAppPackage(initial.defaultMusicAppPackage)
            mediaSessionHelper.setAutoWakePlayer(initial.autoWakePlayer)
            osmMapRepository.setPreferredRouteProvider(initial.routeProvider)
            weatherTracker.setPreferredProvider(initial.weatherProvider)
            isMapModuleEnabled = initial.showMapModule
            speedLimitAlertSoundEnabled = initial.speedLimitAlertSound
            currentSpeedLimitValue = initial.speedLimitValue
            currentSpeedUnit = initial.speedUnit
            val perfMode = com.example.system.DevicePerformance.resolvePerformanceMode(
                mode = initial.performanceMode,
                isLowRamDevice = com.example.system.DevicePerformance.isLowRamDevice(getApplication()),
            )
            localMusicController.updateAudioOptions(
                fadeOnPlayPause = initial.localFadeOnPlayPause,
                crossfadeSeconds = initial.localCrossfadeSeconds,
                isPerformanceMode = perfMode,
            )
            if (!initial.permissionsOnboardingShown) {
                overlayState.update { it.copy(showPermissionsOnboarding = true) }
            }
            if (localMusicScanner.hasAudioPermission() || initial.localMusicFolderUri.isNotBlank()) {
                rescanLocalMusicLibrary(initial.localMusicFolderUri)
            }
        }
        viewModelScope.launch {
            preferences.settingsFlow
                .map { Triple(it.speedLimitAlertSound, it.speedLimitValue, it.speedUnit) }
                .distinctUntilChanged()
                .collect { (sound, limit, unit) ->
                    speedLimitAlertSoundEnabled = sound
                    currentSpeedLimitValue = limit
                    currentSpeedUnit = unit
                }
        }
        viewModelScope.launch {
            preferences.settingsFlow
                .map { it.routeProvider to it.weatherProvider }
                .distinctUntilChanged()
                .collect { (routeProvider, weatherProvider) ->
                    osmMapRepository.setPreferredRouteProvider(routeProvider)
                    weatherTracker.setPreferredProvider(weatherProvider)
                    _systemDiagnostics.update {
                        it.copy(
                            selectedRouteProvider = routeProvider,
                            selectedWeatherProvider = weatherProvider,
                        )
                    }
                }
        }
        viewModelScope.launch {
            speedometerTracker.state
                .map { it.latitude to it.longitude }
                .distinctUntilChanged()
                .collect { (lat, lon) ->
                    weatherTracker.onLocationUpdated(lat, lon)
                    if (isMapModuleEnabled) {
                        osmMapRepository.onLocationUpdated(lat, lon)
                    }
                }
        }
        viewModelScope.launch {
            speedometerTracker.state
                .collect { loc ->
                    val now = System.currentTimeMillis()
                    val distanceDelta = kotlin.math.abs(loc.odometerMeters - lastPersistedOdometerMeters)
                    if (distanceDelta >= TRIP_PERSIST_DISTANCE_METERS ||
                        (loc.isMoving && now - lastPersistedAtMs >= TRIP_PERSIST_INTERVAL_MS)
                    ) {
                        persistCurrentTripStats()
                    }
                    handleAutoTripRecordingState(loc, now)
                    handleSpeedLimitSoundAlert(loc, now)
                }
        }
        viewModelScope.launch {
            systemStatusMonitor.state
                .map { it.networkType != NetworkType.OFFLINE }
                .distinctUntilChanged()
                .collect { isOnline ->
                    if (isOnline) {
                        val loc = speedometerTracker.state.value
                        weatherTracker.onNetworkAvailable(loc.latitude, loc.longitude)
                    }
                }
        }
        viewModelScope.launch {
            systemStatusMonitor.state
                .map { it.bluetoothStatus }
                .distinctUntilChanged()
                .collect { btStatus ->
                    val prev = previousBluetoothStatus
                    previousBluetoothStatus = btStatus
                    if (prev != null &&
                        prev != BluetoothStatus.CONNECTED &&
                        btStatus == BluetoothStatus.CONNECTED &&
                        uiState.value.settings.btAutoPlay
                    ) {
                        val defaultPkg = uiState.value.settings.defaultMusicAppPackage
                        val isBuiltInDefault = defaultPkg.isBlank() ||
                            defaultPkg == LocalMusicConstants.LOCAL_SOURCE_PACKAGE
                        if (isBuiltInDefault &&
                            useLocalPlayerSource.value &&
                            (localMusicController.state.value.hasLoadedTrack ||
                                _localMusicLibrary.value.tracks.isNotEmpty() ||
                                localMusicScanner.hasAudioPermission())
                        ) {
                            localMusicController.playCurrentOrResume(_localMusicLibrary.value.tracks)
                        } else {
                            mediaSessionHelper.play(allowActivityWake = false)
                        }
                    }
                }
        }
        viewModelScope.launch {
            combine(
                mediaSessionHelper.state.map { it.isPlaying }.distinctUntilChanged(),
                localMusicController.state.map { it.isPlaying }.distinctUntilChanged(),
                useLocalPlayerSource,
            ) { externalPlaying, localPlaying, usingLocal ->
                if (usingLocal) localPlaying else (externalPlaying || localPlaying)
            }.distinctUntilChanged()
                .collect { playing ->
                    audioVisualizerMonitor.setPlaybackActive(playing)
                }
        }
        viewModelScope.launch {
            preferences.settingsFlow
                .map { Triple(it.localFadeOnPlayPause, it.localCrossfadeSeconds, it.performanceMode) }
                .distinctUntilChanged()
                .collect { (fade, crossfade, perf) ->
                    val resolvedPerf = com.example.system.DevicePerformance.resolvePerformanceMode(
                        mode = perf,
                        isLowRamDevice = com.example.system.DevicePerformance.isLowRamDevice(getApplication()),
                    )
                    localMusicController.updateAudioOptions(
                        fadeOnPlayPause = fade,
                        crossfadeSeconds = crossfade,
                        isPerformanceMode = resolvedPerf,
                    )
                }
        }
        viewModelScope.launch {
            preferences.settingsFlow
                .map { it.navigationAppPackage }
                .distinctUntilChanged()
                .collect { pkg ->
                    NavigationNotificationRepository.setPreferredPackage(pkg)
                    HeadUnitNotificationListenerService.refreshNavigationNotifications(getApplication())
                }
        }
        viewModelScope.launch {
            preferences.settingsFlow
                .map { it.use24HourClock }
                .distinctUntilChanged()
                .collect { use24h ->
                    systemStatusMonitor.setUse24HourClock(use24h)
                }
        }
        viewModelScope.launch {
            preferences.settingsFlow
                .map { it.showPhoneNotifications }
                .distinctUntilChanged()
                .collect { enabled ->
                    NavigationNotificationRepository.setShowPhoneNotifications(enabled)
                    HeadUnitNotificationListenerService.refreshNavigationNotifications(getApplication())
                }
        }
        viewModelScope.launch {
            preferences.settingsFlow
                .map { it.defaultMusicAppPackage }
                .distinctUntilChanged()
                .collect { pkg ->
                    mediaSessionHelper.setDefaultMusicAppPackage(pkg)
                }
        }
        viewModelScope.launch {
            preferences.settingsFlow
                .map { it.autoWakePlayer }
                .distinctUntilChanged()
                .collect { enabled ->
                    mediaSessionHelper.setAutoWakePlayer(enabled)
                }
        }
    }

    private val appsSnapshot = combine(
        installedAppsRepository.apps,
        installedAppsRepository.isLoading,
    ) { apps, loading ->
        AppsUiSnapshot(apps = apps, isLoading = loading)
    }

    val audioSpectrum: StateFlow<AudioSpectrumState> = audioVisualizerMonitor.state
    val mediaPositionMs: StateFlow<Long> = combine(
        mediaSessionHelper.positionMs,
        localMusicController.positionMs,
        useLocalPlayerSource,
        localMusicController.state.map { it.hasLoadedTrack }.distinctUntilChanged(),
        _localMusicLibrary.map { it.tracks.isNotEmpty() }.distinctUntilChanged(),
    ) { externalPos, localPos, usingLocal, hasLocal, hasLibrary ->
        if (usingLocal && (hasLocal || hasLibrary)) localPos else externalPos
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = 0L,
    )
    val mediaDiagnostics: StateFlow<MediaDiagnosticsState> = mediaSessionHelper.diagnostics
    private val _serviceHealth = MutableStateFlow(ServiceHealthState())
    private var servicePingJob: Job? = null
    private val _systemDiagnostics = MutableStateFlow(SystemDiagnosticsState())
    val systemDiagnostics: StateFlow<SystemDiagnosticsState> = _systemDiagnostics.asStateFlow()
    val navigationNotification: StateFlow<NavigationNotificationState> = NavigationNotificationRepository.state
    val phoneNotifications: StateFlow<List<PhoneNotificationState>> = NavigationNotificationRepository.phoneNotifications
    val offlineCities: StateFlow<List<OfflineCityPack>> = offlineAreaRepository.cityPacks
    val offlineWeatherCache: StateFlow<OfflineWeatherCache> = offlineAreaRepository.weatherCache
    val autoCachedStreetCount: StateFlow<Int> = offlineAreaRepository.autoCachedCount
    val offlineDownloadState: StateFlow<OfflineDownloadState> = offlineAreaRepository.downloadState
    val osmMapState: StateFlow<OsmMapUiState> = osmMapRepository.uiState
    val osmTileVersion: StateFlow<Long> = osmMapRepository.tileVersion
    val osmTilePrefetchState: StateFlow<OsmTilePrefetchState> = osmMapRepository.tilePrefetchState
    val savedPlaces: StateFlow<SavedPlacesState> = savedPlacesRepository.state

    private val resolvedAppsSnapshot = combine(
        appsSnapshot,
        preferences.settingsFlow.distinctUntilChanged { old, new ->
            old.quickAppPackages == new.quickAppPackages &&
                old.hasCustomizedQuickApps == new.hasCustomizedQuickApps &&
                old.navigationAppPackage == new.navigationAppPackage &&
                old.defaultMusicAppPackage == new.defaultMusicAppPackage &&
                old.eqAppId == new.eqAppId &&
                old.bluetoothPlayerAppId == new.bluetoothPlayerAppId
        },
    ) { apps, settings ->
        val resolvedQuickApps = resolveQuickApps(settings, apps.apps)
        val appsByPackage = apps.apps.groupBy { it.packageName }
        ResolvedAppsSnapshot(
            apps = apps.apps,
            isLoading = apps.isLoading,
            quickApps = resolvedQuickApps,
            quickAppIds = resolvedQuickApps.map { it.id }.toSet(),
            selectedNavigationApp = settings.navigationAppPackage
                .takeIf { it.isNotBlank() }
                ?.let { pkg -> appsByPackage[pkg]?.firstOrNull() },
            selectedDefaultMusicApp = settings.defaultMusicAppPackage
                .takeIf { it.isNotBlank() && it != LocalMusicConstants.LOCAL_SOURCE_PACKAGE }
                ?.let { pkg -> appsByPackage[pkg]?.firstOrNull() }
                ?: BUILT_IN_MUSIC_APP,
            selectedEqApp = resolveAppByKey(settings.eqAppId, apps.apps),
            selectedBluetoothPlayerApp = resolveAppByKey(settings.bluetoothPlayerAppId, apps.apps),
        )
    }

    private val mergedMediaState = combine(
        mediaSessionHelper.state,
        localMusicController.state,
        useLocalPlayerSource,
        _localMusicLibrary,
    ) { external, local, usingLocal, localLibrary ->
        mergeMediaState(
            external = external,
            local = local,
            usingLocal = usingLocal,
            localLibrary = localLibrary,
        )
    }

    private val hardwareSnapshot = combine(
        systemStatusMonitor.state,
        speedometerTracker.state,
        weatherTracker.state,
        mergedMediaState,
    ) { system, location, weather, media ->
        HardwareSnapshot(
            system = system,
            location = location,
            weather = weather,
            media = media,
        )
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        hardwareSnapshot,
        preferences.settingsFlow,
        resolvedAppsSnapshot,
        overlayState,
        driveJournalRepository.entries,
    ) { hardware, settings, resolvedApps, overlay, journalEntries ->
        LauncherUiState(
            systemStatus = hardware.system,
            locationSpeed = hardware.location,
            weather = hardware.weather,
            media = hardware.media,
            settings = settings,
            journalEntries = journalEntries,
            installedApps = resolvedApps.apps,
            quickApps = resolvedApps.quickApps,
            quickAppIds = resolvedApps.quickAppIds,
            selectedNavigationApp = resolvedApps.selectedNavigationApp,
            selectedDefaultMusicApp = resolvedApps.selectedDefaultMusicApp,
            selectedEqApp = resolvedApps.selectedEqApp,
            selectedBluetoothPlayerApp = resolvedApps.selectedBluetoothPlayerApp,
            isLoadingApps = resolvedApps.isLoading,
            isAppDrawerOpen = overlay.isAppDrawerOpen,
            isMusicPanelOpen = overlay.isMusicPanelOpen,
            appSearchQuery = overlay.appSearchQuery,
            isPlaylistOpen = overlay.isPlaylistOpen,
            isQuickAppsPickerOpen = overlay.isQuickAppsPickerOpen,
            isAppSettingsOpen = overlay.isAppSettingsOpen,
            isNavAppPickerOpen = overlay.isNavAppPickerOpen,
            isRailOrderOpen = overlay.isRailOrderOpen,
            isJournalOpen = overlay.isJournalOpen,
            isNightClockOpen = overlay.isNightClockOpen,
            isMusicPlayerPickerOpen = overlay.isMusicPlayerPickerOpen,
            isEqAppPickerOpen = overlay.isEqAppPickerOpen,
            isBluetoothPlayerPickerOpen = overlay.isBluetoothPlayerPickerOpen,
            showPermissionsOnboarding = overlay.showPermissionsOnboarding,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LauncherUiState(
            systemStatus = systemStatusMonitor.state.value,
            locationSpeed = speedometerTracker.state.value,
            weather = weatherTracker.state.value,
            media = mediaSessionHelper.state.value,
        ),
    )

    fun onStart() {
        systemStatusMonitor.start()
        speedometerTracker.start()
        mediaSessionHelper.start()
        HeadUnitNotificationListenerService.refreshNavigationNotifications(getApplication())
        audioVisualizerMonitor.start()
        installedAppsRepository.start()
        val hasAudio = localMusicScanner.hasAudioPermission()
        _localMusicLibrary.update { it.copy(hasAudioPermission = hasAudio) }
        val folderUri = uiState.value.settings.localMusicFolderUri
        if ((hasAudio || folderUri.isNotBlank()) &&
            !_localMusicLibrary.value.isScanning &&
            _localMusicLibrary.value.tracks.isEmpty() &&
            !localMusicController.state.value.hasLoadedTrack
        ) {
            rescanLocalMusicLibrary(folderUri)
        }
        maybeOpenStartupNightClock()
        maybeTriggerStartupAutoPlay()
        AppUpdateManager.maybeAutoCheck(getApplication(), BuildConfig.VERSION_NAME)
    }

    private fun maybeOpenStartupNightClock() {
        if (hasAttemptedStartupNightClock) return
        hasAttemptedStartupNightClock = true
        viewModelScope.launch {
            if (preferences.settingsFlow.first().openNightClockOnStart) {
                openNightClock()
            }
        }
    }

    private fun maybeTriggerStartupAutoPlay() {
        if (hasAttemptedStartupAutoPlay) return
        hasAttemptedStartupAutoPlay = true
        startupAutoPlayJob = viewModelScope.launch {
            val initialSettings = preferences.settingsFlow.first()
            if (!initialSettings.autoPlayOnStart) return@launch
            val isBuiltInDefault = initialSettings.defaultMusicAppPackage.isBlank() ||
                initialSettings.defaultMusicAppPackage == LocalMusicConstants.LOCAL_SOURCE_PACKAGE
            if (useLocalPlayerSource.value && isBuiltInDefault) {
                if (localMusicController.state.value.isPlaying) return@launch
                var requestedPlay = false
                for (attempt in 0 until STARTUP_LOCAL_AUTO_PLAY_MAX_ATTEMPTS) {
                    if (!preferences.settingsFlow.first().autoPlayOnStart) return@launch
                    if (!useLocalPlayerSource.value) return@launch
                    if (localMusicController.state.value.isPlaying) return@launch

                    val currentTracks = _localMusicLibrary.value.tracks
                    val hasLoaded = localMusicController.state.value.hasLoadedTrack
                    if (hasLoaded || currentTracks.isNotEmpty()) {
                        if (!hasLoaded) {
                            localMusicController.preloadLibraryIfIdle(currentTracks)
                        }
                        if (!requestedPlay) {
                            requestedPlay = true
                            localMusicController.playCurrentOrResume(currentTracks)
                        }
                        // Allow ExoPlayer to prepare/buffer cleanly before re-checking.
                        delay(STARTUP_LOCAL_AUTO_PLAY_RETRY_MS)
                        if (localMusicController.state.value.isPlaying) return@launch
                        if (localMusicController.state.value.isBuffering) continue
                        localMusicController.playCurrentOrResume(currentTracks)
                        continue
                    }

                    val canScan = localMusicScanner.hasAudioPermission() ||
                        initialSettings.localMusicFolderUri.isNotBlank()
                    if (!canScan) {
                        // Fall back to external media session only if we cannot access local audio.
                        break
                    }
                    if (!_localMusicLibrary.value.isScanning &&
                        (attempt == 0 || attempt == 4 || attempt == 10)
                    ) {
                        rescanLocalMusicLibrary(initialSettings.localMusicFolderUri)
                    }
                    delay(STARTUP_LOCAL_AUTO_PLAY_RETRY_MS)
                }
                if (localMusicController.state.value.isPlaying || localMusicController.state.value.hasLoadedTrack) {
                    return@launch
                }
            }
            if (!mediaSessionHelper.state.value.isPlaying && !isBuiltInDefault) {
                mediaSessionHelper.selectSession(initialSettings.defaultMusicAppPackage)
            }
            if (!mediaSessionHelper.state.value.isPlaying) {
                mediaSessionHelper.play(allowActivityWake = false)
            }
            repeat(STARTUP_AUTO_PLAY_MAX_ATTEMPTS) {
                delay(STARTUP_AUTO_PLAY_RETRY_MS)
                if (mediaSessionHelper.state.value.isPlaying) return@launch
                if (!preferences.settingsFlow.first().autoPlayOnStart) return@launch
                if (mediaSessionHelper.state.value.hasActiveSession) {
                    mediaSessionHelper.play(allowActivityWake = false)
                }
            }
        }
    }

    fun onResume() {
        systemStatusMonitor.refreshAll()
        mediaSessionHelper.refreshPermissionAndSessions()
        HeadUnitNotificationListenerService.refreshNavigationNotifications(getApplication())
        audioVisualizerMonitor.start()
        speedometerTracker.start()
        val loc = speedometerTracker.state.value
        weatherTracker.onLocationUpdated(loc.latitude, loc.longitude, force = false)
    }

    fun onStop() {
        autoSaveStationaryJob?.cancel()
        autoSaveStationaryJob = null
        autoSaveActiveTripIfEligible(autoRecorded = true)
        persistCurrentTripStats()
        localMusicController.saveStateSnapshot()
        systemStatusMonitor.stop()
        speedometerTracker.stop()
        weatherTracker.cancel()
        osmMapRepository.cancelPending()
        audioVisualizerMonitor.stop()
        mediaSessionHelper.stop()
        installedAppsRepository.stop()
    }

    fun onPermissionsUpdated() {
        systemStatusMonitor.refreshNetwork()
        systemStatusMonitor.refreshBluetooth()
        HeadUnitNotificationListenerService.refreshNavigationNotifications(getApplication())
        audioVisualizerMonitor.onPermissionUpdated()
        speedometerTracker.start()
        val loc = speedometerTracker.state.value
        weatherTracker.onLocationUpdated(loc.latitude, loc.longitude, force = false)
        val hasAudio = localMusicScanner.hasAudioPermission()
        _localMusicLibrary.update { it.copy(hasAudioPermission = hasAudio) }
        if (hasAudio && !_localMusicLibrary.value.isScanning &&
            (_localMusicLibrary.value.tracks.isEmpty() || _localMusicLibrary.value.lastScanMs == 0L)
        ) {
            rescanLocalMusicLibrary()
        }
        refreshSystemDiagnostics()
    }

    fun dismissPermissionsOnboarding() {
        overlayState.update { it.copy(showPermissionsOnboarding = false) }
        viewModelScope.launch {
            preferences.setPermissionsOnboardingShown(true)
        }
    }

    fun refreshWeather() {
        val loc = speedometerTracker.state.value
        weatherTracker.onLocationUpdated(loc.latitude, loc.longitude, force = true)
    }

    fun setOfflineDownloadRadius(radiusKm: Int) = offlineAreaRepository.setDownloadRadiusKm(radiusKm)

    fun getCachedOsmTile(zoom: Int, x: Int, y: Int, isDark: Boolean): OsmCachedTile? =
        osmMapRepository.getCachedTileEntry(zoom, x, y, isDark)

    fun requestOsmTile(zoom: Int, x: Int, y: Int, isDark: Boolean) =
        osmMapRepository.requestTile(zoom, x, y, isDark)

    fun clearOsmTileCache() {
        osmMapRepository.clearTileCache {
            refreshSystemDiagnostics()
        }
    }

    fun updateOsmSearchQuery(query: String) = osmMapRepository.updateQuery(query)

    fun clearOsmSearch() = osmMapRepository.clearSearch()

    fun searchOsmPlaces() {
        val loc = speedometerTracker.state.value
        osmMapRepository.searchPlaces(
            rawQuery = osmMapRepository.uiState.value.query,
            nearLat = loc.latitude,
            nearLon = loc.longitude,
        )
    }

    fun selectOsmSearchResult(result: OsmSearchResult) {
        routeOnMapTo(result.point, result.displayName)
    }

    fun routeOnMapTo(destination: GeoPoint, label: String = "") {
        val loc = speedometerTracker.state.value
        val origin = if (loc.latitude != null && loc.longitude != null) {
            GeoPoint(loc.latitude, loc.longitude)
        } else {
            osmMapRepository.reportRouteError("Waiting for GPS location to calculate directions.")
            return
        }
        val destLabel = label.ifBlank {
            String.format(java.util.Locale.US, "%.4f, %.4f", destination.lat, destination.lon)
        }
        osmMapRepository.requestRoute(
            from = origin,
            to = destination,
            destinationName = destLabel,
        )
        savedPlacesRepository.recordRecent(destLabel, destination)
    }

    fun setHomePlace(label: String, point: GeoPoint) = savedPlacesRepository.setHome(label, point)

    fun setWorkPlace(label: String, point: GeoPoint) = savedPlacesRepository.setWork(label, point)

    fun clearHomePlace() = savedPlacesRepository.clearHome()

    fun clearWorkPlace() = savedPlacesRepository.clearWork()

    fun clearRecentPlaces() = savedPlacesRepository.clearRecents()

    fun precacheCurrentAreaTiles(): Boolean {
        val loc = speedometerTracker.state.value
        val lat = loc.latitude ?: return false
        val lon = loc.longitude ?: return false
        val radiusKm = offlineAreaRepository.downloadState.value.radiusKm
        osmMapRepository.precacheAreaTiles(GeoPoint(lat, lon), radiusKm)
        return true
    }

    fun cancelTilePrefetch() = osmMapRepository.cancelTilePrefetch()

    fun onTrimMemory(isCritical: Boolean) {
        osmMapRepository.trimMemory(isCritical)
        mediaSessionHelper.trimMemory(isCritical)
        localMusicController.onTrimMemory()
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { preferences.setKeepScreenOn(enabled) }
    }

    fun setSpeedLimitAlertSound(enabled: Boolean) {
        speedLimitAlertSoundEnabled = enabled
        viewModelScope.launch { preferences.setSpeedLimitAlertSound(enabled) }
    }

    fun dismissSetupChecklist() {
        viewModelScope.launch { preferences.setSetupChecklistDismissed(true) }
    }

    fun resetSetupChecklist() {
        viewModelScope.launch { preferences.setSetupChecklistDismissed(false) }
    }

    suspend fun exportSettingsJson(): String = preferences.exportSettingsJson()

    suspend fun importSettingsJson(rawJson: String): Boolean = preferences.importSettingsJson(rawJson)

    fun resetSettingsToDefaults() {
        viewModelScope.launch {
            preferences.resetToDefaults()
            isMapModuleEnabled = false
            speedLimitAlertSoundEnabled = false
            osmMapRepository.clearRoute()
            osmMapRepository.cancelPending()
        }
    }

    private fun handleSpeedLimitSoundAlert(loc: LocationSpeedState, nowMs: Long) {
        val alert = SpeedometerTracker.evaluateSpeedLimitAlert(
            displaySpeed = if (currentSpeedUnit == SpeedUnit.KMH) loc.speedKmh else loc.speedMph,
            speedLimitValue = currentSpeedLimitValue,
            useImperial = currentSpeedUnit == SpeedUnit.MPH,
        )
        val justExceeded = alert == com.example.system.SpeedLimitAlert.EXCEEDED &&
            previousSpeedLimitAlert != com.example.system.SpeedLimitAlert.EXCEEDED
        previousSpeedLimitAlert = alert
        if (justExceeded && speedLimitAlertSoundEnabled && nowMs - lastSpeedChimeAtMs >= SPEED_CHIME_COOLDOWN_MS) {
            lastSpeedChimeAtMs = nowMs
            viewModelScope.launch(Dispatchers.Default) {
                runCatching {
                    val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 180)
                    delay(260L)
                    tone.release()
                }
            }
        }
    }

    fun toggleOsmRouteSteps() = osmMapRepository.toggleStepsExpanded()

    fun clearOsmRoute() = osmMapRepository.clearRoute()

    fun clearAutoCachedStreets() = offlineAreaRepository.clearAutoCachedStreets()

    fun deleteOfflineCity(packId: String) = offlineAreaRepository.deleteCityPack(packId)

    /**
     * Downloads nearby street names and a 12–24 hour forecast around the current GPS fix.
     * Returns false when no GPS fix is available yet so the UI can inform the driver.
     */
    fun downloadCurrentOfflineArea(): Boolean {
        val loc = speedometerTracker.state.value
        val lat = loc.latitude ?: return false
        val lon = loc.longitude ?: return false
        val radiusKm = offlineAreaRepository.downloadState.value.radiusKm
        val cityHint = weatherTracker.state.value.cityName
        viewModelScope.launch {
            val result = offlineAreaRepository.downloadCityArea(
                latitude = lat,
                longitude = lon,
                radiusKm = radiusKm,
                cityHint = cityHint,
                fetchForecast = weatherTracker::fetchForecastForDownload,
                resolveCityName = weatherTracker::resolveCityNameForDownload,
            )
            if (result.isSuccess) {
                weatherTracker.onLocationUpdated(lat, lon, force = false)
            }
        }
        return true
    }

    fun refreshOfflineCity(packId: String) {
        viewModelScope.launch {
            val result = offlineAreaRepository.refreshCityPack(
                packId = packId,
                fetchForecast = weatherTracker::fetchForecastForDownload,
                resolveCityName = weatherTracker::resolveCityNameForDownload,
            )
            if (result.isSuccess) {
                val loc = speedometerTracker.state.value
                weatherTracker.onLocationUpdated(loc.latitude, loc.longitude, force = false)
            }
        }
    }

    // Theme & unit preferences
    fun cycleThemeMode() {
        setThemeMode(uiState.value.settings.themeMode.next())
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
        }
    }

    fun setDashboardTheme(theme: DashboardTheme) {
        viewModelScope.launch {
            preferences.setDashboardTheme(theme)
        }
    }

    fun setRailPosition(position: RailPosition) {
        viewModelScope.launch {
            preferences.setRailPosition(position)
        }
    }

    fun setRailAlignment(alignment: RailAlignment) {
        viewModelScope.launch {
            preferences.setRailAlignment(alignment)
        }
    }

    fun setNightClockStyle(style: NightClockStyle) {
        viewModelScope.launch {
            preferences.setNightClockStyle(style)
        }
    }

    fun toggleSpeedometerClockMode() {
        viewModelScope.launch {
            val next = !uiState.value.settings.showClockOnSpeedometer
            preferences.setShowClockOnSpeedometer(next)
        }
    }

    fun setDashboardClockStyle(style: NightClockStyle) {
        viewModelScope.launch {
            preferences.setDashboardClockStyle(style)
        }
    }

    fun setSpeedometerStyle(style: SpeedometerStyle) {
        viewModelScope.launch {
            preferences.setSpeedometerStyle(style)
        }
    }

    fun setOpenNightClockOnStart(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setOpenNightClockOnStart(enabled)
        }
    }

    fun updateNightClockConfig(config: NightClockConfig) {
        viewModelScope.launch {
            preferences.setNightClockConfig(config)
        }
    }

    fun setShowShamsiDate(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setShowShamsiDate(enabled)
        }
    }

    fun setShamsiOnlyDate(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setShamsiOnlyDate(enabled)
        }
    }

    fun setShowPhoneNotifications(enabled: Boolean) {
        NavigationNotificationRepository.setShowPhoneNotifications(enabled)
        HeadUnitNotificationListenerService.refreshNavigationNotifications(getApplication())
        viewModelScope.launch {
            preferences.setShowPhoneNotifications(enabled)
        }
    }

    fun setAutoWakePlayer(enabled: Boolean) {
        mediaSessionHelper.setAutoWakePlayer(enabled)
        viewModelScope.launch {
            preferences.setAutoWakePlayer(enabled)
        }
    }

    fun setLaunchOnBoot(enabled: Boolean) {
        com.example.system.BootPrefs.setLaunchOnBoot(getApplication(), enabled)
        viewModelScope.launch {
            preferences.setLaunchOnBoot(enabled)
        }
    }

    fun toggleSpeedUnit() {
        val nextUnit = if (uiState.value.settings.speedUnit == SpeedUnit.KMH) {
            SpeedUnit.MPH
        } else {
            SpeedUnit.KMH
        }
        setSpeedUnit(nextUnit)
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        viewModelScope.launch {
            preferences.setSpeedUnit(unit)
        }
    }

    fun setSpeedLimitValue(limit: Int) {
        viewModelScope.launch {
            preferences.setSpeedLimitValue(limit)
        }
    }

    /**
     * Resets the currently active trip (A or B) and auto-logs trips >= 100 m to the Drive Journal
     * if they contain unlogged distance. Returns true when a completed trip was saved.
     */
    fun resetTrip(): Boolean {
        val snapshot = speedometerTracker.resetTrip()
        persistCurrentTripStats()
        autoSaveStationaryJob?.cancel()
        autoSaveStationaryJob = null
        wasMovingInSession = false
        stationarySinceMs = 0L
        val startLoc = tripSessionStartLocationLabel
        tripSessionStartLocationLabel = ""
        if (snapshot != null) {
            val previouslyLogged = lastAutoLoggedDistanceByTrip[snapshot.trip] ?: 0.0
            lastAutoLoggedDistanceByTrip[snapshot.trip] = 0.0
            if (snapshot.distanceMeters >= AUTO_JOURNAL_MIN_DISTANCE_METERS &&
                (snapshot.distanceMeters - previouslyLogged) >= AUTO_JOURNAL_MIN_DISTANCE_METERS
            ) {
                recordTripSnapshot(snapshot, startLoc, autoRecorded = true)
                return true
            }
        }
        return false
    }

    fun switchActiveTrip(trip: ActiveTrip) {
        speedometerTracker.switchActiveTrip(trip)
        persistCurrentTripStats()
    }

    fun saveCurrentTripToJournal(): Boolean {
        val snapshot = speedometerTracker.captureCurrentTripSnapshot() ?: return false
        recordTripSnapshot(snapshot, tripSessionStartLocationLabel, autoRecorded = false)
        lastAutoLoggedDistanceByTrip[snapshot.trip] = snapshot.distanceMeters
        return true
    }

    private fun handleAutoTripRecordingState(loc: LocationSpeedState, nowMs: Long) {
        if (loc.isMoving) {
            if (tripSessionStartLocationLabel.isBlank()) {
                tripSessionStartLocationLabel = buildCurrentLocationLabel()
            }
            wasMovingInSession = true
            stationarySinceMs = 0L
            autoSaveStationaryJob?.cancel()
            autoSaveStationaryJob = null
        } else if (wasMovingInSession && stationarySinceMs == 0L) {
            stationarySinceMs = nowMs
            autoSaveStationaryJob?.cancel()
            autoSaveStationaryJob = viewModelScope.launch {
                delay(AUTO_JOURNAL_STATIONARY_MS)
                autoSaveActiveTripIfEligible(autoRecorded = true)
            }
        }
    }

    private fun autoSaveActiveTripIfEligible(autoRecorded: Boolean) {
        val snapshot = speedometerTracker.captureCurrentTripSnapshot() ?: return
        val previouslyLogged = lastAutoLoggedDistanceByTrip[snapshot.trip] ?: 0.0
        val unloggedDelta = snapshot.distanceMeters - previouslyLogged
        if (snapshot.distanceMeters < AUTO_JOURNAL_MIN_DISTANCE_METERS ||
            unloggedDelta < AUTO_JOURNAL_MIN_DISTANCE_METERS
        ) {
            return
        }
        recordTripSnapshot(snapshot, tripSessionStartLocationLabel, autoRecorded = autoRecorded)
        lastAutoLoggedDistanceByTrip[snapshot.trip] = snapshot.distanceMeters
        wasMovingInSession = false
        stationarySinceMs = 0L
    }

    private fun recordTripSnapshot(
        snapshot: com.example.system.CompletedTripSnapshot,
        startLocation: String,
        autoRecorded: Boolean,
    ) {
        val endLocation = buildCurrentLocationLabel()
        val location = when {
            startLocation.isNotBlank() && endLocation.isNotBlank() && startLocation != endLocation ->
                "$startLocation → $endLocation"
            endLocation.isNotBlank() -> endLocation
            startLocation.isNotBlank() -> startLocation
            else -> ""
        }
        val tripName = if (snapshot.trip == ActiveTrip.TRIP_A) "Trip A" else "Trip B"
        val title = if (autoRecorded) "Auto · $tripName" else tripName
        driveJournalRepository.addEntry(
            JournalEntry(
                tag = JournalTag.DRIVE,
                timestampMs = snapshot.endedAtMs,
                title = title,
                distanceMeters = snapshot.distanceMeters,
                durationMs = snapshot.durationMs,
                maxSpeedKmh = snapshot.maxSpeedKmh,
                avgSpeedKmh = snapshot.avgSpeedKmh,
                locationLabel = location,
                odometerMeters = snapshot.odometerMeters,
            ),
        )
    }

    fun addManualJournalEntry(tag: JournalTag, title: String, note: String) {
        val cleanTitle = title.trim()
        val cleanNote = note.trim()
        if (cleanTitle.isEmpty() && cleanNote.isEmpty()) return
        val loc = speedometerTracker.state.value
        driveJournalRepository.addEntry(
            JournalEntry(
                tag = tag,
                timestampMs = System.currentTimeMillis(),
                title = cleanTitle.ifBlank { tag.name.lowercase().replaceFirstChar { it.uppercase() } },
                note = cleanNote,
                locationLabel = buildCurrentLocationLabel(),
                odometerMeters = loc.odometerMeters,
            ),
        )
    }

    fun updateJournalEntry(entry: JournalEntry) {
        driveJournalRepository.updateEntry(entry)
    }

    fun exportJournalCsv(): String = DriveJournalUtils.exportToCsv(driveJournalRepository.entries.value)

    fun deleteJournalEntry(id: String) {
        driveJournalRepository.deleteEntry(id)
    }

    fun openJournal() {
        overlayState.update {
            it.copy(
                isJournalOpen = true,
                isNightClockOpen = false,
                isAppDrawerOpen = false,
                isMusicPanelOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
                isEqAppPickerOpen = false,
                isBluetoothPlayerPickerOpen = false,
            )
        }
    }

    fun closeJournal() {
        overlayState.update { it.copy(isJournalOpen = false) }
    }

    fun openNightClock() {
        overlayState.update {
            it.copy(
                isNightClockOpen = true,
                isJournalOpen = false,
                isAppDrawerOpen = false,
                isMusicPanelOpen = false,
                isAppSettingsOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
                isEqAppPickerOpen = false,
                isBluetoothPlayerPickerOpen = false,
            )
        }
    }

    fun closeNightClock() {
        overlayState.update { it.copy(isNightClockOpen = false) }
    }

    fun setAutoSunsetTheme(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoSunsetTheme(enabled)
        }
    }

    fun setAutoShowNavCard(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoShowNavCard(enabled)
        }
    }

    fun setShowMapModule(enabled: Boolean) {
        isMapModuleEnabled = enabled
        if (!enabled) {
            osmMapRepository.clearRoute()
            osmMapRepository.cancelPending()
        }
        viewModelScope.launch {
            preferences.setShowMapModule(enabled)
        }
    }

    fun setBtAutoPlay(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBtAutoPlay(enabled)
        }
    }

    fun setAutoPlayOnStart(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoPlayOnStart(enabled)
        }
    }

    fun toggleDrawerAppHidden(appId: String) {
        val cleaned = appId.trim()
        if (cleaned.isEmpty()) return
        val current = uiState.value.settings.hiddenDrawerAppIds
        val updated = if (cleaned in current) current - cleaned else current + cleaned
        viewModelScope.launch {
            preferences.setHiddenDrawerAppIds(updated)
        }
    }

    fun toggleClockFormat() {
        val next = !uiState.value.settings.use24HourClock
        systemStatusMonitor.setUse24HourClock(next)
        viewModelScope.launch {
            preferences.setUse24HourClock(next)
        }
    }

    fun setFullscreenEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setFullscreenEnabled(enabled)
        }
    }

    fun setVisualizerStyle(style: VisualizerStyle) {
        viewModelScope.launch {
            preferences.setVisualizerStyle(style)
        }
    }

    fun setVisualizerIdleMode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setVisualizerIdleMode(enabled)
        }
    }

    fun setVisualizerIntensity(intensity: Float) {
        viewModelScope.launch {
            preferences.setVisualizerIntensity(intensity)
        }
    }

    fun setVisualizerScale(scale: Float) {
        viewModelScope.launch {
            preferences.setVisualizerScale(scale)
        }
    }

    fun setVisualizerColorMode(mode: VisualizerColorMode) {
        viewModelScope.launch {
            preferences.setVisualizerColorMode(mode)
        }
    }

    fun setVisualizerManualColorArgb(argb: Long) {
        viewModelScope.launch {
            preferences.setVisualizerManualColorArgb(argb)
        }
    }

    fun setShowMediaSeekBar(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowMediaSeekBar(enabled) }
    }

    fun setShowMediaShuffle(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowMediaShuffle(enabled) }
    }

    fun setShowMediaPrevious(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowMediaPrevious(enabled) }
    }

    fun setShowMediaRewind10(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowMediaRewind10(enabled) }
    }

    fun setShowMediaForward10(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowMediaForward10(enabled) }
    }

    fun setShowMediaNext(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowMediaNext(enabled) }
    }

    fun setShowMediaRepeat(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowMediaRepeat(enabled) }
    }

    fun setShowMediaEqButton(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowMediaEqButton(enabled) }
    }

    private fun buildCurrentLocationLabel(): String {
        val w = weatherTracker.state.value
        return when {
            w.streetName.isNotBlank() && w.cityName.isNotBlank() && w.streetName != w.cityName ->
                "${w.streetName}, ${w.cityName}"
            w.streetName.isNotBlank() -> w.streetName
            w.cityName.isNotBlank() -> w.cityName
            else -> ""
        }
    }

    private fun persistCurrentTripStats() {
        val loc = speedometerTracker.state.value
        lastPersistedOdometerMeters = loc.odometerMeters
        lastPersistedAtMs = System.currentTimeMillis()
        viewModelScope.launch {
            preferences.saveTripStats(
                activeTrip = loc.activeTrip,
                odometerMeters = loc.odometerMeters,
                tripAMeters = loc.tripA.distanceMeters,
                tripADurationMs = loc.tripA.durationMs,
                tripAMaxKmh = loc.tripA.maxSpeedKmh,
                tripBMeters = loc.tripB.distanceMeters,
                tripBDurationMs = loc.tripB.durationMs,
                tripBMaxKmh = loc.tripB.maxSpeedKmh,
            )
        }
    }

    // Left sidebar button order
    fun setRailButtonOrder(order: List<RailButtonId>) {
        viewModelScope.launch {
            preferences.setRailButtonOrder(order)
        }
    }

    fun moveRailButton(id: RailButtonId, direction: Int) {
        val current = uiState.value.settings.railButtonOrder.toMutableList()
        val index = current.indexOf(id)
        if (index == -1) return
        val target = (index + direction).coerceIn(0, current.lastIndex)
        if (target == index) return
        current.removeAt(index)
        current.add(target, id)
        setRailButtonOrder(current)
    }

    fun resetRailButtonOrder() {
        setRailButtonOrder(RailButtonId.DEFAULT_ORDER)
    }

    fun toggleRailButtonVisibility(id: RailButtonId) {
        if (id == RailButtonId.SETTINGS) return
        val current = uiState.value.settings.hiddenRailButtons
        val updated = if (id in current) current - id else current + id
        viewModelScope.launch {
            preferences.setHiddenRailButtons(updated)
        }
    }

    fun openRailOrderOverlay() {
        overlayState.update {
            it.copy(
                isRailOrderOpen = true,
                isNavAppPickerOpen = false,
                isQuickAppsPickerOpen = false,
                isPlaylistOpen = false,
                isAppDrawerOpen = false,
                isMusicPlayerPickerOpen = false,
                isEqAppPickerOpen = false,
                isBluetoothPlayerPickerOpen = false,
            )
        }
    }

    fun closeRailOrderOverlay() {
        overlayState.update { it.copy(isRailOrderOpen = false) }
    }

    // App Settings overlay
    fun openAppSettings() {
        overlayState.update {
            it.copy(
                isAppSettingsOpen = true,
                isAppDrawerOpen = false,
                isMusicPanelOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
                isEqAppPickerOpen = false,
                isBluetoothPlayerPickerOpen = false,
            )
        }
    }

    fun closeAppSettings() {
        overlayState.update { it.copy(isAppSettingsOpen = false) }
    }

    // Music player picker & default music player
    fun openMusicPlayerPicker() {
        overlayState.update {
            it.copy(
                isMusicPlayerPickerOpen = true,
                isAppDrawerOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isJournalOpen = false,
                isNightClockOpen = false,
            )
        }
    }

    fun closeMusicPlayerPicker() {
        overlayState.update { it.copy(isMusicPlayerPickerOpen = false) }
    }

    fun toggleDefaultMusicApp(packageName: String) {
        val current = uiState.value.settings.defaultMusicAppPackage
        val updated = when {
            packageName == LocalMusicConstants.LOCAL_SOURCE_PACKAGE -> ""
            current == packageName -> ""
            else -> packageName
        }
        if (updated.isEmpty()) {
            useLocalPlayerSource.value = true
        }
        viewModelScope.launch {
            preferences.setDefaultMusicAppPackage(updated)
        }
    }

    // Navigation app choice & launch
    fun resolveNavigationAppOrOpenPicker(): InstalledApp? {
        val current = uiState.value
        val saved = current.selectedNavigationApp
        if (saved != null) return saved
        overlayState.update {
            it.copy(
                isNavAppPickerOpen = true,
                launchNavAfterPick = true,
                isAppDrawerOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isAppSettingsOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
            )
        }
        return null
    }

    fun openNavigationAppPickerFromSettings() {
        overlayState.update {
            it.copy(
                isNavAppPickerOpen = true,
                launchNavAfterPick = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
            )
        }
    }

    fun closeNavigationAppPicker() {
        overlayState.update {
            it.copy(isNavAppPickerOpen = false, launchNavAfterPick = false)
        }
    }

    /**
     * Persists the chosen navigation app and returns true if it should be launched right away.
     */
    fun selectNavigationApp(app: InstalledApp): Boolean {
        val shouldLaunch = overlayState.value.launchNavAfterPick
        viewModelScope.launch {
            preferences.setNavigationAppPackage(app.packageName)
        }
        overlayState.update {
            it.copy(isNavAppPickerOpen = false, launchNavAfterPick = false)
        }
        return shouldLaunch
    }

    // Equalizer (EQ) / DSP app choice & launch
    fun resolveEqAppOrOpenPicker(): InstalledApp? {
        val saved = uiState.value.selectedEqApp
        if (saved != null) return saved
        overlayState.update {
            it.copy(
                isEqAppPickerOpen = true,
                launchEqAfterPick = true,
                isAppDrawerOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isAppSettingsOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
                isBluetoothPlayerPickerOpen = false,
            )
        }
        return null
    }

    fun openEqAppPickerFromSettings() {
        overlayState.update {
            it.copy(
                isEqAppPickerOpen = true,
                launchEqAfterPick = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
                isBluetoothPlayerPickerOpen = false,
            )
        }
    }

    fun closeEqAppPicker() {
        overlayState.update {
            it.copy(isEqAppPickerOpen = false, launchEqAfterPick = false)
        }
    }

    fun selectEqApp(app: InstalledApp): Boolean {
        val shouldLaunch = overlayState.value.launchEqAfterPick
        viewModelScope.launch {
            preferences.setEqAppId(app.id)
        }
        overlayState.update {
            it.copy(isEqAppPickerOpen = false, launchEqAfterPick = false)
        }
        return shouldLaunch
    }

    // Bluetooth player app choice & launch
    fun resolveBluetoothPlayerOrOpenPicker(): InstalledApp? {
        val saved = uiState.value.selectedBluetoothPlayerApp
        if (saved != null) return saved
        overlayState.update {
            it.copy(
                isBluetoothPlayerPickerOpen = true,
                launchBtPlayerAfterPick = true,
                isAppDrawerOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isAppSettingsOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
                isEqAppPickerOpen = false,
            )
        }
        return null
    }

    fun openBluetoothPlayerPickerFromSettings() {
        overlayState.update {
            it.copy(
                isBluetoothPlayerPickerOpen = true,
                launchBtPlayerAfterPick = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
                isEqAppPickerOpen = false,
            )
        }
    }

    fun closeBluetoothPlayerPicker() {
        overlayState.update {
            it.copy(isBluetoothPlayerPickerOpen = false, launchBtPlayerAfterPick = false)
        }
    }

    fun selectBluetoothPlayerApp(app: InstalledApp): Boolean {
        val shouldLaunch = overlayState.value.launchBtPlayerAfterPick
        viewModelScope.launch {
            preferences.setBluetoothPlayerAppId(app.id)
        }
        overlayState.update {
            it.copy(isBluetoothPlayerPickerOpen = false, launchBtPlayerAfterPick = false)
        }
        return shouldLaunch
    }

    // Quick Apps pinning (keyed by exact InstalledApp.id so multi-icon apps stay independent)
    fun toggleQuickApp(appId: String) {
        val cleaned = appId.trim()
        if (cleaned.isEmpty()) return
        val currentState = uiState.value
        val currentIds = resolveQuickApps(currentState.settings, currentState.installedApps)
            .map { it.id }
        val updated = if (cleaned in currentIds) {
            currentIds.filterNot { it == cleaned }
        } else {
            currentIds + cleaned
        }
        viewModelScope.launch {
            preferences.setQuickAppPackages(updated)
        }
    }

    fun openQuickAppsPicker() {
        overlayState.update {
            it.copy(
                isQuickAppsPickerOpen = true,
                isPlaylistOpen = false,
                isAppDrawerOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
            )
        }
    }

    fun closeQuickAppsPicker() {
        overlayState.update { it.copy(isQuickAppsPickerOpen = false) }
    }

    // Playlist overlay
    fun openPlaylist() {
        mediaSessionHelper.ensureBrowseLoaded()
        overlayState.update {
            it.copy(
                isPlaylistOpen = true,
                isQuickAppsPickerOpen = false,
                isAppDrawerOpen = false,
                isAppSettingsOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
            )
        }
    }

    fun closePlaylist() {
        overlayState.update { it.copy(isPlaylistOpen = false) }
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        viewModelScope.launch { preferences.setPerformanceMode(mode) }
    }

    // Volume controls
    fun refreshVolume() {
        systemStatusMonitor.refreshVolume(force = true)
    }

    fun setVolume(level: Int, isFinal: Boolean = true) {
        systemStatusMonitor.setVolume(level, isFinal)
    }

    fun toggleMute() {
        systemStatusMonitor.toggleMute()
    }

    // App drawer & Home
    fun toggleAppDrawer() {
        overlayState.update { current ->
            val opening = !current.isAppDrawerOpen
            current.copy(
                isAppDrawerOpen = opening,
                isMusicPanelOpen = false,
                appSearchQuery = if (opening) "" else current.appSearchQuery,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isAppSettingsOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isMusicPlayerPickerOpen = false,
            )
        }
    }

    fun closeAppDrawer() {
        overlayState.update {
            it.copy(isAppDrawerOpen = false, appSearchQuery = "")
        }
    }

    fun toggleMusicPanel() {
        val opening = !overlayState.value.isMusicPanelOpen
        overlayState.update { current ->
            current.copy(
                isMusicPanelOpen = opening,
                isAppDrawerOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isAppSettingsOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isJournalOpen = false,
                isNightClockOpen = false,
                isMusicPlayerPickerOpen = false,
                isEqAppPickerOpen = false,
                isBluetoothPlayerPickerOpen = false,
            )
        }
        if (opening) {
            val hasPerm = localMusicScanner.hasAudioPermission()
            val (usbConnected, usbLabel) = localMusicScanner.detectUsbStorage()
            _localMusicLibrary.update {
                it.copy(
                    hasAudioPermission = hasPerm,
                    isUsbConnected = usbConnected,
                    usbDeviceLabel = usbLabel,
                    isUsbOnlyMode = if (usbConnected) it.isUsbOnlyMode else false,
                )
            }
            if (_localMusicLibrary.value.tracks.isEmpty() && !_localMusicLibrary.value.isScanning &&
                (hasPerm || uiState.value.settings.localMusicFolderUri.isNotBlank() || usbConnected)
            ) {
                rescanLocalMusicLibrary()
            }
        }
    }

    fun openMusicPanel() {
        overlayState.update { current ->
            current.copy(
                isMusicPanelOpen = true,
                isAppDrawerOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isAppSettingsOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isJournalOpen = false,
                isNightClockOpen = false,
                isMusicPlayerPickerOpen = false,
                isEqAppPickerOpen = false,
                isBluetoothPlayerPickerOpen = false,
            )
        }
        val hasPerm = localMusicScanner.hasAudioPermission()
        val (usbConnected, usbLabel) = localMusicScanner.detectUsbStorage()
        _localMusicLibrary.update {
            it.copy(
                hasAudioPermission = hasPerm,
                isUsbConnected = usbConnected,
                usbDeviceLabel = usbLabel,
                isUsbOnlyMode = if (usbConnected) it.isUsbOnlyMode else false,
            )
        }
        if (_localMusicLibrary.value.tracks.isEmpty() && !_localMusicLibrary.value.isScanning &&
            (hasPerm || uiState.value.settings.localMusicFolderUri.isNotBlank() || usbConnected)
        ) {
            rescanLocalMusicLibrary()
        }
    }

    fun closeMusicPanel() {
        overlayState.update { it.copy(isMusicPanelOpen = false) }
    }

    fun toggleUsbMusicMode() {
        val (usbConnected, usbLabel) = localMusicScanner.detectUsbStorage()
        val current = _localMusicLibrary.value
        if (!usbConnected) {
            _localMusicLibrary.update {
                it.copy(
                    isUsbConnected = false,
                    usbDeviceLabel = "",
                    isUsbOnlyMode = false,
                )
            }
            return
        }
        if (current.isUsbOnlyMode) {
            _localMusicLibrary.update {
                it.copy(
                    isUsbConnected = true,
                    usbDeviceLabel = usbLabel,
                    isUsbOnlyMode = false,
                )
            }
        } else {
            _localMusicLibrary.update {
                it.copy(
                    isUsbConnected = true,
                    usbDeviceLabel = usbLabel,
                    isUsbOnlyMode = true,
                )
            }
            rescanLocalMusicLibrary()
        }
    }

    private fun registerUsbStorageReceiver() {
        if (usbReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            addDataScheme("file")
        }
        runCatching {
            ContextCompat.registerReceiver(
                getApplication(),
                usbStorageReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
            usbReceiverRegistered = true
        }
    }

    fun rescanLocalMusicLibrary(folderUriOverride: String? = null) {
        val folderUri = folderUriOverride ?: uiState.value.settings.localMusicFolderUri
        val (usbConnectedNow, usbLabelNow) = localMusicScanner.detectUsbStorage()
        val keepUsbOnly = _localMusicLibrary.value.isUsbOnlyMode && usbConnectedNow
        localScanJob?.cancel()
        _localMusicLibrary.update {
            it.copy(
                isScanning = true,
                hasAudioPermission = localMusicScanner.hasAudioPermission(),
                customFolderUri = folderUri,
                isUsbConnected = usbConnectedNow,
                usbDeviceLabel = usbLabelNow,
                isUsbOnlyMode = keepUsbOnly,
                errorMessage = "",
            )
        }
        localScanJob = viewModelScope.launch {
            val result = localMusicScanner.scan(folderUri)
            val usbOnlyAfterScan = _localMusicLibrary.value.isUsbOnlyMode && result.isUsbConnected
            _localMusicLibrary.value = LocalLibraryState(
                tracks = result.tracks,
                albums = result.grouped.albums,
                artists = result.grouped.artists,
                folders = result.grouped.folders,
                isScanning = false,
                hasAudioPermission = result.hasAudioPermission,
                customFolderUri = folderUri,
                customFolderName = result.customFolderName,
                lastScanMs = System.currentTimeMillis(),
                errorMessage = result.errorMessage,
                isUsbConnected = result.isUsbConnected,
                usbDeviceLabel = result.usbDeviceLabel,
                isUsbOnlyMode = usbOnlyAfterScan,
                usbTrackCount = result.usbTrackCount,
            )
            if (result.tracks.isNotEmpty()) {
                localMusicController.preloadLibraryIfIdle(result.tracks)
            }
        }
    }

    fun setLocalMusicFolderUri(uriString: String) {
        viewModelScope.launch {
            preferences.setLocalMusicFolderUri(uriString)
            rescanLocalMusicLibrary(uriString)
        }
    }

    fun setLocalFadeOnPlayPause(enabled: Boolean) {
        viewModelScope.launch { preferences.setLocalFadeOnPlayPause(enabled) }
    }

    fun setLocalCrossfadeSeconds(seconds: Int) {
        viewModelScope.launch { preferences.setLocalCrossfadeSeconds(seconds) }
    }

    fun playLocalTrack(track: LocalTrack, queue: List<LocalTrack>) {
        useLocalPlayerSource.value = true
        localMusicController.playTrack(track, queue)
    }

    fun playAllLocalTracks(tracks: List<LocalTrack>, shuffle: Boolean) {
        if (tracks.isEmpty()) return
        useLocalPlayerSource.value = true
        localMusicController.playAll(tracks, shuffle)
    }

    fun jumpToLocalQueueIndex(index: Int) {
        useLocalPlayerSource.value = true
        localMusicController.jumpToQueueIndex(
            index = index,
            fallbackTracks = _localMusicLibrary.value.tracks,
        )
    }

    fun getLocalAudioSessionId(): Int = localMusicController.getCurrentAudioSessionId()

    fun isLocalPlayerActive(): Boolean =
        useLocalPlayerSource.value && (
            localMusicController.state.value.hasLoadedTrack ||
                _localMusicLibrary.value.tracks.isNotEmpty()
        )

    fun updateAppSearchQuery(query: String) {
        overlayState.update { it.copy(appSearchQuery = query) }
    }

    fun returnHome() {
        overlayState.update {
            it.copy(
                isAppDrawerOpen = false,
                isMusicPanelOpen = false,
                appSearchQuery = "",
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isAppSettingsOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isJournalOpen = false,
                isNightClockOpen = false,
                isMusicPlayerPickerOpen = false,
                isEqAppPickerOpen = false,
                isBluetoothPlayerPickerOpen = false,
                launchNavAfterPick = false,
                launchEqAfterPick = false,
                launchBtPlayerAfterPick = false,
            )
        }
    }

    fun buildAppLaunchIntent(app: InstalledApp): Intent =
        installedAppsRepository.buildLaunchIntent(app)

    fun buildActivePlayerLaunchIntent(): Intent? {
        val pkg = mediaSessionHelper.state.value.sourcePackage
            .ifBlank { mediaSessionHelper.lastKnownPackage }
            .ifBlank { uiState.value.settings.defaultMusicAppPackage }
            .takeIf { it != LocalMusicConstants.LOCAL_SOURCE_PACKAGE }
            .orEmpty()
        return installedAppsRepository.buildLaunchIntentForPackage(pkg)
    }

    // Media transport & source controls
    fun togglePlayPause() {
        if (isLocalPlayerActive()) {
            if (localMusicController.state.value.queue.isEmpty() && _localMusicLibrary.value.tracks.isNotEmpty()) {
                localMusicController.playCurrentOrResume(_localMusicLibrary.value.tracks)
            } else {
                localMusicController.togglePlayPause()
            }
        } else {
            mediaSessionHelper.togglePlayPause()
        }
    }

    fun skipToNext() {
        if (isLocalPlayerActive()) localMusicController.skipNext()
        else mediaSessionHelper.skipToNext()
    }

    fun skipToPrevious() {
        if (isLocalPlayerActive()) localMusicController.skipPrevious()
        else mediaSessionHelper.skipToPrevious()
    }

    fun rewind10s() {
        if (isLocalPlayerActive()) localMusicController.seekBy(-10_000L)
        else mediaSessionHelper.rewindBy()
    }

    fun forward10s() {
        if (isLocalPlayerActive()) localMusicController.seekBy(10_000L)
        else mediaSessionHelper.fastForwardBy()
    }

    fun seekTo(positionMs: Long) {
        if (isLocalPlayerActive()) localMusicController.seekTo(positionMs)
        else mediaSessionHelper.seekTo(positionMs)
    }

    fun skipToQueueItem(queueId: Long) {
        if (isLocalPlayerActive()) {
            localMusicController.jumpToQueueIndex(
                index = queueId.toInt(),
                fallbackTracks = _localMusicLibrary.value.tracks,
            )
        } else {
            mediaSessionHelper.skipToQueueItem(queueId)
        }
    }

    fun refreshMediaQueue() = mediaSessionHelper.refreshQueue()

    fun ensureMediaBrowseLoaded() = mediaSessionHelper.ensureBrowseLoaded()

    fun openMediaBrowseItem(item: MediaBrowserItemState) = mediaSessionHelper.openBrowseItem(item)

    fun browseMediaBack(): Boolean = mediaSessionHelper.browseBack()

    fun playAllFromBrowsePage(page: MediaBrowsePage, shuffle: Boolean) =
        mediaSessionHelper.playAllFromBrowsePage(page, shuffle)

    fun requestPowerampAccess() = mediaSessionHelper.requestPowerampAccess()

    fun runMediaDiagnostics() {
        mediaSessionHelper.runMediaDiagnostics()
        refreshSystemDiagnostics()
        pingAllServices()
    }

    fun selectRouteProvider(provider: RouteProviderOption) {
        osmMapRepository.setPreferredRouteProvider(provider)
        _systemDiagnostics.update { it.copy(selectedRouteProvider = provider) }
        viewModelScope.launch {
            preferences.setRouteProvider(provider)
        }
    }

    fun selectWeatherProvider(provider: WeatherProviderOption) {
        weatherTracker.setPreferredProvider(provider)
        _systemDiagnostics.update { it.copy(selectedWeatherProvider = provider) }
        viewModelScope.launch {
            preferences.setWeatherProvider(provider)
        }
        val loc = speedometerTracker.state.value
        weatherTracker.onLocationUpdated(loc.latitude, loc.longitude, force = true, bypassCooldown = true)
    }

    fun pingAllServices() {
        if (servicePingJob?.isActive == true) return
        _serviceHealth.update { it.copy(isPinging = true) }
        _systemDiagnostics.update { it.copy(serviceHealth = _serviceHealth.value) }
        servicePingJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val (routePings, weatherPings) = ServiceEndpointPinger.pingAll()
                osmMapRepository.updateMeasuredRoutePings(routePings)
                weatherTracker.updateMeasuredPings(weatherPings)
                val updatedHealth = ServiceHealthState(
                    isPinging = false,
                    lastCheckedMs = System.currentTimeMillis(),
                    routePings = routePings,
                    weatherPings = weatherPings,
                )
                _serviceHealth.value = updatedHealth
                _systemDiagnostics.update { it.copy(serviceHealth = updatedHealth) }
            } finally {
                _serviceHealth.update { it.copy(isPinging = false) }
                _systemDiagnostics.update { it.copy(serviceHealth = _serviceHealth.value) }
            }
        }
    }

    fun refreshSystemDiagnostics() {
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val am = app.getSystemService(ActivityManager::class.java)
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(0L)
            val availableRamMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)
            val isLowRamFlag = am?.isLowRamDevice == true
            val isLowRamDetected = DevicePerformance.isLowRamDevice(app)

            val settings = uiState.value.settings
            val perfActive = DevicePerformance.resolvePerformanceMode(settings.performanceMode, isLowRamDetected)
            val pm = app.getSystemService(PowerManager::class.java)
            val isBatteryUnrestricted = pm?.isIgnoringBatteryOptimizations(app.packageName) == true

            val isDefaultHome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val rm = app.getSystemService(RoleManager::class.java)
                    rm?.isRoleHeld(RoleManager.ROLE_HOME) == true
                }.getOrDefault(false)
            } else {
                val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                val resolved = app.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                resolved?.activityInfo?.packageName == app.packageName
            }

            val hasNotifAccess = MediaSessionHelper.hasNotificationListenerAccess(app)
            val hasLocPerm = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasBtPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(app, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            val hasAudioPerm = ContextCompat.checkSelfPermission(app, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

            val sys = systemStatusMonitor.state.value
            val netStatusLabel = if (sys.networkType == NetworkType.OFFLINE) "Offline" else "Online"
            val netTypeLabel = when (sys.networkType) {
                NetworkType.WIFI -> sys.wifiName.ifBlank { "Wi-Fi" }
                NetworkType.CELLULAR -> "Cellular"
                NetworkType.ETHERNET -> "Ethernet"
                NetworkType.OFFLINE -> "Disconnected"
            }

            val loc = speedometerTracker.state.value
            val gpsLabel = when (loc.gpsStatus) {
                GpsStatus.ACTIVE -> "Active"
                GpsStatus.SEARCHING -> "Searching"
                GpsStatus.PERMISSION_DENIED -> "Denied"
                GpsStatus.PROVIDER_DISABLED -> "Disabled"
            }

            val weather = weatherTracker.state.value
            val weatherStatusLabel = when {
                weather.isLoading -> "Updating"
                weather.isOfflineCache && weather.hasData -> "Offline Cache"
                weather.hasData -> "Live"
                weather.hasError -> "Error"
                else -> "Idle"
            }
            val weatherLoc = listOf(weather.streetName, weather.cityName)
                .filter { it.isNotBlank() }
                .joinToString(", ")

            val notif = LegacyMediaNotificationRepository.state.value
            val notifSummary = if (notif.isActive) {
                listOf(notif.appName.ifBlank { notif.packageName }, notif.title)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
            } else {
                ""
            }
            val bcast = mediaSessionHelper.getLegacyBroadcastSnapshot()
            val bcastActive = bcast?.isActive == true
            val bcastSummary = if (bcastActive && bcast != null) {
                listOf(bcast.sourcePackage, bcast.title)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
            } else {
                ""
            }

            val tileStats = osmMapRepository.getCacheStatsSnapshot()
            val weatherCacheHours = OfflineAreaUtils.countRemainingForecastHours(
                offlineAreaRepository.weatherCache.value.points,
                System.currentTimeMillis(),
            )

            _systemDiagnostics.value = SystemDiagnosticsState(
                manufacturer = Build.MANUFACTURER.orEmpty(),
                model = Build.MODEL.orEmpty(),
                device = Build.DEVICE.orEmpty(),
                androidRelease = Build.VERSION.RELEASE.orEmpty(),
                sdkInt = Build.VERSION.SDK_INT,
                totalRamMb = totalRamMb,
                availableRamMb = availableRamMb,
                isLowRamFlag = isLowRamFlag,
                isLowRamDetected = isLowRamDetected,
                performanceModeSetting = settings.performanceMode.name,
                isPerformanceModeActive = perfActive,
                hasNotificationAccess = hasNotifAccess,
                hasLocationPermission = hasLocPerm,
                hasBluetoothPermission = hasBtPerm,
                hasAudioPermission = hasAudioPerm,
                isBatteryUnrestricted = isBatteryUnrestricted,
                isDefaultHomeApp = isDefaultHome,
                launchOnBootEnabled = settings.launchOnBoot,
                autoWakePlayerEnabled = settings.autoWakePlayer,
                lastKnownMediaPackage = mediaSessionHelper.lastKnownPackage,
                legacyNotificationActive = notif.isActive,
                legacyNotificationSummary = notifSummary,
                legacyBroadcastActive = bcastActive,
                legacyBroadcastSummary = bcastSummary,
                networkStatusLabel = netStatusLabel,
                networkTypeLabel = netTypeLabel,
                gpsStatusLabel = gpsLabel,
                hasGpsFix = loc.hasFix,
                gpsProvider = loc.locationProvider,
                gpsAccuracyMeters = loc.locationAccuracyMeters,
                latitude = loc.latitude,
                longitude = loc.longitude,
                altitudeMeters = loc.altitudeMeters,
                speedKmh = loc.speedKmh,
                weatherStatusLabel = weatherStatusLabel,
                weatherProvider = weather.activeProvider,
                weatherLocation = weatherLoc,
                weatherLastUpdatedMs = weather.lastUpdatedMs,
                mapModuleEnabled = settings.showMapModule,
                mapTileSource = tileStats.activeTileSource,
                mapTileCacheCount = tileStats.fileCount,
                mapTileCacheBytes = tileStats.totalBytes,
                mapMemoryTileLimit = tileStats.memoryLimit,
                mapLastRouteDiagnostic = tileStats.lastRouteDiagnostic,
                selectedRouteProvider = settings.routeProvider,
                selectedWeatherProvider = settings.weatherProvider,
                activeRouteProvider = osmMapRepository.activeRouteProviderLabel.value,
                serviceHealth = _serviceHealth.value,
                offlineCityCount = offlineAreaRepository.cityPacks.value.size,
                offlineWeatherHours = weatherCacheHours,
                autoCachedStreetCount = offlineAreaRepository.autoCachedCount.value,
                lastCheckedTimeMs = System.currentTimeMillis(),
            )
        }
    }

    fun playTrackHistoryItem(item: MediaTrackHistoryItem): Boolean =
        mediaSessionHelper.playHistoryItem(item)

    fun playAllFromQueue() {
        if (isLocalPlayerActive()) {
            val q = localMusicController.state.value.queue.ifEmpty { _localMusicLibrary.value.tracks }
            if (q.isNotEmpty()) localMusicController.playAll(q, shuffle = false)
        } else {
            mediaSessionHelper.playAllFromQueue()
        }
    }

    fun shuffleAndPlayQueue() {
        if (isLocalPlayerActive()) {
            val q = localMusicController.state.value.queue.ifEmpty { _localMusicLibrary.value.tracks }
            if (q.isNotEmpty()) localMusicController.playAll(q, shuffle = true)
        } else {
            mediaSessionHelper.shuffleAndPlayQueue()
        }
    }

    fun toggleShuffle() {
        if (isLocalPlayerActive()) localMusicController.toggleShuffle()
        else mediaSessionHelper.toggleShuffle()
    }

    fun cycleRepeatMode() {
        if (isLocalPlayerActive()) localMusicController.cycleRepeatMode()
        else mediaSessionHelper.cycleRepeatMode()
    }

    fun selectMediaSession(packageName: String) {
        if (packageName == LocalMusicConstants.LOCAL_SOURCE_PACKAGE) {
            useLocalPlayerSource.value = true
            audioVisualizerMonitor.setAudioSessionId(getLocalAudioSessionId())
        } else {
            useLocalPlayerSource.value = false
            audioVisualizerMonitor.setAudioSessionId(0)
            mediaSessionHelper.selectSession(packageName)
        }
    }

    private fun mergeMediaState(
        external: MediaPlaybackState,
        local: LocalMusicPlaybackState,
        usingLocal: Boolean,
        localLibrary: LocalLibraryState,
    ): MediaPlaybackState {
        val appPackage = getApplication<Application>().packageName
        val filteredExternalSessions = external.activeSessions
            .filterNot {
                it.packageName == appPackage ||
                    it.packageName == LocalMusicConstants.LOCAL_SOURCE_PACKAGE
            }
            .distinctBy { it.packageName }
        val hasLocalContent = local.hasLoadedTrack || localLibrary.tracks.isNotEmpty()
        val localChip = if (hasLocalContent) {
            MediaSessionSummary(
                packageName = LocalMusicConstants.LOCAL_SOURCE_PACKAGE,
                appName = LocalMusicConstants.LOCAL_SOURCE_APP_NAME,
                appIcon = null,
                isPlaying = local.isPlaying,
                isSelected = usingLocal,
            )
        } else {
            null
        }
        val combinedSessions = buildList {
            if (localChip != null) add(localChip)
            addAll(
                filteredExternalSessions.map { s ->
                    if (usingLocal && hasLocalContent) s.copy(isSelected = false) else s
                },
            )
        }
        if (usingLocal && hasLocalContent) {
            val displayQueue = local.queue.ifEmpty { localLibrary.tracks }
            val activeIdx = if (local.currentIndex in displayQueue.indices) local.currentIndex else 0
            val track = local.currentTrack ?: displayQueue.getOrNull(activeIdx)
            val queueItems = displayQueue.mapIndexed { idx, item ->
                MediaQueueItemState(
                    queueId = idx.toLong(),
                    title = item.title,
                    subtitle = item.artist,
                    isActive = idx == activeIdx,
                    mediaId = item.id,
                    albumArtUriString = item.albumArtUriString,
                    trackUriString = item.uriString,
                )
            }
            val effectiveDuration = if (local.durationMs > 0L) {
                local.durationMs
            } else {
                track?.durationMs?.coerceAtLeast(0L) ?: 0L
            }
            return MediaPlaybackState(
                hasNotificationAccess = external.hasNotificationAccess,
                hasActiveSession = true,
                title = track?.title.orEmpty(),
                artist = track?.artist.orEmpty(),
                album = track?.album.orEmpty(),
                sourcePackage = LocalMusicConstants.LOCAL_SOURCE_PACKAGE,
                sourceAppName = LocalMusicConstants.LOCAL_SOURCE_APP_NAME,
                sourceAppIcon = null,
                albumArt = local.albumArt,
                artAccentColorArgb = local.artAccentColorArgb,
                isPlaying = local.isPlaying,
                isBuffering = local.isBuffering,
                positionMs = local.positionMs,
                durationMs = effectiveDuration,
                isShuffleEnabled = local.isShuffleEnabled,
                repeatMode = local.repeatMode,
                canSeek = local.canSeek,
                activeSessions = combinedSessions,
                queue = queueItems,
                activeQueueItemId = activeIdx.takeIf { it in displayQueue.indices }?.toLong(),
                trackHistory = external.trackHistory,
                queueSource = MediaQueueSource.MEDIA_SESSION,
            )
        }
        return external.copy(activeSessions = combinedSessions)
    }

    fun buildPackageLaunchIntent(packageName: String): Intent? =
        installedAppsRepository.buildLaunchIntentForPackage(packageName)

    override fun onCleared() {
        if (usbReceiverRegistered) {
            runCatching { getApplication<Application>().unregisterReceiver(usbStorageReceiver) }
            usbReceiverRegistered = false
        }
        startupAutoPlayJob?.cancel()
        startupAutoPlayJob = null
        autoSaveStationaryJob?.cancel()
        autoSaveStationaryJob = null
        localScanJob?.cancel()
        localScanJob = null
        // Keep built-in playback alive independently in LocalMusicRuntime across Activity/ViewModel recreation.
        localMusicController.saveStateSnapshot()
        localMusicController.detachUiCallbacks()
        onStop()
        audioVisualizerMonitor.release()
        super.onCleared()
    }

    companion object {
        private const val DEFAULT_QUICK_APPS_COUNT = 4
        private const val AUTO_JOURNAL_MIN_DISTANCE_METERS = 100.0
        private const val AUTO_JOURNAL_STATIONARY_MS = 5 * 60_000L
        private const val TRIP_PERSIST_DISTANCE_METERS = 50.0
        private const val TRIP_PERSIST_INTERVAL_MS = 15_000L
        private const val STARTUP_AUTO_PLAY_MAX_ATTEMPTS = 8
        private const val STARTUP_AUTO_PLAY_RETRY_MS = 1_500L
        private const val STARTUP_LOCAL_AUTO_PLAY_MAX_ATTEMPTS = 24
        private const val STARTUP_LOCAL_AUTO_PLAY_RETRY_MS = 750L
        private const val SPEED_CHIME_COOLDOWN_MS = 20_000L

        val BUILT_IN_MUSIC_APP = InstalledApp(
            label = LocalMusicConstants.LOCAL_SOURCE_APP_NAME,
            packageName = LocalMusicConstants.LOCAL_SOURCE_PACKAGE,
            activityName = "local",
            icon = null,
            isMediaApp = true,
        )

        /**
         * Resolves pinned Quick Apps from saved keys. Supports exact `"package/activity"` IDs
         * (keeping multi-icon/multi-activity apps independent) as well as legacy `"package"`-only keys.
         */
        fun resolveQuickApps(
            keys: List<String>,
            allApps: List<InstalledApp>,
        ): List<InstalledApp> {
            if (keys.isEmpty() || allApps.isEmpty()) return emptyList()
            val appsById = allApps.associateBy { it.id }
            val appsByPackage = allApps.groupBy { it.packageName }
            val result = ArrayList<InstalledApp>(keys.size)
            val seenIds = HashSet<String>(keys.size)
            for (key in keys) {
                val cleaned = key.trim()
                if (cleaned.isEmpty()) continue
                val match = if ('/' in cleaned) {
                    appsById[cleaned] ?: appsByPackage[cleaned.substringBefore('/')]?.firstOrNull()
                } else {
                    appsByPackage[cleaned]?.firstOrNull()
                }
                if (match != null && seenIds.add(match.id)) {
                    result.add(match)
                }
            }
            return result
        }

        fun resolveAppByKey(key: String, allApps: List<InstalledApp>): InstalledApp? {
            val cleaned = key.trim()
            if (cleaned.isEmpty() || allApps.isEmpty()) return null
            return if ('/' in cleaned) {
                allApps.firstOrNull { it.id == cleaned }
                    ?: allApps.firstOrNull { it.packageName == cleaned.substringBefore('/') }
            } else {
                allApps.firstOrNull { it.packageName == cleaned }
            }
        }

        fun resolveQuickApps(
            settings: LauncherSettings,
            allApps: List<InstalledApp>,
        ): List<InstalledApp> = if (settings.hasCustomizedQuickApps) {
            resolveQuickApps(settings.quickAppPackages, allApps)
        } else {
            allApps.filter { it.isMediaApp }
                .distinctBy { it.packageName }
                .take(DEFAULT_QUICK_APPS_COUNT)
        }
    }
}
