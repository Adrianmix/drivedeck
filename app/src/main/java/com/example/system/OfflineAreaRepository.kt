package com.example.system

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Persists downloaded city street packs, auto-cached driven streets, and 12–24 hour weather
 * forecasts under app-internal storage (`filesDir/offline_areas/`) so DriveDeck can display
 * street names and current-hour weather when offline.
 */
class OfflineAreaRepository(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val baseDir = File(context.applicationContext.filesDir, OFFLINE_DIR_NAME).apply {
        if (!exists()) mkdirs()
    }
    private val indexFile = File(baseDir, CITY_INDEX_FILE)
    private val latestWeatherFile = File(baseDir, LATEST_WEATHER_FILE)
    private val autoStreetsFile = File(baseDir, AUTO_STREETS_FILE)

    private val _cityPacks = MutableStateFlow<List<OfflineCityPack>>(emptyList())
    val cityPacks: StateFlow<List<OfflineCityPack>> = _cityPacks.asStateFlow()

    private val _weatherCache = MutableStateFlow(OfflineWeatherCache())
    val weatherCache: StateFlow<OfflineWeatherCache> = _weatherCache.asStateFlow()

    private val _autoCachedCount = MutableStateFlow(0)
    val autoCachedCount: StateFlow<Int> = _autoCachedCount.asStateFlow()

    private val _downloadState = MutableStateFlow(OfflineDownloadState())
    val downloadState: StateFlow<OfflineDownloadState> = _downloadState.asStateFlow()

    @Volatile
    private var autoStreetsMemory: List<CachedStreetSegment> = emptyList()

    @Volatile
    private var activePackIdLoaded: String = ""

    @Volatile
    private var activePackStreets: List<CachedStreetSegment> = emptyList()

    private val packWeatherMemoryCache = ConcurrentHashMap<String, OfflineWeatherCache>()

    init {
        scope.launch(Dispatchers.IO) {
            val loadedPacks = readFileSafe(indexFile)?.let(OfflineAreaUtils::decodeCityIndexJson).orEmpty()
            val loadedWeather = readFileSafe(latestWeatherFile)?.let(OfflineAreaUtils::decodeWeatherCacheJson)
                ?: OfflineWeatherCache()
            val loadedAuto = readFileSafe(autoStreetsFile)?.let(OfflineAreaUtils::decodeStreetPackJson).orEmpty()
            _cityPacks.value = loadedPacks
            _weatherCache.value = loadedWeather
            autoStreetsMemory = loadedAuto
            _autoCachedCount.value = loadedAuto.size
        }
    }

    fun setDownloadRadiusKm(radiusKm: Int) {
        val sanitized = OfflineAreaUtils.sanitizeRadiusKm(radiusKm)
        _downloadState.update { it.copy(radiusKm = sanitized, lastError = "") }
    }

    fun clearDownloadError() {
        _downloadState.update { it.copy(lastError = "") }
    }

    fun saveWeatherForecast(
        latitude: Double,
        longitude: Double,
        cityName: String,
        providerName: String,
        points: List<HourlyForecastPoint>,
        updatedAtMs: Long = System.currentTimeMillis(),
    ) {
        if (points.isEmpty()) return
        val cache = OfflineWeatherCache(
            centerLat = latitude,
            centerLon = longitude,
            cityName = cityName.trim(),
            updatedAtMs = updatedAtMs,
            providerName = providerName.trim(),
            points = points.sortedBy { it.epochMs },
        )
        _weatherCache.value = cache
        scope.launch(Dispatchers.IO) {
            writeAtomic(latestWeatherFile, OfflineAreaUtils.encodeWeatherCacheJson(cache))
        }
    }

    fun getOfflineWeatherForNow(
        latitude: Double,
        longitude: Double,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<OfflineWeatherCache, HourlyForecastPoint>? {
        val primary = _weatherCache.value
        if (OfflineAreaUtils.isWeatherCacheFresh(primary, latitude, longitude, nowMs)) {
            val match = OfflineAreaUtils.selectHourlyForecast(primary.points, nowMs)
            if (match != null) return primary to match
        }
        // Fallback to the closest downloaded city pack's saved forecast if user drove to another saved city.
        val matchingPack = findContainingCityPack(latitude, longitude) ?: return null
        val packCache = packWeatherMemoryCache[matchingPack.id] ?: run {
            val packWeatherFile = File(baseDir, OfflineAreaUtils.buildCityWeatherFilename(matchingPack.id))
            val loaded = readFileSafe(packWeatherFile)?.let(OfflineAreaUtils::decodeWeatherCacheJson) ?: return null
            packWeatherMemoryCache[matchingPack.id] = loaded
            loaded
        }
        if (!OfflineAreaUtils.isWeatherCacheFresh(packCache, latitude, longitude, nowMs)) return null
        val match = OfflineAreaUtils.selectHourlyForecast(packCache.points, nowMs) ?: return null
        return packCache to match
    }

    fun recordVisitedStreet(
        latitude: Double,
        longitude: Double,
        streetName: String,
        cityName: String,
    ) {
        if (!latitude.isFinite() || !longitude.isFinite()) return
        val cleanStreet = streetName.trim()
        if (cleanStreet.isEmpty()) return
        if (cleanStreet.equals(cityName.trim(), ignoreCase = true)) return

        val updated = OfflineAreaUtils.appendAutoCachedStreet(
            existing = autoStreetsMemory,
            newStreet = CachedStreetSegment(
                name = cleanStreet,
                lat = latitude,
                lon = longitude,
                cityName = cityName.trim(),
            ),
        )
        if (updated === autoStreetsMemory) return
        autoStreetsMemory = updated
        _autoCachedCount.value = updated.size
        scope.launch(Dispatchers.IO) {
            writeAtomic(autoStreetsFile, OfflineAreaUtils.encodeStreetPackJson(updated))
        }
    }

    suspend fun lookupOfflineStreet(
        latitude: Double,
        longitude: Double,
    ): WeatherTracker.AddressPlace? = withContext(Dispatchers.IO) {
        if (!latitude.isFinite() || !longitude.isFinite()) return@withContext null

        val pack = findContainingCityPack(latitude, longitude)
        if (pack != null) {
            val streets = loadPackStreetsCached(pack.id)
            val hit = OfflineAreaUtils.findNearestStreet(latitude, longitude, streets)
            if (hit != null) {
                return@withContext WeatherTracker.AddressPlace(
                    cityName = hit.cityName.ifBlank { pack.cityName },
                    streetName = hit.name,
                )
            }
        }

        val autoHit = OfflineAreaUtils.findNearestStreet(latitude, longitude, autoStreetsMemory)
        if (autoHit != null) {
            return@withContext WeatherTracker.AddressPlace(
                cityName = autoHit.cityName,
                streetName = autoHit.name,
            )
        }

        if (pack != null && pack.cityName.isNotBlank()) {
            return@withContext WeatherTracker.AddressPlace(
                cityName = pack.cityName,
                streetName = "",
            )
        }
        null
    }

    suspend fun downloadCityArea(
        latitude: Double,
        longitude: Double,
        radiusKm: Int,
        cityHint: String,
        fetchForecast: suspend (Double, Double, Long) -> WeatherTracker.ParsedWeather?,
        resolveCityName: suspend (Double, Double) -> String,
    ): Result<OfflineCityPack> = withContext(Dispatchers.IO) {
        if (_downloadState.value.isDownloading) {
            return@withContext Result.failure(IllegalStateException("A download is already in progress"))
        }
        val safeRadiusKm = OfflineAreaUtils.sanitizeRadiusKm(radiusKm)
        val nowMs = System.currentTimeMillis()
        _downloadState.update {
            it.copy(
                isDownloading = true,
                activeCityId = "",
                activeLabel = cityHint.ifBlank { "Resolving city…" },
                lastError = "",
                radiusKm = safeRadiusKm,
            )
        }
        try {
            val resolvedCity = cityHint.trim().ifBlank { resolveCityName(latitude, longitude).trim() }
            val displayCity = resolvedCity.ifBlank {
                String.format(Locale.US, "%.2f, %.2f", latitude, longitude)
            }
            val packId = OfflineAreaUtils.buildCityPackId(latitude, longitude, displayCity)
            _downloadState.update {
                it.copy(activeCityId = packId, activeLabel = "Downloading streets for $displayCity…")
            }

            val query = OfflineAreaUtils.buildOverpassStreetQuery(
                lat = latitude,
                lon = longitude,
                radiusMeters = safeRadiusKm * 1_000,
            )
            val preferLocal = Locale.getDefault().language.equals("fa", ignoreCase = true) ||
                Locale.getDefault().language.equals("ar", ignoreCase = true)
            val streetsJson = fetchOverpassWithFallback(query)
                ?: return@withContext failDownload("Could not reach map servers. Check connection or VPN and retry.")

            val streets = OfflineAreaUtils.parseOverpassStreets(
                json = streetsJson,
                fallbackCity = displayCity,
                preferLocalName = preferLocal,
            )
            if (streets.isEmpty()) {
                return@withContext failDownload("No named streets found within $safeRadiusKm km of $displayCity.")
            }

            _downloadState.update {
                it.copy(activeLabel = "Caching 12h+ weather for $displayCity…")
            }
            val weatherResult = fetchForecast(latitude, longitude, nowMs)
            val forecastPoints = weatherResult?.hourlyForecast.orEmpty()
            val streetsEncoded = OfflineAreaUtils.encodeStreetPackJson(streets)
            val streetsFile = File(baseDir, OfflineAreaUtils.buildCityStreetsFilename(packId))
            writeAtomic(streetsFile, streetsEncoded)

            var weatherBytes = 0L
            if (forecastPoints.isNotEmpty()) {
                val cityWeather = OfflineWeatherCache(
                    centerLat = latitude,
                    centerLon = longitude,
                    cityName = displayCity,
                    updatedAtMs = nowMs,
                    providerName = weatherResult?.providerName.orEmpty(),
                    points = forecastPoints,
                )
                val weatherEncoded = OfflineAreaUtils.encodeWeatherCacheJson(cityWeather)
                val weatherFile = File(baseDir, OfflineAreaUtils.buildCityWeatherFilename(packId))
                writeAtomic(weatherFile, weatherEncoded)
                weatherBytes = weatherEncoded.toByteArray(Charsets.UTF_8).size.toLong()
                // Also update the active latest weather cache so offline fallback works right away.
                _weatherCache.value = cityWeather
                writeAtomic(latestWeatherFile, weatherEncoded)
            }

            val totalBytes = streetsEncoded.toByteArray(Charsets.UTF_8).size.toLong() + weatherBytes
            val pack = OfflineCityPack(
                id = packId,
                cityName = displayCity,
                centerLat = latitude,
                centerLon = longitude,
                radiusKm = safeRadiusKm,
                streetCount = streets.size,
                storageBytes = totalBytes,
                downloadedAtMs = nowMs,
                weatherUpdatedAtMs = if (forecastPoints.isNotEmpty()) nowMs else 0L,
                forecastCount = forecastPoints.size,
            )

            activePackIdLoaded = packId
            activePackStreets = streets

            val updatedList = (listOf(pack) + _cityPacks.value.filterNot { it.id == packId })
                .sortedByDescending { it.downloadedAtMs }
            _cityPacks.value = updatedList
            writeAtomic(indexFile, OfflineAreaUtils.encodeCityIndexJson(updatedList))

            _downloadState.update {
                it.copy(isDownloading = false, activeCityId = "", activeLabel = "", lastError = "")
            }
            Result.success(pack)
        } catch (t: Throwable) {
            failDownload(t.message ?: "Download failed")
        }
    }

    suspend fun refreshCityPack(
        packId: String,
        fetchForecast: suspend (Double, Double, Long) -> WeatherTracker.ParsedWeather?,
        resolveCityName: suspend (Double, Double) -> String,
    ): Result<OfflineCityPack> {
        val existing = _cityPacks.value.firstOrNull { it.id == packId }
            ?: return Result.failure(IllegalArgumentException("City pack not found"))
        return downloadCityArea(
            latitude = existing.centerLat,
            longitude = existing.centerLon,
            radiusKm = existing.radiusKm,
            cityHint = existing.cityName,
            fetchForecast = fetchForecast,
            resolveCityName = resolveCityName,
        )
    }

    fun deleteCityPack(packId: String) {
        val updated = _cityPacks.value.filterNot { it.id == packId }
        if (updated.size == _cityPacks.value.size) return
        _cityPacks.value = updated
        packWeatherMemoryCache.remove(packId)
        if (activePackIdLoaded == packId) {
            activePackIdLoaded = ""
            activePackStreets = emptyList()
        }
        scope.launch(Dispatchers.IO) {
            runCatching { File(baseDir, OfflineAreaUtils.buildCityStreetsFilename(packId)).delete() }
            runCatching { File(baseDir, OfflineAreaUtils.buildCityWeatherFilename(packId)).delete() }
            writeAtomic(indexFile, OfflineAreaUtils.encodeCityIndexJson(updated))
        }
    }

    fun clearAutoCachedStreets() {
        autoStreetsMemory = emptyList()
        _autoCachedCount.value = 0
        scope.launch(Dispatchers.IO) {
            runCatching { autoStreetsFile.delete() }
        }
    }

    private fun failDownload(message: String): Result<OfflineCityPack> {
        _downloadState.update {
            it.copy(
                isDownloading = false,
                activeCityId = "",
                activeLabel = "",
                lastError = message,
            )
        }
        return Result.failure(RuntimeException(message))
    }

    private fun findContainingCityPack(lat: Double, lon: Double): OfflineCityPack? =
        _cityPacks.value
            .mapNotNull { pack ->
                val distKm = WeatherTracker.distanceKm(pack.centerLat, pack.centerLon, lat, lon)
                if (distKm <= pack.radiusKm + 2.0) pack to distKm else null
            }
            .minByOrNull { it.second }
            ?.first

    private fun loadPackStreetsCached(packId: String): List<CachedStreetSegment> {
        if (activePackIdLoaded == packId && activePackStreets.isNotEmpty()) {
            return activePackStreets
        }
        val file = File(baseDir, OfflineAreaUtils.buildCityStreetsFilename(packId))
        val loaded = readFileSafe(file)?.let(OfflineAreaUtils::decodeStreetPackJson).orEmpty()
        activePackIdLoaded = packId
        activePackStreets = loaded
        return loaded
    }

    private fun fetchOverpassWithFallback(query: String): String? {
        val body = "data=" + URLEncoder.encode(query, Charsets.UTF_8.name())
        val payload = body.toByteArray(Charsets.UTF_8)
        for (endpoint in OfflineAreaUtils.OVERPASS_ENDPOINTS) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = OVERPASS_TIMEOUT_MS
                    readTimeout = OVERPASS_READ_TIMEOUT_MS
                    useCaches = false
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", AppNetworkConstants.USER_AGENT)
                }
                connection.outputStream.use { it.write(payload) }
                if (connection.responseCode in 200..299) {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    if (response.contains("\"elements\"")) {
                        return response
                    }
                }
            } catch (_: Exception) {
                // Try next Overpass mirror.
            } finally {
                connection?.disconnect()
            }
        }
        return null
    }

    private fun readFileSafe(file: File): String? = runCatching {
        if (!file.exists()) null else file.readText(Charsets.UTF_8)
    }.getOrNull()

    private fun writeAtomic(target: File, content: String) {
        runCatching {
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(content, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(content, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    companion object {
        private const val OFFLINE_DIR_NAME = "offline_areas"
        private const val CITY_INDEX_FILE = "cities_index.json"
        private const val LATEST_WEATHER_FILE = "weather_forecast.json"
        private const val AUTO_STREETS_FILE = "streets_auto.json"
        private const val OVERPASS_TIMEOUT_MS = 8_000
        private const val OVERPASS_READ_TIMEOUT_MS = 25_000
    }
}
