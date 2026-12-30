package com.example.system

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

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

enum class WeatherProvider {
    WTTR_IN,
    OPEN_METEO,
    MET_NO,
}

data class SolarTimes(
    val sunriseMs: Long,
    val sunsetMs: Long,
) {
    fun isDayAt(epochMs: Long): Boolean = epochMs in sunriseMs until sunsetMs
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
    val sunriseMs: Long? = null,
    val sunsetMs: Long? = null,
    val activeProvider: String = "",
    val isOfflineCache: Boolean = false,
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
 * Fetches live local weather using keyless, Iran-friendly fallback providers
 * (`wttr.in` -> `Open-Meteo` -> `Met.no`), resolves street/city names via
 * Android Geocoder -> OpenStreetMap Nominatim -> Komoot Photon -> BigDataCloud,
 * and computes offline solar sunrise/sunset times via NOAA formulas.
 */
class WeatherTracker(
    context: Context,
    private val scope: CoroutineScope,
    private val offlineRepository: OfflineAreaRepository? = null,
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

    @Volatile
    private var lastWorkingProvider: WeatherProvider = WeatherProvider.WTTR_IN

    @Volatile
    private var selectedWeatherProvider: WeatherProviderOption = WeatherProviderOption.AUTO

    @Volatile
    private var measuredWeatherPings: Map<String, ServicePingResult> = emptyMap()

    @Volatile
    var onWeatherProbeUpdated: ((ServicePingResult) -> Unit)? = null

    fun setPreferredProvider(provider: WeatherProviderOption) {
        selectedWeatherProvider = provider
    }

    fun updateMeasuredPings(pings: Map<String, ServicePingResult>) {
        measuredWeatherPings = pings
    }

    fun onLocationUpdated(
        latitude: Double?,
        longitude: Double?,
        force: Boolean = false,
        bypassCooldown: Boolean = false,
    ) {
        if (latitude == null || longitude == null) return
        if (!latitude.isFinite() || !longitude.isFinite()) return

        val now = System.currentTimeMillis()
        val offlineSolar = computeSolarTimes(latitude, longitude, now)
        val current = _state.value

        // Immediately seed offline sunrise/sunset times and cached forecast so the UI is instant offline.
        if (current.sunriseMs == null || current.sunsetMs == null || !current.hasData) {
            val cachedWeather = if (!current.hasData) {
                offlineRepository?.getOfflineWeatherForNow(latitude, longitude, now)
            } else {
                null
            }
            _state.update { existing ->
                val point = cachedWeather?.second
                val cache = cachedWeather?.first
                existing.copy(
                    temperatureCelsius = existing.temperatureCelsius ?: point?.temperatureCelsius,
                    condition = if (existing.hasData) existing.condition else (point?.condition ?: existing.condition),
                    cityName = existing.cityName.ifBlank { cache?.cityName.orEmpty() },
                    sunriseMs = existing.sunriseMs ?: offlineSolar?.sunriseMs,
                    sunsetMs = existing.sunsetMs ?: offlineSolar?.sunsetMs,
                    isDay = point?.isDay ?: offlineSolar?.isDayAt(now) ?: existing.isDay,
                    activeProvider = if (existing.hasData) existing.activeProvider else if (point != null) "Offline Cache" else existing.activeProvider,
                    isOfflineCache = if (existing.hasData) existing.isOfflineCache else (point != null),
                )
            }
        }

        // Lightweight street/neighborhood refresh independently when driving (>200m, max once per 25s)
        val prevStreetLat = lastStreetLat
        val prevStreetLon = lastStreetLon
        val streetMovedFar = prevStreetLat == null ||
            prevStreetLon == null ||
            distanceKm(prevStreetLat, prevStreetLon, latitude, longitude) >= STREET_REFRESH_DISTANCE_KM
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

        if (force && !bypassCooldown && now - lastManualRefreshMs < MANUAL_REFRESH_COOLDOWN_MS) return
        if (!force && !shouldRefresh(current, latitude, longitude, now)) return
        if (!bypassCooldown && fetchJob?.isActive == true) return
        if (bypassCooldown) {
            fetchJob?.cancel()
        }

        if (force) {
            lastManualRefreshMs = now
        }

        val movedFar = current.lastLatitude == null ||
            current.lastLongitude == null ||
            distanceKm(current.lastLatitude, current.lastLongitude, latitude, longitude) >= REFRESH_DISTANCE_KM
        val shouldResolvePlace = current.cityName.isBlank() || current.streetName.isBlank() || movedFar || force

        _state.update { it.copy(isLoading = true, hasError = false) }
        val job = scope.launch {
            val result = try {
                fetchCurrentWeatherWithFallback(latitude, longitude, now)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            val nowDone = System.currentTimeMillis()
            val solar = computeSolarTimes(latitude, longitude, nowDone)
            var savedCity = ""

            if (result != null) {
                savedCity = current.cityName.ifBlank { result.fallbackCity }
                if (result.hourlyForecast.isNotEmpty()) {
                    offlineRepository?.saveWeatherForecast(
                        latitude = latitude,
                        longitude = longitude,
                        cityName = savedCity,
                        providerName = result.providerName,
                        points = result.hourlyForecast,
                        updatedAtMs = nowDone,
                    )
                }
                // Update weather UI immediately without waiting on reverse geocoding.
                _state.update { existing ->
                    WeatherState(
                        temperatureCelsius = result.temperatureCelsius,
                        condition = result.condition,
                        isDay = result.isDay,
                        cityName = existing.cityName.ifBlank { result.fallbackCity },
                        streetName = existing.streetName,
                        isLoading = false,
                        hasError = false,
                        lastUpdatedMs = nowDone,
                        lastLatitude = latitude,
                        lastLongitude = longitude,
                        sunriseMs = result.sunriseMs ?: solar?.sunriseMs,
                        sunsetMs = result.sunsetMs ?: solar?.sunsetMs,
                        activeProvider = result.providerName,
                        isOfflineCache = false,
                    )
                }
            } else {
                val cachedFallback = offlineRepository?.getOfflineWeatherForNow(latitude, longitude, nowDone)
                val cachedPoint = cachedFallback?.second
                val cachedCity = cachedFallback?.first?.cityName.orEmpty()
                _state.update {
                    it.copy(
                        temperatureCelsius = cachedPoint?.temperatureCelsius ?: it.temperatureCelsius,
                        condition = cachedPoint?.condition ?: it.condition,
                        cityName = it.cityName.ifBlank { cachedCity },
                        streetName = it.streetName,
                        isLoading = false,
                        hasError = cachedPoint == null && !it.hasData,
                        lastUpdatedMs = nowDone,
                        sunriseMs = it.sunriseMs ?: solar?.sunriseMs,
                        sunsetMs = it.sunsetMs ?: solar?.sunsetMs,
                        isDay = cachedPoint?.isDay ?: solar?.isDayAt(nowDone) ?: it.isDay,
                        activeProvider = if (cachedPoint != null) "Offline Cache" else it.activeProvider,
                        isOfflineCache = cachedPoint != null || it.isOfflineCache,
                    )
                }
            }

            if (shouldResolvePlace) {
                launchStreetLookup(
                    latitude = latitude,
                    longitude = longitude,
                    forceCancelPrevious = force || bypassCooldown,
                    fallbackCity = result?.fallbackCity.orEmpty(),
                    weatherResult = result,
                    previousSavedCity = savedCity,
                    updatedAtMs = nowDone,
                )
            }
        }
        fetchJob = job
    }

    private fun launchStreetLookup(
        latitude: Double,
        longitude: Double,
        forceCancelPrevious: Boolean,
        fallbackCity: String = "",
        weatherResult: ParsedWeather? = null,
        previousSavedCity: String = "",
        updatedAtMs: Long = System.currentTimeMillis(),
    ) {
        if (forceCancelPrevious) {
            streetJob?.cancel()
        } else if (streetJob?.isActive == true) {
            return
        }
        lastStreetLookupMs = System.currentTimeMillis()
        lastStreetLat = latitude
        lastStreetLon = longitude
        streetJob = scope.launch {
            val place = try {
                resolveAddress(latitude, longitude)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                AddressPlace()
            }
            val resolvedCity = place.cityName.ifBlank { fallbackCity }
            val resolvedStreet = place.streetName.ifBlank { resolvedCity }
            if (resolvedCity.isNotBlank() || resolvedStreet.isNotBlank()) {
                _state.update { existing ->
                    existing.copy(
                        cityName = resolvedCity.ifBlank { existing.cityName },
                        streetName = resolvedStreet.ifBlank { existing.streetName },
                    )
                }
                if (weatherResult != null &&
                    weatherResult.hourlyForecast.isNotEmpty() &&
                    resolvedCity.isNotBlank() &&
                    resolvedCity != previousSavedCity
                ) {
                    offlineRepository?.saveWeatherForecast(
                        latitude = latitude,
                        longitude = longitude,
                        cityName = resolvedCity,
                        providerName = weatherResult.providerName,
                        points = weatherResult.hourlyForecast,
                        updatedAtMs = updatedAtMs,
                    )
                }
            }
        }
    }

    suspend fun fetchForecastForDownload(
        latitude: Double,
        longitude: Double,
        nowMs: Long = System.currentTimeMillis(),
    ): ParsedWeather? = fetchCurrentWeatherWithFallback(latitude, longitude, nowMs)

    suspend fun resolveCityNameForDownload(latitude: Double, longitude: Double): String =
        resolveAddress(latitude, longitude).cityName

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
        _state.update { if (it.isLoading) it.copy(isLoading = false) else it }
    }

    private suspend fun fetchCurrentWeatherWithFallback(
        latitude: Double,
        longitude: Double,
        nowMs: Long,
    ): ParsedWeather? = withContext(Dispatchers.IO) {
        val preferred = selectedWeatherProvider
        val orderedProviders: List<WeatherProvider> = if (preferred != WeatherProviderOption.AUTO) {
            listOf(
                when (preferred) {
                    WeatherProviderOption.WTTR_IN -> WeatherProvider.WTTR_IN
                    WeatherProviderOption.OPEN_METEO -> WeatherProvider.OPEN_METEO
                    WeatherProviderOption.MET_NO -> WeatherProvider.MET_NO
                    WeatherProviderOption.AUTO -> lastWorkingProvider
                },
            )
        } else {
            ServiceEndpointPinger.orderByHealthAndPing(
                candidates = WeatherProvider.entries.toList(),
                idOf = { it.name },
                pings = measuredWeatherPings,
                lastWorkingId = lastWorkingProvider.name,
            )
        }
        val offlineSolar = computeSolarTimes(latitude, longitude, nowMs)
        val fallbackIsDay = offlineSolar?.isDayAt(nowMs) ?: true

        for (provider in orderedProviders) {
            val startNs = System.nanoTime()
            val parsed = when (provider) {
                WeatherProvider.WTTR_IN -> {
                    val endpoint = String.format(
                        Locale.US,
                        "https://wttr.in/%.4f,%.4f?format=j1",
                        latitude,
                        longitude,
                    )
                    httpGet(endpoint)?.let { parseWttrInCurrent(it, nowMs, fallbackIsDay) }
                }

                WeatherProvider.OPEN_METEO -> {
                    val endpoint = String.format(
                        Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day&hourly=temperature_2m,weather_code,is_day&daily=sunrise,sunset&timezone=auto&forecast_days=2&temperature_unit=celsius",
                        latitude,
                        longitude,
                    )
                    httpGet(endpoint)?.let { parseOpenMeteoCurrent(it, nowMs) }
                }

                WeatherProvider.MET_NO -> {
                    val endpoint = String.format(
                        Locale.US,
                        "https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=%.4f&lon=%.4f",
                        latitude,
                        longitude,
                    )
                    httpGet(endpoint)?.let { parseMetNoCurrent(it, nowMs, fallbackIsDay) }
                }
            }
            val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            if (parsed != null) {
                lastWorkingProvider = provider
                onWeatherProbeUpdated?.invoke(
                    ServicePingResult(
                        providerId = provider.name,
                        isReachable = true,
                        pingMs = rttMs,
                        statusLabel = "${rttMs} ms",
                        isError = false,
                    ),
                )
                return@withContext parsed
            } else {
                onWeatherProbeUpdated?.invoke(
                    ServicePingResult(
                        providerId = provider.name,
                        isReachable = false,
                        pingMs = if (rttMs >= TIMEOUT_MS) null else rttMs,
                        statusLabel = if (rttMs >= TIMEOUT_MS) "Timed out" else "Failed",
                        isError = true,
                    ),
                )
            }
        }
        null
    }

    private suspend fun resolveAddress(latitude: Double, longitude: Double): AddressPlace {
        val lang = Locale.getDefault().language.ifBlank { "en" }
        val fromGeocoder = resolveAddressWithGeocoder(latitude, longitude)
        var city = fromGeocoder.cityName
        var street = fromGeocoder.streetName
        if (city.isNotBlank() && street.isNotBlank()) {
            return AddressPlace(cityName = city, streetName = street)
        }

        // 2) OpenStreetMap Nominatim (no API key, rich street names in Iran in Persian & English)
        val fromNominatim = withContext(Dispatchers.IO) {
            val endpoint = String.format(
                Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.5f&lon=%.5f&accept-language=%s",
                latitude,
                longitude,
                lang,
            )
            httpGet(endpoint)?.let(::parseNominatimPlace)
        }
        if (fromNominatim != null) {
            city = city.ifBlank { fromNominatim.cityName }
            street = street.ifBlank { fromNominatim.streetName }
            if (city.isNotBlank() && street.isNotBlank()) {
                return AddressPlace(cityName = city, streetName = street)
            }
        }

        // 3) Komoot Photon (OSM-based, no API key)
        val fromPhoton = withContext(Dispatchers.IO) {
            val endpoint = String.format(
                Locale.US,
                "https://photon.komoot.io/reverse?lat=%.5f&lon=%.5f&lang=%s",
                latitude,
                longitude,
                if (lang == "fa") "en" else lang,
            )
            httpGet(endpoint)?.let(::parsePhotonPlace)
        }
        if (fromPhoton != null) {
            city = city.ifBlank { fromPhoton.cityName }
            street = street.ifBlank { fromPhoton.streetName }
            if (city.isNotBlank() && street.isNotBlank()) {
                return AddressPlace(cityName = city, streetName = street)
            }
        }

        // 4) BigDataCloud final fallback
        val bdcBody = withContext(Dispatchers.IO) {
            val endpoint = String.format(
                Locale.US,
                "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.4f&longitude=%.4f&localityLanguage=%s",
                latitude,
                longitude,
                lang,
            )
            httpGet(endpoint)
        }
        if (bdcBody != null) {
            city = city.ifBlank { parseBigDataCloudCity(bdcBody) }
            street = street.ifBlank { parseBigDataCloudLocality(bdcBody) }
        }
        if (street.isNotBlank() && city.isNotBlank()) {
            offlineRepository?.recordVisitedStreet(latitude, longitude, street, city)
            return AddressPlace(cityName = city, streetName = street)
        }
        // 5) Local offline street pack / auto-cached route fallback when offline or blocked.
        val offlinePlace = offlineRepository?.lookupOfflineStreet(latitude, longitude)
        val mergedCity = city.ifBlank { offlinePlace?.cityName.orEmpty() }
        val mergedStreet = street.ifBlank { offlinePlace?.streetName.orEmpty() }
        if (street.isNotBlank()) {
            offlineRepository?.recordVisitedStreet(latitude, longitude, street, mergedCity)
        }
        return AddressPlace(cityName = mergedCity, streetName = mergedStreet)
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveAddressWithGeocoder(latitude: Double, longitude: Double): AddressPlace {
        if (!Geocoder.isPresent()) return AddressPlace()
        val geocoder = Geocoder(appContext, Locale.getDefault())
        return withTimeoutOrNull(GEOCODER_TIMEOUT_MS) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    val listener = object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (cont.isActive) cont.resume(extractAddressPlace(addresses.firstOrNull()))
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(AddressPlace())
                        }
                    }
                    runCatching {
                        geocoder.getFromLocation(latitude, longitude, 1, listener)
                    }.onFailure {
                        if (cont.isActive) cont.resume(AddressPlace())
                    }
                }
            } else {
                withContext(Dispatchers.IO) {
                    runCatching {
                        extractAddressPlace(geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull())
                    }.getOrDefault(AddressPlace())
                }
            }
        } ?: AddressPlace()
    }

    private fun extractAddressPlace(first: Address?): AddressPlace {
        if (first == null) return AddressPlace()
        val city = selectBestCityName(
            primary = first.locality,
            secondary = first.subAdminArea,
            tertiary = first.adminArea,
        )
        val street = selectBestStreetName(
            thoroughfare = first.thoroughfare,
            subLocality = first.subLocality,
            locality = first.locality,
        )
        return AddressPlace(cityName = city, streetName = street)
    }

    data class AddressPlace(
        val cityName: String = "",
        val streetName: String = "",
    )

    private fun httpGet(endpoint: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            val lang = Locale.getDefault().language.ifBlank { "en" }
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", AppNetworkConstants.USER_AGENT)
                setRequestProperty("Accept-Language", "$lang,en;q=0.8")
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
        val sunriseMs: Long? = null,
        val sunsetMs: Long? = null,
        val fallbackCity: String = "",
        val providerName: String = "",
        val hourlyForecast: List<HourlyForecastPoint> = emptyList(),
    )

    companion object {
        const val REFRESH_INTERVAL_MS = 15 * 60 * 1000L
        const val RETRY_INTERVAL_MS = 60 * 1000L
        const val MANUAL_REFRESH_COOLDOWN_MS = 5 * 1000L
        const val REFRESH_DISTANCE_KM = 2.0
        const val STREET_REFRESH_DISTANCE_KM = 0.2
        const val STREET_LOOKUP_COOLDOWN_MS = 25 * 1000L
        private const val TIMEOUT_MS = 5_000
        private const val GEOCODER_TIMEOUT_MS = 2_500L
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

        fun mapWwoCode(code: Int): WeatherCondition = when (code) {
            113 -> WeatherCondition.CLEAR
            116 -> WeatherCondition.PARTLY_CLOUDY
            119, 122 -> WeatherCondition.CLOUDY
            143, 248, 260 -> WeatherCondition.FOG
            176, 263, 266, 281, 284 -> WeatherCondition.DRIZZLE
            293, 296, 299, 302, 305, 308, 311, 314, 353, 356, 359 -> WeatherCondition.RAIN
            179, 182, 185, 227, 230, 317, 320, 323, 326, 329, 332, 335, 338, 350, 362, 365, 368, 371, 374, 377 -> WeatherCondition.SNOW
            200, 386, 389, 392, 395 -> WeatherCondition.THUNDERSTORM
            else -> WeatherCondition.UNKNOWN
        }

        fun mapMetNoSymbol(symbol: String): WeatherCondition {
            val s = symbol.lowercase(Locale.US)
            return when {
                s.contains("thunder") -> WeatherCondition.THUNDERSTORM
                s.contains("snow") || s.contains("sleet") -> WeatherCondition.SNOW
                s.contains("heavyrain") || s.contains("rain") -> WeatherCondition.RAIN
                s.contains("drizzle") -> WeatherCondition.DRIZZLE
                s.contains("fog") -> WeatherCondition.FOG
                s.contains("partlycloudy") || s.contains("fair") -> WeatherCondition.PARTLY_CLOUDY
                s.contains("cloudy") -> WeatherCondition.CLOUDY
                s.contains("clearsky") -> WeatherCondition.CLEAR
                else -> WeatherCondition.UNKNOWN
            }
        }

        fun parseOpenMeteoCurrent(
            json: String,
            nowMs: Long = System.currentTimeMillis(),
        ): ParsedWeather? = runCatching {
            val root = JSONObject(json)
            val current = root.optJSONObject("current") ?: return@runCatching null
            if (!current.has("temperature_2m")) return@runCatching null
            val tempC = current.getDouble("temperature_2m")
            if (!tempC.isFinite()) return@runCatching null
            val code = current.optInt("weather_code", -1)
            val isDay = current.optInt("is_day", 1) != 0
            val daily = root.optJSONObject("daily")
            val zoneId = root.optString("timezone").takeIf { it.isNotBlank() }?.let {
                runCatching { ZoneId.of(it) }.getOrNull()
            } ?: ZoneId.systemDefault()
            val sunriseMs = daily?.optJSONArray("sunrise")?.optString(0)?.let {
                parseIsoLocalDateTimeMs(it, zoneId)
            }
            val sunsetMs = daily?.optJSONArray("sunset")?.optString(0)?.let {
                parseIsoLocalDateTimeMs(it, zoneId)
            }

            val hourlyPoints = ArrayList<HourlyForecastPoint>()
            val hourlyObj = root.optJSONObject("hourly")
            val timesArr = hourlyObj?.optJSONArray("time")
            val tempsArr = hourlyObj?.optJSONArray("temperature_2m")
            val codesArr = hourlyObj?.optJSONArray("weather_code")
            val isDayArr = hourlyObj?.optJSONArray("is_day")
            val minEpoch = nowMs - 60 * 60 * 1_000L
            val maxEpoch = nowMs + 25 * 60 * 60 * 1_000L
            if (timesArr != null && tempsArr != null) {
                for (i in 0 until minOf(timesArr.length(), tempsArr.length())) {
                    val epoch = parseIsoLocalDateTimeMs(timesArr.optString(i), zoneId) ?: continue
                    if (epoch < minEpoch || epoch > maxEpoch) continue
                    val hTemp = tempsArr.optDouble(i, Double.NaN)
                    if (!hTemp.isFinite()) continue
                    val hCode = codesArr?.optInt(i, -1) ?: -1
                    val hDay = if (isDayArr != null && i < isDayArr.length()) isDayArr.optInt(i, 1) != 0 else isDay
                    hourlyPoints.add(
                        HourlyForecastPoint(
                            epochMs = epoch,
                            temperatureCelsius = hTemp,
                            condition = mapWmoCode(hCode),
                            isDay = hDay,
                        ),
                    )
                }
            }

            ParsedWeather(
                temperatureCelsius = tempC,
                condition = mapWmoCode(code),
                isDay = isDay,
                sunriseMs = sunriseMs,
                sunsetMs = sunsetMs,
                providerName = "Open-Meteo",
                hourlyForecast = hourlyPoints.take(24),
            )
        }.getOrNull()

        fun parseWttrInCurrent(
            json: String,
            nowMs: Long = System.currentTimeMillis(),
            fallbackIsDay: Boolean = true,
            timeZone: TimeZone = TimeZone.getDefault(),
        ): ParsedWeather? = runCatching {
            val root = JSONObject(json)
            val current = root.optJSONArray("current_condition")?.optJSONObject(0) ?: return@runCatching null
            val tempC = current.optString("temp_C").toDoubleOrNull() ?: return@runCatching null
            if (!tempC.isFinite()) return@runCatching null
            val code = current.optString("weatherCode").toIntOrNull() ?: -1
            val area = root.optJSONArray("nearest_area")?.optJSONObject(0)
            val city = area?.optJSONArray("areaName")?.optJSONObject(0)?.optString("value").orEmpty().trim()
                .ifBlank { area?.optJSONArray("region")?.optJSONObject(0)?.optString("value").orEmpty().trim() }

            val weatherDays = root.optJSONArray("weather")
            val astro = weatherDays?.optJSONObject(0)
                ?.optJSONArray("astronomy")?.optJSONObject(0)
            val zone = timeZone.toZoneId()
            val date = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
            val sunriseMs = astro?.optString("sunrise")?.let { parseAmPmTimeOnDate(it, date, zone) }
            val sunsetMs = astro?.optString("sunset")?.let { parseAmPmTimeOnDate(it, date, zone) }
            val isDay = if (sunriseMs != null && sunsetMs != null) {
                nowMs in sunriseMs until sunsetMs
            } else {
                fallbackIsDay
            }

            val hourlyPoints = ArrayList<HourlyForecastPoint>()
            val minEpoch = nowMs - 2 * 60 * 60 * 1_000L
            val maxEpoch = nowMs + 26 * 60 * 60 * 1_000L
            if (weatherDays != null) {
                for (dIdx in 0 until minOf(weatherDays.length(), 2)) {
                    val dayObj = weatherDays.optJSONObject(dIdx) ?: continue
                    val dayDate = runCatching { LocalDate.parse(dayObj.optString("date")) }.getOrNull() ?: continue
                    val dayAstro = dayObj.optJSONArray("astronomy")?.optJSONObject(0)
                    val daySunrise = dayAstro?.optString("sunrise")?.let { parseAmPmTimeOnDate(it, dayDate, zone) }
                    val daySunset = dayAstro?.optString("sunset")?.let { parseAmPmTimeOnDate(it, dayDate, zone) }
                    val slots = dayObj.optJSONArray("hourly") ?: continue
                    for (sIdx in 0 until slots.length()) {
                        val slot = slots.optJSONObject(sIdx) ?: continue
                        val hhmm = slot.optString("time").toIntOrNull() ?: continue
                        val hour = (hhmm / 100).coerceIn(0, 23)
                        val minute = (hhmm % 100).coerceIn(0, 59)
                        val epoch = dayDate.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
                        if (epoch < minEpoch || epoch > maxEpoch) continue
                        val hTemp = slot.optString("tempC").toDoubleOrNull() ?: continue
                        if (!hTemp.isFinite()) continue
                        val hCode = slot.optString("weatherCode").toIntOrNull() ?: -1
                        val hDay = if (daySunrise != null && daySunset != null) {
                            epoch in daySunrise until daySunset
                        } else {
                            hour in 6..18
                        }
                        hourlyPoints.add(
                            HourlyForecastPoint(
                                epochMs = epoch,
                                temperatureCelsius = hTemp,
                                condition = mapWwoCode(hCode),
                                isDay = hDay,
                            ),
                        )
                    }
                }
            }

            ParsedWeather(
                temperatureCelsius = tempC,
                condition = mapWwoCode(code),
                isDay = isDay,
                sunriseMs = sunriseMs,
                sunsetMs = sunsetMs,
                fallbackCity = city,
                providerName = "wttr.in",
                hourlyForecast = hourlyPoints.sortedBy { it.epochMs },
            )
        }.getOrNull()

        fun parseMetNoCurrent(
            json: String,
            nowMs: Long = System.currentTimeMillis(),
            fallbackIsDay: Boolean = true,
        ): ParsedWeather? = runCatching {
            val root = JSONObject(json)
            val series = root.optJSONObject("properties")
                ?.optJSONArray("timeseries") ?: return@runCatching null
            val first = series.optJSONObject(0)?.optJSONObject("data") ?: return@runCatching null
            val tempC = first.optJSONObject("instant")
                ?.optJSONObject("details")
                ?.optDouble("air_temperature", Double.NaN) ?: return@runCatching null
            if (!tempC.isFinite()) return@runCatching null
            val symbol = first.optJSONObject("next_1_hours")?.optJSONObject("summary")?.optString("symbol_code").orEmpty()
                .ifBlank {
                    first.optJSONObject("next_6_hours")?.optJSONObject("summary")?.optString("symbol_code").orEmpty()
                }
            val isDay = when {
                symbol.endsWith("_day") -> true
                symbol.endsWith("_night") -> false
                else -> fallbackIsDay
            }

            val hourlyPoints = ArrayList<HourlyForecastPoint>()
            val minEpoch = nowMs - 60 * 60 * 1_000L
            val maxEpoch = nowMs + 25 * 60 * 60 * 1_000L
            for (i in 0 until minOf(series.length(), 30)) {
                val entry = series.optJSONObject(i) ?: continue
                val epoch = runCatching { Instant.parse(entry.optString("time")).toEpochMilli() }.getOrNull() ?: continue
                if (epoch < minEpoch || epoch > maxEpoch) continue
                val data = entry.optJSONObject("data") ?: continue
                val hTemp = data.optJSONObject("instant")?.optJSONObject("details")
                    ?.optDouble("air_temperature", Double.NaN) ?: continue
                if (!hTemp.isFinite()) continue
                val hSymbol = data.optJSONObject("next_1_hours")?.optJSONObject("summary")?.optString("symbol_code").orEmpty()
                    .ifBlank { data.optJSONObject("next_6_hours")?.optJSONObject("summary")?.optString("symbol_code").orEmpty() }
                val hDay = when {
                    hSymbol.endsWith("_day") -> true
                    hSymbol.endsWith("_night") -> false
                    else -> fallbackIsDay
                }
                hourlyPoints.add(
                    HourlyForecastPoint(
                        epochMs = epoch,
                        temperatureCelsius = hTemp,
                        condition = mapMetNoSymbol(hSymbol),
                        isDay = hDay,
                    ),
                )
            }

            ParsedWeather(
                temperatureCelsius = tempC,
                condition = mapMetNoSymbol(symbol),
                isDay = isDay,
                providerName = "MET Norway",
                hourlyForecast = hourlyPoints.take(24),
            )
        }.getOrNull()

        fun parseNominatimPlace(json: String): AddressPlace? = runCatching {
            val root = JSONObject(json)
            val addr = root.optJSONObject("address") ?: return@runCatching null
            val city = selectBestCityName(
                primary = addr.optString("city"),
                secondary = addr.optString("town").ifBlank { addr.optString("county") },
                tertiary = addr.optString("state"),
            )
            val street = selectBestStreetName(
                thoroughfare = addr.optString("road")
                    .ifBlank { addr.optString("pedestrian") }
                    .ifBlank { addr.optString("residential") },
                subLocality = addr.optString("neighbourhood")
                    .ifBlank { addr.optString("suburb") },
                locality = city,
            )
            AddressPlace(cityName = city, streetName = street)
        }.getOrNull()

        fun parsePhotonPlace(json: String): AddressPlace? = runCatching {
            val root = JSONObject(json)
            val props = root.optJSONArray("features")
                ?.optJSONObject(0)
                ?.optJSONObject("properties") ?: return@runCatching null
            val city = selectBestCityName(
                primary = props.optString("city"),
                secondary = props.optString("county"),
                tertiary = props.optString("state"),
            )
            val street = selectBestStreetName(
                thoroughfare = props.optString("street").ifBlank { props.optString("name") },
                subLocality = props.optString("district").ifBlank { props.optString("locality") },
                locality = city,
            )
            AddressPlace(cityName = city, streetName = street)
        }.getOrNull()

        private fun parseIsoLocalDateTimeMs(raw: String, zoneId: ZoneId): Long? = runCatching {
            if (raw.isBlank()) return@runCatching null
            LocalDateTime.parse(raw).atZone(zoneId).toInstant().toEpochMilli()
        }.getOrNull()

        private fun parseAmPmTimeOnDate(raw: String, date: LocalDate, zoneId: ZoneId): Long? = runCatching {
            val cleaned = raw.trim().uppercase(Locale.US)
            if (cleaned.isBlank()) return@runCatching null
            val formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
            val time = LocalTime.parse(cleaned, formatter)
            date.atTime(time).atZone(zoneId).toInstant().toEpochMilli()
        }.getOrNull()

        /**
         * Offline NOAA solar sunrise/sunset calculator (accurate within ~1-2 min worldwide,
         * works with zero internet or VPN).
         */
        fun computeSolarTimes(
            latitude: Double,
            longitude: Double,
            epochMs: Long = System.currentTimeMillis(),
            timeZone: TimeZone = TimeZone.getDefault(),
        ): SolarTimes? {
            if (!latitude.isFinite() || !longitude.isFinite()) return null
            if (latitude < -89.8 || latitude > 89.8) return null
            val zoneId = timeZone.toZoneId()
            val date = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()
            val dayOfYear = date.dayOfYear.toDouble()
            val zenithDeg = 90.833

            fun calcUtcMinutes(isSunrise: Boolean): Double? {
                val baseHour = if (isSunrise) 6.0 else 18.0
                val lngHour = longitude / 15.0
                val t = dayOfYear + ((baseHour - lngHour) / 24.0)
                val meanAnomaly = (0.9856 * t) - 3.289
                var trueLong = meanAnomaly +
                    (1.916 * sin(Math.toRadians(meanAnomaly))) +
                    (0.020 * sin(Math.toRadians(2.0 * meanAnomaly))) +
                    282.634
                trueLong = ((trueLong % 360.0) + 360.0) % 360.0

                var rightAsc = Math.toDegrees(kotlin.math.atan(0.91764 * tan(Math.toRadians(trueLong))))
                rightAsc = ((rightAsc % 360.0) + 360.0) % 360.0
                val lQuadrant = floor(trueLong / 90.0) * 90.0
                val raQuadrant = floor(rightAsc / 90.0) * 90.0
                rightAsc = (rightAsc + (lQuadrant - raQuadrant)) / 15.0

                val sinDec = 0.39782 * sin(Math.toRadians(trueLong))
                val cosDec = cos(asin(sinDec))
                val cosH = (cos(Math.toRadians(zenithDeg)) - (sinDec * sin(Math.toRadians(latitude)))) /
                    (cosDec * cos(Math.toRadians(latitude)))
                if (cosH > 1.0 || cosH < -1.0) return null

                val hDeg = if (isSunrise) {
                    360.0 - Math.toDegrees(acos(cosH))
                } else {
                    Math.toDegrees(acos(cosH))
                }
                val hHours = hDeg / 15.0
                val localMeanTime = hHours + rightAsc - (0.06571 * t) - 6.622
                var utcHours = (localMeanTime - lngHour) % 24.0
                if (utcHours < 0.0) utcHours += 24.0
                return utcHours * 60.0
            }

            val sunriseUtcMin = calcUtcMinutes(isSunrise = true) ?: return null
            val sunsetUtcMin = calcUtcMinutes(isSunrise = false) ?: return null
            val utcDayStartMs = date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            val sunriseMs = utcDayStartMs + (sunriseUtcMin * 60_000.0).toLong()
            var sunsetMs = utcDayStartMs + (sunsetUtcMin * 60_000.0).toLong()
            if (sunsetMs <= sunriseMs) sunsetMs += 86_400_000L
            return SolarTimes(sunriseMs = sunriseMs, sunsetMs = sunsetMs)
        }

        fun formatClockTime(epochMs: Long?, use24Hour: Boolean, timeZone: TimeZone = TimeZone.getDefault()): String {
            if (epochMs == null) return "—"
            val zone = timeZone.toZoneId()
            val pattern = if (use24Hour) "HH:mm" else "h:mm a"
            val formatter = DateTimeFormatter.ofPattern(pattern, Locale.US)
            return Instant.ofEpochMilli(epochMs).atZone(zone).toLocalTime().format(formatter)
        }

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
