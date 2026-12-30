package com.example.system

import androidx.compose.runtime.Immutable
import com.example.navigation.OsmMapMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

enum class RouteProviderOption(
    val id: String,
    val label: String,
    val hostLabel: String,
    val probeUrl: String?,
    val probeMethod: String = "HEAD",
) {
    AUTO(
        id = "AUTO",
        label = "Auto (Fastest)",
        hostLabel = "Automatic best server",
        probeUrl = null,
    ),
    OSRM_DE(
        id = "OSRM_DE",
        label = "OSRM (.de)",
        hostLabel = "routing.openstreetmap.de",
        probeUrl = "https://routing.openstreetmap.de/routed-car/",
        probeMethod = "HEAD",
    ),
    OSRM_ORG(
        id = "OSRM_ORG",
        label = "OSRM (.org)",
        hostLabel = "router.project-osrm.org",
        probeUrl = "https://router.project-osrm.org/",
        probeMethod = "HEAD",
    ),
    VALHALLA(
        id = "VALHALLA",
        label = "Valhalla (.de)",
        hostLabel = "valhalla1.openstreetmap.de",
        probeUrl = "https://valhalla1.openstreetmap.de/status",
        probeMethod = "GET",
    ),
    BROUTER(
        id = "BROUTER",
        label = "BRouter (.de)",
        hostLabel = "brouter.de",
        probeUrl = "https://brouter.de/brouter",
        probeMethod = "HEAD",
    );

    companion object {
        val concreteProviders: List<RouteProviderOption> = entries.filter { it != AUTO }

        fun fromId(raw: String?): RouteProviderOption =
            raw?.trim()?.let { token -> entries.firstOrNull { it.id.equals(token, ignoreCase = true) } }
                ?: AUTO
    }
}

enum class WeatherProviderOption(
    val id: String,
    val label: String,
    val hostLabel: String,
    val probeUrl: String?,
    val probeMethod: String = "HEAD",
) {
    AUTO(
        id = "AUTO",
        label = "Auto (Fastest)",
        hostLabel = "Automatic best server",
        probeUrl = null,
    ),
    WTTR_IN(
        id = "WTTR_IN",
        label = "wttr.in",
        hostLabel = "wttr.in",
        probeUrl = "https://wttr.in/",
        probeMethod = "HEAD",
    ),
    OPEN_METEO(
        id = "OPEN_METEO",
        label = "Open-Meteo",
        hostLabel = "api.open-meteo.com",
        probeUrl = "https://api.open-meteo.com/v1/forecast",
        probeMethod = "HEAD",
    ),
    MET_NO(
        id = "MET_NO",
        label = "MET Norway",
        hostLabel = "api.met.no",
        probeUrl = "https://api.met.no/weatherapi/locationforecast/2.0/status",
        probeMethod = "HEAD",
    );

    companion object {
        val concreteProviders: List<WeatherProviderOption> = entries.filter { it != AUTO }

        fun fromId(raw: String?): WeatherProviderOption =
            raw?.trim()?.let { token -> entries.firstOrNull { it.id.equals(token, ignoreCase = true) } }
                ?: AUTO
    }
}

@Immutable
data class ServicePingResult(
    val providerId: String,
    val isReachable: Boolean,
    val pingMs: Long? = null,
    val httpCode: Int? = null,
    val statusLabel: String = "Untested",
    val isError: Boolean = false,
)

@Immutable
data class ServiceHealthState(
    val isPinging: Boolean = false,
    val lastCheckedMs: Long = 0L,
    val routePings: Map<String, ServicePingResult> = emptyMap(),
    val weatherPings: Map<String, ServicePingResult> = emptyMap(),
)

object ServiceEndpointPinger {
    private const val PROBE_TIMEOUT_MS = 3_500

    suspend fun pingAll(): Pair<Map<String, ServicePingResult>, Map<String, ServicePingResult>> =
        coroutineScope {
            val routeDeferred = RouteProviderOption.concreteProviders.map { option ->
                async(Dispatchers.IO) {
                    option.id to pingSingle(
                        providerId = option.id,
                        url = option.probeUrl.orEmpty(),
                        method = option.probeMethod,
                    )
                }
            }
            val weatherDeferred = WeatherProviderOption.concreteProviders.map { option ->
                async(Dispatchers.IO) {
                    option.id to pingSingle(
                        providerId = option.id,
                        url = option.probeUrl.orEmpty(),
                        method = option.probeMethod,
                    )
                }
            }
            val routeMap = routeDeferred.awaitAll().toMap()
            val weatherMap = weatherDeferred.awaitAll().toMap()
            routeMap to weatherMap
        }

