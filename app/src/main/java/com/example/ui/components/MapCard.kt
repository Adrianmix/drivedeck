package com.example.ui.components

import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.view.Gravity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.SpeedUnit
import com.example.navigation.GeoPoint
import com.example.navigation.NavigationUiState
import com.example.navigation.SearchPlace
import com.example.system.GpsStatus
import com.example.system.LocationSpeedState
import com.example.ui.theme.AutomotiveColors
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private val DEFAULT_MAP_CENTER = LatLng(35.6892, 51.3890)
private const val NESHAN_STYLE_LIGHT = "https://static.neshan.org/sdk/maplibre/styles/light.json"
private const val NESHAN_STYLE_DARK = "https://static.neshan.org/sdk/maplibre/styles/dark.json"
private const val PUCK_IMAGE_ID = "drivedeck_nav_puck_image"
private const val PUCK_SOURCE_ID = "drivedeck_nav_puck_source"
private const val PUCK_LAYER_ID = "drivedeck_nav_puck_layer"
private const val PUCK_BEARING_PROP = "bearing"

fun isNeshanApiKeyConfigured(): Boolean {
    val key = BuildConfig.NESHAN_API_KEY.trim()
    return key.isNotEmpty() && !key.startsWith("YOUR_") && key != "NESHAN_API_KEY"
}

