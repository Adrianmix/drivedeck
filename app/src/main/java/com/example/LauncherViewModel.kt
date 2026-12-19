package com.example

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.apps.InstalledApp
import com.example.apps.InstalledAppsRepository
import com.example.data.ActiveTrip
import com.example.data.DashboardTheme
import com.example.data.DriveJournalRepository
import com.example.data.JournalEntry
import com.example.data.JournalTag
import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
import com.example.data.RailButtonId
import com.example.data.SpeedUnit
import com.example.data.ThemeMode
import com.example.data.VisualizerStyle
import com.example.media.AudioSpectrumState
import com.example.media.AudioVisualizerMonitor
import com.example.media.HeadUnitNotificationListenerService
import com.example.media.MediaPlaybackState
import com.example.media.MediaSessionHelper
import com.example.navigation.NavigationNotificationRepository
import com.example.navigation.NavigationNotificationState
import com.example.system.BluetoothStatus
import com.example.system.LocationSpeedState
import com.example.system.NetworkType
import com.example.system.SpeedometerTracker
import com.example.system.SystemStatusMonitor
import com.example.system.SystemStatusState
import com.example.system.WeatherState
import com.example.system.WeatherTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OverlayUiState(
    val isAppDrawerOpen: Boolean = false,
    val appSearchQuery: String = "",
    val isPlaylistOpen: Boolean = false,
    val isQuickAppsPickerOpen: Boolean = false,
    val isAppSettingsOpen: Boolean = false,
    val isNavAppPickerOpen: Boolean = false,
    val isRailOrderOpen: Boolean = false,
    val isJournalOpen: Boolean = false,
    val isNightClockOpen: Boolean = false,
    val launchNavAfterPick: Boolean = false,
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
    val quickAppPackages: Set<String> = emptySet(),
    val selectedNavigationApp: InstalledApp? = null,
    val isLoadingApps: Boolean = true,
    val isAppDrawerOpen: Boolean = false,
    val appSearchQuery: String = "",
    val isPlaylistOpen: Boolean = false,
    val isQuickAppsPickerOpen: Boolean = false,
    val isAppSettingsOpen: Boolean = false,
    val isNavAppPickerOpen: Boolean = false,
    val isRailOrderOpen: Boolean = false,
    val isJournalOpen: Boolean = false,
    val isNightClockOpen: Boolean = false,
)

