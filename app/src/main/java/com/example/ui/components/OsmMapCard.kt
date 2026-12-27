package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import com.example.system.LocationSpeedState
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TabularFigures
import com.example.ui.theme.containsPersianOrArabic
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val DRIVING_ZOOM = 17
private const val DRIVING_ANCHOR_Y_RATIO = 0.68f

@Composable
fun OsmMapCard(
    mapState: OsmMapUiState,
    tileVersion: Long,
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
    onOpenExternalNav: () -> Unit,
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

    val initialGps = remember {
        val lat = locationSpeed.latitude
        val lon = locationSpeed.longitude
        if (lat != null && lon != null) GeoPoint(lat, lon) else OsmMapMath.DEFAULT_FALLBACK_CENTER
    }
    var center by remember { mutableStateOf(initialGps) }
    var zoom by remember { mutableIntStateOf(OsmMapMath.DEFAULT_ZOOM) }
    var pinchAccum by remember { mutableFloatStateOf(1f) }
    var isFollowingGps by remember { mutableStateOf(true) }
    var isDrivingMode by remember { mutableStateOf(false) }
    var isHeadingUp by remember { mutableStateOf(true) }
    var hasStartedNavigation by remember { mutableStateOf(false) }
    var lastEnteredRoute by remember { mutableStateOf<ActiveOsmRoute?>(null) }
    var mapSize by remember { mutableStateOf(IntSize.Zero) }
    var isSearchOverlayOpen by remember { mutableStateOf(false) }
    var isInitialMapLoading by remember { mutableStateOf(true) }
    var loadedVisibleTiles by remember { mutableIntStateOf(0) }

    val tileScale = remember(density) { density.coerceIn(1.0f, 1.55f) }
    val tileDrawPx = remember(tileScale) { (OsmMapMath.TILE_SIZE_PX * tileScale).toFloat() }

    val activeRoute = mapState.activeRoute
    val currentLat = locationSpeed.latitude
    val currentLon = locationSpeed.longitude
    val gpsPoint = remember(currentLat, currentLon) {
        if (currentLat != null && currentLon != null) GeoPoint(currentLat, currentLon) else null
    }

    val useDrivingAnchor = isDrivingMode && isFollowingGps && activeRoute != null
    val anchorRatio = if (useDrivingAnchor) DRIVING_ANCHOR_Y_RATIO else 0.5f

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
    val desiredMapRotation = if (isDrivingMode && isHeadingUp && activeRoute != null) -effectiveHeadingDeg else 0f
    var rotationTargetDeg by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(desiredMapRotation) {
        rotationTargetDeg = OsmMapMath.shortestAngleTarget(rotationTargetDeg, desiredMapRotation)
    }
    val animatedRotationDeg by animateFloatAsState(
        targetValue = rotationTargetDeg,
        animationSpec = tween(durationMillis = if (isPerfMode) 0 else 380),
        label = "osm_map_heading_rotation",
    )
    val mapRotationDeg = if (isPerfMode) rotationTargetDeg else animatedRotationDeg

    val latestCenter by rememberUpdatedState(center)
    val latestZoom by rememberUpdatedState(zoom)
    val latestMapSize by rememberUpdatedState(mapSize)
    val latestTileScale by rememberUpdatedState(tileScale)
    val latestAnchorRatio by rememberUpdatedState(anchorRatio)
    val latestMapRotation by rememberUpdatedState(mapRotationDeg)
    val latestOnLongPress by rememberUpdatedState(onLongPressMap)

    // Follow GPS smoothly when enabled.
    LaunchedEffect(gpsPoint, isFollowingGps, isDrivingMode) {
        if (isFollowingGps && gpsPoint != null) {
            center = gpsPoint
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
                center = fit.first
                zoom = fit.second
            } else {
                center = activeRoute.polyline.firstOrNull() ?: activeRoute.destination
                zoom = OsmMapMath.DEFAULT_ZOOM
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
                center = fit.first
                zoom = fit.second
            }
        }
    }

    val enterDrivingMode: () -> Unit = {
        hasStartedNavigation = true
        isDrivingMode = true
        isHeadingUp = true
        isFollowingGps = true
        isSearchOverlayOpen = false
        zoom = DRIVING_ZOOM
        center = gpsPoint ?: activeRoute?.polyline?.firstOrNull() ?: OsmMapMath.DEFAULT_FALLBACK_CENTER
    }

    // Count cached tiles in the visible viewport without mutating state during Canvas draw.
    LaunchedEffect(isInitialMapLoading, tileVersion, center, zoom, mapSize, tileScale, autoColors.isDark) {
        if (!isInitialMapLoading || mapSize.width <= 0 || mapSize.height <= 0) return@LaunchedEffect
        val centerWorldX = OsmMapMath.lonToWorldX(center.lon, zoom)
        val centerWorldY = OsmMapMath.latToWorldY(center.lat, zoom)
        val halfWorldW = (mapSize.width / 2f) / tileScale
        val halfWorldH = (mapSize.height / 2f) / tileScale
        val minTileX = OsmMapMath.computeTileIndex(centerWorldX - halfWorldW)
        val maxTileX = OsmMapMath.computeTileIndex(centerWorldX + halfWorldW)
        val minTileY = OsmMapMath.computeTileIndex(centerWorldY - halfWorldH)
        val maxTileY = OsmMapMath.computeTileIndex(centerWorldY + halfWorldH)
        var count = 0
        for (ty in minTileY..maxTileY) {
            if (!OsmMapMath.isValidTileY(ty, zoom)) continue
            for (tx in minTileX..maxTileX) {
                val wrappedX = OsmMapMath.wrapTileX(tx, zoom)
                if (getCachedTile(zoom, wrappedX, ty, autoColors.isDark) != null) {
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
                            val dxWorld = (sx * cosR + sy * sinR) / latestTileScale
                            val dyWorld = (-sx * sinR + sy * cosR) / latestTileScale
                            val target = OsmMapMath.offsetCenterByPixels(
                                center = latestCenter,
                                dxPx = dxWorld,
                                dyPx = dyWorld,
                                zoom = latestZoom,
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
                            isFollowingGps = false
                            val rad = Math.toRadians(latestMapRotation.toDouble())
                            val cosR = cos(rad)
                            val sinR = sin(rad)
                            val sx = (-pan.x).toDouble()
                            val sy = (-pan.y).toDouble()
                            val dxWorld = (sx * cosR + sy * sinR) / latestTileScale
                            val dyWorld = (-sx * sinR + sy * cosR) / latestTileScale
                            center = OsmMapMath.offsetCenterByPixels(
                                center = latestCenter,
                                dxPx = dxWorld,
                                dyPx = dyWorld,
                                zoom = latestZoom,
                            )
                        }
                        if (gestureZoom != 1f) {
                            pinchAccum *= gestureZoom
                            if (pinchAccum >= 1.38f && latestZoom < OsmMapMath.MAX_ZOOM) {
                                zoom = (latestZoom + 1).coerceAtMost(OsmMapMath.MAX_ZOOM)
                                pinchAccum = 1f
                            } else if (pinchAccum <= 0.72f && latestZoom > OsmMapMath.MIN_ZOOM) {
                                zoom = (latestZoom - 1).coerceAtLeast(OsmMapMath.MIN_ZOOM)
                                pinchAccum = 1f
                            }
                        }
                    }
                },
        ) {
            @Suppress("UNUSED_VARIABLE")
            val version = tileVersion
            val viewW = size.width
            val viewH = size.height
            val anchorX = viewW / 2f
            val anchorY = viewH * anchorRatio
            val centerWorldX = OsmMapMath.lonToWorldX(center.lon, zoom)
            val centerWorldY = OsmMapMath.latToWorldY(center.lat, zoom)

            // Use circular bounding radius when rotated so map corners never expose blank gaps.
            val maxRadiusPx = if (mapRotationDeg % 360f != 0f) {
                hypot(anchorX.toDouble(), max(anchorY, viewH - anchorY).toDouble()).toFloat()
            } else {
                0f
            }
            val halfWorldW = (if (maxRadiusPx > 0f) maxRadiusPx else viewW / 2f) / tileScale
            val topWorldH = (if (maxRadiusPx > 0f) maxRadiusPx else anchorY) / tileScale
            val bottomWorldH = (if (maxRadiusPx > 0f) maxRadiusPx else (viewH - anchorY)) / tileScale
            val minTileX = OsmMapMath.computeTileIndex(centerWorldX - halfWorldW)
            val maxTileX = OsmMapMath.computeTileIndex(centerWorldX + halfWorldW)
            val minTileY = OsmMapMath.computeTileIndex(centerWorldY - topWorldH)
            val maxTileY = OsmMapMath.computeTileIndex(centerWorldY + bottomWorldH)
            val tileSizeInt = ceil(tileDrawPx).toInt()

            fun projectUnrotated(pt: GeoPoint): Offset {
                val wx = OsmMapMath.lonToWorldX(pt.lon, zoom)
                val wy = OsmMapMath.latToWorldY(pt.lat, zoom)
                return Offset(
                    x = ((wx - centerWorldX) * tileScale + anchorX).toFloat(),
                    y = ((wy - centerWorldY) * tileScale + anchorY).toFloat(),
                )
            }

            withTransform({
                rotate(degrees = mapRotationDeg, pivot = Offset(anchorX, anchorY))
            }) {
                for (ty in minTileY..maxTileY) {
                    if (!OsmMapMath.isValidTileY(ty, zoom)) continue
                    for (tx in minTileX..maxTileX) {
                        val wrappedX = OsmMapMath.wrapTileX(tx, zoom)
                        val screenX = ((tx * OsmMapMath.TILE_SIZE_PX - centerWorldX) * tileScale + anchorX).roundToInt()
                        val screenY = ((ty * OsmMapMath.TILE_SIZE_PX - centerWorldY) * tileScale + anchorY).roundToInt()
                        val tile = getCachedTile(zoom, wrappedX, ty, autoColors.isDark)
                        if (tile != null) {
                            drawImage(
                                image = tile.bitmap,
                                dstOffset = IntOffset(screenX, screenY),
                                dstSize = IntSize(tileSizeInt, tileSizeInt),
                                colorFilter = if (tile.isNativeStyle) nativeTileFilter else osmFallbackTileFilter,
                                filterQuality = if (isPerfMode) FilterQuality.Low else FilterQuality.High,
                            )
                        } else {
                            onRequestTile(zoom, wrappedX, ty, autoColors.isDark)
                            if (!isPerfMode) {
                                drawRect(
                                    color = tileGridColor,
                                    topLeft = Offset(screenX.toFloat(), screenY.toFloat()),
                                    size = Size(tileDrawPx, tileDrawPx),
                                    style = Stroke(width = 1f),
                                )
                            }
                        }
                    }
                }

                if (activeRoute != null && activeRoute.polyline.size >= 2) {
                    val path = Path()
                    val first = projectUnrotated(activeRoute.polyline.first())
                    path.moveTo(first.x, first.y)
                    for (i in 1 until activeRoute.polyline.size) {
                        val p = projectUnrotated(activeRoute.polyline[i])
                        path.lineTo(p.x, p.y)
                    }
                    val baseWidth = if (isDrivingMode) 8.5f else 6f
                    drawPath(
                        path = path,
                        color = routeCasingColor,
                        style = Stroke(width = (baseWidth + 4f) * density.coerceIn(1f, 1.45f), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawPath(
                        path = path,
                        color = routeStrokeColor,
                        style = Stroke(width = baseWidth * density.coerceIn(1f, 1.45f), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    val destPt = projectUnrotated(activeRoute.destination)
                    drawCircle(color = gpsRingColor, radius = 11f * density, center = destPt)
                    drawCircle(color = destinationColor, radius = 7.5f * density, center = destPt)
                    drawCircle(color = gpsRingColor, radius = 2.6f * density, center = destPt)
                }
            }

            // Draw the vehicle puck in screen space so the arrowhead always matches the rotated map.
            val puckWorldPoint = gpsPoint ?: if (isDrivingMode && activeRoute != null) {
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
                    val arrowHeading = effectiveHeadingDeg + mapRotationDeg
                    drawNavigationArrowhead(
                        center = screenPuck,
                        angleDeg = arrowHeading,
                        density = density,
                        fillColor = gpsDotColor,
                        outlineColor = gpsRingColor,
                    )
                } else {
                    if (locationSpeed.hasBearing) {
                        val coneAngle = Math.toRadians((locationSpeed.bearing + mapRotationDeg - 90f).toDouble())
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
                val step = activeRoute.steps.getOrNull(mapState.nextStepIndex)
                OsmManeuverBanner(
                    step = step,
                    destinationName = activeRoute.destinationName,
                    distanceToNextTurnMeters = mapState.distanceToNextTurnMeters,
                    remainingDistanceMeters = mapState.remainingDistanceMeters,
                    remainingDurationSeconds = mapState.remainingDurationSeconds,
                    isDrivingMode = isDrivingMode,
                    isStepsExpanded = mapState.isStepsExpanded,
                    hasSteps = activeRoute.steps.isNotEmpty(),
                    onOpenSearch = { isSearchOverlayOpen = true },
                    onToggleSteps = onToggleSteps,
                    onClearRoute = onClearRoute,
                )

                AnimatedVisibility(
                    visible = mapState.isStepsExpanded && activeRoute.steps.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    OsmStepsList(
                        steps = activeRoute.steps,
                        currentStepIndex = mapState.nextStepIndex,
                        maxHeightDp = if (compact) 120 else 172,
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
            } else if (mapState.isRouting) {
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
                            text = stringResource(R.string.osm_map_calculating_route),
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
                    enabled = zoom < OsmMapMath.MAX_ZOOM,
                    testTag = "osm_zoom_in_button",
                    onClick = { zoom = (zoom + 1).coerceAtMost(OsmMapMath.MAX_ZOOM) },
                )
                MapControlPill(
                    icon = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.cd_osm_zoom_out),
                    enabled = zoom > OsmMapMath.MIN_ZOOM,
                    testTag = "osm_zoom_out_button",
                    onClick = { zoom = (zoom - 1).coerceAtLeast(OsmMapMath.MIN_ZOOM) },
                )
                MapControlPill(
                    icon = Icons.Rounded.MyLocation,
                    contentDescription = stringResource(R.string.cd_osm_recenter),
                    highlighted = isFollowingGps && gpsPoint != null,
                    testTag = "osm_recenter_button",
                    onClick = {
                        if (activeRoute != null) {
                            enterDrivingMode()
                        } else {
                            val target = gpsPoint ?: OsmMapMath.DEFAULT_FALLBACK_CENTER
                            center = target
                            if (zoom < OsmMapMath.DEFAULT_ZOOM) zoom = OsmMapMath.DEFAULT_ZOOM
                            isFollowingGps = gpsPoint != null
                        }
                    },
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp, top = if (activeRoute != null) 58.dp else 54.dp, bottom = 58.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MapControlPill(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_osm_zoom_in),
                    enabled = zoom < OsmMapMath.MAX_ZOOM,
                    testTag = "osm_zoom_in_button",
                    onClick = { zoom = (zoom + 1).coerceAtMost(OsmMapMath.MAX_ZOOM) },
                )
                MapControlPill(
                    icon = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.cd_osm_zoom_out),
                    enabled = zoom > OsmMapMath.MIN_ZOOM,
                    testTag = "osm_zoom_out_button",
                    onClick = { zoom = (zoom - 1).coerceAtLeast(OsmMapMath.MIN_ZOOM) },
                )
                MapControlPill(
                    icon = Icons.Rounded.MyLocation,
                    contentDescription = stringResource(R.string.cd_osm_recenter),
                    highlighted = isFollowingGps && gpsPoint != null,
                    testTag = "osm_recenter_button",
                    onClick = {
                        if (activeRoute != null) {
                            enterDrivingMode()
                        } else {
                            val target = gpsPoint ?: OsmMapMath.DEFAULT_FALLBACK_CENTER
                            center = target
                            if (zoom < OsmMapMath.DEFAULT_ZOOM) zoom = OsmMapMath.DEFAULT_ZOOM
                            isFollowingGps = gpsPoint != null
                        }
                    },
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
                OsmRouteBriefCard(
                    route = activeRoute,
                    isStepsExpanded = mapState.isStepsExpanded,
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
private fun OsmManeuverBanner(
    step: RouteStep?,
    destinationName: String,
    distanceToNextTurnMeters: Double,
    remainingDistanceMeters: Double,
    remainingDurationSeconds: Double,
    isDrivingMode: Boolean,
    isStepsExpanded: Boolean,
    hasSteps: Boolean,
    onOpenSearch: () -> Unit,
    onToggleSteps: () -> Unit,
    onClearRoute: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val instruction = step?.instruction?.ifBlank { destinationName } ?: destinationName
    val isPersianInstruction = remember(instruction) { containsPersianOrArabic(instruction) }
    val etaText = remember(remainingDurationSeconds) { OsmMapMath.formatDuration(remainingDurationSeconds) }
    val remainDistText = remember(remainingDistanceMeters) { OsmMapMath.formatDistance(remainingDistanceMeters) }
    val nextDistText = remember(distanceToNextTurnMeters) { OsmMapMath.formatDistance(distanceToNextTurnMeters) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = if (isPerfMode) 0.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isDrivingMode) 1.5.dp else 1.dp,
                color = if (isDrivingMode) colorScheme.primary else colorScheme.primary.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
            )
            .testTag("osm_maneuver_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, top = 5.dp, bottom = 5.dp, end = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(if (isDrivingMode) 42.dp else 38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isDrivingMode) colorScheme.primary else colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = maneuverIcon(step?.maneuver ?: ManeuverType.STRAIGHT),
                    contentDescription = null,
                    tint = if (isDrivingMode) colorScheme.onPrimary else colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(if (isDrivingMode) 25.dp else 22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = nextDistText,
                        style = (if (isDrivingMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall).copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TabularFigures,
                        ),
                        color = colorScheme.primary,
                    )
                    if (isDrivingMode) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.osm_map_driving_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.osm_map_eta_summary, etaText, remainDistText),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TabularFigures),
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isPersianInstruction) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    Text(
                        text = instruction,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = if (isPersianInstruction) PersianFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        ),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("osm_open_search_button")) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_osm_search_destination),
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
            if (hasSteps) {
                IconButton(onClick = onToggleSteps, modifier = Modifier.testTag("osm_toggle_steps_button")) {
                    Icon(
                        imageVector = if (isStepsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.FormatListBulleted,
                        contentDescription = stringResource(R.string.cd_osm_toggle_steps),
                        tint = colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            IconButton(onClick = onClearRoute, modifier = Modifier.testTag("osm_clear_route_button")) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_osm_clear_route),
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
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
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val interaction = remember { MutableInteractionSource() }
    val bgColor = if (highlighted) colorScheme.primary else colorScheme.surface.copy(alpha = 0.94f)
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

private fun maneuverIcon(type: ManeuverType): ImageVector = when (type) {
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
    isStepsExpanded: Boolean,
    onStartNavigation: () -> Unit,
    onToggleSteps: () -> Unit,
    onCancelRoute: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val isPersianDest = remember(route.destinationName) { containsPersianOrArabic(route.destinationName) }
    val distText = remember(route.totalDistanceMeters) { OsmMapMath.formatDistance(route.totalDistanceMeters) }
    val etaText = remember(route.totalDurationSeconds) { OsmMapMath.formatDuration(route.totalDurationSeconds) }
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        text = stringResource(R.string.osm_route_brief_meta, etaText, distText, route.steps.size),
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
        }
    } else {
        when (dashboardTheme) {
            DashboardTheme.CLASSIC -> floatArrayOf(1.03f, 1.03f, 1.05f, -6f, -6f, -3f)
            DashboardTheme.PERFORMANCE -> floatArrayOf(1.05f, 1.02f, 1.02f, -4f, -8f, -8f)
            DashboardTheme.EMERALD_EV -> floatArrayOf(1.02f, 1.05f, 1.03f, -8f, -4f, -6f)
            DashboardTheme.AMBER_RETRO -> floatArrayOf(1.06f, 1.03f, 0.99f, -2f, -6f, -12f)
            DashboardTheme.POLESTAR -> floatArrayOf(1.03f, 1.03f, 1.05f, -7f, -7f, -4f)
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
            DashboardTheme.CLASSIC -> floatArrayOf(0f, 3f, 8f)
            DashboardTheme.PERFORMANCE -> floatArrayOf(7f, 1f, 2f)
            DashboardTheme.EMERALD_EV -> floatArrayOf(0f, 6f, 4f)
            DashboardTheme.AMBER_RETRO -> floatArrayOf(10f, 4f, -4f)
            DashboardTheme.POLESTAR -> floatArrayOf(3f, 3f, 9f)
        }
        floatArrayOf(
            1.02f, 0f, 0f, 0f, rOff,
            0f, 1.02f, 0f, 0f, gOff,
            0f, 0f, 1.02f, 0f, bOff,
            0f, 0f, 0f, 1f, 0f,
        )
    } else {
        // Subtle contrast & saturation boost so #FFFFFF minor roads separate cleanly from #F2EFE9 land.
        val contrast = 1.14f
        val offset = -24f
        floatArrayOf(
            contrast, 0f, 0f, 0f, offset,
            0f, contrast, 0f, 0f, offset,
            0f, 0f, contrast, 0f, offset,
            0f, 0f, 0f, 1f, 0f,
        )
    }
    return ColorFilter.colorMatrix(ColorMatrix(matrix))
}