@Composable
fun MapCard(
    locationSpeed: LocationSpeedState,
    isDarkTheme: Boolean,
    isSearchExpanded: Boolean,
    searchQuery: String,
    isFollowingLocation: Boolean,
    mapResetNonce: Int,
    navigation: NavigationUiState,
    speedUnit: SpeedUnit,
    clockTickKey: String,
    onSearchExpandedChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSelectSearchPlace: (SearchPlace) -> Unit,
    onStartNavigation: () -> Unit,
    onClearRoute: () -> Unit,
    onDismissRouteError: () -> Unit,
    onOpenExternalNavigation: (String, GeoPoint?) -> Unit,
    onUserDraggedMap: () -> Unit,
    onCompassClick: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val cardShape = RoundedCornerShape(20.dp)
    val hasValidKey = remember { isNeshanApiKeyConfigured() }
    val tileError by NeshanTileErrorMonitor.tileError.collectAsStateWithLifecycle()
    var displayedBearing by remember { mutableFloatStateOf(0f) }
    var hasMapLoadError by remember { mutableStateOf(false) }
    var retryNonce by remember { mutableIntStateOf(0) }
    val showFallbackMap = !hasValidKey || (tileError?.isAuthFailure == true)
    val userGeoPoint = if (locationSpeed.hasFix && locationSpeed.latitude != null && locationSpeed.longitude != null) {
        GeoPoint(locationSpeed.latitude, locationSpeed.longitude)
    } else {
        null
    }

    BoxWithConstraints(
        modifier = modifier
            .clip(cardShape)
            .background(autoColors.mapFallbackBg)
            .border(1.dp, autoColors.cardBorder, cardShape)
            .testTag("map_card"),
    ) {
        val compact = maxWidth < 400.dp || maxHeight < 360.dp
        val overlayPadding = if (compact) 12.dp else 16.dp

        if (!showFallbackMap) {
            LiveNeshanMapLayer(
                locationSpeed = locationSpeed,
                isDarkTheme = isDarkTheme,
                isFollowingLocation = isFollowingLocation,
                mapResetNonce = mapResetNonce,
                retryNonce = retryNonce,
                navigation = navigation,
                onUserDraggedMap = onUserDraggedMap,
                onBearingChanged = { displayedBearing = it },
                onLoadErrorChanged = { hasMapLoadError = it },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val targetFallbackBearing = if (isFollowingLocation && locationSpeed.isMoving) {
                locationSpeed.bearing
            } else {
                0f
            }
            val animatedFallbackBearing by animateFloatAsState(
                targetValue = targetFallbackBearing,
                animationSpec = spring(),
                label = "fallback_map_bearing",
            )
            LaunchedEffect(animatedFallbackBearing) {
                displayedBearing = animatedFallbackBearing
            }
            SchematicMapBackdrop(
                bearing = animatedFallbackBearing,
                hasFix = locationSpeed.hasFix,
                colors = autoColors,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Top floating overlay: search pill + compass, followed by dropdown or route guidance card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .padding(overlayPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val collapsedMaxWidth = (this@BoxWithConstraints.maxWidth * 0.56f).coerceIn(180.dp, 310.dp)
                FloatingSearchPill(
                    expanded = isSearchExpanded,
                    query = searchQuery,
                    onExpandedChange = onSearchExpandedChange,
                    onQueryChange = onSearchQueryChange,
                    onSubmit = onSubmitSearch,
                    modifier = if (isSearchExpanded) {
                        Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    } else {
                        Modifier
                            .widthIn(max = collapsedMaxWidth)
                            .fillMaxWidth(0.62f)
                    },
                )

                CompassButton(
                    bearingDegrees = displayedBearing,
                    isFollowingLocation = isFollowingLocation,
                    onClick = onCompassClick,
                    modifier = Modifier.testTag("map_compass_button"),
                )
            }

            val showSearchDropdown = isSearchExpanded && (
                !navigation.isServiceKeyConfigured ||
                    navigation.isSearching ||
                    navigation.searchResults.isNotEmpty() ||
                    navigation.searchError != null ||
                    (navigation.hasSearched && searchQuery.trim().length >= 2)
                )
            val availableWidth = (this@BoxWithConstraints.maxWidth - overlayPadding * 2).coerceAtLeast(180.dp)

            if (showSearchDropdown) {
                SearchResultsDropdown(
                    query = searchQuery,
                    navigation = navigation,
                    userLocation = userGeoPoint,
                    speedUnit = speedUnit,
                    onSelectPlace = onSelectSearchPlace,
                    onOpenExternalSearch = { query -> onOpenExternalNavigation(query, null) },
                    modifier = Modifier
                        .widthIn(max = availableWidth.coerceAtMost(380.dp))
                        .fillMaxWidth(if (compact) 1f else 0.78f),
                )
            } else if (navigation.activeRoute != null || navigation.isCalculatingRoute) {
                RouteGuidanceCard(
                    navigation = navigation,
                    speedUnit = speedUnit,
                    clockTickKey = clockTickKey,
                    onStartNavigation = onStartNavigation,
                    onClearRoute = onClearRoute,
                    onOpenExternal = { place -> onOpenExternalNavigation(place.title, place.location) },
                    modifier = Modifier
                        .widthIn(max = availableWidth.coerceAtMost(320.dp))
                        .fillMaxWidth(if (compact) 0.92f else 0.66f),
                )
            }
        }

        // Bottom status banners (GPS permission prompt / API key or tile error notice / coordinates)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(overlayPadding)
                .widthIn(max = (maxWidth - overlayPadding * 2).coerceAtMost(460.dp)),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (locationSpeed.gpsStatus == GpsStatus.PERMISSION_DENIED) {
                GpsPermissionBanner(onEnableClick = onRequestLocationPermission)
            } else if (showFallbackMap) {
                CoordinateStatusChip(locationSpeed = locationSpeed)
            }

            val onRetryMap: () -> Unit = remember {
                {
                    NeshanTileErrorMonitor.clear()
                    hasMapLoadError = false
                    retryNonce += 1
                }
            }
            val activeTileError = tileError

            if (!hasValidKey) {
                MapNoticeBanner(
                    title = stringResource(R.string.map_api_key_notice_title),
                    body = stringResource(R.string.map_api_key_notice_body),
                    isWarning = false,
                    modifier = Modifier.testTag("map_api_key_notice_banner"),
                )
            } else if (activeTileError != null) {
                val (errorTitle, errorBody) = neshanTileErrorStrings(activeTileError)
                MapNoticeBanner(
                    title = errorTitle,
                    body = errorBody,
                    isWarning = true,
                    onRetry = onRetryMap,
                    modifier = Modifier.testTag("map_tile_error_banner"),
                )
            } else if (hasMapLoadError) {
                MapNoticeBanner(
                    title = stringResource(R.string.map_load_error_title),
                    body = stringResource(R.string.map_load_error_body),
                    isWarning = true,
                    onRetry = onRetryMap,
                    modifier = Modifier.testTag("map_load_error_banner"),
                )
            }

            val routeError = navigation.routeError
            if (routeError != null) {
                val pending = navigation.pendingDestination
                MapNoticeBanner(
                    title = stringResource(R.string.nav_route_error_title),
                    body = serviceErrorMessage(routeError),
                    isWarning = true,
                    actionLabel = stringResource(
                        if (pending != null) R.string.nav_open_in_neshan else R.string.action_dismiss,
                    ),
                    onRetry = {
                        if (pending != null) {
                            onOpenExternalNavigation(pending.title, pending.location)
                        }
                        onDismissRouteError()
                    },
                    modifier = Modifier.testTag("map_route_error_banner"),
                )
            }
        }
    }
}

@Composable
private fun LiveNeshanMapLayer(
    locationSpeed: LocationSpeedState,
    isDarkTheme: Boolean,
    isFollowingLocation: Boolean,
    mapResetNonce: Int,
    retryNonce: Int,
    navigation: NavigationUiState,
    onUserDraggedMap: () -> Unit,
    onBearingChanged: (Float) -> Unit,
    onLoadErrorChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val autoColors = DriveDeckTheme.colors

    val latestOnUserDragged by rememberUpdatedState(onUserDraggedMap)
    val latestOnBearingChanged by rememberUpdatedState(onBearingChanged)
    val latestOnLoadError by rememberUpdatedState(onLoadErrorChanged)
    val latestLocation by rememberUpdatedState(locationSpeed)
    val latestRoute by rememberUpdatedState(navigation.activeRoute)

    val puckBitmap = remember(autoColors.navPuckBg, autoColors.navPuckArrow, density) {
        val sizePx = with(density) { 44.dp.roundToPx() }
        createNavigationPuckBitmap(
            sizePx = sizePx,
            puckBgArgb = autoColors.navPuckBg.toArgb(),
            arrowArgb = autoColors.navPuckArrow.toArgb(),
        )
    }

    val destPinBitmap = remember(autoColors.routeDestinationPin, autoColors.navPuckBg, density) {
        val sizePx = with(density) { 36.dp.roundToPx() }
        createDestinationPinBitmap(
            sizePx = sizePx,
            pinColorArgb = autoColors.routeDestinationPin.toArgb(),
            innerColorArgb = autoColors.navPuckBg.toArgb(),
        )
    }

    val mapView = remember(context) {
        val appContext = context.applicationContext
        MapLibre.getInstance(appContext)
        NeshanTileErrorMonitor.installIfNeeded(appContext)
        val options = MapLibreMapOptions.createFromAttributes(context)
            .textureMode(true)
        MapView(context, options).apply {
            onCreate(null)
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var loadedStyle by remember { mutableStateOf<Style?>(null) }

    // Forward lifecycle and low-memory callbacks safely with zero leaks
    DisposableEffect(lifecycleOwner, mapView) {
        var isStarted = false
        var isResumed = false
        var isDestroyed = false

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (isDestroyed) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (!isStarted) {
                        mapView.onStart()
                        isStarted = true
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!isStarted) {
                        mapView.onStart()
                        isStarted = true
                    }
                    if (!isResumed) {
                        mapView.onResume()
                        isResumed = true
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    if (isResumed) {
                        mapView.onPause()
                        isResumed = false
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    if (isResumed) {
                        mapView.onPause()
                        isResumed = false
                    }
                    if (isStarted) {
                        mapView.onStop()
                        isStarted = false
                    }
                }
                Lifecycle.Event.ON_DESTROY -> {
                    if (!isDestroyed) {
                        mapView.onDestroy()
                        isDestroyed = true
                    }
                }
                else -> Unit
            }
        }

        val memoryCallbacks = object : ComponentCallbacks2 {
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            @Deprecated("Deprecated in Java")
            override fun onLowMemory() {
                if (!isDestroyed) mapView.onLowMemory()
            }
            override fun onTrimMemory(level: Int) {
                if (!isDestroyed && level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
                    mapView.onLowMemory()
                }
            }
        }

        val failListener = MapView.OnDidFailLoadingMapListener {
            latestOnLoadError(true)
        }

        val moveStartedListener = MapLibreMap.OnCameraMoveStartedListener { reason ->
            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                latestOnUserDragged()
            }
        }

        var moveListener: MapLibreMap.OnCameraMoveListener? = null

        mapView.addOnDidFailLoadingMapListener(failListener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        context.applicationContext.registerComponentCallbacks(memoryCallbacks)

        val currentState = lifecycleOwner.lifecycle.currentState
        if (currentState.isAtLeast(Lifecycle.State.STARTED) && !isStarted) {
            mapView.onStart()
            isStarted = true
        }
        if (currentState.isAtLeast(Lifecycle.State.RESUMED) && !isResumed) {
            mapView.onResume()
            isResumed = true
        }

        mapView.getMapAsync { map ->
            if (isDestroyed) return@getMapAsync
            val marginPx = with(density) { 12.dp.roundToPx() }
            map.uiSettings.apply {
                isCompassEnabled = false
                isRotateGesturesEnabled = true
                isTiltGesturesEnabled = true
                isScrollGesturesEnabled = true
                isZoomGesturesEnabled = true
                logoGravity = Gravity.BOTTOM or Gravity.END
                attributionGravity = Gravity.BOTTOM or Gravity.END
                setLogoMargins(marginPx, marginPx, marginPx, marginPx)
                setAttributionMargins(marginPx, marginPx, marginPx * 8, marginPx)
            }

            val initialLat = latestLocation.latitude
            val initialLng = latestLocation.longitude
            val initialTarget = if (initialLat != null && initialLng != null) {
                LatLng(initialLat, initialLng)
            } else {
                DEFAULT_MAP_CENTER
            }
            val initialZoom = if (initialLat != null && initialLng != null) 15.5 else 12.0
            map.cameraPosition = CameraPosition.Builder()
                .target(initialTarget)
                .zoom(initialZoom)
                .build()

            val cameraMoveListener = MapLibreMap.OnCameraMoveListener {
                latestOnBearingChanged(map.cameraPosition.bearing.toFloat())
            }
            moveListener = cameraMoveListener
            map.addOnCameraMoveStartedListener(moveStartedListener)
            map.addOnCameraMoveListener(cameraMoveListener)

            mapLibreMap = map
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            context.applicationContext.unregisterComponentCallbacks(memoryCallbacks)
            mapView.removeOnDidFailLoadingMapListener(failListener)
            mapLibreMap?.let { map ->
                map.removeOnCameraMoveStartedListener(moveStartedListener)
                moveListener?.let { map.removeOnCameraMoveListener(it) }
            }
            if (isResumed) {
                runCatching { mapView.onPause() }
                isResumed = false
            }
            if (isStarted) {
                runCatching { mapView.onStop() }
                isStarted = false
            }
            if (!isDestroyed) {
                runCatching { mapView.onDestroy() }
                isDestroyed = true
            }
            mapLibreMap = null
            loadedStyle = null
        }
    }

    // Apply Neshan official dark/light style and re-attach puck + route layers
    LaunchedEffect(mapLibreMap, isDarkTheme, puckBitmap, destPinBitmap, retryNonce) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val styleUri = if (isDarkTheme) NESHAN_STYLE_DARK else NESHAN_STYLE_LIGHT
        map.setStyle(Style.Builder().fromUri(styleUri)) { style ->
            if (!style.isFullyLoaded) return@setStyle
            latestOnLoadError(false)
            ensureNavigationPuckLayer(style, puckBitmap)
            ensureRouteLayers(
                style = style,
                anchorLayerId = PUCK_LAYER_ID,
                destPinBitmap = destPinBitmap,
                lineCoreArgb = autoColors.routeLineCore.toArgb(),
                lineCasingArgb = autoColors.routeLineCasing.toArgb(),
            )
            updateNavigationPuck(style, latestLocation)
            updateRouteLayers(style, latestRoute)
            loadedStyle = style
        }
    }

    // Update drawn route polyline and destination pin whenever the active route changes
    LaunchedEffect(loadedStyle, navigation.activeRoute) {
        val style = loadedStyle ?: return@LaunchedEffect
        if (style.isFullyLoaded) {
            updateRouteLayers(style, navigation.activeRoute)
        }
    }

    // Fit camera cleanly to route overview bounds when a new route is previewed
    LaunchedEffect(mapLibreMap, navigation.routeFitNonce) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (navigation.routeFitNonce <= 0) return@LaunchedEffect
        val route = latestRoute ?: return@LaunchedEffect
        val userPt = latestLocation.let { loc ->
            if (loc.hasFix && loc.latitude != null && loc.longitude != null) {
                GeoPoint(loc.latitude, loc.longitude)
            } else {
                null
            }
        }
        val padSide = with(density) { 56.dp.roundToPx() }
        val padTop = with(density) { 196.dp.roundToPx() }
        val padBottom = with(density) { 64.dp.roundToPx() }
        fitCameraToRoute(
            map = map,
            route = route,
            userLocation = userPt,
            paddingLeftPx = padSide,
            paddingTopPx = padTop,
            paddingRightPx = padSide,
            paddingBottomPx = padBottom,
        )
    }

    // Update live navigation puck position and follow camera
    LaunchedEffect(
        mapLibreMap,
        loadedStyle,
        locationSpeed.latitude,
        locationSpeed.longitude,
        locationSpeed.bearing,
        locationSpeed.isMoving,
        isFollowingLocation,
        navigation.isNavigating,
    ) {
        val style = loadedStyle
        if (style != null && style.isFullyLoaded) {
            updateNavigationPuck(style, locationSpeed)
        }

        val map = mapLibreMap ?: return@LaunchedEffect
        val lat = locationSpeed.latitude ?: return@LaunchedEffect
        val lng = locationSpeed.longitude ?: return@LaunchedEffect

        if (isFollowingLocation) {
            val drivingView = navigation.isNavigating || locationSpeed.isMoving
            val targetZoom = when {
                navigation.isNavigating -> 16.8
                locationSpeed.isMoving -> 16.5
                else -> 15.5
            }
            val cameraPos = CameraPosition.Builder()
                .target(LatLng(lat, lng))
                .zoom(targetZoom)
                .tilt(if (drivingView) 45.0 else 0.0)
                .bearing(if (drivingView) locationSpeed.bearing.toDouble() else 0.0)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(cameraPos), 700)
        }
    }

    // Compass button tap: re-center on user location and reset north
    LaunchedEffect(mapLibreMap, mapResetNonce) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (mapResetNonce <= 0) return@LaunchedEffect
        val lat = latestLocation.latitude
        val lng = latestLocation.longitude
        val target = if (lat != null && lng != null) {
            LatLng(lat, lng)
        } else {
            map.cameraPosition.target ?: DEFAULT_MAP_CENTER
        }
        val resetPos = CameraPosition.Builder()
            .target(target)
            .zoom(map.cameraPosition.zoom.coerceAtLeast(15.5))
            .bearing(0.0)
            .tilt(0.0)
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(resetPos), 500)
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
    )
}

