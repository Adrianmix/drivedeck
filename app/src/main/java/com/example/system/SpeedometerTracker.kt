package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.ActiveTrip
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

enum class GpsStatus {
    ACTIVE,
    SEARCHING,
    PERMISSION_DENIED,
    PROVIDER_DISABLED,
}

enum class SpeedLimitAlert {
    NONE,
    APPROACHING,
    EXCEEDED,
}

data class TripStats(
    val distanceMeters: Double = 0.0,
    val durationMs: Long = 0L,
    val maxSpeedKmh: Int = 0,
    val maxSpeedMph: Int = 0,
)

data class CompletedTripSnapshot(
    val trip: ActiveTrip,
    val distanceMeters: Double,
    val durationMs: Long,
    val maxSpeedKmh: Int,
    val avgSpeedKmh: Int,
    val odometerMeters: Double,
    val endedAtMs: Long,
)

data class LocationSpeedState(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val bearing: Float = 0f,
    val hasBearing: Boolean = false,
    val altitudeMeters: Double? = null,
    val speedMetersPerSecond: Float = 0f,
    val speedKmh: Int = 0,
    val speedMph: Int = 0,
    val maxSpeedKmh: Int = 0,
    val maxSpeedMph: Int = 0,
    val tripDistanceMeters: Double = 0.0,
    val tripDurationMs: Long = 0L,
    val activeTrip: ActiveTrip = ActiveTrip.TRIP_A,
    val odometerMeters: Double = 0.0,
    val tripA: TripStats = TripStats(),
    val tripB: TripStats = TripStats(),
    val isMoving: Boolean = false,
    val hasFix: Boolean = false,
    val gpsStatus: GpsStatus = GpsStatus.SEARCHING,
    val locationProvider: String = "",
    val locationAccuracyMeters: Float? = null,
)

class SpeedometerTracker(context: Context) {

    private val appContext = context.applicationContext
    private val locationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(appContext)

    private val _state = MutableStateFlow(LocationSpeedState())
    val state: StateFlow<LocationSpeedState> = _state.asStateFlow()

    private var isTracking = false
    private var isDesiredTracking = false
    private var usingFused = false
    private var isHydrated = false
    private var lastTripLocation: Location? = null
    private var lastUpdateTimestampMs: Long = 0L
    private var lastAcceptedLocation: Location? = null
    private var lastAcceptedIsLive: Boolean = false

