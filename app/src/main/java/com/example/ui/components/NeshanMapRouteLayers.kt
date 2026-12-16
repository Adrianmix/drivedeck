package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.annotation.ColorInt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.navigation.GeoPoint
import com.example.navigation.NavigationRoute
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val ROUTE_SOURCE_ID = "drivedeck_route_source"
private const val ROUTE_CASING_LAYER_ID = "drivedeck_route_casing_layer"
private const val ROUTE_LINE_LAYER_ID = "drivedeck_route_line_layer"
private const val DEST_IMAGE_ID = "drivedeck_route_dest_image"
private const val DEST_SOURCE_ID = "drivedeck_route_dest_source"
private const val DEST_LAYER_ID = "drivedeck_route_dest_layer"

/**
 * Ensures the route polyline (casing + core) and destination pin layers exist beneath
 * [anchorLayerId] so the driver navigation puck always renders on top of the route.
 */
internal fun ensureRouteLayers(
    style: Style,
    anchorLayerId: String,
    destPinBitmap: Bitmap,
    @ColorInt lineCoreArgb: Int,
    @ColorInt lineCasingArgb: Int,
) {
    if (style.getImage(DEST_IMAGE_ID) != null) {
        style.removeImage(DEST_IMAGE_ID)
    }
    style.addImage(DEST_IMAGE_ID, destPinBitmap)

    if (style.getSource(ROUTE_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(ROUTE_SOURCE_ID, FeatureCollection.fromFeatures(emptyArray())))
    }
    if (style.getSource(DEST_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(DEST_SOURCE_ID, FeatureCollection.fromFeatures(emptyArray())))
    }

    val hasAnchor = style.getLayer(anchorLayerId) != null

    if (style.getLayer(ROUTE_CASING_LAYER_ID) == null) {
        val casingLayer = LineLayer(ROUTE_CASING_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
            PropertyFactory.lineColor(lineCasingArgb),
            PropertyFactory.lineWidth(10.5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            PropertyFactory.lineOpacity(0.92f),
        )
        if (hasAnchor) {
            style.addLayerBelow(casingLayer, anchorLayerId)
        } else {
            style.addLayer(casingLayer)
        }
    }

    if (style.getLayer(ROUTE_LINE_LAYER_ID) == null) {
        val lineLayer = LineLayer(ROUTE_LINE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
            PropertyFactory.lineColor(lineCoreArgb),
            PropertyFactory.lineWidth(6.5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
        if (hasAnchor) {
            style.addLayerBelow(lineLayer, anchorLayerId)
        } else {
            style.addLayer(lineLayer)
        }
    }

    if (style.getLayer(DEST_LAYER_ID) == null) {
        val destLayer = SymbolLayer(DEST_LAYER_ID, DEST_SOURCE_ID).withProperties(
            PropertyFactory.iconImage(DEST_IMAGE_ID),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        )
        if (hasAnchor) {
            style.addLayerBelow(destLayer, anchorLayerId)
        } else {
            style.addLayer(destLayer)
        }
    }
}

internal fun updateRouteLayers(style: Style, route: NavigationRoute?) {
    val routeSource = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)
    val destSource = style.getSourceAs<GeoJsonSource>(DEST_SOURCE_ID)

    if (route == null || route.points.size < 2) {
        routeSource?.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
        destSource?.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
        return
    }

    val geoPoints = route.points.map { Point.fromLngLat(it.longitude, it.latitude) }
    routeSource?.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(geoPoints)))

    val dest = route.destination.location
    destSource?.setGeoJson(Feature.fromGeometry(Point.fromLngLat(dest.longitude, dest.latitude)))
}

internal fun fitCameraToRoute(
    map: MapLibreMap,
    route: NavigationRoute,
    userLocation: GeoPoint?,
    paddingLeftPx: Int,
    paddingTopPx: Int,
    paddingRightPx: Int,
    paddingBottomPx: Int,
) {
    val allPoints = buildList {
        route.points.forEach { add(LatLng(it.latitude, it.longitude)) }
        if (userLocation != null) {
            add(LatLng(userLocation.latitude, userLocation.longitude))
        }
    }
    if (allPoints.isEmpty()) return

    val minLat = allPoints.minOf { it.latitude }
    val maxLat = allPoints.maxOf { it.latitude }
    val minLng = allPoints.minOf { it.longitude }
    val maxLng = allPoints.maxOf { it.longitude }

    if (maxLat - minLat < 1e-5 && maxLng - minLng < 1e-5) {
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(allPoints.first(), 15.5), 600)
        return
    }

    val bounds = LatLngBounds.Builder()
        .includes(allPoints)
        .build()

    runCatching {
        map.animateCamera(
            CameraUpdateFactory.newLatLngBounds(
                bounds,
                paddingLeftPx,
                paddingTopPx,
                paddingRightPx,
                paddingBottomPx,
            ),
            650,
        )
    }
}

internal fun createDestinationPinBitmap(
    sizePx: Int,
    @ColorInt pinColorArgb: Int,
    @ColorInt innerColorArgb: Int,
): Bitmap {
    val w = sizePx.coerceAtLeast(32)
    val h = (w * 1.25f).toInt()
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = w / 2f
    val headRadius = w * 0.36f
    val headCy = h * 0.36f

    // Subtle ground halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(pinColorArgb).copy(alpha = 0.28f).toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, headCy, headRadius * 1.25f, haloPaint)

    // Teardrop marker body (closed tail + circular head)
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = pinColorArgb
        style = Paint.Style.FILL
    }
    val tailPath = Path().apply {
        moveTo(cx, h * 0.94f)
        cubicTo(
            cx - headRadius * 0.95f,
            headCy + headRadius * 1.0f,
            cx - headRadius,
            headCy + headRadius * 0.35f,
            cx - headRadius,
            headCy,
        )
        lineTo(cx + headRadius, headCy)
        cubicTo(
            cx + headRadius,
            headCy + headRadius * 0.35f,
            cx + headRadius * 0.95f,
            headCy + headRadius * 1.0f,
            cx,
            h * 0.94f,
        )
        close()
    }
    canvas.drawPath(tailPath, bodyPaint)
    canvas.drawCircle(cx, headCy, headRadius, bodyPaint)

    // Crisp outer rim around head
    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = innerColorArgb
        style = Paint.Style.STROKE
        strokeWidth = w * 0.07f
    }
    canvas.drawCircle(cx, headCy, headRadius * 0.92f, rimPaint)

    // Inner dot
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = innerColorArgb
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, headCy, headRadius * 0.36f, dotPaint)

    return bitmap
}