private fun ensureNavigationPuckLayer(style: Style, puckBitmap: Bitmap) {
    if (style.getImage(PUCK_IMAGE_ID) != null) {
        style.removeImage(PUCK_IMAGE_ID)
    }
    style.addImage(PUCK_IMAGE_ID, puckBitmap)

    if (style.getSource(PUCK_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(PUCK_SOURCE_ID, FeatureCollection.fromFeatures(emptyArray())))
    }

    if (style.getLayer(PUCK_LAYER_ID) == null) {
        val layer = SymbolLayer(PUCK_LAYER_ID, PUCK_SOURCE_ID).withProperties(
            PropertyFactory.iconImage(PUCK_IMAGE_ID),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
            PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
            PropertyFactory.iconRotate(Expression.get(PUCK_BEARING_PROP)),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        )
        style.addLayer(layer)
    }
}

private fun updateNavigationPuck(style: Style, locationSpeed: LocationSpeedState) {
    val source = style.getSourceAs<GeoJsonSource>(PUCK_SOURCE_ID) ?: return
    val lat = locationSpeed.latitude
    val lng = locationSpeed.longitude
    if (locationSpeed.hasFix && lat != null && lng != null) {
        val feature = Feature.fromGeometry(Point.fromLngLat(lng, lat)).apply {
            addNumberProperty(PUCK_BEARING_PROP, locationSpeed.bearing)
        }
        source.setGeoJson(feature)
    } else {
        source.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
    }
}

