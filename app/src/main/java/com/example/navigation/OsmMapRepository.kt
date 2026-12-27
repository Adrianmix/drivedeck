package com.example.navigation

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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

/**
 * Keyless OpenStreetMap raster tile loader (memory + bounded disk cache),
 * Nominatim/Photon destination search, and OSRM turn-by-turn routing repository.
 */
class OsmMapRepository(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val tileCacheDir = File(context.applicationContext.filesDir, TILE_CACHE_DIR).apply {
        if (!exists()) mkdirs()
    }
    private val tileMemoryCache = LruCache<String, ImageBitmap>(MEMORY_TILE_LIMIT)
    private val inFlightTiles = HashSet<String>()

    private val _tileVersion = MutableStateFlow(0L)
    val tileVersion: StateFlow<Long> = _tileVersion.asStateFlow()

    private val _uiState = MutableStateFlow(OsmMapUiState())
    val uiState: StateFlow<OsmMapUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var routeJob: Job? = null
    private var writesSincePrune = 0

    fun getCachedTile(zoom: Int, x: Int, y: Int): ImageBitmap? {
        val key = OsmMapMath.buildTileCacheKey(zoom, x, y)
        return synchronized(tileMemoryCache) { tileMemoryCache.get(key) }
    }

    fun requestTile(zoom: Int, x: Int, y: Int) {
        if (!OsmMapMath.isValidTileY(y, zoom)) return
        val wrappedX = OsmMapMath.wrapTileX(x, zoom)
        val key = OsmMapMath.buildTileCacheKey(zoom, wrappedX, y)
        synchronized(tileMemoryCache) {
            if (tileMemoryCache.get(key) != null) return
        }
        synchronized(inFlightTiles) {
            if (!inFlightTiles.add(key)) return
        }
        scope.launch(Dispatchers.IO) {
            try {
                val diskFile = File(tileCacheDir, "$key.png")
                val bytes = if (diskFile.exists() && diskFile.length() > 0L) {
                    runCatching {
                        diskFile.setLastModified(System.currentTimeMillis())
                        diskFile.readBytes()
                    }.getOrNull()
                } else {
                    downloadTileBytes(zoom, wrappedX, y)?.also { downloaded ->
                        runCatching {
                            diskFile.writeBytes(downloaded)
                            maybePruneDiskCache()
                        }
                    }
                }
                if (bytes != null) {
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bitmap != null) {
                        bitmap.prepareToDraw()
                        synchronized(tileMemoryCache) {
                            tileMemoryCache.put(key, bitmap.asImageBitmap())
                        }
                        _tileVersion.update { it + 1L }
                    }
                }
            } finally {
                synchronized(inFlightTiles) { inFlightTiles.remove(key) }
            }
        }
    }

    fun updateQuery(query: String) {
        _uiState.update { it.copy(query = query, searchError = "") }
        if (query.isBlank()) {
            searchJob?.cancel()
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false, searchError = "") }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(query = "", searchResults = emptyList(), isSearching = false, searchError = "") }
    }

    fun toggleStepsExpanded() {
        _uiState.update { it.copy(isStepsExpanded = !it.isStepsExpanded) }
    }

    fun clearRoute() {
        routeJob?.cancel()
        _uiState.update {
            it.copy(
                activeRoute = null,
                isRouting = false,
                routeError = "",
                nextStepIndex = 0,
                remainingDistanceMeters = 0.0,
                remainingDurationSeconds = 0.0,
                distanceToNextTurnMeters = 0.0,
                isStepsExpanded = false,
            )
        }
    }

    fun searchPlaces(rawQuery: String, nearLat: Double?, nearLon: Double?) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return
        searchJob?.cancel()
        _uiState.update { it.copy(isSearching = true, searchError = "", searchResults = emptyList()) }
        searchJob = scope.launch {
            val results = withContext(Dispatchers.IO) {
                val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
                val nominatimUrl = buildString {
                    append("https://nominatim.openstreetmap.org/search?format=json&limit=6&addressdetails=0&q=")
                    append(encoded)
                    if (nearLat != null && nearLon != null) {
                        val viewbox = String.format(
                            Locale.US,
                            "%.3f,%.3f,%.3f,%.3f",
                            nearLon - 0.6,
                            nearLat + 0.6,
                            nearLon + 0.6,
                            nearLat - 0.6,
                        )
                        append("&viewbox=$viewbox")
                    }
                }
                val fromNominatim = httpGet(nominatimUrl)?.let(OsmMapMath::parseNominatimSearch).orEmpty()
                if (fromNominatim.isNotEmpty()) {
                    return@withContext fromNominatim
                }
                val photonUrl = buildString {
                    append("https://photon.komoot.io/api/?limit=6&q=")
                    append(encoded)
                    if (nearLat != null && nearLon != null) {
                        append(String.format(Locale.US, "&lat=%.4f&lon=%.4f", nearLat, nearLon))
                    }
                }
                httpGet(photonUrl)?.let(OsmMapMath::parsePhotonSearch).orEmpty()
            }
            _uiState.update {
                it.copy(
                    isSearching = false,
                    searchResults = results,
                    searchError = if (results.isEmpty()) "No places found. Try another name or check connection." else "",
                )
            }
        }
    }

    fun requestRoute(
        from: GeoPoint,
        to: GeoPoint,
        destinationName: String,
    ) {
        routeJob?.cancel()
        _uiState.update {
            it.copy(
                isRouting = true,
                routeError = "",
                searchResults = emptyList(),
                isStepsExpanded = false,
            )
        }
        routeJob = scope.launch {
            val route = withContext(Dispatchers.IO) {
                val coords = String.format(
                    Locale.US,
                    "%.6f,%.6f;%.6f,%.6f",
                    from.lon,
                    from.lat,
                    to.lon,
                    to.lat,
                )
                for (base in OSRM_ENDPOINTS) {
                    val url = "$base$coords?overview=full&geometries=geojson&steps=true"
                    val parsed = httpGet(url)?.let { OsmMapMath.parseOsrmRoute(it, destinationName, to) }
                    if (parsed != null) return@withContext parsed
                }
                null
            }
            if (route != null) {
                val (stepIdx, distToTurn, remaining) = OsmMapMath.computeRouteProgress(from, route)
                _uiState.update {
                    it.copy(
                        isRouting = false,
                        routeError = "",
                        activeRoute = route,
                        nextStepIndex = stepIdx,
                        distanceToNextTurnMeters = distToTurn,
                        remainingDistanceMeters = remaining.first,
                        remainingDurationSeconds = remaining.second,
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isRouting = false,
                        routeError = "Could not load directions. Check connection or VPN.",
                    )
                }
            }
        }
    }

    fun onLocationUpdated(latitude: Double?, longitude: Double?) {
        val route = _uiState.value.activeRoute ?: return
        if (latitude == null || longitude == null) return
        val (stepIdx, distToTurn, remaining) = OsmMapMath.computeRouteProgress(
            GeoPoint(latitude, longitude),
            route,
        )
        _uiState.update {
            it.copy(
                nextStepIndex = stepIdx,
                distanceToNextTurnMeters = distToTurn,
                remainingDistanceMeters = remaining.first,
                remainingDurationSeconds = remaining.second,
            )
        }
    }

    fun cancelPending() {
        searchJob?.cancel()
        routeJob?.cancel()
    }

    private fun downloadTileBytes(zoom: Int, x: Int, y: Int): ByteArray? {
        for (template in TILE_ENDPOINTS) {
            val url = template
                .replace("{z}", zoom.toString())
                .replace("{x}", x.toString())
                .replace("{y}", y.toString())
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TILE_CONNECT_TIMEOUT_MS
                    readTimeout = TILE_READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "image/png,*/*")
                }
                if (conn.responseCode in 200..299) {
                    val bytes = conn.inputStream.use { it.readBytes() }
                    if (bytes.size > 100) return bytes
                }
            } catch (_: Exception) {
                // Fall back to mirror server.
            } finally {
                conn?.disconnect()
            }
        }
        return null
    }

    private fun httpGet(url: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = API_TIMEOUT_MS
                readTimeout = API_READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Accept-Language", Locale.getDefault().language.ifBlank { "en" })
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun maybePruneDiskCache() {
        if (++writesSincePrune < 25) return
        writesSincePrune = 0
        runCatching {
            val files = tileCacheDir.listFiles()?.filter { it.isFile } ?: return
            if (files.size <= DISK_TILE_LIMIT) return
            files.sortedBy { it.lastModified() }
                .take(files.size - DISK_TILE_KEEP_AFTER_PRUNE)
                .forEach { it.delete() }
        }
    }

    companion object {
        private const val TILE_CACHE_DIR = "osm_tiles"
        private const val MEMORY_TILE_LIMIT = 96
        private const val DISK_TILE_LIMIT = 380
        private const val DISK_TILE_KEEP_AFTER_PRUNE = 300
        private const val TILE_CONNECT_TIMEOUT_MS = 5_000
        private const val TILE_READ_TIMEOUT_MS = 8_000
        private const val API_TIMEOUT_MS = 7_000
        private const val API_READ_TIMEOUT_MS = 12_000
        private const val USER_AGENT = "DriveDeck/3.10 (m.pouhassani@gmail.com)"

        private val TILE_ENDPOINTS = listOf(
            "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
            "https://a.tile.openstreetmap.fr/osmfr/{z}/{x}/{y}.png",
        )
        private val OSRM_ENDPOINTS = listOf(
            "https://router.project-osrm.org/route/v1/driving/",
            "https://routing.openstreetmap.de/routed-car/route/v1/driving/",
        )
    }
}
