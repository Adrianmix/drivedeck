package com.example.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.view.KeyEvent
import androidx.media.MediaBrowserServiceCompat
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class RepeatModeState {
    NONE,
    ALL,
    ONE,
}

@Immutable
data class MediaSessionSummary(
    val packageName: String,
    val appName: String,
    val appIcon: ImageBitmap?,
    val isPlaying: Boolean,
    val isSelected: Boolean,
)

@Immutable
data class MediaQueueItemState(
    val queueId: Long,
    val title: String,
    val subtitle: String,
    val isActive: Boolean,
    val mediaId: String? = null,
)

@Immutable
data class MediaTrackHistoryItem(
    val key: String,
    val title: String,
    val artist: String,
    val sourcePackage: String,
    val sourceAppName: String,
    val timestampMs: Long,
)

@Immutable
data class MediaPlaybackState(
    val hasNotificationAccess: Boolean = false,
    val hasActiveSession: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val sourcePackage: String = "",
    val sourceAppName: String = "",
    val sourceAppIcon: ImageBitmap? = null,
    val albumArt: ImageBitmap? = null,
    val artAccentColorArgb: Int? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.NONE,
    val canSeek: Boolean = false,
    val activeSessions: List<MediaSessionSummary> = emptyList(),
    val queue: List<MediaQueueItemState> = emptyList(),
    val activeQueueItemId: Long? = null,
    val trackHistory: List<MediaTrackHistoryItem> = emptyList(),
)

