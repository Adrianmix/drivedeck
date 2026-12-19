package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DriveJournalRepository
import com.example.data.JournalEntry
import com.example.data.JournalTag
import com.example.system.WeatherCondition
import com.example.system.WeatherTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
}
