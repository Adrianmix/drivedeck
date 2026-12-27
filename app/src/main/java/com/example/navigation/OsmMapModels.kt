package com.example.navigation

import androidx.compose.runtime.Immutable
import org.json.JSONObject
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

@Immutable
data class GeoPoint(
    val lat: Double,
    val lon: Double,
)

enum class ManeuverType {
    DEPART,
    ARRIVE,
    TURN_LEFT,
    TURN_RIGHT,
    SLIGHT_LEFT,
    SLIGHT_RIGHT,
    SHARP_LEFT,
    SHARP_RIGHT,
    UTURN,
    ROUNDABOUT,
    STRAIGHT,
}

@Immutable
data class RouteStep(
    val instruction: String,
    val roadName: String,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val maneuver: ManeuverType,
    val location: GeoPoint,
)

@Immutable
data class OsmSearchResult(
    val displayName: String,
    val subtitle: String,
    val point: GeoPoint,
)

@Immutable
data class ActiveOsmRoute(
    val destinationName: String,
    val destination: GeoPoint,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double,
    val polyline: List<GeoPoint>,
    val steps: List<RouteStep>,
)

@Immutable
data class OsmMapUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val searchResults: List<OsmSearchResult> = emptyList(),
    val searchError: String = "",
    val isRouting: Boolean = false,
    val routeError: String = "",
    val activeRoute: ActiveOsmRoute? = null,
    val nextStepIndex: Int = 0,
    val remainingDistanceMeters: Double = 0.0,
    val remainingDurationSeconds: Double = 0.0,
    val distanceToNextTurnMeters: Double = 0.0,
    val isStepsExpanded: Boolean = false,
)

@Immutable
data class OsmTileCacheStats(
    val fileCount: Int = 0,
    val totalBytes: Long = 0L,
    val activeTileSource: String = "Idle",
    val memoryLimit: Int = 0,
)

/**
 * Pure Web Mercator projection, OSRM/Nominatim/Photon parsing, and route progress helpers.
 */
object OsmMapMath {
    const val MIN_ZOOM = 3
    const val MAX_ZOOM = 18
    const val DEFAULT_ZOOM = 15
    const val TILE_SIZE_PX = 256.0
    private const val EARTH_RADIUS_M = 6_371_000.0

    // Tehran center as graceful fallback before the first GPS fix.
    val DEFAULT_FALLBACK_CENTER = GeoPoint(lat = 35.6892, lon = 51.3890)

    fun maxTileCount(zoom: Int): Int = 1 shl zoom.coerceIn(0, 20)

    fun clampLat(lat: Double): Double = lat.coerceIn(-85.05112878, 85.05112878)

    fun wrapLon(lon: Double): Double {
        var wrapped = lon % 360.0
        if (wrapped > 180.0) wrapped -= 360.0
        if (wrapped < -180.0) wrapped += 360.0
        return wrapped
    }

    fun lonToWorldX(lon: Double, zoom: Int): Double {
        val n = maxTileCount(zoom).toDouble()
        return ((wrapLon(lon) + 180.0) / 360.0) * n * TILE_SIZE_PX
    }

    fun latToWorldY(lat: Double, zoom: Int): Double {
        val safeLat = Math.toRadians(clampLat(lat))
        val n = maxTileCount(zoom).toDouble()
        return (1.0 - ln(tan(safeLat) + 1.0 / cos(safeLat)) / PI) / 2.0 * n * TILE_SIZE_PX
    }

    fun worldXToLon(worldX: Double, zoom: Int): Double {
        val n = maxTileCount(zoom).toDouble()
        return wrapLon((worldX / (n * TILE_SIZE_PX)) * 360.0 - 180.0)
    }

    fun worldYToLat(worldY: Double, zoom: Int): Double {
        val n = maxTileCount(zoom).toDouble()
        val merc = PI - 2.0 * PI * (worldY / (n * TILE_SIZE_PX))
        return clampLat(Math.toDegrees(atan(sinh(merc))))
    }

    fun wrapTileX(x: Int, zoom: Int): Int {
        val count = maxTileCount(zoom)
        val mod = x % count
        return if (mod < 0) mod + count else mod
    }

    fun isValidTileY(y: Int, zoom: Int): Boolean = y in 0 until maxTileCount(zoom)