class MediaSessionHelper(
    context: Context,
    private val scope: CoroutineScope,
) {

    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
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
    private var latestControllers: List<MediaController> = emptyList()
    private var preferredPackageName: String? = null
    private var activeCompatController: MediaControllerCompat? = null
    private var activePlatformController: MediaController? = null
    private var activeSessionToken: MediaSessionCompat.Token? = null
    private var lastBasePositionMs: Long = 0L
    private var lastUpdateRealtimeMs: Long = 0L
    private var lastPlaybackSpeed: Float = 1f
    private var currentTrackKey: String = ""
    private var tickerJob: Job? = null
    private var queueRetryJob: Job? = null
    private var mediaBrowser: MediaBrowserCompat? = null
    private var connectedBrowserPackage: String = ""
    private var browserAttemptedPackage: String = ""
    private var isBrowserFallbackQueue: Boolean = false
    private val browserCollectedItems = ArrayList<MediaQueueItemState>()
    private val browserVisitedIds = HashSet<String>()
    private var browserPendingSubscriptions: Int = 0
    private var browserGeneration: Int = 0
    private var trackHistoryList: List<MediaTrackHistoryItem> = emptyList()

    var onSessionChanged: (() -> Unit)? = null

    private val appLabelCache = HashMap<String, String>()
    private val appIconCache = HashMap<String, ImageBitmap?>()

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
            refreshSessionSummaries()
        }

        override fun onQueueChanged(queue: MutableList<MediaSessionCompat.QueueItem>?) {
            applyQueue(queue, activeCompatController?.playbackState?.activeQueueItemId)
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
        latestControllers = emptyList()
        detachController()
        if (clearAccessFlag) {
            _state.value = MediaPlaybackState(
                hasNotificationAccess = false,
                trackHistory = trackHistoryList,
            )
        }
    }

    fun selectSession(packageName: String) {
        preferredPackageName = packageName
        if (latestControllers.isEmpty()) {
            refreshActiveSessions()
        } else {
            selectBestController(latestControllers)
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

    fun play() {
        if (_state.value.isPlaying) return
        val controller = activeCompatController
        if (controller != null) {
            controller.transportControls.play()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY)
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

    fun rewindBy(deltaMs: Long = SKIP_INTERVAL_MS) {
        val current = _state.value
        val target = (current.positionMs - deltaMs).coerceAtLeast(0L)
        seekTo(target)
    }

    fun fastForwardBy(deltaMs: Long = SKIP_INTERVAL_MS) {
        val current = _state.value
        val target = if (current.durationMs > 0L) {
            (current.positionMs + deltaMs).coerceAtMost(current.durationMs)
        } else {
            current.positionMs + deltaMs
        }
        seekTo(target)
    }

    fun seekTo(positionMs: Long) {
        val duration = _state.value.durationMs
        val clamped = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        activeCompatController?.transportControls?.seekTo(clamped)
        lastBasePositionMs = clamped
        lastUpdateRealtimeMs = SystemClock.elapsedRealtime()
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipToQueueItem(queueId: Long) {
        val item = _state.value.queue.firstOrNull { it.queueId == queueId }
        if (item != null) {
            selectQueueItem(item)
            return
        }
        val controller = activeCompatController ?: return
        runCatching {
            controller.transportControls.skipToQueueItem(queueId)
            if (!_state.value.isPlaying) {
                controller.transportControls.play()
            }
        }
        markQueueItemActive(queueId)
    }

    fun selectQueueItem(item: MediaQueueItemState) {
        val controller = activeCompatController ?: return
        runCatching {
            val mediaId = item.mediaId
            if (!mediaId.isNullOrBlank()) {
                controller.transportControls.playFromMediaId(mediaId, null)
            } else {
                controller.transportControls.skipToQueueItem(item.queueId)
            }
            if (!_state.value.isPlaying) {
                controller.transportControls.play()
            }
        }
        markQueueItemActive(item.queueId)
    }

    fun playAllFromQueue() {
        val controller = activeCompatController ?: return
        val firstItem = _state.value.queue.firstOrNull()
        runCatching {
            controller.transportControls.setShuffleMode(PlaybackStateCompat.SHUFFLE_MODE_NONE)
            if (firstItem != null) {
                val mediaId = firstItem.mediaId
                if (!mediaId.isNullOrBlank()) {
                    controller.transportControls.playFromMediaId(mediaId, null)
                } else {
                    controller.transportControls.skipToQueueItem(firstItem.queueId)
                }
            }
            controller.transportControls.play()
        }
        if (firstItem != null) markQueueItemActive(firstItem.queueId)
    }

    fun shuffleAndPlayQueue() {
        val controller = activeCompatController ?: return
        val queue = _state.value.queue
        val chosenItem = if (queue.isNotEmpty()) queue.random() else null
        runCatching {
            controller.transportControls.setShuffleMode(PlaybackStateCompat.SHUFFLE_MODE_ALL)
            if (chosenItem != null) {
                val mediaId = chosenItem.mediaId
                if (!mediaId.isNullOrBlank()) {
                    controller.transportControls.playFromMediaId(mediaId, null)
                } else {
                    controller.transportControls.skipToQueueItem(chosenItem.queueId)
                }
            }
            controller.transportControls.play()
        }
        if (chosenItem != null) markQueueItemActive(chosenItem.queueId)
    }

    fun refreshQueue() {
        val controller = activeCompatController
        browserAttemptedPackage = ""
        if (controller != null) {
            runCatching {
                applyQueue(resolveSessionQueue(controller), controller.playbackState?.activeQueueItemId)
            }
        }
        refreshActiveSessions()
        if (_state.value.queue.isEmpty() || isBrowserFallbackQueue) {
            scheduleQueueRetryAndBrowserFallback(forceBrowser = true)
        }
    }

    fun playHistoryItem(item: MediaTrackHistoryItem): Boolean {
        val controller = activeCompatController ?: return false
        val query = listOf(item.title, item.artist)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .trim()
        if (query.isEmpty()) return false
        return runCatching {
            controller.transportControls.playFromSearch(query, null)
            true
        }.getOrDefault(false)
    }

    private fun markQueueItemActive(queueId: Long) {
        _state.update { current ->
            current.copy(
                activeQueueItemId = queueId,
                queue = current.queue.map { item -> item.copy(isActive = item.queueId == queueId) },
            )
        }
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
            latestControllers = emptyList()
            _state.value = MediaPlaybackState(
                hasNotificationAccess = false,
                trackHistory = trackHistoryList,
            )
        }
    }

    private fun selectBestController(controllers: List<MediaController>) {
        latestControllers = controllers
        if (controllers.isEmpty()) {
            preferredPackageName = null
            detachController()
            _state.value = MediaPlaybackState(
                hasNotificationAccess = true,
                trackHistory = trackHistoryList,
            )
            return
        }

        val preferred = preferredPackageName
        val chosen = controllers.firstOrNull { preferred != null && it.packageName == preferred }
            ?: controllers.maxByOrNull { controller ->
                val playbackRank = when (controller.playbackState?.state) {
                    PlaybackState.STATE_PLAYING -> 4
                    PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING -> 3
                    PlaybackState.STATE_PAUSED -> 2
                    else -> 1
                }
                val metadataBonus = if (controller.metadata != null) 1 else 0
                playbackRank * 10 + metadataBonus
            } ?: controllers.first()

        if (preferred != null && chosen.packageName != preferred) {
            preferredPackageName = null
        }

        val selectedPackage = chosen.packageName.orEmpty()
        val summaries = buildSessionSummaries(controllers, selectedPackage)
        val compatToken = MediaSessionCompat.Token.fromToken(chosen.sessionToken)

        if (compatToken == activeSessionToken && activeCompatController != null) {
            activePlatformController = chosen
            _state.update {
                it.copy(
                    hasNotificationAccess = true,
                    activeSessions = summaries,
                    sourcePackage = selectedPackage,
                    sourceAppName = resolveAppLabel(selectedPackage),
                    sourceAppIcon = resolveAppIcon(selectedPackage),
                )
            }
            applyMetadata(activeCompatController?.metadata)
            applyPlaybackState(activeCompatController?.playbackState)
            applyQueue(
                activeCompatController?.let { resolveSessionQueue(it) },
                activeCompatController?.playbackState?.activeQueueItemId,
            )
            if (_state.value.queue.isEmpty()) {
                scheduleQueueRetryAndBrowserFallback(forceBrowser = false)
            }
            return
        }

        detachController()

        runCatching {
            val compat = MediaControllerCompat(appContext, compatToken)
            compat.registerCallback(controllerCallback, mainHandler)
            activeCompatController = compat
            activePlatformController = chosen
            activeSessionToken = compatToken

            val shuffleEnabled = compat.shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_ALL ||
                compat.shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_GROUP

            _state.update {
                it.copy(
                    hasNotificationAccess = true,
                    hasActiveSession = true,
                    sourcePackage = selectedPackage,
                    sourceAppName = resolveAppLabel(selectedPackage),
                    sourceAppIcon = resolveAppIcon(selectedPackage),
                    isShuffleEnabled = shuffleEnabled,
                    repeatMode = mapRepeatMode(compat.repeatMode),
                    activeSessions = summaries,
                )
            }
            applyMetadata(compat.metadata)
            applyPlaybackState(compat.playbackState)
            applyQueue(resolveSessionQueue(compat), compat.playbackState?.activeQueueItemId)
            if (_state.value.queue.isEmpty()) {
                scheduleQueueRetryAndBrowserFallback(forceBrowser = false)
            }
            onSessionChanged?.invoke()
        }.onFailure {
            detachController()
        }
    }

    private fun refreshSessionSummaries() {
        val controllers = latestControllers
        val selectedPkg = _state.value.sourcePackage
        if (controllers.isEmpty()) return
        val summaries = buildSessionSummaries(controllers, selectedPkg)
        _state.update { it.copy(activeSessions = summaries) }
    }

    private fun buildSessionSummaries(
        controllers: List<MediaController>,
        selectedPackage: String,
    ): List<MediaSessionSummary> = controllers
        .distinctBy { it.packageName }
        .map { controller ->
            val pkg = controller.packageName.orEmpty()
            MediaSessionSummary(
                packageName = pkg,
                appName = resolveAppLabel(pkg),
                appIcon = resolveAppIcon(pkg),
                isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING,
                isSelected = pkg == selectedPackage,
            )
        }
        .sortedWith(
            compareByDescending<MediaSessionSummary> { it.isSelected }
                .thenByDescending { it.isPlaying }
                .thenBy { it.appName.lowercase() },
        )

    private fun resolveAppLabel(packageName: String): String {
        if (packageName.isBlank()) return ""
        appLabelCache[packageName]?.let { return it }
        val label = runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString().trim()
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: packageName.substringAfterLast('.')
        appLabelCache[packageName] = label
        return label
    }

    private fun resolveAppIcon(packageName: String): ImageBitmap? {
        if (packageName.isBlank()) return null
        if (appIconCache.containsKey(packageName)) return appIconCache[packageName]
        val icon = runCatching {
            packageManager.getApplicationIcon(packageName)
                .toBitmap(width = SOURCE_ICON_PX, height = SOURCE_ICON_PX)
                .asImageBitmap()
        }.getOrNull()
        appIconCache[packageName] = icon
        return icon
    }

    private fun detachController() {
        stopTicker()
        queueRetryJob?.cancel()
        queueRetryJob = null
        disconnectMediaBrowser()
        activeCompatController?.let { controller ->
            runCatching { controller.unregisterCallback(controllerCallback) }
        }
        activeCompatController = null
        activePlatformController = null
        activeSessionToken = null
        currentTrackKey = ""
        lastBasePositionMs = 0L
        lastUpdateRealtimeMs = 0L
        lastPlaybackSpeed = 1f
        isBrowserFallbackQueue = false
        browserAttemptedPackage = ""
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

        val album = metadata?.getString(MediaMetadataCompat.METADATA_KEY_ALBUM)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadataCompat.METADATA_KEY_DISPLAY_DESCRIPTION).orEmpty()

        val duration = metadata?.getLong(MediaMetadataCompat.METADATA_KEY_DURATION)
            ?.coerceAtLeast(0L) ?: 0L

        val rawBitmap = metadata?.getBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadataCompat.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON)

        val scaledArt = rawBitmap?.let { scaleDownArtwork(it) }
        val artAccent = scaledArt?.let { extractAccentColorArgb(it) }

        val newTrackKey = "$title|$artist|$album|$duration"
        val previousDuration = _state.value.durationMs
        val hadTrackBefore = currentTrackKey.isNotEmpty()
        val hasTrackInfo = title.isNotBlank() || duration > 0L
        val trackChanged = hadTrackBefore && hasTrackInfo && newTrackKey != currentTrackKey
        if (hasTrackInfo) {
            currentTrackKey = newTrackKey
        }

        val controllerState = activeCompatController?.playbackState
        var overridePositionMs: Long? = null
        var shouldStartTicker = _state.value.isPlaying

        if (trackChanged) {
            val now = SystemClock.elapsedRealtime()
            val pbState = controllerState?.state ?: PlaybackStateCompat.STATE_NONE
            val pbIsPlaying = pbState == PlaybackStateCompat.STATE_PLAYING
            val pbPos = controllerState?.position?.coerceAtLeast(0L) ?: 0L
            val pbUpdate = controllerState?.lastPositionUpdateTime?.takeIf { it > 0L } ?: 0L
            val pbSpeed = controllerState?.playbackSpeed?.takeIf { it > 0f } ?: 1f
            val pbAgeMs = if (pbUpdate > 0L) (now - pbUpdate).coerceAtLeast(0L) else Long.MAX_VALUE
            val posNearOldEnd = previousDuration > 0L && pbPos >= (previousDuration - 2_000L).coerceAtLeast(0L)
            val posExceedsNewDuration = duration > 0L && pbPos >= duration
            val isStale = pbUpdate == 0L || posNearOldEnd || posExceedsNewDuration || (pbPos > 10_000L && pbAgeMs > 15_000L)

            if (isStale) {
                lastBasePositionMs = 0L
                lastUpdateRealtimeMs = now
                lastPlaybackSpeed = pbSpeed
                overridePositionMs = 0L
            } else {
                lastBasePositionMs = pbPos
                lastUpdateRealtimeMs = pbUpdate
                lastPlaybackSpeed = pbSpeed
                val computed = computeCurrentPositionMs(pbIsPlaying)
                overridePositionMs = if (duration > 0L) computed.coerceIn(0L, duration) else computed
            }
            shouldStartTicker = pbIsPlaying || _state.value.isPlaying
        }

        val supportsSeek = controllerState != null &&
            (controllerState.actions and PlaybackStateCompat.ACTION_SEEK_TO) != 0L

        if (title.isNotBlank()) {
            val currentSrcPkg = _state.value.sourcePackage
            val currentSrcApp = _state.value.sourceAppName
            trackHistoryList = appendTrackHistory(
                existing = trackHistoryList,
                title = title,
                artist = artist,
                sourcePackage = currentSrcPkg,
                sourceAppName = currentSrcApp,
                timestampMs = System.currentTimeMillis(),
            )
        }

        _state.update { current ->
            current.copy(
                hasActiveSession = activeCompatController != null,
                title = title,
                artist = artist,
                album = album,
                durationMs = duration,
                positionMs = overridePositionMs ?: if (duration > 0L) current.positionMs.coerceIn(0L, duration) else current.positionMs,
                albumArt = scaledArt?.asImageBitmap(),
                artAccentColorArgb = artAccent,
                canSeek = duration > 0L && (supportsSeek || current.canSeek),
                trackHistory = trackHistoryList,
            )
        }

        if (_state.value.queue.isEmpty()) {
            activeCompatController?.let { controller ->
                runCatching { applyQueue(controller.queue, controller.playbackState?.activeQueueItemId) }
            }
        }

        if (shouldStartTicker && activeCompatController != null) {
            startTicker()
        }
    }

    private fun applyPlaybackState(playbackState: PlaybackStateCompat?) {
        val stateCode = playbackState?.state ?: PlaybackStateCompat.STATE_NONE
        val isPlaying = stateCode == PlaybackStateCompat.STATE_PLAYING
        val isSkipping = stateCode == PlaybackStateCompat.STATE_SKIPPING_TO_NEXT ||
            stateCode == PlaybackStateCompat.STATE_SKIPPING_TO_PREVIOUS ||
            stateCode == PlaybackStateCompat.STATE_SKIPPING_TO_QUEUE_ITEM
        val isBuffering = stateCode == PlaybackStateCompat.STATE_BUFFERING ||
            stateCode == PlaybackStateCompat.STATE_CONNECTING ||
            isSkipping
        val now = SystemClock.elapsedRealtime()
        val reportedPos = playbackState?.position?.coerceAtLeast(0L) ?: 0L
        val basePos = if (isSkipping) 0L else reportedPos
        val updateTime = if (isSkipping) {
            now
        } else {
            playbackState?.lastPositionUpdateTime?.takeIf { it > 0L } ?: now
        }
        val speed = playbackState?.playbackSpeed?.takeIf { it > 0f } ?: 1f

        lastBasePositionMs = basePos
        lastUpdateRealtimeMs = updateTime
        lastPlaybackSpeed = speed

        val computedPos = computeCurrentPositionMs(isPlaying)
        val duration = _state.value.durationMs
        val clampedPos = if (duration > 0L) computedPos.coerceIn(0L, duration) else computedPos
        val supportsSeek = playbackState != null &&
            (playbackState.actions and PlaybackStateCompat.ACTION_SEEK_TO) != 0L
        val activeQueueId = playbackState?.activeQueueItemId?.takeIf { it != MediaSessionCompat.QueueItem.UNKNOWN_ID.toLong() }

        _state.update { current ->
            val updatedQueue = if (activeQueueId != current.activeQueueItemId) {
                current.queue.map { item -> item.copy(isActive = item.queueId == activeQueueId) }
            } else {
                current.queue
            }
            current.copy(
                hasActiveSession = activeCompatController != null,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                positionMs = clampedPos,
                canSeek = supportsSeek && current.durationMs > 0L,
                activeQueueItemId = activeQueueId,
                queue = updatedQueue,
            )
        }

        if (_state.value.queue.isEmpty()) {
            activeCompatController?.let { controller ->
                runCatching { applyQueue(controller.queue, controller.playbackState?.activeQueueItemId) }
            }
        }

        if (isPlaying) {
            startTicker()
        } else {
            stopTicker()
        }
    }

    private fun resolveSessionQueue(compat: MediaControllerCompat): List<MediaSessionCompat.QueueItem> {
        val compatQueue = runCatching { compat.queue }.getOrNull().orEmpty()
        if (compatQueue.isNotEmpty()) return compatQueue
        val platformQueue = runCatching { activePlatformController?.queue }.getOrNull().orEmpty()
        if (platformQueue.isEmpty()) return emptyList()
        return platformQueue.mapNotNull { item ->
            runCatching { MediaSessionCompat.QueueItem.fromQueueItem(item) }.getOrNull()
        }
    }

    private fun scheduleQueueRetryAndBrowserFallback(forceBrowser: Boolean) {
        val targetPackage = _state.value.sourcePackage
        if (targetPackage.isBlank()) return
        queueRetryJob?.cancel()
        queueRetryJob = scope.launch {
            for (waitMs in QUEUE_RETRY_DELAYS_MS) {
                delay(waitMs)
                val controller = activeCompatController ?: return@launch
                if (_state.value.sourcePackage != targetPackage) return@launch
                val liveQueue = resolveSessionQueue(controller)
                if (liveQueue.isNotEmpty()) {
                    applyQueue(liveQueue, controller.playbackState?.activeQueueItemId)
                    return@launch
                }
            }
            if (forceBrowser || _state.value.queue.isEmpty()) {
                attemptMediaBrowserFallback(targetPackage, force = forceBrowser)
            }
        }
    }

    private fun disconnectMediaBrowser() {
        browserGeneration++
        browserPendingSubscriptions = 0
        browserCollectedItems.clear()
        browserVisitedIds.clear()
        mediaBrowser?.let { browser ->
            runCatching {
                if (browser.isConnected) browser.disconnect()
            }
        }
        mediaBrowser = null
        connectedBrowserPackage = ""
    }

    private fun attemptMediaBrowserFallback(packageName: String, force: Boolean) {
        if (packageName.isBlank()) return
        if (!force && browserAttemptedPackage == packageName) return
        if (mediaBrowser != null && connectedBrowserPackage == packageName && !force) return
        browserAttemptedPackage = packageName

        val browserComponent = resolveMediaBrowserComponent(packageName) ?: return
        disconnectMediaBrowser()
        val generation = browserGeneration
        connectedBrowserPackage = packageName

        val connectionCallback = object : MediaBrowserCompat.ConnectionCallback() {
            override fun onConnected() {
                if (generation != browserGeneration) return
                val browser = mediaBrowser ?: return
                val rootId = runCatching { browser.root }.getOrNull()?.takeIf { it.isNotBlank() } ?: run {
                    disconnectMediaBrowser()
                    return
                }
                browserCollectedItems.clear()
                browserVisitedIds.clear()
                browserPendingSubscriptions = 0
                subscribeBrowserNode(browser, rootId, depth = 0, generation = generation)
            }

            override fun onConnectionSuspended() {
                if (generation == browserGeneration) disconnectMediaBrowser()
            }

            override fun onConnectionFailed() {
                if (generation == browserGeneration) disconnectMediaBrowser()
            }
        }

        runCatching {
            val browser = MediaBrowserCompat(
                appContext,
                browserComponent,
                connectionCallback,
                null,
            )
            mediaBrowser = browser
            browser.connect()
        }.onFailure {
            disconnectMediaBrowser()
        }
    }

    private fun resolveMediaBrowserComponent(packageName: String): ComponentName? {
        val intent = Intent(MediaBrowserServiceCompat.SERVICE_INTERFACE).setPackage(packageName)
        val services = runCatching {
            packageManager.queryIntentServices(intent, 0)
        }.getOrNull().orEmpty()
        val info = services.firstOrNull()?.serviceInfo ?: return null
        return ComponentName(info.packageName, info.name)
    }

    private fun subscribeBrowserNode(
        browser: MediaBrowserCompat,
        nodeId: String,
        depth: Int,
        generation: Int,
    ) {
        if (generation != browserGeneration) return
        if (!browserVisitedIds.add(nodeId)) return
        if (browserCollectedItems.size >= MAX_QUEUE_ITEMS) return
        browserPendingSubscriptions++
        browser.subscribe(
            nodeId,
            object : MediaBrowserCompat.SubscriptionCallback() {
                override fun onChildrenLoaded(
                    parentId: String,
                    children: MutableList<MediaBrowserCompat.MediaItem>,
                ) {
                    if (generation != browserGeneration) return
                    runCatching { browser.unsubscribe(parentId, this) }
                    browserPendingSubscriptions = (browserPendingSubscriptions - 1).coerceAtLeast(0)

                    val playable = ArrayList<MediaBrowserCompat.MediaItem>()
                    val browsable = ArrayList<Pair<String, String>>()
                    for (item in children) {
                        val desc = item.description
                        val id = item.mediaId ?: continue
                        val title = desc.title?.toString()?.trim().orEmpty()
                        if (item.isPlayable && title.isNotEmpty()) {
                            playable.add(item)
                        } else if (item.isBrowsable) {
                            browsable.add(id to title)
                        }
                    }

                    for (item in playable) {
                        if (browserCollectedItems.size >= MAX_QUEUE_ITEMS) break
                        val desc = item.description
                        val title = desc.title?.toString()?.trim().orEmpty()
                        val subtitle = desc.subtitle?.toString()?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?: desc.description?.toString()?.trim().orEmpty()
                        val syntheticId = -(browserCollectedItems.size + 1L)
                        browserCollectedItems.add(
                            MediaQueueItemState(
                                queueId = syntheticId,
                                title = title,
                                subtitle = subtitle,
                                isActive = title.equals(_state.value.title, ignoreCase = true) &&
                                    _state.value.title.isNotBlank(),
                                mediaId = item.mediaId,
                            ),
                        )
                    }

                    if (browserCollectedItems.size < MAX_QUEUE_ITEMS && depth < MAX_BROWSER_DEPTH) {
                        val preferred = selectPreferredBrowseNodeIds(browsable)
                        for (childId in preferred) {
                            subscribeBrowserNode(browser, childId, depth + 1, generation)
                        }
                    }

                    if (browserCollectedItems.isNotEmpty() && (_state.value.queue.isEmpty() || isBrowserFallbackQueue)) {
                        isBrowserFallbackQueue = true
                        val snapshot = browserCollectedItems.toList()
                        _state.update { current ->
                            if (current.sourcePackage == connectedBrowserPackage &&
                                (current.queue.isEmpty() || isBrowserFallbackQueue)
                            ) {
                                current.copy(queue = snapshot)
                            } else {
                                current
                            }
                        }
                    }

                    if (browserPendingSubscriptions == 0 || browserCollectedItems.size >= MAX_QUEUE_ITEMS) {
                        disconnectMediaBrowser()
                    }
                }

                override fun onError(parentId: String) {
                    if (generation != browserGeneration) return
                    runCatching { browser.unsubscribe(parentId, this) }
                    browserPendingSubscriptions = (browserPendingSubscriptions - 1).coerceAtLeast(0)
                    if (browserPendingSubscriptions == 0) {
                        disconnectMediaBrowser()
                    }
                }
            },
        )
    }

    private fun applyQueue(
        rawQueue: List<MediaSessionCompat.QueueItem>?,
        activeQueueItemId: Long?,
    ) {
        val normalizedActiveId = activeQueueItemId?.takeIf {
            it != MediaSessionCompat.QueueItem.UNKNOWN_ID.toLong()
        }
        val items = rawQueue.orEmpty()
            .asSequence()
            .mapNotNull { item ->
                val desc = item.description
                val title = desc.title?.toString()?.trim().orEmpty()
                if (title.isEmpty()) return@mapNotNull null
                val subtitle = desc.subtitle?.toString()?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: desc.description?.toString()?.trim().orEmpty()
                MediaQueueItemState(
                    queueId = item.queueId,
                    title = title,
                    subtitle = subtitle,
                    isActive = normalizedActiveId != null && item.queueId == normalizedActiveId,
                    mediaId = desc.mediaId?.takeIf { it.isNotBlank() },
                )
            }
            .take(MAX_QUEUE_ITEMS)
            .toList()

        if (items.isNotEmpty()) {
            isBrowserFallbackQueue = false
            disconnectMediaBrowser()
            _state.update {
                it.copy(
                    queue = items,
                    activeQueueItemId = normalizedActiveId,
                )
            }
        } else if (!isBrowserFallbackQueue) {
            _state.update {
                it.copy(
                    queue = emptyList(),
                    activeQueueItemId = normalizedActiveId,
                )
            }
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
            var lastPollRealtimeMs = 0L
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

                // Some Bluetooth/AVRCP head units finish a track without firing a timely callback.
                // Poll controller metadata and playback state once we hit the track end.
                val now = SystemClock.elapsedRealtime()
                if (current.durationMs > 0L && nextPos >= current.durationMs && (now - lastPollRealtimeMs) >= 2_000L) {
                    lastPollRealtimeMs = now
                    activeCompatController?.let { controller ->
                        applyMetadata(controller.metadata)
                        applyPlaybackState(controller.playbackState)
                    }
                }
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
        private const val MAX_ARTWORK_PX = 512
        private const val SOURCE_ICON_PX = 72
        const val MAX_QUEUE_ITEMS = 500
        private const val MAX_BROWSER_DEPTH = 2
        private const val MAX_PREFERRED_BRANCHES = 3
        private val QUEUE_RETRY_DELAYS_MS = longArrayOf(350L, 750L)
        private val PREFERRED_BROWSE_KEYWORDS = listOf(
            "queue",
            "now playing",
            "playlist",
            "all songs",
            "songs",
            "tracks",
            "music",
            "library",
            "folder",
        )
        const val MAX_HISTORY_ITEMS = 30
        const val SKIP_INTERVAL_MS = 10_000L

        internal fun selectPreferredBrowseNodeIds(
            folders: List<Pair<String, String>>,
            maxBranches: Int = MAX_PREFERRED_BRANCHES,
        ): List<String> {
            if (folders.isEmpty()) return emptyList()
            val prioritized = folders.sortedBy { (_, title) ->
                val lower = title.lowercase()
                val matchIdx = PREFERRED_BROWSE_KEYWORDS.indexOfFirst { lower.contains(it) }
                if (matchIdx >= 0) matchIdx else PREFERRED_BROWSE_KEYWORDS.size
            }
            return prioritized.take(maxBranches).map { it.first }
        }

        internal fun appendTrackHistory(
            existing: List<MediaTrackHistoryItem>,
            title: String,
            artist: String,
            sourcePackage: String,
            sourceAppName: String,
            timestampMs: Long,
            maxItems: Int = MAX_HISTORY_ITEMS,
        ): List<MediaTrackHistoryItem> {
            val cleanTitle = title.trim()
            if (cleanTitle.isEmpty()) return existing
            val cleanArtist = artist.trim()
            val key = "${cleanTitle.lowercase()}|${cleanArtist.lowercase()}|${sourcePackage.lowercase()}"
            val existingTop = existing.firstOrNull()
            if (existingTop != null && existingTop.key == key) {
                return existing
            }
            val newItem = MediaTrackHistoryItem(
                key = key,
                title = cleanTitle,
                artist = cleanArtist,
                sourcePackage = sourcePackage,
                sourceAppName = sourceAppName,
                timestampMs = timestampMs,
            )
            return (listOf(newItem) + existing.filterNot { it.key == key }).take(maxItems)
        }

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

        fun formatRemaining(positionMs: Long, durationMs: Long): String {
            if (durationMs <= 0L) return "0:00"
            val remaining = (durationMs - positionMs).coerceAtLeast(0L)
            return "-${formatDuration(remaining)}"
        }

        /**
         * Samples a tiny 16x16 grid of pixels from real album artwork and picks the most
         * vivid mid-tone color for subtle ambient background tinting.
         */
        fun extractAccentColorArgb(bitmap: Bitmap): Int? = runCatching {
            val sample = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
            val pixels = IntArray(256)
            sample.getPixels(pixels, 0, 16, 0, 0, 16, 16)
            var bestColor: Int? = null
            var bestScore = -1f
            var sumR = 0L
            var sumG = 0L
            var sumB = 0L
            var count = 0

            for (pixel in pixels) {
                val alpha = (pixel ushr 24) and 0xFF
                if (alpha < 180) continue
                val r = (pixel ushr 16) and 0xFF
                val g = (pixel ushr 8) and 0xFF
                val b = pixel and 0xFF
                sumR += r
                sumG += g
                sumB += b
                count++

                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                val chroma = (maxC - minC) / 255f
                val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                val midWeight = 1f - abs(luma - 0.5f) * 1.4f
                val score = chroma * midWeight.coerceAtLeast(0.15f)
                if (score > bestScore) {
                    bestScore = score
                    bestColor = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
            if (sample !== bitmap) sample.recycle()
            if (bestScore >= 0.18f && bestColor != null) {
                bestColor
            } else if (count > 0) {
                val avgR = (sumR / count).toInt().coerceIn(0, 255)
                val avgG = (sumG / count).toInt().coerceIn(0, 255)
                val avgB = (sumB / count).toInt().coerceIn(0, 255)
                (0xFF shl 24) or (avgR shl 16) or (avgG shl 8) or avgB
            } else {
                null
            }
        }.getOrNull()
    }
}
