package com.example.navigation

import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object NeshanRoutingMath {

    private const val EARTH_RADIUS_METERS = 6_371_000.0
    const val ARRIVAL_THRESHOLD_METERS = 35.0
    const val STEP_ADVANCE_THRESHOLD_METERS = 25.0
    const val OFF_ROUTE_THRESHOLD_METERS = 75.0

    /**
     * Decodes a Google-encoded polyline string (precision 5 for Neshan Direction API).
     * Safely terminates if the input is truncated or malformed.
     */
    fun decodePolyline(encoded: String, precision: Int = 5): List<GeoPoint> {
        if (encoded.isEmpty()) return emptyList()
        val factor = 10.0.pow(precision)
        val result = ArrayList<GeoPoint>(encoded.length / 4)
        var index = 0
        var lat = 0
        var lng = 0
        val length = encoded.length

        while (index < length) {
            val deltaLat = decodeNextComponent(encoded, index) ?: break
            lat += deltaLat.first
            index = deltaLat.second

            val deltaLng = decodeNextComponent(encoded, index) ?: break
            lng += deltaLng.first
            index = deltaLng.second

            result.add(GeoPoint(latitude = lat / factor, longitude = lng / factor))
        }
        return result
    }

    private fun decodeNextComponent(encoded: String, startIndex: Int): Pair<Int, Int>? {
        var index = startIndex
        var shift = 0
        var result = 0
        while (index < encoded.length) {
            val byte = encoded[index++].code - 63
            if (byte < 0) return null
            result = result or ((byte and 0x1F) shl shift)
            shift += 5
            if (byte < 0x20) {
                val delta = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
                return delta to index
            }
            if (shift > 30) return null
        }
        return null
    }

    fun haversineMeters(a: GeoPoint, b: GeoPoint): Double =
        haversineMeters(a.latitude, a.longitude, b.latitude, b.longitude)

    fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val sinLat = sin(dLat / 2.0)
        val sinLng = sin(dLng / 2.0)
        val h = sinLat * sinLat + cos(rLat1) * cos(rLat2) * sinLng * sinLng
        val clamped = h.coerceIn(0.0, 1.0)
        return 2.0 * EARTH_RADIUS_METERS * atan2(sqrt(clamped), sqrt(1.0 - clamped))
    }

    fun distanceToPolylineMeters(point: GeoPoint, polyline: List<GeoPoint>): Double {
        if (polyline.isEmpty()) return Double.MAX_VALUE
        if (polyline.size == 1) return haversineMeters(point, polyline[0])
        var minDist = Double.MAX_VALUE
        for (i in 0 until polyline.lastIndex) {
            val (dist, _) = projectOntoSegment(point, polyline[i], polyline[i + 1])
            if (dist < minDist) minDist = dist
        }
        return minDist
    }

    fun initialProgress(route: NavigationRoute): RouteProgress {
        val steps = route.steps
        val upcomingIdx = if (steps.size >= 2) 1 else 0
        val nextDist = steps.firstOrNull()?.distanceMeters ?: route.totalDistanceMeters
        return RouteProgress(
            activeSegmentIndex = 0,
            upcomingStepIndex = upcomingIdx.coerceAtMost((steps.lastIndex).coerceAtLeast(0)),
            distanceToNextManeuverMeters = nextDist.coerceAtLeast(0.0),
            remainingDistanceMeters = route.totalDistanceMeters.coerceAtLeast(0.0),
            remainingDurationSeconds = route.totalDurationSeconds.coerceAtLeast(0.0),
            distanceFromRouteMeters = 0.0,
            hasArrived = false,
        )
    }

    fun computeProgress(
        route: NavigationRoute,
        currentLocation: GeoPoint,
        previousSegmentIndex: Int,
    ): RouteProgress {
        val destination = route.destination.location
        val distToDest = haversineMeters(currentLocation, destination)
        val steps = route.steps

        if (steps.isEmpty()) {
            val arrived = distToDest <= ARRIVAL_THRESHOLD_METERS
            return RouteProgress(
                activeSegmentIndex = 0,
                upcomingStepIndex = 0,
                distanceToNextManeuverMeters = if (arrived) 0.0 else distToDest,
                remainingDistanceMeters = if (arrived) 0.0 else distToDest,
                remainingDurationSeconds = if (arrived) 0.0 else route.totalDurationSeconds,
                distanceFromRouteMeters = distanceToPolylineMeters(currentLocation, route.points),
                hasArrived = arrived,
            )
        }

        val lastIndex = steps.lastIndex
        val startSearch = previousSegmentIndex.coerceIn(0, lastIndex)
        var bestIndex = startSearch
        var bestDist = Double.MAX_VALUE

        for (i in startSearch..lastIndex) {
            val step = steps[i]
            val dist = if (step.points.isNotEmpty()) {
                distanceToPolylineMeters(currentLocation, step.points)
            } else {
                haversineMeters(currentLocation, step.startLocation)
            }
            if (dist < bestDist - 1.0) {
                bestDist = dist
                bestIndex = i
            }
        }

        // Advance smoothly once the driver reaches the upcoming maneuver point
        while (bestIndex + 1 < lastIndex) {
            val nextStart = steps[bestIndex + 1].startLocation
            if (haversineMeters(currentLocation, nextStart) <= STEP_ADVANCE_THRESHOLD_METERS) {
                bestIndex++
            } else {
                break
            }
        }

        val lastRoutePoint = route.points.lastOrNull() ?: destination
        val effectiveDestDist = minOf(distToDest, haversineMeters(currentLocation, lastRoutePoint))
        val arrived = effectiveDestDist <= ARRIVAL_THRESHOLD_METERS
        if (arrived) {
            return RouteProgress(
                activeSegmentIndex = lastIndex,
                upcomingStepIndex = lastIndex,
                distanceToNextManeuverMeters = 0.0,
                remainingDistanceMeters = 0.0,
                remainingDurationSeconds = 0.0,
                distanceFromRouteMeters = effectiveDestDist,
                hasArrived = true,
            )
        }

        val activeStep = steps[bestIndex]
        val upcomingIndex = (bestIndex + 1).coerceAtMost(lastIndex)
        val distanceToNext = remainingDistanceAlongStep(
            point = currentLocation,
            step = activeStep,
            fallbackTarget = if (upcomingIndex != bestIndex) {
                steps[upcomingIndex].startLocation
            } else {
                destination
            },
        )

        var tailDistance = 0.0
        var tailDuration = 0.0
        for (j in (bestIndex + 1)..lastIndex) {
            tailDistance += steps[j].distanceMeters.coerceAtLeast(0.0)
            tailDuration += steps[j].durationSeconds.coerceAtLeast(0.0)
        }

        val activeFraction = if (activeStep.distanceMeters > 1.0) {
            (distanceToNext / activeStep.distanceMeters).coerceIn(0.0, 1.0)
        } else {
            0.0
        }
        val activeRemainingDuration = activeStep.durationSeconds.coerceAtLeast(0.0) * activeFraction

        return RouteProgress(
            activeSegmentIndex = bestIndex,
            upcomingStepIndex = upcomingIndex,
            distanceToNextManeuverMeters = distanceToNext,
            remainingDistanceMeters = distanceToNext + tailDistance,
            remainingDurationSeconds = activeRemainingDuration + tailDuration,
            distanceFromRouteMeters = distanceToPolylineMeters(currentLocation, route.points),
            hasArrived = false,
        )
    }

    fun isOffRoute(progress: RouteProgress): Boolean =
        !progress.hasArrived && progress.distanceFromRouteMeters > OFF_ROUTE_THRESHOLD_METERS

    fun parseManeuver(type: String, modifier: String): ManeuverKind {
        val normType = type.trim().lowercase(Locale.ROOT).replace('_', ' ').replace('-', ' ')
        val normMod = modifier.trim().lowercase(Locale.ROOT).replace('_', ' ').replace('-', ' ')
        return when {
            normType == "arrive" -> ManeuverKind.ARRIVE
            normType == "depart" -> ManeuverKind.DEPART
            normType.contains("roundabout") || normType.contains("rotary") -> ManeuverKind.ROUNDABOUT
            normType == "fork" && normMod.contains("left") -> ManeuverKind.FORK_LEFT
            normType == "fork" && normMod.contains("right") -> ManeuverKind.FORK_RIGHT
            normType == "merge" -> ManeuverKind.MERGE
            normMod.contains("uturn") || normMod == "u turn" -> ManeuverKind.UTURN
            normMod.contains("sharp right") -> ManeuverKind.SHARP_RIGHT
            normMod.contains("sharp left") -> ManeuverKind.SHARP_LEFT
            normMod.contains("slight right") -> ManeuverKind.SLIGHT_RIGHT
            normMod.contains("slight left") -> ManeuverKind.SLIGHT_LEFT
            normMod.contains("right") || normType == "right" -> ManeuverKind.TURN_RIGHT
            normMod.contains("left") || normType == "left" -> ManeuverKind.TURN_LEFT
            else -> ManeuverKind.STRAIGHT
        }
    }

    private fun remainingDistanceAlongStep(
        point: GeoPoint,
        step: RouteStep,
        fallbackTarget: GeoPoint,
    ): Double {
        val pts = step.points
        if (pts.size < 2) {
            return haversineMeters(point, fallbackTarget)
        }
        var bestSeg = 0
        var bestDist = Double.MAX_VALUE
        var bestT = 0.0
        for (i in 0 until pts.lastIndex) {
            val (dist, t) = projectOntoSegment(point, pts[i], pts[i + 1])
            if (dist < bestDist) {
                bestDist = dist
                bestSeg = i
                bestT = t
            }
        }
        var remaining = (1.0 - bestT) * haversineMeters(pts[bestSeg], pts[bestSeg + 1])
        for (i in (bestSeg + 1) until pts.lastIndex) {
            remaining += haversineMeters(pts[i], pts[i + 1])
        }
        return remaining.coerceAtLeast(0.0)
    }

    /**
     * Local equirectangular projection onto segment [start, end].
     * Returns (perpendicular distance in meters, clamped interpolation factor t in [0, 1]).
     */
    private fun projectOntoSegment(
        point: GeoPoint,
        start: GeoPoint,
        end: GeoPoint,
    ): Pair<Double, Double> {
        val refLatRad = Math.toRadians((start.latitude + end.latitude) * 0.5)
        val metersPerDegLat = EARTH_RADIUS_METERS * (PI / 180.0)
        val metersPerDegLng = metersPerDegLat * cos(refLatRad).coerceAtLeast(1e-6)

        val ax = (start.longitude - point.longitude) * metersPerDegLng
        val ay = (start.latitude - point.latitude) * metersPerDegLat
        val bx = (end.longitude - point.longitude) * metersPerDegLng
        val by = (end.latitude - point.latitude) * metersPerDegLat

        val dx = bx - ax
        val dy = by - ay
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-9) {
            return hypot(ax, ay) to 0.0
        }
        val t = (-(ax * dx + ay * dy) / lenSq).coerceIn(0.0, 1.0)
        val projX = ax + t * dx
        val projY = ay + t * dy
        return hypot(projX, projY) to t
    }
}
