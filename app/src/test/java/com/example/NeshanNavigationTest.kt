package com.example

import com.example.data.ThemeMode
import com.example.navigation.GeoPoint
import com.example.navigation.ManeuverKind
import com.example.navigation.NeshanRoutingMath
import com.example.navigation.NeshanServiceError
import com.example.navigation.NeshanWebServiceClient
import com.example.navigation.SearchPlace
import com.example.navigation.ServiceResult
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NeshanNavigationTest {

    @Test
    fun themeMode_cyclesAutoLightDarkAuto() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.SYSTEM.next())
        assertEquals(ThemeMode.DARK, ThemeMode.LIGHT.next())
        assertEquals(ThemeMode.SYSTEM, ThemeMode.DARK.next())
    }

    @Test
    fun decodePolyline_decodesStandardPrecisionFiveExample() {
        // Classic Google Encoded Polyline Algorithm example:
        // (38.5, -120.2), (40.7, -120.95), (43.252, -126.453)
        val pts = NeshanRoutingMath.decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, pts.size)
        assertEquals(38.5, pts[0].latitude, 1e-5)
        assertEquals(-120.2, pts[0].longitude, 1e-5)
        assertEquals(40.7, pts[1].latitude, 1e-5)
        assertEquals(-120.95, pts[1].longitude, 1e-5)
        assertEquals(43.252, pts[2].latitude, 1e-5)
        assertEquals(-126.453, pts[2].longitude, 1e-5)
    }

    @Test
    fun decodePolyline_handlesEmptyAndTruncatedInputSafely() {
        assertTrue(NeshanRoutingMath.decodePolyline("").isEmpty())
        assertTrue(NeshanRoutingMath.decodePolyline("_p~").isEmpty())
    }

    @Test
    fun parseSearchResponse_readsLatFromYAndLngFromX() {
        val json = """
            {
              "count": 2,
              "items": [
                {
                  "title": "برج آزادی",
                  "address": "تهران، میدان آزادی",
                  "location": { "x": 51.3380, "y": 35.6997, "z": "NaN" }
                },
                {
                  "title": "پارک ملت",
                  "neighbourhood": "امانیه",
                  "region": "تهران",
                  "location": { "x": 51.4105, "y": 35.7782 }
                },
                {
                  "title": "Invalid",
                  "location": { "x": "NaN", "y": 35.7 }
                }
              ]
            }
        """.trimIndent()

        val places = NeshanWebServiceClient.parseSearchResponse(json)
        assertEquals(2, places.size)
        assertEquals("برج آزادی", places[0].title)
        assertEquals("تهران، میدان آزادی", places[0].subtitle)
        assertEquals(35.6997, places[0].location.latitude, 1e-6)
        assertEquals(51.3380, places[0].location.longitude, 1e-6)
        assertEquals("امانیه, تهران", places[1].subtitle)
    }

    @Test
    fun parseDirectionResponse_parsesStepsAndStartLocationLngLat() {
        val dest = SearchPlace("Azadi Tower", "Tehran", GeoPoint(35.6997, 51.3380))
        val json = """
            {
              "routes": [
                {
                  "overview_polyline": { "points": "_p~iF~ps|U_ulLnnqC" },
                  "legs": [
                    {
                      "summary": "Azadi St",
                      "distance": { "value": 1150.0, "text": "1.1 km" },
                      "duration": { "value": 120.0, "text": "2 min" },
                      "steps": [
                        {
                          "name": "Enghelab St",
                          "instruction": "Head west",
                          "type": "depart",
                          "modifier": "straight",
                          "distance": { "value": 350.0 },
                          "duration": { "value": 40.0 },
                          "start_location": [51.3890, 35.6892]
                        },
                        {
                          "name": "Azadi St",
                          "instruction": "Turn right onto Azadi St",
                          "type": "turn",
                          "modifier": "right",
                          "distance": { "value": 800.0 },
                          "duration": { "value": 80.0 },
                          "start_location": [51.3500, 35.6990]
                        },
                        {
                          "name": "",
                          "instruction": "Arrive at destination",
                          "type": "arrive",
                          "distance": { "value": 0.0 },
                          "duration": { "value": 0.0 },
                          "start_location": [51.3380, 35.6997]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val route = NeshanWebServiceClient.parseDirectionResponse(json, dest, isTrafficAware = true)
        assertNotNull(route)
        route!!
        assertEquals(2, route.points.size)
        assertEquals(3, route.steps.size)
        assertEquals(35.6892, route.steps[0].startLocation.latitude, 1e-6)
        assertEquals(51.3890, route.steps[0].startLocation.longitude, 1e-6)
        assertEquals(ManeuverKind.TURN_RIGHT, route.steps[1].maneuver)
        assertEquals(ManeuverKind.ARRIVE, route.steps[2].maneuver)

        val initial = NeshanRoutingMath.initialProgress(route)
        assertEquals(0, initial.activeSegmentIndex)
        assertEquals(1, initial.upcomingStepIndex)
        assertEquals(350.0, initial.distanceToNextManeuverMeters, 1e-3)
        assertEquals(1150.0, initial.remainingDistanceMeters, 1e-3)
        assertFalse(initial.hasArrived)

        // Arrival when within 35 meters of destination
        val arrived = NeshanRoutingMath.computeProgress(route, GeoPoint(35.69971, 51.33801), 1)
        assertTrue(arrived.hasArrived)
        assertEquals(0.0, arrived.remainingDistanceMeters, 1e-3)
        assertFalse(NeshanRoutingMath.isOffRoute(arrived))
    }

    @Test
    fun parseDirectionResponse_returnsNullWhenEmpty() {
        val dest = SearchPlace("Nowhere", "", GeoPoint(35.0, 51.0))
        assertNull(NeshanWebServiceClient.parseDirectionResponse("""{"routes":[]}""", dest, true))
    }

    @Test
    fun mapHttpError_andFormatCoordinate_matchNeshanContract() {
        assertEquals("35.689200", NeshanWebServiceClient.formatCoordinate(35.6892))
        assertEquals(NeshanServiceError.InvalidKey, NeshanWebServiceClient.mapHttpError(480))
        assertEquals(NeshanServiceError.WrongKeyType, NeshanWebServiceClient.mapHttpError(483))
        assertEquals(NeshanServiceError.ScopeDenied, NeshanWebServiceClient.mapHttpError(484))
        assertEquals(NeshanServiceError.ServiceDisabled, NeshanWebServiceClient.mapHttpError(485))
        assertEquals(NeshanServiceError.QuotaOrRateLimit(482), NeshanWebServiceClient.mapHttpError(482))
    }

    @Test
    fun parseGeocodingResponse_parsesGeocodingPlusSingleItemAndDeduplicatesCityProvince() {
        val json = """
            {
              "items": [
                {
                  "location": { "latitude": 35.721654, "longitude": 51.343876 },
                  "province": "تهران",
                  "city": "تهران",
                  "neighbourhood": "صادقیه",
                  "unMatchedTerm": "رحیمی"
                }
              ]
            }
        """.trimIndent()

        val places = NeshanWebServiceClient.parseGeocodingResponse(json, "تهران بلوار ستارخان")
        assertEquals(1, places.size)
        assertEquals("تهران بلوار ستارخان", places[0].title)
        assertEquals("صادقیه, تهران", places[0].subtitle)
        assertEquals(35.721654, places[0].location.latitude, 1e-6)
        assertEquals(51.343876, places[0].location.longitude, 1e-6)
    }

    @Test
    fun parseGeocodingResponse_parsesV6MultiItemWithDistinctTitlesAndNullFields() {
        val json = """
            {
              "items": [
                {
                  "location": { "latitude": 35.720997, "longitude": 51.460834 },
                  "province": "تهران",
                  "city": "تهران",
                  "neighbourhood": "ارامنه شمالی",
                  "unMatchedTerm": null
                },
                {
                  "location": { "latitude": 29.6100, "longitude": 52.5311 },
                  "province": "فارس",
                  "city": "شیراز",
                  "neighbourhood": null
                }
              ]
            }
        """.trimIndent()

        val places = NeshanWebServiceClient.parseGeocodingResponse(json, "خیابان پلیس")
        assertEquals(2, places.size)
        assertEquals("ارامنه شمالی", places[0].title)
        assertEquals("تهران", places[0].subtitle)
        assertEquals("شیراز", places[1].title)
        assertEquals("فارس", places[1].subtitle)
    }

    @Test
    fun parseGeocodingResponse_parsesV4TopLevelLocationAndEmptyStates() {
        val v4Json = """{ "location": { "x": 59.58, "y": 36.30 } }"""
        val places = NeshanWebServiceClient.parseGeocodingResponse(v4Json, "مشهد، حرم مطهر")
        assertEquals(1, places.size)
        assertEquals("مشهد، حرم مطهر", places[0].title)
        assertEquals("", places[0].subtitle)
        assertEquals(36.30, places[0].location.latitude, 1e-6)
        assertEquals(59.58, places[0].location.longitude, 1e-6)

        assertTrue(NeshanWebServiceClient.parseGeocodingResponse("""{}""", "test").isEmpty())
        assertTrue(NeshanWebServiceClient.parseGeocodingResponse("""{"items":[]}""", "test").isEmpty())
        assertTrue(NeshanWebServiceClient.parseGeocodingResponse("""{"status":"NO_RESULT"}""", "test").isEmpty())
    }

    @Test
    fun buildGeocodingV1Payload_usesAsciiNumbersUnderPersianLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("fa-IR"))
            val raw = NeshanWebServiceClient.buildGeocodingV1Payload(
                address = "تهران، میدان آزادی",
                biasLat = 35.6892,
                biasLng = 51.3890,
                includeLocation = true,
            )
            assertFalse(raw.contains('۳'))
            val parsed = JSONObject(raw)
            assertEquals("تهران، میدان آزادی", parsed.getString("address"))
            val loc = parsed.getJSONObject("location")
            assertEquals(35.6892, loc.getDouble("latitude"), 1e-6)
            assertEquals(51.3890, loc.getDouble("longitude"), 1e-6)

            val noLoc = JSONObject(
                NeshanWebServiceClient.buildGeocodingV1Payload("تهران", Double.NaN, 51.3, includeLocation = true),
            )
            assertFalse(noLoc.has("location"))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun searchPlaces_fallsBackToGeocodingPlusOn485AndRetriesWithoutLocationOn470() = runBlocking {
        val visited = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    val path = req.url.encodedPath
                    val jsonParam = req.url.queryParameter("json")
                    visited.add("$path|hasLoc=${jsonParam?.contains("\"location\"") == true}")
                    assertEquals("service.test-key", req.header("Api-Key"))
                    val (code, body) = when {
                        path == "/v1/search" -> 485 to """{"code":485,"message":"Service disabled"}"""
                        path == "/geocoding/v1/plus" && jsonParam?.contains("\"location\"") == true ->
                            470 to """{"code":470,"message":"CoordinateParseError"}"""
                        path == "/geocoding/v1/plus" ->
                            200 to """{"items":[{"location":{"latitude":35.6997,"longitude":51.3380},"province":"تهران","city":"تهران","neighbourhood":"آزادی"}]}"""
                        else -> 500 to "{}"
                    }
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(code)
                        .message("OK")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                },
            )
            .build()

        val api = NeshanWebServiceClient(apiKeyProvider = { "service.test-key" }, httpClient = client)
        val result = api.searchPlaces("تهران، میدان آزادی", 37.422, -122.084)

        assertTrue(result is ServiceResult.Success)
        val places = (result as ServiceResult.Success).data
        assertEquals(1, places.size)
        assertEquals(35.6997, places[0].location.latitude, 1e-6)
        assertEquals(
            listOf(
                "/v1/search|hasLoc=false",
                "/geocoding/v1/plus|hasLoc=true",
                "/geocoding/v1/plus|hasLoc=false",
            ),
            visited,
        )
    }

    @Test
    fun searchPlaces_fallsBackThroughV6WhenPlusAndV1Disabled() = runBlocking {
        val visitedPaths = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    visitedPaths.add(req.url.encodedPath)
                    val (code, body) = if (req.url.encodedPath == "/v6/geocoding") {
                        assertEquals("میدان آزادی", req.url.queryParameter("address"))
                        200 to """{"items":[{"location":{"latitude":35.6997,"longitude":51.3380},"city":"تهران"}]}"""
                    } else {
                        485 to """{"code":485}"""
                    }
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(code)
                        .message("OK")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                },
            )
            .build()

        val api = NeshanWebServiceClient(apiKeyProvider = { "service.test-key" }, httpClient = client)
        val result = api.searchPlaces("میدان آزادی", 35.6892, 51.3890)

        assertTrue(result is ServiceResult.Success)
        assertEquals(1, (result as ServiceResult.Success).data.size)
        assertEquals(
            listOf("/v1/search", "/geocoding/v1/plus", "/geocoding/v1", "/v6/geocoding"),
            visitedPaths,
        )
    }

    @Test
    fun searchPlaces_returnsServiceDisabledOnlyWhenAllEndpointsReturn485() = runBlocking {
        val client = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(485)
                        .message("Forbidden")
                        .body("{}".toResponseBody("application/json".toMediaType()))
                        .build()
                },
            )
            .build()

        val api = NeshanWebServiceClient(apiKeyProvider = { "service.test-key" }, httpClient = client)
        val result = api.searchPlaces("تهران", 35.6892, 51.3890)
        assertEquals(ServiceResult.Failure(NeshanServiceError.ServiceDisabled), result)
    }
}