    private val fusedCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            if (!isDesiredTracking) return
            val locations = result.locations
            if (locations.isNotEmpty()) {
                for (loc in locations) {
                    handleLocationUpdate(loc, isLiveUpdate = true)
                }
            } else {
                result.lastLocation?.let { handleLocationUpdate(it, isLiveUpdate = true) }
            }
        }
    }

    private val legacyListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (!isDesiredTracking) return
            handleLocationUpdate(location, isLiveUpdate = true)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) {
            if (!_state.value.hasFix) {
                _state.update { it.copy(gpsStatus = GpsStatus.SEARCHING) }
            }
        }

        override fun onProviderDisabled(provider: String) {
            if (provider == LocationManager.GPS_PROVIDER && !isAnyProviderEnabled()) {
                _state.update {
                    it.copy(
                        speedMetersPerSecond = 0f,
                        speedKmh = 0,
                        speedMph = 0,
                        isMoving = false,
                        gpsStatus = GpsStatus.PROVIDER_DISABLED,
                    )
                }
            }
        }
    }

    fun hydratePersistedStats(
        activeTrip: ActiveTrip,
        odometerMeters: Double,
        tripAMeters: Double,
        tripADurationMs: Long,
        tripAMaxKmh: Int,
        tripBMeters: Double,
        tripBDurationMs: Long,
        tripBMaxKmh: Int,
    ) {
        if (isHydrated) return
        isHydrated = true
        val restoredA = TripStats(
            distanceMeters = tripAMeters.coerceAtLeast(0.0),
            durationMs = tripADurationMs.coerceAtLeast(0L),
            maxSpeedKmh = tripAMaxKmh.coerceAtLeast(0),
            maxSpeedMph = kmhToMph(tripAMaxKmh),
        )
        val restoredB = TripStats(
            distanceMeters = tripBMeters.coerceAtLeast(0.0),
            durationMs = tripBDurationMs.coerceAtLeast(0L),
            maxSpeedKmh = tripBMaxKmh.coerceAtLeast(0),
            maxSpeedMph = kmhToMph(tripBMaxKmh),
        )
        _state.update { current ->
            val mergedA = TripStats(
                distanceMeters = restoredA.distanceMeters + current.tripA.distanceMeters,
                durationMs = restoredA.durationMs + current.tripA.durationMs,
                maxSpeedKmh = maxOf(restoredA.maxSpeedKmh, current.tripA.maxSpeedKmh),
                maxSpeedMph = maxOf(restoredA.maxSpeedMph, current.tripA.maxSpeedMph),
            )
            val mergedB = TripStats(
                distanceMeters = restoredB.distanceMeters + current.tripB.distanceMeters,
                durationMs = restoredB.durationMs + current.tripB.durationMs,
                maxSpeedKmh = maxOf(restoredB.maxSpeedKmh, current.tripB.maxSpeedKmh),
                maxSpeedMph = maxOf(restoredB.maxSpeedMph, current.tripB.maxSpeedMph),
            )
            val activeStats = if (activeTrip == ActiveTrip.TRIP_A) mergedA else mergedB
            current.copy(
                activeTrip = activeTrip,
                odometerMeters = odometerMeters.coerceAtLeast(0.0) + current.odometerMeters,
                tripA = mergedA,
                tripB = mergedB,
                tripDistanceMeters = activeStats.distanceMeters,
                tripDurationMs = activeStats.durationMs,
                maxSpeedKmh = activeStats.maxSpeedKmh,
                maxSpeedMph = activeStats.maxSpeedMph,
            )
        }
    }

    fun switchActiveTrip(trip: ActiveTrip) {
        _state.update { current ->
            if (current.activeTrip == trip) return@update current
            val stats = if (trip == ActiveTrip.TRIP_A) current.tripA else current.tripB
            current.copy(
                activeTrip = trip,
                tripDistanceMeters = stats.distanceMeters,
                tripDurationMs = stats.durationMs,
                maxSpeedKmh = stats.maxSpeedKmh,
                maxSpeedMph = stats.maxSpeedMph,
            )
        }
    }

    fun captureCurrentTripSnapshot(): CompletedTripSnapshot? {
        val current = _state.value
        val activeStats = if (current.activeTrip == ActiveTrip.TRIP_A) current.tripA else current.tripB
        if (activeStats.distanceMeters < MIN_SAVEABLE_TRIP_METERS) return null
        return CompletedTripSnapshot(
            trip = current.activeTrip,
            distanceMeters = activeStats.distanceMeters,
            durationMs = activeStats.durationMs,
            maxSpeedKmh = activeStats.maxSpeedKmh,
            avgSpeedKmh = computeAverageSpeedKmh(activeStats.distanceMeters, activeStats.durationMs),
            odometerMeters = current.odometerMeters,
            endedAtMs = System.currentTimeMillis(),
        )
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (!hasLocationPermission()) {
            stop()
            _state.update {
                it.copy(
                    speedMetersPerSecond = 0f,
                    speedKmh = 0,
                    speedMph = 0,
                    isMoving = false,
                    gpsStatus = GpsStatus.PERMISSION_DENIED,
                )
            }
            return
        }

        if (isTracking) return
        isDesiredTracking = true
        lastUpdateTimestampMs = 0L

        val initialStatus = if (isAnyProviderEnabled()) {
            if (_state.value.hasFix) GpsStatus.ACTIVE else GpsStatus.SEARCHING
        } else {
            GpsStatus.PROVIDER_DISABLED
        }
        _state.update { it.copy(gpsStatus = initialStatus) }

        val playServicesOk = runCatching {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(appContext) ==
                ConnectionResult.SUCCESS
        }.getOrDefault(false)

        if (playServicesOk) {
            startFusedTracking()
        } else {
            startLegacyTracking()
        }
    }

    fun stop() {
        isDesiredTracking = false
        if (!isTracking) {
            runCatching { fusedClient.removeLocationUpdates(fusedCallback) }
            runCatching { locationManager.removeUpdates(legacyListener) }
            return
        }
        isTracking = false
        lastUpdateTimestampMs = 0L
        if (usingFused) {
            runCatching { fusedClient.removeLocationUpdates(fusedCallback) }
        } else {
            runCatching { locationManager.removeUpdates(legacyListener) }
        }
        usingFused = false
    }

    @SuppressLint("MissingPermission")
    private fun startFusedTracking() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 500L)
            .setMinUpdateIntervalMillis(250L)
            .setMinUpdateDistanceMeters(0f)
            .setMaxUpdateDelayMillis(0L)
            .setWaitForAccurateLocation(false)
            .build()

        runCatching {
            fusedClient.lastLocation.addOnSuccessListener { cached ->
                if (cached != null && isDesiredTracking && !lastAcceptedIsLive) {
                    handleLocationUpdate(cached, isLiveUpdate = false)
                }
            }
            usingFused = true
            isTracking = true
            fusedClient.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper())
                .addOnFailureListener {
                    if (!isDesiredTracking) return@addOnFailureListener
                    runCatching { fusedClient.removeLocationUpdates(fusedCallback) }
                    usingFused = false
                    isTracking = false
                    startLegacyTracking()
                }
        }.onFailure {
            runCatching { fusedClient.removeLocationUpdates(fusedCallback) }
            usingFused = false
            isTracking = false
            if (isDesiredTracking) {
                startLegacyTracking()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLegacyTracking() {
        // Always clear any prior registration for this listener before re-subscribing.
        runCatching { locationManager.removeUpdates(legacyListener) }
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        var registeredAny = false
        for (provider in providers) {
            val enabled = runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
            if (!enabled) continue
            runCatching {
                locationManager.getLastKnownLocation(provider)?.let { cached ->
                    if (!lastAcceptedIsLive) {
                        handleLocationUpdate(cached, isLiveUpdate = false)
                    }
                }
            }
            val ok = runCatching {
                locationManager.requestLocationUpdates(
                    provider,
                    500L,
                    0f,
                    legacyListener,
                    Looper.getMainLooper(),
                )
                true
            }.getOrDefault(false)
            if (ok) registeredAny = true
        }
        usingFused = false
        isTracking = registeredAny
    }

    private fun isAnyProviderEnabled(): Boolean = runCatching {
        locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)

    fun resetTrip(): CompletedTripSnapshot? {
        val snapshot = captureCurrentTripSnapshot()
        lastTripLocation = null
        _state.update { current ->
            val resetStats = TripStats(
                distanceMeters = 0.0,
                durationMs = 0L,
                maxSpeedKmh = current.speedKmh,
                maxSpeedMph = current.speedMph,
            )
            val newA = if (current.activeTrip == ActiveTrip.TRIP_A) resetStats else current.tripA
            val newB = if (current.activeTrip == ActiveTrip.TRIP_B) resetStats else current.tripB
            current.copy(
                tripA = newA,
                tripB = newB,
                tripDistanceMeters = 0.0,
                tripDurationMs = 0L,
                maxSpeedKmh = current.speedKmh,
                maxSpeedMph = current.speedMph,
            )
        }
        return snapshot
    }

    private fun handleLocationUpdate(location: Location, isLiveUpdate: Boolean) {
        val prevAccepted = lastAcceptedLocation
        val accept = shouldAcceptLocationFix(
            newLat = location.latitude,
            newLon = location.longitude,
            newProvider = location.provider,
            newHasAccuracy = location.hasAccuracy(),
            newAccuracyMeters = location.accuracy,
            newElapsedNanos = location.elapsedRealtimeNanos,
            newTimeMs = location.time,
            newIsLive = isLiveUpdate,
            prevProvider = prevAccepted?.provider,
            prevHasAccuracy = prevAccepted?.hasAccuracy() == true,
            prevAccuracyMeters = prevAccepted?.accuracy ?: Float.MAX_VALUE,
            prevElapsedNanos = prevAccepted?.elapsedRealtimeNanos ?: 0L,
            prevTimeMs = prevAccepted?.time ?: 0L,
            prevIsLive = lastAcceptedIsLive,
        )
        if (!accept) return

        lastAcceptedLocation = location
        if (isLiveUpdate) {
            lastAcceptedIsLive = true
        }

        val rawMps = if (isLiveUpdate && location.hasSpeed()) {
            location.speed.coerceAtLeast(0f)
        } else {
            0f
        }
        val kmh = computeKmh(rawMps)
        val mph = computeMph(rawMps)
        val rawKmh = rawMps * MPS_TO_KMH
        val moving = rawKmh >= MOVING_THRESHOLD_KMH
        val nowMs = System.currentTimeMillis()

        val deltaTimeMs = if (isLiveUpdate && lastUpdateTimestampMs > 0L) {
            (nowMs - lastUpdateTimestampMs).coerceIn(0L, MAX_TICK_DURATION_MS)
        } else {
            0L
        }
        if (isLiveUpdate) {
            lastUpdateTimestampMs = nowMs
        }

        val addedMeters = if (isLiveUpdate) {
            val prev = lastTripLocation
            val accuracyOk = !location.hasAccuracy() || location.accuracy <= MAX_TRIP_ACCURACY_METERS
            if (prev != null && accuracyOk) {
                val delta = prev.distanceTo(location).toDouble()
                if (moving && delta in MIN_STEP_METERS..MAX_STEP_METERS) {
                    lastTripLocation = location
                    delta
                } else {
                    if (delta >= MIN_STEP_METERS && delta <= MAX_STEP_METERS) {
                        lastTripLocation = location
                    }
                    0.0
                }
            } else if (accuracyOk) {
                lastTripLocation = location
                0.0
            } else {
                0.0
            }
        } else {
            0.0
        }

        val cleanProvider = location.provider.orEmpty().lowercase(java.util.Locale.US)
        val accuracyValue = if (location.hasAccuracy() && location.accuracy.isFinite() && location.accuracy >= 0f) {
            location.accuracy
        } else {
            null
        }

        _state.update { current ->
            val fallbackBearing = if (!location.hasBearing() &&
                isLiveUpdate &&
                prevAccepted != null &&
                (accuracyValue == null || accuracyValue <= MAX_TRIP_ACCURACY_METERS)
            ) {
                val dist = prevAccepted.distanceTo(location)
                if ((moving && dist >= 4f) || dist >= 12f) {
                    ((prevAccepted.bearingTo(location) + 360f) % 360f)
                } else {
                    null
                }
            } else {
                null
            }
            val updatedBearing = when {
                location.hasBearing() && (moving || !current.hasBearing) -> location.bearing
                fallbackBearing != null -> fallbackBearing
                else -> current.bearing
            }
            val updatedHasBearing = current.hasBearing || (location.hasBearing() && moving) || fallbackBearing != null
            val updatedAltitude = if (location.hasAltitude()) {
                location.altitude
            } else {
                current.altitudeMeters
            }
            val activeDeltaMs = if (moving || current.speedKmh > 0) deltaTimeMs else 0L
            val newOdometer = current.odometerMeters + addedMeters
            val newTripA = current.tripA.copy(
                distanceMeters = current.tripA.distanceMeters + addedMeters,
                durationMs = current.tripA.durationMs + activeDeltaMs,
                maxSpeedKmh = maxOf(current.tripA.maxSpeedKmh, kmh),
                maxSpeedMph = maxOf(current.tripA.maxSpeedMph, mph),
            )
            val newTripB = current.tripB.copy(
                distanceMeters = current.tripB.distanceMeters + addedMeters,
                durationMs = current.tripB.durationMs + activeDeltaMs,
                maxSpeedKmh = maxOf(current.tripB.maxSpeedKmh, kmh),
                maxSpeedMph = maxOf(current.tripB.maxSpeedMph, mph),
            )
            val activeStats = if (current.activeTrip == ActiveTrip.TRIP_A) newTripA else newTripB

            current.copy(
                latitude = location.latitude,
                longitude = location.longitude,
                bearing = updatedBearing,
                hasBearing = updatedHasBearing,
                altitudeMeters = updatedAltitude,
                speedMetersPerSecond = if (kmh == 0) 0f else rawMps,
                speedKmh = kmh,
                speedMph = mph,
                maxSpeedKmh = activeStats.maxSpeedKmh,
                maxSpeedMph = activeStats.maxSpeedMph,
                tripDistanceMeters = activeStats.distanceMeters,
                tripDurationMs = activeStats.durationMs,
                odometerMeters = newOdometer,
                tripA = newTripA,
                tripB = newTripB,
                isMoving = moving,
                hasFix = true,
                gpsStatus = GpsStatus.ACTIVE,
                locationProvider = cleanProvider,
                locationAccuracyMeters = accuracyValue,
            )
        }
    }

    companion object {
        const val MPS_TO_KMH = 3.6f
        const val MPS_TO_MPH = 2.2369363f
        const val METERS_TO_FEET = 3.28084
        const val METERS_PER_MILE = 1609.344
        const val DEADZONE_KMH = 1.5f
        const val MOVING_THRESHOLD_KMH = 5.0f
        const val MAX_GAUGE_KMH = 220f
        const val MAX_GAUGE_MPH = 140f
        const val SPEED_LIMIT_WARNING_DELTA_KMH = 20
        const val SPEED_LIMIT_WARNING_DELTA_MPH = 12
        const val MIN_SAVEABLE_TRIP_METERS = 50.0
        private const val MAX_TRIP_ACCURACY_METERS = 45f
        private const val MIN_STEP_METERS = 2.0
        private const val MAX_STEP_METERS = 250.0
        private const val MAX_TICK_DURATION_MS = 10_000L
        private const val GPS_DOMINANCE_WINDOW_MS = 25_000L
        private const val STALE_FIX_OVERRIDE_MS = 60_000L
        private const val COARSE_NETWORK_MAX_ACCURACY_METERS = 100f

        /**
         * Filters out invalid coordinates, stale cached fixes, out-of-order timestamps, and coarse
         * network/cell locations that would otherwise overwrite a recent accurate GPS fix.
         */
        fun shouldAcceptLocationFix(
            newLat: Double,
            newLon: Double,
            newProvider: String?,
            newHasAccuracy: Boolean,
            newAccuracyMeters: Float,
            newElapsedNanos: Long,
            newTimeMs: Long,
            newIsLive: Boolean,
            prevProvider: String?,
            prevHasAccuracy: Boolean,
            prevAccuracyMeters: Float,
            prevElapsedNanos: Long,
            prevTimeMs: Long,
            prevIsLive: Boolean,
        ): Boolean {
            if (!newLat.isFinite() || !newLon.isFinite()) return false
            if (newLat !in -90.0..90.0 || newLon !in -180.0..180.0) return false
            // Some budget head-unit GPS modules emit (0.0, 0.0) ("Null Island") before locking.
            if (kotlin.math.abs(newLat) < 0.0001 && kotlin.math.abs(newLon) < 0.0001) return false

            val hasPrev = prevElapsedNanos > 0L || prevTimeMs > 0L || prevIsLive
            if (!hasPrev) return true

            // Never let a cached last-known lookup overwrite a live fix.
            if (!newIsLive && prevIsLive) return false

            val timeDeltaMs = if (newElapsedNanos > 0L && prevElapsedNanos > 0L) {
                (newElapsedNanos - prevElapsedNanos) / 1_000_000L
            } else if (newTimeMs > 0L && prevTimeMs > 0L) {
                newTimeMs - prevTimeMs
            } else {
                0L
            }

            // Reject strictly out-of-order older fixes when timestamps are present.
            if (timeDeltaMs < -2_000L) return false

            val newIsGps = newProvider.equals(LocationManager.GPS_PROVIDER, ignoreCase = true)
            val prevIsGps = prevProvider.equals(LocationManager.GPS_PROVIDER, ignoreCase = true)
            val newAcc = if (newHasAccuracy && newAccuracyMeters.isFinite() && newAccuracyMeters >= 0f) {
                newAccuracyMeters
            } else {
                null
            }
            val prevAcc = if (prevHasAccuracy && prevAccuracyMeters.isFinite() && prevAccuracyMeters >= 0f) {
                prevAccuracyMeters
            } else {
                null
            }

            // A live fix always replaces a cached last-known fix if it isn't massively worse.
            if (newIsLive && !prevIsLive) {
                val wildlyCoarseOverGoodCache = !newIsGps &&
                    newAcc != null && newAcc > COARSE_NETWORK_MAX_ACCURACY_METERS &&
                    prevAcc != null && prevAcc <= 35f
                return !wildlyCoarseOverGoodCache
            }

            // When we have a recent GPS fix, ignore coarse network/cell/Wi-Fi fixes so the map pin
            // never jumps away from the road or freezes on a tower location.
            if (prevIsGps && !newIsGps && timeDeltaMs < GPS_DOMINANCE_WINDOW_MS) {
                val strictlyMuchBetter = newAcc != null && prevAcc != null && newAcc < prevAcc * 0.5f
                if (!strictlyMuchBetter) return false
            }

            // After a long gap (e.g., tunnel/indoors), accept a fresh fix unless absurdly inaccurate.
            if (timeDeltaMs > STALE_FIX_OVERRIDE_MS) {
                return newAcc == null || newAcc <= 500f || prevAcc == null || newAcc <= prevAcc * 2f
            }

            // Always prefer real GPS over a coarse non-GPS fix.
            if (newIsGps && !prevIsGps) return true

            if (newAcc != null && prevAcc != null) {
                if (newAcc <= prevAcc) return true
                // Allow slight natural GPS jitter within 30m, but reject sudden coarse jumps.
                if (newAcc <= 35f && (newAcc - prevAcc) <= 20f) return true
                if (!newIsGps && newAcc > COARSE_NETWORK_MAX_ACCURACY_METERS) return false
                if (newAcc > prevAcc + 80f) return false
            }

            return true
        }

        fun kmhToMph(kmh: Int): Int = (kmh.coerceAtLeast(0) / 1.609344).roundToInt()

        fun computeAverageSpeedKmh(distanceMeters: Double, durationMs: Long): Int {
            if (distanceMeters <= 0.0 || durationMs < 1_000L) return 0
            val hours = durationMs / 3_600_000.0
            val km = distanceMeters / 1_000.0
            return (km / hours).roundToInt().coerceAtLeast(0)
        }

        fun computeKmh(speedMetersPerSecond: Float): Int {
            val rawKmh = speedMetersPerSecond.coerceAtLeast(0f) * MPS_TO_KMH
            return if (rawKmh < DEADZONE_KMH) 0 else rawKmh.roundToInt()
        }

        fun computeMph(speedMetersPerSecond: Float): Int {
            val sanitizedMps = speedMetersPerSecond.coerceAtLeast(0f)
            return if (sanitizedMps * MPS_TO_KMH < DEADZONE_KMH) {
                0
            } else {
                (sanitizedMps * MPS_TO_MPH).roundToInt()
            }
        }

        fun bearingToCardinal(bearingDegrees: Float): String {
            val normalized = ((bearingDegrees % 360f) + 360f) % 360f
            val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
            val index = (((normalized + 22.5f) / 45f).toInt()) % directions.size
            return directions[index]
        }

        fun formatDistanceValue(distanceMeters: Double, useMiles: Boolean): String {
            val value = if (useMiles) {
                (distanceMeters.coerceAtLeast(0.0) / METERS_PER_MILE)
            } else {
                (distanceMeters.coerceAtLeast(0.0) / 1000.0)
            }
            return String.format(java.util.Locale.US, "%.1f", value)
        }

        fun formatTripDuration(durationMs: Long): String {
            val totalMinutes = (durationMs.coerceAtLeast(0L) / 60_000L)
            val hours = totalMinutes / 60L
            val minutes = totalMinutes % 60L
            return String.format(java.util.Locale.US, "%d:%02d", hours, minutes)
        }

        fun evaluateSpeedLimitAlert(
            displaySpeed: Int,
            speedLimitValue: Int,
            useImperial: Boolean = false,
        ): SpeedLimitAlert {
            if (speedLimitValue <= 0 || displaySpeed <= 0) return SpeedLimitAlert.NONE
            if (displaySpeed > speedLimitValue) return SpeedLimitAlert.EXCEEDED
            val warningDelta = if (useImperial) {
                SPEED_LIMIT_WARNING_DELTA_MPH
            } else {
                SPEED_LIMIT_WARNING_DELTA_KMH
            }
            val warningThreshold = (speedLimitValue - warningDelta).coerceAtLeast(1)
            return if (displaySpeed >= warningThreshold) {
                SpeedLimitAlert.APPROACHING
            } else {
                SpeedLimitAlert.NONE
            }
        }

        fun speedLimitProximityFraction(
            displaySpeed: Int,
            speedLimitValue: Int,
            useImperial: Boolean = false,
        ): Float {
            if (speedLimitValue <= 0 || displaySpeed <= 0) return 0f
            if (displaySpeed > speedLimitValue) return 1f
            val warningDelta = if (useImperial) {
                SPEED_LIMIT_WARNING_DELTA_MPH
            } else {
                SPEED_LIMIT_WARNING_DELTA_KMH
            }
            val warningThreshold = (speedLimitValue - warningDelta).coerceAtLeast(1)
            if (displaySpeed < warningThreshold) return 0f
            val span = (speedLimitValue - warningThreshold).coerceAtLeast(1)
            return ((displaySpeed - warningThreshold).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        fun isOverSpeedLimit(displaySpeed: Int, speedLimitValue: Int): Boolean =
            evaluateSpeedLimitAlert(displaySpeed, speedLimitValue) == SpeedLimitAlert.EXCEEDED
    }
}