    fun offsetCenterByPixels(center: GeoPoint, dxPx: Double, dyPx: Double, zoom: Int): GeoPoint {
        val totalWorldPx = maxTileCount(zoom).toDouble() * TILE_SIZE_PX
        val cx = (lonToWorldX(center.lon, zoom) + dxPx).coerceIn(0.0, totalWorldPx)
        val cy = (latToWorldY(center.lat, zoom) + dyPx).coerceIn(0.0, totalWorldPx)
        return GeoPoint(
            lat = worldYToLat(cy, zoom),
            lon = worldXToLon(cx, zoom),
        )
    }

    fun haversineMeters(a: GeoPoint, b: GeoPoint): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val h = sin(dLat / 2.0).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2.0).pow(2)
        val c = 2.0 * atan2(sqrt(h), sqrt((1.0 - h).coerceAtLeast(0.0)))
        return EARTH_RADIUS_M * c
    }

    fun fitZoomForRoute(
        points: List<GeoPoint>,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        paddingPx: Float = 84f,
    ): Pair<GeoPoint, Int>? {
        if (points.isEmpty() || viewportWidthPx <= 0f || viewportHeightPx <= 0f) return null
        var minLat = Double.MAX_VALUE
        var maxLat = -Double.MAX_VALUE
        var minLon = Double.MAX_VALUE
        var maxLon = -Double.MAX_VALUE
        for (p in points) {
            minLat = min(minLat, p.lat)
            maxLat = max(maxLat, p.lat)
            minLon = min(minLon, p.lon)
            maxLon = max(maxLon, p.lon)
        }
        val center = GeoPoint(
            lat = (minLat + maxLat) / 2.0,
            lon = (minLon + maxLon) / 2.0,
        )
        val availW = (viewportWidthPx - paddingPx * 2f).coerceAtLeast(120f)
        val availH = (viewportHeightPx - paddingPx * 2f).coerceAtLeast(120f)
        for (z in MAX_ZOOM downTo MIN_ZOOM) {
            val dx = abs(lonToWorldX(maxLon, z) - lonToWorldX(minLon, z))
            val dy = abs(latToWorldY(minLat, z) - latToWorldY(maxLat, z))
            if (dx <= availW && dy <= availH) {
                return center to z
            }
        }
        return center to MIN_ZOOM
    }

    fun computeRouteProgress(
        currentPosition: GeoPoint,
        route: ActiveOsmRoute,
    ): Triple<Int, Double, Pair<Double, Double>> {
        if (route.steps.isEmpty()) {
            val dist = haversineMeters(currentPosition, route.destination)
            return Triple(0, dist, dist to route.totalDurationSeconds)
        }
        // Pick the closest upcoming maneuver step that hasn't clearly been passed.
        var bestStep = 0
        var bestDist = Double.MAX_VALUE
        for (i in route.steps.indices) {
            val d = haversineMeters(currentPosition, route.steps[i].location)
            if (d < bestDist) {
                bestDist = d
                bestStep = i
            }
        }
        val targetStep = if (bestDist < 35.0 && bestStep < route.steps.lastIndex) {
            bestStep + 1
        } else {
            bestStep
        }
        val distToTurn = haversineMeters(currentPosition, route.steps[targetStep].location)
        var remDist = distToTurn
        var remDur = route.steps[targetStep].durationSeconds
        for (i in (targetStep + 1) until route.steps.size) {
            remDist += route.steps[i].distanceMeters
            remDur += route.steps[i].durationSeconds
        }
        return Triple(
            targetStep,
            distToTurn,
            max(remDist, 0.0) to max(remDur, 0.0),
        )
    }

    fun parseNominatimSearch(json: String): List<OsmSearchResult> = runCatching {
        val arr = org.json.JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                if (!lat.isFinite() || !lon.isFinite()) continue
                val full = obj.optString("display_name").trim()
                if (full.isEmpty()) continue
                val parts = full.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val title = obj.optString("name").trim().ifBlank { parts.firstOrNull().orEmpty() }
                val subtitle = parts.drop(if (parts.firstOrNull() == title) 1 else 0)
                    .take(3)
                    .joinToString(", ")
                add(
                    OsmSearchResult(
                        displayName = title.ifBlank { full },
                        subtitle = subtitle,
                        point = GeoPoint(lat, lon),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())

    fun parsePhotonSearch(json: String): List<OsmSearchResult> = runCatching {
        val root = JSONObject(json)
        val features = root.optJSONArray("features") ?: return@runCatching emptyList()
        buildList {
            for (i in 0 until features.length()) {
                val feature = features.optJSONObject(i) ?: continue
                val coords = feature.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                if (coords.length() < 2) continue
                val lon = coords.optDouble(0, Double.NaN)
                val lat = coords.optDouble(1, Double.NaN)
                if (!lat.isFinite() || !lon.isFinite()) continue
                val props = feature.optJSONObject("properties") ?: continue
                val name = props.optString("name").trim()
                val street = props.optString("street").trim()
                val city = props.optString("city").trim()
                    .ifBlank { props.optString("state").trim() }
                val country = props.optString("country").trim()
                val title = name.ifBlank { street }.ifBlank { city }
                if (title.isEmpty()) continue
                val subtitle = listOf(street, city, country)
                    .filter { it.isNotBlank() && !it.equals(title, ignoreCase = true) }
                    .distinct()
                    .joinToString(", ")
                add(
                    OsmSearchResult(
                        displayName = title,
                        subtitle = subtitle,
                        point = GeoPoint(lat, lon),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())

    fun parseOsrmRoute(
        json: String,
        destinationName: String,
        destination: GeoPoint,
    ): ActiveOsmRoute? = runCatching {
        val root = JSONObject(json)
        if (root.optString("code") != "Ok") return@runCatching null
        val routeObj = root.optJSONArray("routes")?.optJSONObject(0) ?: return@runCatching null
        val totalDistance = routeObj.optDouble("distance", Double.NaN)
        val totalDuration = routeObj.optDouble("duration", Double.NaN)
        if (!totalDistance.isFinite() || !totalDuration.isFinite()) return@runCatching null

        val coordsArr = routeObj.optJSONObject("geometry")?.optJSONArray("coordinates")
        val polyline = ArrayList<GeoPoint>()
        if (coordsArr != null) {
            for (i in 0 until coordsArr.length()) {
                val pair = coordsArr.optJSONArray(i) ?: continue
                if (pair.length() < 2) continue
                val lon = pair.optDouble(0, Double.NaN)
                val lat = pair.optDouble(1, Double.NaN)
                if (lat.isFinite() && lon.isFinite()) {
                    polyline.add(GeoPoint(lat, lon))
                }
            }
        }
        if (polyline.isEmpty()) return@runCatching null

        val steps = ArrayList<RouteStep>()
        val legs = routeObj.optJSONArray("legs")
        if (legs != null) {
            for (l in 0 until legs.length()) {
                val legSteps = legs.optJSONObject(l)?.optJSONArray("steps") ?: continue
                for (s in 0 until legSteps.length()) {
                    val stepObj = legSteps.optJSONObject(s) ?: continue
                    val dist = stepObj.optDouble("distance", 0.0).coerceAtLeast(0.0)
                    val dur = stepObj.optDouble("duration", 0.0).coerceAtLeast(0.0)
                    val roadName = stepObj.optString("name").trim()
                    val maneuverObj = stepObj.optJSONObject("maneuver") ?: continue
                    val type = maneuverObj.optString("type").trim()
                    val modifier = maneuverObj.optString("modifier").trim()
                    val exit = if (maneuverObj.has("exit")) maneuverObj.optInt("exit", 0) else 0
                    val locArr = maneuverObj.optJSONArray("location")
                    val stepLoc = if (locArr != null && locArr.length() >= 2) {
                        GeoPoint(
                            lat = locArr.optDouble(1, destination.lat),
                            lon = locArr.optDouble(0, destination.lon),
                        )
                    } else {
                        destination
                    }
                    steps.add(
                        RouteStep(
                            instruction = buildStepInstruction(type, modifier, roadName, exit),
                            roadName = roadName,
                            distanceMeters = dist,
                            durationSeconds = dur,
                            maneuver = mapOsrmManeuver(type, modifier),
                            location = stepLoc,
                        ),
                    )
                }
            }
        }

        ActiveOsmRoute(
            destinationName = destinationName.trim().ifBlank { "Destination" },
            destination = destination,
            totalDistanceMeters = totalDistance,
            totalDurationSeconds = totalDuration,
            polyline = polyline,
            steps = steps,
        )
    }.getOrNull()

    fun mapOsrmManeuver(type: String, modifier: String): ManeuverType {
        val t = type.lowercase(Locale.US)
        val m = modifier.lowercase(Locale.US)
        return when (t) {
            "depart" -> ManeuverType.DEPART
            "arrive" -> ManeuverType.ARRIVE
            "roundabout", "rotary", "roundabout turn" -> ManeuverType.ROUNDABOUT
            else -> when {
                m.contains("uturn") -> ManeuverType.UTURN
                m.contains("sharp left") -> ManeuverType.SHARP_LEFT
                m.contains("sharp right") -> ManeuverType.SHARP_RIGHT
                m.contains("slight left") -> ManeuverType.SLIGHT_LEFT
                m.contains("slight right") -> ManeuverType.SLIGHT_RIGHT
                m.contains("left") -> ManeuverType.TURN_LEFT
                m.contains("right") -> ManeuverType.TURN_RIGHT
                else -> ManeuverType.STRAIGHT
            }
        }
    }

    fun buildStepInstruction(
        type: String,
        modifier: String,
        roadName: String,
        exit: Int = 0,
    ): String {
        val t = type.lowercase(Locale.US)
        val m = modifier.lowercase(Locale.US)
        val onto = if (roadName.isNotBlank()) " onto $roadName" else ""
        return when (t) {
            "depart" -> if (roadName.isNotBlank()) "Head on $roadName" else "Start driving"
            "arrive" -> if (roadName.isNotBlank()) "Arrive at $roadName" else "Arrive at destination"
            "roundabout", "rotary", "roundabout turn" -> {
                val exitText = if (exit > 0) "exit $exit" else "the roundabout"
                if (roadName.isNotBlank()) "Take $exitText onto $roadName" else "Take $exitText"
            }
            "fork" -> when {
                m.contains("left") -> "Keep left$onto"
                m.contains("right") -> "Keep right$onto"
                else -> "Continue$onto"
            }
            "merge" -> "Merge$onto"
            "on ramp", "off ramp" -> when {
                m.contains("left") -> "Take left ramp$onto"
                m.contains("right") -> "Take right ramp$onto"
                else -> "Take ramp$onto"
            }
            else -> when {
                m.contains("uturn") -> "Make a U-turn$onto"
                m.contains("sharp left") -> "Sharp left$onto"
                m.contains("sharp right") -> "Sharp right$onto"
                m.contains("slight left") -> "Slight left$onto"
                m.contains("slight right") -> "Slight right$onto"
                m.contains("left") -> "Turn left$onto"
                m.contains("right") -> "Turn right$onto"
                else -> if (roadName.isNotBlank()) "Continue on $roadName" else "Continue straight"
            }
        }
    }

    fun formatDistance(meters: Double): String {
        val safe = meters.coerceAtLeast(0.0)
        return when {
            safe < 1_000.0 -> "${((safe / 10.0).roundToInt() * 10).coerceAtLeast(0)} m"
            safe < 10_000.0 -> String.format(Locale.US, "%.1f km", safe / 1_000.0)
            else -> String.format(Locale.US, "%.0f km", safe / 1_000.0)
        }
    }

    fun formatDuration(seconds: Double): String {
        val totalMin = (seconds.coerceAtLeast(0.0) / 60.0).roundToInt().coerceAtLeast(1)
        val hours = totalMin / 60
        val mins = totalMin % 60
        return when {
            hours == 0 -> "$totalMin min"
            mins == 0 -> "${hours}h"
            else -> "${hours}h ${mins}m"
        }
    }

    fun buildTileCacheKey(zoom: Int, x: Int, y: Int): String = "${zoom}_${x}_${y}"

    fun buildStyledTileCacheKey(style: String, zoom: Int, x: Int, y: Int): String =
        "${style}_${zoom}_${x}_${y}"

    /**
     * Remaps a bright standard OpenStreetMap tile pixel for dark cockpit themes so:
     * - off-white land (#F2EFE9) becomes dark slate (#151A22)
     * - pure white minor roads (#FFFFFF) become crisp light slate (#748399) instead of pitch black
     * - warm highways/trunks keep bright amber/coral hues
     * - rivers/water (#AAD3DF) remain rich deep blue instead of turning brown
     * - parks/forests stay muted emerald/sage
     * - dark map labels/icons invert into crisp readable light text
     */
    fun transformOsmDarkTilePixel(argb: Int): Int {
        val a = argb ushr 24
        if (a == 0) return argb
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val sat = maxC - minC
        val lum = (r * 3 + g * 4 + b) ushr 3

        val outR: Int
        val outG: Int
        val outB: Int

        when {
            // Water / rivers / lakes (cool blue-cyan dominance)
            b > r + 14 && g >= r + 6 -> {
                val depth = ((255 - lum).coerceIn(0, 120)) / 120f
                outR = (26 - depth * 12).toInt().coerceIn(8, 52)
                outG = (66 - depth * 20).toInt().coerceIn(28, 108)
                outB = (108 - depth * 26).toInt().coerceIn(58, 152)
            }
            // Parks / forests / vegetation
            g > r + 10 && g > b + 10 -> {
                val shade = (lum.coerceIn(130, 235) - 130) / 105f
                outR = (18 + shade * 12).toInt()
                outG = (42 + shade * 20).toInt()
                outB = (30 + shade * 12).toInt()
            }
            // Warm major roads / motorways / primary / secondary (bright & legible)
            r > b + 20 && lum >= 145 -> {
                outR = (r * 0.72f + 42f).toInt().coerceIn(120, 245)
                outG = (g * 0.62f + 22f).toInt().coerceIn(80, 210)
                outB = (b * 0.48f + 12f).toInt().coerceIn(40, 150)
            }
            // Pure white / anti-aliased minor roads — keep BRIGHTER than land!
            sat <= 12 && lum >= 246 -> {
                val t = ((lum - 246).coerceIn(0, 9)) / 9f
                outR = (24 + t * 92).toInt()
                outG = (30 + t * 102).toInt()
                outB = (39 + t * 114).toInt()
            }
            // Standard off-white land background (#F2EFE9 and similar)
            sat <= 16 && lum >= 228 -> {
                outR = 21
                outG = 26
                outB = 34
            }
            // Buildings & light gray road casings
            sat <= 24 && lum >= 170 -> {
                val t = ((227 - lum).coerceIn(0, 57)) / 57f
                outR = (31 + t * 44).toInt()
                outG = (38 + t * 48).toInt()
                outB = (48 + t * 56).toInt()
            }
            // Dark labels, street names, and crisp map icons -> invert to readable light slate
            sat <= 48 && lum < 145 -> {
                val bright = (222 - lum).coerceIn(115, 224)
                outR = bright - 8
                outG = bright - 2
                outB = (bright + 8).coerceAtMost(242)
            }
            // Balanced fallback for mid-tone tinted symbols/rail/boundaries
            else -> {
                val inv = 255 - lum
                val scale = (inv.coerceIn(36, 185)) / max(lum, 1).toFloat()
                outR = (r * scale * 0.85f + 18f).toInt().coerceIn(16, 225)
                outG = (g * scale * 0.85f + 20f).toInt().coerceIn(20, 225)
                outB = (b * scale * 0.90f + 26f).toInt().coerceIn(26, 235)
            }
        }

        return (a shl 24) or (outR shl 16) or (outG shl 8) or outB
    }

    fun computeTileIndex(worldPx: Double): Int = floor(worldPx / TILE_SIZE_PX).toInt()

    /**
     * Initial forward azimuth in degrees [0, 360) from [from] to [to] (0 = North, 90 = East).
     */
    fun bearingDegrees(from: GeoPoint, to: GeoPoint): Float {
        val lat1 = Math.toRadians(from.lat)
        val lat2 = Math.toRadians(to.lat)
        val dLon = Math.toRadians(to.lon - from.lon)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val deg = Math.toDegrees(atan2(y, x))
        return ((deg + 360.0) % 360.0).toFloat()
    }

    /**
     * Returns an angle equivalent to [targetDeg] that is within [-180, 180] of [currentDeg]
     * so heading animations take the shortest turn across the 0/360 boundary.
     */
    fun shortestAngleTarget(currentDeg: Float, targetDeg: Float): Float {
        var delta = (targetDeg - currentDeg) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return currentDeg + delta
    }
}
