package com.example.navigation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.BuildConfig
import com.example.system.AppNetworkConstants
import com.example.system.DevicePerformance
import com.example.system.RouteProviderOption
import com.example.system.ServiceEndpointPinger
import com.example.system.ServicePingResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class OsmCachedTile(
    val bitmap: ImageBitmap,
    val isNativeStyle: Boolean,
)

data class OsmTilePrefetchState(
    val isDownloading: Boolean = false,
    val downloadedCount: Int = 0,
    val totalCount: Int = 0,
    val lastMessage: String = "",
)

/**
 * Keyless OpenStreetMap raster tile loader (with pixel-level dark-mode remapping, OSM mirror
 * fallback, bounded memory/disk cache), Nominatim/Photon search, and OSRM turn-by-turn routing.
 */
class OsmMapRepository(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val isLowRamDevice = DevicePerformance.isLowRamDevice(context)
    private val memoryTileLimit = if (isLowRamDevice) LOW_RAM_MEMORY_TILE_LIMIT else MEMORY_TILE_LIMIT
    private val diskTileLimit = if (isLowRamDevice) LOW_RAM_DISK_TILE_LIMIT else DISK_TILE_LIMIT
    private val diskTileKeep = if (isLowRamDevice) LOW_RAM_DISK_TILE_KEEP else DISK_TILE_KEEP_AFTER_PRUNE

    private val tileCacheDir = File(context.applicationContext.filesDir, TILE_CACHE_DIR).apply {
        if (!exists()) mkdirs()
    }
    private val tileMemoryCache = LruCache<String, OsmCachedTile>(memoryTileLimit)
    private val inFlightTiles = HashSet<String>()
    private val activeTileJobs = HashMap<String, Job>()
    private val tileLoadSemaphore = Semaphore(if (isLowRamDevice) 3 else 5)

    private val _tileVersion = MutableStateFlow(0L)
    val tileVersion: StateFlow<Long> = _tileVersion.asStateFlow()

    private val _uiState = MutableStateFlow(OsmMapUiState())
    val uiState: StateFlow<OsmMapUiState> = _uiState.asStateFlow()

    private val _cacheStats = MutableStateFlow(OsmTileCacheStats(memoryLimit = memoryTileLimit))
    val cacheStats: StateFlow<OsmTileCacheStats> = _cacheStats.asStateFlow()

    private val _tilePrefetchState = MutableStateFlow(OsmTilePrefetchState())
    val tilePrefetchState: StateFlow<OsmTilePrefetchState> = _tilePrefetchState.asStateFlow()

    private val tileCooldown = EndpointCooldownTracker()
    private val routeCooldown = EndpointCooldownTracker()

    @Volatile
    private var lastTileSource: String = "Idle"

    @Volatile
    private var lastRouteDiagnostic: String = ""

    @Volatile
    private var lastRerouteAtMs: Long = 0L

    @Volatile
    private var selectedRouteProvider: RouteProviderOption = RouteProviderOption.AUTO

    @Volatile
    private var lastWorkingRouteProvider: RouteProviderOption? = null

    @Volatile
    private var measuredRoutePings: Map<String, ServicePingResult> = emptyMap()

    @Volatile
    var onRouteProbeUpdated: ((ServicePingResult) -> Unit)? = null

    private val _activeRouteProviderLabel = MutableStateFlow("")
    val activeRouteProviderLabel: StateFlow<String> = _activeRouteProviderLabel.asStateFlow()

    fun setPreferredRouteProvider(provider: RouteProviderOption) {
        selectedRouteProvider = provider
    }

    fun updateMeasuredRoutePings(pings: Map<String, ServicePingResult>) {
        measuredRoutePings = pings
    }

    private var searchJob: Job? = null
    private var routeJob: Job? = null
    private var prefetchJob: Job? = null
    private var writesSincePrune = 0

    init {
        purgeLegacyCartoCacheAsync()
    }

    fun getCachedTile(zoom: Int, x: Int, y: Int, isDark: Boolean = true): ImageBitmap? {
        val key = OsmMapMath.buildStyledTileCacheKey(styleKey(isDark), zoom, x, y)
        return synchronized(tileMemoryCache) { tileMemoryCache.get(key)?.bitmap }
    }

    fun getCachedTileEntry(zoom: Int, x: Int, y: Int, isDark: Boolean): OsmCachedTile? {
        val key = OsmMapMath.buildStyledTileCacheKey(styleKey(isDark), zoom, x, y)
        return synchronized(tileMemoryCache) { tileMemoryCache.get(key) }
    }

    fun requestTile(zoom: Int, x: Int, y: Int, isDark: Boolean = true) {
        if (!OsmMapMath.isValidTileY(y, zoom)) return
        val wrappedX = OsmMapMath.wrapTileX(x, zoom)
        val memKey = OsmMapMath.buildStyledTileCacheKey(styleKey(isDark), zoom, wrappedX, y)
        synchronized(tileMemoryCache) {
            if (tileMemoryCache.get(memKey) != null) return
        }
        synchronized(inFlightTiles) {
            if (!inFlightTiles.add(memKey)) return
        }
        val job = scope.launch(context = Dispatchers.IO, start = CoroutineStart.LAZY) {
            val myJob = coroutineContext[Job]
            try {
                tileLoadSemaphore.withPermit {
                    val osmKey = OsmMapMath.buildStyledTileCacheKey(STYLE_OSM, zoom, wrappedX, y)
                    val osmCacheFile = File(tileCacheDir, "$osmKey.png")
                    val legacyKey = OsmMapMath.buildTileCacheKey(zoom, wrappedX, y)
                    val legacyOsmFile = File(tileCacheDir, "$legacyKey.png")

                    var bytes: ByteArray? = null

                    // 1) Read shared keyless OpenStreetMap tile from disk cache (reused across light/dark).
                    val existingFile = when {
                        osmCacheFile.exists() && osmCacheFile.length() > 0L -> osmCacheFile
                        legacyOsmFile.exists() && legacyOsmFile.length() > 0L -> legacyOsmFile
                        else -> null
                    }
                    if (existingFile != null) {
                        bytes = readAndTouch(existingFile)
                        if (bytes != null) {
                            lastTileSource = if (isDark) "OpenStreetMap (dark cache)" else "OpenStreetMap (cache)"
                        }
                    }

                    // 2) Download directly from keyless OpenStreetMap mirrors (no API key required).
                    if (bytes == null) {
                        val downloaded = downloadFromList(OSM_TILE_ENDPOINTS, zoom, wrappedX, y)
                        if (downloaded != null) {
                            bytes = downloaded.bytes
                            lastTileSource = if (isDark) "${downloaded.label} (dark remapped)" else downloaded.label
                            runCatching {
                                osmCacheFile.writeBytes(downloaded.bytes)
                                maybePruneDiskCache()
                            }
                        }
                    }

                    if (bytes != null) {
                        val decoded = decodeTileBitmap(bytes, isDark = isDark, isNativeStyle = false)
                        if (decoded != null) {
                            decoded.prepareToDraw()
                            synchronized(tileMemoryCache) {
                                tileMemoryCache.put(memKey, OsmCachedTile(decoded.asImageBitmap(), isNativeStyle = false))
                            }
                            _tileVersion.update { it + 1L }
                        }
                    }
                }
            } finally {
                synchronized(inFlightTiles) {
                    if (activeTileJobs[memKey] === myJob) {
                        activeTileJobs.remove(memKey)
                        inFlightTiles.remove(memKey)
                    }
                }
            }
        }
        val shouldStart = synchronized(inFlightTiles) {
            if (inFlightTiles.contains(memKey)) {
                activeTileJobs[memKey] = job
                true
            } else {
                false
            }
        }
        if (shouldStart) {
            job.start()
        } else {
            job.cancel()
        }
    }

    fun refreshCacheStats() {
        scope.launch(Dispatchers.IO) {
            val stats = computeCacheStatsSync()
            _cacheStats.value = stats
        }
    }

    fun getCacheStatsSnapshot(): OsmTileCacheStats = computeCacheStatsSync()

    fun clearTileCache(onCleared: (() -> Unit)? = null) {
        scope.launch(Dispatchers.IO) {
            synchronized(tileMemoryCache) {
                tileMemoryCache.evictAll()
            }
            runCatching {
                tileCacheDir.listFiles()?.forEach { file ->
                    if (file.isFile) file.delete()
                }
            }
            lastTileSource = "Cleared"
            val updated = computeCacheStatsSync()
            _cacheStats.value = updated
            _tileVersion.update { it + 1L }
            if (onCleared != null) {
                withContext(Dispatchers.Main) { onCleared() }
            }
        }
    }

    /**
     * Releases decoded tile bitmaps when Android signals memory pressure on low-RAM head units.
     */
    fun trimMemory(isCritical: Boolean) {
        synchronized(tileMemoryCache) {
            if (isCritical) {
                tileMemoryCache.evictAll()
            } else {
                tileMemoryCache.trimToSize((memoryTileLimit / 2).coerceAtLeast(12))
            }
        }
    }

    /**
     * Respectfully pre-caches a bounded set of keyless OSM raster tiles (zoom 12..14, <= 96 tiles)
     * around [center] for offline city viewing.
     */
    fun precacheAreaTiles(center: GeoPoint, radiusKm: Int) {
        if (_tilePrefetchState.value.isDownloading) return
        val coords = OsmMapMath.estimateAreaTileCoords(center, radiusKm, zooms = 12..14, maxTiles = 96)
        if (coords.isEmpty()) return
        prefetchJob?.cancel()
        _tilePrefetchState.value = OsmTilePrefetchState(
            isDownloading = true,
            downloadedCount = 0,
            totalCount = coords.size,
            lastMessage = "",
        )
        prefetchJob = scope.launch(Dispatchers.IO) {
            var completed = 0
            var newlySaved = 0
            try {
                for ((z, x, y) in coords) {
                    val osmKey = OsmMapMath.buildStyledTileCacheKey(STYLE_OSM, z, x, y)
                    val cacheFile = File(tileCacheDir, "$osmKey.png")
                    if (!cacheFile.exists() || cacheFile.length() == 0L) {
                        val downloaded = downloadFromList(OSM_TILE_ENDPOINTS, z, x, y)
                        if (downloaded != null) {
                            runCatching {
                                cacheFile.writeBytes(downloaded.bytes)
                                newlySaved++
                                maybePruneDiskCache()
                            }
                        }
                        delay(110L)
                    }
                    completed++
                    _tilePrefetchState.update { it.copy(downloadedCount = completed) }
                }
                refreshCacheStats()
                _tilePrefetchState.value = OsmTilePrefetchState(
                    isDownloading = false,
                    downloadedCount = completed,
                    totalCount = coords.size,
                    lastMessage = if (newlySaved > 0) {
                        "Cached $newlySaved new map tiles."
                    } else {
                        "Area map tiles already cached."
                    },
                )
            } catch (_: kotlinx.coroutines.CancellationException) {
                _tilePrefetchState.value = OsmTilePrefetchState(lastMessage = "Tile caching cancelled.")
            }
        }
    }

    fun cancelTilePrefetch() {
        prefetchJob?.cancel()
        prefetchJob = null
        _tilePrefetchState.update { it.copy(isDownloading = false) }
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
        lastRerouteAtMs = 0L
        _uiState.update {
            it.copy(
                activeRoute = null,
                isRouting = false,
                isRerouting = false,
                routeError = "",
                nextStepIndex = 0,
                remainingDistanceMeters = 0.0,
                remainingDurationSeconds = 0.0,
                distanceToNextTurnMeters = 0.0,
                isStepsExpanded = false,
            )
        }
    }

    fun reportRouteError(message: String) {
        routeJob?.cancel()
        _uiState.update {
            it.copy(
                isRouting = false,
                routeError = message,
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
                val origin = if (nearLat != null && nearLon != null) {
                    GeoPoint(nearLat, nearLon)
                } else {
                    null
                }
                val viewbox = origin?.let {
                    String.format(
                        Locale.US,
                        "%.3f,%.3f,%.3f,%.3f",
                        it.lon - 0.55,
                        it.lat + 0.55,
                        it.lon + 0.55,
                        it.lat - 0.55,
                    )
                }
                val rawResults = buildList {
                    // 1) When GPS is available, search bounded nearby area first so generic terms
                    // like "gas station" or "coffee" return local places instead of distant matches.
                    if (viewbox != null) {
                        val boundedUrl =
                            "https://nominatim.openstreetmap.org/search?format=json&limit=15&addressdetails=0&bounded=1&viewbox=$viewbox&q=$encoded"
                        addAll(httpGet(boundedUrl)?.let(OsmMapMath::parseNominatimSearch).orEmpty())
                    }
                    // 2) Fallback to unbounded Nominatim (still biased to viewbox when available).
                    if (isEmpty()) {
                        val nominatimUrl = buildString {
                            append("https://nominatim.openstreetmap.org/search?format=json&limit=15&addressdetails=0&q=")
                            append(encoded)
                            if (viewbox != null) {
                                append("&viewbox=$viewbox&bounded=0")
                            }
                        }
                        addAll(httpGet(nominatimUrl)?.let(OsmMapMath::parseNominatimSearch).orEmpty())
                    }
                    // 3) Fallback to Photon if Nominatim returned nothing.
                    if (isEmpty()) {
                        val photonUrl = buildString {
                            append("https://photon.komoot.io/api/?limit=15&q=")
                            append(encoded)
                            if (origin != null) {
                                append(String.format(Locale.US, "&lat=%.4f&lon=%.4f", origin.lat, origin.lon))
                            }
                        }
                        addAll(httpGet(photonUrl)?.let(OsmMapMath::parsePhotonSearch).orEmpty())
                    }
                }
                OsmMapMath.sortSearchResultsByNearest(rawResults, origin, maxResults = 6)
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
        isReroute: Boolean = false,
    ) {
        routeJob?.cancel()
        _uiState.update {
            it.copy(
                isRouting = true,
                isRerouting = isReroute,
                routeError = "",
                searchResults = if (isReroute) it.searchResults else emptyList(),
                isStepsExpanded = if (isReroute) it.isStepsExpanded else false,
            )
        }
        routeJob = scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                val coords = String.format(
                    Locale.US,
                    "%.6f,%.6f;%.6f,%.6f",
                    from.lon,
                    from.lat,
                    to.lon,
                    to.lat,
                )
                var sawNoRoute = false
                var lastHttpStatus: Int? = null
                var lastFailureReason: String? = null
                val attemptNotes = ArrayList<String>(4)

                fun noteFailure(label: String, status: Int?, reason: String?, parsedNull: Boolean = false) {
                    val detail = when {
                        parsedNull -> "parse error"
                        status != null -> "HTTP $status"
                        !reason.isNullOrBlank() -> OsmMapMath.summarizeNetworkError(reason)
                        else -> "failed"
                    }
                    attemptNotes.add("$label: $detail")
                }

                fun emitPing(option: RouteProviderOption, ok: Boolean, rttMs: Long, status: Int?, reason: String?) {
                    val detail = when {
                        ok -> "${rttMs} ms"
                        status == 403 || status == 451 -> "Blocked ($status)"
                        status == 429 -> "Rate limit (429)"
                        status != null -> "HTTP $status"
                        !reason.isNullOrBlank() -> OsmMapMath.summarizeNetworkError(reason)
                        else -> "Failed"
                    }
                    val res = ServicePingResult(
                        providerId = option.id,
                        isReachable = ok,
                        pingMs = if (ok || (reason != null && !detail.contains("Timed out", ignoreCase = true))) rttMs else null,
                        httpCode = status,
                        statusLabel = detail,
                        isError = !ok,
                    )
                    onRouteProbeUpdated?.invoke(res)
                }

                val preferred = selectedRouteProvider
                val orderedProviders: List<RouteProviderOption> = if (preferred != RouteProviderOption.AUTO) {
                    listOf(preferred)
                } else {
                    val allConcrete = RouteProviderOption.concreteProviders
                    val byHealthAndPing = ServiceEndpointPinger.orderByHealthAndPing(
                        candidates = allConcrete,
                        idOf = { it.id },
                        pings = measuredRoutePings,
                        lastWorkingId = lastWorkingRouteProvider?.id,
                    )
                    routeCooldown.prioritize(byHealthAndPing) { it.id }
                }

                for (provider in orderedProviders) {
                    when (provider) {
                        RouteProviderOption.OSRM_DE, RouteProviderOption.OSRM_ORG -> {
                            val base = if (provider == RouteProviderOption.OSRM_DE) OSRM_DE_URL else OSRM_ORG_URL
                            val url = "$base$coords?overview=full&geometries=geojson&steps=true&alternatives=false"
                            val startNs = System.nanoTime()
                            val res = fetchUrl(url)
                            val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                            if (res.statusCode in 200..299 && res.body != null) {
                                val parsed = OsmMapMath.parseOsrmRoute(res.body, destinationName, to)
                                if (parsed != null) {
                                    routeCooldown.recordSuccess(provider.id)
                                    lastWorkingRouteProvider = provider
                                    _activeRouteProviderLabel.value = provider.label
                                    lastRouteDiagnostic = "OK via ${provider.label} (${rttMs} ms)"
                                    emitPing(provider, ok = true, rttMs = rttMs, status = res.statusCode, reason = null)
                                    return@withContext RouteFetchOutcome.Success(parsed)
                                }
                                if (OsmMapMath.isNoRouteResponse(res.body)) {
                                    sawNoRoute = true
                                    attemptNotes.add("${provider.label}: NoRoute")
                                } else {
                                    noteFailure(provider.label, res.statusCode, null, parsedNull = true)
                                }
                            } else if (OsmMapMath.isNoRouteResponse(res.body)) {
                                sawNoRoute = true
                                attemptNotes.add("${provider.label}: NoRoute")
                            } else {
                                val cdMs = if (res.statusCode == 429) {
                                    EndpointCooldownTracker.RATE_LIMIT_COOLDOWN_MS
                                } else {
                                    EndpointCooldownTracker.DEFAULT_COOLDOWN_MS
                                }
                                routeCooldown.recordFailure(provider.id, cdMs)
                                noteFailure(provider.label, res.statusCode, res.errorReason)
                                emitPing(provider, ok = false, rttMs = rttMs, status = res.statusCode, reason = res.errorReason)
                                if (res.statusCode != null) lastHttpStatus = res.statusCode
                                if (res.errorReason != null) lastFailureReason = res.errorReason
                                Log.w(TAG, "${provider.label} failed: status=${res.statusCode} err=${res.errorReason}")
                            }
                        }

                        RouteProviderOption.VALHALLA -> {
                            val valhallaJson = String.format(
                                Locale.US,
                                """{"locations":[{"lat":%.6f,"lon":%.6f},{"lat":%.6f,"lon":%.6f}],"costing":"auto","directions_options":{"units":"kilometers"}}""",
                                from.lat,
                                from.lon,
                                to.lat,
                                to.lon,
                            )
                            val startPostNs = System.nanoTime()
                            val valPostRes = fetchUrl(VALHALLA_ROUTE_URL, postJsonBody = valhallaJson)
                            val postRttMs = ((System.nanoTime() - startPostNs) / 1_000_000L).coerceAtLeast(1L)
                            if (valPostRes.statusCode in 200..299 && valPostRes.body != null) {
                                val parsed = OsmMapMath.parseValhallaRoute(valPostRes.body, destinationName, to)
                                if (parsed != null) {
                                    routeCooldown.recordSuccess(provider.id)
                                    lastWorkingRouteProvider = provider
                                    _activeRouteProviderLabel.value = provider.label
                                    lastRouteDiagnostic = "OK via Valhalla (${postRttMs} ms)"
                                    emitPing(provider, ok = true, rttMs = postRttMs, status = valPostRes.statusCode, reason = null)
                                    return@withContext RouteFetchOutcome.Success(parsed)
                                }
                                if (OsmMapMath.isNoRouteResponse(valPostRes.body)) {
                                    sawNoRoute = true
                                    attemptNotes.add("Valhalla: NoRoute")
                                    continue
                                } else {
                                    noteFailure("Valhalla(POST)", valPostRes.statusCode, null, parsedNull = true)
                                }
                            } else if (OsmMapMath.isNoRouteResponse(valPostRes.body)) {
                                sawNoRoute = true
                                attemptNotes.add("Valhalla: NoRoute")
                                continue
                            } else {
                                if (valPostRes.statusCode != null) lastHttpStatus = valPostRes.statusCode
                                if (valPostRes.errorReason != null) lastFailureReason = valPostRes.errorReason
                                noteFailure("Valhalla(POST)", valPostRes.statusCode, valPostRes.errorReason)
                                Log.w(TAG, "Valhalla POST failed: status=${valPostRes.statusCode} err=${valPostRes.errorReason}")
                            }

                            // Some carriers/proxies block POST bodies; retry via GET query param.
                            val encodedValhalla = runCatching {
                                URLEncoder.encode(valhallaJson, Charsets.UTF_8.name())
                            }.getOrNull()
                            if (encodedValhalla != null) {
                                val startGetNs = System.nanoTime()
                                val valGetRes = fetchUrl("$VALHALLA_ROUTE_URL?json=$encodedValhalla")
                                val getRttMs = ((System.nanoTime() - startGetNs) / 1_000_000L).coerceAtLeast(1L)
                                if (valGetRes.statusCode in 200..299 && valGetRes.body != null) {
                                    val parsed = OsmMapMath.parseValhallaRoute(valGetRes.body, destinationName, to)
                                    if (parsed != null) {
                                        routeCooldown.recordSuccess(provider.id)
                                        lastWorkingRouteProvider = provider
                                        _activeRouteProviderLabel.value = provider.label
                                        lastRouteDiagnostic = "OK via Valhalla(GET) (${getRttMs} ms)"
                                        emitPing(provider, ok = true, rttMs = getRttMs, status = valGetRes.statusCode, reason = null)
                                        return@withContext RouteFetchOutcome.Success(parsed)
                                    }
                                    if (OsmMapMath.isNoRouteResponse(valGetRes.body)) {
                                        sawNoRoute = true
                                        attemptNotes.add("Valhalla(GET): NoRoute")
                                    } else {
                                        noteFailure("Valhalla(GET)", valGetRes.statusCode, null, parsedNull = true)
                                    }
                                } else if (OsmMapMath.isNoRouteResponse(valGetRes.body)) {
                                    sawNoRoute = true
                                    attemptNotes.add("Valhalla(GET): NoRoute")
                                } else {
                                    if (valGetRes.statusCode != null) lastHttpStatus = valGetRes.statusCode
                                    if (valGetRes.errorReason != null) lastFailureReason = valGetRes.errorReason
                                    noteFailure("Valhalla(GET)", valGetRes.statusCode, valGetRes.errorReason)
                                    routeCooldown.recordFailure(
                                        provider.id,
                                        if (valGetRes.statusCode == 429) {
                                            EndpointCooldownTracker.RATE_LIMIT_COOLDOWN_MS
                                        } else {
                                            EndpointCooldownTracker.DEFAULT_COOLDOWN_MS
                                        },
                                    )
                                    emitPing(provider, ok = false, rttMs = getRttMs, status = valGetRes.statusCode, reason = valGetRes.errorReason)
                                }
                            } else {
                                routeCooldown.recordFailure(provider.id, EndpointCooldownTracker.DEFAULT_COOLDOWN_MS)
                                emitPing(provider, ok = false, rttMs = postRttMs, status = valPostRes.statusCode, reason = valPostRes.errorReason)
                            }
                        }

                        RouteProviderOption.BROUTER -> {
                            val brouterLonLats = String.format(
                                Locale.US,
                                "%.6f,%.6f|%.6f,%.6f",
                                from.lon,
                                from.lat,
                                to.lon,
                                to.lat,
                            )
                            val brouterUrl = "$BROUTER_ROUTE_URL?lonlats=$brouterLonLats&profile=car-fast&alternativeidx=0&format=geojson&timode=3"
                            val startNs = System.nanoTime()
                            val brRes = fetchUrl(brouterUrl)
                            val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                            if (brRes.statusCode in 200..299 && brRes.body != null) {
                                val parsed = OsmMapMath.parseBrouterRoute(brRes.body, destinationName, to)
                                if (parsed != null) {
                                    routeCooldown.recordSuccess(provider.id)
                                    lastWorkingRouteProvider = provider
                                    _activeRouteProviderLabel.value = provider.label
                                    lastRouteDiagnostic = "OK via BRouter (${rttMs} ms)"
                                    emitPing(provider, ok = true, rttMs = rttMs, status = brRes.statusCode, reason = null)
                                    return@withContext RouteFetchOutcome.Success(parsed)
                                }
                                if (OsmMapMath.isNoRouteResponse(brRes.body)) {
                                    sawNoRoute = true
                                    attemptNotes.add("BRouter: NoRoute")
                                } else {
                                    noteFailure("BRouter", brRes.statusCode, null, parsedNull = true)
                                }
                            } else if (OsmMapMath.isNoRouteResponse(brRes.body)) {
                                sawNoRoute = true
                                attemptNotes.add("BRouter: NoRoute")
                            } else {
                                routeCooldown.recordFailure(
                                    provider.id,
                                    if (brRes.statusCode == 429) {
                                        EndpointCooldownTracker.RATE_LIMIT_COOLDOWN_MS
                                    } else {
                                        EndpointCooldownTracker.DEFAULT_COOLDOWN_MS
                                    },
                                )
                                if (brRes.statusCode != null) lastHttpStatus = brRes.statusCode
                                if (brRes.errorReason != null) lastFailureReason = brRes.errorReason
                                noteFailure("BRouter", brRes.statusCode, brRes.errorReason)
                                emitPing(provider, ok = false, rttMs = rttMs, status = brRes.statusCode, reason = brRes.errorReason)
                                Log.w(TAG, "BRouter route failed: status=${brRes.statusCode} err=${brRes.errorReason}")
                            }
                        }

                        RouteProviderOption.AUTO -> Unit
                    }
                }

                val summaryDiag = attemptNotes.joinToString(" · ")
                lastRouteDiagnostic = summaryDiag.ifBlank { "All routing servers failed" }

                RouteFetchOutcome.Failure(
                    sawNoRoute = sawNoRoute,
                    lastHttpStatus = lastHttpStatus,
                    lastReason = lastFailureReason,
                    diagnosticSummary = summaryDiag,
                    manualProviderLabel = if (preferred != RouteProviderOption.AUTO) preferred.label else null,
                )
            }
            when (outcome) {
                is RouteFetchOutcome.Success -> {
                    val route = outcome.route
                    val (stepIdx, distToTurn, remaining) = OsmMapMath.computeRouteProgress(from, route)
                    _uiState.update {
                        it.copy(
                            isRouting = false,
                            isRerouting = false,
                            routeError = "",
                            activeRoute = route,
                            nextStepIndex = stepIdx,
                            distanceToNextTurnMeters = distToTurn,
                            remainingDistanceMeters = remaining.first,
                            remainingDurationSeconds = remaining.second,
                        )
                    }
                }
                is RouteFetchOutcome.Failure -> {
                    val causeLabel = OsmMapMath.summarizeNetworkError(outcome.lastReason)
                    val manual = outcome.manualProviderLabel
                    val msg = when {
                        outcome.sawNoRoute ->
                            "No driving route found between these points."
                        manual != null && outcome.lastHttpStatus != null ->
                            "$manual unavailable (HTTP ${outcome.lastHttpStatus}). Switch to Auto in Diagnostics."
                        manual != null && causeLabel.isNotBlank() ->
                            "$manual failed ($causeLabel). Switch to Auto in Diagnostics."
                        manual != null ->
                            "$manual could not load directions. Switch to Auto in Diagnostics."
                        outcome.lastHttpStatus == 429 ->
                            "Routing servers busy (HTTP 429). Please retry shortly."
                        outcome.lastHttpStatus != null && outcome.lastHttpStatus !in 200..299 ->
                            "Directions unavailable (HTTP ${outcome.lastHttpStatus}). Tap Diagnostics for details."
                        causeLabel.isNotBlank() ->
                            "Directions failed ($causeLabel). Tap Diagnostics for details."
                        else ->
                            "Could not load directions. Check internet connection or Diagnostics."
                    }
                    _uiState.update {
                        it.copy(
                            isRouting = false,
                            isRerouting = false,
                            routeError = msg,
                        )
                    }
                }
            }
        }
    }

    fun onLocationUpdated(latitude: Double?, longitude: Double?, allowAutoReroute: Boolean = true) {
        val current = _uiState.value
        val route = current.activeRoute ?: return
        if (latitude == null || longitude == null) return
        val point = GeoPoint(latitude, longitude)
        val (stepIdx, distToTurn, remaining) = OsmMapMath.computeRouteProgress(point, route)
        _uiState.update {
            it.copy(
                nextStepIndex = stepIdx,
                distanceToNextTurnMeters = distToTurn,
                remainingDistanceMeters = remaining.first,
                remainingDurationSeconds = remaining.second,
            )
        }
        if (allowAutoReroute && !current.isRouting && route.polyline.size >= 2) {
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastRerouteAtMs >= AUTO_REROUTE_COOLDOWN_MS) {
                val offRouteMeters = OsmMapMath.distanceToPolylineMeters(point, route.polyline)
                val distToDest = OsmMapMath.haversineMeters(point, route.destination)
                if (offRouteMeters > AUTO_REROUTE_THRESHOLD_M && distToDest > 60.0) {
                    lastRerouteAtMs = nowMs
                    requestRoute(
                        from = point,
                        to = route.destination,
                        destinationName = route.destinationName,
                        isReroute = true,
                    )
                }
            }
        }
    }

    fun cancelPending() {
        searchJob?.cancel()
        routeJob?.cancel()
        prefetchJob?.cancel()
        val jobsToCancel = synchronized(inFlightTiles) {
            val copy = activeTileJobs.values.toList()
            activeTileJobs.clear()
            inFlightTiles.clear()
            copy
        }
        jobsToCancel.forEach { it.cancel() }
    }

    private fun styleKey(isDark: Boolean): String = if (isDark) STYLE_DARK else STYLE_LIGHT

    private fun purgeLegacyCartoCacheAsync() {
        scope.launch(Dispatchers.IO) {
            runCatching {
                tileCacheDir.listFiles()?.forEach { file ->
                    if (file.isFile && (file.name.startsWith("cdark_") || file.name.startsWith("clight_"))) {
                        file.delete()
                    }
                }
            }
        }
    }

    private fun computeCacheStatsSync(): OsmTileCacheStats {
        var count = 0
        var bytes = 0L
        runCatching {
            val files = tileCacheDir.listFiles() ?: return@runCatching
            for (file in files) {
                if (file.isFile) {
                    count++
                    bytes += file.length()
                }
            }
        }
        return OsmTileCacheStats(
            fileCount = count,
            totalBytes = bytes,
            activeTileSource = lastTileSource,
            memoryLimit = memoryTileLimit,
            lastRouteDiagnostic = lastRouteDiagnostic,
        )
    }

    private fun readAndTouch(file: File): ByteArray? = runCatching {
        file.setLastModified(System.currentTimeMillis())
        file.readBytes()
    }.getOrNull()

    private fun decodeTileBitmap(bytes: ByteArray, isDark: Boolean, isNativeStyle: Boolean): Bitmap? {
        // When falling back to classic bright OSM tiles in dark mode, remap pixels once at decode
        // time so roads stay bright and legible while land turns slate and rivers stay blue.
        val needsDarkRemap = isDark && !isNativeStyle
        val opts = if (needsDarkRemap) {
            BitmapFactory.Options().apply {
                inMutable = true
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        } else {
            BitmapFactory.Options().apply {
                inPreferredConfig = if (isLowRamDevice) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            }
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        if (needsDarkRemap && bitmap.isMutable) {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            for (i in pixels.indices) {
                pixels[i] = OsmMapMath.transformOsmDarkTilePixel(pixels[i])
            }
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        }
        return bitmap
    }

    private class DownloadedTile(val bytes: ByteArray, val label: String)

    private fun downloadFromList(endpoints: List<Pair<String, String>>, zoom: Int, x: Int, y: Int): DownloadedTile? {
        val ordered = tileCooldown.prioritize(endpoints) { it.second }
        for ((label, template) in ordered) {
            val bytes = downloadSingleTile(template, zoom, x, y)
            if (bytes != null) {
                tileCooldown.recordSuccess(template)
                return DownloadedTile(bytes, label)
            } else {
                tileCooldown.recordFailure(template)
            }
        }
        return null
    }

    private fun downloadSingleTile(template: String, zoom: Int, x: Int, y: Int): ByteArray? {
        val url = template
            .replace("{z}", zoom.toString())
            .replace("{x}", x.toString())
            .replace("{y}", y.toString())
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TILE_CONNECT_TIMEOUT_MS
                readTimeout = TILE_READ_TIMEOUT_MS
                setRequestProperty("User-Agent", AppNetworkConstants.USER_AGENT)
                setRequestProperty("Accept", "image/png,*/*")
            }
            if (conn.responseCode in 200..299) {
                val bytes = conn.inputStream.use { it.readBytes() }
                if (bytes.size > 100) bytes else null
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private data class HttpFetchResult(
        val statusCode: Int? = null,
        val body: String? = null,
        val errorReason: String? = null,
    )

    private sealed class RouteFetchOutcome {
        data class Success(val route: ActiveOsmRoute) : RouteFetchOutcome()
        data class Failure(
            val sawNoRoute: Boolean,
            val lastHttpStatus: Int?,
            val lastReason: String?,
            val diagnosticSummary: String = "",
            val manualProviderLabel: String? = null,
        ) : RouteFetchOutcome()
    }

    private fun httpGet(url: String): String? {
        val result = fetchUrl(url)
        return if (result.statusCode in 200..299) result.body else null
    }

    private fun fetchUrl(url: String, postJsonBody: String? = null): HttpFetchResult {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = API_TIMEOUT_MS
                readTimeout = API_READ_TIMEOUT_MS
                setRequestProperty("User-Agent", AppNetworkConstants.USER_AGENT)
                setRequestProperty("Accept", "application/json, */*")
                setRequestProperty("Accept-Language", Locale.getDefault().language.ifBlank { "en" })
                if (postJsonBody != null) {
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    val bytes = postJsonBody.toByteArray(Charsets.UTF_8)
                    setFixedLengthStreamingMode(bytes.size)
                    outputStream.use { it.write(bytes) }
                } else {
                    requestMethod = "GET"
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            HttpFetchResult(statusCode = code, body = body)
        } catch (e: Exception) {
            HttpFetchResult(errorReason = e.javaClass.simpleName + (e.message?.let { ": $it" } ?: ""))
        } finally {
            conn?.disconnect()
        }
    }

    private fun maybePruneDiskCache() {
        if (++writesSincePrune < 25) return
        writesSincePrune = 0
        runCatching {
            val files = tileCacheDir.listFiles()?.filter { it.isFile } ?: return
            if (files.size <= diskTileLimit) return
            files.sortedBy { it.lastModified() }
                .take(files.size - diskTileKeep)
                .forEach { it.delete() }
        }
    }

    companion object {
        private const val TILE_CACHE_DIR = "osm_tiles"
        private const val STYLE_DARK = "odark"
        private const val STYLE_LIGHT = "olight"
        private const val STYLE_OSM = "osm"
        private const val MEMORY_TILE_LIMIT = 96
        private const val LOW_RAM_MEMORY_TILE_LIMIT = 48
        private const val DISK_TILE_LIMIT = 420
        private const val DISK_TILE_KEEP_AFTER_PRUNE = 320
        private const val LOW_RAM_DISK_TILE_LIMIT = 240
        private const val LOW_RAM_DISK_TILE_KEEP = 180
        private const val TAG = "OsmMapRepository"
        private const val TILE_CONNECT_TIMEOUT_MS = 4_500
        private const val TILE_READ_TIMEOUT_MS = 7_500
        private const val API_TIMEOUT_MS = 4_500
        private const val API_READ_TIMEOUT_MS = 8_000
        private const val AUTO_REROUTE_THRESHOLD_M = 85.0
        private const val AUTO_REROUTE_COOLDOWN_MS = 18_000L

        private val OSM_TILE_ENDPOINTS = listOf(
            "OpenStreetMap" to "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
            "OSM France (a)" to "https://a.tile.openstreetmap.fr/osmfr/{z}/{x}/{y}.png",
            "OSM France (b)" to "https://b.tile.openstreetmap.fr/osmfr/{z}/{x}/{y}.png",
        )
        private const val OSRM_DE_URL = "https://routing.openstreetmap.de/routed-car/route/v1/driving/"
        private const val OSRM_ORG_URL = "https://router.project-osrm.org/route/v1/driving/"
        private const val VALHALLA_ROUTE_URL = "https://valhalla1.openstreetmap.de/route"
        private const val BROUTER_ROUTE_URL = "https://brouter.de/brouter"
    }
}
