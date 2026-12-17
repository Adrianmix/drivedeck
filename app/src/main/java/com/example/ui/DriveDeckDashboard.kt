package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.LauncherUiState
import com.example.R
import com.example.apps.InstalledApp
import com.example.data.SpeedUnit
import com.example.navigation.GeoPoint
import com.example.navigation.SearchPlace
import com.example.ui.components.AppDrawerOverlay
import com.example.ui.components.MapCard
import com.example.ui.components.MediaCard
import com.example.ui.components.NavigationRailBar
import com.example.ui.components.RouteGuidanceCard
import com.example.ui.components.SpeedometerCard
import com.example.ui.components.TopStatusBar
import com.example.ui.components.VolumeSliderPopover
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
    var isVolumeOpen by remember { mutableStateOf(false) }

    // Collapse inline map search pill on hardware Back press
    BackHandler(enabled = state.isMapSearchExpanded && !state.isAppDrawerOpen && !isVolumeOpen) {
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
            val speedWeight = if (veryCompactHeight) 0.48f else 0.50f
            val mediaWeight = if (veryCompactHeight) 0.52f else 0.50f

            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRailBar(
                    isAppDrawerOpen = state.isAppDrawerOpen,
                    isVolumeOpen = isVolumeOpen,
                    volume = state.systemStatus.volume,
                    minVolume = state.systemStatus.minVolume,
                    maxVolume = state.systemStatus.maxVolume,
                    isMuted = state.systemStatus.isMuted,
                    onToggleAppDrawer = {
                        isVolumeOpen = false
                        onToggleAppDrawer()
                    },
                    onOpenSettings = {
                        isVolumeOpen = false
                        onOpenSettings()
                    },
                    onReturnHome = {
                        isVolumeOpen = false
                        onReturnHome()
                    },
                    onOpenPhone = {
                        isVolumeOpen = false
                        onOpenPhone()
                    },
                    onToggleVolume = { isVolumeOpen = !isVolumeOpen },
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
                                top = topPad,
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

                        Spacer(modifier = Modifier.height(if (veryCompactHeight) 2.dp else if (compactSpacing) 4.dp else 8.dp))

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
                                    onSearchExpandedChange = { expanded ->
                                        if (expanded) isVolumeOpen = false
                                        onMapSearchExpandedChange(expanded)
                                    },
                                    onSearchQueryChange = onMapSearchQueryChange,
                                    onSubmitSearch = onSubmitMapSearch,
                                    onSelectSearchPlace = onSelectSearchPlace,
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
                                    SpeedometerOrGuidanceCard(
                                        state = state,
                                        onToggleSpeedUnit = onToggleSpeedUnit,
                                        onStartNavigation = onStartNavigation,
                                        onClearRoute = onClearRoute,
                                        onOpenExternalNavigation = onOpenExternalNavigation,
                                        modifier = Modifier
                                            .weight(speedWeight)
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
                                            .weight(mediaWeight)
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
                                    onSearchExpandedChange = { expanded ->
                                        if (expanded) isVolumeOpen = false
                                        onMapSearchExpandedChange(expanded)
                                    },
                                    onSearchQueryChange = onMapSearchQueryChange,
                                    onSubmitSearch = onSubmitMapSearch,
                                    onSelectSearchPlace = onSelectSearchPlace,
                                    onDismissRouteError = onDismissRouteError,
                                    onOpenExternalNavigation = onOpenExternalNavigation,
                                    onUserDraggedMap = onUserDraggedMap,
                                    onCompassClick = onCompassClick,
                                    onRequestLocationPermission = onRequestLocationPermission,
                                    modifier = Modifier
                                        .weight(0.40f)
                                        .fillMaxWidth(),
                                )

                                SpeedometerOrGuidanceCard(
                                    state = state,
                                    onToggleSpeedUnit = onToggleSpeedUnit,
                                    onStartNavigation = onStartNavigation,
                                    onClearRoute = onClearRoute,
                                    onOpenExternalNavigation = onOpenExternalNavigation,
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
                                        .weight(0.32f)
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

                    // Tap-outside backdrop for the floating volume slider (works above map & app drawer)
                    if (isVolumeOpen) {
                        // Registered when opened so Back dismisses the volume popover before the App Drawer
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

                    val popoverMaxHeight = (availableHeight - cardGap * 2).coerceAtLeast(180.dp)
                    val popoverHeight = (availableHeight * 0.78f).coerceIn(200.dp, 320.dp)
                        .coerceAtMost(popoverMaxHeight)

                    androidx.compose.animation.AnimatedVisibility(
                        visible = isVolumeOpen,
                        enter = fadeIn(tween(150)) +
                            slideInHorizontally(tween(170)) { -it / 3 } +
                            scaleIn(
                                initialScale = 0.92f,
                                transformOrigin = TransformOrigin(0f, 1f),
                                animationSpec = tween(170),
                            ),
                        exit = fadeOut(tween(120)) +
                            slideOutHorizontally(tween(120)) { -it / 4 } +
                            scaleOut(
                                targetScale = 0.94f,
                                transformOrigin = TransformOrigin(0f, 1f),
                                animationSpec = tween(120),
                            ),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = cardGap, bottom = cardGap),
                    ) {
                        VolumeSliderPopover(
                            volume = state.systemStatus.volume,
                            minVolume = state.systemStatus.minVolume,
                            maxVolume = state.systemStatus.maxVolume,
                            isMuted = state.systemStatus.isMuted,
                            onVolumeChange = onVolumeChange,
                            onToggleMute = onToggleMute,
                            modifier = Modifier
                                .width(68.dp)
                                .height(popoverHeight),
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

@Composable
private fun SpeedometerOrGuidanceCard(
    state: LauncherUiState,
    onToggleSpeedUnit: () -> Unit,
    onStartNavigation: () -> Unit,
    onClearRoute: () -> Unit,
    onOpenExternalNavigation: (String, GeoPoint?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val showGuidance = state.navigation.activeRoute != null || state.navigation.isCalculatingRoute
    val displaySpeed = if (state.settings.speedUnit == SpeedUnit.KMH) {
        state.locationSpeed.speedKmh
    } else {
        state.locationSpeed.speedMph
    }

    AnimatedContent(
        targetState = showGuidance,
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(initialScale = 0.98f, animationSpec = tween(180)))
                .togetherWith(fadeOut(tween(140)))
        },
        modifier = modifier,
        label = "speedometer_or_guidance",
    ) { guidanceVisible ->
        if (guidanceVisible) {
            RouteGuidanceCard(
                navigation = state.navigation,
                speedDisplay = displaySpeed,
                speedUnit = state.settings.speedUnit,
                clockTickKey = state.systemStatus.formattedTime,
                onStartNavigation = onStartNavigation,
                onClearRoute = onClearRoute,
                onOpenExternal = { place -> onOpenExternalNavigation(place.title, place.location) },
                onToggleSpeedUnit = onToggleSpeedUnit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            SpeedometerCard(
                speedKmh = state.locationSpeed.speedKmh,
                speedMph = state.locationSpeed.speedMph,
                speedUnit = state.settings.speedUnit,
                gpsStatus = state.locationSpeed.gpsStatus,
                onToggleUnit = onToggleSpeedUnit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
