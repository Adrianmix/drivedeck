package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DriveJournalRepository
import com.example.data.JournalEntry
import com.example.data.JournalTag
import com.example.navigation.GeoPoint
import com.example.navigation.ManeuverType
import com.example.navigation.OsmMapMath
import com.example.system.CachedStreetSegment
import com.example.system.HourlyForecastPoint
import com.example.system.OfflineAreaUtils
import com.example.system.OfflineCityPack
import com.example.system.OfflineWeatherCache
import com.example.system.SpeedometerTracker
import com.example.system.WeatherCondition
import com.example.system.WeatherTracker
import com.example.system.formatGpsSourceLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `parses wttrIn and metNo weather fallbacks`() {
    val wttrJson = """
      {
        "current_condition": [{"temp_C": "18", "weatherCode": "116"}],
        "nearest_area": [{"areaName": [{"value": "Tehran"}]}],
        "weather": [{"astronomy": [{"sunrise": "06:15 AM", "sunset": "07:45 PM"}]}]
      }
    """.trimIndent()
    val parsedWttr = WeatherTracker.parseWttrInCurrent(
      json = wttrJson,
      nowMs = 1_782_043_200_000L,
      timeZone = TimeZone.getTimeZone("Asia/Tehran"),
    )
    assertNotNull(parsedWttr)
    assertEquals(18.0, parsedWttr!!.temperatureCelsius, 0.01)
    assertEquals(WeatherCondition.PARTLY_CLOUDY, parsedWttr.condition)
    assertEquals("Tehran", parsedWttr.fallbackCity)
    assertEquals("wttr.in", parsedWttr.providerName)
    assertNotNull(parsedWttr.sunriseMs)
    assertNotNull(parsedWttr.sunsetMs)

    val metNoJson = """
      {
        "properties": {
          "timeseries": [{
            "data": {
              "instant": {"details": {"air_temperature": 21.4}},
              "next_1_hours": {"summary": {"symbol_code": "clearsky_day"}}
            }
          }]
        }
      }
    """.trimIndent()
    val parsedMet = WeatherTracker.parseMetNoCurrent(metNoJson)
    assertNotNull(parsedMet)
    assertEquals(21.4, parsedMet!!.temperatureCelsius, 0.01)
    assertEquals(WeatherCondition.CLEAR, parsedMet.condition)
    assertTrue(parsedMet.isDay)
    assertEquals("MET Norway", parsedMet.providerName)
  }

  @Test
  fun `parses nominatim and photon geocoder fallbacks`() {
    val nominatimJson = """
      {
        "address": {
          "road": "خیابان ولیعصر",
          "neighbourhood": "ونک",
          "city": "تهران"
        }
      }
    """.trimIndent()
    val nom = WeatherTracker.parseNominatimPlace(nominatimJson)
    assertNotNull(nom)
    assertEquals("تهران", nom!!.cityName)
    assertEquals("خیابان ولیعصر", nom.streetName)

    val photonJson = """
      {
        "features": [{
          "properties": {
            "street": "Valiasr St",
            "district": "Vanak",
            "city": "Tehran"
          }
        }]
      }
    """.trimIndent()
    val pho = WeatherTracker.parsePhotonPlace(photonJson)
    assertNotNull(pho)
    assertEquals("Tehran", pho!!.cityName)
    assertEquals("Valiasr St", pho.streetName)
  }

  @Test
  fun `drive journal json round trips and sorts newest first`() {
    val older = JournalEntry(
      id = "entry-1",
      tag = JournalTag.FUEL,
      timestampMs = 1_000L,
      title = "Refuel",
      note = "45L Super",
      odometerMeters = 12_500.0,
    )
    val newer = JournalEntry(
      id = "entry-2",
      tag = JournalTag.DRIVE,
      timestampMs = 5_000L,
      title = "Trip A",
      note = "",
      distanceMeters = 14_200.0,
      durationMs = 900_000L,
      maxSpeedKmh = 98,
      avgSpeedKmh = 57,
      locationLabel = "تهران",
      odometerMeters = 26_700.0,
    )
    val encoded = DriveJournalRepository.encodeEntries(listOf(older, newer))
    val decoded = DriveJournalRepository.decodeEntries(encoded)
    assertEquals(2, decoded.size)
    assertEquals("entry-2", decoded[0].id)
    assertEquals(JournalTag.DRIVE, decoded[0].tag)
    assertEquals("تهران", decoded[0].locationLabel)
    assertEquals(57, decoded[0].avgSpeedKmh)
    assertEquals("entry-1", decoded[1].id)
    assertEquals(JournalTag.FUEL, decoded[1].tag)
    assertEquals("45L Super", decoded[1].note)
  }

  @Test
  fun `parses hourly forecasts from openMeteo wttrIn and metNo`() {
    val testNowMs = java.time.Instant.parse("2026-12-26T09:30:00Z").toEpochMilli()
    val openMeteoJson = """
      {
        "timezone": "UTC",
        "current": {"temperature_2m": 19.5, "weather_code": 2, "is_day": 1},
        "hourly": {
          "time": ["2026-12-26T10:00", "2026-12-26T11:00", "2026-12-26T12:00"],
          "temperature_2m": [18.0, 19.5, 21.0],
          "weather_code": [0, 2, 61],
          "is_day": [1, 1, 1]
        }
      }
    """.trimIndent()
    val parsedOm = WeatherTracker.parseOpenMeteoCurrent(openMeteoJson, nowMs = testNowMs)
    assertNotNull(parsedOm)
    assertEquals(3, parsedOm!!.hourlyForecast.size)
    assertEquals(WeatherCondition.RAIN, parsedOm.hourlyForecast[2].condition)

    val wttrJson = """
      {
        "current_condition": [{"temp_C": "15", "weatherCode": "113"}],
        "nearest_area": [{"areaName": [{"value": "Shiraz"}]}],
        "weather": [{
          "date": "2026-12-26",
          "hourly": [
            {"time": "0", "tempC": "10", "weatherCode": "113"},
            {"time": "300", "tempC": "11", "weatherCode": "116"},
            {"time": "1200", "tempC": "18", "weatherCode": "296"}
          ]
        }]
      }
    """.trimIndent()
    val parsedWttr = WeatherTracker.parseWttrInCurrent(
      json = wttrJson,
      nowMs = testNowMs,
      timeZone = TimeZone.getTimeZone("Asia/Tehran"),
    )
    assertNotNull(parsedWttr)
    assertTrue(parsedWttr!!.hourlyForecast.isNotEmpty())
    assertEquals(18.0, parsedWttr.hourlyForecast.last().temperatureCelsius, 0.01)

    val metNoJson = """
      {
        "properties": {
          "timeseries": [
            {
              "time": "2026-12-26T10:00:00Z",
              "data": {
                "instant": {"details": {"air_temperature": 12.0}},
                "next_1_hours": {"summary": {"symbol_code": "cloudy"}}
              }
            },
            {
              "time": "2026-12-26T11:00:00Z",
              "data": {
                "instant": {"details": {"air_temperature": 13.5}},
                "next_1_hours": {"summary": {"symbol_code": "lightrain_day"}}
              }
            }
          ]
        }
      }
    """.trimIndent()
    val parsedMet = WeatherTracker.parseMetNoCurrent(metNoJson, nowMs = testNowMs)
    assertNotNull(parsedMet)
    assertEquals(2, parsedMet!!.hourlyForecast.size)
    assertEquals(WeatherCondition.CLOUDY, parsedMet.hourlyForecast[0].condition)
    assertEquals(13.5, parsedMet.hourlyForecast[1].temperatureCelsius, 0.01)
  }

  @Test
  fun `offline area overpass parsing nearest street and json round trips`() {
    val overpassJson = """
      {
        "elements": [
          {"type": "way", "center": {"lat": 35.7575, "lon": 51.4100}, "tags": {"highway": "primary", "name": "خیابان ولیعصر", "name:en": "Valiasr St"}},
          {"type": "way", "center": {"lat": 35.7576, "lon": 51.4101}, "tags": {"highway": "primary", "name": "خیابان ولیعصر"}},
          {"type": "way", "center": {"lat": 35.7600, "lon": 51.4200}, "tags": {"highway": "residential", "name:fa": "بلوار میرداماد"}}
        ]
      }
    """.trimIndent()
    val localStreets = OfflineAreaUtils.parseOverpassStreets(
      json = overpassJson,
      fallbackCity = "Tehran",
      preferLocalName = true,
    )
    assertEquals(2, localStreets.size)
    assertEquals("خیابان ولیعصر", localStreets[0].name)
    assertEquals("بلوار میرداماد", localStreets[1].name)

    val englishStreets = OfflineAreaUtils.parseOverpassStreets(
      json = overpassJson,
      fallbackCity = "Tehran",
      preferLocalName = false,
    )
    assertEquals("Valiasr St", englishStreets[0].name)

    val hit = OfflineAreaUtils.findNearestStreet(35.7577, 51.4102, localStreets)
    assertNotNull(hit)
    assertEquals("خیابان ولیعصر", hit!!.name)
    assertNull(OfflineAreaUtils.findNearestStreet(36.0, 52.0, localStreets))

    val auto1 = OfflineAreaUtils.appendAutoCachedStreet(
      existing = emptyList(),
      newStreet = CachedStreetSegment("Valiasr St", 35.7575, 51.4100, "Tehran"),
    )
    val autoDup = OfflineAreaUtils.appendAutoCachedStreet(
      existing = auto1,
      newStreet = CachedStreetSegment("valiasr st", 35.7576, 51.4101, "Tehran"),
    )
    assertEquals(1, autoDup.size)

    val now = 1_780_000_000_000L
    val points = listOf(
      HourlyForecastPoint(now - 3_600_000L, 14.0, WeatherCondition.CLEAR, true),
      HourlyForecastPoint(now + 10 * 60_000L, 16.5, WeatherCondition.PARTLY_CLOUDY, true),
    )
    val selected = OfflineAreaUtils.selectHourlyForecast(points, now)
    assertNotNull(selected)
    assertEquals(16.5, selected!!.temperatureCelsius, 0.01)
    assertNull(OfflineAreaUtils.selectHourlyForecast(points, now + 10 * 3_600_000L))

    assertEquals("512 B", OfflineAreaUtils.formatStorageSize(512L))
    assertEquals("2 KB", OfflineAreaUtils.formatStorageSize(2_048L))
    assertEquals("1.5 MB", OfflineAreaUtils.formatStorageSize(1_572_864L))

    val weatherCache = OfflineWeatherCache(
      centerLat = 35.75,
      centerLon = 51.41,
      cityName = "Tehran",
      updatedAtMs = now,
      providerName = "Open-Meteo",
      points = points,
    )
    val weatherDecoded = OfflineAreaUtils.decodeWeatherCacheJson(
      OfflineAreaUtils.encodeWeatherCacheJson(weatherCache),
    )
    assertEquals("Tehran", weatherDecoded.cityName)
    assertEquals(2, weatherDecoded.points.size)
    assertEquals(WeatherCondition.PARTLY_CLOUDY, weatherDecoded.points[1].condition)

    val pack = OfflineCityPack(
      id = OfflineAreaUtils.buildCityPackId(35.75, 51.41, "Tehran"),
      cityName = "Tehran",
      centerLat = 35.75,
      centerLon = 51.41,
      radiusKm = 10,
      streetCount = 2,
      storageBytes = 4_096L,
      downloadedAtMs = now,
      weatherUpdatedAtMs = now,
      forecastCount = 24,
    )
    val packsDecoded = OfflineAreaUtils.decodeCityIndexJson(
      OfflineAreaUtils.encodeCityIndexJson(listOf(pack)),
    )
    assertEquals(1, packsDecoded.size)
    assertEquals("tehran", packsDecoded[0].id)
    assertEquals(24, packsDecoded[0].forecastCount)

    val streetsDecoded = OfflineAreaUtils.decodeStreetPackJson(
      OfflineAreaUtils.encodeStreetPackJson(localStreets),
    )
    assertEquals(2, streetsDecoded.size)
    assertEquals("Tehran", streetsDecoded[0].cityName)
  }

  @Test
  fun `osm map math projection search routing and progress helpers work accurately`() {
    val tehran = GeoPoint(35.6892, 51.3890)
    val wx = OsmMapMath.lonToWorldX(tehran.lon, 15)
    val wy = OsmMapMath.latToWorldY(tehran.lat, 15)
    assertEquals(tehran.lon, OsmMapMath.worldXToLon(wx, 15), 0.0001)
    assertEquals(tehran.lat, OsmMapMath.worldYToLat(wy, 15), 0.0001)

    assertEquals(0, OsmMapMath.wrapTileX(0, 3))
    assertEquals(7, OsmMapMath.wrapTileX(-1, 3))
    assertEquals(1, OsmMapMath.wrapTileX(9, 3))

    val shifted = OsmMapMath.offsetCenterByPixels(tehran, dxPx = 256.0, dyPx = -128.0, zoom = 15)
    assertTrue(shifted.lon > tehran.lon)
    assertTrue(shifted.lat > tehran.lat)

    val azadi = GeoPoint(35.6997, 51.3380)
    val dist = OsmMapMath.haversineMeters(tehran, azadi)
    assertTrue("Expected ~4.7km between Tehran center and Azadi, got $dist", dist in 4_200.0..5_300.0)

    val fit = OsmMapMath.fitZoomForRoute(listOf(tehran, azadi), viewportWidthPx = 640f, viewportHeightPx = 360f)
    assertNotNull(fit)
    assertTrue(fit!!.second in OsmMapMath.MIN_ZOOM..OsmMapMath.MAX_ZOOM)

    val nominatimJson = """
      [
        {"lat": "35.6997", "lon": "51.3380", "name": "Azadi Tower", "display_name": "Azadi Tower, Azadi Square, Tehran, Iran"}
      ]
    """.trimIndent()
    val nomResults = OsmMapMath.parseNominatimSearch(nominatimJson)
    assertEquals(1, nomResults.size)
    assertEquals("Azadi Tower", nomResults[0].displayName)
    assertEquals(35.6997, nomResults[0].point.lat, 0.0001)

    val photonJson = """
      {
        "features": [
          {
            "geometry": {"coordinates": [51.4100, 35.7575]},
            "properties": {"name": "Mellat Park", "street": "Valiasr St", "city": "Tehran", "country": "Iran"}
          }
        ]
      }
    """.trimIndent()
    val photonResults = OsmMapMath.parsePhotonSearch(photonJson)
    assertEquals(1, photonResults.size)
    assertEquals("Mellat Park", photonResults[0].displayName)
    assertEquals(35.7575, photonResults[0].point.lat, 0.0001)

    val osrmJson = """
      {
        "code": "Ok",
        "routes": [{
          "distance": 5120.5,
          "duration": 640.0,
          "geometry": {"coordinates": [[51.3890, 35.6892], [51.3600, 35.6950], [51.3380, 35.6997]]},
          "legs": [{
            "steps": [
              {
                "distance": 2600.0,
                "duration": 310.0,
                "name": "Enghelab St",
                "maneuver": {"type": "depart", "modifier": "west", "location": [51.3890, 35.6892]}
              },
              {
                "distance": 2520.5,
                "duration": 330.0,
                "name": "Azadi St",
                "maneuver": {"type": "turn", "modifier": "slight right", "location": [51.3600, 35.6950]}
              },
              {
                "distance": 0.0,
                "duration": 0.0,
                "name": "Azadi Square",
                "maneuver": {"type": "arrive", "location": [51.3380, 35.6997]}
              }
            ]
          }]
        }]
      }
    """.trimIndent()
    val route = OsmMapMath.parseOsrmRoute(osrmJson, "Azadi Tower", azadi)
    assertNotNull(route)
    assertEquals(3, route!!.polyline.size)
    assertEquals(3, route.steps.size)
    assertEquals(ManeuverType.DEPART, route.steps[0].maneuver)
    assertEquals(ManeuverType.SLIGHT_RIGHT, route.steps[1].maneuver)
    assertEquals(ManeuverType.ARRIVE, route.steps[2].maneuver)
    assertEquals("Slight right onto Azadi St", route.steps[1].instruction)

    val (stepIdx, distToTurn, remaining) = OsmMapMath.computeRouteProgress(tehran, route)
    assertEquals(1, stepIdx)
    assertTrue(distToTurn > 1_000.0)
    assertTrue(remaining.first >= distToTurn)
    assertEquals("250 m", OsmMapMath.formatDistance(248.0))
    assertEquals("4.8 km", OsmMapMath.formatDistance(4_810.0))
    assertEquals("14 km", OsmMapMath.formatDistance(14_200.0))
    assertEquals("11 min", OsmMapMath.formatDuration(640.0))
    assertEquals("1h 15m", OsmMapMath.formatDuration(4_500.0))
    assertEquals("15_21062_12872", OsmMapMath.buildTileCacheKey(15, 21062, 12872))

    // Cardinal bearings & shortest-angle heading interpolation.
    val north = GeoPoint(35.7892, 51.3890)
    val east = GeoPoint(35.6892, 51.4890)
    val south = GeoPoint(35.5892, 51.3890)
    assertEquals(0f, OsmMapMath.bearingDegrees(tehran, north), 1f)
    assertEquals(90f, OsmMapMath.bearingDegrees(tehran, east), 1f)
    assertEquals(180f, OsmMapMath.bearingDegrees(tehran, south), 1f)
    assertEquals(361f, OsmMapMath.shortestAngleTarget(359f, 1f), 0.01f)
    assertEquals(-1f, OsmMapMath.shortestAngleTarget(1f, 359f), 0.01f)
    assertEquals(-180f, OsmMapMath.shortestAngleTarget(-90f, 180f), 0.01f)
  }

  @Test
  fun parsesValhallaRouteWithPolyline6AndDetectsNoRouteErrors() {
    fun encodeVal(v: Long): String {
      var num = if (v < 0L) (v shl 1).inv() else v shl 1
      val sb = StringBuilder()
      while (num >= 0x20L) {
        sb.append(((0x20L or (num and 0x1FL)) + 63L).toInt().toChar())
        num = num shr 5
      }
      sb.append((num + 63L).toInt().toChar())
      return sb.toString()
    }
    fun encodePolyline6(pts: List<Pair<Double, Double>>): String {
      var prevLat = 0L
      var prevLon = 0L
      val sb = StringBuilder()
      for ((lat, lon) in pts) {
        val ilat = kotlin.math.round(lat * 1_000_000.0).toLong()
        val ilon = kotlin.math.round(lon * 1_000_000.0).toLong()
        sb.append(encodeVal(ilat - prevLat))
        sb.append(encodeVal(ilon - prevLon))
        prevLat = ilat
        prevLon = ilon
      }
      return sb.toString()
    }

    val shape = encodePolyline6(listOf(39.150120 to -123.207800, 39.155000 to -123.200000))
    val escapedShape = org.json.JSONObject.quote(shape)
    val json = """
      {
        "trip": {
          "units": "kilometers",
          "summary": { "length": 1.25, "time": 120.0 },
          "legs": [
            {
              "summary": { "length": 1.25, "time": 120.0 },
              "shape": $escapedShape,
              "maneuvers": [
                { "type": 1, "instruction": "Drive north on State St.", "street_names": ["State St"], "length": 0.6, "time": 60.0, "begin_shape_index": 0 },
                { "type": 10, "instruction": "Turn right onto Perkins St.", "street_names": ["Perkins St"], "length": 0.65, "time": 60.0, "begin_shape_index": 1 }
              ]
            }
          ]
        }
      }
    """.trimIndent()

    val dest = GeoPoint(39.155000, -123.200000)
    val route = OsmMapMath.parseValhallaRoute(json, "Perkins St", dest)
    assertNotNull(route)
    assertEquals(2, route!!.polyline.size)
    assertEquals(39.150120, route.polyline[0].lat, 1e-6)
    assertEquals(-123.207800, route.polyline[0].lon, 1e-6)
    assertEquals(1250.0, route.totalDistanceMeters, 0.1)
    assertEquals(120.0, route.totalDurationSeconds, 0.1)
    assertEquals(2, route.steps.size)
    assertEquals(ManeuverType.DEPART, route.steps[0].maneuver)
    assertEquals(ManeuverType.TURN_RIGHT, route.steps[1].maneuver)
    assertEquals("Turn right onto Perkins St", route.steps[1].instruction)

    assertTrue(OsmMapMath.isNoRouteResponse("""{"code":"NoRoute"}"""))
    assertTrue(OsmMapMath.isNoRouteResponse("""{"error_code":442,"error":"No path could be found"}"""))
    assertTrue(!OsmMapMath.isNoRouteResponse("""{"code":"Ok"}"""))
  }

  @Test
  fun parsesBrouterRouteAndSummarizesNetworkErrors() {
    val brouterJson = """
      {
        "type": "FeatureCollection",
        "features": [
          {
            "type": "Feature",
            "geometry": {
              "type": "LineString",
              "coordinates": [
                [51.3890, 35.6892, 1180.0],
                [51.3890, 35.6915, 1185.0],
                [51.3920, 35.6915, 1190.0]
              ]
            },
            "properties": {
              "track-length": "520",
              "total-time": "48",
              "voicehints": [
                [1, 5, 250, 0]
              ]
            }
          }
        ]
      }
    """.trimIndent()
    val dest = GeoPoint(35.6915, 51.3920)
    val route = OsmMapMath.parseBrouterRoute(brouterJson, "Test Dest", dest)
    assertNotNull(route)
    assertEquals(3, route!!.polyline.size)
    assertEquals(520.0, route.totalDistanceMeters, 0.1)
    assertEquals(48.0, route.totalDurationSeconds, 0.1)
    assertEquals(ManeuverType.DEPART, route.steps.first().maneuver)
    assertTrue(route.steps.any { it.maneuver == ManeuverType.TURN_RIGHT })
    assertEquals(ManeuverType.ARRIVE, route.steps.last().maneuver)

    // Geometric turn fallback when voicehints are absent.
    val noHintsJson = """
      {
        "type": "FeatureCollection",
        "features": [
          {
            "type": "Feature",
            "geometry": {
              "type": "LineString",
              "coordinates": [
                [51.3890, 35.6892],
                [51.3890, 35.6915],
                [51.3920, 35.6915]
              ]
            },
            "properties": {
              "track-length": "520",
              "total-time": "48"
            }
          }
        ]
      }
    """.trimIndent()
    val geoRoute = OsmMapMath.parseBrouterRoute(noHintsJson, "Geo Dest", dest)
    assertNotNull(geoRoute)
    assertTrue(geoRoute!!.steps.any { it.maneuver == ManeuverType.TURN_RIGHT })

    assertEquals("DNS lookup failed", OsmMapMath.summarizeNetworkError("UnknownHostException: brouter.de"))
    assertEquals("Timed out", OsmMapMath.summarizeNetworkError("SocketTimeoutException: timeout"))
    assertEquals("SSL/TLS error", OsmMapMath.summarizeNetworkError("SSLHandshakeException: Chain validation failed"))
    assertEquals("Connection refused", OsmMapMath.summarizeNetworkError("ConnectException: ECONNREFUSED"))
    assertTrue(OsmMapMath.isNoRouteResponse("target island mode: from-position not mapped in existing datafile"))
  }

  @Test
  fun `filters invalid stale and coarse location fixes`() {
    val t0 = 100_000_000_000L // 100s in nanos
    val t5s = t0 + 5_000_000_000L
    val t70s = t0 + 70_000_000_000L

    // Rejects NaN, out-of-range, and Null Island (0, 0).
    assertFalse(
      SpeedometerTracker.shouldAcceptLocationFix(
        newLat = Double.NaN, newLon = 51.4, newProvider = "gps",
        newHasAccuracy = true, newAccuracyMeters = 5f,
        newElapsedNanos = t0, newTimeMs = 100_000L, newIsLive = true,
        prevProvider = null, prevHasAccuracy = false, prevAccuracyMeters = Float.MAX_VALUE,
        prevElapsedNanos = 0L, prevTimeMs = 0L, prevIsLive = false,
      ),
    )
    assertFalse(
      SpeedometerTracker.shouldAcceptLocationFix(
        newLat = 0.0, newLon = 0.0, newProvider = "gps",
        newHasAccuracy = true, newAccuracyMeters = 5f,
        newElapsedNanos = t0, newTimeMs = 100_000L, newIsLive = true,
        prevProvider = null, prevHasAccuracy = false, prevAccuracyMeters = Float.MAX_VALUE,
        prevElapsedNanos = 0L, prevTimeMs = 0L, prevIsLive = false,
      ),
    )

    // Rejects cached fix overwriting a live fix.
    assertFalse(
      SpeedometerTracker.shouldAcceptLocationFix(
        newLat = 35.7, newLon = 51.4, newProvider = "gps",
        newHasAccuracy = true, newAccuracyMeters = 4f,
        newElapsedNanos = t5s, newTimeMs = 105_000L, newIsLive = false,
        prevProvider = "gps", prevHasAccuracy = true, prevAccuracyMeters = 8f,
        prevElapsedNanos = t0, prevTimeMs = 100_000L, prevIsLive = true,
      ),
    )

    // Rejects out-of-order older timestamp (> 2s behind).
    assertFalse(
      SpeedometerTracker.shouldAcceptLocationFix(
        newLat = 35.7, newLon = 51.4, newProvider = "gps",
        newHasAccuracy = true, newAccuracyMeters = 5f,
        newElapsedNanos = t0 - 5_000_000_000L, newTimeMs = 95_000L, newIsLive = true,
        prevProvider = "gps", prevHasAccuracy = true, prevAccuracyMeters = 8f,
        prevElapsedNanos = t0, prevTimeMs = 100_000L, prevIsLive = true,
      ),
    )

    // Rejects coarse network fix overwriting a recent GPS fix.
    assertFalse(
      SpeedometerTracker.shouldAcceptLocationFix(
        newLat = 35.71, newLon = 51.41, newProvider = "network",
        newHasAccuracy = true, newAccuracyMeters = 600f,
        newElapsedNanos = t5s, newTimeMs = 105_000L, newIsLive = true,
        prevProvider = "gps", prevHasAccuracy = true, prevAccuracyMeters = 6f,
        prevElapsedNanos = t0, prevTimeMs = 100_000L, prevIsLive = true,
      ),
    )

    // Accepts real GPS replacing a coarse network fix.
    assertTrue(
      SpeedometerTracker.shouldAcceptLocationFix(
        newLat = 35.70, newLon = 51.40, newProvider = "gps",
        newHasAccuracy = true, newAccuracyMeters = 8f,
        newElapsedNanos = t5s, newTimeMs = 105_000L, newIsLive = true,
        prevProvider = "network", prevHasAccuracy = true, prevAccuracyMeters = 500f,
        prevElapsedNanos = t0, prevTimeMs = 100_000L, prevIsLive = true,
      ),
    )

    // Accepts GPS fix without accuracy metadata (common on budget head units).
    assertTrue(
      SpeedometerTracker.shouldAcceptLocationFix(
        newLat = 35.701, newLon = 51.401, newProvider = "gps",
        newHasAccuracy = false, newAccuracyMeters = 0f,
        newElapsedNanos = t5s, newTimeMs = 105_000L, newIsLive = true,
        prevProvider = "gps", prevHasAccuracy = false, prevAccuracyMeters = 0f,
        prevElapsedNanos = t0, prevTimeMs = 100_000L, prevIsLive = true,
      ),
    )

    // Accepts a fresh fix after a long (> 60s) gap unless wildly inaccurate.
    assertTrue(
      SpeedometerTracker.shouldAcceptLocationFix(
        newLat = 35.72, newLon = 51.42, newProvider = "fused",
        newHasAccuracy = true, newAccuracyMeters = 25f,
        newElapsedNanos = t70s, newTimeMs = 170_000L, newIsLive = true,
        prevProvider = "gps", prevHasAccuracy = true, prevAccuracyMeters = 5f,
        prevElapsedNanos = t0, prevTimeMs = 100_000L, prevIsLive = true,
      ),
    )

    // GPS source label formatting.
    assertEquals("gps · ±5 m", formatGpsSourceLabel("gps", 5.2f))
    assertEquals("fused", formatGpsSourceLabel("fused", null))
    assertEquals("±18 m", formatGpsSourceLabel("", 18f))
    assertEquals("", formatGpsSourceLabel("  ", Float.NaN))
  }

  @Test
  fun `service provider ping classification ordering and backup roundtrip`() {
    val ok = com.example.system.ServiceEndpointPinger.classifyHttpProbe("OSRM_DE", 200, 145L)
    assertTrue(ok.isReachable)
    assertFalse(ok.isError)
    assertEquals("145 ms", ok.statusLabel)

    val methodNotAllowed = com.example.system.ServiceEndpointPinger.classifyHttpProbe("BROUTER", 405, 220L)
    assertTrue(methodNotAllowed.isReachable)
    assertEquals("220 ms", methodNotAllowed.statusLabel)

    val blocked = com.example.system.ServiceEndpointPinger.classifyHttpProbe("OSRM_ORG", 403, 95L)
    assertFalse(blocked.isReachable)
    assertTrue(blocked.isError)
    assertEquals("Blocked (403)", blocked.statusLabel)

    val rateLimited = com.example.system.ServiceEndpointPinger.classifyHttpProbe("VALHALLA", 429, 180L)
    assertFalse(rateLimited.isReachable)
    assertTrue(rateLimited.isError)
    assertEquals("Rate limit (429)", rateLimited.statusLabel)

    val ordered = com.example.system.ServiceEndpointPinger.orderByHealthAndPing(
      candidates = com.example.system.RouteProviderOption.concreteProviders,
      idOf = { it.id },
      pings = mapOf(
        "OSRM_DE" to blocked,
        "OSRM_ORG" to com.example.system.ServicePingResult("OSRM_ORG", true, 480L, 200, "480 ms"),
        "VALHALLA" to com.example.system.ServicePingResult("VALHALLA", true, 160L, 200, "160 ms"),
      ),
    )
    assertEquals(com.example.system.RouteProviderOption.VALHALLA, ordered[0])
    assertEquals(com.example.system.RouteProviderOption.OSRM_ORG, ordered[1])
    assertEquals(com.example.system.RouteProviderOption.BROUTER, ordered[2])
    assertEquals(com.example.system.RouteProviderOption.OSRM_DE, ordered[3])

    val defaultSettings = com.example.data.LauncherSettings()
    assertEquals(com.example.system.RouteProviderOption.AUTO, defaultSettings.routeProvider)
    assertEquals(com.example.system.WeatherProviderOption.AUTO, defaultSettings.weatherProvider)
    assertEquals(
      com.example.system.RouteProviderOption.AUTO,
      com.example.system.RouteProviderOption.fromId("unknown"),
    )

    val custom = defaultSettings.copy(
      routeProvider = com.example.system.RouteProviderOption.VALHALLA,
      weatherProvider = com.example.system.WeatherProviderOption.OPEN_METEO,
    )
    val decoded = com.example.data.LauncherPreferences.decodeSettingsJson(
      com.example.data.LauncherPreferences.encodeSettingsJson(custom),
    )
    assertNotNull(decoded)
    assertEquals(com.example.system.RouteProviderOption.VALHALLA, decoded!!.routeProvider)
    assertEquals(com.example.system.WeatherProviderOption.OPEN_METEO, decoded.weatherProvider)
  }

  @Test
  fun `filters usb removable tracks and recognizes usb storage paths`() {
    val internal = com.example.media.LocalTrack(
      id = "int-1",
      title = "Local Song",
      artist = "Artist A",
      album = "Album A",
      durationMs = 180_000L,
      uriString = "content://media/external/audio/media/1",
      folderPath = "/storage/emulated/0/Music",
      folderName = "Music",
      isRemovableUsb = false,
    )
    val usb = com.example.media.LocalTrack(
      id = "usb-1",
      title = "Road Trip",
      artist = "Artist B",
      album = "Album B",
      durationMs = 210_000L,
      uriString = "content://media/1234-5678/audio/media/2",
      folderPath = "/storage/1234-5678/CarMusic",
      folderName = "CarMusic",
      isRemovableUsb = true,
      storageVolumeLabel = "USB Drive",
    )
    val filtered = com.example.media.LocalMusicConstants.filterUsbTracks(listOf(internal, usb))
    assertEquals(1, filtered.size)
    assertEquals("usb-1", filtered.first().id)

    assertTrue(
      com.example.media.LocalMusicConstants.looksLikeRemovableUsbPath(
        "/storage/1234-5678/Music",
        setOf("1234-5678"),
      ),
    )
    assertTrue(
      com.example.media.LocalMusicConstants.looksLikeRemovableUsbPath("/mnt/media_rw/usb0/Songs"),
    )
    assertFalse(
      com.example.media.LocalMusicConstants.looksLikeRemovableUsbPath("/storage/emulated/0/Music"),
    )
  }
}
