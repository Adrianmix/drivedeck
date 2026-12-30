package com.example.media

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Handler
import android.os.Looper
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

/**
 * Dedicated local music playback engine built on Media3 ExoPlayer.
 *
 * Key design choices for car head units:
 * - **Lazy player allocation:** ExoPlayer is only created when local playback actually starts.
 * - **DSP / Equalizer safe:** Uses a single persistent [primaryPlayer] audio session ID and
 *   broadcasts `ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION` / `CLOSE` so external EQ/DSP apps
 *   attach reliably without dropping out between tracks.
 * - **Smooth fades & optional crossfade:** Supports play/pause/skip volume ramps plus an optional
 *   2/4/6s crossfade using a short-lived transient fade-out player (automatically bypassed when
 *   Performance Mode is active to protect low-RAM head units).
 */
class LocalMusicController(
    context: Context,
    private val scope: CoroutineScope,
    private val scanner: LocalMusicScanner,
    private val onAudioSessionIdChanged: (Int) -> Unit = {},
    private val onLocalPlaybackStarted: () -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(LocalMusicPlaybackState())
    val state: StateFlow<LocalMusicPlaybackState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private var primaryPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var fadingOutPlayer: ExoPlayer? = null

    private var positionJob: Job? = null
    private var fadeJob: Job? = null
    private var crossfadeJob: Job? = null
    private var artworkJob: Job? = null
    private var lastArtworkTrackId: String? = null
    private var lastBroadcastSessionId: Int = 0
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
    private var shuffleOrder: List<Int> = emptyList()
    private var repeatMode: RepeatModeState = RepeatModeState.NONE
    private var isShuffleEnabled: Boolean = false

    private val mediaAudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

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
                onLocalPlaybackStarted()
            } else {
                stopPositionTicker()
                updatePositionSnapshot()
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
                    startTrackAtIndex(nextIdx, autoCrossfade = false)
                }
            }
        }
    }

    fun updateAudioOptions(
        fadeOnPlayPause: Boolean,
        crossfadeSeconds: Int,
        isPerformanceMode: Boolean,
    ) {
        this.fadeOnPlayPause = fadeOnPlayPause
        this.crossfadeSeconds = LocalMusicConstants.normalizeCrossfadeSeconds(crossfadeSeconds)
        this.isPerformanceMode = isPerformanceMode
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
            startTrackAtIndex(targetIdx, autoCrossfade = false)
        }
    }

    /**
     * Preloads the scanned library queue and stages the first track (paused, ready to play)
     * without allocating ExoPlayer until the user presses Play.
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
            queueTracks = tracks
            currentIndex = 0
            val first = tracks.first()
            _positionMs.value = 0L
            _state.update {
                it.copy(
                    hasLoadedTrack = true,
                    queue = tracks,
                    currentIndex = 0,
                    currentTrack = first,
                    isPlaying = false,
                    isBuffering = false,
                    positionMs = 0L,
                    durationMs = first.durationMs.coerceAtLeast(0L),
                    isShuffleEnabled = isShuffleEnabled,
                    repeatMode = repeatMode,
                )
            }
            loadArtworkAsync(first)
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
            _state.update { it.copy(isShuffleEnabled = isShuffleEnabled) }
            startTrackAtIndex(startIdx, autoCrossfade = false)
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
            startTrackAtIndex(index, autoCrossfade = false)
        }
    }

    fun togglePlayPause() {
        mainHandler.post {
            val player = primaryPlayer ?: run {
                if (queueTracks.isNotEmpty()) {
                    val idx = currentIndex.takeIf { it in queueTracks.indices } ?: 0
                    startTrackAtIndex(idx, autoCrossfade = false)
                }
                return@post
            }

            if (player.isPlaying || player.playWhenReady) {
                pauseWithOptionalFade(player)
            } else {
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                }
                playWithOptionalFade(player)
            }
        }
    }

    fun pauseImmediately() {
        mainHandler.post {
            fadeJob?.cancel()
            crossfadeJob?.cancel()
            releaseFadingOutPlayer()
            primaryPlayer?.let { p ->
                p.volume = 1f
                p.playWhenReady = false
            }
            _state.update { it.copy(isPlaying = false) }
            stopPositionTicker()
        }
    }

    fun skipNext() {
        mainHandler.post {
            val nextIdx = resolveNextIndex(manualSkip = true) ?: return@post
            val shouldCrossfade = shouldUseCrossfade() && primaryPlayer?.isPlaying == true
            if (shouldCrossfade) {
                crossfadeToIndex(nextIdx, crossfadeSeconds * 1000L)
            } else {
                fadeOutThenSwitch(nextIdx)
            }
        }
    }

    fun skipPrevious() {
        mainHandler.post {
            val player = primaryPlayer
            if (player != null && player.currentPosition > 3_500L) {
                seekTo(0L)
                return@post
            }
            val prevIdx = resolvePreviousIndex() ?: return@post
            fadeOutThenSwitch(prevIdx)
        }
    }

    fun seekTo(positionMs: Long) {
        mainHandler.post {
            val player = primaryPlayer ?: return@post
            val duration = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
            val clamped = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
            player.seekTo(clamped)
            _positionMs.value = clamped
            _state.update { it.copy(positionMs = clamped) }
        }
    }

    fun seekBy(deltaMs: Long) {
        mainHandler.post {
            val player = primaryPlayer ?: return@post
            seekTo(player.currentPosition + deltaMs)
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
            _state.update { it.copy(isShuffleEnabled = isShuffleEnabled) }
        }
    }

    fun cycleRepeatMode() {
        mainHandler.post {
            repeatMode = when (repeatMode) {
                RepeatModeState.NONE -> RepeatModeState.ALL
                RepeatModeState.ALL -> RepeatModeState.ONE
                RepeatModeState.ONE -> RepeatModeState.NONE
            }
            _state.update { it.copy(repeatMode = repeatMode) }
        }
    }

    fun onTrimMemory() {
        mainHandler.post {
            releaseFadingOutPlayer()
            if (primaryPlayer?.isPlaying != true) {
                _state.update { it.copy(albumArt = null) }
                lastArtworkTrackId = null
            }
        }
    }

    fun release() {
        mainHandler.post {
            stopPositionTicker()
            fadeJob?.cancel()
            crossfadeJob?.cancel()
            artworkJob?.cancel()
            releaseFadingOutPlayer()
            broadcastEffectSessionClose()
            LocalMusicSessionRegistry.clearCallbacks()
            LocalMusicSessionRegistry.updateNowPlaying("", "", false)
            LocalMusicSessionRegistry.activeSession = null
            runCatching { mediaSession?.release() }
            mediaSession = null
            primaryPlayer?.removeListener(playerListener)
            runCatching { primaryPlayer?.release() }
            primaryPlayer = null
            onAudioSessionIdChanged(0)
            if (serviceStarted || LocalMusicSessionRegistry.isServiceRunning) {
                runCatching { appContext.stopService(Intent(appContext, LocalMusicPlaybackService::class.java)) }
                serviceStarted = false
                LocalMusicSessionRegistry.isServiceRunning = false
            }
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        primaryPlayer?.let { return it }

        val player = ExoPlayer.Builder(appContext)
            .setAudioAttributes(mediaAudioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.addListener(playerListener)
        primaryPlayer = player

        val session = MediaSession.Builder(appContext, player)
            .setId(MEDIA_SESSION_ID)
            .build()
        mediaSession = session
        LocalMusicSessionRegistry.activeSession = session
        LocalMusicSessionRegistry.onTogglePlayPause = ::togglePlayPause
        LocalMusicSessionRegistry.onSkipNext = ::skipNext
        LocalMusicSessionRegistry.onSkipPrevious = ::skipPrevious

        syncAudioSessionId(player.audioSessionId)
        return player
    }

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

    private fun startTrackAtIndex(index: Int, autoCrossfade: Boolean) {
        if (index !in queueTracks.indices) return
        val track = queueTracks[index]
        currentIndex = index
        fadeJob?.cancel()
        if (!autoCrossfade) {
            crossfadeJob?.cancel()
            releaseFadingOutPlayer()
            isCrossfadeInFlight = false
        }

        val player = ensurePlayer()
        if (autoCrossfade) {
            player.volume = 0f
        }
        player.setMediaItem(buildMediaItem(track))
        player.prepare()
        if (fadeOnPlayPause && !autoCrossfade) {
            player.volume = 0f
            player.playWhenReady = true
            animatePrimaryVolume(from = 0f, to = 1f, durationMs = PLAY_FADE_MS)
        } else if (!autoCrossfade) {
            player.volume = 1f
            player.playWhenReady = true
        } else {
            player.playWhenReady = true
        }

        _positionMs.value = 0L
        _state.update {
            it.copy(
                hasLoadedTrack = true,
                queue = queueTracks,
                currentIndex = currentIndex,
                currentTrack = track,
                isPlaying = true,
                isBuffering = true,
                positionMs = 0L,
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
        startPlaybackServiceIfNeeded()
        loadArtworkAsync(track)
        broadcastEffectSessionOpenIfNeeded()
        startPositionTicker()
        onLocalPlaybackStarted()
    }

    private fun fadeOutThenSwitch(nextIdx: Int) {
        val player = primaryPlayer
        if (player == null || !fadeOnPlayPause || !player.isPlaying) {
            startTrackAtIndex(nextIdx, autoCrossfade = false)
            return
        }
        fadeJob?.cancel()
        fadeJob = scope.launch(Dispatchers.Main) {
            val steps = 8
            val startVol = runCatching { player.volume }.getOrDefault(1f)
            val stepDelay = (SKIP_FADE_MS / steps).coerceAtLeast(16L)
            for (i in 1..steps) {
                if (primaryPlayer !== player) return@launch
                val factor = 1f - LocalMusicConstants.fadeCurve(i.toFloat() / steps)
                runCatching { player.volume = (startVol * factor).coerceIn(0f, 1f) }
                delay(stepDelay)
            }
            if (primaryPlayer !== player) return@launch
            startTrackAtIndex(nextIdx, autoCrossfade = false)
        }
    }

    /**
     * Smooth crossfade that keeps [primaryPlayer]'s audioSessionId intact so DSP/equalizer apps
     * and the live visualizer never drop out between songs.
     */
    private fun crossfadeToIndex(nextIdx: Int, fadeDurationMs: Long) {
        val current = primaryPlayer ?: run {
            startTrackAtIndex(nextIdx, autoCrossfade = false)
            return
        }
        val outgoingTrack = queueTracks.getOrNull(currentIndex) ?: run {
            startTrackAtIndex(nextIdx, autoCrossfade = false)
            return
        }
        val outgoingPos = current.currentPosition.coerceAtLeast(0L)
        val outgoingVolume = current.volume.coerceIn(0f, 1f)

        crossfadeJob?.cancel()
        releaseFadingOutPlayer()
        isCrossfadeInFlight = true

        // Spawn a transient player just to fade out the tail of the previous track.
        val tailPlayer = runCatching {
            ExoPlayer.Builder(appContext)
                .setAudioAttributes(mediaAudioAttributes, /* handleAudioFocus = */ false)
                .build()
                .apply {
                    setMediaItem(buildMediaItem(outgoingTrack))
                    seekTo(outgoingPos)
                    volume = outgoingVolume
                    prepare()
                    playWhenReady = true
                }
        }.getOrNull()
        fadingOutPlayer = tailPlayer

        startTrackAtIndex(nextIdx, autoCrossfade = true)
        current.volume = 0f
        current.playWhenReady = true

        val safeDuration = fadeDurationMs.coerceIn(1_500L, 6_500L)
        val stepMs = 50L
        val totalSteps = (safeDuration / stepMs).toInt().coerceAtLeast(10)

        crossfadeJob = scope.launch(Dispatchers.Main) {
            try {
                for (step in 1..totalSteps) {
                    val t = step.toFloat() / totalSteps.toFloat()
                    val fadeIn = LocalMusicConstants.fadeCurve(t)
                    val fadeOut = (1f - fadeIn) * outgoingVolume
                    primaryPlayer?.volume = fadeIn
                    fadingOutPlayer?.volume = fadeOut.coerceIn(0f, 1f)
                    delay(stepMs)
                }
                primaryPlayer?.volume = 1f
            } finally {
                releaseFadingOutPlayer()
                isCrossfadeInFlight = false
            }
        }
    }

    private fun playWithOptionalFade(player: ExoPlayer) {
        fadeJob?.cancel()
        if (!fadeOnPlayPause) {
            player.volume = 1f
            player.playWhenReady = true
            return
        }
        player.volume = 0f
        player.playWhenReady = true
        animatePrimaryVolume(from = 0f, to = 1f, durationMs = PLAY_FADE_MS)
    }

    private fun pauseWithOptionalFade(player: ExoPlayer) {
        fadeJob?.cancel()
        if (!fadeOnPlayPause || !player.isPlaying) {
            player.volume = 1f
            player.playWhenReady = false
            return
        }
        fadeJob = scope.launch(Dispatchers.Main) {
            val steps = 10
            val startVol = runCatching { player.volume }.getOrDefault(1f)
            val stepDelay = (PAUSE_FADE_MS / steps).coerceAtLeast(16L)
            for (i in 1..steps) {
                if (primaryPlayer !== player) return@launch
                val factor = 1f - LocalMusicConstants.fadeCurve(i.toFloat() / steps)
                runCatching { player.volume = (startVol * factor).coerceIn(0f, 1f) }
                delay(stepDelay)
            }
            if (primaryPlayer !== player) return@launch
            runCatching {
                player.playWhenReady = false
                player.volume = 1f
            }
        }
    }

    private fun animatePrimaryVolume(from: Float, to: Float, durationMs: Long) {
        val player = primaryPlayer ?: return
        fadeJob?.cancel()
        fadeJob = scope.launch(Dispatchers.Main) {
            val steps = 12
            val stepDelay = (durationMs / steps).coerceAtLeast(16L)
            for (i in 1..steps) {
                if (primaryPlayer !== player) return@launch
                val curve = LocalMusicConstants.fadeCurve(i.toFloat() / steps)
                runCatching { player.volume = (from + (to - from) * curve).coerceIn(0f, 1f) }
                delay(stepDelay)
            }
            if (primaryPlayer === player) {
                runCatching { player.volume = to.coerceIn(0f, 1f) }
            }
        }
    }

    private fun handleTrackEnded() {
        val nextIdx = resolveNextIndex(manualSkip = false)
        if (nextIdx != null) {
            startTrackAtIndex(nextIdx, autoCrossfade = false)
        } else {
            _state.update { it.copy(isPlaying = false, positionMs = 0L) }
            _positionMs.value = 0L
            stopPositionTicker()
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
        positionJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val player = primaryPlayer ?: break
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
                _positionMs.value = pos

                if (dur > 0L && _state.value.durationMs != dur) {
                    _state.update { it.copy(durationMs = dur) }
                }

                // Trigger seamless crossfade before the end of the track when enabled.
                if (player.isPlaying && shouldUseCrossfade() && !isCrossfadeInFlight && dur > 0L) {
                    val fadeMs = (crossfadeSeconds * 1000L).coerceAtMost((dur * 0.45f).roundToLong())
                    val remaining = dur - pos
                    if (fadeMs >= 1_500L && remaining in 400L..fadeMs) {
                        val nextIdx = resolveNextIndex(manualSkip = false)
                        if (nextIdx != null && nextIdx != currentIndex) {
                            crossfadeToIndex(nextIdx, remaining)
                        }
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
        val pos = primaryPlayer?.currentPosition?.coerceAtLeast(0L) ?: 0L
        _positionMs.value = pos
        _state.update { it.copy(positionMs = pos) }
    }

    private fun releaseFadingOutPlayer() {
        fadingOutPlayer?.let { p ->
            runCatching {
                p.stop()
                p.release()
            }
        }
        fadingOutPlayer = null
    }

    private fun syncAudioSessionId(sessionId: Int) {
        val normalized = if (sessionId > 0) sessionId else 0
        if (_state.value.audioSessionId == normalized) return
        _state.update { it.copy(audioSessionId = normalized) }
        onAudioSessionIdChanged(normalized)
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
        private const val POSITION_TICK_MS = 250L
        private const val PLAY_FADE_MS = 260L
        private const val PAUSE_FADE_MS = 240L
        private const val SKIP_FADE_MS = 180L
    }
}