private data class AppsUiSnapshot(
    val apps: List<InstalledApp>,
    val isLoading: Boolean,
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
    private val systemStatusMonitor = SystemStatusMonitor(application)
    private val speedometerTracker = SpeedometerTracker(application)
    private val weatherTracker = WeatherTracker(application, viewModelScope)
    private val mediaSessionHelper = MediaSessionHelper(application, viewModelScope)
    private val audioVisualizerMonitor = AudioVisualizerMonitor(application)
    private val installedAppsRepository = InstalledAppsRepository(application, viewModelScope)

    private val overlayState = MutableStateFlow(OverlayUiState())
    private var lastPersistedOdometerMeters: Double = 0.0
    private var lastPersistedAtMs: Long = 0L
    private var previousBluetoothStatus: BluetoothStatus? = null

    init {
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
        }
        viewModelScope.launch {
            speedometerTracker.state
                .map { it.latitude to it.longitude }
                .distinctUntilChanged()
                .collect { (lat, lon) ->
                    weatherTracker.onLocationUpdated(lat, lon)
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
                        mediaSessionHelper.play()
                    }
                }
        }
        viewModelScope.launch {
            mediaSessionHelper.state
                .map { it.isPlaying }
                .distinctUntilChanged()
                .collect { playing ->
                    audioVisualizerMonitor.setPlaybackActive(playing)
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
    }

    private val appsSnapshot = combine(
        installedAppsRepository.apps,
        installedAppsRepository.isLoading,
    ) { apps, loading ->
        AppsUiSnapshot(apps = apps, isLoading = loading)
    }

    val audioSpectrum: StateFlow<AudioSpectrumState> = audioVisualizerMonitor.state
    val navigationNotification: StateFlow<NavigationNotificationState> = NavigationNotificationRepository.state

    private val hardwareSnapshot = combine(
        systemStatusMonitor.state,
        speedometerTracker.state,
        weatherTracker.state,
        mediaSessionHelper.state,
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
        appsSnapshot,
        overlayState,
        driveJournalRepository.entries,
    ) { hardware, settings, apps, overlay, journalEntries ->
        val resolvedQuickPackages = resolveQuickAppPackages(settings, apps.apps)
        val appsByPackage = apps.apps.associateBy { it.packageName }
        val resolvedQuickApps = resolvedQuickPackages.mapNotNull { pkg -> appsByPackage[pkg] }
        val selectedNavApp = settings.navigationAppPackage
            .takeIf { it.isNotBlank() }
            ?.let { pkg -> appsByPackage[pkg] }

        LauncherUiState(
            systemStatus = hardware.system,
            locationSpeed = hardware.location,
            weather = hardware.weather,
            media = hardware.media,
            settings = settings,
            journalEntries = journalEntries,
            installedApps = apps.apps,
            quickApps = resolvedQuickApps,
            quickAppPackages = resolvedQuickPackages.toSet(),
            selectedNavigationApp = selectedNavApp,
            isLoadingApps = apps.isLoading,
            isAppDrawerOpen = overlay.isAppDrawerOpen,
            appSearchQuery = overlay.appSearchQuery,
            isPlaylistOpen = overlay.isPlaylistOpen,
            isQuickAppsPickerOpen = overlay.isQuickAppsPickerOpen,
            isAppSettingsOpen = overlay.isAppSettingsOpen,
            isNavAppPickerOpen = overlay.isNavAppPickerOpen,
            isRailOrderOpen = overlay.isRailOrderOpen,
            isJournalOpen = overlay.isJournalOpen,
            isNightClockOpen = overlay.isNightClockOpen,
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

    private fun resolveQuickAppPackages(
        settings: LauncherSettings,
        allApps: List<InstalledApp>,
    ): List<String> = if (settings.hasCustomizedQuickApps) {
        settings.quickAppPackages
    } else {
        allApps.filter { it.isMediaApp }
            .distinctBy { it.packageName }
            .take(DEFAULT_QUICK_APPS_COUNT)
            .map { it.packageName }
    }

    fun onStart() {
        systemStatusMonitor.start()
        speedometerTracker.start()
        mediaSessionHelper.start()
        HeadUnitNotificationListenerService.refreshNavigationNotifications(getApplication())
        audioVisualizerMonitor.start()
        installedAppsRepository.start()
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
        persistCurrentTripStats()
        systemStatusMonitor.stop()
        speedometerTracker.stop()
        weatherTracker.cancel()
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
    }

    fun refreshWeather() {
        val loc = speedometerTracker.state.value
        weatherTracker.onLocationUpdated(loc.latitude, loc.longitude, force = true)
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
     * Resets the currently active trip (A or B) and auto-logs trips >= 100 m to the Drive Journal.
     * Returns true when a completed trip was saved to the Journal.
     */
    fun resetTrip(): Boolean {
        val snapshot = speedometerTracker.resetTrip()
        persistCurrentTripStats()
        if (snapshot != null && snapshot.distanceMeters >= AUTO_JOURNAL_MIN_DISTANCE_METERS) {
            val location = buildCurrentLocationLabel()
            val label = if (snapshot.trip == ActiveTrip.TRIP_A) "Trip A" else "Trip B"
            driveJournalRepository.addEntry(
                JournalEntry(
                    tag = JournalTag.DRIVE,
                    timestampMs = snapshot.endedAtMs,
                    title = label,
                    distanceMeters = snapshot.distanceMeters,
                    durationMs = snapshot.durationMs,
                    maxSpeedKmh = snapshot.maxSpeedKmh,
                    avgSpeedKmh = snapshot.avgSpeedKmh,
                    locationLabel = location,
                    odometerMeters = snapshot.odometerMeters,
                ),
            )
            return true
        }
        return false
    }

    fun switchActiveTrip(trip: ActiveTrip) {
        speedometerTracker.switchActiveTrip(trip)
        persistCurrentTripStats()
    }

    fun saveCurrentTripToJournal(): Boolean {
        val snapshot = speedometerTracker.captureCurrentTripSnapshot() ?: return false
        val location = buildCurrentLocationLabel()
        val label = if (snapshot.trip == ActiveTrip.TRIP_A) "Trip A" else "Trip B"
        driveJournalRepository.addEntry(
            JournalEntry(
                tag = JournalTag.DRIVE,
                timestampMs = snapshot.endedAtMs,
                title = label,
                distanceMeters = snapshot.distanceMeters,
                durationMs = snapshot.durationMs,
                maxSpeedKmh = snapshot.maxSpeedKmh,
                avgSpeedKmh = snapshot.avgSpeedKmh,
                locationLabel = location,
                odometerMeters = snapshot.odometerMeters,
            ),
        )
        return true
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

    fun deleteJournalEntry(id: String) {
        driveJournalRepository.deleteEntry(id)
    }

    fun openJournal() {
        overlayState.update {
            it.copy(
                isJournalOpen = true,
                isNightClockOpen = false,
                isAppDrawerOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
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
                isAppSettingsOpen = false,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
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

    fun setBtAutoPlay(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBtAutoPlay(enabled)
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

    fun openRailOrderOverlay() {
        overlayState.update {
            it.copy(
                isRailOrderOpen = true,
                isNavAppPickerOpen = false,
                isQuickAppsPickerOpen = false,
                isPlaylistOpen = false,
                isAppDrawerOpen = false,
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
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
            )
        }
    }

    fun closeAppSettings() {
        overlayState.update { it.copy(isAppSettingsOpen = false) }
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

    // Quick Apps pinning
    fun toggleQuickApp(packageName: String) {
        val currentState = uiState.value
        val currentPackages = resolveQuickAppPackages(currentState.settings, currentState.installedApps)
        val updated = if (packageName in currentPackages) {
            currentPackages.filterNot { it == packageName }
        } else {
            currentPackages + packageName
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
            )
        }
    }

    fun closeQuickAppsPicker() {
        overlayState.update { it.copy(isQuickAppsPickerOpen = false) }
    }

    // Playlist overlay
    fun openPlaylist() {
        overlayState.update {
            it.copy(
                isPlaylistOpen = true,
                isQuickAppsPickerOpen = false,
                isAppDrawerOpen = false,
                isAppSettingsOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
            )
        }
    }

    fun closePlaylist() {
        overlayState.update { it.copy(isPlaylistOpen = false) }
    }

    // Volume controls
    fun setVolume(level: Int) {
        systemStatusMonitor.setVolume(level)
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
                appSearchQuery = if (opening) "" else current.appSearchQuery,
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isAppSettingsOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
            )
        }
    }

    fun closeAppDrawer() {
        overlayState.update {
            it.copy(isAppDrawerOpen = false, appSearchQuery = "")
        }
    }

    fun updateAppSearchQuery(query: String) {
        overlayState.update { it.copy(appSearchQuery = query) }
    }

    fun returnHome() {
        overlayState.update {
            it.copy(
                isAppDrawerOpen = false,
                appSearchQuery = "",
                isPlaylistOpen = false,
                isQuickAppsPickerOpen = false,
                isAppSettingsOpen = false,
                isNavAppPickerOpen = false,
                isRailOrderOpen = false,
                isJournalOpen = false,
                isNightClockOpen = false,
                launchNavAfterPick = false,
            )
        }
    }

    fun buildAppLaunchIntent(app: InstalledApp): Intent =
        installedAppsRepository.buildLaunchIntent(app)

    fun buildActivePlayerLaunchIntent(): Intent? =
        installedAppsRepository.buildLaunchIntentForPackage(mediaSessionHelper.state.value.sourcePackage)

    // Media transport & source controls
    fun togglePlayPause() = mediaSessionHelper.togglePlayPause()

    fun skipToNext() = mediaSessionHelper.skipToNext()

    fun skipToPrevious() = mediaSessionHelper.skipToPrevious()

    fun rewind10s() = mediaSessionHelper.rewindBy()

    fun forward10s() = mediaSessionHelper.fastForwardBy()

    fun seekTo(positionMs: Long) = mediaSessionHelper.seekTo(positionMs)

    fun skipToQueueItem(queueId: Long) = mediaSessionHelper.skipToQueueItem(queueId)

    fun playAllFromQueue() = mediaSessionHelper.playAllFromQueue()

    fun shuffleAndPlayQueue() = mediaSessionHelper.shuffleAndPlayQueue()

    fun toggleShuffle() = mediaSessionHelper.toggleShuffle()

    fun cycleRepeatMode() = mediaSessionHelper.cycleRepeatMode()

    fun selectMediaSession(packageName: String) = mediaSessionHelper.selectSession(packageName)

    override fun onCleared() {
        onStop()
        super.onCleared()
    }

    companion object {
        private const val DEFAULT_QUICK_APPS_COUNT = 4
        private const val AUTO_JOURNAL_MIN_DISTANCE_METERS = 100.0
        private const val TRIP_PERSIST_DISTANCE_METERS = 50.0
        private const val TRIP_PERSIST_INTERVAL_MS = 15_000L
    }
}
