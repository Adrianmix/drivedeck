package com.example.system

import android.content.Context
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    THUNDERSTORM,
    UNKNOWN,
}

data class WeatherState(
    val temperatureCelsius: Double? = null,
    val condition: WeatherCondition = WeatherCondition.UNKNOWN,
    val isDay: Boolean = true,
    val cityName: String = "",
    val streetName: String = "",
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
    val lastUpdatedMs: Long = 0L,
    val lastLatitude: Double? = null,
    val lastLongitude: Double? = null,
) {
    val hasData: Boolean
        get() = temperatureCelsius != null

    fun temperatureIn(useFahrenheit: Boolean): Int? {
        val celsius = temperatureCelsius ?: return null
        return if (useFahrenheit) {
            WeatherTracker.celsiusToFahrenheit(celsius).roundToInt()
        } else {
            celsius.roundToInt()
        }
    }
}

/**
 * Fetches live local weather from Open-Meteo (free, no API key required) using device GPS coordinates
 * and resolves the city name via Android Geocoder (with a free reverse-geocode fallback).
 */
class WeatherTracker(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(WeatherState())
    val state: StateFlow<WeatherState> = _state.asStateFlow()

    private var fetchJob: Job? = null
    private var streetJob: Job? = null
    private var lastManualRefreshMs: Long = 0L
    private var lastStreetLookupMs: Long = 0L
    private var lastStreetLat: Double? = null
    private var lastStreetLon: Double? = null

    fun onLocationUpdated(latitude: Double?, longitude: Double?, force: Boolean = false) {
        if (latitude == null || longitude == null) return
        if (!latitude.isFinite() || !longitude.isFinite()) return

        val now = System.currentTimeMillis()
        val current = _state.value

        // Lightweight street/neighborhood refresh independently when driving (>200m, max once per 25s)
        val streetMovedFar = lastStreetLat == null ||
            lastStreetLon == null ||
            distanceKm(lastStreetLat!!, lastStreetLon!!, latitude, longitude) >= STREET_REFRESH_DISTANCE_KM
        if ((current.streetName.isBlank() || streetMovedFar) &&
            now - lastStreetLookupMs >= STREET_LOOKUP_COOLDOWN_MS &&
            streetJob?.isActive != true &&
            fetchJob?.isActive != true
        ) {
            lastStreetLookupMs = now
            lastStreetLat = latitude
            lastStreetLon = longitude
            streetJob = scope.launch {
                val place = resolveAddress(latitude, longitude)
                if (place.streetName.isNotBlank() || place.cityName.isNotBlank()) {
                    _state.update { existing ->
                        existing.copy(
                            cityName = place.cityName.ifBlank { existing.cityName },
                            streetName = place.streetName.ifBlank { existing.streetName },
                        )
                    }
                }
            }
        }

        if (force && now - lastManualRefreshMs < MANUAL_REFRESH_COOLDOWN_MS) return
        if (!force && !shouldRefresh(current, latitude, longitude, now)) return
        if (fetchJob?.isActive == true) return

        if (force) {
            lastManualRefreshMs = now
        }

        val movedFar = current.lastLatitude == null ||
            current.lastLongitude == null ||
            distanceKm(current.lastLatitude, current.lastLongitude, latitude, longitude) >= REFRESH_DISTANCE_KM
        val shouldResolvePlace = current.cityName.isBlank() || current.streetName.isBlank() || movedFar || force

        _state.update { it.copy(isLoading = true, hasError = false) }
        fetchJob = scope.launch {
            val result = fetchCurrentWeather(latitude, longitude)
            val resolvedPlace = if (shouldResolvePlace) {
                lastStreetLookupMs = System.currentTimeMillis()
                lastStreetLat = latitude
                lastStreetLon = longitude
                resolveAddress(latitude, longitude)
            } else {
                AddressPlace(cityName = current.cityName, streetName = current.streetName)
            }
            val finalCity = resolvedPlace.cityName.ifBlank { current.cityName }
            val finalStreet = resolvedPlace.streetName.ifBlank { current.streetName }
            if (result != null) {
                _state.value = WeatherState(
                    temperatureCelsius = result.temperatureCelsius,
                    condition = result.condition,
                    isDay = result.isDay,
                    cityName = finalCity,
                    streetName = finalStreet,
                    isLoading = false,
                    hasError = false,
                    lastUpdatedMs = System.currentTimeMillis(),
                    lastLatitude = latitude,
                    lastLongitude = longitude,
                )
            } else {
                _state.update {
                    it.copy(
                        cityName = finalCity,
                        streetName = finalStreet,
                        isLoading = false,
                        hasError = true,
                        lastUpdatedMs = System.currentTimeMillis(),
                    )
                }
            }
        }
    }

    fun onNetworkAvailable(latitude: Double?, longitude: Double?) {
        val current = _state.value
        if (!current.hasData || current.hasError || current.cityName.isBlank()) {
            onLocationUpdated(latitude, longitude, force = true)
        }
    }

    fun cancel() {
        fetchJob?.cancel()
        fetchJob = null
        streetJob?.cancel()
        streetJob = null
    }

    private suspend fun fetchCurrentWeather(
        latitude: Double,
        longitude: Double,
    ): ParsedWeather? = withContext(Dispatchers.IO) {
        val endpoint = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day&temperature_unit=celsius",
            latitude,
            longitude,
        )
        val body = httpGet(endpoint) ?: return@withContext null
        parseOpenMeteoCurrent(body)
    }

    private suspend fun resolveAddress(latitude: Double, longitude: Double): AddressPlace {
        val fromGeocoder = resolveAddressWithGeocoder(latitude, longitude)
        if (fromGeocoder.cityName.isNotBlank() && fromGeocoder.streetName.isNotBlank()) {
            return fromGeocoder
        }
        val endpoint = String.format(
            Locale.US,
            "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.4f&longitude=%.4f&localityLanguage=%s",
            latitude,
            longitude,
            Locale.getDefault().language.ifBlank { "en" },
        )
        val body = withContext(Dispatchers.IO) { httpGet(endpoint) }
        val fallbackCity = body?.let { parseBigDataCloudCity(it) }.orEmpty()
        val fallbackLocality = body?.let { parseBigDataCloudLocality(it) }.orEmpty()
        return AddressPlace(
            cityName = fromGeocoder.cityName.ifBlank { fallbackCity },
            streetName = fromGeocoder.streetName.ifBlank { fallbackLocality },
        )
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveAddressWithGeocoder(latitude: Double, longitude: Double): AddressPlace {
        if (!Geocoder.isPresent()) return AddressPlace()
        val geocoder = Geocoder(appContext, Locale.getDefault())
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                        val first = addresses.firstOrNull()
                        val city = selectBestCityName(
                            primary = first?.locality,
                            secondary = first?.subAdminArea,
                            tertiary = first?.adminArea,
                        )
                        val street = selectBestStreetName(
                            thoroughfare = first?.thoroughfare,
                            subLocality = first?.subLocality,
                            locality = first?.locality,
                        )
                        if (cont.isActive) cont.resume(AddressPlace(cityName = city, streetName = street))
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(AddressPlace())
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val first = geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                    val city = selectBestCityName(
                        primary = first?.locality,
                        secondary = first?.subAdminArea,
                        tertiary = first?.adminArea,
                    )
                    val street = selectBestStreetName(
                        thoroughfare = first?.thoroughfare,
                        subLocality = first?.subLocality,
                        locality = first?.locality,
                    )
                    AddressPlace(cityName = city, streetName = street)
                }.getOrDefault(AddressPlace())
            }
        }
    }

    data class AddressPlace(
        val cityName: String = "",
        val streetName: String = "",
    )

    private fun httpGet(endpoint: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                useCaches = false
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode !in 200..299) {
                null
            } else {
                connection.inputStream.bufferedReader().use { it.readText() }
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    data class ParsedWeather(
        val temperatureCelsius: Double,
        val condition: WeatherCondition,
        val isDay: Boolean,
    )

    companion object {
        const val REFRESH_INTERVAL_MS = 15 * 60 * 1000L
        const val RETRY_INTERVAL_MS = 60 * 1000L
        const val MANUAL_REFRESH_COOLDOWN_MS = 5 * 1000L
        const val REFRESH_DISTANCE_KM = 2.0
        const val STREET_REFRESH_DISTANCE_KM = 0.2
        const val STREET_LOOKUP_COOLDOWN_MS = 25 * 1000L
        private const val TIMEOUT_MS = 7_000
        private const val EARTH_RADIUS_KM = 6371.0

        fun celsiusToFahrenheit(celsius: Double): Double = (celsius * 9.0 / 5.0) + 32.0

        fun mapWmoCode(code: Int): WeatherCondition = when (code) {
            0 -> WeatherCondition.CLEAR
            1, 2 -> WeatherCondition.PARTLY_CLOUDY
            3 -> WeatherCondition.CLOUDY
            45, 48 -> WeatherCondition.FOG
            51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE
            61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN
            71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
            95, 96, 99 -> WeatherCondition.THUNDERSTORM
            else -> WeatherCondition.UNKNOWN
        }

        fun parseOpenMeteoCurrent(json: String): ParsedWeather? = runCatching {
            val root = JSONObject(json)
            val current = root.optJSONObject("current") ?: return@runCatching null
            if (!current.has("temperature_2m")) return@runCatching null
            val tempC = current.getDouble("temperature_2m")
            if (!tempC.isFinite()) return@runCatching null
            val code = current.optInt("weather_code", -1)
            val isDay = current.optInt("is_day", 1) != 0
            ParsedWeather(
                temperatureCelsius = tempC,
                condition = mapWmoCode(code),
                isDay = isDay,
            )
        }.getOrNull()

        fun selectBestCityName(primary: String?, secondary: String?, tertiary: String?): String =
            primary?.trim()?.takeIf { it.isNotEmpty() }
                ?: secondary?.trim()?.takeIf { it.isNotEmpty() }
                ?: tertiary?.trim()?.takeIf { it.isNotEmpty() }
                .orEmpty()

        fun selectBestStreetName(thoroughfare: String?, subLocality: String?, locality: String?): String =
            thoroughfare?.trim()?.takeIf { it.isNotEmpty() }
                ?: subLocality?.trim()?.takeIf { it.isNotEmpty() }
                ?: locality?.trim()?.takeIf { it.isNotEmpty() }
                .orEmpty()

        fun parseBigDataCloudCity(json: String): String = runCatching {
            val root = JSONObject(json)
            selectBestCityName(
                primary = root.optString("city"),
                secondary = root.optString("locality"),
                tertiary = root.optString("principalSubdivision"),
            )
        }.getOrDefault("")

        fun parseBigDataCloudLocality(json: String): String = runCatching {
            val root = JSONObject(json)
            root.optString("locality").trim()
        }.getOrDefault("")

        fun shouldRefresh(
            current: WeatherState,
            latitude: Double,
            longitude: Double,
            nowMs: Long,
        ): Boolean {
            if (!current.hasData) {
                return if (current.hasError && current.lastUpdatedMs > 0L) {
                    nowMs - current.lastUpdatedMs >= RETRY_INTERVAL_MS
                } else {
                    true
                }
            }
            if (nowMs - current.lastUpdatedMs >= REFRESH_INTERVAL_MS) return true
            val prevLat = current.lastLatitude ?: return true
            val prevLon = current.lastLongitude ?: return true
            return distanceKm(prevLat, prevLon, latitude, longitude) >= REFRESH_DISTANCE_KM
        }

        fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
            return EARTH_RADIUS_KM * c
        }
    }
}
