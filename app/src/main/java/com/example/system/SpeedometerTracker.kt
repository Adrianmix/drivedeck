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

data class LocationSpeedState(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val bearing: Float = 0f,
    val speedMetersPerSecond: Float = 0f,
    val speedKmh: Int = 0,
    val speedMph: Int = 0,
    val isMoving: Boolean = false,
    val hasFix: Boolean = false,
    val gpsStatus: GpsStatus = GpsStatus.SEARCHING,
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
    private var usingFused = false

    private val fusedCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val latest = result.lastLocation ?: return
            handleLocationUpdate(latest, isLiveUpdate = true)
        }
    }

    private val legacyListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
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
        if (!isTracking) return
        isTracking = false
        if (usingFused) {
            runCatching { fusedClient.removeLocationUpdates(fusedCallback) }
        } else {
            runCatching { locationManager.removeUpdates(legacyListener) }
        }
        usingFused = false
    }

    @SuppressLint("MissingPermission")
    private fun startFusedTracking() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
            .setMinUpdateIntervalMillis(500L)
            .setWaitForAccurateLocation(false)
            .build()

        runCatching {
            fusedClient.lastLocation.addOnSuccessListener { cached ->
                if (cached != null && !_state.value.hasFix) {
                    handleLocationUpdate(cached, isLiveUpdate = false)
                }
            }
            fusedClient.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper())
            usingFused = true
            isTracking = true
        }.onFailure {
            startLegacyTracking()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLegacyTracking() {
        runCatching {
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            for (provider in providers) {
                if (locationManager.isProviderEnabled(provider)) {
                    val cached = locationManager.getLastKnownLocation(provider)
                    if (cached != null && !_state.value.hasFix) {
                        handleLocationUpdate(cached, isLiveUpdate = false)
                    }
                    locationManager.requestLocationUpdates(
                        provider,
                        1_000L,
                        0f,
                        legacyListener,
                        Looper.getMainLooper(),
                    )
                }
            }
            usingFused = false
            isTracking = true
        }
    }

    private fun isAnyProviderEnabled(): Boolean = runCatching {
        locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)

    private fun handleLocationUpdate(location: Location, isLiveUpdate: Boolean) {
        val rawMps = if (isLiveUpdate && location.hasSpeed()) {
            location.speed.coerceAtLeast(0f)
        } else {
            0f
        }
        val kmh = computeKmh(rawMps)
        val mph = computeMph(rawMps)
        val rawKmh = rawMps * MPS_TO_KMH
        val moving = rawKmh >= MOVING_THRESHOLD_KMH

        _state.update { current ->
            val updatedBearing = if (location.hasBearing() && moving) {
                location.bearing
            } else {
                current.bearing
            }
            current.copy(
                latitude = location.latitude,
                longitude = location.longitude,
                bearing = updatedBearing,
                speedMetersPerSecond = if (kmh == 0) 0f else rawMps,
                speedKmh = kmh,
                speedMph = mph,
                isMoving = moving,
                hasFix = true,
                gpsStatus = GpsStatus.ACTIVE,
            )
        }
    }

    companion object {
        const val MPS_TO_KMH = 3.6f
        const val MPS_TO_MPH = 2.2369363f
        const val DEADZONE_KMH = 1.5f
        const val MOVING_THRESHOLD_KMH = 5.0f
        const val MAX_GAUGE_KMH = 220f
        const val MAX_GAUGE_MPH = 140f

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
    }
}
