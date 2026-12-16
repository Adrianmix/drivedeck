package com.example

import android.app.Application
import android.content.Intent
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.apps.InstalledApp
import com.example.apps.InstalledAppsRepository
import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
import com.example.data.SpeedUnit
import com.example.data.ThemeMode
import com.example.media.MediaPlaybackState
import com.example.media.MediaSessionHelper
import com.example.navigation.GeoPoint
import com.example.navigation.NavigationUiState
import com.example.navigation.NeshanRoutingMath
import com.example.navigation.NeshanServiceError
import com.example.navigation.NeshanWebServiceClient
import com.example.navigation.SearchPlace
import com.example.navigation.ServiceResult
import com.example.system.LocationSpeedState
import com.example.system.SpeedometerTracker
import com.example.system.SystemStatusMonitor
import com.example.system.SystemStatusState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OverlayUiState(
    val isAppDrawerOpen: Boolean = false,
    val appSearchQuery: String = "",
    val isMapSearchExpanded: Boolean = false,
    val mapSearchQuery: String = "",
    val isFollowingLocation: Boolean = true,
    val mapResetNonce: Int = 0,
)

data class LauncherUiState(
    val systemStatus: SystemStatusState = SystemStatusState(),
    val locationSpeed: LocationSpeedState = LocationSpeedState(),
    val media: MediaPlaybackState = MediaPlaybackState(),
    val settings: LauncherSettings = LauncherSettings(),
    val installedApps: List<InstalledApp> = emptyList(),
    val isLoadingApps: Boolean = true,
    val isAppDrawerOpen: Boolean = false,
    val appSearchQuery: String = "",
    val isMapSearchExpanded: Boolean = false,
    val mapSearchQuery: String = "",
    val isFollowingLocation: Boolean = true,
    val mapResetNonce: Int = 0,
    val navigation: NavigationUiState = NavigationUiState(),
)