@Composable
private fun SchematicMapBackdrop(
    bearing: Float,
    hasFix: Boolean,
    colors: AutomotiveColors,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.52f)

        drawRect(color = colors.mapFallbackBg)

        rotate(degrees = -bearing, pivot = center) {
            // Subtle waterfront wedge in upper-right corner
            val waterPath = Path().apply {
                moveTo(w * 0.68f, -h * 0.2f)
                lineTo(w * 1.25f, -h * 0.2f)
                lineTo(w * 1.25f, h * 0.34f)
                quadraticTo(w * 0.90f, h * 0.22f, w * 0.68f, -h * 0.2f)
                close()
            }
            drawPath(waterPath, color = colors.mapFallbackWater)

            // Minor angled urban street grid
            val minorStroke = 1.5.dp.toPx()
            val spacing = 34.dp.toPx()
            var offset = -w
            while (offset < w * 2f) {
                drawLine(
                    color = colors.mapFallbackRoadMinor,
                    start = Offset(offset, -h * 0.4f),
                    end = Offset(offset - h * 0.45f, h * 1.4f),
                    strokeWidth = minorStroke,
                )
                drawLine(
                    color = colors.mapFallbackRoadMinor,
                    start = Offset(-w * 0.4f, offset * 0.72f),
                    end = Offset(w * 1.4f, offset * 0.72f + w * 0.28f),
                    strokeWidth = minorStroke,
                )
                offset += spacing
            }

            // Major secondary roads
            val majorStroke = 4.dp.toPx()
            drawLine(
                color = colors.mapFallbackRoadMajor,
                start = Offset(w * 0.12f, -h * 0.2f),
                end = Offset(w * 0.30f, h * 1.25f),
                strokeWidth = majorStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = colors.mapFallbackRoadMajor,
                start = Offset(-w * 0.15f, h * 0.38f),
                end = Offset(w * 1.15f, h * 0.56f),
                strokeWidth = majorStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = colors.mapFallbackRoadMajor,
                start = Offset(w * 0.72f, -h * 0.15f),
                end = Offset(w * 0.56f, h * 1.2f),
                strokeWidth = majorStroke,
                cap = StrokeCap.Round,
            )

            // Sweeping primary expressway corridor
            val highwayPath = Path().apply {
                moveTo(w * 0.49f, h * 1.2f)
                lineTo(w * 0.49f, h * 0.56f)
                cubicTo(w * 0.49f, h * 0.40f, w * 0.64f, h * 0.34f, w * 0.92f, h * 0.16f)
            }
            drawPath(
                path = highwayPath,
                color = colors.mapFallbackRoadAccent,
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = highwayPath,
                color = colors.mapFallbackRoadMajor,
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        // Centered driver navigation puck
        val puckCenter = Offset(w * 0.5f, h * 0.56f)
        val puckRadius = 21.dp.toPx()
        if (hasFix) {
            drawCircle(
                color = colors.navPuckArrow.copy(alpha = 0.16f),
                radius = puckRadius * 1.85f,
                center = puckCenter,
            )
        }
        drawCircle(
            color = colors.navPuckArrow.copy(alpha = 0.22f),
            radius = puckRadius + 3.dp.toPx(),
            center = puckCenter,
        )
        drawCircle(
            color = colors.navPuckBg,
            radius = puckRadius,
            center = puckCenter,
        )
        val arrowPath = Path().apply {
            moveTo(puckCenter.x, puckCenter.y - puckRadius * 0.54f)
            lineTo(puckCenter.x + puckRadius * 0.42f, puckCenter.y + puckRadius * 0.42f)
            lineTo(puckCenter.x, puckCenter.y + puckRadius * 0.20f)
            lineTo(puckCenter.x - puckRadius * 0.42f, puckCenter.y + puckRadius * 0.42f)
            close()
        }
        drawPath(arrowPath, color = colors.navPuckArrow)
    }
}

