package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSharpLeft
import androidx.compose.material.icons.rounded.TurnSharpRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import android.os.SystemClock
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DashboardTheme
import com.example.navigation.ActiveOsmRoute
import com.example.navigation.GeoPoint
import com.example.navigation.ManeuverType
import com.example.navigation.OsmCachedTile
import com.example.navigation.OsmMapMath
import com.example.navigation.OsmMapUiState
import com.example.navigation.OsmSearchResult
import com.example.navigation.RouteStep
import com.example.navigation.SavedPlace
import com.example.navigation.SavedPlacesState
import com.example.system.LocationSpeedState
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TabularFigures
import com.example.ui.theme.containsPersianOrArabic
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DRIVING_ZOOM = 17
private const val DRIVING_ANCHOR_Y_RATIO = 0.68f
private const val NAV_AUTO_RECENTER_DELAY_MS = 5_000L
private const val GPS_POSITION_GLIDE_DEFAULT_MS = 320
private const val GPS_POSITION_GLIDE_MIN_MS = 140
private const val GPS_POSITION_GLIDE_MAX_MS = 380
private const val GPS_SNAP_DISTANCE_M = 180.0
private const val HEADING_ANIM_MS = 220
private const val ROUTE_SIMPLIFY_PX = 2.0f

@Stable
class OsmMapSessionState {
    var lastEnteredRoute: ActiveOsmRoute? = null
    var hasStartedNavigation: Boolean = false
    var isDrivingMode: Boolean = false
    var isFollowingGps: Boolean = true
    var manualZoomOverride: Boolean = false
    var isHeadingUp: Boolean = true
    var savedCenter: GeoPoint? = null
    var savedZoom: Int? = null
}

private class MutableGeoRef(var point: GeoPoint)