    suspend fun pingSingle(
        providerId: String,
        url: String,
        method: String = "HEAD",
        timeoutMs: Int = PROBE_TIMEOUT_MS,
    ): ServicePingResult = withContext(Dispatchers.IO) {
        if (url.isBlank()) {
            return@withContext ServicePingResult(
                providerId = providerId,
                isReachable = false,
                statusLabel = "No probe URL",
                isError = true,
            )
        }
        val startNs = System.nanoTime()
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                requestMethod = method
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                useCaches = false
                setRequestProperty("User-Agent", AppNetworkConstants.USER_AGENT)
                setRequestProperty("Accept", "application/json, */*")
            }
            val code = conn.responseCode
            val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            // Read and discard at most a tiny chunk for GET so keep-alive sockets stay clean.
            if (method.equals("GET", ignoreCase = true) && code in 200..299) {
                runCatching {
                    conn.inputStream.use { input ->
                        val buf = ByteArray(256)
                        input.read(buf)
                    }
                }
            }
            classifyHttpProbe(providerId = providerId, httpCode = code, rttMs = rttMs)
        } catch (e: Exception) {
            val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            val summary = OsmMapMath.summarizeNetworkError(
                e.javaClass.simpleName + (e.message?.let { ": $it" } ?: ""),
            ).ifBlank { "Unreachable" }
            ServicePingResult(
                providerId = providerId,
                isReachable = false,
                pingMs = if (summary.contains("Timed out", ignoreCase = true)) null else rttMs,
                statusLabel = summary,
                isError = true,
            )
        } finally {
            conn?.disconnect()
        }
    }

    internal fun classifyHttpProbe(
        providerId: String,
        httpCode: Int,
        rttMs: Long,
    ): ServicePingResult = when {
        // 400/404/405 on a bare root/HEAD probe still confirm DNS + TLS + server responsiveness.
        httpCode in 200..399 || httpCode == 400 || httpCode == 404 || httpCode == 405 -> {
            ServicePingResult(
                providerId = providerId,
                isReachable = true,
                pingMs = rttMs,
                httpCode = httpCode,
                statusLabel = "${rttMs} ms",
                isError = false,
            )
        }
        httpCode == 403 || httpCode == 451 -> {
            ServicePingResult(
                providerId = providerId,
                isReachable = false,
                pingMs = rttMs,
                httpCode = httpCode,
                statusLabel = "Blocked ($httpCode)",
                isError = true,
            )
        }
        httpCode == 429 -> {
            ServicePingResult(
                providerId = providerId,
                isReachable = false,
                pingMs = rttMs,
                httpCode = httpCode,
                statusLabel = "Rate limit (429)",
                isError = true,
            )
        }
        else -> {
            ServicePingResult(
                providerId = providerId,
                isReachable = false,
                pingMs = rttMs,
                httpCode = httpCode,
                statusLabel = "HTTP $httpCode",
                isError = true,
            )
        }
    }

    /**
     * Sorts concrete providers for Auto mode:
     * 1) Reachable providers sorted by lowest ping (ms)
     * 2) Untested providers (preserving preferred order / lastWorking first)
     * 3) Unreachable/error providers last (still attempted if others fail)
     */
    fun <T> orderByHealthAndPing(
        candidates: List<T>,
        idOf: (T) -> String,
        pings: Map<String, ServicePingResult>,
        lastWorkingId: String? = null,
    ): List<T> {
        if (candidates.size <= 1) return candidates
        return candidates.sortedWith(
            compareBy<T>(
                { item ->
                    val p = pings[idOf(item)]
                    when {
                        p != null && p.isReachable -> 0
                        p == null -> 1
                        else -> 2
                    }
                },
                { item ->
                    val id = idOf(item)
                    val p = pings[id]
                    if (p != null && p.isReachable && p.pingMs != null) {
                        p.pingMs
                    } else if (id == lastWorkingId) {
                        0L
                    } else {
                        Long.MAX_VALUE / 2
                    }
                },
                { item ->
                    if (idOf(item) == lastWorkingId) 0 else 1
                },
            ),
        )
    }
}
