package com.example.media

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

/**
 * Process-scoped holder for [LocalMusicController] so built-in music playback keeps running
 * independently across launcher panel switches, theme changes, Activity recreations, and
 * switching to other apps.
 */
object LocalMusicRuntime {
    @Volatile
    private var instance: LocalMusicController? = null

    fun get(context: Context): LocalMusicController {
        val existing = instance
        if (existing != null) return existing
        return synchronized(this) {
            instance ?: run {
                val appContext = context.applicationContext
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
                val controller = LocalMusicController(
                    context = appContext,
                    scope = scope,
                    scanner = LocalMusicScanner(appContext),
                    playbackStore = LocalMusicPlaybackStore(appContext),
                )
                instance = controller
                controller
            }
        }
    }
}

/**
 * Dedicated local music playback engine built on Media3 ExoPlayer.
 *
 * Key design choices for car head units:
 * - **Independent process-scoped playback:** Owned by [LocalMusicRuntime] and backed by
 *   [LocalMusicPlaybackService] so moving between panels, changing themes, or switching apps
 *   never stops music or resets the queue.
 * - **Persistent resume memory:** Remembers track ID/URI, queue order, playback position, shuffle,
 *   and repeat mode via [LocalMusicPlaybackStore] across restarts and car power-offs.
 * - **Glitch-free prebuffered crossfade:** Automatic end-of-track crossfades prebuffer the next
 *   track on a standby player (`handleAudioFocus = false`, `volume = 0f`) and swap roles once
 *   `STATE_READY` using monotonic elapsed-time cosine S-curves (`gainIn + gainOut == 1.0`, zero
 *   clipping, zero re-seeking of the outgoing track).
 * - **Exact fade rules:** Play/Pause uses smooth elapsed-time fades when enabled; manual track
 *   skips (`skipNext`, `skipPrevious`, `jumpToQueueIndex`, `playTrack`) switch immediately with
 *   no fade or crossfade.
 */
