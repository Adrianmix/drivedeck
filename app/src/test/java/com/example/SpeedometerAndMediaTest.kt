package com.example

import com.example.media.MediaSessionHelper
import com.example.system.SpeedometerTracker
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedometerAndMediaTest {

    @Test
    fun speedBelowDeadzoneReturnsZero() {
        assertEquals(0, SpeedometerTracker.computeKmh(-3f))
        assertEquals(0, SpeedometerTracker.computeKmh(0f))
        assertEquals(0, SpeedometerTracker.computeKmh(0.41f)) // 1.476 km/h
        assertEquals(0, SpeedometerTracker.computeMph(0.41f))
    }

    @Test
    fun speedAboveDeadzoneConvertsAccurately() {
        assertEquals(2, SpeedometerTracker.computeKmh(0.5f)) // 1.8 km/h -> 2
        assertEquals(72, SpeedometerTracker.computeKmh(20f)) // 20 m/s = 72 km/h
        assertEquals(45, SpeedometerTracker.computeMph(20f)) // 44.74 mph -> 45
        assertEquals(108, SpeedometerTracker.computeKmh(30f))
    }

    @Test
    fun mediaDurationFormatsCorrectly() {
        assertEquals("0:00", MediaSessionHelper.formatDuration(-500L))
        assertEquals("0:00", MediaSessionHelper.formatDuration(0L))
        assertEquals("1:45", MediaSessionHelper.formatDuration(105_000L))
        assertEquals("3:42", MediaSessionHelper.formatDuration(222_000L))
        assertEquals("1:02:05", MediaSessionHelper.formatDuration(3_725_000L))
    }
}
