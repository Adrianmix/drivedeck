package com.example.navigation

import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class NeshanWebServiceClient(
    private val apiKeyProvider: () -> String = { BuildConfig.NESHAN_SERVICE_API_KEY },
    private val httpClient: OkHttpClient = defaultClient(),
) {

    fun isServiceKeyConfigured(): Boolean {
        val key = apiKeyProvider().trim()
        return key.isNotEmpty() && !key.startsWith("YOUR_") && key != "NESHAN_SERVICE_API_KEY"
    }

    suspend fun searchPlaces(
        term: String,
        biasLat: Double,
        biasLng: Double,
    ): ServiceResult<List<SearchPlace>> {
        val trimmedTerm = term.trim()
        if (trimmedTerm.isEmpty()) return ServiceResult.Success(emptyList())
        val apiKey = validKeyOrNull() ?: return ServiceResult.Failure(NeshanServiceError.MissingKey)

        // 1. Neshan Search v1 (requires support ticket activation in Neshan's panel).
        val searchResult = requestSearch(trimmedTerm, biasLat, biasLng, apiKey)
        if (!searchResult.isServiceDisabled()) return searchResult

        // 2. Geocoding Plus (supports house numbers, landmarks/POIs, and location bias).
        val plusAttempt = requestGeocodingV1("geocoding/v1/plus", trimmedTerm, biasLat, biasLng, apiKey)
        if (!plusAttempt.result.isServiceDisabled()) return plusAttempt.result

        // 3. Standard Geocoding v1 (same json payload contract with location bias).
        val v1Attempt = requestGeocodingV1("geocoding/v1", trimmedTerm, biasLat, biasLng, apiKey)
        if (!v1Attempt.result.isServiceDisabled() && !v1Attempt.wasBadRequest) return v1Attempt.result
        if (v1Attempt.wasBadRequest) {
            val v6Fallback = requestGeocodingAddress("v6/geocoding", trimmedTerm, apiKey)
            return if (v6Fallback.isServiceDisabled()) ServiceResult.Success(emptyList()) else v6Fallback
        }

        // 4. Standard Geocoding v6 (plain address query parameter, multi-item response).
        val v6Result = requestGeocodingAddress("v6/geocoding", trimmedTerm, apiKey)
        if (!v6Result.isServiceDisabled()) return v6Result

        // 5. Legacy Geocoding v4 (plain address query parameter, single location response).
        return requestGeocodingAddress("v4/geocoding", trimmedTerm, apiKey)
    }

    private suspend fun requestSearch(
        trimmedTerm: String,
        biasLat: Double,
        biasLng: Double,
        apiKey: String,
    ): ServiceResult<List<SearchPlace>> {
        val url = HttpUrl.Builder()
            .scheme("https")
            .host(API_HOST)
            .addPathSegments("v1/search")
            .addQueryParameter("term", trimmedTerm)
            .addQueryParameter("lat", formatCoordinate(biasLat))
            .addQueryParameter("lng", formatCoordinate(biasLng))
            .build()

        return when (val outcome = executeGet(url, apiKey)) {
            is HttpOutcome.Ok -> parseOrNetworkError { parseSearchResponse(outcome.body) }
            is HttpOutcome.HttpError -> {
                if (outcome.code == 404) {
                    ServiceResult.Success(emptyList())
                } else {
                    ServiceResult.Failure(mapHttpError(outcome.code))
                }
            }
            HttpOutcome.NetworkFailure -> ServiceResult.Failure(NeshanServiceError.NetworkError)
        }
    }

    private suspend fun requestGeocodingV1(
        pathSegments: String,
        trimmedTerm: String,
        biasLat: Double,
        biasLng: Double,
        apiKey: String,
    ): GeocodingAttempt {
        val canBiasLocation = isUsableBiasCoordinate(biasLat, biasLng)
        val firstOutcome = executeGet(
            url = buildGeocodingV1Url(pathSegments, trimmedTerm, biasLat, biasLng, includeLocation = canBiasLocation),
            apiKey = apiKey,
        )
        val finalOutcome = if (
            canBiasLocation &&
            firstOutcome is HttpOutcome.HttpError &&
            (firstOutcome.code == 400 || firstOutcome.code == 470)
        ) {
            // Retry once without location bias in case a distant/out-of-bounds GPS fix is rejected.
            executeGet(
                url = buildGeocodingV1Url(pathSegments, trimmedTerm, biasLat, biasLng, includeLocation = false),
                apiKey = apiKey,
            )
        } else {
            firstOutcome
        }

        return when (finalOutcome) {
            is HttpOutcome.Ok -> GeocodingAttempt(
                result = parseOrNetworkError { parseGeocodingResponse(finalOutcome.body, trimmedTerm) },
            )
            is HttpOutcome.HttpError -> when (finalOutcome.code) {
                404 -> GeocodingAttempt(ServiceResult.Success(emptyList()))
                400, 470 -> GeocodingAttempt(ServiceResult.Success(emptyList()), wasBadRequest = true)
                else -> GeocodingAttempt(ServiceResult.Failure(mapHttpError(finalOutcome.code)))
            }
            HttpOutcome.NetworkFailure -> GeocodingAttempt(ServiceResult.Failure(NeshanServiceError.NetworkError))
        }
    }

    private suspend fun requestGeocodingAddress(
        pathSegments: String,
        trimmedTerm: String,
        apiKey: String,
    ): ServiceResult<List<SearchPlace>> {
        val url = HttpUrl.Builder()
            .scheme("https")
            .host(API_HOST)
            .addPathSegments(pathSegments)
            .addQueryParameter("address", trimmedTerm)
            .build()

        return when (val outcome = executeGet(url, apiKey)) {
            is HttpOutcome.Ok -> parseOrNetworkError { parseGeocodingResponse(outcome.body, trimmedTerm) }
            is HttpOutcome.HttpError -> when (outcome.code) {
                400, 404, 470 -> ServiceResult.Success(emptyList())
                else -> ServiceResult.Failure(mapHttpError(outcome.code))
            }
            HttpOutcome.NetworkFailure -> ServiceResult.Failure(NeshanServiceError.NetworkError)
        }
    }

    suspend fun fetchDrivingRoute(
        origin: GeoPoint,
        destination: SearchPlace,
    ): ServiceResult<NavigationRoute> {
        val apiKey = validKeyOrNull() ?: return ServiceResult.Failure(NeshanServiceError.MissingKey)

        val primary = requestDirection(
            pathSegments = "v4/direction",
            origin = origin,
            destination = destination,
            apiKey = apiKey,
            isTrafficAware = true,
        )
        // If only the non-traffic Direction service is enabled on the user's key, fall back seamlessly.
        if (primary.isServiceDisabled()) {
            return requestDirection(
                pathSegments = "v4/direction/no-traffic",
                origin = origin,
                destination = destination,
                apiKey = apiKey,
                isTrafficAware = false,
            )
        }
        return primary
    }

    private suspend fun requestDirection(
        pathSegments: String,
        origin: GeoPoint,
        destination: SearchPlace,
        apiKey: String,
        isTrafficAware: Boolean,
    ): ServiceResult<NavigationRoute> {
        val originParam = "${formatCoordinate(origin.latitude)},${formatCoordinate(origin.longitude)}"
        val destParam = "${formatCoordinate(destination.location.latitude)},${formatCoordinate(destination.location.longitude)}"

        val url = HttpUrl.Builder()
            .scheme("https")
            .host(API_HOST)
            .addPathSegments(pathSegments)
            .addQueryParameter("type", "car")
            .addQueryParameter("origin", originParam)
            .addQueryParameter("destination", destParam)
            .addQueryParameter("alternative", "false")
            .build()

        return when (val outcome = executeGet(url, apiKey)) {
            is HttpOutcome.Ok -> {
                val route = runCatching {
                    parseDirectionResponse(outcome.body, destination, isTrafficAware)
                }.getOrNull()
                if (route != null) {
                    ServiceResult.Success(route)
                } else {
                    ServiceResult.Failure(NeshanServiceError.NoRouteFound)
                }
            }
            is HttpOutcome.HttpError -> ServiceResult.Failure(mapHttpError(outcome.code))
            HttpOutcome.NetworkFailure -> ServiceResult.Failure(NeshanServiceError.NetworkError)
        }
    }

    private suspend fun executeGet(url: HttpUrl, apiKey: String): HttpOutcome =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("Api-Key", apiKey)
                .get()
                .build()

            try {
                httpClient.newCall(request).await().use { response ->
                    val code = response.code
                    if (code in 200..299) {
                        HttpOutcome.Ok(response.body?.string().orEmpty())
                    } else {
                        HttpOutcome.HttpError(code)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                HttpOutcome.NetworkFailure
            } catch (_: Exception) {
                HttpOutcome.NetworkFailure
            }
        }

    private fun validKeyOrNull(): String? =
        if (isServiceKeyConfigured()) apiKeyProvider().trim() else null

    private data class GeocodingAttempt(
        val result: ServiceResult<List<SearchPlace>>,
        val wasBadRequest: Boolean = false,
    )

    private sealed interface HttpOutcome {
        data class Ok(val body: String) : HttpOutcome
        data class HttpError(val code: Int) : HttpOutcome
        data object NetworkFailure : HttpOutcome
    }

    companion object {
        private const val API_HOST = "api.neshan.org"
        private const val MAX_SEARCH_RESULTS = 15

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()

        internal fun formatCoordinate(value: Double): String =
            String.format(Locale.US, "%.6f", value)

        internal fun buildGeocodingV1Payload(
            address: String,
            biasLat: Double,
            biasLng: Double,
            includeLocation: Boolean,
        ): String {
            val payload = JSONObject().put("address", address)
            if (includeLocation && isUsableBiasCoordinate(biasLat, biasLng)) {
                val location = JSONObject()
                    .put("latitude", formatCoordinate(biasLat).toDouble())
                    .put("longitude", formatCoordinate(biasLng).toDouble())
                payload.put("location", location)
            }
            return payload.toString()
        }

        private fun buildGeocodingV1Url(
            pathSegments: String,
            address: String,
            biasLat: Double,
            biasLng: Double,
            includeLocation: Boolean,
        ): HttpUrl = HttpUrl.Builder()
            .scheme("https")
            .host(API_HOST)
            .addPathSegments(pathSegments)
            .addQueryParameter(
                "json",
                buildGeocodingV1Payload(address, biasLat, biasLng, includeLocation),
            )
            .build()

        internal fun mapHttpError(statusCode: Int): NeshanServiceError = when (statusCode) {
            480 -> NeshanServiceError.InvalidKey
            481, 482 -> NeshanServiceError.QuotaOrRateLimit(statusCode)
            483 -> NeshanServiceError.WrongKeyType
            484 -> NeshanServiceError.ScopeDenied
            485 -> NeshanServiceError.ServiceDisabled
            404 -> NeshanServiceError.NoRouteFound
            else -> NeshanServiceError.NetworkError
        }

        internal fun parseSearchResponse(body: String): List<SearchPlace> {
            val root = JSONObject(body)
            val items = root.optJSONArray("items") ?: return emptyList()
            val limit = items.length().coerceAtMost(MAX_SEARCH_RESULTS)
            val results = ArrayList<SearchPlace>(limit)
            for (i in 0 until limit) {
                val item = items.optJSONObject(i) ?: continue
                val title = item.optCleanString("title")
                if (title.isEmpty()) continue
                val point = extractLocation(item) ?: continue

                val address = item.optCleanString("address")
                val subtitle = if (address.isNotEmpty()) {
                    address
                } else {
                    listOf(
                        item.optCleanString("neighbourhood"),
                        item.optCleanString("region"),
                    ).filter { it.isNotEmpty() }
                        .distinct()
                        .joinToString(", ")
                }
                results.add(SearchPlace(title = title, subtitle = subtitle, location = point))
            }
            return results
        }

        internal fun parseGeocodingResponse(body: String, query: String): List<SearchPlace> {
            val root = JSONObject(body)
            if (root.optCleanString("status").equals("NO_RESULT", ignoreCase = true)) {
                return emptyList()
            }
            val rawItems = ArrayList<JSONObject>()
            val itemsArray = root.optJSONArray("items")
            if (itemsArray != null) {
                val limit = itemsArray.length().coerceAtMost(MAX_SEARCH_RESULTS)
                for (i in 0 until limit) {
                    itemsArray.optJSONObject(i)?.let(rawItems::add)
                }
            } else if (root.optJSONObject("location") != null) {
                rawItems.add(root)
            }
            if (rawItems.isEmpty()) return emptyList()

            val validEntries = rawItems.mapNotNull { item ->
                val point = extractLocation(item) ?: return@mapNotNull null
                item to point
            }
            if (validEntries.isEmpty()) return emptyList()

            val trimmedQuery = query.trim()
            val results = ArrayList<SearchPlace>(validEntries.size)
            for ((item, point) in validEntries) {
                val address = item.optCleanString("address")
                    .ifEmpty { item.optCleanString("formatted_address") }
                val explicitTitle = item.optCleanString("title")
                    .ifEmpty { item.optCleanString("name") }
                    .ifEmpty { address }
                val regionParts = listOf(
                    item.optCleanString("neighbourhood"),
                    item.optCleanString("city"),
                    item.optCleanString("province")
                        .ifEmpty { item.optCleanString("state") }
                        .ifEmpty { item.optCleanString("region") },
                ).filter { it.isNotEmpty() }.distinct()

                val title: String
                val subtitle: String
                when {
                    explicitTitle.isNotEmpty() -> {
                        title = explicitTitle
                        subtitle = if (address.isNotEmpty() && !address.equals(title, ignoreCase = true)) {
                            address
                        } else {
                            regionParts.filterNot { it.equals(title, ignoreCase = true) }.joinToString(", ")
                        }
                    }
                    validEntries.size == 1 -> {
                        title = trimmedQuery.ifEmpty { regionParts.firstOrNull().orEmpty() }
                        subtitle = regionParts.filterNot { it.equals(title, ignoreCase = true) }.joinToString(", ")
                    }
                    else -> {
                        title = regionParts.firstOrNull() ?: trimmedQuery
                        val remainingRegion = regionParts.drop(1).joinToString(", ")
                        subtitle = when {
                            remainingRegion.isNotEmpty() -> remainingRegion
                            trimmedQuery.isNotEmpty() && !trimmedQuery.equals(title, ignoreCase = true) -> trimmedQuery
                            else -> ""
                        }
                    }
                }
                if (title.isNotEmpty()) {
                    results.add(SearchPlace(title = title, subtitle = subtitle, location = point))
                }
            }
            return results
        }

        internal fun parseDirectionResponse(
            body: String,
            destination: SearchPlace,
            isTrafficAware: Boolean,
        ): NavigationRoute? {
            val root = JSONObject(body)
            val routes = root.optJSONArray("routes") ?: return null
            if (routes.length() == 0) return null
            val routeObj = routes.optJSONObject(0) ?: return null
            val legs = routeObj.optJSONArray("legs") ?: return null
            if (legs.length() == 0) return null

            var totalDistance = 0.0
            var totalDuration = 0.0
            val summaries = ArrayList<String>(legs.length())
            val steps = ArrayList<RouteStep>()
            val combinedPoints = ArrayList<GeoPoint>()

            for (l in 0 until legs.length()) {
                val leg = legs.optJSONObject(l) ?: continue
                val summary = leg.optString("summary").trim()
                if (summary.isNotEmpty()) summaries.add(summary)
                totalDistance += leg.optJSONObject("distance")?.optDouble("value", 0.0) ?: 0.0
                totalDuration += leg.optJSONObject("duration")?.optDouble("value", 0.0) ?: 0.0

                val stepsArray = leg.optJSONArray("steps") ?: continue
                for (s in 0 until stepsArray.length()) {
                    val stepObj = stepsArray.optJSONObject(s) ?: continue
                    val poly = stepObj.optString("polyline").trim()
                    val stepPoints = if (poly.isNotEmpty()) {
                        NeshanRoutingMath.decodePolyline(poly)
                    } else {
                        emptyList()
                    }
                    appendPointsDedup(combinedPoints, stepPoints)

                    val startArr = stepObj.optJSONArray("start_location")
                    val startLng = startArr?.optDouble(0, Double.NaN) ?: Double.NaN
                    val startLat = startArr?.optDouble(1, Double.NaN) ?: Double.NaN
                    val startPoint = when {
                        isValidCoordinate(startLat, startLng) -> GeoPoint(startLat, startLng)
                        stepPoints.isNotEmpty() -> stepPoints.first()
                        else -> destination.location
                    }

                    val maneuverType = stepObj.optString("type").trim()
                        .ifEmpty { stepObj.optString("maneuver").trim() }
                    val modifier = stepObj.optString("modifier").trim()

                    steps.add(
                        RouteStep(
                            name = stepObj.optString("name").trim(),
                            instruction = stepObj.optString("instruction").trim(),
                            maneuver = NeshanRoutingMath.parseManeuver(maneuverType, modifier),
                            distanceMeters = stepObj.optJSONObject("distance")?.optDouble("value", 0.0) ?: 0.0,
                            durationSeconds = stepObj.optJSONObject("duration")?.optDouble("value", 0.0) ?: 0.0,
                            startLocation = startPoint,
                            points = stepPoints,
                        ),
                    )
                }
            }

            val finalPoints = if (combinedPoints.size >= 2) {
                combinedPoints
            } else {
                val overview = routeObj.optJSONObject("overview_polyline")?.optString("points").orEmpty().trim()
                NeshanRoutingMath.decodePolyline(overview)
            }
            if (finalPoints.size < 2) return null

            return NavigationRoute(
                destination = destination,
                summary = summaries.distinct().joinToString(" • "),
                totalDistanceMeters = totalDistance.coerceAtLeast(0.0),
                totalDurationSeconds = totalDuration.coerceAtLeast(0.0),
                points = finalPoints,
                steps = steps,
                isTrafficAware = isTrafficAware,
            )
        }

        private fun appendPointsDedup(target: MutableList<GeoPoint>, source: List<GeoPoint>) {
            for (pt in source) {
                val last = target.lastOrNull()
                if (last == null || last.latitude != pt.latitude || last.longitude != pt.longitude) {
                    target.add(pt)
                }
            }
        }

        private fun extractLocation(item: JSONObject): GeoPoint? {
            val locObj = item.optJSONObject("location") ?: return null
            val lat = firstFiniteDouble(locObj, "latitude", "y", "lat")
            val lng = firstFiniteDouble(locObj, "longitude", "x", "lng")
            return if (isValidCoordinate(lat, lng)) GeoPoint(latitude = lat, longitude = lng) else null
        }

        private fun firstFiniteDouble(obj: JSONObject, vararg keys: String): Double {
            for (key in keys) {
                if (obj.isNull(key)) continue
                val value = obj.optDouble(key, Double.NaN)
                if (value.isFinite()) return value
            }
            return Double.NaN
        }

        private fun JSONObject.optCleanString(key: String): String =
            if (isNull(key)) "" else optString(key, "").trim()

        private fun isUsableBiasCoordinate(lat: Double, lng: Double): Boolean =
            isValidCoordinate(lat, lng) && !(lat == 0.0 && lng == 0.0)

        private fun isValidCoordinate(lat: Double, lng: Double): Boolean =
            !lat.isNaN() && !lng.isNaN() && lat in -90.0..90.0 && lng in -180.0..180.0
    }
}

private fun <T> ServiceResult<T>.isServiceDisabled(): Boolean =
    this is ServiceResult.Failure && error == NeshanServiceError.ServiceDisabled

private inline fun <T> parseOrNetworkError(parse: () -> T): ServiceResult<T> =
    runCatching(parse).fold(
        onSuccess = { ServiceResult.Success(it) },
        onFailure = { ServiceResult.Failure(NeshanServiceError.NetworkError) },
    )

private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation {
        runCatching { cancel() }
    }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (continuation.isActive) {
                continuation.resumeWithException(e)
            }
        }

        override fun onResponse(call: Call, response: Response) {
            if (continuation.isActive) {
                continuation.resume(response)
            } else {
                response.close()
            }
        }
    })
}
