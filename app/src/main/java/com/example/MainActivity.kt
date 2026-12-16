package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apps.InstalledApp
import com.example.data.ThemeMode
import com.example.navigation.GeoPoint
import com.example.ui.DriveDeckDashboard
import com.example.ui.theme.DriveDeckTheme
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val launcherViewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by launcherViewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (uiState.settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDarkTheme
                controller.isAppearanceLightNavigationBars = !isDarkTheme
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> launcherViewModel.onStart()
                        Lifecycle.Event.ON_RESUME -> launcherViewModel.onResume()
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
                launcherViewModel.onPermissionsUpdated()
            }

            var requestedInitialPermissions by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                if (!requestedInitialPermissions) {
                    requestedInitialPermissions = true
                    val missing = missingRuntimePermissions(includeLocation = true, includeBluetooth = true)
                    if (missing.isNotEmpty()) {
                        permissionLauncher.launch(missing.toTypedArray())
                    }
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            val coroutineScope = rememberCoroutineScope()

            fun showMessage(message: String) {
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(message)
                }
            }

            DriveDeckTheme(darkTheme = isDarkTheme) {
                DriveDeckDashboard(
                    state = uiState,
                    isDarkTheme = isDarkTheme,
                    snackbarHostState = snackbarHostState,
                    onToggleTheme = launcherViewModel::cycleThemeMode,
                    onToggleAppDrawer = launcherViewModel::toggleAppDrawer,
                    onCloseAppDrawer = launcherViewModel::closeAppDrawer,
                    onAppSearchQueryChange = launcherViewModel::updateAppSearchQuery,
                    onLaunchApp = { app ->
                        if (launchInstalledApp(app)) {
                            launcherViewModel.closeAppDrawer()
                        } else {
                            showMessage(getString(R.string.error_launch_app_failed, app.label))
                        }
                    },
                    onOpenSettings = {
                        if (!launchExternalIntent(Intent(Settings.ACTION_SETTINGS))) {
                            showMessage(getString(R.string.error_no_settings_app))
                        }
                    },
                    onReturnHome = launcherViewModel::returnHome,
                    onOpenPhone = {
                        if (!launchExternalIntent(Intent(Intent.ACTION_DIAL))) {
                            showMessage(getString(R.string.error_no_dialer_app))
                        }
                    },
                    onVolumeChange = launcherViewModel::setVolume,
                    onToggleMute = launcherViewModel::toggleMute,
                    onMapSearchExpandedChange = launcherViewModel::setMapSearchExpanded,
                    onMapSearchQueryChange = launcherViewModel::updateMapSearchQuery,
                    onSubmitMapSearch = { query ->
                        val handledInApp = launcherViewModel.submitMapSearch(query)
                        if (!handledInApp && !launchNavigation(query, null)) {
                            showMessage(getString(R.string.error_no_maps_app))
                        }
                    },
                    onSelectSearchPlace = launcherViewModel::selectSearchPlace,
                    onStartNavigation = launcherViewModel::startNavigation,
                    onClearRoute = launcherViewModel::clearRoute,
                    onDismissRouteError = launcherViewModel::dismissRouteError,
                    onOpenExternalNavigation = { query, point ->
                        launcherViewModel.setMapSearchExpanded(false)
                        if (!launchNavigation(query, point)) {
                            showMessage(getString(R.string.error_no_maps_app))
                        }
                    },
                    onUserDraggedMap = { launcherViewModel.setFollowingLocation(false) },
                    onCompassClick = launcherViewModel::recenterMapAndResetNorth,
                    onToggleSpeedUnit = launcherViewModel::toggleSpeedUnit,
                    onTogglePlayPause = launcherViewModel::togglePlayPause,
                    onSkipPrevious = launcherViewModel::skipToPrevious,
                    onSkipNext = launcherViewModel::skipToNext,
                    onSeekTo = launcherViewModel::seekTo,
                    onToggleShuffle = launcherViewModel::toggleShuffle,
                    onCycleRepeat = launcherViewModel::cycleRepeatMode,
                    onOpenNotificationAccess = {
                        if (!launchExternalIntent(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))) {
                            showMessage(getString(R.string.error_no_settings_app))
                        }
                    },
                    onRequestLocationPermission = {
                        val missing = missingRuntimePermissions(includeLocation = true, includeBluetooth = false)
                        if (missing.isNotEmpty()) {
                            permissionLauncher.launch(missing.toTypedArray())
                        } else {
                            launcherViewModel.onPermissionsUpdated()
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
                )
            }
        }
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
    ): List<String> = buildList {
        if (includeLocation) {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (includeBluetooth && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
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

    private fun launchNavigation(query: String, point: GeoPoint?): Boolean {
        val encoded = Uri.encode(query)
        val candidates = if (point != null) {
            val lat = String.format(Locale.US, "%.6f", point.latitude)
            val lng = String.format(Locale.US, "%.6f", point.longitude)
            listOf(
                Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng($encoded)")).apply {
                    setPackage(NESHAN_NAVIGATOR_PACKAGE)
                },
                Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$lat,$lng")).apply {
                    setPackage(GOOGLE_MAPS_PACKAGE)
                },
                Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng($encoded)")),
            )
        } else {
            listOf(
                Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")).apply {
                    setPackage(NESHAN_NAVIGATOR_PACKAGE)
                },
                Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$encoded")).apply {
                    setPackage(GOOGLE_MAPS_PACKAGE)
                },
                Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")),
            )
        }
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(packageManager) != null) {
                val launched = runCatching {
                    startActivity(intent)
                    true
                }.getOrDefault(false)
                if (launched) return true
            }
        }
        return false
    }

    companion object {
        private const val NESHAN_NAVIGATOR_PACKAGE = "org.rajman.neshan.traffic.tehran.navigator"
        private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"
    }
}