private data class AppsUiSnapshot(
    val apps: List<InstalledApp>,
    val isLoading: Boolean,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = LauncherPreferences(application)
    private val systemStatusMonitor = SystemStatusMonitor(application)
    private val speedometerTracker = SpeedometerTracker(application)
    private val mediaSessionHelper = MediaSessionHelper(application, viewModelScope)
    private val installedAppsRepository = InstalledAppsRepository(application, viewModelScope)
    private val navigationClient = NeshanWebServiceClient()

    private val overlayState = MutableStateFlow(OverlayUiState())
    private val navigationState = MutableStateFlow(
        NavigationUiState(isServiceKeyConfigured = navigationClient.isServiceKeyConfigured()),
    )

    private var searchJob: Job? = null
    private var routeJob: Job? = null
    private var lastRerouteElapsedMs: Long = 0L

    init {
        viewModelScope.launch {
            speedometerTracker.state.collect { location ->
                onLocationUpdatedForRoute(location)
            }
        }
    }

    private val appsSnapshot = combine(
        installedAppsRepository.apps,
        installedAppsRepository.isLoading,
    ) { apps, loading ->
        AppsUiSnapshot(apps = apps, isLoading = loading)
    }

    private val hardwareSnapshot = combine(
        systemStatusMonitor.state,
        speedometerTracker.state,
        mediaSessionHelper.state,
    ) { system, location, media ->
        Triple(system, location, media)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        hardwareSnapshot,
        preferences.settingsFlow,
        appsSnapshot,
        overlayState,
        navigationState,
    ) { (system, location, media), settings, apps, overlay, navigation ->
        LauncherUiState(
            systemStatus = system,
            locationSpeed = location,
            media = media,
            settings = settings,
            installedApps = apps.apps,
            isLoadingApps = apps.isLoading,
            isAppDrawerOpen = overlay.isAppDrawerOpen,
            appSearchQuery = overlay.appSearchQuery,
            isMapSearchExpanded = overlay.isMapSearchExpanded,
            mapSearchQuery = overlay.mapSearchQuery,
            isFollowingLocation = overlay.isFollowingLocation,
            mapResetNonce = overlay.mapResetNonce,
            navigation = navigation,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LauncherUiState(
            systemStatus = systemStatusMonitor.state.value,
            locationSpeed = speedometerTracker.state.value,
            media = mediaSessionHelper.state.value,
            navigation = navigationState.value,
        ),
    )

    fun onStart() {
        systemStatusMonitor.start()
        speedometerTracker.start()
        mediaSessionHelper.start()
        installedAppsRepository.start()
    }

    fun onResume() {
        systemStatusMonitor.refreshAll()
        mediaSessionHelper.refreshPermissionAndSessions()
        speedometerTracker.start()
    }

    fun onStop() {
        systemStatusMonitor.stop()
        speedometerTracker.stop()
        mediaSessionHelper.stop()
        installedAppsRepository.stop()
    }

    fun onPermissionsUpdated() {
        systemStatusMonitor.refreshBluetooth()
        speedometerTracker.start()
    }

    // Theme & unit preferences
    fun cycleThemeMode() {
        val nextMode = uiState.value.settings.themeMode.next()
        viewModelScope.launch {
            preferences.setThemeMode(nextMode)
        }
    }

    fun toggleSpeedUnit() {
        val nextUnit = if (uiState.value.settings.speedUnit == SpeedUnit.KMH) {
            SpeedUnit.MPH
        } else {
            SpeedUnit.KMH
        }
        viewModelScope.launch {
            preferences.setSpeedUnit(nextUnit)
        }
    }

    // Volume controls
    fun setVolume(level: Int) {
        systemStatusMonitor.setVolume(level)
    }

    fun toggleMute() {
        systemStatusMonitor.toggleMute()
    }

    // Navigation & overlays
    fun toggleAppDrawer() {
        overlayState.update { current ->
            val opening = !current.isAppDrawerOpen
            current.copy(
                isAppDrawerOpen = opening,
                appSearchQuery = if (opening) "" else current.appSearchQuery,
                isMapSearchExpanded = if (opening) false else current.isMapSearchExpanded,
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
        searchJob?.cancel()
        navigationState.update {
            it.copy(
                isSearching = false,
                searchResults = emptyList(),
                hasSearched = false,
                searchError = null,
            )
        }
        overlayState.update {
            it.copy(
                isAppDrawerOpen = false,
                appSearchQuery = "",
                isMapSearchExpanded = false,
                mapSearchQuery = "",
            )
        }
    }

    fun buildAppLaunchIntent(app: InstalledApp): Intent =
        installedAppsRepository.buildLaunchIntent(app)

    // Map search, in-map routing & camera follow
    fun setMapSearchExpanded(expanded: Boolean) {
        if (!expanded) {
            searchJob?.cancel()
            navigationState.update {
                it.copy(
                    isSearching = false,
                    searchResults = emptyList(),
                    hasSearched = false,
                    searchError = null,
                )
            }
        }
        overlayState.update {
            it.copy(
                isMapSearchExpanded = expanded,
                mapSearchQuery = if (expanded) it.mapSearchQuery else "",
            )
        }
    }

    fun updateMapSearchQuery(query: String) {
        overlayState.update { it.copy(mapSearchQuery = query) }
        schedulePlaceSearch(query = query, immediate = false)
    }

    fun submitMapSearch(query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        if (!navigationState.value.isServiceKeyConfigured) {
            setMapSearchExpanded(false)
            return false
        }
        val existingTop = navigationState.value.searchResults.firstOrNull()
        if (existingTop != null && !navigationState.value.isSearching) {
            selectSearchPlace(existingTop)
        } else {
            schedulePlaceSearch(query = trimmed, immediate = true)
        }
        return true
    }

    private fun schedulePlaceSearch(query: String, immediate: Boolean) {
        searchJob?.cancel()
        val trimmed = query.trim()
        if (!navigationState.value.isServiceKeyConfigured || trimmed.length < 2) {
            navigationState.update {
                it.copy(
                    isSearching = false,
                    searchResults = emptyList(),
                    hasSearched = false,
                    searchError = null,
                )
            }
            return
        }

        navigationState.update { it.copy(isSearching = true, searchError = null) }
        val loc = speedometerTracker.state.value
        val biasLat = loc.latitude ?: DEFAULT_BIAS_LAT
        val biasLng = loc.longitude ?: DEFAULT_BIAS_LNG

        searchJob = viewModelScope.launch {
            if (!immediate) delay(SEARCH_DEBOUNCE_MS)
            when (val result = navigationClient.searchPlaces(trimmed, biasLat, biasLng)) {
                is ServiceResult.Success -> {
                    navigationState.update {
                        it.copy(
                            isSearching = false,
                            searchResults = result.data,
                            hasSearched = true,
                            searchError = null,
                        )
                    }
                }
                is ServiceResult.Failure -> {
                    navigationState.update {
                        it.copy(
                            isSearching = false,
                            searchResults = emptyList(),
                            hasSearched = true,
                            searchError = result.error,
                        )
                    }
                }
            }
        }
    }

    fun selectSearchPlace(place: SearchPlace) {
        searchJob?.cancel()
        overlayState.update {
            it.copy(isMapSearchExpanded = false, mapSearchQuery = "")
        }

        val loc = speedometerTracker.state.value
        val lat = loc.latitude
        val lng = loc.longitude
        if (!loc.hasFix || lat == null || lng == null) {
            navigationState.update {
                it.copy(
                    isSearching = false,
                    searchResults = emptyList(),
                    hasSearched = false,
                    searchError = null,
                    pendingDestination = place,
                    routeError = NeshanServiceError.NoGpsFix,
                )
            }
            return
        }

        requestRoute(
            origin = GeoPoint(lat, lng),
            destination = place,
            isReroute = false,
        )
    }

    private fun requestRoute(
        origin: GeoPoint,
        destination: SearchPlace,
        isReroute: Boolean,
    ) {
        routeJob?.cancel()
        if (isReroute) {
            lastRerouteElapsedMs = SystemClock.elapsedRealtime()
            navigationState.update { it.copy(isRerouting = true, routeError = null) }
        } else {
            navigationState.update {
                it.copy(
                    isSearching = false,
                    searchResults = emptyList(),
                    hasSearched = false,
                    searchError = null,
                    isCalculatingRoute = true,
                    isRerouting = false,
                    routeError = null,
                    pendingDestination = destination,
                )
            }
        }

        routeJob = viewModelScope.launch {
            when (val result = navigationClient.fetchDrivingRoute(origin, destination)) {
                is ServiceResult.Success -> {
                    val route = result.data
                    val initial = NeshanRoutingMath.initialProgress(route)
                    navigationState.update { current ->
                        val keepDriving = isReroute && current.isNavigating
                        current.copy(
                            isCalculatingRoute = false,
                            isRerouting = false,
                            routeError = null,
                            pendingDestination = null,
                            activeRoute = route,
                            progress = initial,
                            isNavigating = keepDriving,
                            routeFitNonce = if (keepDriving) current.routeFitNonce else current.routeFitNonce + 1,
                        )
                    }
                    if (!isReroute) {
                        overlayState.update { it.copy(isFollowingLocation = false) }
                    }
                }
                is ServiceResult.Failure -> {
                    navigationState.update {
                        it.copy(
                            isCalculatingRoute = false,
                            isRerouting = false,
                            routeError = if (isReroute) null else result.error,
                        )
                    }
                }
            }
        }
    }

    fun startNavigation() {
        if (navigationState.value.activeRoute == null) return
        navigationState.update { it.copy(isNavigating = true, routeError = null) }
        overlayState.update { it.copy(isFollowingLocation = true) }
    }

    fun clearRoute() {
        routeJob?.cancel()
        navigationState.update {
            it.copy(
                isCalculatingRoute = false,
                isRerouting = false,
                routeError = null,
                pendingDestination = null,
                activeRoute = null,
                progress = null,
                isNavigating = false,
            )
        }
        overlayState.update { it.copy(isFollowingLocation = true) }
    }

    fun dismissRouteError() {
        navigationState.update { it.copy(routeError = null, pendingDestination = null) }
    }

    private fun onLocationUpdatedForRoute(location: LocationSpeedState) {
        val currentNav = navigationState.value
        val route = currentNav.activeRoute ?: return
        val lat = location.latitude ?: return
        val lng = location.longitude ?: return
        if (!location.hasFix) return

        val here = GeoPoint(lat, lng)
        val prevSegment = currentNav.progress?.activeSegmentIndex ?: 0
        val nextProgress = NeshanRoutingMath.computeProgress(route, here, prevSegment)
        navigationState.update { it.copy(progress = nextProgress) }

        if (currentNav.isNavigating &&
            location.isMoving &&
            !currentNav.isRerouting &&
            NeshanRoutingMath.isOffRoute(nextProgress)
        ) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastRerouteElapsedMs >= REROUTE_COOLDOWN_MS) {
                requestRoute(origin = here, destination = route.destination, isReroute = true)
            }
        }
    }

    fun setFollowingLocation(following: Boolean) {
        overlayState.update { it.copy(isFollowingLocation = following) }
    }

    fun recenterMapAndResetNorth() {
        overlayState.update {
            it.copy(
                isFollowingLocation = true,
                mapResetNonce = it.mapResetNonce + 1,
            )
        }
    }

    // Media transport controls
    fun togglePlayPause() = mediaSessionHelper.togglePlayPause()

    fun skipToNext() = mediaSessionHelper.skipToNext()

    fun skipToPrevious() = mediaSessionHelper.skipToPrevious()

    fun seekTo(positionMs: Long) = mediaSessionHelper.seekTo(positionMs)

    fun toggleShuffle() = mediaSessionHelper.toggleShuffle()

    fun cycleRepeatMode() = mediaSessionHelper.cycleRepeatMode()

    override fun onCleared() {
        onStop()
        super.onCleared()
    }

    companion object {
        private const val DEFAULT_BIAS_LAT = 35.6892
        private const val DEFAULT_BIAS_LNG = 51.3890
        private const val SEARCH_DEBOUNCE_MS = 350L
        private const val REROUTE_COOLDOWN_MS = 15_000L
    }
}
