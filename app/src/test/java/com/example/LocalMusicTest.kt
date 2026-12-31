package com.example

import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
import com.example.data.RailButtonId
import com.example.media.LocalMusicConstants
import com.example.media.LocalTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalMusicTest {

    @Test
    fun railButtonOrderIncludesMusicButton() {
        assertTrue(RailButtonId.DEFAULT_ORDER.contains(RailButtonId.MUSIC))
        val encoded = LauncherPreferences.encodeRailOrder(RailButtonId.DEFAULT_ORDER)
        val decoded = LauncherPreferences.decodeRailOrder(encoded)
        assertEquals(RailButtonId.DEFAULT_ORDER, decoded)
    }

    @Test
    fun normalizesCrossfadeSecondsToSupportedSteps() {
        assertEquals(0, LocalMusicConstants.normalizeCrossfadeSeconds(-3))
        assertEquals(0, LocalMusicConstants.normalizeCrossfadeSeconds(0))
        assertEquals(2, LocalMusicConstants.normalizeCrossfadeSeconds(1))
        assertEquals(2, LocalMusicConstants.normalizeCrossfadeSeconds(2))
        assertEquals(4, LocalMusicConstants.normalizeCrossfadeSeconds(3))
        assertEquals(4, LocalMusicConstants.normalizeCrossfadeSeconds(4))
        assertEquals(6, LocalMusicConstants.normalizeCrossfadeSeconds(5))
        assertEquals(6, LocalMusicConstants.normalizeCrossfadeSeconds(12))
    }

    @Test
    fun fadeCurveIsMonotonicAndBounded() {
        val start = LocalMusicConstants.fadeCurve(0f)
        val mid = LocalMusicConstants.fadeCurve(0.5f)
        val end = LocalMusicConstants.fadeCurve(1f)
        assertEquals(0f, start, 0.001f)
        assertEquals(0.5f, mid, 0.001f)
        assertEquals(1f, end, 0.001f)
        assertTrue(LocalMusicConstants.fadeCurve(0.25f) < mid)
        assertTrue(mid < LocalMusicConstants.fadeCurve(0.75f))
    }

    @Test
    fun groupsTracksIntoAlbumsArtistsAndFolders() {
        val tracks = listOf(
            LocalTrack(
                id = "1",
                uriString = "content://a/1",
                title = "Alpha",
                artist = "Artist One",
                album = "Album X",
                folderPath = "Music/Roadtrip",
                folderName = "Roadtrip",
                durationMs = 180_000L,
                trackNumber = 2,
            ),
            LocalTrack(
                id = "2",
                uriString = "content://a/2",
                title = "Beta",
                artist = "Artist One",
                album = "Album X",
                folderPath = "Music/Roadtrip",
                folderName = "Roadtrip",
                durationMs = 200_000L,
                trackNumber = 1,
            ),
            LocalTrack(
                id = "3",
                uriString = "content://a/3",
                title = "Tehran Nights",
                artist = "Artist Two",
                album = "Album Y",
                folderPath = "Music/City",
                folderName = "City",
                durationMs = 240_000L,
            ),
        )

        val grouped = LocalMusicConstants.groupLocalLibrary(tracks)
        assertEquals(2, grouped.albums.size)
        assertEquals("Album X", grouped.albums[0].name)
        assertEquals("Beta", grouped.albums[0].tracks[0].title)
        assertEquals("Alpha", grouped.albums[0].tracks[1].title)
        assertEquals(2, grouped.artists.size)
        assertEquals(2, grouped.folders.size)

        val filtered = LocalMusicConstants.filterTracks(tracks, "tehran")
        assertEquals(1, filtered.size)
        assertEquals("3", filtered[0].id)
    }

    @Test
    fun formatsDurationProperly() {
        assertEquals("0:05", LocalMusicConstants.formatDuration(5_000L))
        assertEquals("3:25", LocalMusicConstants.formatDuration(205_000L))
        assertEquals("1:02:03", LocalMusicConstants.formatDuration(3_723_000L))
    }

    @Test
    fun settingsJsonRoundTripsLocalPlayerOptions() {
        val original = LauncherSettings(
            localFadeOnPlayPause = false,
            localCrossfadeSeconds = 4,
        )
        val json = LauncherPreferences.encodeSettingsJson(original)
        val decoded = LauncherPreferences.decodeSettingsJson(json)
        assertEquals(false, decoded?.localFadeOnPlayPause)
        assertEquals(4, decoded?.localCrossfadeSeconds)
    }

    @Test
    fun permissionsOnboardingDefaultsToFalse() {
        assertEquals(false, LauncherSettings().permissionsOnboardingShown)
    }

    @Test
    fun playbackServicePromotesToForegroundWhenStartedWithoutSession() {
        com.example.media.LocalMusicSessionRegistry.activeSession = null
        val controller = org.robolectric.Robolectric.buildService(com.example.media.LocalMusicPlaybackService::class.java)
            .create()
        val service = controller.get()
        val result = service.onStartCommand(android.content.Intent(service, com.example.media.LocalMusicPlaybackService::class.java), 0, 1)
        assertEquals(android.app.Service.START_NOT_STICKY, result)
        val shadowService = org.robolectric.Shadows.shadowOf(service)
        assertTrue(shadowService.isLastForegroundNotificationAttached || shadowService.isStoppedBySelf)
        controller.destroy()
    }

    @Test
    fun crossfadeGainsAreSmoothBoundedAndNeverClip() {
        val steps = 20
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val gainIn = LocalMusicConstants.crossfadeGainIn(t)
            val gainOut = LocalMusicConstants.crossfadeGainOut(t)
            assertTrue(gainIn in 0f..1f)
            assertTrue(gainOut in 0f..1f)
            assertEquals(1f, gainIn + gainOut, 0.0005f)
        }
        assertEquals(0f, LocalMusicConstants.crossfadeGainIn(0f), 0.0005f)
        assertEquals(1f, LocalMusicConstants.crossfadeGainOut(0f), 0.0005f)
        assertEquals(1f, LocalMusicConstants.crossfadeGainIn(1f), 0.0005f)
        assertEquals(0f, LocalMusicConstants.crossfadeGainOut(1f), 0.0005f)
    }

    @Test
    fun restoreQueueStateRestoresTrackQueuePositionAndModes() {
        val library = listOf(
            LocalTrack("a", "content://music/a", "A", "Art", "Alb", "/m", "m", 180_000L),
            LocalTrack("b", "content://music/b", "B", "Art", "Alb", "/m", "m", 200_000L),
            LocalTrack("c", "content://music/c", "C", "Art", "Alb", "/m", "m", 220_000L),
        )
        val saved = com.example.media.SavedLocalPlaybackState(
            trackId = "b",
            trackUri = "content://music/b",
            positionMs = 84_500L,
            isShuffleEnabled = true,
            repeatMode = com.example.media.RepeatModeState.ALL,
            queueTrackIds = listOf("c", "b", "a"),
        )
        val restored = LocalMusicConstants.restoreQueueState(library, saved)
        assertEquals(listOf("c", "b", "a"), restored.queue.map { it.id })
        assertEquals(1, restored.currentIndex)
        assertEquals(84_500L, restored.positionMs)
        assertTrue(restored.isShuffleEnabled)
        assertEquals(com.example.media.RepeatModeState.ALL, restored.repeatMode)
    }

    @Test
    fun restoreQueueStateFallsBackByUriAndHandlesMissingOrFinishedTrack() {
        val library = listOf(
            LocalTrack("1", "content://music/one", "One", "Art", "Alb", "/m", "m", 100_000L),
            LocalTrack("2", "content://music/two", "Two", "Art", "Alb", "/m", "m", 100_000L),
        )
        val uriFallback = LocalMusicConstants.restoreQueueState(
            library,
            com.example.media.SavedLocalPlaybackState(
                trackId = "changed_id",
                trackUri = "content://music/two",
                positionMs = 42_000L,
            ),
        )
        assertEquals(1, uriFallback.currentIndex)
        assertEquals(42_000L, uriFallback.positionMs)

        val finishedTrack = LocalMusicConstants.restoreQueueState(
            library,
            com.example.media.SavedLocalPlaybackState(
                trackId = "2",
                trackUri = "content://music/two",
                positionMs = 99_800L,
            ),
        )
        assertEquals(1, finishedTrack.currentIndex)
        assertEquals(0L, finishedTrack.positionMs)

        val missingTrack = LocalMusicConstants.restoreQueueState(
            library,
            com.example.media.SavedLocalPlaybackState(
                trackId = "deleted",
                trackUri = "content://music/deleted",
                positionMs = 55_000L,
            ),
        )
        assertEquals(0, missingTrack.currentIndex)
        assertEquals(0L, missingTrack.positionMs)
    }

    @Test
    fun playbackStorePersistsAndRestoresState() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = com.example.media.LocalMusicPlaybackStore(context)
        val saved = com.example.media.SavedLocalPlaybackState(
            trackId = "42",
            trackUri = "content://media/external/audio/media/42",
            positionMs = 67_890L,
            isShuffleEnabled = true,
            repeatMode = com.example.media.RepeatModeState.ONE,
            queueTrackIds = listOf("41", "42", "43"),
        )
        store.save(saved)
        val loaded = store.load()
        assertEquals(saved, loaded)
    }
}

