package com.example

import com.example.ui.components.NeshanTileError
import com.example.ui.components.NeshanTileErrorMonitor
import com.example.ui.components.TileResponseOutcome
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NeshanMapAuthTest {

    @Before
    fun setUp() {
        NeshanTileErrorMonitor.clear()
    }

    @After
    fun tearDown() {
        NeshanTileErrorMonitor.clear()
    }

    @Test
    fun classifyResponse_mapsNeshanBasemapErrorCodes() {
        val path = "/basemap/v2/14/2587/6247/sdk"
        assertEquals(
            TileResponseOutcome.Error(NeshanTileError.INVALID_KEY),
            NeshanTileErrorMonitor.classifyResponse("api.neshan.org", path, 480),
        )
        assertEquals(
            TileResponseOutcome.Error(NeshanTileError.QUOTA_EXCEEDED),
            NeshanTileErrorMonitor.classifyResponse("api.neshan.org", path, 481),
        )
        assertEquals(
            TileResponseOutcome.Error(NeshanTileError.RATE_LIMITED),
            NeshanTileErrorMonitor.classifyResponse("api.neshan.org", path, 482),
        )
        assertEquals(
            TileResponseOutcome.Error(NeshanTileError.WRONG_KEY_TYPE),
            NeshanTileErrorMonitor.classifyResponse("api.neshan.org", path, 483),
        )
        assertEquals(
            TileResponseOutcome.Error(NeshanTileError.SCOPE_DENIED),
            NeshanTileErrorMonitor.classifyResponse("api.neshan.org", path, 484),
        )
        assertEquals(
            TileResponseOutcome.Error(NeshanTileError.SERVICE_NOT_ENABLED),
            NeshanTileErrorMonitor.classifyResponse("api.neshan.org", path, 485),
        )
        assertTrue(NeshanTileError.WRONG_KEY_TYPE.isAuthFailure)
        assertTrue(NeshanTileError.INVALID_KEY.isAuthFailure)
        assertTrue(NeshanTileError.SCOPE_DENIED.isAuthFailure)
        assertTrue(NeshanTileError.SERVICE_NOT_ENABLED.isAuthFailure)
        assertFalse(NeshanTileError.QUOTA_EXCEEDED.isAuthFailure)
        assertFalse(NeshanTileError.RATE_LIMITED.isAuthFailure)
    }

    @Test
    fun classifyResponse_clearsOnBasemapSuccess() {
        val path = "/basemap/v2/11/323/780/sdk"
        assertEquals(
            TileResponseOutcome.ClearError,
            NeshanTileErrorMonitor.classifyResponse("api.neshan.org", path, 200),
        )
        assertEquals(
            TileResponseOutcome.ClearError,
            NeshanTileErrorMonitor.classifyResponse("API.NESHAN.ORG", path, 204),
        )
        assertEquals(
            TileResponseOutcome.ClearError,
            NeshanTileErrorMonitor.classifyResponse("neshan.org", path, 304),
        )
    }

    @Test
    fun classifyResponse_ignoresOptionalLayersAndOtherHosts() {
        assertEquals(
            TileResponseOutcome.Ignore,
            NeshanTileErrorMonitor.classifyResponse("api.neshan.org", "/traffic/14/2587/6247/sdk", 485),
        )
        assertEquals(
            TileResponseOutcome.Ignore,
            NeshanTileErrorMonitor.classifyResponse("api.neshan.org", "/poi/v3/14/2587/6247/sdk", 485),
        )
        assertEquals(
            TileResponseOutcome.Ignore,
            NeshanTileErrorMonitor.classifyResponse("notneshan.org", "/basemap/v2/1/0/0/sdk", 483),
        )
        assertEquals(
            TileResponseOutcome.Ignore,
            NeshanTileErrorMonitor.classifyResponse("example.com", "/basemap/v2/1/0/0/sdk", 483),
        )
    }

    @Test
    fun recordResponse_updatesAndClearsStateFlow() {
        assertNull(NeshanTileErrorMonitor.tileError.value)
        NeshanTileErrorMonitor.recordResponse("api.neshan.org", "/basemap/v2/14/2587/6247/sdk", 483)
        assertEquals(NeshanTileError.WRONG_KEY_TYPE, NeshanTileErrorMonitor.tileError.value)

        NeshanTileErrorMonitor.recordResponse("api.neshan.org", "/traffic/14/2587/6247/sdk", 200)
        assertEquals(NeshanTileError.WRONG_KEY_TYPE, NeshanTileErrorMonitor.tileError.value)

        NeshanTileErrorMonitor.recordResponse("api.neshan.org", "/basemap/v2/14/2587/6247/sdk", 200)
        assertNull(NeshanTileErrorMonitor.tileError.value)
    }
}
