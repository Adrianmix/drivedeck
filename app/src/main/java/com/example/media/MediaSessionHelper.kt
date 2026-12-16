package com.example.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.view.KeyEvent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RepeatModeState {
    NONE,
    ALL,
    ONE,
}

data class MediaPlaybackState(
    val hasNotificationAccess: Boolean = false,
    val hasActiveSession: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val sourcePackage: String = "",
    val albumArt: ImageBitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.NONE,
    val canSeek: Boolean = false,
)

class MediaSessionHelper(
    context: Context,
    private val scope: CoroutineScope,
) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mediaSessionManager =
        appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val audioManager =
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val listenerComponent =
        ComponentName(appContext, HeadUnitNotificationListenerService::class.java)

    private val _state = MutableStateFlow(
        MediaPlaybackState(hasNotificationAccess = hasNotificationListenerAccess(appContext))
    )
    val state: StateFlow<MediaPlaybackState> = _state.asStateFlow()

    private var isStarted = false
    private var activeCompatController: MediaControllerCompat? = null
    private var activeSessionToken: MediaSessionCompat.Token? = null
    private var lastBasePositionMs: Long = 0L
    private var lastUpdateRealtimeMs: Long = 0L
    private var lastPlaybackSpeed: Float = 1f
    private var tickerJob: Job? = null

    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            selectBestController(controllers.orEmpty())
        }

    private val controllerCallback = object : MediaControllerCompat.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadataCompat?) {
            applyMetadata(metadata)
        }

        override fun onPlaybackStateChanged(state: PlaybackStateCompat?) {
            applyPlaybackState(state)
        }

        override fun onShuffleModeChanged(shuffleMode: Int) {
            val enabled = shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_ALL ||
                shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_GROUP
            _state.update { it.copy(isShuffleEnabled = enabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = mapRepeatMode(repeatMode)) }
        }

        override fun onSessionDestroyed() {
            detachController()
            refreshActiveSessions()
        }
    }

    fun start() {
        val hasAccess = hasNotificationListenerAccess(appContext)
        _state.update { it.copy(hasNotificationAccess = hasAccess) }
        if (!hasAccess) {
            stopInternal(clearAccessFlag = true)
            return
        }
        if (isStarted) {
            refreshActiveSessions()
            return
        }
        isStarted = true
        try {
            mediaSessionManager.addOnActiveSessionsChangedListener(
                activeSessionsListener,
                listenerComponent,
                mainHandler,
            )
            refreshActiveSessions()
        } catch (_: SecurityException) {
            isStarted = false
            _state.update { MediaPlaybackState(hasNotificationAccess = false) }
        }
    }

    fun refreshPermissionAndSessions() {
        val hasAccess = hasNotificationListenerAccess(appContext)
        if (hasAccess) {
            start()
        } else {
            stopInternal(clearAccessFlag = true)
        }
    }

    fun stop() {
        stopInternal(clearAccessFlag = false)
    }

    private fun stopInternal(clearAccessFlag: Boolean) {
        if (isStarted) {
            runCatching {
                mediaSessionManager.removeOnActiveSessionsChangedListener(activeSessionsListener)
            }
            isStarted = false
        }
        detachController()
        if (clearAccessFlag) {
            _state.value = MediaPlaybackState(hasNotificationAccess = false)
        }
    }

    fun togglePlayPause() {
        val controller = activeCompatController
        if (controller != null) {
            if (_state.value.isPlaying) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    fun skipToNext() {
        val controller = activeCompatController
        if (controller != null) {
            controller.transportControls.skipToNext()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun skipToPrevious() {
        val controller = activeCompatController
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    fun seekTo(positionMs: Long) {
        val duration = _state.value.durationMs
        val clamped = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        activeCompatController?.transportControls?.seekTo(clamped)
        lastBasePositionMs = clamped
        lastUpdateRealtimeMs = SystemClock.elapsedRealtime()
        _state.update { it.copy(positionMs = clamped) }
    }

    fun toggleShuffle() {
        val controller = activeCompatController ?: return
        val nextMode = if (_state.value.isShuffleEnabled) {
            PlaybackStateCompat.SHUFFLE_MODE_NONE
        } else {
            PlaybackStateCompat.SHUFFLE_MODE_ALL
        }
        runCatching { controller.transportControls.setShuffleMode(nextMode) }
    }

    fun cycleRepeatMode() {
        val controller = activeCompatController ?: return
        val nextMode = when (_state.value.repeatMode) {
            RepeatModeState.NONE -> PlaybackStateCompat.REPEAT_MODE_ALL
            RepeatModeState.ALL -> PlaybackStateCompat.REPEAT_MODE_ONE
            RepeatModeState.ONE -> PlaybackStateCompat.REPEAT_MODE_NONE
        }
        runCatching { controller.transportControls.setRepeatMode(nextMode) }
    }

    private fun refreshActiveSessions() {
        try {
            val controllers = mediaSessionManager.getActiveSessions(listenerComponent)
            selectBestController(controllers)
        } catch (_: SecurityException) {
            _state.value = MediaPlaybackState(hasNotificationAccess = false)
        }
    }

    private fun selectBestController(controllers: List<MediaController>) {
        if (controllers.isEmpty()) {
            detachController()
            _state.value = MediaPlaybackState(hasNotificationAccess = true)
            return
        }

        val chosen = controllers.maxByOrNull { controller ->
            val playbackRank = when (controller.playbackState?.state) {
                PlaybackState.STATE_PLAYING -> 4
                PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING -> 3
                PlaybackState.STATE_PAUSED -> 2
                else -> 1
            }
            val metadataBonus = if (controller.metadata != null) 1 else 0
            playbackRank * 10 + metadataBonus
        } ?: controllers.first()

        val compatToken = MediaSessionCompat.Token.fromToken(chosen.sessionToken)
        if (compatToken == activeSessionToken && activeCompatController != null) {
            applyMetadata(activeCompatController?.metadata)
            applyPlaybackState(activeCompatController?.playbackState)
            return
        }

        detachController()

        runCatching {
            val compat = MediaControllerCompat(appContext, compatToken)
            compat.registerCallback(controllerCallback, mainHandler)
            activeCompatController = compat
            activeSessionToken = compatToken

            val shuffleEnabled = compat.shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_ALL ||
                compat.shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_GROUP

            _state.update {
                it.copy(
                    hasNotificationAccess = true,
                    hasActiveSession = true,
                    sourcePackage = chosen.packageName.orEmpty(),
                    isShuffleEnabled = shuffleEnabled,
                    repeatMode = mapRepeatMode(compat.repeatMode),
                )
            }
            applyMetadata(compat.metadata)
            applyPlaybackState(compat.playbackState)
        }.onFailure {
            detachController()
        }
    }

    private fun detachController() {
        stopTicker()
        activeCompatController?.let { controller ->
            runCatching { controller.unregisterCallback(controllerCallback) }
        }
        activeCompatController = null
        activeSessionToken = null
    }

    private fun applyMetadata(metadata: MediaMetadataCompat?) {
        val title = metadata?.getString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadataCompat.METADATA_KEY_TITLE).orEmpty()

        val artist = metadata?.getString(MediaMetadataCompat.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadataCompat.METADATA_KEY_ALBUM_ARTIST)
                ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE).orEmpty()

        val duration = metadata?.getLong(MediaMetadataCompat.METADATA_KEY_DURATION)
            ?.coerceAtLeast(0L) ?: 0L

        val rawBitmap = metadata?.getBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadataCompat.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON)

        val scaledArt = rawBitmap?.let { scaleDownArtwork(it).asImageBitmap() }

        _state.update { current ->
            current.copy(
                hasActiveSession = activeCompatController != null,
                title = title,
                artist = artist,
                durationMs = duration,
                albumArt = scaledArt,
                canSeek = duration > 0L && (current.canSeek || activeSupportsSeek()),
            )
        }
    }

    private fun applyPlaybackState(playbackState: PlaybackStateCompat?) {
        val stateCode = playbackState?.state ?: PlaybackStateCompat.STATE_NONE
        val isPlaying = stateCode == PlaybackStateCompat.STATE_PLAYING
        val basePos = playbackState?.position?.coerceAtLeast(0L) ?: 0L
        val updateTime = playbackState?.lastPositionUpdateTime?.takeIf { it > 0L }
            ?: SystemClock.elapsedRealtime()
        val speed = playbackState?.playbackSpeed?.takeIf { it > 0f } ?: 1f

        lastBasePositionMs = basePos
        lastUpdateRealtimeMs = updateTime
        lastPlaybackSpeed = speed

        val computedPos = computeCurrentPositionMs(isPlaying)
        val duration = _state.value.durationMs
        val clampedPos = if (duration > 0L) computedPos.coerceIn(0L, duration) else computedPos
        val supportsSeek = playbackState != null &&
            (playbackState.actions and PlaybackStateCompat.ACTION_SEEK_TO) != 0L

        _state.update { current ->
            current.copy(
                hasActiveSession = activeCompatController != null,
                isPlaying = isPlaying,
                positionMs = clampedPos,
                canSeek = supportsSeek && current.durationMs > 0L,
            )
        }

        if (isPlaying) {
            startTicker()
        } else {
            stopTicker()
        }
    }

    private fun activeSupportsSeek(): Boolean {
        val actions = activeCompatController?.playbackState?.actions ?: 0L
        return (actions and PlaybackStateCompat.ACTION_SEEK_TO) != 0L
    }

    private fun computeCurrentPositionMs(isPlaying: Boolean): Long {
        if (!isPlaying) return lastBasePositionMs
        val elapsed = (SystemClock.elapsedRealtime() - lastUpdateRealtimeMs).coerceAtLeast(0L)
        return lastBasePositionMs + (elapsed * lastPlaybackSpeed).toLong()
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                delay(1_000L)
                val current = _state.value
                if (!current.isPlaying) break
                val nextPos = computeCurrentPositionMs(isPlaying = true)
                val clamped = if (current.durationMs > 0L) {
                    nextPos.coerceIn(0L, current.durationMs)
                } else {
                    nextPos
                }
                _state.update { it.copy(positionMs = clamped) }
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    private fun scaleDownArtwork(bitmap: Bitmap): Bitmap {
        val maxDim = MAX_ARTWORK_PX
        if (bitmap.width <= maxDim && bitmap.height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    private fun mapRepeatMode(mode: Int): RepeatModeState = when (mode) {
        PlaybackStateCompat.REPEAT_MODE_ONE -> RepeatModeState.ONE
        PlaybackStateCompat.REPEAT_MODE_ALL,
        PlaybackStateCompat.REPEAT_MODE_GROUP -> RepeatModeState.ALL
        else -> RepeatModeState.NONE
    }

    companion object {
        private const val MAX_ARTWORK_PX = 384

        fun hasNotificationListenerAccess(context: Context): Boolean =
            NotificationManagerCompat.getEnabledListenerPackages(context.applicationContext)
                .contains(context.packageName)

        fun formatDuration(durationMs: Long): String {
            val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1_000L
            val hours = totalSeconds / 3_600L
            val minutes = (totalSeconds % 3_600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0L) {
                String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
            }
        }
    }
}
