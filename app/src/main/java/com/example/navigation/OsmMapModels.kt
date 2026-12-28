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
    val distanceMeters: Double? = null,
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
    val isRerouting: Boolean = false,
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
    val lastRouteDiagnostic: String = "",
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

    fun sortSearchResultsByNearest(
        results: List<OsmSearchResult>,
        origin: GeoPoint?,
        maxResults: Int = 6,
    ): List<OsmSearchResult> {
        if (results.isEmpty() || maxResults <= 0) return emptyList()
        if (origin == null) return results.take(maxResults)
        return results
            .map { result ->
                val dist = haversineMeters(origin, result.point)
                result.copy(distanceMeters = dist)
            }
            .sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
            .take(maxResults)
    }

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

    fun decodePolyline6(encoded: String): List<GeoPoint> {
        val points = ArrayList<GeoPoint>()
        var index = 0
        val len = encoded.length
        var lat = 0L
        var lon = 0L
        while (index < len) {
            var shift = 0
            var result = 0L
            var b: Int
            do {
                if (index >= len) return points
                b = encoded[index++].code - 63
                result = result or ((b and 0x1F).toLong() shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLat = if ((result and 1L) != 0L) (result shr 1).inv() else result shr 1
            lat += dLat

            shift = 0
            result = 0L
            do {
                if (index >= len) return points
                b = encoded[index++].code - 63
                result = result or ((b and 0x1F).toLong() shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLon = if ((result and 1L) != 0L) (result shr 1).inv() else result shr 1
            lon += dLon

            points.add(GeoPoint(lat = lat / 1_000_000.0, lon = lon / 1_000_000.0))
        }
        return points
    }

    fun parseValhallaRoute(
        json: String,
        destinationName: String,
        destination: GeoPoint,
    ): ActiveOsmRoute? = runCatching {
        val root = JSONObject(json)
        val trip = root.optJSONObject("trip") ?: return@runCatching null
        val summary = trip.optJSONObject("summary")
        val legs = trip.optJSONArray("legs") ?: return@runCatching null
        if (legs.length() == 0) return@runCatching null

        val unitScaleToMeters = if (trip.optString("units").equals("miles", ignoreCase = true)) {
            1609.344
        } else {
            1000.0
        }

        val polyline = ArrayList<GeoPoint>()
        val steps = ArrayList<RouteStep>()
        var summedDistanceM = 0.0
        var summedDurationS = 0.0

        for (l in 0 until legs.length()) {
            val legObj = legs.optJSONObject(l) ?: continue
            val legShape = legObj.optString("shape")
            val legPoints = if (legShape.isNotEmpty()) decodePolyline6(legShape) else emptyList()
            val baseOffset = polyline.size
            if (l == 0) {
                polyline.addAll(legPoints)
            } else if (legPoints.size > 1) {
                polyline.addAll(legPoints.drop(1))
            }

            val legSummary = legObj.optJSONObject("summary")
            summedDistanceM += (legSummary?.optDouble("length", 0.0) ?: 0.0).coerceAtLeast(0.0) * unitScaleToMeters
            summedDurationS += (legSummary?.optDouble("time", 0.0) ?: 0.0).coerceAtLeast(0.0)

            val maneuvers = legObj.optJSONArray("maneuvers") ?: continue
            for (m in 0 until maneuvers.length()) {
                val mv = maneuvers.optJSONObject(m) ?: continue
                val typeCode = mv.optInt("type", 0)
                val distM = mv.optDouble("length", 0.0).coerceAtLeast(0.0) * unitScaleToMeters
                val durS = mv.optDouble("time", 0.0).coerceAtLeast(0.0)
                val streetArr = mv.optJSONArray("street_names")
                val roadName = if (streetArr != null && streetArr.length() > 0) {
                    streetArr.optString(0).trim()
                } else {
                    ""
                }
                val instruction = mv.optString("instruction").trim()
                    .trimEnd('.')
                    .ifBlank { if (roadName.isNotBlank()) "Continue on $roadName" else "Continue" }
                val shapeIdx = mv.optInt("begin_shape_index", 0)
                val stepLoc = legPoints.getOrNull(shapeIdx)
                    ?: polyline.getOrNull((baseOffset + shapeIdx).coerceIn(0, (polyline.size - 1).coerceAtLeast(0)))
                    ?: destination
                steps.add(
                    RouteStep(
                        instruction = instruction,
                        roadName = roadName,
                        distanceMeters = distM,
                        durationSeconds = durS,
                        maneuver = mapValhallaManeuver(typeCode),
                        location = stepLoc,
                    ),
                )
            }
        }

        if (polyline.isEmpty()) return@runCatching null
        val totalDistance = (summary?.optDouble("length", Double.NaN) ?: Double.NaN)
            .let { if (it.isFinite() && it >= 0.0) it * unitScaleToMeters else summedDistanceM }
        val totalDuration = (summary?.optDouble("time", Double.NaN) ?: Double.NaN)
            .let { if (it.isFinite() && it >= 0.0) it else summedDurationS }

        ActiveOsmRoute(
            destinationName = destinationName.trim().ifBlank { "Destination" },
            destination = destination,
            totalDistanceMeters = totalDistance,
            totalDurationSeconds = totalDuration,
            polyline = polyline,
            steps = steps,
        )
    }.getOrNull()

    fun mapValhallaManeuver(typeCode: Int): ManeuverType = when (typeCode) {
        1, 2, 3 -> ManeuverType.DEPART
        4, 5, 6 -> ManeuverType.ARRIVE
        9, 18, 20, 23 -> ManeuverType.SLIGHT_RIGHT
        10 -> ManeuverType.TURN_RIGHT
        11 -> ManeuverType.SHARP_RIGHT
        12, 13 -> ManeuverType.UTURN
        14 -> ManeuverType.SHARP_LEFT
        15 -> ManeuverType.TURN_LEFT
        16, 19, 21, 24 -> ManeuverType.SLIGHT_LEFT
        26, 27 -> ManeuverType.ROUNDABOUT
        else -> ManeuverType.STRAIGHT
    }

    /**
     * Parses a BRouter GeoJSON FeatureCollection response (`profile=car-fast&format=geojson&timode=3`)
     * so driving directions still work when both OSRM and Valhalla mirrors are unreachable or blocked.
     */
    fun parseBrouterRoute(
        json: String,
        destinationName: String,
        destination: GeoPoint,
    ): ActiveOsmRoute? = runCatching {
        val root = JSONObject(json)
        val features = root.optJSONArray("features") ?: return@runCatching null
        val feature = features.optJSONObject(0) ?: return@runCatching null
        val coordsArr = feature.optJSONObject("geometry")?.optJSONArray("coordinates")
            ?: return@runCatching null

        val polyline = ArrayList<GeoPoint>(coordsArr.length())
        for (i in 0 until coordsArr.length()) {
            val pair = coordsArr.optJSONArray(i) ?: continue
            if (pair.length() < 2) continue
            val lon = pair.optDouble(0, Double.NaN)
            val lat = pair.optDouble(1, Double.NaN)
            if (lat.isFinite() && lon.isFinite()) {
                polyline.add(GeoPoint(lat, lon))
            }
        }
        if (polyline.size < 2) return@runCatching null

        val props = feature.optJSONObject("properties")
        val rawDist = props?.optString("track-length")?.toDoubleOrNull()
        val rawDur = props?.optString("total-time")?.toDoubleOrNull()

        var computedDistM = 0.0
        for (i in 0 until polyline.size - 1) {
            computedDistM += haversineMeters(polyline[i], polyline[i + 1])
        }
        val totalDistance = if (rawDist != null && rawDist.isFinite() && rawDist > 0.0) {
            rawDist
        } else {
            computedDistM
        }
        val totalDuration = if (rawDur != null && rawDur.isFinite() && rawDur > 0.0) {
            rawDur
        } else {
            (totalDistance / 11.1).coerceAtLeast(30.0) // ~40 km/h urban/mixed fallback estimate
        }
        val avgSpeedMps = if (totalDuration > 0.0) (totalDistance / totalDuration).coerceAtLeast(1.0) else 11.1

        val steps = ArrayList<RouteStep>()
        val voiceHints = props?.optJSONArray("voicehints")
        if (voiceHints != null && voiceHints.length() > 0) {
            val parsedHints = ArrayList<Triple<Int, Int, Int>>() // (coordIdx, cmd, exit)
            for (i in 0 until voiceHints.length()) {
                val hint = voiceHints.optJSONArray(i) ?: continue
                if (hint.length() < 2) continue
                val idx = hint.optInt(0, -1)
                val cmd = hint.optInt(1, 0)
                val exit = if (hint.length() >= 4) hint.optInt(3, 0) else 0
                if (idx in polyline.indices) {
                    parsedHints.add(Triple(idx, cmd, exit))
                }
            }
            if (parsedHints.isNotEmpty()) {
                // Ensure a DEPART step at the start.
                if (parsedHints.first().first > 0) {
                    val firstHintDist = polylineDistanceBetween(polyline, 0, parsedHints.first().first)
                    steps.add(
                        RouteStep(
                            instruction = "Start driving",
                            roadName = "",
                            distanceMeters = firstHintDist,
                            durationSeconds = firstHintDist / avgSpeedMps,
                            maneuver = ManeuverType.DEPART,
                            location = polyline.first(),
                        ),
                    )
                }
                for (h in parsedHints.indices) {
                    val (idx, cmd, exit) = parsedHints[h]
                    val nextIdx = parsedHints.getOrNull(h + 1)?.first ?: polyline.lastIndex
                    val segDist = polylineDistanceBetween(polyline, idx, nextIdx)
                    val mv = mapBrouterVoiceHint(cmd)
                    steps.add(
                        RouteStep(
                            instruction = buildBrouterInstruction(cmd, exit),
                            roadName = "",
                            distanceMeters = segDist,
                            durationSeconds = segDist / avgSpeedMps,
                            maneuver = mv,
                            location = polyline[idx],
                        ),
                    )
                }
            }
        }

        // Fallback to clean depart / geometric turns / arrive if voicehints are absent.
        if (steps.isEmpty()) {
            steps.add(
                RouteStep(
                    instruction = "Start driving",
                    roadName = "",
                    distanceMeters = totalDistance,
                    durationSeconds = totalDuration,
                    maneuver = ManeuverType.DEPART,
                    location = polyline.first(),
                ),
            )
            steps.addAll(buildGeometricTurnSteps(polyline, avgSpeedMps))
        }

        if (steps.lastOrNull()?.maneuver != ManeuverType.ARRIVE) {
            steps.add(
                RouteStep(
                    instruction = "Arrive at ${destinationName.trim().ifBlank { "destination" }}",
                    roadName = "",
                    distanceMeters = 0.0,
                    durationSeconds = 0.0,
                    maneuver = ManeuverType.ARRIVE,
                    location = polyline.last(),
                ),
            )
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

    fun mapBrouterVoiceHint(cmd: Int): ManeuverType = when (cmd) {
        2 -> ManeuverType.TURN_LEFT
        3, 8 -> ManeuverType.SLIGHT_LEFT
        4 -> ManeuverType.SHARP_LEFT
        5 -> ManeuverType.TURN_RIGHT
        6, 9 -> ManeuverType.SLIGHT_RIGHT
        7 -> ManeuverType.SHARP_RIGHT
        10, 11, 15 -> ManeuverType.UTURN
        13, 14 -> ManeuverType.ROUNDABOUT
        100 -> ManeuverType.ARRIVE
        else -> ManeuverType.STRAIGHT
    }

    private fun buildBrouterInstruction(cmd: Int, exit: Int): String = when (cmd) {
        2 -> "Turn left"
        3 -> "Slight left"
        4 -> "Sharp left"
        5 -> "Turn right"
        6 -> "Slight right"
        7 -> "Sharp right"
        8 -> "Keep left"
        9 -> "Keep right"
        10, 11, 15 -> "Make a U-turn"
        13, 14 -> if (exit > 0) "Take exit $exit at the roundabout" else "Enter the roundabout"
        100 -> "Arrive at destination"
        else -> "Continue straight"
    }

    private fun polylineDistanceBetween(polyline: List<GeoPoint>, startIdx: Int, endIdx: Int): Double {
        if (polyline.size < 2 || endIdx <= startIdx) return 0.0
        val lo = startIdx.coerceIn(0, polyline.lastIndex)
        val hi = endIdx.coerceIn(lo, polyline.lastIndex)
        var sum = 0.0
        for (i in lo until hi) {
            sum += haversineMeters(polyline[i], polyline[i + 1])
        }
        return sum
    }

    private fun buildGeometricTurnSteps(polyline: List<GeoPoint>, avgSpeedMps: Double): List<RouteStep> {
        if (polyline.size < 3) return emptyList()
        val turns = ArrayList<RouteStep>()
        var lastTurnIdx = 0
        for (i in 1 until polyline.lastIndex) {
            val prev = polyline[(i - 1).coerceAtLeast(0)]
            val curr = polyline[i]
            val next = polyline[i + 1]
            if (haversineMeters(polyline[lastTurnIdx], curr) < 90.0) continue
            if (haversineMeters(prev, curr) < 12.0 || haversineMeters(curr, next) < 12.0) continue
            val inBearing = bearingDegrees(prev, curr)
            val outBearing = bearingDegrees(curr, next)
            val delta = shortestAngleTarget(inBearing, outBearing) - inBearing
            val absDelta = abs(delta)
            if (absDelta < 38f) continue
            val (mv, label) = when {
                absDelta >= 140f -> ManeuverType.UTURN to "Make a U-turn"
                delta <= -110f -> ManeuverType.SHARP_LEFT to "Sharp left"
                delta <= -55f -> ManeuverType.TURN_LEFT to "Turn left"
                delta < 0f -> ManeuverType.SLIGHT_LEFT to "Slight left"
                delta >= 110f -> ManeuverType.SHARP_RIGHT to "Sharp right"
                delta >= 55f -> ManeuverType.TURN_RIGHT to "Turn right"
                else -> ManeuverType.SLIGHT_RIGHT to "Slight right"
            }
            val segDist = polylineDistanceBetween(polyline, lastTurnIdx, i)
            turns.add(
                RouteStep(
                    instruction = label,
                    roadName = "",
                    distanceMeters = segDist,
                    durationSeconds = segDist / avgSpeedMps,
                    maneuver = mv,
                    location = curr,
                ),
            )
            lastTurnIdx = i
            if (turns.size >= 40) break
        }
        return turns
    }

    /**
     * Converts a raw Java network exception reason into a short, user-readable label
     * (never blaming VPN blindly when DNS, TLS, timeout, or connection reset happened).
     */
    fun summarizeNetworkError(reason: String?): String {
        val raw = reason?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        val lower = raw.lowercase(Locale.US)
        return when {
            lower.contains("unknownhost") -> "DNS lookup failed"
            lower.contains("sockettimeout") || lower.contains("timeout") -> "Timed out"
            lower.contains("ssl") || lower.contains("cert") || lower.contains("handshake") -> "SSL/TLS error"
            lower.contains("connectexception") || lower.contains("econnrefused") -> "Connection refused"
            lower.contains("reset") || lower.contains("eofexception") || lower.contains("broken pipe") -> "Connection reset"
            lower.contains("network is unreachable") || lower.contains("enetunreach") -> "Network unreachable"
            else -> raw.substringBefore(':').take(32)
        }
    }

    /**
     * Extracts a semantic "no route" signal from OSRM, Valhalla, or BRouter error responses so the
     * UI can tell the driver there is no drivable path instead of blaming internet connectivity.
     */
    fun isNoRouteResponse(json: String?): Boolean {
        if (json.isNullOrBlank()) return false
        val trimmed = json.trim()
        if (trimmed.contains("target island", ignoreCase = true) ||
            trimmed.contains("not mapped", ignoreCase = true) ||
            trimmed.contains("no route", ignoreCase = true) ||
            trimmed.contains("from-position not mapped", ignoreCase = true) ||
            trimmed.contains("to-position not mapped", ignoreCase = true)
        ) {
            return true
        }
        return runCatching {
            val obj = JSONObject(trimmed)
            val osrmCode = obj.optString("code")
            if (osrmCode.equals("NoRoute", ignoreCase = true) ||
                osrmCode.equals("NoSegment", ignoreCase = true)
            ) {
                return@runCatching true
            }
            val valhallaErr = obj.optInt("error_code", -1)
            valhallaErr == 442 || valhallaErr == 171
        }.getOrDefault(false)
    }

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

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    /**
     * Strictly monotonic dark-mode remapper for standard OpenStreetMap tiles:
     * - Dark labels/icons (#000000–#444444) -> crisp bright off-white text
     * - Road casings (#A5A5A5–#C6C6C6) -> clearly visible slate-gray street borders
     * - Buildings (#D9D0C9) -> subtle elevated dark blocks
     * - Off-white land (#F2EFE9) -> calm deep slate (#1F252E)
     * - White road fills & text halos (#FFFFFF) -> sleek dark asphalt/halos (#11151C)
     *   (eliminates the jagged black outline/trench carved around dark letters on white roads!)
     * - Water, parks, and warm highways keep natural dark-mode blue, emerald, and amber tones.
     */
    fun transformOsmDarkTilePixel(argb: Int): Int {
        val a = argb ushr 24
        if (a == 0) return argb
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        val rf = r.toFloat()
        val gf = g.toFloat()
        val bf = b.toFloat()

        val lum = (r * 3 + g * 4 + b) / 8f

        // 1) Strictly monotonic neutral curve (never dips dark and jumps back bright at lum 240..255).
        // Ensures dark street names printed on white roads smoothly transition: bright letter ->
        // mid-gray anti-aliased edge -> sleek dark asphalt, with zero black halo ringing.
        val nR: Float
        val nG: Float
        val nB: Float
        when {
            lum < 85f -> {
                val t = lum / 85f
                nR = lerp(232f, 155f, t)
                nG = lerp(236f, 162f, t)
                nB = lerp(242f, 174f, t)
            }
            lum < 165f -> {
                val t = (lum - 85f) / 80f
                nR = lerp(155f, 88f, t)
                nG = lerp(162f, 96f, t)
                nB = lerp(174f, 109f, t)
            }
            lum < 210f -> {
                val t = (lum - 165f) / 45f
                nR = lerp(88f, 50f, t)
                nG = lerp(96f, 57f, t)
                nB = lerp(109f, 67f, t)
            }
            lum < 240f -> {
                val t = (lum - 210f) / 30f
                nR = lerp(50f, 31f, t)
                nG = lerp(57f, 37f, t)
                nB = lerp(67f, 46f, t)
            }
            else -> {
                val t = ((lum - 240f) / 15f).coerceIn(0f, 1f)
                nR = lerp(31f, 17f, t)
                nG = lerp(37f, 21f, t)
                nB = lerp(46f, 28f, t)
            }
        }

        // 2) Smooth, wider hue feathering so water, park, and highway casings never stipple.
        val wWater = smoothstep(4f, 24f, bf - rf) * smoothstep(2f, 16f, gf - rf)
        val waterTextT = smoothstep(60f, 195f, lum) // 0 = dark blue river label, 1 = light blue water fill
        val wR = lerp(126f, 18f, waterTextT)
        val wG = lerp(186f, 52f, waterTextT)
        val wB = lerp(232f, 92f, waterTextT)

        val wPark = smoothstep(4f, 24f, gf - rf) * smoothstep(4f, 24f, gf - bf)
        val parkTextT = smoothstep(55f, 190f, lum) // 0 = dark green park label, 1 = light green park fill
        val pR = lerp(104f, 20f, parkTextT)
        val pG = lerp(176f, 46f, parkTextT)
        val pB = lerp(130f, 33f, parkTextT)

        // Calm night-map amber/copper highway hues (avoids glaring neon orange-yellow confetti).
        val wWarm = smoothstep(8f, 44f, rf - bf) * smoothstep(105f, 175f, lum)
        val warmScale = ((lum - 95f) / 150f).coerceIn(0.28f, 0.82f)
        val hR = (rf * 0.64f + 26f) * warmScale
        val hG = (gf * 0.46f + 16f) * warmScale
        val hB = (bf * 0.34f + 10f) * warmScale

        // Blend sequentially from neutral base into water, park, and warm highway hues.
        var outR = lerp(nR, wR, wWater)
        var outG = lerp(nG, wG, wWater)
        var outB = lerp(nB, wB, wWater)

        outR = lerp(outR, pR, wPark)
        outG = lerp(outG, pG, wPark)
        outB = lerp(outB, pB, wPark)

        outR = lerp(outR, hR, wWarm)
        outG = lerp(outG, hG, wWarm)
        outB = lerp(outB, hB, wWarm)

        val ri = outR.roundToInt().coerceIn(0, 255)
        val gi = outG.roundToInt().coerceIn(0, 255)
        val bi = outB.roundToInt().coerceIn(0, 255)
        return (a shl 24) or (ri shl 16) or (gi shl 8) or bi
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

    /**
     * Linearly interpolates between [from] and [to] along the shortest longitude arc
     * (safe across the ±180° antimeridian) for smooth GPS puck and camera motion.
     */
    fun interpolateGeoPoint(from: GeoPoint, to: GeoPoint, fraction: Float): GeoPoint {
        val t = fraction.coerceIn(0f, 1f).toDouble()
        val dLon = wrapLon(to.lon - from.lon)
        return GeoPoint(
            lat = from.lat + (to.lat - from.lat) * t,
            lon = wrapLon(from.lon + dLon * t),
        )
    }

    /**
     * Shortest distance in meters from [point] to any segment of [polyline].
     * Uses a local equirectangular approximation, accurate within centimeters for routing thresholds.
     */
    fun distanceToPolylineMeters(point: GeoPoint, polyline: List<GeoPoint>): Double {
        if (polyline.isEmpty()) return Double.POSITIVE_INFINITY
        if (polyline.size == 1) return haversineMeters(point, polyline[0])
        val cosLat = cos(Math.toRadians(point.lat)).coerceAtLeast(0.01)
        val degToM = EARTH_RADIUS_M * PI / 180.0
        var best = Double.POSITIVE_INFINITY
        for (i in 0 until polyline.size - 1) {
            val a = polyline[i]
            val b = polyline[i + 1]
            val ax = (a.lon - point.lon) * cosLat * degToM
            val ay = (a.lat - point.lat) * degToM
            val bx = (b.lon - point.lon) * cosLat * degToM
            val by = (b.lat - point.lat) * degToM
            val dx = bx - ax
            val dy = by - ay
            val lenSq = dx * dx + dy * dy
            val t = if (lenSq <= 1e-9) 0.0 else (-(ax * dx + ay * dy) / lenSq).coerceIn(0.0, 1.0)
            val px = ax + t * dx
            val py = ay + t * dy
            val dist = sqrt(px * px + py * py)
            if (dist < best) best = dist
        }
        return best
    }

    /**
     * Formats wall-clock arrival time (e.g., "14:35" or "2:35 PM") from remaining seconds.
     */
    fun formatArrivalClock(
        remainingSeconds: Double,
        nowMs: Long = System.currentTimeMillis(),
        use24HourClock: Boolean = false,
    ): String {
        val safeMs = remainingSeconds.takeIf { it.isFinite() && it >= 0.0 }?.toLong()?.times(1_000L) ?: 0L
        val arrival = java.util.Date(nowMs + safeMs)
        val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
        return java.text.SimpleDateFormat(pattern, Locale.getDefault()).format(arrival)
    }

    /**
     * Computes recommended Driving Mode zoom with hysteresis so speed fluctuations near a threshold
     * do not cause jarring back-and-forth zoom jumps.
     */
    fun recommendedDrivingZoom(speedKmh: Int, currentZoom: Int): Int = when {
        speedKmh >= 90 -> 15
        speedKmh >= 80 && currentZoom <= 15 -> 15
        speedKmh >= 52 -> 16
        speedKmh >= 42 && currentZoom <= 16 -> 16
        speedKmh <= 38 -> 17
        else -> currentZoom.coerceIn(15, 17)
    }

    /**
     * Lists bounded OSM tile coordinates (zoom, x, y) covering [radiusKm] around [center]
     * for lightweight offline map tile pre-caching (respects a strict tile cap).
     */
    fun estimateAreaTileCoords(
        center: GeoPoint,
        radiusKm: Int,
        zooms: IntRange = 12..14,
        maxTiles: Int = 96,
    ): List<Triple<Int, Int, Int>> {
        val clampedRadiusKm = radiusKm.coerceIn(1, 20)
        val latDelta = clampedRadiusKm / 111.32
        val cosLat = cos(Math.toRadians(clampLat(center.lat))).coerceAtLeast(0.1)
        val lonDelta = clampedRadiusKm / (111.32 * cosLat)
        val minLat = clampLat(center.lat - latDelta)
        val maxLat = clampLat(center.lat + latDelta)
        val minLon = center.lon - lonDelta
        val maxLon = center.lon + lonDelta

        val result = ArrayList<Triple<Int, Int, Int>>()
        for (z in zooms) {
            val minTx = computeTileIndex(lonToWorldX(minLon, z))
            val maxTx = computeTileIndex(lonToWorldX(maxLon, z))
            val minTy = computeTileIndex(latToWorldY(maxLat, z))
            val maxTy = computeTileIndex(latToWorldY(minLat, z))
            for (ty in minTy..maxTy) {
                if (!isValidTileY(ty, z)) continue
                for (tx in minTx..maxTx) {
                    if (result.size >= maxTiles) return result
                    result.add(Triple(z, wrapTileX(tx, z), ty))
                }
            }
        }
        return result
    }

    /**
     * Sub-rectangle of a lower-zoom ancestor tile that maps directly onto a higher-zoom tile slot.
     */
    data class TileAncestorCrop(
        val zoom: Int,
        val x: Int,
        val y: Int,
        val srcLeftFraction: Float,
        val srcTopFraction: Float,
        val srcSizeFraction: Float,
    )

    /**
     * Higher-zoom child tile occupying a fractional quadrant of a lower-zoom parent tile slot.
     */
    data class TileChildCoord(
        val zoom: Int,
        val x: Int,
        val y: Int,
        val dx: Int,
        val dy: Int,
        val gridSpan: Int,
    )

    /**
     * Computes the ancestor tile and normalized source crop covering `(targetZoom, targetX, targetY)`
     * at [levelsUp] zoom levels higher (smaller zoom number), or null if out of range.
     */
    fun computeAncestorTileCrop(
        targetZoom: Int,
        targetX: Int,
        targetY: Int,
        levelsUp: Int,
    ): TileAncestorCrop? {
        if (levelsUp <= 0) return null
        val parentZ = targetZoom - levelsUp
        if (parentZ < MIN_ZOOM || !isValidTileY(targetY, targetZoom)) return null
        val wrappedTargetX = wrapTileX(targetX, targetZoom)
        val scale = 1 shl levelsUp
        val parentX = wrapTileX(wrappedTargetX shr levelsUp, parentZ)
        val parentY = targetY shr levelsUp
        if (!isValidTileY(parentY, parentZ)) return null
        val mask = scale - 1
        val frac = 1f / scale.toFloat()
        return TileAncestorCrop(
            zoom = parentZ,
            x = parentX,
            y = parentY,
            srcLeftFraction = (wrappedTargetX and mask) * frac,
            srcTopFraction = (targetY and mask) * frac,
            srcSizeFraction = frac,
        )
    }

    /**
     * Lists the child tiles covering `(targetZoom, targetX, targetY)` at [levelsDown] zoom levels
     * deeper (larger zoom number) so zooming out stays populated with cached high-detail tiles.
     */
    fun computeChildTileCoords(
        targetZoom: Int,
        targetX: Int,
        targetY: Int,
        levelsDown: Int = 1,
    ): List<TileChildCoord> {
        if (levelsDown !in 1..2) return emptyList()
        val childZ = targetZoom + levelsDown
        if (childZ > MAX_ZOOM || !isValidTileY(targetY, targetZoom)) return emptyList()
        val wrappedTargetX = wrapTileX(targetX, targetZoom)
        val span = 1 shl levelsDown
        val baseX = wrappedTargetX * span
        val baseY = targetY * span
        val out = ArrayList<TileChildCoord>(span * span)
        for (dy in 0 until span) {
            val cy = baseY + dy
            if (!isValidTileY(cy, childZ)) continue
            for (dx in 0 until span) {
                out.add(
                    TileChildCoord(
                        zoom = childZ,
                        x = wrapTileX(baseX + dx, childZ),
                        y = cy,
                        dx = dx,
                        dy = dy,
                        gridSpan = span,
                    ),
                )
            }
        }
        return out
    }
}
