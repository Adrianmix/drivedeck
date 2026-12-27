package com.example.system

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Single hourly forecast entry cached locally for offline weather display.
 */
@Immutable
data class HourlyForecastPoint(
    val epochMs: Long,
    val temperatureCelsius: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
)

/**
 * Compact road-name anchor point stored per downloaded city or auto-cached drive route.
 */
@Immutable
data class CachedStreetSegment(
    val name: String,
    val lat: Double,
    val lon: Double,
    val cityName: String = "",
)

/**
 * Metadata entry for a downloaded city area shown in App Settings → Driving → Offline Areas.
 */
@Immutable
data class OfflineCityPack(
    val id: String,
    val cityName: String,
    val centerLat: Double,
    val centerLon: Double,
    val radiusKm: Int,
    val streetCount: Int,
    val storageBytes: Long,
    val downloadedAtMs: Long,
    val weatherUpdatedAtMs: Long,
    val forecastCount: Int,
)

@Immutable
data class OfflineWeatherCache(
    val centerLat: Double = 0.0,
    val centerLon: Double = 0.0,
    val cityName: String = "",
    val updatedAtMs: Long = 0L,
    val providerName: String = "",
    val points: List<HourlyForecastPoint> = emptyList(),
) {
    val hasForecast: Boolean
        get() = points.isNotEmpty()
}

@Immutable
data class OfflineDownloadState(
    val isDownloading: Boolean = false,
    val activeCityId: String = "",
    val activeLabel: String = "",
    val lastError: String = "",
    val radiusKm: Int = OfflineAreaUtils.DEFAULT_RADIUS_KM,
)

object OfflineAreaUtils {
    const val DEFAULT_RADIUS_KM = 10
    val RADIUS_OPTIONS_KM: List<Int> = listOf(5, 10, 15)
    const val MAX_FORECAST_AGE_MS = 24 * 60 * 60 * 1000L
    const val MAX_FORECAST_POINT_MATCH_DIFF_MS = 2 * 60 * 60 * 1000L
    const val MAX_WEATHER_CACHE_DISTANCE_KM = 80.0
    const val MAX_STREET_MATCH_DISTANCE_KM = 0.4
    const val AUTO_CACHE_DEDUPE_DISTANCE_KM = 0.12
    const val MAX_AUTO_CACHED_STREETS = 400
    const val MAX_CITY_PACK_STREETS = 4500