@Composable
private fun FloatingSearchPill(
    expanded: Boolean,
    query: String,
    onExpandedChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    AnimatedContent(
        targetState = expanded,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier,
        label = "map_search_pill",
    ) { isExpanded ->
        if (isExpanded) {
            LaunchedEffect(Unit) {
                runCatching { focusRequester.requestFocus() }
                keyboardController?.show()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(autoColors.mapOverlaySurface)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), shape)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.map_search_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (query.isNotBlank()) {
                                    keyboardController?.hide()
                                    onSubmit(query.trim())
                                }
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("map_search_input"),
                    )
                }
                if (query.isNotBlank()) {
                    IconButton(
                        onClick = {
                            keyboardController?.hide()
                            onSubmit(query.trim())
                        },
                        modifier = Modifier.testTag("map_search_go_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = stringResource(R.string.cd_map_navigate),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        if (query.isNotEmpty()) {
                            onQueryChange("")
                        } else {
                            onExpandedChange(false)
                        }
                    },
                    modifier = Modifier.testTag("map_search_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_map_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else {
            val interactionSource = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(autoColors.mapOverlaySurface)
                    .border(1.dp, autoColors.mapOverlayBorder, shape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true),
                        onClick = { onExpandedChange(true) },
                    )
                    .padding(horizontal = 16.dp)
                    .testTag("map_search_pill_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_map_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.map_search_hint),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CompassButton(
    bearingDegrees: Float,
    isFollowingLocation: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val cd = stringResource(R.string.cd_map_compass)
    val borderColor = if (isFollowingLocation) {
        autoColors.mapOverlayBorder
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(autoColors.compassBackground)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .semantics { contentDescription = cd },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(30.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = size.minDimension / 2f

            // Subtle outer cardinal tick marks
            for (deg in 0 until 360 step 45) {
                rotate(deg.toFloat(), pivot = Offset(cx, cy)) {
                    val isCardinal = deg % 90 == 0
                    val tickLen = if (isCardinal) 3.dp.toPx() else 1.5.dp.toPx()
                    drawLine(
                        color = autoColors.compassSouth.copy(alpha = if (isCardinal) 0.7f else 0.35f),
                        start = Offset(cx, 1.dp.toPx()),
                        end = Offset(cx, 1.dp.toPx() + tickLen),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Rotating compass needle (red tip points North)
            rotate(-bearingDegrees, pivot = Offset(cx, cy)) {
                val needleHalfLen = radius * 0.72f
                val needleHalfWidth = radius * 0.24f

                val northPath = Path().apply {
                    moveTo(cx, cy - needleHalfLen)
                    lineTo(cx + needleHalfWidth, cy)
                    lineTo(cx - needleHalfWidth, cy)
                    close()
                }
                drawPath(northPath, color = autoColors.compassNorth)

                val southPath = Path().apply {
                    moveTo(cx, cy + needleHalfLen)
                    lineTo(cx + needleHalfWidth, cy)
                    lineTo(cx - needleHalfWidth, cy)
                    close()
                }
                drawPath(southPath, color = autoColors.compassSouth)

                drawCircle(
                    color = autoColors.compassBackground,
                    radius = 1.8.dp.toPx(),
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

@Composable
private fun CoordinateStatusChip(locationSpeed: LocationSpeedState) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val label = if (locationSpeed.hasFix && locationSpeed.latitude != null && locationSpeed.longitude != null) {
        stringResource(R.string.map_coords_format, locationSpeed.latitude, locationSpeed.longitude)
    } else {
        stringResource(R.string.map_gps_acquiring)
    }

    Row(
        modifier = Modifier
            .clip(shape)
            .background(autoColors.mapOverlaySurface)
            .border(1.dp, autoColors.mapOverlayBorder, shape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.MyLocation,
            contentDescription = null,
            tint = if (locationSpeed.hasFix) autoColors.statusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFigures),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun GpsPermissionBanner(onEnableClick: () -> Unit) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .clip(shape)
            .background(autoColors.mapOverlaySurface)
            .border(1.dp, autoColors.statusWarning.copy(alpha = 0.45f), shape)
            .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.LocationOff,
            contentDescription = null,
            tint = autoColors.statusWarning,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.map_gps_permission_prompt),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        TextButton(
            onClick = onEnableClick,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.testTag("map_enable_gps_button"),
        ) {
            Text(
                text = stringResource(R.string.action_enable_gps),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun neshanTileErrorStrings(error: NeshanTileError): Pair<String, String> = when (error) {
    NeshanTileError.WRONG_KEY_TYPE -> stringResource(R.string.map_error_wrong_key_type_title) to
        stringResource(R.string.map_error_wrong_key_type_body, BuildConfig.APPLICATION_ID)
    NeshanTileError.INVALID_KEY -> stringResource(R.string.map_error_invalid_key_title) to
        stringResource(R.string.map_error_invalid_key_body)
    NeshanTileError.SCOPE_DENIED -> stringResource(R.string.map_error_scope_denied_title) to
        stringResource(R.string.map_error_scope_denied_body, BuildConfig.APPLICATION_ID)
    NeshanTileError.SERVICE_NOT_ENABLED -> stringResource(R.string.map_error_service_disabled_title) to
        stringResource(R.string.map_error_service_disabled_body)
    NeshanTileError.QUOTA_EXCEEDED -> stringResource(R.string.map_error_quota_exceeded_title) to
        stringResource(R.string.map_error_quota_exceeded_body)
    NeshanTileError.RATE_LIMITED -> stringResource(R.string.map_error_rate_limited_title) to
        stringResource(R.string.map_error_rate_limited_body)
}

@Composable
private fun MapNoticeBanner(
    title: String,
    body: String,
    isWarning: Boolean,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val borderColor = if (isWarning) {
        autoColors.statusWarning.copy(alpha = 0.45f)
    } else {
        autoColors.mapOverlayBorder
    }
    val iconTint = if (isWarning) autoColors.statusWarning else MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .clip(shape)
            .background(autoColors.mapOverlaySurface)
            .border(1.dp, borderColor, shape)
            .padding(
                start = 12.dp,
                end = if (onRetry != null) 6.dp else 12.dp,
                top = 10.dp,
                bottom = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Map,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .align(Alignment.Top)
                .padding(top = 1.dp)
                .size(18.dp),
        )
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onRetry != null) {
            TextButton(
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("map_retry_button"),
            ) {
                Text(
                    text = actionLabel ?: stringResource(R.string.action_retry),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                )
            }
        }
    }
}

private fun createNavigationPuckBitmap(
    sizePx: Int,
    puckBgArgb: Int,
    arrowArgb: Int,
): Bitmap {
    val safeSize = sizePx.coerceAtLeast(32)
    val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val cx = safeSize / 2f
    val cy = safeSize / 2f
    val radius = safeSize * 0.42f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(arrowArgb).copy(alpha = 0.22f).toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, safeSize * 0.49f, haloPaint)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = puckBgArgb
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radius, bgPaint)

    val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = arrowArgb
        style = Paint.Style.FILL
    }
    val arrowPath = AndroidPath().apply {
        moveTo(cx, cy - radius * 0.56f)
        lineTo(cx + radius * 0.44f, cy + radius * 0.42f)
        lineTo(cx, cy + radius * 0.18f)
        lineTo(cx - radius * 0.44f, cy + radius * 0.42f)
        close()
    }
    canvas.drawPath(arrowPath, arrowPaint)
    return bitmap
}