@Composable
fun OsmMapCard(
    mapState: OsmMapUiState,
    tileVersion: Long,
    savedPlaces: SavedPlacesState,
    use24HourClock: Boolean,
    locationSpeed: LocationSpeedState,
    isOnline: Boolean,
    isMapStarted: Boolean,
    onStartMap: () -> Unit,
    onStopMap: () -> Unit,
    getCachedTile: (Int, Int, Int, Boolean) -> OsmCachedTile?,
    onRequestTile: (Int, Int, Int, Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onClearSearch: () -> Unit,
    onSelectSearchResult: (OsmSearchResult) -> Unit,
    onLongPressMap: (GeoPoint) -> Unit,
    onToggleSteps: () -> Unit,
    onClearRoute: () -> Unit,
    onSetHomePlace: (String, GeoPoint) -> Unit,
    onSetWorkPlace: (String, GeoPoint) -> Unit,
    onClearHomePlace: () -> Unit,
    onClearWorkPlace: () -> Unit,
    onClearRecentPlaces: () -> Unit,
    onOpenExternalNav: () -> Unit,
    openMapSearchNonce: Int = 0,
    onNavigatingChanged: (Boolean) -> Unit = {},
    sessionState: OsmMapSessionState = remember { OsmMapSessionState() },
    modifier: Modifier = Modifier,
) {
    val hasGpsReady = locationSpeed.hasFix || (locationSpeed.latitude != null && locationSpeed.longitude != null)

    // Keep the map completely unloaded until the user explicitly starts it to protect low-RAM CPUs.
    if (!isMapStarted) {
        OsmMapStartPrompt(
            isOnline = isOnline,
            hasGpsReady = hasGpsReady,
            hasActiveRoute = mapState.activeRoute != null,
            onStartMap = onStartMap,
            onOpenExternalNav = onOpenExternalNav,
            modifier = modifier.clipToBounds(),
        )
        return
    }

    val autoColors = DriveDeckTheme.colors
    val colorScheme = MaterialTheme.colorScheme
    val dashboardTheme = DriveDeckTheme.dashboardTheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current.density

    val coroutineScope = rememberCoroutineScope()
    val initialGps = remember {
        val lat = locationSpeed.latitude
        val lon = locationSpeed.longitude
        sessionState.savedCenter
            ?: if (lat != null && lon != null) GeoPoint(lat, lon) else OsmMapMath.DEFAULT_FALLBACK_CENTER
    }
    val initialZoom = remember {
        (sessionState.savedZoom ?: OsmMapMath.DEFAULT_ZOOM).coerceIn(OsmMapMath.MIN_ZOOM, OsmMapMath.MAX_ZOOM)
    }
    var center by remember { mutableStateOf(initialGps) }
    val drawCenterRef = remember { MutableGeoRef(initialGps) }
    var zoomTarget by remember { mutableIntStateOf(initialZoom) }
    val zoomAnim = remember { Animatable(initialZoom.toFloat()) }
    val displayZoom = zoomAnim.value.coerceIn(OsmMapMath.MIN_ZOOM.toFloat(), OsmMapMath.MAX_ZOOM.toFloat())
    val tileZoom = displayZoom.roundToInt().coerceIn(OsmMapMath.MIN_ZOOM, OsmMapMath.MAX_ZOOM)
    var isFollowingGps by remember { mutableStateOf(sessionState.isFollowingGps) }
    var isDrivingMode by remember { mutableStateOf(sessionState.isDrivingMode) }
    var manualZoomOverride by remember { mutableStateOf(sessionState.manualZoomOverride) }
    var isHeadingUp by remember { mutableStateOf(sessionState.isHeadingUp) }
    var hasStartedNavigation by remember { mutableStateOf(sessionState.hasStartedNavigation) }
    var lastEnteredRoute by remember { mutableStateOf(sessionState.lastEnteredRoute) }
    var mapSize by remember { mutableStateOf(IntSize.Zero) }
    var isSearchOverlayOpen by remember { mutableStateOf(false) }
    var isInitialMapLoading by remember { mutableStateOf(true) }
    var loadedVisibleTiles by remember { mutableIntStateOf(0) }
    var cameraAnimJob by remember { mutableStateOf<Job?>(null) }
    var isCameraAnimating by remember { mutableStateOf(false) }
    var zoomAnimJob by remember { mutableStateOf<Job?>(null) }
    var mapInteractionNonce by remember { mutableIntStateOf(0) }
    val recenterCountdownAnim = remember { Animatable(0f) }

    // Persist camera/navigation state across Player <-> Map pager disposals.
    LaunchedEffect(
        isFollowingGps,
        isDrivingMode,
        manualZoomOverride,
        isHeadingUp,
        hasStartedNavigation,
        lastEnteredRoute,
        center,
        zoomTarget,
    ) {
        sessionState.isFollowingGps = isFollowingGps
        sessionState.isDrivingMode = isDrivingMode
        sessionState.manualZoomOverride = manualZoomOverride
        sessionState.isHeadingUp = isHeadingUp
        sessionState.hasStartedNavigation = hasStartedNavigation
        sessionState.lastEnteredRoute = lastEnteredRoute
        sessionState.savedCenter = center
        sessionState.savedZoom = zoomTarget
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraAnimJob?.cancel()
            cameraAnimJob = null
            zoomAnimJob?.cancel()
            zoomAnimJob = null
        }
    }

    LaunchedEffect(openMapSearchNonce) {
        if (openMapSearchNonce > 0) {
            isSearchOverlayOpen = true
        }
    }

    // Scale 256px OSM tiles to device DPI (up to 2.75x) so Farsi and English street labels stay
    // at natural readable physical size on modern phones instead of shrinking to half-size specks.
    val tileScale = remember(density) { density.coerceIn(1.0f, 2.75f) }
    val zoomScaleFactor = 2.0.pow((displayZoom - tileZoom).toDouble()).toFloat()
    val effectiveTileScale = tileScale * zoomScaleFactor

    val activeRoute = mapState.activeRoute
    LaunchedEffect(activeRoute, hasStartedNavigation) {
        onNavigatingChanged(activeRoute != null && hasStartedNavigation)
    }
    val currentLat = locationSpeed.latitude
    val currentLon = locationSpeed.longitude
    val gpsPoint = remember(currentLat, currentLon) {
        if (currentLat != null && currentLon != null) GeoPoint(currentLat, currentLon) else null
    }
    // Pre-project route polyline once in normalized [0..1] Web Mercator world space so 60fps
    // navigation frames avoid calling tan/ln/cos thousands of times per frame inside Canvas draw.
    val routeUnitWorld = remember(activeRoute) {
        val poly = activeRoute?.polyline
        if (poly == null || poly.size < 2) {
            null
        } else {
            val xs = DoubleArray(poly.size)
            val ys = DoubleArray(poly.size)
            for (i in poly.indices) {
                xs[i] = OsmMapMath.lonToWorldX(poly[i].lon, 0) / OsmMapMath.TILE_SIZE_PX
                ys[i] = OsmMapMath.latToWorldY(poly[i].lat, 0) / OsmMapMath.TILE_SIZE_PX
            }
            xs to ys
        }
    }
    val routePath = remember { Path() }

    // Drive the 60fps GPS glide strictly inside Canvas draw scope with a crisp adaptive duration
    // tuned to the actual fix interval so the vehicle arrow never lags behind while driving.
    var glideStartPoint by remember { mutableStateOf(gpsPoint) }
    var glideEndPoint by remember { mutableStateOf(gpsPoint) }
    var lastFixElapsedMs by remember { mutableLongStateOf(0L) }
    val glideAnim = remember { Animatable(1f) }
    LaunchedEffect(gpsPoint, isPerfMode) {
        if (gpsPoint == null) {
            glideStartPoint = null
            glideEndPoint = null
            lastFixElapsedMs = 0L
            glideAnim.snapTo(1f)
            return@LaunchedEffect
        }
        val nowElapsed = SystemClock.elapsedRealtime()
        val gapMs = if (lastFixElapsedMs > 0L) nowElapsed - lastFixElapsedMs else 0L
        lastFixElapsedMs = nowElapsed

        val prevEnd = glideEndPoint
        val start = if (prevEnd != null) {
            OsmMapMath.interpolateGeoPoint(glideStartPoint ?: prevEnd, prevEnd, glideAnim.value)
        } else {
            null
        }
        val distM = if (start != null) OsmMapMath.haversineMeters(start, gpsPoint) else Double.MAX_VALUE
        if (start == null || isPerfMode || distM > GPS_SNAP_DISTANCE_M || distM < 0.5) {
            glideStartPoint = gpsPoint
            glideEndPoint = gpsPoint
            glideAnim.snapTo(1f)
            return@LaunchedEffect
        }
        val adaptiveDurationMs = if (gapMs in 150L..2_000L) {
            (gapMs * 0.72f).roundToInt().coerceIn(GPS_POSITION_GLIDE_MIN_MS, GPS_POSITION_GLIDE_MAX_MS)
        } else {
            GPS_POSITION_GLIDE_DEFAULT_MS
        }
        glideStartPoint = start
        glideEndPoint = gpsPoint
        glideAnim.snapTo(0f)
        glideAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = adaptiveDurationMs, easing = LinearEasing),
        )
    }
    val latestGpsPoint by rememberUpdatedState(gpsPoint)

    val cancelCameraAnimations: () -> Unit = {
        cameraAnimJob?.cancel()
        cameraAnimJob = null
        isCameraAnimating = false
    }

    val prefetchVisibleTilesAt: (GeoPoint, Int) -> Unit = { targetCenter, targetZ ->
        if (mapSize.width > 0 && mapSize.height > 0) {
            val centerWorldX = OsmMapMath.lonToWorldX(targetCenter.lon, targetZ)
            val centerWorldY = OsmMapMath.latToWorldY(targetCenter.lat, targetZ)
            val halfWorldW = (mapSize.width / 2f) / tileScale
            val halfWorldH = (mapSize.height / 2f) / tileScale
            val minTileX = OsmMapMath.computeTileIndex(centerWorldX - halfWorldW)
            val maxTileX = OsmMapMath.computeTileIndex(centerWorldX + halfWorldW)
            val minTileY = OsmMapMath.computeTileIndex(centerWorldY - halfWorldH)
            val maxTileY = OsmMapMath.computeTileIndex(centerWorldY + halfWorldH)
            for (ty in minTileY..maxTileY) {
                if (!OsmMapMath.isValidTileY(ty, targetZ)) continue
                for (tx in minTileX..maxTileX) {
                    val wrappedX = OsmMapMath.wrapTileX(tx, targetZ)
                    if (getCachedTile(targetZ, wrappedX, ty, autoColors.isDark) == null) {
                        onRequestTile(targetZ, wrappedX, ty, autoColors.isDark)
                    }
                }
            }
        }
    }

    val animateZoomTo: (Int) -> Unit = { target ->
        val clamped = target.coerceIn(OsmMapMath.MIN_ZOOM, OsmMapMath.MAX_ZOOM)
        zoomTarget = clamped
        zoomAnimJob?.cancel()
        zoomAnimJob = coroutineScope.launch {
            if (isPerfMode) {
                zoomAnim.snapTo(clamped.toFloat())
            } else {
                zoomAnim.animateTo(
                    targetValue = clamped.toFloat(),
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    val animateCameraTo: (GeoPoint, Int, Boolean, Int) -> Unit = { targetCenter, targetZ, trackLiveGps, durationMs ->
        val clampedZ = targetZ.coerceIn(OsmMapMath.MIN_ZOOM, OsmMapMath.MAX_ZOOM)
        zoomTarget = clampedZ
        cancelCameraAnimations()
        zoomAnimJob?.cancel()
        prefetchVisibleTilesAt(targetCenter, clampedZ)
        if (isPerfMode || durationMs <= 0) {
            center = if (trackLiveGps) latestGpsPoint ?: targetCenter else targetCenter
            zoomAnimJob = coroutineScope.launch { zoomAnim.snapTo(clampedZ.toFloat()) }
        } else {
            val startCenter = center
            val progress = Animatable(0f)
            isCameraAnimating = true
            zoomAnimJob = coroutineScope.launch {
                zoomAnim.animateTo(
                    targetValue = clampedZ.toFloat(),
                    animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                )
            }
            cameraAnimJob = coroutineScope.launch {
                try {
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                    ) {
                        val dest = if (trackLiveGps) latestGpsPoint ?: targetCenter else targetCenter
                        center = OsmMapMath.interpolateGeoPoint(startCenter, dest, value)
                    }
                    center = if (trackLiveGps) latestGpsPoint ?: targetCenter else targetCenter
                } finally {
                    isCameraAnimating = false
                }
            }
        }
    }

    val useDrivingAnchor = isDrivingMode && isFollowingGps && activeRoute != null
    val anchorRatio by animateFloatAsState(
        targetValue = if (useDrivingAnchor) DRIVING_ANCHOR_Y_RATIO else 0.5f,
        animationSpec = tween(durationMillis = if (isPerfMode) 0 else 420, easing = FastOutSlowInEasing),
        label = "osm_map_anchor_ratio",
    )

    // Determine vehicle heading from GPS bearing, falling back to the route's initial direction.
    val routeFallbackHeading = remember(activeRoute, gpsPoint) {
        if (activeRoute == null) {
            0f
        } else {
            val from = gpsPoint ?: activeRoute.polyline.firstOrNull()
            val target = activeRoute.polyline.firstOrNull { pt ->
                from != null && OsmMapMath.haversineMeters(from, pt) > 25.0
            } ?: activeRoute.destination
            if (from != null && OsmMapMath.haversineMeters(from, target) > 5.0) {
                OsmMapMath.bearingDegrees(from, target)
            } else {
                0f
            }
        }
    }
    val effectiveHeadingDeg = if (locationSpeed.hasBearing) locationSpeed.bearing else routeFallbackHeading
    var headingTargetDeg by remember { mutableFloatStateOf(effectiveHeadingDeg) }
    LaunchedEffect(effectiveHeadingDeg) {
        headingTargetDeg = OsmMapMath.shortestAngleTarget(headingTargetDeg, effectiveHeadingDeg)
    }
    val animatedHeadingDeg by animateFloatAsState(
        targetValue = headingTargetDeg,
        animationSpec = tween(durationMillis = if (isPerfMode) 0 else HEADING_ANIM_MS, easing = FastOutSlowInEasing),
        label = "osm_gps_heading_rotation",
    )
    val smoothedHeadingDeg = if (isPerfMode) headingTargetDeg else animatedHeadingDeg

    var coneBearingTargetDeg by remember { mutableFloatStateOf(locationSpeed.bearing) }
    LaunchedEffect(locationSpeed.bearing, locationSpeed.hasBearing) {
        if (locationSpeed.hasBearing) {
            coneBearingTargetDeg = OsmMapMath.shortestAngleTarget(coneBearingTargetDeg, locationSpeed.bearing)
        }
    }
    val animatedConeBearingDeg by animateFloatAsState(
        targetValue = coneBearingTargetDeg,
        animationSpec = tween(durationMillis = if (isPerfMode) 0 else HEADING_ANIM_MS, easing = FastOutSlowInEasing),
        label = "osm_gps_cone_bearing",
    )
    val smoothedConeBearingDeg = if (isPerfMode) coneBearingTargetDeg else animatedConeBearingDeg

    val desiredMapRotation = if (isDrivingMode && isHeadingUp && activeRoute != null) -effectiveHeadingDeg else 0f
    var rotationTargetDeg by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(desiredMapRotation) {
        rotationTargetDeg = OsmMapMath.shortestAngleTarget(rotationTargetDeg, desiredMapRotation)
    }
    val animatedRotationDeg by animateFloatAsState(
        targetValue = rotationTargetDeg,
        animationSpec = tween(durationMillis = if (isPerfMode) 0 else HEADING_ANIM_MS, easing = FastOutSlowInEasing),
        label = "osm_map_heading_rotation",
    )
    val mapRotationDeg = if (isPerfMode) rotationTargetDeg else animatedRotationDeg

    val latestCenter by rememberUpdatedState(center)
    val latestTileZoom by rememberUpdatedState(tileZoom)
    val latestMapSize by rememberUpdatedState(mapSize)
    val latestEffectiveTileScale by rememberUpdatedState(effectiveTileScale)
    val latestAnchorRatio by rememberUpdatedState(anchorRatio)
    val latestMapRotation by rememberUpdatedState(mapRotationDeg)
    val latestOnLongPress by rememberUpdatedState(onLongPressMap)

    // Update center once per GPS fix while following (smooth sub-second motion runs inside Canvas).
    LaunchedEffect(gpsPoint, isFollowingGps, isCameraAnimating) {
        val pt = gpsPoint
        if (isFollowingGps && pt != null && !isCameraAnimating) {
            center = pt
        }
    }

    // Show Route Brief preview & fit full route before starting Driving Mode.
    LaunchedEffect(activeRoute, mapSize) {
        if (activeRoute == null) {
            isDrivingMode = false
            hasStartedNavigation = false
            lastEnteredRoute = null
            return@LaunchedEffect
        }
        if (activeRoute !== lastEnteredRoute && mapSize.width > 0 && mapSize.height > 0) {
            lastEnteredRoute = activeRoute
            hasStartedNavigation = false
            isDrivingMode = false
            isFollowingGps = false
            isSearchOverlayOpen = false
            val fitPoints = buildList {
                addAll(activeRoute.polyline)
                if (gpsPoint != null) add(gpsPoint)
            }
            val fit = OsmMapMath.fitZoomForRoute(
                points = fitPoints,
                viewportWidthPx = mapSize.width / tileScale,
                viewportHeightPx = mapSize.height / tileScale,
                paddingPx = 72f,
            )
            if (fit != null) {
                animateCameraTo(fit.first, fit.second, false, 480)
            } else {
                animateCameraTo(activeRoute.polyline.firstOrNull() ?: activeRoute.destination, OsmMapMath.DEFAULT_ZOOM, false, 480)
            }
        }
    }

    val fitRouteOverview: () -> Unit = {
        val route = activeRoute
        if (route != null && mapSize.width > 0 && mapSize.height > 0) {
            val fitPoints = buildList {
                addAll(route.polyline)
                if (gpsPoint != null) add(gpsPoint)
            }
            val fit = OsmMapMath.fitZoomForRoute(
                points = fitPoints,
                viewportWidthPx = mapSize.width / tileScale,
                viewportHeightPx = mapSize.height / tileScale,
                paddingPx = 56f,
            )
            if (fit != null) {
                isDrivingMode = false
                isFollowingGps = false
                animateCameraTo(fit.first, fit.second, false, 480)
            }
        }
    }

    val enterDrivingMode: () -> Unit = {
        hasStartedNavigation = true
        isDrivingMode = true
        manualZoomOverride = false
        isHeadingUp = true
        isFollowingGps = true
        isSearchOverlayOpen = false
        val targetCenter = gpsPoint ?: activeRoute?.polyline?.firstOrNull() ?: OsmMapMath.DEFAULT_FALLBACK_CENTER
        val targetZ = OsmMapMath.recommendedDrivingZoom(locationSpeed.speedKmh, DRIVING_ZOOM)
        animateCameraTo(targetCenter, targetZ, gpsPoint != null, 520)
    }

    val recenterToCurrentLocation: () -> Unit = {
        if (activeRoute != null && hasStartedNavigation) {
            enterDrivingMode()
        } else if (activeRoute != null && isDrivingMode) {
            enterDrivingMode()
        } else {
            val target = gpsPoint ?: OsmMapMath.DEFAULT_FALLBACK_CENTER
            val targetZ = if (zoomTarget < OsmMapMath.DEFAULT_ZOOM) OsmMapMath.DEFAULT_ZOOM else zoomTarget
            isFollowingGps = gpsPoint != null
            animateCameraTo(target, targetZ, gpsPoint != null, 460)
        }
    }

    // While actively navigating, auto-recenter back to current location 5 seconds after panning away.
    val shouldAutoRecenter = hasStartedNavigation &&
        activeRoute != null &&
        isDrivingMode &&
        !isFollowingGps &&
        !isSearchOverlayOpen
    LaunchedEffect(shouldAutoRecenter, mapInteractionNonce, isPerfMode) {
        if (!shouldAutoRecenter) {
            recenterCountdownAnim.snapTo(0f)
            return@LaunchedEffect
        }
        if (isPerfMode) {
            recenterCountdownAnim.snapTo(0f)
            delay(NAV_AUTO_RECENTER_DELAY_MS)
        } else {
            recenterCountdownAnim.snapTo(1f)
            recenterCountdownAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = NAV_AUTO_RECENTER_DELAY_MS.toInt(), easing = LinearEasing),
            )
        }
        enterDrivingMode()
    }

    // Speed-based auto-zoom with hysteresis in Driving Mode (respects manual user overrides).
    LaunchedEffect(isDrivingMode, isFollowingGps, manualZoomOverride, locationSpeed.speedKmh) {
        if (isDrivingMode && isFollowingGps && !manualZoomOverride && !isCameraAnimating) {
            val recommended = OsmMapMath.recommendedDrivingZoom(locationSpeed.speedKmh, zoomTarget)
            if (recommended != zoomTarget) {
                animateZoomTo(recommended)
            }
        }
    }

    // Eagerly prefetch visible tiles only when crossing a tile boundary (avoids per-frame storms).
    val centerTileX = remember(center, zoomTarget) {
        OsmMapMath.computeTileIndex(OsmMapMath.lonToWorldX(center.lon, zoomTarget))
    }
    val centerTileY = remember(center, zoomTarget) {
        OsmMapMath.computeTileIndex(OsmMapMath.latToWorldY(center.lat, zoomTarget))
    }
    LaunchedEffect(zoomTarget, centerTileX, centerTileY, mapSize, tileScale, autoColors.isDark, isCameraAnimating) {
        if (isCameraAnimating || mapSize.width <= 0 || mapSize.height <= 0) return@LaunchedEffect
        prefetchVisibleTilesAt(center, zoomTarget)
    }

    // Count cached tiles in the visible viewport without mutating state during Canvas draw.
    LaunchedEffect(isInitialMapLoading, tileVersion, centerTileX, centerTileY, tileZoom, mapSize, tileScale, autoColors.isDark) {
        if (!isInitialMapLoading || mapSize.width <= 0 || mapSize.height <= 0) return@LaunchedEffect
        val centerWorldX = OsmMapMath.lonToWorldX(center.lon, tileZoom)
        val centerWorldY = OsmMapMath.latToWorldY(center.lat, tileZoom)
        val halfWorldW = (mapSize.width / 2f) / tileScale
        val halfWorldH = (mapSize.height / 2f) / tileScale
        val minTileX = OsmMapMath.computeTileIndex(centerWorldX - halfWorldW)
        val maxTileX = OsmMapMath.computeTileIndex(centerWorldX + halfWorldW)
        val minTileY = OsmMapMath.computeTileIndex(centerWorldY - halfWorldH)
        val maxTileY = OsmMapMath.computeTileIndex(centerWorldY + halfWorldH)
        var count = 0
        for (ty in minTileY..maxTileY) {
            if (!OsmMapMath.isValidTileY(ty, tileZoom)) continue
            for (tx in minTileX..maxTileX) {
                val wrappedX = OsmMapMath.wrapTileX(tx, tileZoom)
                if (getCachedTile(tileZoom, wrappedX, ty, autoColors.isDark) != null) {
                    count++
                }
            }
        }
        loadedVisibleTiles = count
    }

    val latestLoadedTiles by rememberUpdatedState(loadedVisibleTiles)
    val latestIsOnline by rememberUpdatedState(isOnline)

    // Keep the loading screen briefly while weak head units fetch & decode initial tiles.
    LaunchedEffect(Unit) {
        val startMs = System.currentTimeMillis()
        while (isInitialMapLoading) {
            val elapsed = System.currentTimeMillis() - startMs
            val tiles = latestLoadedTiles
            val timeoutMs = if (latestIsOnline) 3200L else 1200L
            val ready = (tiles >= 2 && elapsed >= 380L) ||
                (tiles >= 1 && elapsed >= 900L) ||
                elapsed >= timeoutMs
            if (ready) {
                isInitialMapLoading = false
                break
            }
            delay(150L)
        }
    }

    // Keyless native-style hook kept for future providers; OpenStreetMap tiles use osmFallbackTileFilter.
    val nativeTileFilter = remember(autoColors.isDark, dashboardTheme) {
        buildNativeMapTileFilter(autoColors.isDark, dashboardTheme)
    }
    // OpenStreetMap tiles in dark mode are already pixel-remapped at decode time (no RGB invert!).
    // In light mode, apply a crisp contrast lift so pale white minor roads stand out on #F2EFE9 land.
    val osmFallbackTileFilter = remember(autoColors.isDark, dashboardTheme) {
        buildOsmFallbackTileFilter(autoColors.isDark, dashboardTheme)
    }
    val mapBackgroundColor = remember(autoColors.isDark, colorScheme.surfaceContainerLowest) {
        if (autoColors.isDark) colorScheme.surfaceContainerLowest else Color(0xFFEEECE7)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(mapBackgroundColor)
            .testTag("osm_map_card"),
    ) {
        val compact = maxHeight < 290.dp
        val routeStrokeColor = colorScheme.primary
        val routeCasingColor = if (autoColors.isDark) {
            PureWhite.copy(alpha = 0.88f)
        } else {
            Color(0xFF1E293B).copy(alpha = 0.78f)
        }
        val destinationColor = colorScheme.error
        val gpsDotColor = colorScheme.primary
        val gpsRingColor = PureWhite
        val gpsOuterHaloColor = if (autoColors.isDark) Color.Transparent else Color(0xFF0F172A).copy(alpha = 0.35f)
        val tileGridColor = colorScheme.outlineVariant.copy(alpha = 0.25f)

        // Strictly clipped Canvas so raster tiles never draw outside the Map page bounds.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .onSizeChanged { mapSize = it }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = { offset ->
                            focusManager.clearFocus()
                            val sz = latestMapSize
                            if (sz.width <= 0 || sz.height <= 0) return@detectTapGestures
                            val anchorY = sz.height * latestAnchorRatio
                            val rad = Math.toRadians(latestMapRotation.toDouble())
                            val cosR = cos(rad)
                            val sinR = sin(rad)
                            val sx = (offset.x - sz.width / 2f).toDouble()
                            val sy = (offset.y - anchorY).toDouble()
                            val dxWorld = (sx * cosR + sy * sinR) / latestEffectiveTileScale
                            val dyWorld = (-sx * sinR + sy * cosR) / latestEffectiveTileScale
                            val target = OsmMapMath.offsetCenterByPixels(
                                center = latestCenter,
                                dxPx = dxWorld,
                                dyPx = dyWorld,
                                zoom = latestTileZoom,
                            )
                            isSearchOverlayOpen = false
                            latestOnLongPress(target)
                        },
                        onTap = { focusManager.clearFocus() },
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        if (pan != Offset.Zero) {
                            cancelCameraAnimations()
                            val startCenter = if (isFollowingGps) drawCenterRef.point else latestCenter
                            isFollowingGps = false
                            mapInteractionNonce++
                            val rad = Math.toRadians(latestMapRotation.toDouble())
                            val cosR = cos(rad)
                            val sinR = sin(rad)
                            val sx = (-pan.x).toDouble()
                            val sy = (-pan.y).toDouble()
                            val dxWorld = (sx * cosR + sy * sinR) / latestEffectiveTileScale
                            val dyWorld = (-sx * sinR + sy * cosR) / latestEffectiveTileScale
                            val updated = OsmMapMath.offsetCenterByPixels(
                                center = startCenter,
                                dxPx = dxWorld,
                                dyPx = dyWorld,
                                zoom = latestTileZoom,
                            )
                            drawCenterRef.point = updated
                            center = updated
                        }
                        if (gestureZoom != 1f && gestureZoom > 0f) {
                            cancelCameraAnimations()
                            manualZoomOverride = true
                            mapInteractionNonce++
                            val dz = (ln(gestureZoom.toDouble()) / ln(2.0)).toFloat()
                            val next = (zoomAnim.value + dz)
                                .coerceIn(OsmMapMath.MIN_ZOOM.toFloat(), OsmMapMath.MAX_ZOOM.toFloat())
                            zoomTarget = next.roundToInt().coerceIn(OsmMapMath.MIN_ZOOM, OsmMapMath.MAX_ZOOM)
                            coroutineScope.launch { zoomAnim.snapTo(next) }
                        }
                    }
                },
        ) {
            @Suppress("UNUSED_VARIABLE")
            val version = tileVersion
            val gStart = glideStartPoint
            val gEnd = glideEndPoint
            val glideFrac = glideAnim.value
            val smoothedGpsDrawPoint = when {
                gEnd == null -> null
                gStart == null || glideFrac >= 1f -> gEnd
                else -> OsmMapMath.interpolateGeoPoint(gStart, gEnd, glideFrac)
            }
            val drawCenter = if (isFollowingGps && !isCameraAnimating && smoothedGpsDrawPoint != null) {
                smoothedGpsDrawPoint
            } else {
                center
            }
            drawCenterRef.point = drawCenter
            val viewW = size.width
            val viewH = size.height
            val anchorX = viewW / 2f
            val anchorY = viewH * anchorRatio
            val centerWorldX = OsmMapMath.lonToWorldX(drawCenter.lon, tileZoom)
            val centerWorldY = OsmMapMath.latToWorldY(drawCenter.lat, tileZoom)

            // Use circular bounding radius when rotated so map corners never expose blank gaps.
            val maxRadiusPx = if (mapRotationDeg % 360f != 0f) {
                hypot(anchorX.toDouble(), max(anchorY, viewH - anchorY).toDouble()).toFloat()
            } else {
                0f
            }
            val halfWorldW = (if (maxRadiusPx > 0f) maxRadiusPx else viewW / 2f) / effectiveTileScale
            val topWorldH = (if (maxRadiusPx > 0f) maxRadiusPx else anchorY) / effectiveTileScale
            val bottomWorldH = (if (maxRadiusPx > 0f) maxRadiusPx else (viewH - anchorY)) / effectiveTileScale
            val minTileX = OsmMapMath.computeTileIndex(centerWorldX - halfWorldW)
            val maxTileX = OsmMapMath.computeTileIndex(centerWorldX + halfWorldW)
            val minTileY = OsmMapMath.computeTileIndex(centerWorldY - topWorldH)
            val maxTileY = OsmMapMath.computeTileIndex(centerWorldY + bottomWorldH)

            fun projectUnrotated(pt: GeoPoint): Offset {
                val wx = OsmMapMath.lonToWorldX(pt.lon, tileZoom)
                val wy = OsmMapMath.latToWorldY(pt.lat, tileZoom)
                return Offset(
                    x = ((wx - centerWorldX) * effectiveTileScale + anchorX).toFloat(),
                    y = ((wy - centerWorldY) * effectiveTileScale + anchorY).toFloat(),
                )
            }

            fun drawFallbackAncestor(
                slotX: Int,
                slotY: Int,
                dstW: Int,
                dstH: Int,
                wrappedX: Int,
                ty: Int,
                useDark: Boolean,
                alpha: Float,
                maxLevelsUp: Int,
            ): Boolean {
                for (levelsUp in 1..maxLevelsUp) {
                    val crop = OsmMapMath.computeAncestorTileCrop(tileZoom, wrappedX, ty, levelsUp) ?: continue
                    val ancestor = getCachedTile(crop.zoom, crop.x, crop.y, useDark) ?: continue
                    val bmpW = ancestor.bitmap.width
                    val bmpH = ancestor.bitmap.height
                    val srcX = (crop.srcLeftFraction * bmpW).roundToInt().coerceIn(0, bmpW - 1)
                    val srcY = (crop.srcTopFraction * bmpH).roundToInt().coerceIn(0, bmpH - 1)
                    val srcEndX = ((crop.srcLeftFraction + crop.srcSizeFraction) * bmpW)
                        .roundToInt()
                        .coerceIn(srcX + 1, bmpW)
                    val srcEndY = ((crop.srcTopFraction + crop.srcSizeFraction) * bmpH)
                        .roundToInt()
                        .coerceIn(srcY + 1, bmpH)
                    drawImage(
                        image = ancestor.bitmap,
                        srcOffset = IntOffset(srcX, srcY),
                        srcSize = IntSize(srcEndX - srcX, srcEndY - srcY),
                        dstOffset = IntOffset(slotX, slotY),
                        dstSize = IntSize(dstW, dstH),
                        alpha = alpha,
                        colorFilter = if (ancestor.isNativeStyle) nativeTileFilter else osmFallbackTileFilter,
                        filterQuality = FilterQuality.Low,
                    )
                    return true
                }
                return false
            }

            fun drawFallbackChildren(
                slotX: Int,
                slotY: Int,
                dstW: Int,
                dstH: Int,
                wrappedX: Int,
                ty: Int,
                useDark: Boolean,
            ): Boolean {
                var drewAny = false
                val children = OsmMapMath.computeChildTileCoords(tileZoom, wrappedX, ty, levelsDown = 1)
                for (child in children) {
                    val childTile = getCachedTile(child.zoom, child.x, child.y, useDark) ?: continue
                    val qLeft = slotX + (dstW * child.dx) / child.gridSpan
                    val qRight = slotX + (dstW * (child.dx + 1)) / child.gridSpan
                    val qTop = slotY + (dstH * child.dy) / child.gridSpan
                    val qBottom = slotY + (dstH * (child.dy + 1)) / child.gridSpan
                    drawImage(
                        image = childTile.bitmap,
                        dstOffset = IntOffset(qLeft, qTop),
                        dstSize = IntSize((qRight - qLeft).coerceAtLeast(1), (qBottom - qTop).coerceAtLeast(1)),
                        colorFilter = if (childTile.isNativeStyle) nativeTileFilter else osmFallbackTileFilter,
                        filterQuality = FilterQuality.Low,
                    )
                    drewAny = true
                }
                if (drewAny) return true
                val grandChildren = OsmMapMath.computeChildTileCoords(tileZoom, wrappedX, ty, levelsDown = 2)
                for (child in grandChildren) {
                    val childTile = getCachedTile(child.zoom, child.x, child.y, useDark) ?: continue
                    val qLeft = slotX + (dstW * child.dx) / child.gridSpan
                    val qRight = slotX + (dstW * (child.dx + 1)) / child.gridSpan
                    val qTop = slotY + (dstH * child.dy) / child.gridSpan
                    val qBottom = slotY + (dstH * (child.dy + 1)) / child.gridSpan
                    drawImage(
                        image = childTile.bitmap,
                        dstOffset = IntOffset(qLeft, qTop),
                        dstSize = IntSize((qRight - qLeft).coerceAtLeast(1), (qBottom - qTop).coerceAtLeast(1)),
                        colorFilter = if (childTile.isNativeStyle) nativeTileFilter else osmFallbackTileFilter,
                        filterQuality = FilterQuality.Low,
                    )
                    drewAny = true
                }
                return drewAny
            }

            withTransform({
                rotate(degrees = mapRotationDeg, pivot = Offset(anchorX, anchorY))
            }) {
                val tileFilterQuality = if (isPerfMode || zoomAnim.isRunning || isCameraAnimating) {
                    FilterQuality.Low
                } else {
                    FilterQuality.Medium
                }
                for (ty in minTileY..maxTileY) {
                    if (!OsmMapMath.isValidTileY(ty, tileZoom)) continue
                    val screenY = ((ty * OsmMapMath.TILE_SIZE_PX - centerWorldY) * effectiveTileScale + anchorY).roundToInt()
                    val nextScreenY = (((ty + 1) * OsmMapMath.TILE_SIZE_PX - centerWorldY) * effectiveTileScale + anchorY).roundToInt()
                    val dstH = (nextScreenY - screenY).coerceAtLeast(1)
                    for (tx in minTileX..maxTileX) {
                        val wrappedX = OsmMapMath.wrapTileX(tx, tileZoom)
                        val screenX = ((tx * OsmMapMath.TILE_SIZE_PX - centerWorldX) * effectiveTileScale + anchorX).roundToInt()
                        val nextScreenX = (((tx + 1) * OsmMapMath.TILE_SIZE_PX - centerWorldX) * effectiveTileScale + anchorX).roundToInt()
                        val dstW = (nextScreenX - screenX).coerceAtLeast(1)
                        val tile = getCachedTile(tileZoom, wrappedX, ty, autoColors.isDark)
                        if (tile != null) {
                            drawImage(
                                image = tile.bitmap,
                                dstOffset = IntOffset(screenX, screenY),
                                dstSize = IntSize(dstW, dstH),
                                colorFilter = if (tile.isNativeStyle) nativeTileFilter else osmFallbackTileFilter,
                                filterQuality = tileFilterQuality,
                            )
                        } else {
                            // Keep zooming seamless with cached ancestor (zoom-in), child (zoom-out),
                            // and cross-style tiles instead of flashing black while new tiles load.
                            val filled =
                                drawFallbackAncestor(screenX, screenY, dstW, dstH, wrappedX, ty, autoColors.isDark, 1f, 4) ||
                                    drawFallbackChildren(screenX, screenY, dstW, dstH, wrappedX, ty, autoColors.isDark) ||
                                    run {
                                        val oppositeTile = getCachedTile(tileZoom, wrappedX, ty, !autoColors.isDark)
                                        if (oppositeTile != null) {
                                            drawImage(
                                                image = oppositeTile.bitmap,
                                                dstOffset = IntOffset(screenX, screenY),
                                                dstSize = IntSize(dstW, dstH),
                                                alpha = 0.55f,
                                                colorFilter = if (oppositeTile.isNativeStyle) nativeTileFilter else osmFallbackTileFilter,
                                                filterQuality = FilterQuality.Low,
                                            )
                                            true
                                        } else {
                                            drawFallbackAncestor(screenX, screenY, dstW, dstH, wrappedX, ty, !autoColors.isDark, 0.55f, 2)
                                        }
                                    }
                            if (!filled && !isPerfMode) {
                                drawRect(
                                    color = tileGridColor,
                                    topLeft = Offset(screenX.toFloat(), screenY.toFloat()),
                                    size = Size(dstW.toFloat(), dstH.toFloat()),
                                    style = Stroke(width = 1f),
                                )
                            }
                            if (tileZoom == zoomTarget) {
                                onRequestTile(tileZoom, wrappedX, ty, autoColors.isDark)
                            }
                        }
                    }
                }

                val unitPoly = routeUnitWorld
                if (activeRoute != null && unitPoly != null) {
                    val xs = unitPoly.first
                    val ys = unitPoly.second
                    val worldPxSize = OsmMapMath.maxTileCount(tileZoom).toDouble() * OsmMapMath.TILE_SIZE_PX
                    val pad = 96f
                    val visLeft = (if (maxRadiusPx > 0f) anchorX - maxRadiusPx else 0f) - pad
                    val visRight = (if (maxRadiusPx > 0f) anchorX + maxRadiusPx else viewW) + pad
                    val visTop = (if (maxRadiusPx > 0f) anchorY - maxRadiusPx else 0f) - pad
                    val visBottom = (if (maxRadiusPx > 0f) anchorY + maxRadiusPx else viewH) + pad

                    routePath.reset()
                    var prevX = ((xs[0] * worldPxSize - centerWorldX) * effectiveTileScale + anchorX).toFloat()
                    var prevY = ((ys[0] * worldPxSize - centerWorldY) * effectiveTileScale + anchorY).toFloat()
                    var lastEmittedX = prevX
                    var lastEmittedY = prevY
                    var penDown = false
                    var hasPathSegment = false
                    for (i in 1 until xs.size) {
                        val curX = ((xs[i] * worldPxSize - centerWorldX) * effectiveTileScale + anchorX).toFloat()
                        val curY = ((ys[i] * worldPxSize - centerWorldY) * effectiveTileScale + anchorY).toFloat()
                        val outside = (prevX < visLeft && curX < visLeft) ||
                            (prevX > visRight && curX > visRight) ||
                            (prevY < visTop && curY < visTop) ||
                            (prevY > visBottom && curY > visBottom)
                        if (outside) {
                            penDown = false
                        } else {
                            if (!penDown) {
                                routePath.moveTo(prevX, prevY)
                                lastEmittedX = prevX
                                lastEmittedY = prevY
                                penDown = true
                            }
                            val dx = kotlin.math.abs(curX - lastEmittedX)
                            val dy = kotlin.math.abs(curY - lastEmittedY)
                            if (i == xs.lastIndex || dx + dy >= ROUTE_SIMPLIFY_PX) {
                                routePath.lineTo(curX, curY)
                                lastEmittedX = curX
                                lastEmittedY = curY
                                hasPathSegment = true
                            }
                        }
                        prevX = curX
                        prevY = curY
                    }
                    if (hasPathSegment) {
                        val baseWidth = if (isDrivingMode) 8.5f else 6f
                        drawPath(
                            path = routePath,
                            color = routeCasingColor,
                            style = Stroke(width = (baseWidth + 4f) * density.coerceIn(1f, 1.45f), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                        drawPath(
                            path = routePath,
                            color = routeStrokeColor,
                            style = Stroke(width = baseWidth * density.coerceIn(1f, 1.45f), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }

                    val destPt = projectUnrotated(activeRoute.destination)
                    drawCircle(color = gpsRingColor, radius = 11f * density, center = destPt)
                    drawCircle(color = destinationColor, radius = 7.5f * density, center = destPt)
                    drawCircle(color = gpsRingColor, radius = 2.6f * density, center = destPt)
                }
            }

            // Draw the vehicle puck in screen space so the arrowhead always matches the rotated map.
            val puckWorldPoint = smoothedGpsDrawPoint ?: if (isDrivingMode && activeRoute != null) {
                activeRoute.polyline.firstOrNull()
            } else {
                null
            }
            if (puckWorldPoint != null) {
                val raw = projectUnrotated(puckWorldPoint)
                val rad = Math.toRadians(mapRotationDeg.toDouble())
                val dx = raw.x - anchorX
                val dy = raw.y - anchorY
                val screenPuck = Offset(
                    x = (anchorX + dx * cos(rad) - dy * sin(rad)).toFloat(),
                    y = (anchorY + dx * sin(rad) + dy * cos(rad)).toFloat(),
                )
                if (isDrivingMode && activeRoute != null) {
                    val arrowHeading = smoothedHeadingDeg + mapRotationDeg
                    drawNavigationArrowhead(
                        center = screenPuck,
                        angleDeg = arrowHeading,
                        density = density,
                        fillColor = gpsDotColor,
                        outlineColor = gpsRingColor,
                    )
                } else {
                    if (locationSpeed.hasBearing) {
                        val coneAngle = Math.toRadians((smoothedConeBearingDeg + mapRotationDeg - 90f).toDouble())
                        val tipLen = 22f * density
                        val spread = 0.45
                        val cone = Path().apply {
                            moveTo(screenPuck.x, screenPuck.y)
                            lineTo(
                                screenPuck.x + (cos(coneAngle - spread) * tipLen).toFloat(),
                                screenPuck.y + (sin(coneAngle - spread) * tipLen).toFloat(),
                            )
                            lineTo(
                                screenPuck.x + (cos(coneAngle + spread) * tipLen).toFloat(),
                                screenPuck.y + (sin(coneAngle + spread) * tipLen).toFloat(),
                            )
                            close()
                        }
                        drawPath(path = cone, color = gpsDotColor.copy(alpha = 0.30f))
                    }
                    drawCircle(color = gpsDotColor.copy(alpha = 0.22f), radius = 15f * density, center = screenPuck)
                    if (gpsOuterHaloColor.alpha > 0f) {
                        drawCircle(color = gpsOuterHaloColor, radius = 10.2f * density, center = screenPuck)
                    }
                    drawCircle(color = gpsRingColor, radius = 9f * density, center = screenPuck)
                    drawCircle(color = gpsDotColor, radius = 6.2f * density, center = screenPuck)
                }
            }
        }

        val showRouteBrief = activeRoute != null && !hasStartedNavigation && !isSearchOverlayOpen

        // Top HUD: Search bar (idle / route brief) or Maneuver Banner (active driving).
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(start = 10.dp, top = 8.dp, end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (activeRoute == null || !hasStartedNavigation || isSearchOverlayOpen) {
                OsmSearchBar(
                    query = mapState.query,
                    isSearching = mapState.isSearching,
                    isRouting = mapState.isRouting,
                    showCloseOverlay = activeRoute != null && isSearchOverlayOpen,
                    onQueryChange = onQueryChange,
                    onSubmit = {
                        focusManager.clearFocus()
                        onSearchSubmit()
                    },
                    onClear = onClearSearch,
                    onCloseOverlay = {
                        focusManager.clearFocus()
                        isSearchOverlayOpen = false
                    },
                )

                if (mapState.query.isBlank() && mapState.searchResults.isEmpty() &&
                    (savedPlaces.home != null || savedPlaces.work != null || savedPlaces.recents.isNotEmpty())
                ) {
                    OsmSavedPlacesRow(
                        savedPlaces = savedPlaces,
                        onRouteToPlace = { place ->
                            focusManager.clearFocus()
                            isSearchOverlayOpen = false
                            onSelectSearchResult(
                                OsmSearchResult(
                                    displayName = place.label,
                                    subtitle = "",
                                    point = place.point,
                                ),
                            )
                        },
                        onClearRecents = onClearRecentPlaces,
                    )
                }

                if (mapState.searchResults.isNotEmpty()) {
                    OsmSearchResultsList(
                        results = mapState.searchResults,
                        maxHeightDp = if (compact) 126 else 180,
                        onSelect = { result ->
                            focusManager.clearFocus()
                            isSearchOverlayOpen = false
                            onSelectSearchResult(result)
                        },
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = mapState.isStepsExpanded && activeRoute.steps.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    OsmStepsList(
                        steps = activeRoute.steps,
                        currentStepIndex = mapState.nextStepIndex,
                        maxHeightDp = if (compact) 128 else 190,
                    )
                }
            }

            val errorText = mapState.routeError.ifBlank { mapState.searchError }
            if (errorText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.errorContainer.copy(alpha = 0.94f),
                    tonalElevation = 2.dp,
                ) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onErrorContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            } else if (mapState.isRouting || mapState.isRerouting) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.surface.copy(alpha = 0.94f),
                    tonalElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary,
                        )
                        Text(
                            text = stringResource(
                                if (mapState.isRerouting) R.string.osm_map_rerouting
                                else R.string.osm_map_calculating_route,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // On short landscape screens (< 275dp), place zoom/recenter in a horizontal row cleanly above
        // the bottom-right action pills so they never overlap the Stop button or top search bar.
        if (maxHeight < 275.dp) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = if (showRouteBrief && activeRoute != null) 116.dp else 56.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MapControlPill(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_osm_zoom_in),
                    enabled = zoomTarget < OsmMapMath.MAX_ZOOM,
                    testTag = "osm_zoom_in_button",
                    onClick = {
                        cancelCameraAnimations()
                        manualZoomOverride = true
                        mapInteractionNonce++
                        animateZoomTo(zoomTarget + 1)
                    },
                )
                MapControlPill(
                    icon = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.cd_osm_zoom_out),
                    enabled = zoomTarget > OsmMapMath.MIN_ZOOM,
                    testTag = "osm_zoom_out_button",
                    onClick = {
                        cancelCameraAnimations()
                        manualZoomOverride = true
                        mapInteractionNonce++
                        animateZoomTo(zoomTarget - 1)
                    },
                )
                MapControlPill(
                    icon = Icons.Rounded.MyLocation,
                    contentDescription = stringResource(R.string.cd_osm_recenter),
                    highlighted = isFollowingGps && gpsPoint != null,
                    progressRing = if (shouldAutoRecenter) recenterCountdownAnim.value else 0f,
                    testTag = "osm_recenter_button",
                    onClick = recenterToCurrentLocation,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(
                        end = 8.dp,
                        top = if (hasStartedNavigation && !isSearchOverlayOpen && !mapState.isStepsExpanded) 12.dp else 54.dp,
                        bottom = 58.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MapControlPill(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_osm_zoom_in),
                    enabled = zoomTarget < OsmMapMath.MAX_ZOOM,
                    testTag = "osm_zoom_in_button",
                    onClick = {
                        cancelCameraAnimations()
                        manualZoomOverride = true
                        mapInteractionNonce++
                        animateZoomTo(zoomTarget + 1)
                    },
                )
                MapControlPill(
                    icon = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.cd_osm_zoom_out),
                    enabled = zoomTarget > OsmMapMath.MIN_ZOOM,
                    testTag = "osm_zoom_out_button",
                    onClick = {
                        cancelCameraAnimations()
                        manualZoomOverride = true
                        mapInteractionNonce++
                        animateZoomTo(zoomTarget - 1)
                    },
                )
                MapControlPill(
                    icon = Icons.Rounded.MyLocation,
                    contentDescription = stringResource(R.string.cd_osm_recenter),
                    highlighted = isFollowingGps && gpsPoint != null,
                    progressRing = if (shouldAutoRecenter) recenterCountdownAnim.value else 0f,
                    testTag = "osm_recenter_button",
                    onClick = recenterToCurrentLocation,
                )
            }
        }

        // Bottom HUD: Route Brief preview card before Start, otherwise compact attribution + controls.
        if (showRouteBrief && activeRoute != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AnimatedVisibility(
                    visible = mapState.isStepsExpanded && activeRoute.steps.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    OsmStepsList(
                        steps = activeRoute.steps,
                        currentStepIndex = 0,
                        maxHeightDp = if (compact) 110 else 156,
                    )
                }
                val isPinnedHome = savedPlaces.home?.let {
                    OsmMapMath.haversineMeters(it.point, activeRoute.destination) < 100.0
                } == true
                val isPinnedWork = savedPlaces.work?.let {
                    OsmMapMath.haversineMeters(it.point, activeRoute.destination) < 100.0
                } == true
                OsmRouteBriefCard(
                    route = activeRoute,
                    use24HourClock = use24HourClock,
                    isStepsExpanded = mapState.isStepsExpanded,
                    isPinnedHome = isPinnedHome,
                    isPinnedWork = isPinnedWork,
                    onTogglePinHome = {
                        if (isPinnedHome) onClearHomePlace()
                        else onSetHomePlace(activeRoute.destinationName, activeRoute.destination)
                    },
                    onTogglePinWork = {
                        if (isPinnedWork) onClearWorkPlace()
                        else onSetWorkPlace(activeRoute.destinationName, activeRoute.destination)
                    },
                    onStartNavigation = enterDrivingMode,
                    onToggleSteps = onToggleSteps,
                    onCancelRoute = onClearRoute,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    val isRotated = kotlin.math.abs(mapRotationDeg % 360f) > 1.5f
                    OsmCompassButton(
                        mapRotationDeg = mapRotationDeg,
                        isNorthLocked = isDrivingMode && !isHeadingUp,
                        isHighlighted = isRotated || (isDrivingMode && !isHeadingUp),
                        onClick = {
                            if (isDrivingMode && activeRoute != null) {
                                isHeadingUp = !isHeadingUp
                            } else {
                                isHeadingUp = false
                                rotationTargetDeg = OsmMapMath.shortestAngleTarget(rotationTargetDeg, 0f)
                            }
                        },
                    )
                    if (activeRoute == null && mapState.query.isBlank() && mapState.searchResults.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colorScheme.surface.copy(alpha = 0.80f),
                            modifier = Modifier.weight(1f, fill = false),
                        ) {
                            Text(
                                text = stringResource(R.string.osm_map_long_press_hint),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (activeRoute != null) {
                        val toggleLabel = if (isDrivingMode) {
                            stringResource(R.string.osm_map_overview_action)
                        } else {
                            stringResource(R.string.osm_map_drive_action)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDrivingMode) colorScheme.surface.copy(alpha = 0.94f) else colorScheme.primary,
                            shadowElevation = if (isPerfMode) 0.dp else 2.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(
                                    onClick = {
                                        if (isDrivingMode) fitRouteOverview() else enterDrivingMode()
                                    },
                                )
                                .semantics {
                                    contentDescription = toggleLabel
                                }
                                .testTag("osm_driving_mode_toggle"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isDrivingMode) Icons.Rounded.Map else Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        tint = if (isDrivingMode) colorScheme.primary else colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = toggleLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isDrivingMode) colorScheme.onSurface else colorScheme.onPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    } else {
                        MapControlPill(
                            icon = Icons.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.cd_osm_open_external_nav),
                            testTag = "osm_external_nav_button",
                            onClick = onOpenExternalNav,
                        )
                    }

                    MapControlPill(
                        icon = Icons.Rounded.PowerSettingsNew,
                        contentDescription = stringResource(R.string.cd_osm_stop_map),
                        testTag = "osm_stop_map_button",
                        onClick = onStopMap,
                    )
                }
            }
        }

        // Smooth loading overlay shown while weaker devices decode initial map tiles.
        AnimatedVisibility(
            visible = isInitialMapLoading,
            enter = fadeIn(animationSpec = tween(durationMillis = if (isPerfMode) 0 else 150)),
            exit = fadeOut(animationSpec = tween(durationMillis = if (isPerfMode) 60 else 320)),
            modifier = Modifier.fillMaxSize(),
        ) {
            OsmMapLoadingOverlay(
                isOnline = isOnline,
                onCancel = onStopMap,
            )
        }
    }
}