    val OVERPASS_ENDPOINTS: List<String> = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
    )

    fun buildOverpassStreetQuery(lat: Double, lon: Double, radiusMeters: Int): String {
        val safeRadius = radiusMeters.coerceIn(1_000, 20_000)
        return String.format(
            Locale.US,
            "[out:json][timeout:20];way(around:%d,%.5f,%.5f)[\"highway\"][\"name\"];out center tags qt;",
            safeRadius,
            lat,
            lon,
        )
    }

    fun parseOverpassStreets(
        json: String,
        fallbackCity: String = "",
        preferLocalName: Boolean = true,
        maxItems: Int = MAX_CITY_PACK_STREETS,
    ): List<CachedStreetSegment> = runCatching {
        val root = JSONObject(json)
        val elements = root.optJSONArray("elements") ?: return@runCatching emptyList()
        val seenKeys = HashSet<String>(min(elements.length(), maxItems))
        val out = ArrayList<CachedStreetSegment>(min(elements.length(), maxItems))

        for (i in 0 until elements.length()) {
            if (out.size >= maxItems) break
            val el = elements.optJSONObject(i) ?: continue
            val tags = el.optJSONObject("tags") ?: continue
            val name = selectRoadName(tags, preferLocalName)
            if (name.isBlank()) continue

            val center = el.optJSONObject("center")
            val lat = center?.optDouble("lat", Double.NaN) ?: el.optDouble("lat", Double.NaN)
            val lon = center?.optDouble("lon", Double.NaN) ?: el.optDouble("lon", Double.NaN)
            if (!lat.isFinite() || !lon.isFinite()) continue

            // Deduplicate identical road names inside ~110 m grid cells to keep packs compact.
            val gridLat = (lat * 1_000.0).roundToInt()
            val gridLon = (lon * 1_000.0).roundToInt()
            val key = "${name.lowercase(Locale.ROOT)}|$gridLat|$gridLon"
            if (!seenKeys.add(key)) continue

            out.add(
                CachedStreetSegment(
                    name = name,
                    lat = lat,
                    lon = lon,
                    cityName = fallbackCity.trim(),
                ),
            )
        }
        out
    }.getOrDefault(emptyList())

    private fun selectRoadName(tags: JSONObject, preferLocalName: Boolean): String {
        val local = tags.optString("name").trim()
        val fa = tags.optString("name:fa").trim()
        val en = tags.optString("name:en").trim()
        return if (preferLocalName) {
            local.ifBlank { fa }.ifBlank { en }
        } else {
            en.ifBlank { local }.ifBlank { fa }
        }
    }

    fun selectHourlyForecast(
        points: List<HourlyForecastPoint>,
        nowMs: Long,
        maxDiffMs: Long = MAX_FORECAST_POINT_MATCH_DIFF_MS,
    ): HourlyForecastPoint? {
        if (points.isEmpty()) return null
        val nearest = points.minByOrNull { abs(it.epochMs - nowMs) } ?: return null
        return if (abs(nearest.epochMs - nowMs) <= maxDiffMs) nearest else null
    }

    fun findNearestStreet(
        lat: Double,
        lon: Double,
        streets: List<CachedStreetSegment>,
        maxDistanceKm: Double = MAX_STREET_MATCH_DISTANCE_KM,
    ): CachedStreetSegment? {
        if (!lat.isFinite() || !lon.isFinite() || streets.isEmpty()) return null
        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.1)
        var best: CachedStreetSegment? = null
        var bestDistKm = maxDistanceKm

        for (street in streets) {
            // Fast equirectangular approximation accurate to <1% at city-scale distances.
            val dLatKm = (street.lat - lat) * 111.32
            val dLonKm = (street.lon - lon) * 111.32 * cosLat
            val approxDistKm = kotlin.math.sqrt(dLatKm * dLatKm + dLonKm * dLonKm)
            if (approxDistKm <= bestDistKm) {
                bestDistKm = approxDistKm
                best = street
            }
        }
        return best
    }

    fun buildCityPackId(lat: Double, lon: Double, cityName: String): String {
        val clean = cityName.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), "_")
            .trim('_')
        if (clean.isNotEmpty()) {
            return clean.take(40)
        }
        return String.format(Locale.US, "area_%.2f_%.2f", lat, lon)
            .replace('.', '_')
            .replace('-', 'm')
    }

    fun formatStorageSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1_024L -> "$safe B"
            safe < 1_024L * 1_024L -> String.format(Locale.US, "%.0f KB", safe / 1_024.0)
            else -> String.format(Locale.US, "%.1f MB", safe / (1_024.0 * 1_024.0))
        }
    }

    fun countRemainingForecastHours(points: List<HourlyForecastPoint>, nowMs: Long): Int {
        if (points.isEmpty()) return 0
        val cutoff = nowMs - (30 * 60 * 1_000L)
        return points.count { it.epochMs >= cutoff }.coerceAtLeast(0)
    }

    fun encodeWeatherCacheJson(cache: OfflineWeatherCache): String {
        val arr = JSONArray()
        cache.points.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("t", p.epochMs)
                    put("c", p.temperatureCelsius)
                    put("w", p.condition.name)
                    put("d", p.isDay)
                },
            )
        }
        return JSONObject().apply {
            put("lat", cache.centerLat)
            put("lon", cache.centerLon)
            put("city", cache.cityName)
            put("updatedAtMs", cache.updatedAtMs)
            put("provider", cache.providerName)
            put("points", arr)
        }.toString()
    }

    fun decodeWeatherCacheJson(rawJson: String): OfflineWeatherCache {
        if (rawJson.isBlank()) return OfflineWeatherCache()
        return runCatching {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("points") ?: JSONArray()
            val points = ArrayList<HourlyForecastPoint>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val temp = obj.optDouble("c", Double.NaN)
                if (!temp.isFinite()) continue
                val cond = WeatherCondition.entries.firstOrNull {
                    it.name == obj.optString("w")
                } ?: WeatherCondition.UNKNOWN
                points.add(
                    HourlyForecastPoint(
                        epochMs = obj.optLong("t", 0L),
                        temperatureCelsius = temp,
                        condition = cond,
                        isDay = obj.optBoolean("d", true),
                    ),
                )
            }
            OfflineWeatherCache(
                centerLat = root.optDouble("lat", 0.0),
                centerLon = root.optDouble("lon", 0.0),
                cityName = root.optString("city"),
                updatedAtMs = root.optLong("updatedAtMs", 0L),
                providerName = root.optString("provider"),
                points = points.sortedBy { it.epochMs },
            )
        }.getOrDefault(OfflineWeatherCache())
    }

    fun encodeCityIndexJson(packs: List<OfflineCityPack>): String {
        val arr = JSONArray()
        packs.forEach { pack ->
            arr.put(
                JSONObject().apply {
                    put("id", pack.id)
                    put("cityName", pack.cityName)
                    put("centerLat", pack.centerLat)
                    put("centerLon", pack.centerLon)
                    put("radiusKm", pack.radiusKm)
                    put("streetCount", pack.streetCount)
                    put("storageBytes", pack.storageBytes)
                    put("downloadedAtMs", pack.downloadedAtMs)
                    put("weatherUpdatedAtMs", pack.weatherUpdatedAtMs)
                    put("forecastCount", pack.forecastCount)
                },
            )
        }
        return arr.toString()
    }

    fun decodeCityIndexJson(rawJson: String): List<OfflineCityPack> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    if (id.isEmpty()) continue
                    add(
                        OfflineCityPack(
                            id = id,
                            cityName = obj.optString("cityName"),
                            centerLat = obj.optDouble("centerLat", 0.0),
                            centerLon = obj.optDouble("centerLon", 0.0),
                            radiusKm = obj.optInt("radiusKm", DEFAULT_RADIUS_KM).coerceIn(1, 30),
                            streetCount = obj.optInt("streetCount", 0).coerceAtLeast(0),
                            storageBytes = obj.optLong("storageBytes", 0L).coerceAtLeast(0L),
                            downloadedAtMs = obj.optLong("downloadedAtMs", 0L),
                            weatherUpdatedAtMs = obj.optLong("weatherUpdatedAtMs", 0L),
                            forecastCount = obj.optInt("forecastCount", 0).coerceAtLeast(0),
                        ),
                    )
                }
            }.sortedByDescending { it.downloadedAtMs }
        }.getOrDefault(emptyList())
    }

    fun encodeStreetPackJson(streets: List<CachedStreetSegment>): String {
        val arr = JSONArray()
        streets.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("n", s.name)
                    put("a", ((s.lat * 100_000.0).roundToInt()) / 100_000.0)
                    put("o", ((s.lon * 100_000.0).roundToInt()) / 100_000.0)
                    if (s.cityName.isNotBlank()) put("c", s.cityName)
                },
            )
        }
        return arr.toString()
    }

    fun decodeStreetPackJson(rawJson: String): List<CachedStreetSegment> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            val out = ArrayList<CachedStreetSegment>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("n").trim()
                if (name.isEmpty()) continue
                val lat = obj.optDouble("a", Double.NaN)
                val lon = obj.optDouble("o", Double.NaN)
                if (!lat.isFinite() || !lon.isFinite()) continue
                out.add(
                    CachedStreetSegment(
                        name = name,
                        lat = lat,
                        lon = lon,
                        cityName = obj.optString("c"),
                    ),
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    fun appendAutoCachedStreet(
        existing: List<CachedStreetSegment>,
        newStreet: CachedStreetSegment,
        maxItems: Int = MAX_AUTO_CACHED_STREETS,
    ): List<CachedStreetSegment> {
        val name = newStreet.name.trim()
        if (name.isEmpty()) return existing
        val isDuplicateNear = existing.any { item ->
            item.name.equals(name, ignoreCase = true) &&
                WeatherTracker.distanceKm(item.lat, item.lon, newStreet.lat, newStreet.lon) <
                AUTO_CACHE_DEDUPE_DISTANCE_KM
        }
        if (isDuplicateNear) return existing
        val cleaned = newStreet.copy(name = name, cityName = newStreet.cityName.trim())
        return (listOf(cleaned) + existing).take(maxItems)
    }

    fun sanitizeRadiusKm(radiusKm: Int): Int =
        RADIUS_OPTIONS_KM.minByOrNull { abs(it - radiusKm) } ?: DEFAULT_RADIUS_KM

    fun isWeatherCacheFresh(
        cache: OfflineWeatherCache,
        lat: Double,
        lon: Double,
        nowMs: Long,
    ): Boolean {
        if (!cache.hasForecast) return false
        if (nowMs - cache.updatedAtMs > MAX_FORECAST_AGE_MS &&
            selectHourlyForecast(cache.points, nowMs) == null
        ) {
            return false
        }
        val dist = WeatherTracker.distanceKm(cache.centerLat, cache.centerLon, lat, lon)
        return dist <= MAX_WEATHER_CACHE_DISTANCE_KM
    }

    fun buildCityWeatherFilename(packId: String): String =
        "weather_${packId.hashCode().toUInt().toString(16)}.json"

    fun buildCityStreetsFilename(packId: String): String =
        "streets_${packId.hashCode().toUInt().toString(16)}.json"
}
