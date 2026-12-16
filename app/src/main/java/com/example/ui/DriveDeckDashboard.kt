package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.LauncherUiState
import com.example.apps.InstalledApp
import com.example.navigation.GeoPoint
import com.example.navigation.SearchPlace
import com.example.ui.components.AppDrawerOverlay
import com.example.ui.components.MapCard
import com.example.ui.components.MediaCard
import com.example.ui.components.NavigationRailBar
import com.example.ui.components.SpeedometerCard
import com.example.ui.components.TopStatusBar
import com.example.ui.theme.DriveDeckTheme

@Composable
fun DriveDeckDashboard(
    state: LauncherUiState,
    isDarkTheme: Boolean,
    snackbarHostState: SnackbarHostState,
    onToggleTheme: () -> Unit,
    onToggleAppDrawer: () -> Unit,
    onCloseAppDrawer: () -> Unit,
    onAppSearchQueryChange: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenSettings: () -> Unit,
    onReturnHome: () -> Unit,
    onOpenPhone: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onMapSearchExpandedChange: (Boolean) -> Unit,
    onMapSearchQueryChange: (String) -> Unit,
    onSubmitMapSearch: (String) -> Unit,
    onSelectSearchPlace: (SearchPlace) -> Unit,
    onStartNavigation: () -> Unit,
    onClearRoute: () -> Unit,
    onDismissRouteError: () -> Unit,
    onOpenExternalNavigation: (String, GeoPoint?) -> Unit,
    onUserDraggedMap: () -> Unit,
    onCompassClick: () -> Unit,
    onToggleSpeedUnit: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Collapse inline map search pill on hardware Back press
    BackHandler(enabled = state.isMapSearchExpanded && !state.isAppDrawerOpen) {
        onMapSearchExpandedChange(false)
    }

    val autoColors = DriveDeckTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscapeSplit = maxWidth >= 560.dp
            val compactSpacing = maxWidth < 760.dp || maxHeight < 480.dp
            val cardGap = if (compactSpacing) 10.dp else 14.dp
            val railWidth = when {
                maxWidth < 600.dp -> 72.dp
                maxWidth < 900.dp -> 76.dp
                else -> 82.dp
            }

            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRailBar(
                    isAppDrawerOpen = state.isAppDrawerOpen,
                    volume = state.systemStatus.volume,
                    minVolume = state.systemStatus.minVolume,
                    maxVolume = state.systemStatus.maxVolume,
                    isMuted = state.systemStatus.isMuted,
                    onToggleAppDrawer = onToggleAppDrawer,
                    onOpenSettings = onOpenSettings,
                    onReturnHome = onReturnHome,
                    onOpenPhone = onOpenPhone,
                    onVolumeChange = onVolumeChange,
                    onToggleMute = onToggleMute,
                    railWidth = railWidth,
                )

                VerticalDivider(
                    thickness = 1.dp,
                    color = autoColors.railDivider.copy(alpha = 0.5f),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = cardGap,
                                end = cardGap,
                                top = 4.dp,
                                bottom = cardGap,
                            ),
                    ) {
                        TopStatusBar(
                            formattedTime = state.systemStatus.formattedTime,
                            networkType = state.systemStatus.networkType,
                            signalBars = state.systemStatus.signalBars,
                            bluetoothStatus = state.systemStatus.bluetoothStatus,
                            themeMode = state.settings.themeMode,
                            onToggleTheme = onToggleTheme,
                            onRequestBluetoothPermission = onRequestBluetoothPermission,
                        )

                        Spacer(modifier = Modifier.height(if (compactSpacing) 4.dp else 8.dp))

                        if (isLandscapeSplit) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(cardGap),
                            ) {
                                MapCard(
                                    locationSpeed = state.locationSpeed,
                                    isDarkTheme = isDarkTheme,
                                    isSearchExpanded = state.isMapSearchExpanded,
                                    searchQuery = state.mapSearchQuery,
                                    isFollowingLocation = state.isFollowingLocation,
                                    mapResetNonce = state.mapResetNonce,
                                    navigation = state.navigation,
                                    speedUnit = state.settings.speedUnit,
                                    clockTickKey = state.systemStatus.formattedTime,
                                    onSearchExpandedChange = onMapSearchExpandedChange,
                                    onSearchQueryChange = onMapSearchQueryChange,
                                    onSubmitSearch = onSubmitMapSearch,
                                    onSelectSearchPlace = onSelectSearchPlace,
                                    onStartNavigation = onStartNavigation,
                                    onClearRoute = onClearRoute,
                                    onDismissRouteError = onDismissRouteError,
                                    onOpenExternalNavigation = onOpenExternalNavigation,
                                    onUserDraggedMap = onUserDraggedMap,
                                    onCompassClick = onCompassClick,
                                    onRequestLocationPermission = onRequestLocationPermission,
                                    modifier = Modifier
                                        .weight(0.55f)
                                        .fillMaxHeight(),
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(0.45f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(cardGap),
                                ) {
                                    SpeedometerCard(
                                        speedKmh = state.locationSpeed.speedKmh,
                                        speedMph = state.locationSpeed.speedMph,
                                        speedUnit = state.settings.speedUnit,
                                        gpsStatus = state.locationSpeed.gpsStatus,
                                        onToggleUnit = onToggleSpeedUnit,
                                        modifier = Modifier
                                            .weight(0.50f)
                                            .fillMaxWidth(),
                                    )

                                    MediaCard(
                                        media = state.media,
                                        onTogglePlayPause = onTogglePlayPause,
                                        onSkipPrevious = onSkipPrevious,
                                        onSkipNext = onSkipNext,
                                        onSeekTo = onSeekTo,
                                        onToggleShuffle = onToggleShuffle,
                                        onCycleRepeat = onCycleRepeat,
                                        onOpenNotificationAccess = onOpenNotificationAccess,
                                        modifier = Modifier
                                            .weight(0.50f)
                                            .fillMaxWidth(),
                                    )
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
                                MapCard(
                                    locationSpeed = state.locationSpeed,
                                    isDarkTheme = isDarkTheme,
                                    isSearchExpanded = state.isMapSearchExpanded,
                                    searchQuery = state.mapSearchQuery,
                                    isFollowingLocation = state.isFollowingLocation,
                                    mapResetNonce = state.mapResetNonce,
                                    navigation = state.navigation,
                                    speedUnit = state.settings.speedUnit,
                                    clockTickKey = state.systemStatus.formattedTime,
                                    onSearchExpandedChange = onMapSearchExpandedChange,
                                    onSearchQueryChange = onMapSearchQueryChange,
                                    onSubmitSearch = onSubmitMapSearch,
                                    onSelectSearchPlace = onSelectSearchPlace,
                                    onStartNavigation = onStartNavigation,
                                    onClearRoute = onClearRoute,
                                    onDismissRouteError = onDismissRouteError,
                                    onOpenExternalNavigation = onOpenExternalNavigation,
                                    onUserDraggedMap = onUserDraggedMap,
                                    onCompassClick = onCompassClick,
                                    onRequestLocationPermission = onRequestLocationPermission,
                                    modifier = Modifier
                                        .weight(0.42f)
                                        .fillMaxWidth(),
                                )

                                SpeedometerCard(
                                    speedKmh = state.locationSpeed.speedKmh,
                                    speedMph = state.locationSpeed.speedMph,
                                    speedUnit = state.settings.speedUnit,
                                    gpsStatus = state.locationSpeed.gpsStatus,
                                    onToggleUnit = onToggleSpeedUnit,
                                    modifier = Modifier
                                        .weight(0.28f)
                                        .fillMaxWidth(),
                                )

                                MediaCard(
                                    media = state.media,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onSkipPrevious = onSkipPrevious,
                                    onSkipNext = onSkipNext,
                                    onSeekTo = onSeekTo,
                                    onToggleShuffle = onToggleShuffle,
                                    onCycleRepeat = onCycleRepeat,
                                    onOpenNotificationAccess = onOpenNotificationAccess,
                                    modifier = Modifier
                                        .weight(0.30f)
                                        .fillMaxWidth(),
                                )
                            }
                        }
                    }

                    // Overlay keeps the left Navigation Rail persistent (volume & Home stay reachable)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isAppDrawerOpen,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.97f, animationSpec = tween(200)),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.98f, animationSpec = tween(150)),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        AppDrawerOverlay(
                            apps = state.installedApps,
                            isLoading = state.isLoadingApps,
                            searchQuery = state.appSearchQuery,
                            onSearchQueryChange = onAppSearchQueryChange,
                            onAppClick = onLaunchApp,
                            onDismiss = onCloseAppDrawer,
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}