@Composable
private fun OsmMapStartPrompt(
    isOnline: Boolean,
    hasGpsReady: Boolean,
    hasActiveRoute: Boolean,
    onStartMap: () -> Unit,
    onOpenExternalNav: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surfaceContainerLowest.copy(alpha = 0.45f))
            .testTag("osm_map_start_prompt"),
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxHeight < 290.dp
        val ultraCompact = maxHeight < 245.dp
        val hideIcon = maxHeight < 210.dp
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (ultraCompact) 14.dp else 20.dp,
                    vertical = if (ultraCompact) 6.dp else if (compact) 8.dp else 16.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (ultraCompact) 5.dp else if (compact) 7.dp else 11.dp),
        ) {
            if (!hideIcon) {
                Box(
                    modifier = Modifier
                        .size(if (ultraCompact) 34.dp else if (compact) 40.dp else 48.dp)
                        .clip(RoundedCornerShape(if (ultraCompact) 11.dp else 14.dp))
                        .background(colorScheme.primaryContainer.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        tint = colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(if (ultraCompact) 18.dp else if (compact) 22.dp else 26.dp),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.osm_map_start_title),
                    style = when {
                        ultraCompact -> MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp)
                        compact -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleLarge
                    },
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.osm_map_start_note),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (ultraCompact) 11.sp else 12.sp,
                        lineHeight = if (ultraCompact) 14.sp else 16.sp,
                    ),
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = if (ultraCompact) 2 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReadinessStatusChip(
                    icon = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    label = stringResource(
                        if (isOnline) R.string.osm_map_status_internet_on else R.string.osm_map_status_internet_off,
                    ),
                    isReady = isOnline,
                    readyColor = autoColors.statusSuccess,
                )
                ReadinessStatusChip(
                    icon = if (hasGpsReady) Icons.Rounded.GpsFixed else Icons.Rounded.GpsOff,
                    label = stringResource(
                        if (hasGpsReady) R.string.osm_map_status_gps_ready else R.string.osm_map_status_gps_waiting,
                    ),
                    isReady = hasGpsReady,
                    readyColor = autoColors.statusSuccess,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onStartMap,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = if (ultraCompact) 16.dp else 20.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("osm_start_map_button"),
                ) {
                    Icon(
                        imageVector = if (hasActiveRoute) Icons.Rounded.DirectionsCar else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasActiveRoute) {
                            stringResource(R.string.osm_map_drive_action)
                        } else {
                            stringResource(R.string.osm_map_start_button)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onOpenExternalNav,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.onSurface),
                    contentPadding = PaddingValues(horizontal = if (ultraCompact) 12.dp else 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("osm_prompt_external_nav_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.osm_map_open_nav_button),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadinessStatusChip(
    icon: ImageVector,
    label: String,
    isReady: Boolean,
    readyColor: Color,
) {
    val colorScheme = MaterialTheme.colorScheme
    val tint = if (isReady) readyColor else colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isReady) readyColor.copy(alpha = 0.14f) else colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.border(
            width = 1.dp,
            color = if (isReady) readyColor.copy(alpha = 0.4f) else colorScheme.outlineVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(10.dp),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun OsmSearchBar(
    query: String,
    isSearching: Boolean,
    isRouting: Boolean,
    showCloseOverlay: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onCloseOverlay: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val isRtlQuery = remember(query) { containsPersianOrArabic(query) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surface.copy(alpha = 0.95f),
        shadowElevation = if (isPerfMode) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.72f), RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.osm_map_search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isRtlQuery) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = colorScheme.onSurface,
                            fontFamily = if (isRtlQuery) PersianFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                        ),
                        cursorBrush = SolidColor(colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("osm_search_input"),
                    )
                }
            }
            when {
                isSearching || isRouting -> {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary,
                        )
                    }
                }
                query.isNotEmpty() -> {
                    IconButton(onClick = onClear, modifier = Modifier.testTag("osm_search_clear_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_osm_clear_search),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onSubmit, modifier = Modifier.testTag("osm_search_submit_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.cd_osm_search_submit),
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                showCloseOverlay -> {
                    IconButton(onClick = onCloseOverlay, modifier = Modifier.testTag("osm_close_search_overlay_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_osm_close_search),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OsmSearchResultsList(
    results: List<OsmSearchResult>,
    maxHeightDp: Int,
    onSelect: (OsmSearchResult) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = if (isPerfMode) 0.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maxHeightDp.dp)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
    ) {
        LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
            itemsIndexed(
                items = results,
                key = { idx, r -> "${idx}_${r.point.lat}_${r.point.lon}" },
            ) { index, result ->
                val isPersianTitle = remember(result.displayName) { containsPersianOrArabic(result.displayName) }
                val isPersianSub = remember(result.subtitle) { containsPersianOrArabic(result.subtitle) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClick = { onSelect(result) })
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("osm_search_result_$index"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        CompositionLocalProvider(
                            LocalLayoutDirection provides if (isPersianTitle) LayoutDirection.Rtl else LayoutDirection.Ltr,
                        ) {
                            Text(
                                text = result.displayName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (isPersianTitle) PersianFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                ),
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (result.subtitle.isNotBlank()) {
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (isPersianSub) LayoutDirection.Rtl else LayoutDirection.Ltr,
                            ) {
                                Text(
                                    text = result.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = if (isPersianSub) PersianFontFamily else MaterialTheme.typography.labelSmall.fontFamily,
                                    ),
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    result.distanceMeters?.let { distMeters ->
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = OsmMapMath.formatDistance(distMeters),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = TabularFigures,
                                ),
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = stringResource(R.string.cd_osm_route_to_result),
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (index < results.lastIndex) {
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@Composable
private fun OsmSavedPlacesRow(
    savedPlaces: SavedPlacesState,
    onRouteToPlace: (SavedPlace) -> Unit,
    onClearRecents: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("osm_saved_places_row"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        savedPlaces.home?.let { home ->
            SavedPlaceChip(
                icon = Icons.Rounded.Home,
                label = stringResource(R.string.osm_saved_home),
                highlighted = true,
                testTag = "osm_saved_home_chip",
                onClick = { onRouteToPlace(home) },
            )
        }
        savedPlaces.work?.let { work ->
            SavedPlaceChip(
                icon = Icons.Rounded.Work,
                label = stringResource(R.string.osm_saved_work),
                highlighted = true,
                testTag = "osm_saved_work_chip",
                onClick = { onRouteToPlace(work) },
            )
        }
        savedPlaces.recents.forEachIndexed { idx, recent ->
            SavedPlaceChip(
                icon = Icons.Rounded.History,
                label = recent.label,
                highlighted = false,
                testTag = "osm_recent_place_chip_$idx",
                onClick = { onRouteToPlace(recent) },
            )
        }
        if (savedPlaces.recents.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colorScheme.surface.copy(alpha = 0.90f),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onClearRecents)
                    .testTag("osm_clear_recents_chip"),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                    Text(
                        text = stringResource(R.string.osm_clear_recents),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedPlaceChip(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) colorScheme.primaryContainer.copy(alpha = 0.94f) else colorScheme.surface.copy(alpha = 0.94f),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(max = 180.dp)
            .border(
                width = 1.dp,
                color = if (highlighted) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (highlighted) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OsmStepsList(
    steps: List<RouteStep>,
    currentStepIndex: Int,
    maxHeightDp: Int,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = if (isPerfMode) 0.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maxHeightDp.dp)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .testTag("osm_steps_list"),
    ) {
        LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
            itemsIndexed(items = steps, key = { idx, s -> "${idx}_${s.location.lat}_${s.location.lon}" }) { idx, step ->
                val isCurrent = idx == currentStepIndex
                val isPast = idx < currentStepIndex
                val isPersian = remember(step.instruction) { containsPersianOrArabic(step.instruction) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isCurrent) colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else Color.Transparent,
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = maneuverIcon(step.maneuver),
                        contentDescription = null,
                        tint = when {
                            isCurrent -> colorScheme.primary
                            isPast -> colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            else -> colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    ) {
                        Text(
                            text = step.instruction,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                fontFamily = if (isPersian) PersianFontFamily else MaterialTheme.typography.labelMedium.fontFamily,
                            ),
                            color = if (isPast) colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = OsmMapMath.formatDistance(step.distanceMeters),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TabularFigures),
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MapControlPill(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    progressRing: Float = 0f,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val interaction = remember { MutableInteractionSource() }
    val bgColor = if (highlighted) colorScheme.primary else colorScheme.surface.copy(alpha = 0.94f)
    val ringColor = colorScheme.primary
    val iconTint = when {
        highlighted -> colorScheme.onPrimary
        !enabled -> colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        else -> colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = 24.dp),
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = bgColor,
            shadowElevation = if (isPerfMode) 0.dp else 2.dp,
            modifier = Modifier
                .size(38.dp)
                .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f), CircleShape),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (progressRing > 0f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 2.5.dp.toPx()
                        val inset = strokePx / 2f
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progressRing.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    }
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun OsmCompassButton(
    mapRotationDeg: Float,
    isNorthLocked: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val interaction = remember { MutableInteractionSource() }
    val northCd = stringResource(
        if (isNorthLocked) R.string.cd_osm_heading_up else R.string.cd_osm_north_up,
    )
    val northNeedleColor = colorScheme.error
    val southNeedleColor = colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val ringColor = if (isHighlighted) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.65f)
    val bgColor = if (isNorthLocked) colorScheme.primaryContainer.copy(alpha = 0.94f) else colorScheme.surface.copy(alpha = 0.94f)

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = 24.dp),
                onClick = onClick,
            )
            .semantics { contentDescription = northCd }
            .testTag("osm_north_button"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = bgColor,
            shadowElevation = if (isPerfMode) 0.dp else 2.dp,
            modifier = Modifier
                .size(38.dp)
                .border(if (isHighlighted) 1.5.dp else 1.dp, ringColor, CircleShape),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.osm_north_label),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        lineHeight = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = colorScheme.onSurface,
                )
                Canvas(modifier = Modifier.size(16.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val tip = size.height * 0.48f
                    val halfW = size.width * 0.24f
                    rotate(degrees = mapRotationDeg, pivot = Offset(cx, cy)) {
                        val northPath = Path().apply {
                            moveTo(cx, cy - tip)
                            lineTo(cx + halfW, cy)
                            lineTo(cx - halfW, cy)
                            close()
                        }
                        val southPath = Path().apply {
                            moveTo(cx, cy + tip)
                            lineTo(cx + halfW, cy)
                            lineTo(cx - halfW, cy)
                            close()
                        }
                        drawPath(northPath, color = northNeedleColor)
                        drawPath(southPath, color = southNeedleColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun OsmMapLoadingOverlay(
    isOnline: Boolean,
    onCancel: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.surfaceContainerLowest.copy(alpha = 0.96f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .testTag("osm_map_loading_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp)) {
                CircularProgressIndicator(
                    strokeWidth = 3.dp,
                    color = colorScheme.primary,
                    trackColor = colorScheme.primary.copy(alpha = 0.16f),
                    modifier = Modifier.size(56.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.Map,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = stringResource(R.string.osm_map_loading_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        if (isOnline) R.string.osm_map_loading_tiles else R.string.osm_map_loading_offline,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("osm_loading_cancel_button"),
            ) {
                Text(
                    text = stringResource(R.string.osm_map_loading_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal fun maneuverIcon(type: ManeuverType): ImageVector = when (type) {
    ManeuverType.DEPART -> Icons.Rounded.Navigation
    ManeuverType.ARRIVE -> Icons.Rounded.Flag
    ManeuverType.TURN_LEFT -> Icons.Rounded.TurnLeft
    ManeuverType.TURN_RIGHT -> Icons.Rounded.TurnRight
    ManeuverType.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
    ManeuverType.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
    ManeuverType.SHARP_LEFT -> Icons.Rounded.TurnSharpLeft
    ManeuverType.SHARP_RIGHT -> Icons.Rounded.TurnSharpRight
    ManeuverType.UTURN -> Icons.Rounded.UTurnLeft
    ManeuverType.ROUNDABOUT -> Icons.Rounded.RoundaboutRight
    ManeuverType.STRAIGHT -> Icons.Rounded.Straight
}

@Composable
private fun OsmRouteBriefCard(
    route: ActiveOsmRoute,
    use24HourClock: Boolean,
    isStepsExpanded: Boolean,
    isPinnedHome: Boolean,
    isPinnedWork: Boolean,
    onTogglePinHome: () -> Unit,
    onTogglePinWork: () -> Unit,
    onStartNavigation: () -> Unit,
    onToggleSteps: () -> Unit,
    onCancelRoute: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val isPersianDest = remember(route.destinationName) { containsPersianOrArabic(route.destinationName) }
    val distText = remember(route.totalDistanceMeters) { OsmMapMath.formatDistance(route.totalDistanceMeters) }
    val etaText = remember(route.totalDurationSeconds) { OsmMapMath.formatDuration(route.totalDurationSeconds) }
    val arrivalClock = remember(route.totalDurationSeconds, use24HourClock) {
        OsmMapMath.formatArrivalClock(route.totalDurationSeconds, use24HourClock = use24HourClock)
    }
    val startNavCd = stringResource(R.string.cd_osm_start_navigation)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = if (isPerfMode) 0.dp else 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .testTag("osm_route_brief_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.osm_route_brief_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                    Text(
                        text = "${stringResource(R.string.osm_arrival_eta, arrivalClock)} · ${stringResource(R.string.osm_route_brief_meta, etaText, distText, route.steps.size)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TabularFigures),
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isPersianDest) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    Text(
                        text = route.destinationName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = if (isPersianDest) PersianFontFamily else MaterialTheme.typography.titleSmall.fontFamily,
                        ),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onTogglePinHome,
                modifier = Modifier.testTag("osm_brief_pin_home_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.osm_pin_as_home),
                    tint = if (isPinnedHome) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }

            IconButton(
                onClick = onTogglePinWork,
                modifier = Modifier.testTag("osm_brief_pin_work_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Work,
                    contentDescription = stringResource(R.string.osm_pin_as_work),
                    tint = if (isPinnedWork) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }

            if (route.steps.isNotEmpty()) {
                IconButton(
                    onClick = onToggleSteps,
                    modifier = Modifier.testTag("osm_brief_toggle_steps_button"),
                ) {
                    Icon(
                        imageVector = if (isStepsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.FormatListBulleted,
                        contentDescription = stringResource(R.string.cd_osm_toggle_steps),
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            IconButton(
                onClick = onCancelRoute,
                modifier = Modifier.testTag("osm_brief_cancel_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_osm_clear_route),
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            Button(
                onClick = onStartNavigation,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = startNavCd }
                    .testTag("osm_start_navigation_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.osm_route_brief_start),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
    }
}

private fun DrawScope.drawNavigationArrowhead(
    center: Offset,
    angleDeg: Float,
    density: Float,
    fillColor: Color,
    outlineColor: Color,
) {
    val scale = density.coerceIn(1f, 1.55f)
    val tipY = center.y - 24f * scale
    val wingX = 17.5f * scale
    val wingY = center.y + 16.5f * scale
    val notchY = center.y + 7.5f * scale

    val chevron = Path().apply {
        moveTo(center.x, tipY)
        lineTo(center.x + wingX, wingY)
        lineTo(center.x, notchY)
        lineTo(center.x - wingX, wingY)
        close()
    }

    drawCircle(
        color = fillColor.copy(alpha = 0.22f),
        radius = 29f * scale,
        center = center,
    )
    rotate(degrees = angleDeg, pivot = center) {
        drawPath(
            path = chevron,
            color = outlineColor,
            style = Stroke(width = 6.5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = chevron,
            color = fillColor,
        )
    }
}

/**
 * Builds a gentle, contrast-preserving ColorMatrix for native styled raster tiles
 * so every cockpit theme feels harmonized without darkening roads or distorting water hues.
 */
internal fun buildNativeMapTileFilter(
    isDark: Boolean,
    dashboardTheme: DashboardTheme,
): ColorFilter {
    val params = if (isDark) {
        when (dashboardTheme) {
            DashboardTheme.CLASSIC -> floatArrayOf(1.16f, 1.22f, 1.32f, 6f, 12f, 20f)
            DashboardTheme.PERFORMANCE -> floatArrayOf(1.22f, 1.14f, 1.16f, 14f, 9f, 11f)
            DashboardTheme.EMERALD_EV -> floatArrayOf(1.12f, 1.24f, 1.20f, 6f, 16f, 13f)
            DashboardTheme.AMBER_RETRO -> floatArrayOf(1.28f, 1.18f, 1.06f, 18f, 12f, 4f)
            DashboardTheme.POLESTAR -> floatArrayOf(1.18f, 1.20f, 1.30f, 10f, 12f, 19f)
            DashboardTheme.TITANIUM -> floatArrayOf(1.18f, 1.20f, 1.24f, 10f, 12f, 15f)
        }
    } else {
        when (dashboardTheme) {
            DashboardTheme.CLASSIC -> floatArrayOf(1.03f, 1.03f, 1.05f, -6f, -6f, -3f)
            DashboardTheme.PERFORMANCE -> floatArrayOf(1.05f, 1.02f, 1.02f, -4f, -8f, -8f)
            DashboardTheme.EMERALD_EV -> floatArrayOf(1.02f, 1.05f, 1.03f, -8f, -4f, -6f)
            DashboardTheme.AMBER_RETRO -> floatArrayOf(1.06f, 1.03f, 0.99f, -2f, -6f, -12f)
            DashboardTheme.POLESTAR -> floatArrayOf(1.03f, 1.03f, 1.05f, -7f, -7f, -4f)
            DashboardTheme.TITANIUM -> floatArrayOf(1.02f, 1.03f, 1.04f, -7f, -6f, -5f)
        }
    }
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                params[0], 0f, 0f, 0f, params[3],
                0f, params[1], 0f, 0f, params[4],
                0f, 0f, params[2], 0f, params[5],
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

/**
 * Builds a ColorFilter for OpenStreetMap fallback tiles.
 * Dark-mode fallback tiles are already pixel-remapped at decode time, so only a light theme
 * harmonizing tint is needed; light-mode tiles get a contrast boost so pale roads stand out.
 */
internal fun buildOsmFallbackTileFilter(
    isDark: Boolean,
    dashboardTheme: DashboardTheme,
): ColorFilter {
    val matrix = if (isDark) {
        val (rOff, gOff, bOff) = when (dashboardTheme) {
            DashboardTheme.CLASSIC -> floatArrayOf(0f, 2f, 5f)
            DashboardTheme.PERFORMANCE -> floatArrayOf(5f, 1f, 2f)
            DashboardTheme.EMERALD_EV -> floatArrayOf(0f, 4f, 3f)
            DashboardTheme.AMBER_RETRO -> floatArrayOf(6f, 3f, -2f)
            DashboardTheme.POLESTAR -> floatArrayOf(2f, 2f, 6f)
            DashboardTheme.TITANIUM -> floatArrayOf(2f, 3f, 4f)
        }
        floatArrayOf(
            1.00f, 0f, 0f, 0f, rOff,
            0f, 1.00f, 0f, 0f, gOff,
            0f, 0f, 1.00f, 0f, bOff,
            0f, 0f, 0f, 1f, 0f,
        )
    } else {
        // Gentle contrast lift keeps white minor roads visible without clipping anti-aliased text edges.
        val contrast = 1.06f
        val offset = -11f
        floatArrayOf(
            contrast, 0f, 0f, 0f, offset,
            0f, contrast, 0f, 0f, offset,
            0f, 0f, contrast, 0f, offset,
            0f, 0f, 0f, 1f, 0f,
        )
    }
    return ColorFilter.colorMatrix(ColorMatrix(matrix))
}