class LocalMusicController(
    context: Context,
    private val scope: CoroutineScope,
    private val scanner: LocalMusicScanner,
    private val playbackStore: LocalMusicPlaybackStore = LocalMusicPlaybackStore(context),
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var onAudioSessionIdChanged: ((Int) -> Unit)? = null

    @Volatile
    private var onLocalPlaybackStarted: (() -> Unit)? = null

    private val _state = MutableStateFlow(LocalMusicPlaybackState())
    val state: StateFlow<LocalMusicPlaybackState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private var primaryPlayer: ExoPlayer? = null
    private var standbyPlayer: ExoPlayer? = null
    private var standbyIndex: Int = -1
    private var standbyTrackId: String? = null
    private var standbyReady: Boolean = false
    private var mediaSession: MediaSession? = null

    private var positionJob: Job? = null
    private var fadeJob: Job? = null
    private var crossfadeJob: Job? = null
    private var artworkJob: Job? = null
    private var lastArtworkTrackId: String? = null
    private var lastBroadcastSessionId: Int = 0
    private var lastPersistedRealtimeMs: Long = 0L
    private var isCrossfadeInFlight: Boolean = false
    private var serviceStarted: Boolean = false

    @Volatile
    private var fadeOnPlayPause: Boolean = true

    @Volatile
    private var crossfadeSeconds: Int = 0

    @Volatile
    private var isPerformanceMode: Boolean = false

    private var queueTracks: List<LocalTrack> = emptyList()
    private var currentIndex: Int = -1
    private var pendingResumePositionMs: Long = 0L
    private var shuffleOrder: List<Int> = emptyList()
    private var repeatMode: RepeatModeState = RepeatModeState.NONE
    private var isShuffleEnabled: Boolean = false

    private val mediaAudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    private val standbyListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                standbyReady = true
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (!isCrossfadeInFlight) {
                releaseStandbyPlayer()
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            val currentTrack = _state.value.currentTrack
            LocalMusicSessionRegistry.updateNowPlaying(
                title = currentTrack?.title.orEmpty(),
                artist = currentTrack?.artist.orEmpty(),
                playing = isPlaying,
            )
            LocalMusicPlaybackService.refreshNotification(appContext)
            if (isPlaying) {
                broadcastEffectSessionOpenIfNeeded()
                startPositionTicker()
                onLocalPlaybackStarted?.invoke()
            } else {
                stopPositionTicker()
                updatePositionSnapshot()
                persistSnapshot()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update { it.copy(isBuffering = buffering) }
            if (playbackState == Player.STATE_READY) {
                val player = primaryPlayer
                if (player != null) {
                    val dur = player.duration.coerceAtLeast(0L)
                    if (dur > 0L) {
                        _state.update { it.copy(durationMs = dur) }
                    }
                    syncAudioSessionId(player.audioSessionId)
                }
            } else if (playbackState == Player.STATE_ENDED && !isCrossfadeInFlight) {
                handleTrackEnded()
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            syncAudioSessionId(audioSessionId)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(isPlaying = false, isBuffering = false) }
            // Gracefully advance to the next track if a single file is corrupt/missing.
            if (queueTracks.size > 1) {
                val nextIdx = resolveNextIndex(manualSkip = false)
                if (nextIdx != null && nextIdx != currentIndex) {
                    startTrackAtIndex(nextIdx, initialPositionMs = 0L, applyPlayFade = false)
                }
            }
        }
    }

    init {
        playbackStore.load()?.let { saved ->
            isShuffleEnabled = saved.isShuffleEnabled
            repeatMode = saved.repeatMode
            pendingResumePositionMs = saved.positionMs.coerceAtLeast(0L)
        }
        registerServiceCallbacks()
    }

    fun attachUiCallbacks(
        onAudioSessionIdChanged: (Int) -> Unit,
        onLocalPlaybackStarted: () -> Unit,
    ) {
        this.onAudioSessionIdChanged = onAudioSessionIdChanged
        this.onLocalPlaybackStarted = onLocalPlaybackStarted
        registerServiceCallbacks()
        val sessionId = _state.value.audioSessionId
        if (sessionId > 0) {
            onAudioSessionIdChanged(sessionId)
        }
    }

    fun detachUiCallbacks() {
        onAudioSessionIdChanged = null
        onLocalPlaybackStarted = null
    }

    fun updateAudioOptions(
        fadeOnPlayPause: Boolean,
        crossfadeSeconds: Int,
        isPerformanceMode: Boolean,
    ) {
        this.fadeOnPlayPause = fadeOnPlayPause
        val normalizedCrossfade = LocalMusicConstants.normalizeCrossfadeSeconds(crossfadeSeconds)
        val crossfadeTurnedOff = this.crossfadeSeconds > 0 && normalizedCrossfade == 0
        this.crossfadeSeconds = normalizedCrossfade
        this.isPerformanceMode = isPerformanceMode
        if ((crossfadeTurnedOff || isPerformanceMode) && !isCrossfadeInFlight) {
            mainHandler.post { releaseStandbyPlayer() }
        }
    }

    fun getCurrentAudioSessionId(): Int = _state.value.audioSessionId

    fun playTrack(track: LocalTrack, fullQueue: List<LocalTrack> = listOf(track)) {
        mainHandler.post {
            val safeQueue = if (fullQueue.isEmpty()) listOf(track) else fullQueue
            queueTracks = safeQueue
            val targetIdx = safeQueue.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: 0
            if (isShuffleEnabled) {
                rebuildShuffleOrder(anchorIndex = targetIdx)
            }
            pendingResumePositionMs = 0L
            startTrackAtIndex(targetIdx, initialPositionMs = 0L, applyPlayFade = false)
        }
    }

    /**
     * Restores the saved queue, last track, position, shuffle, and repeat mode from disk without
     * allocating ExoPlayer until playback starts. Never resets an already-loaded or playing queue.
     */
    fun preloadLibraryIfIdle(tracks: List<LocalTrack>) {
        if (tracks.isEmpty()) return
        mainHandler.post {
            if (_state.value.hasLoadedTrack || primaryPlayer != null) {
                if (queueTracks.isEmpty()) {
                    queueTracks = tracks
                    _state.update { it.copy(queue = tracks) }
                }
                return@post
            }
            val saved = playbackStore.load()
            val restored = LocalMusicConstants.restoreQueueState(tracks, saved)
            if (restored.queue.isEmpty() || restored.currentIndex !in restored.queue.indices) {
                return@post
            }
            queueTracks = restored.queue
            currentIndex = restored.currentIndex
            isShuffleEnabled = restored.isShuffleEnabled
            repeatMode = restored.repeatMode
            pendingResumePositionMs = restored.positionMs
            if (isShuffleEnabled) {
                rebuildShuffleOrder(anchorIndex = currentIndex)
            } else {
                shuffleOrder = emptyList()
            }
            val activeTrack = queueTracks[currentIndex]
            _positionMs.value = pendingResumePositionMs
            _state.update {
                it.copy(
                    hasLoadedTrack = true,
                    queue = queueTracks,
                    currentIndex = currentIndex,
                    currentTrack = activeTrack,
                    isPlaying = false,
                    isBuffering = false,
                    positionMs = pendingResumePositionMs,
                    durationMs = activeTrack.durationMs.coerceAtLeast(0L),
                    isShuffleEnabled = isShuffleEnabled,
                    repeatMode = repeatMode,
                )
            }
            LocalMusicSessionRegistry.updateNowPlaying(
                title = activeTrack.title,
                artist = activeTrack.artist,
                playing = false,
            )
            loadArtworkAsync(activeTrack)
        }
    }

    fun playAll(tracks: List<LocalTrack>, shuffle: Boolean) {
        if (tracks.isEmpty()) return
        mainHandler.post {
            queueTracks = tracks
            isShuffleEnabled = shuffle
            val startIdx = if (shuffle) {
                val indices = tracks.indices.shuffled()
                shuffleOrder = indices
                indices.first()
            } else {
                shuffleOrder = emptyList()
                0
            }
            pendingResumePositionMs = 0L
            _state.update { it.copy(isShuffleEnabled = isShuffleEnabled) }
            startTrackAtIndex(startIdx, initialPositionMs = 0L, applyPlayFade = false)
        }
    }

    fun jumpToQueueIndex(index: Int, fallbackTracks: List<LocalTrack> = emptyList()) {
        mainHandler.post {
            if (queueTracks.isEmpty() && fallbackTracks.isNotEmpty()) {
                queueTracks = fallbackTracks
            }
            if (index !in queueTracks.indices) return@post
            if (index == currentIndex && primaryPlayer != null) {
                togglePlayPause()
                return@post
            }
            pendingResumePositionMs = 0L
            startTrackAtIndex(index, initialPositionMs = 0L, applyPlayFade = false)
        }
    }

    /**
     * Idempotent play/resume helper for car-start and Bluetooth auto-play. Never pauses playback
     * if already running or starting.
     */
    fun playCurrentOrResume(fallbackTracks: List<LocalTrack> = emptyList()) {
        mainHandler.post {
            val player = primaryPlayer
            if (player != null) {
                if (player.isPlaying || player.playWhenReady) {
                    return@post
                }
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                    _positionMs.value = 0L
                }
                playWithOptionalFade(player)
                return@post
            }
            if (queueTracks.isEmpty() && fallbackTracks.isNotEmpty()) {
                val restored = LocalMusicConstants.restoreQueueState(fallbackTracks, playbackStore.load())
                queueTracks = restored.queue
                currentIndex = restored.currentIndex
                isShuffleEnabled = restored.isShuffleEnabled
                repeatMode = restored.repeatMode
                pendingResumePositionMs = restored.positionMs
                if (isShuffleEnabled && queueTracks.isNotEmpty()) {
                    rebuildShuffleOrder(anchorIndex = currentIndex.coerceAtLeast(0))
                }
            }
            if (queueTracks.isNotEmpty()) {
                val idx = currentIndex.takeIf { it in queueTracks.indices } ?: 0
                val resumePos = pendingResumePositionMs.coerceAtLeast(0L)
                pendingResumePositionMs = 0L
                startTrackAtIndex(idx, initialPositionMs = resumePos, applyPlayFade = fadeOnPlayPause)
            }
        }
    }

    fun togglePlayPause() {
        mainHandler.post {
            val player = primaryPlayer ?: run {
                if (queueTracks.isNotEmpty()) {
                    val idx = currentIndex.takeIf { it in queueTracks.indices } ?: 0
                    val resumePos = pendingResumePositionMs.coerceAtLeast(0L)
                    pendingResumePositionMs = 0L
                    startTrackAtIndex(idx, initialPositionMs = resumePos, applyPlayFade = fadeOnPlayPause)
                }
                return@post
            }

            if (player.isPlaying || player.playWhenReady) {
                cancelCrossfadeAndReleaseStandby()
                pauseWithOptionalFade(player)
            } else {
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                    _positionMs.value = 0L
                }
                playWithOptionalFade(player)
            }
        }
    }

    fun pauseImmediately() {
        mainHandler.post {
            fadeJob?.cancel()
            cancelCrossfadeAndReleaseStandby()
            primaryPlayer?.let { p ->
                p.playWhenReady = false
            }
            _state.update { it.copy(isPlaying = false) }
            stopPositionTicker()
            updatePositionSnapshot()
            persistSnapshot()
        }
    }

    /**
     * Manual next track skip: always switches immediately with no fade-out, fade-in, or crossfade.
     */
    fun skipNext() {
        mainHandler.post {
            val nextIdx = resolveNextIndex(manualSkip = true) ?: return@post
            pendingResumePositionMs = 0L
            startTrackAtIndex(nextIdx, initialPositionMs = 0L, applyPlayFade = false)
        }
    }

    /**
     * Manual previous track skip: restarts track after 3.5s, otherwise switches immediately with
     * no fade-out, fade-in, or crossfade.
     */
    fun skipPrevious() {
        mainHandler.post {
            val player = primaryPlayer
            if (player != null && player.currentPosition > 3_500L) {
                seekTo(0L)
                return@post
            }
            val prevIdx = resolvePreviousIndex() ?: return@post
            pendingResumePositionMs = 0L
            startTrackAtIndex(prevIdx, initialPositionMs = 0L, applyPlayFade = false)
        }
    }

    fun seekTo(positionMs: Long) {
        mainHandler.post {
            val player = primaryPlayer
            val duration = player?.duration?.takeIf { it > 0L } ?: _state.value.durationMs
            val clamped = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
            if (player != null) {
                player.seekTo(clamped)
            } else {
                pendingResumePositionMs = clamped
            }
            _positionMs.value = clamped
            _state.update { it.copy(positionMs = clamped) }
            persistSnapshot(explicitPositionMs = clamped)
        }
    }

    fun seekBy(deltaMs: Long) {
        mainHandler.post {
            val current = primaryPlayer?.currentPosition ?: _positionMs.value
            seekTo(current + deltaMs)
        }
    }

    fun toggleShuffle() {
        mainHandler.post {
            isShuffleEnabled = !isShuffleEnabled
            if (isShuffleEnabled && queueTracks.isNotEmpty()) {
                rebuildShuffleOrder(anchorIndex = currentIndex.coerceAtLeast(0))
            } else {
                shuffleOrder = emptyList()
            }
            if (!isCrossfadeInFlight) {
                releaseStandbyPlayer()
            }
            _state.update { it.copy(isShuffleEnabled = isShuffleEnabled) }
            persistSnapshot()
        }
    }

    fun cycleRepeatMode() {
        mainHandler.post {
            repeatMode = when (repeatMode) {
                RepeatModeState.NONE -> RepeatModeState.ALL
                RepeatModeState.ALL -> RepeatModeState.ONE
                RepeatModeState.ONE -> RepeatModeState.NONE
            }
            if (!isCrossfadeInFlight) {
                releaseStandbyPlayer()
            }
            _state.update { it.copy(repeatMode = repeatMode) }
            persistSnapshot()
        }
    }

    fun saveStateSnapshot() {
        mainHandler.post {
            if (_state.value.hasLoadedTrack || primaryPlayer != null) {
                updatePositionSnapshot()
                persistSnapshot()
            }
        }
    }

    fun onTrimMemory() {
        mainHandler.post {
            if (!isCrossfadeInFlight) {
                releaseStandbyPlayer()
            }
            if (primaryPlayer?.isPlaying != true) {
                _state.update { it.copy(albumArt = null) }
                lastArtworkTrackId = null
            }
        }
    }

    fun release() {
        mainHandler.post {
            updatePositionSnapshot()
            persistSnapshot()
            stopPositionTicker()
            fadeJob?.cancel()
            cancelCrossfadeAndReleaseStandby()
            artworkJob?.cancel()
            broadcastEffectSessionClose()
            LocalMusicSessionRegistry.clearCallbacks()
            LocalMusicSessionRegistry.updateNowPlaying("", "", false)
            LocalMusicSessionRegistry.activeSession = null
            runCatching { mediaSession?.release() }
            mediaSession = null
            primaryPlayer?.removeListener(playerListener)
            runCatching { primaryPlayer?.release() }
            primaryPlayer = null
            onAudioSessionIdChanged?.invoke(0)
            if (serviceStarted || LocalMusicSessionRegistry.isServiceRunning) {
                runCatching { appContext.stopService(Intent(appContext, LocalMusicPlaybackService::class.java)) }
                serviceStarted = false
                LocalMusicSessionRegistry.isServiceRunning = false
            }
        }
    }

    private fun registerServiceCallbacks() {
        LocalMusicSessionRegistry.onTogglePlayPause = ::togglePlayPause
        LocalMusicSessionRegistry.onSkipNext = ::skipNext
        LocalMusicSessionRegistry.onSkipPrevious = ::skipPrevious
        LocalMusicSessionRegistry.onPauseAndSave = ::pauseImmediately
        LocalMusicSessionRegistry.onSaveSnapshot = ::saveStateSnapshot
    }

    private fun ensurePlayer(): ExoPlayer {
        primaryPlayer?.let { return it }

        val player = buildExoPlayer(handleAudioFocus = true)
        player.addListener(playerListener)
        primaryPlayer = player

        val session = MediaSession.Builder(appContext, player)
            .setId(MEDIA_SESSION_ID)
            .build()
        mediaSession = session
        LocalMusicSessionRegistry.activeSession = session
        registerServiceCallbacks()

        syncAudioSessionId(player.audioSessionId)
        return player
    }

    private fun buildExoPlayer(handleAudioFocus: Boolean): ExoPlayer =
        ExoPlayer.Builder(appContext)
            .setAudioAttributes(mediaAudioAttributes, handleAudioFocus)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

    private fun startPlaybackServiceIfNeeded() {
        if (LocalMusicSessionRegistry.isServiceRunning) {
            serviceStarted = true
            LocalMusicPlaybackService.refreshNotification(appContext)
            return
        }
        val intent = Intent(appContext, LocalMusicPlaybackService::class.java)
        val startedForeground = runCatching {
            ContextCompat.startForegroundService(appContext, intent)
            true
        }.getOrDefault(false)
        if (startedForeground) {
            serviceStarted = true
            return
        }
        val startedPlain = runCatching {
            appContext.startService(intent)
            true
        }.getOrDefault(false)
        serviceStarted = startedPlain
    }

    private fun startTrackAtIndex(
        index: Int,
        initialPositionMs: Long,
        applyPlayFade: Boolean,
    ) {
        if (index !in queueTracks.indices) return
        val track = queueTracks[index]
        currentIndex = index
        fadeJob?.cancel()
        cancelCrossfadeAndReleaseStandby()

        val player = ensurePlayer()
        val safeStartPos = initialPositionMs.coerceAtLeast(0L)
        player.setMediaItem(buildMediaItem(track), safeStartPos)
        player.prepare()
        if (applyPlayFade) {
            player.volume = 0f
            player.playWhenReady = true
            animatePrimaryVolume(from = 0f, to = 1f, durationMs = PLAY_FADE_MS)
        } else {
            player.volume = 1f
            player.playWhenReady = true
        }

        _positionMs.value = safeStartPos
        _state.update {
            it.copy(
                hasLoadedTrack = true,
                queue = queueTracks,
                currentIndex = currentIndex,
                currentTrack = track,
                isPlaying = true,
                isBuffering = true,
                positionMs = safeStartPos,
                durationMs = track.durationMs.coerceAtLeast(0L),
                isShuffleEnabled = isShuffleEnabled,
                repeatMode = repeatMode,
            )
        }
        LocalMusicSessionRegistry.updateNowPlaying(
            title = track.title,
            artist = track.artist,
            playing = true,
        )
        persistSnapshot(explicitPositionMs = safeStartPos)
        startPlaybackServiceIfNeeded()
        loadArtworkAsync(track)
        broadcastEffectSessionOpenIfNeeded()
        startPositionTicker()
        onLocalPlaybackStarted?.invoke()
    }

    private fun prebufferStandbyTrack(nextIdx: Int) {
        if (nextIdx !in queueTracks.indices || nextIdx == currentIndex) return
        val track = queueTracks[nextIdx]
        if (standbyPlayer != null && standbyIndex == nextIdx && standbyTrackId == track.id) {
            return
        }
        releaseStandbyPlayer()

        val player = runCatching {
            buildExoPlayer(handleAudioFocus = false).apply {
                volume = 0f
                playWhenReady = false
                addListener(standbyListener)
                setMediaItem(buildMediaItem(track), 0L)
                prepare()
            }
        }.getOrNull() ?: return

        standbyPlayer = player
        standbyIndex = nextIdx
        standbyTrackId = track.id
        standbyReady = false
    }

    /**
     * Smooth, clip-free crossfade using the already-buffered [standbyPlayer] so the playing
     * outgoing track is never re-seeked or re-decoded.
     */
    private fun beginCrossfadeSwap(nextIdx: Int, fadeDurationMs: Long) {
        val outgoing = primaryPlayer ?: return
        val incoming = standbyPlayer ?: return
        val track = queueTracks.getOrNull(nextIdx) ?: return
        if (!standbyReady || standbyIndex != nextIdx || standbyTrackId != track.id) return

        val safeDuration = fadeDurationMs.coerceIn(MIN_CROSSFADE_MS, MAX_CROSSFADE_MS)
        val outgoingStartVol = runCatching { outgoing.volume.coerceIn(0f, 1f) }.getOrDefault(1f)

        fadeJob?.cancel()
        crossfadeJob?.cancel()
        isCrossfadeInFlight = true

        // Start incoming silently while outgoing keeps playing uninterrupted.
        runCatching {
            incoming.volume = 0f
            if (incoming.currentPosition > 100L) incoming.seekTo(0L)
            incoming.playWhenReady = true
        }

        crossfadeJob = scope.launch(Dispatchers.Main.immediate) {
            var promoted = false
            try {
                // Allow AudioTrack warm-up so the blend starts smoothly without jumping mid-ramp.
                val warmupStart = SystemClock.elapsedRealtime()
                while (isActive && SystemClock.elapsedRealtime() - warmupStart < CROSSFADE_WARMUP_TIMEOUT_MS) {
                    if (incoming.playbackState == Player.STATE_READY) break
                    delay(FADE_FRAME_MS)
                }

                // Update visible metadata & artwork as the new song begins coming in.
                currentIndex = nextIdx
                _positionMs.value = 0L
                _state.update {
                    it.copy(
                        hasLoadedTrack = true,
                        queue = queueTracks,
                        currentIndex = nextIdx,
                        currentTrack = track,
                        isPlaying = true,
                        isBuffering = false,
                        positionMs = 0L,
                        durationMs = track.durationMs.coerceAtLeast(incoming.duration.coerceAtLeast(0L)),
                        isShuffleEnabled = isShuffleEnabled,
                        repeatMode = repeatMode,
                    )
                }
                LocalMusicSessionRegistry.updateNowPlaying(
                    title = track.title,
                    artist = track.artist,
                    playing = true,
                )
                LocalMusicPlaybackService.refreshNotification(appContext)
                loadArtworkAsync(track)
                persistSnapshot(explicitPositionMs = 0L)

                val rampStart = SystemClock.elapsedRealtime()
                while (isActive && isCrossfadeInFlight) {
                    val elapsed = SystemClock.elapsedRealtime() - rampStart
                    val t = (elapsed.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                    val fadeIn = LocalMusicConstants.crossfadeGainIn(t)
                    val fadeOut = LocalMusicConstants.crossfadeGainOut(t) * outgoingStartVol
                    runCatching {
                        outgoing.volume = fadeOut.coerceIn(0f, 1f)
                        incoming.volume = fadeIn.coerceIn(0f, 1f)
                    }
                    if (t >= 1f) break
                    delay(FADE_FRAME_MS)
                }

                if (!isActive || !isCrossfadeInFlight) return@launch

                // Hold outgoing at silence briefly before releasing to prevent AudioTrack flush pops.
                runCatching { outgoing.volume = 0f }
                delay(SILENCE_HOLD_MS)

                promoteStandbyToPrimary(outgoing = outgoing, incoming = incoming)
                promoted = true
            } finally {
                if (!promoted && isCrossfadeInFlight) {
                    runCatching { primaryPlayer?.volume = 1f }
                    releaseStandbyPlayer()
                }
                isCrossfadeInFlight = false
            }
        }
    }

    private fun promoteStandbyToPrimary(outgoing: ExoPlayer, incoming: ExoPlayer) {
        outgoing.removeListener(playerListener)
        runCatching {
            outgoing.setAudioAttributes(mediaAudioAttributes, false)
            outgoing.stop()
            outgoing.release()
        }

        incoming.removeListener(standbyListener)
        incoming.addListener(playerListener)
        runCatching {
            incoming.volume = 1f
            incoming.setAudioAttributes(mediaAudioAttributes, true)
        }

        primaryPlayer = incoming
        standbyPlayer = null
        standbyIndex = -1
        standbyTrackId = null
        standbyReady = false

        runCatching { mediaSession?.setPlayer(incoming) }
        syncAudioSessionId(incoming.audioSessionId)
        val dur = incoming.duration.coerceAtLeast(0L)
        if (dur > 0L) {
            _state.update { it.copy(durationMs = dur, isPlaying = incoming.isPlaying || incoming.playWhenReady) }
        }
        startPositionTicker()
        persistSnapshot()
    }

    private fun playWithOptionalFade(player: ExoPlayer) {
        fadeJob?.cancel()
        if (!fadeOnPlayPause) {
            runCatching {
                player.volume = 1f
                player.playWhenReady = true
            }
            return
        }
        runCatching {
            player.volume = 0f
            player.playWhenReady = true
        }
        animatePrimaryVolume(from = 0f, to = 1f, durationMs = PLAY_FADE_MS)
    }

    private fun pauseWithOptionalFade(player: ExoPlayer) {
        fadeJob?.cancel()
        if (!fadeOnPlayPause || !player.isPlaying) {
            runCatching {
                player.playWhenReady = false
            }
            persistSnapshot()
            return
        }
        fadeJob = scope.launch(Dispatchers.Main.immediate) {
            val startVol = runCatching { player.volume.coerceIn(0f, 1f) }.getOrDefault(1f)
            val startTime = SystemClock.elapsedRealtime()
            while (isActive && primaryPlayer === player) {
                val elapsed = SystemClock.elapsedRealtime() - startTime
                val t = (elapsed.toFloat() / PAUSE_FADE_MS.toFloat()).coerceIn(0f, 1f)
                val factor = 1f - LocalMusicConstants.fadeCurve(t)
                runCatching { player.volume = (startVol * factor).coerceIn(0f, 1f) }
                if (t >= 1f) break
                delay(FADE_FRAME_MS)
            }
            if (primaryPlayer !== player) return@launch
            runCatching { player.volume = 0f }
            delay(SILENCE_HOLD_MS)
            if (primaryPlayer !== player) return@launch
            runCatching { player.playWhenReady = false }
            updatePositionSnapshot()
            persistSnapshot()
        }
    }

    private fun animatePrimaryVolume(from: Float, to: Float, durationMs: Long) {
        val player = primaryPlayer ?: return
        fadeJob?.cancel()
        fadeJob = scope.launch(Dispatchers.Main.immediate) {
            val startTime = SystemClock.elapsedRealtime()
            val safeDuration = durationMs.coerceAtLeast(16L)
            while (isActive && primaryPlayer === player) {
                val elapsed = SystemClock.elapsedRealtime() - startTime
                val t = (elapsed.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                val curve = LocalMusicConstants.fadeCurve(t)
                runCatching { player.volume = (from + (to - from) * curve).coerceIn(0f, 1f) }
                if (t >= 1f) break
                delay(FADE_FRAME_MS)
            }
            if (primaryPlayer === player) {
                runCatching { player.volume = to.coerceIn(0f, 1f) }
            }
        }
    }

    private fun handleTrackEnded() {
        val nextIdx = resolveNextIndex(manualSkip = false)
        if (nextIdx != null) {
            pendingResumePositionMs = 0L
            startTrackAtIndex(nextIdx, initialPositionMs = 0L, applyPlayFade = false)
        } else {
            _state.update { it.copy(isPlaying = false, positionMs = 0L) }
            _positionMs.value = 0L
            pendingResumePositionMs = 0L
            stopPositionTicker()
            persistSnapshot(explicitPositionMs = 0L)
        }
    }

    private fun resolveNextIndex(manualSkip: Boolean): Int? {
        if (queueTracks.isEmpty()) return null
        if (!manualSkip && repeatMode == RepeatModeState.ONE && currentIndex in queueTracks.indices) {
            return currentIndex
        }
        if (isShuffleEnabled) {
            if (shuffleOrder.size != queueTracks.size) {
                rebuildShuffleOrder(anchorIndex = currentIndex.coerceAtLeast(0))
            }
            val pos = shuffleOrder.indexOf(currentIndex).takeIf { it >= 0 } ?: 0
            val nextPos = pos + 1
            return when {
                nextPos < shuffleOrder.size -> shuffleOrder[nextPos]
                repeatMode == RepeatModeState.ALL || manualSkip -> shuffleOrder.first()
                else -> null
            }
        }
        val next = currentIndex + 1
        return when {
            next < queueTracks.size -> next
            repeatMode == RepeatModeState.ALL || manualSkip -> 0
            else -> null
        }
    }

    private fun resolvePreviousIndex(): Int? {
        if (queueTracks.isEmpty()) return null
        if (isShuffleEnabled) {
            if (shuffleOrder.size != queueTracks.size) {
                rebuildShuffleOrder(anchorIndex = currentIndex.coerceAtLeast(0))
            }
            val pos = shuffleOrder.indexOf(currentIndex).takeIf { it >= 0 } ?: 0
            val prevPos = pos - 1
            return if (prevPos >= 0) shuffleOrder[prevPos] else shuffleOrder.last()
        }
        val prev = currentIndex - 1
        return if (prev >= 0) prev else queueTracks.lastIndex
    }

    private fun rebuildShuffleOrder(anchorIndex: Int) {
        val remaining = queueTracks.indices.filter { it != anchorIndex }.shuffled()
        shuffleOrder = listOf(anchorIndex.coerceIn(0, queueTracks.lastIndex)) + remaining
    }

    private fun shouldUseCrossfade(): Boolean =
        crossfadeSeconds > 0 && !isPerformanceMode && repeatMode != RepeatModeState.ONE && queueTracks.size > 1

    private fun startPositionTicker() {
        if (positionJob?.isActive == true) return
        positionJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive) {
                val player = primaryPlayer ?: break
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
                _positionMs.value = pos

                if (dur > 0L && _state.value.durationMs != dur) {
                    _state.update { it.copy(durationMs = dur) }
                }

                val now = SystemClock.elapsedRealtime()
                if (player.isPlaying && now - lastPersistedRealtimeMs >= PERIODIC_PERSIST_INTERVAL_MS) {
                    persistSnapshot(explicitPositionMs = pos)
                }

                // Prebuffer silently ahead of the fade window, then swap roles cleanly when ready.
                if (player.isPlaying && shouldUseCrossfade() && !isCrossfadeInFlight && dur > 0L) {
                    val fadeMs = (crossfadeSeconds * 1000L).coerceAtMost((dur * 0.45f).roundToLong())
                    val remaining = dur - pos
                    val nextIdx = resolveNextIndex(manualSkip = false)
                    if (fadeMs >= MIN_CROSSFADE_MS && nextIdx != null && nextIdx != currentIndex) {
                        if (standbyPlayer != null && standbyIndex != nextIdx) {
                            releaseStandbyPlayer()
                        }
                        if (remaining in (fadeMs + 100L)..(fadeMs + PREBUFFER_LEAD_MS)) {
                            prebufferStandbyTrack(nextIdx)
                        } else if (remaining in 150L..fadeMs) {
                            if (standbyPlayer == null) {
                                prebufferStandbyTrack(nextIdx)
                            }
                            if (standbyPlayer != null && standbyReady) {
                                beginCrossfadeSwap(nextIdx, remaining.coerceAtMost(fadeMs))
                            }
                        }
                    } else if (standbyPlayer != null) {
                        releaseStandbyPlayer()
                    }
                }
                delay(POSITION_TICK_MS)
            }
        }
    }

    private fun stopPositionTicker() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun updatePositionSnapshot() {
        val pos = primaryPlayer?.currentPosition?.coerceAtLeast(0L) ?: pendingResumePositionMs.coerceAtLeast(0L)
        _positionMs.value = pos
        _state.update { it.copy(positionMs = pos) }
    }

    private fun persistSnapshot(explicitPositionMs: Long? = null) {
        val track = queueTracks.getOrNull(currentIndex) ?: _state.value.currentTrack ?: return
        val pos = (explicitPositionMs
            ?: primaryPlayer?.currentPosition
            ?: _positionMs.value).coerceAtLeast(0L)
        lastPersistedRealtimeMs = SystemClock.elapsedRealtime()
        playbackStore.save(
            SavedLocalPlaybackState(
                trackId = track.id,
                trackUri = track.uriString,
                positionMs = pos,
                isShuffleEnabled = isShuffleEnabled,
                repeatMode = repeatMode,
                queueTrackIds = queueTracks.map { it.id },
            ),
        )
    }

    private fun cancelCrossfadeAndReleaseStandby() {
        crossfadeJob?.cancel()
        crossfadeJob = null
        isCrossfadeInFlight = false
        releaseStandbyPlayer()
    }

    private fun releaseStandbyPlayer() {
        standbyPlayer?.let { p ->
            p.removeListener(standbyListener)
            runCatching {
                p.stop()
                p.release()
            }
        }
        standbyPlayer = null
        standbyIndex = -1
        standbyTrackId = null
        standbyReady = false
    }

    private fun syncAudioSessionId(sessionId: Int) {
        val normalized = if (sessionId > 0) sessionId else 0
        if (_state.value.audioSessionId == normalized) return
        _state.update { it.copy(audioSessionId = normalized) }
        onAudioSessionIdChanged?.invoke(normalized)
        if (_state.value.isPlaying && normalized > 0) {
            broadcastEffectSessionOpenIfNeeded()
        }
    }

    private fun broadcastEffectSessionOpenIfNeeded() {
        val sessionId = _state.value.audioSessionId
        if (sessionId <= 0 || sessionId == lastBroadcastSessionId) return
        if (lastBroadcastSessionId > 0) {
            broadcastEffectSessionClose()
        }
        val intent = Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
            putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, appContext.packageName)
            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        }
        runCatching { appContext.sendBroadcast(intent) }
        lastBroadcastSessionId = sessionId
    }

    private fun broadcastEffectSessionClose() {
        val sessionId = lastBroadcastSessionId
        if (sessionId <= 0) return
        val intent = Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
            putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, appContext.packageName)
        }
        runCatching { appContext.sendBroadcast(intent) }
        lastBroadcastSessionId = 0
    }

    private fun loadArtworkAsync(track: LocalTrack) {
        if (track.id == lastArtworkTrackId) return
        lastArtworkTrackId = track.id
        artworkJob?.cancel()
        _state.update { it.copy(albumArt = null, artAccentColorArgb = null) }
        artworkJob = scope.launch {
            val result = scanner.loadArtwork(track)
            if (lastArtworkTrackId == track.id) {
                _state.update {
                    it.copy(
                        albumArt = result.bitmap?.asImageBitmap(),
                        artAccentColorArgb = result.accentColorArgb,
                    )
                }
            }
        }
    }

    private fun buildMediaItem(track: LocalTrack): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .apply {
                if (!track.albumArtUriString.isNullOrBlank()) {
                    setArtworkUri(Uri.parse(track.albumArtUriString))
                }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(Uri.parse(track.uriString))
            .setMediaMetadata(metadata)
            .build()
    }

    companion object {
        private const val MEDIA_SESSION_ID = "drivedeck_local_music_session"
        private const val POSITION_TICK_MS = 200L
        private const val FADE_FRAME_MS = 16L
        private const val SILENCE_HOLD_MS = 25L
        private const val PLAY_FADE_MS = 260L
        private const val PAUSE_FADE_MS = 240L
        private const val MIN_CROSSFADE_MS = 1_500L
        private const val MAX_CROSSFADE_MS = 6_500L
        private const val PREBUFFER_LEAD_MS = 3_500L
        private const val CROSSFADE_WARMUP_TIMEOUT_MS = 240L
        private const val PERIODIC_PERSIST_INTERVAL_MS = 3_000L
    }
}
