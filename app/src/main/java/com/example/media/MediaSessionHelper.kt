package com.example.media

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Bundle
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
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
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
import kotlinx.coroutines.withContext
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
    val powerampUri: String? = null,
    val albumArtUriString: String? = null,
    val trackUriString: String? = null,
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
    val queueSource: MediaQueueSource = MediaQueueSource.NONE,
    val browseStack: List<MediaBrowsePage> = emptyList(),
    val powerampNeedsPermission: Boolean = false,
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

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _diagnostics = MutableStateFlow(
        MediaDiagnosticsState(
            hasNotificationAccess = hasNotificationListenerAccess(appContext),
            powerampInstalled = PowerampApiHelper.isInstalled(appContext),
        )
    )
    val diagnostics: StateFlow<MediaDiagnosticsState> = _diagnostics.asStateFlow()

    private val maxArtworkPx = if (com.example.system.DevicePerformance.isLowRamDevice(appContext)) {
        LOW_RAM_ARTWORK_PX
    } else {
        MAX_ARTWORK_PX
    }

    private var isStarted = false
    private var latestControllers: List<MediaController> = emptyList()
    private var preferredPackageName: String? = null
    private var defaultMusicAppPackage: String = ""
    private var autoWakePlayerEnabled: Boolean = true
    var lastKnownPackage: String = ""
        private set

    fun getLegacyBroadcastSnapshot(): LegacyMediaBroadcastState? = legacyBroadcastState
    private var activeCompatController: MediaControllerCompat? = null
    private var activePlatformController: MediaController? = null
    private var activeSessionToken: MediaSessionCompat.Token? = null
    private var lastBasePositionMs: Long = 0L
    private var lastUpdateRealtimeMs: Long = 0L
    private var lastPlaybackSpeed: Float = 1f
    private var currentTrackKey: String = ""
    private var tickerJob: Job? = null
    private var queueRetryJob: Job? = null
    private var powerampJob: Job? = null
    private var diagnosticsJob: Job? = null
    private var wakePlayerJob: Job? = null
    private var resumeVerifyJob: Job? = null
    private var artworkLoadJob: Job? = null
    private var currentArtMaxDim: Int = 0
    private var lastAppliedArtGenId: Int = -1
    private var currentArtUriAttempted: String = ""
    private var legacyNotifJob: Job? = null
    private var legacyReceiverRegistered: Boolean = false
    private var legacyBroadcastState: LegacyMediaBroadcastState? = null
    private var mediaBrowser: MediaBrowserCompat? = null
    private var connectedBrowserPackage: String = ""
    private var browserAttemptedPackage: String = ""
    private var browserRootId: String = ""
    private var isPowerampQueueActive: Boolean = false
    private var isBrowserFallbackQueue: Boolean = false
    private val browserCollectedItems = ArrayList<MediaQueueItemState>()
    private val browserVisitedIds = HashSet<String>()
    private var browserPendingSubscriptions: Int = 0
    private var browserGeneration: Int = 0
    private var trackHistoryList: List<MediaTrackHistoryItem> = emptyList()

    var onSessionChanged: (() -> Unit)? = null

    private val appLabelCache = HashMap<String, String>()
    private val appIconCache = HashMap<String, ImageBitmap?>()

    private val legacyMediaReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val parsed = LegacyMediaFallback.parseLegacyMediaIntent(intent, legacyBroadcastState) ?: return
            legacyBroadcastState = parsed
            if (parsed.sourcePackage.isNotBlank()) {
                lastKnownPackage = parsed.sourcePackage
            }
            if (activeCompatController == null && !LegacyMediaNotificationRepository.state.value.isActive) {
                applyLegacyBroadcastFallback(parsed)
            }
        }
    }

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

    fun setDefaultMusicAppPackage(packageName: String) {
        val cleaned = packageName.trim()
            .takeUnless { it == LocalMusicConstants.LOCAL_SOURCE_PACKAGE }
            .orEmpty()
        defaultMusicAppPackage = cleaned
        LegacyMediaNotificationRepository.setPreferredPackage(cleaned)
        if (cleaned.isNotBlank() && lastKnownPackage.isBlank()) {
            lastKnownPackage = cleaned
        }
        if (isStarted && activeCompatController == null) {
            applyFallbackMediaOrPreserve()
        }
    }

    fun setAutoWakePlayer(enabled: Boolean) {
        autoWakePlayerEnabled = enabled
    }

    fun start() {
        val hasAccess = hasNotificationListenerAccess(appContext)
        _state.update { it.copy(hasNotificationAccess = hasAccess) }
        registerLegacyMediaReceiver()
        if (!hasAccess) {
            if (isStarted) {
                runCatching {
                    mediaSessionManager.removeOnActiveSessionsChangedListener(activeSessionsListener)
                }
                isStarted = false
            }
            latestControllers = emptyList()
            detachController()
            return
        }
        startLegacyNotificationObserver()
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
            _state.update { it.copy(hasNotificationAccess = false) }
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

    /**
     * Releases cached app icons and labels when low-RAM head units report memory pressure.
     */
    fun trimMemory(isCritical: Boolean) {
        appIconCache.clear()
        if (isCritical) {
            appLabelCache.clear()
            _state.update { current ->
                if (current.isPlaying) {
                    current
                } else {
                    lastAppliedArtGenId = -1
                    current.copy(albumArt = null)
                }
            }
        }
    }

    private fun stopInternal(clearAccessFlag: Boolean) {
        if (isStarted) {
            runCatching {
                mediaSessionManager.removeOnActiveSessionsChangedListener(activeSessionsListener)
            }
            isStarted = false
        }
        wakePlayerJob?.cancel()
        wakePlayerJob = null
        resumeVerifyJob?.cancel()
        resumeVerifyJob = null
        artworkLoadJob?.cancel()
        artworkLoadJob = null
        legacyNotifJob?.cancel()
        legacyNotifJob = null
        unregisterLegacyMediaReceiver()
        latestControllers = emptyList()
        detachController()
        if (clearAccessFlag) {
            _state.value = MediaPlaybackState(
                hasNotificationAccess = false,
                trackHistory = trackHistoryList,
            )
        }
    }

    private fun registerLegacyMediaReceiver() {
        if (legacyReceiverRegistered) return
        val filter = IntentFilter().apply {
            LegacyMediaFallback.LEGACY_MEDIA_BROADCAST_ACTIONS.forEach { addAction(it) }
        }
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                legacyMediaReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
            legacyReceiverRegistered = true
        }
    }

    private fun unregisterLegacyMediaReceiver() {
        if (!legacyReceiverRegistered) return
        runCatching { appContext.unregisterReceiver(legacyMediaReceiver) }
        legacyReceiverRegistered = false
    }

    private fun startLegacyNotificationObserver() {
        if (legacyNotifJob?.isActive == true) return
        legacyNotifJob = scope.launch {
            LegacyMediaNotificationRepository.state.collect { notifState ->
                if (!isStarted) return@collect
                if (activeCompatController != null) return@collect
                if (notifState.isActive) {
                    applyLegacyNotificationFallback(notifState)
                } else {
                    applyFallbackMediaOrPreserve()
                }
            }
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
        val wantsPlay = !_state.value.isPlaying
        if (controller != null) {
            if (wantsPlay) {
                runCatching { controller.transportControls.play() }
                scheduleResumeVerify()
            } else {
                resumeVerifyJob?.cancel()
                wakePlayerJob?.cancel()
                runCatching { controller.transportControls.pause() }
            }
            return
        }
        val targetPkg = resolveTargetPlayerPackage()
        if (wantsPlay && PowerampApiHelper.isPowerampPackage(targetPkg)) {
            PowerampApiHelper.sendTransportCommand(
                context = appContext,
                keyCode = KeyEvent.KEYCODE_MEDIA_PLAY,
                wakeServiceIfStopped = true,
            )
            schedulePlayerWakeIfNeeded()
            return
        }
        val notif = LegacyMediaNotificationRepository.state.value
        val intentToSend = if (notif.isActive) {
            if (wantsPlay) {
                notif.playIntent ?: notif.playPauseIntent
            } else {
                notif.pauseIntent ?: notif.playPauseIntent
            }
        } else {
            null
        }
        if (intentToSend != null && sendPendingIntentSafely(intentToSend)) {
            if (wantsPlay) schedulePlayerWakeIfNeeded()
            return
        }
        val keyCode = if (wantsPlay) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        } else {
            KeyEvent.KEYCODE_MEDIA_PAUSE
        }
        dispatchSmartFallbackCommand(keyCode = keyCode, allowWakeLaunch = wantsPlay)
    }

    fun play(allowActivityWake: Boolean = true) {
        if (_state.value.isPlaying) return
        val controller = activeCompatController
        if (controller != null) {
            runCatching { controller.transportControls.play() }
            scheduleResumeVerify(allowActivityWake = allowActivityWake)
            return
        }
        val targetPkg = resolveTargetPlayerPackage()
        if (PowerampApiHelper.isPowerampPackage(targetPkg)) {
            PowerampApiHelper.sendTransportCommand(
                context = appContext,
                keyCode = KeyEvent.KEYCODE_MEDIA_PLAY,
                wakeServiceIfStopped = true,
            )
            if (allowActivityWake) schedulePlayerWakeIfNeeded()
            return
        }
        val notif = LegacyMediaNotificationRepository.state.value
        val playPending = if (notif.isActive) notif.playIntent ?: notif.playPauseIntent else null
        if (playPending != null && sendPendingIntentSafely(playPending)) {
            if (allowActivityWake) schedulePlayerWakeIfNeeded()
            return
        }
        dispatchSmartFallbackCommand(keyCode = KeyEvent.KEYCODE_MEDIA_PLAY, allowWakeLaunch = allowActivityWake)
    }

    fun skipToNext() {
        val controller = activeCompatController
        if (controller != null) {
            controller.transportControls.skipToNext()
            return
        }
        val notif = LegacyMediaNotificationRepository.state.value
        if (notif.isActive && notif.nextIntent != null && sendPendingIntentSafely(notif.nextIntent)) {
            return
        }
        dispatchSmartFallbackCommand(keyCode = KeyEvent.KEYCODE_MEDIA_NEXT, allowWakeLaunch = false)
    }

    fun skipToPrevious() {
        val controller = activeCompatController
        if (controller != null) {
            controller.transportControls.skipToPrevious()
            return
        }
        val notif = LegacyMediaNotificationRepository.state.value
        if (notif.isActive && notif.previousIntent != null && sendPendingIntentSafely(notif.previousIntent)) {
            return
        }
        dispatchSmartFallbackCommand(keyCode = KeyEvent.KEYCODE_MEDIA_PREVIOUS, allowWakeLaunch = false)
    }

    private fun resolveTargetPlayerPackage(): String =
        lastKnownPackage.ifBlank { _state.value.sourcePackage }
            .ifBlank { defaultMusicAppPackage }
            .trim()

    private fun sendPendingIntentSafely(pendingIntent: android.app.PendingIntent): Boolean =
        runCatching {
            pendingIntent.send()
            true
        }.getOrDefault(false)

    private fun dispatchSmartFallbackCommand(keyCode: Int, allowWakeLaunch: Boolean) {
        val targetPkg = resolveTargetPlayerPackage()
        if (PowerampApiHelper.isPowerampPackage(targetPkg)) {
            PowerampApiHelper.sendTransportCommand(
                context = appContext,
                keyCode = keyCode,
                wakeServiceIfStopped = allowWakeLaunch,
            )
        }
        if (targetPkg.isNotBlank()) {
            LegacyMediaFallback.sendTargetedMediaButton(appContext, targetPkg, keyCode)
        }
        val legacyCmd = LegacyMediaFallback.mapKeyCodeToLegacyCommand(keyCode)
        if (legacyCmd != null) {
            LegacyMediaFallback.sendLegacyMusicServiceCommand(appContext, targetPkg, legacyCmd)
        }
        dispatchMediaKey(keyCode)
        if (allowWakeLaunch) {
            schedulePlayerWakeIfNeeded()
        }
    }

    /**
     * Handles players (notably Poweramp) that keep a stopped/stale MediaSession alive briefly
     * after pause or tear it down right after receiving play(): verifies playback actually started
     * and escalates to Poweramp's API receiver/service + optional wake launch if still paused.
     */
    private fun scheduleResumeVerify(allowActivityWake: Boolean = true) {
        val targetPkg = resolveTargetPlayerPackage()
        if (targetPkg.isBlank()) return
        resumeVerifyJob?.cancel()
        resumeVerifyJob = scope.launch {
            delay(RESUME_VERIFY_DELAY_MS)
            if (_state.value.isPlaying || _state.value.isBuffering) return@launch
            if (PowerampApiHelper.isPowerampPackage(targetPkg)) {
                PowerampApiHelper.sendTransportCommand(
                    context = appContext,
                    keyCode = KeyEvent.KEYCODE_MEDIA_PLAY,
                    wakeServiceIfStopped = true,
                )
            } else {
                LegacyMediaFallback.sendTargetedMediaButton(appContext, targetPkg, KeyEvent.KEYCODE_MEDIA_PLAY)
            }
            if (allowActivityWake) schedulePlayerWakeIfNeeded()
        }
    }

    private fun schedulePlayerWakeIfNeeded() {
        if (!autoWakePlayerEnabled) return
        val targetPkg = resolveTargetPlayerPackage()
        if (targetPkg.isBlank()) return
        wakePlayerJob?.cancel()
        wakePlayerJob = scope.launch {
            delay(AUTO_WAKE_DELAY_MS)
            if (_state.value.isPlaying || _state.value.isBuffering) return@launch
            val launchIntent = runCatching {
                packageManager.getLaunchIntentForPackage(targetPkg)
            }.getOrNull() ?: return@launch
            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            runCatching { appContext.startActivity(launchIntent) }
            delay(AUTO_WAKE_POST_LAUNCH_DELAY_MS)
            if (_state.value.isPlaying || _state.value.isBuffering) return@launch
            val controller = activeCompatController
            if (controller != null) {
                runCatching { controller.transportControls.play() }
            }
            if (PowerampApiHelper.isPowerampPackage(targetPkg)) {
                PowerampApiHelper.sendTransportCommand(
                    context = appContext,
                    keyCode = KeyEvent.KEYCODE_MEDIA_PLAY,
                    wakeServiceIfStopped = true,
                )
            }
            LegacyMediaFallback.sendTargetedMediaButton(appContext, targetPkg, KeyEvent.KEYCODE_MEDIA_PLAY)
            LegacyMediaFallback.sendLegacyMusicServiceCommand(appContext, targetPkg, LegacyMediaFallback.CMD_PLAY)
        }
    }

    fun rewindBy(deltaMs: Long = SKIP_INTERVAL_MS) {
        val target = (_positionMs.value - deltaMs).coerceAtLeast(0L)
        seekTo(target)
    }

    fun fastForwardBy(deltaMs: Long = SKIP_INTERVAL_MS) {
        val current = _state.value
        val curPos = _positionMs.value
        val target = if (current.durationMs > 0L) {
            (curPos + deltaMs).coerceAtMost(current.durationMs)
        } else {
            curPos + deltaMs
        }
        seekTo(target)
    }

    fun seekTo(positionMs: Long) {
        val duration = _state.value.durationMs
        val clamped = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        activeCompatController?.transportControls?.seekTo(clamped)
        lastBasePositionMs = clamped
        lastUpdateRealtimeMs = SystemClock.elapsedRealtime()
        _positionMs.value = clamped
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
        val paUri = item.powerampUri
        if (!paUri.isNullOrBlank()) {
            PowerampApiHelper.playUri(appContext, paUri, shuffle = false)
            markQueueItemActive(item.queueId)
            return
        }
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
        val firstItem = _state.value.queue.firstOrNull()
        val paUri = firstItem?.powerampUri
        if (!paUri.isNullOrBlank()) {
            PowerampApiHelper.playUri(appContext, paUri, shuffle = false)
            markQueueItemActive(firstItem.queueId)
            return
        }
        val controller = activeCompatController ?: return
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
        val queue = _state.value.queue
        val chosenItem = if (queue.isNotEmpty()) queue.random() else null
        val paUri = chosenItem?.powerampUri
        if (!paUri.isNullOrBlank()) {
            PowerampApiHelper.playUri(appContext, paUri, shuffle = true)
            markQueueItemActive(chosenItem.queueId)
            return
        }
        val controller = activeCompatController ?: return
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
        val pkg = _state.value.sourcePackage
        if (PowerampApiHelper.isPowerampPackage(pkg)) {
            loadPowerampData(pkg, forceBrowseRoot = true)
        }
        if (_state.value.queue.isEmpty() || isBrowserFallbackQueue || _state.value.browseStack.isEmpty()) {
            scheduleQueueRetryAndBrowserFallback(forceBrowser = true)
        }
    }

    fun ensureBrowseLoaded() {
        val pkg = _state.value.sourcePackage
        if (pkg.isBlank()) return
        if (PowerampApiHelper.isPowerampPackage(pkg)) {
            loadPowerampData(pkg, forceBrowseRoot = _state.value.browseStack.isEmpty())
            if (_state.value.powerampNeedsPermission) {
                attemptMediaBrowserFallback(pkg, force = false)
            }
            return
        }
        val browser = mediaBrowser
        if (browser == null || !browser.isConnected || connectedBrowserPackage != pkg) {
            attemptMediaBrowserFallback(pkg, force = true)
        } else if (_state.value.browseStack.isEmpty() && browserRootId.isNotBlank()) {
            loadBrowserChildren(browser, browserRootId, title = _state.value.sourceAppName.ifBlank { "Library" }, pushRoot = true, generation = browserGeneration)
        }
    }

    fun openBrowseItem(item: MediaBrowserItemState) {
        if (item.isPlayable && !item.isBrowsable) {
            val paUri = item.powerampUri
            if (!paUri.isNullOrBlank()) {
                PowerampApiHelper.playUri(appContext, paUri, shuffle = false)
                updateBrowseActiveItem(item.id)
                return
            }
            val controller = activeCompatController ?: return
            runCatching {
                controller.transportControls.playFromMediaId(item.id, null)
                if (!_state.value.isPlaying) controller.transportControls.play()
            }
            updateBrowseActiveItem(item.id)
            return
        }
        if (!item.isBrowsable) return

        // Virtual Poweramp nodes
        if (item.id == PowerampApiHelper.NODE_QUEUE ||
            item.id == PowerampApiHelper.NODE_PLAYLISTS ||
            item.id == PowerampApiHelper.NODE_ALL_FILES ||
            item.id.startsWith(PowerampApiHelper.NODE_PLAYLIST_PREFIX)
        ) {
            openPowerampNode(item.id, item.title)
            return
        }

        val browser = mediaBrowser
        if (browser != null && browser.isConnected) {
            loadBrowserChildren(browser, item.id, title = item.title, pushRoot = false, generation = browserGeneration)
        } else {
            val pkg = _state.value.sourcePackage
            if (pkg.isNotBlank()) {
                attemptMediaBrowserFallback(pkg, force = true)
            }
        }
    }

    fun browseBack(): Boolean {
        val current = _state.value.browseStack
        if (current.size <= 1) return false
        _state.update { it.copy(browseStack = current.dropLast(1)) }
        return true
    }

    fun playAllFromBrowsePage(page: MediaBrowsePage, shuffle: Boolean = false) {
        val playable = page.items.filter { it.isPlayable }
        if (playable.isEmpty()) {
            // Poweramp playlist node can play its URI directly
            if (page.nodeId.startsWith(PowerampApiHelper.NODE_PLAYLIST_PREFIX)) {
                val id = page.nodeId.removePrefix(PowerampApiHelper.NODE_PLAYLIST_PREFIX).toLongOrNull()
                if (id != null) {
                    PowerampApiHelper.playUri(
                        appContext,
                        "content://com.maxmpz.audioplayer.data/playlists/$id/files",
                        shuffle = shuffle,
                    )
                }
            }
            return
        }
        val chosen = if (shuffle) playable.random() else playable.first()
        val paUri = chosen.powerampUri
        if (!paUri.isNullOrBlank()) {
            if (page.nodeId.startsWith(PowerampApiHelper.NODE_PLAYLIST_PREFIX)) {
                val id = page.nodeId.removePrefix(PowerampApiHelper.NODE_PLAYLIST_PREFIX).toLongOrNull()
                if (id != null) {
                    PowerampApiHelper.playUri(
                        appContext,
                        "content://com.maxmpz.audioplayer.data/playlists/$id/files",
                        shuffle = shuffle,
                    )
                    updateBrowseActiveItem(chosen.id)
                    return
                }
            }
            PowerampApiHelper.playUri(appContext, paUri, shuffle = shuffle)
            updateBrowseActiveItem(chosen.id)
            return
        }
        val controller = activeCompatController ?: return
        runCatching {
            controller.transportControls.setShuffleMode(
                if (shuffle) PlaybackStateCompat.SHUFFLE_MODE_ALL else PlaybackStateCompat.SHUFFLE_MODE_NONE,
            )
            controller.transportControls.playFromMediaId(chosen.id, null)
            controller.transportControls.play()
        }
        updateBrowseActiveItem(chosen.id)
    }

    fun requestPowerampAccess() {
        PowerampApiHelper.requestDataPermission(appContext)
        scope.launch {
            delay(700L)
            val pkg = _state.value.sourcePackage
            if (PowerampApiHelper.isPowerampPackage(pkg)) {
                loadPowerampData(pkg, forceBrowseRoot = true)
            }
            runMediaDiagnostics()
        }
    }

    fun runMediaDiagnostics() {
        diagnosticsJob?.cancel()
        diagnosticsJob = scope.launch {
            val hasAccess = hasNotificationListenerAccess(appContext)
            val activePkg = _state.value.sourcePackage
            val activeName = _state.value.sourceAppName
            val compatCount = activeCompatController?.let { runCatching { it.queue?.size ?: 0 }.getOrDefault(0) } ?: 0
            val platformCount = activePlatformController?.let { runCatching { it.queue?.size ?: 0 }.getOrDefault(0) } ?: 0
            val services = if (activePkg.isNotBlank()) {
                resolveMediaBrowserComponents(activePkg).map { it.shortClassName.ifBlank { it.className } }
            } else {
                emptyList()
            }
            val probe = withContext(Dispatchers.IO) {
                PowerampApiHelper.probe(appContext)
            }
            _state.update {
                it.copy(
                    powerampNeedsPermission = probe.accessStatus == PowerampAccessStatus.PERMISSION_DENIED,
                )
            }
            _diagnostics.update { current ->
                current.copy(
                    activePackage = activePkg,
                    activeAppName = activeName,
                    hasNotificationAccess = hasAccess,
                    sessionQueueCount = compatCount,
                    platformQueueCount = platformCount,
                    browserServicesFound = services,
                    browserConnectionStatus = when {
                        activePkg.isBlank() -> "No active player"
                        services.isEmpty() -> "No MediaBrowserService"
                        mediaBrowser?.isConnected == true && connectedBrowserPackage == activePkg -> "Connected"
                        else -> current.browserConnectionStatus
                    },
                    powerampInstalled = probe.installed,
                    powerampStatus = probe.statusLabel,
                    powerampQueueCount = probe.queueCount,
                    powerampPlaylistCount = probe.playlistCount,
                    activeQueueSource = computePreferredQueueSource(
                        sessionQueueCount = compatCount.coerceAtLeast(platformCount),
                        powerampQueueCount = if (isPowerampQueueActive) _state.value.queue.size else probe.queueCount,
                        browserTrackCount = if (isBrowserFallbackQueue) _state.value.queue.size else 0,
                        historyCount = trackHistoryList.size,
                    ),
                    lastError = probe.detail.ifBlank { current.lastError },
                    lastCheckedTimeMs = System.currentTimeMillis(),
                )
            }
            if (activePkg.isNotBlank() && services.isNotEmpty() &&
                (mediaBrowser?.isConnected != true || connectedBrowserPackage != activePkg)
            ) {
                attemptMediaBrowserFallback(activePkg, force = true)
            }
        }
    }

    private fun updateBrowseActiveItem(activeId: String) {
        _state.update { current ->
            val updatedStack = current.browseStack.map { page ->
                page.copy(items = page.items.map { item -> item.copy(isActive = item.id == activeId) })
            }
            current.copy(browseStack = updatedStack)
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
                .filterNot { it.packageName == appContext.packageName }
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
            applyFallbackMediaOrPreserve()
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
        if (selectedPackage.isNotBlank()) {
            lastKnownPackage = selectedPackage
        }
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
            _state.update { it.copy(browseStack = emptyList(), powerampNeedsPermission = false) }
            if (PowerampApiHelper.isPowerampPackage(selectedPackage)) {
                loadPowerampData(selectedPackage, forceBrowseRoot = true)
            }
            if (_state.value.queue.isEmpty()) {
                scheduleQueueRetryAndBrowserFallback(forceBrowser = false)
            }
            onSessionChanged?.invoke()
        }.onFailure {
            detachController()
        }
    }

    private fun applyFallbackMediaOrPreserve() {
        val notif = LegacyMediaNotificationRepository.state.value
        if (notif.isActive) {
            applyLegacyNotificationFallback(notif)
            return
        }
        val broadcast = legacyBroadcastState
        if (broadcast != null && broadcast.isActive) {
            applyLegacyBroadcastFallback(broadcast)
            return
        }
        val current = _state.value
        if (LegacyMediaFallback.shouldPreserveSnapshot(current)) {
            if (current.sourcePackage.isNotBlank()) {
                lastKnownPackage = current.sourcePackage
            }
            _state.value = LegacyMediaFallback.buildPreservedIdleState(current, trackHistoryList)
        } else {
            _state.value = MediaPlaybackState(
                hasNotificationAccess = hasNotificationListenerAccess(appContext),
                trackHistory = trackHistoryList,
            )
        }
    }

    private fun applyLegacyNotificationFallback(notif: LegacyMediaNotificationState) {
        if (notif.packageName.isNotBlank()) {
            lastKnownPackage = notif.packageName
        }
        if (notif.title.isNotBlank()) {
            trackHistoryList = appendTrackHistory(
                existing = trackHistoryList,
                title = notif.title,
                artist = notif.artist,
                sourcePackage = notif.packageName,
                sourceAppName = notif.appName,
                timestampMs = notif.postedTimeMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
            )
        }
        val isPlaying = notif.isLikelyPlaying ?: false
        _state.update { current ->
            val preserveArt = notif.albumArt ?: if (current.sourcePackage == notif.packageName && current.title == notif.title) current.albumArt else null
            val preserveAccent = notif.artAccentColorArgb ?: if (preserveArt != null) current.artAccentColorArgb else null
            MediaPlaybackState(
                hasNotificationAccess = hasNotificationListenerAccess(appContext),
                hasActiveSession = true,
                title = notif.title,
                artist = notif.artist,
                album = notif.album,
                sourcePackage = notif.packageName,
                sourceAppName = notif.appName.ifBlank { resolveAppLabel(notif.packageName) },
                sourceAppIcon = resolveAppIcon(notif.packageName),
                albumArt = preserveArt,
                artAccentColorArgb = preserveAccent,
                isPlaying = isPlaying,
                isBuffering = false,
                positionMs = if (current.title == notif.title) current.positionMs else 0L,
                durationMs = if (current.title == notif.title) current.durationMs else 0L,
                canSeek = false,
                activeSessions = emptyList(),
                trackHistory = trackHistoryList,
            )
        }
        onSessionChanged?.invoke()
    }

    private fun applyLegacyBroadcastFallback(broadcast: LegacyMediaBroadcastState) {
        val pkg = broadcast.sourcePackage.ifBlank { defaultMusicAppPackage }
        if (pkg.isNotBlank()) {
            lastKnownPackage = pkg
        }
        val appName = resolveAppLabel(pkg)
        if (broadcast.title.isNotBlank()) {
            trackHistoryList = appendTrackHistory(
                existing = trackHistoryList,
                title = broadcast.title,
                artist = broadcast.artist,
                sourcePackage = pkg,
                sourceAppName = appName,
                timestampMs = broadcast.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
            )
        }
        lastBasePositionMs = broadcast.positionMs
        lastUpdateRealtimeMs = SystemClock.elapsedRealtime()
        lastPlaybackSpeed = 1f
        _positionMs.value = broadcast.positionMs
        _state.update { current ->
            val sameTrack = current.title == broadcast.title && current.artist == broadcast.artist
            MediaPlaybackState(
                hasNotificationAccess = hasNotificationListenerAccess(appContext),
                hasActiveSession = true,
                title = broadcast.title,
                artist = broadcast.artist,
                album = broadcast.album,
                sourcePackage = pkg,
                sourceAppName = appName,
                sourceAppIcon = resolveAppIcon(pkg),
                albumArt = if (sameTrack) current.albumArt else null,
                artAccentColorArgb = if (sameTrack) current.artAccentColorArgb else null,
                isPlaying = broadcast.isPlaying,
                isBuffering = false,
                positionMs = broadcast.positionMs,
                durationMs = broadcast.durationMs,
                canSeek = false,
                activeSessions = emptyList(),
                trackHistory = trackHistoryList,
            )
        }
        if (broadcast.isPlaying) {
            startTicker()
        } else {
            stopTicker()
        }
        onSessionChanged?.invoke()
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
        .filterNot { it.packageName == appContext.packageName }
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
        powerampJob?.cancel()
        powerampJob = null
        resumeVerifyJob?.cancel()
        resumeVerifyJob = null
        artworkLoadJob?.cancel()
        artworkLoadJob = null
        currentArtMaxDim = 0
        lastAppliedArtGenId = -1
        currentArtUriAttempted = ""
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
        isPowerampQueueActive = false
        isBrowserFallbackQueue = false
        browserAttemptedPackage = ""
        browserRootId = ""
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

        val newTrackKey = "$title|$artist|$album|$duration"
        val previousDuration = _state.value.durationMs
        val hadTrackBefore = currentTrackKey.isNotEmpty()
        val hasTrackInfo = title.isNotBlank() || duration > 0L
        val trackChanged = hadTrackBefore && hasTrackInfo && newTrackKey != currentTrackKey
        if (trackChanged) {
            currentArtMaxDim = 0
            lastAppliedArtGenId = -1
            currentArtUriAttempted = ""
            artworkLoadJob?.cancel()
            artworkLoadJob = null
        }
        if (hasTrackInfo) {
            currentTrackKey = newTrackKey
        }

        // Compare all bitmap candidates across compat & platform metadata and pick the sharpest one.
        val platformMeta = runCatching { activePlatformController?.metadata }.getOrNull()
        val candidateBitmap = selectLargestArtworkBitmap(metadata, platformMeta)
        val rawMaxDim = candidateBitmap?.let { maxOf(it.width, it.height) } ?: 0

        val notifFallback = LegacyMediaNotificationRepository.state.value
        val notifMatchesTrack = notifFallback.isActive &&
            notifFallback.packageName == _state.value.sourcePackage &&
            title.isNotBlank() &&
            notifFallback.title.equals(title, ignoreCase = true)
        val notifArt = if (notifMatchesTrack) notifFallback.albumArt else null
        val notifArtMaxDim = notifArt?.let { maxOf(it.width, it.height) } ?: 0

        val existingArt = if (!trackChanged && hasTrackInfo) _state.value.albumArt else null
        val existingAccent = if (!trackChanged && hasTrackInfo) _state.value.artAccentColorArgb else null

        val chosenImageArt: ImageBitmap?
        val chosenAccent: Int?
        val chosenMaxDim: Int
        val candidateGenId = candidateBitmap?.generationId ?: -1
        when {
            !trackChanged && existingArt != null && candidateBitmap != null &&
                candidateGenId == lastAppliedArtGenId && rawMaxDim >= notifArtMaxDim -> {
                chosenImageArt = existingArt
                chosenAccent = existingAccent
                chosenMaxDim = currentArtMaxDim
            }
            candidateBitmap != null && rawMaxDim >= notifArtMaxDim &&
                (existingArt == null || rawMaxDim >= currentArtMaxDim) -> {
                val scaled = scaleDownArtwork(candidateBitmap)
                chosenImageArt = scaled.asImageBitmap()
                chosenAccent = extractAccentColorArgb(scaled)
                chosenMaxDim = maxOf(scaled.width, scaled.height)
                lastAppliedArtGenId = candidateGenId
            }
            notifArt != null && (existingArt == null || notifArtMaxDim > currentArtMaxDim) -> {
                chosenImageArt = notifArt
                chosenAccent = notifFallback.artAccentColorArgb ?: existingAccent
                chosenMaxDim = notifArtMaxDim
                lastAppliedArtGenId = -1
            }
            existingArt != null -> {
                chosenImageArt = existingArt
                chosenAccent = existingAccent
                chosenMaxDim = currentArtMaxDim
            }
            else -> {
                chosenImageArt = null
                chosenAccent = null
                chosenMaxDim = 0
                lastAppliedArtGenId = -1
            }
        }
        currentArtMaxDim = chosenMaxDim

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
                albumArt = chosenImageArt,
                artAccentColorArgb = chosenAccent,
                canSeek = duration > 0L && (supportsSeek || current.canSeek),
                trackHistory = trackHistoryList,
            )
        }

        // Players like jetAudio often supply a tiny thumbnail bitmap alongside a high-res content URI.
        val uriCandidates = collectArtworkUriCandidates(metadata, platformMeta)
        if (uriCandidates.isNotEmpty() && chosenMaxDim < HIGH_RES_ART_THRESHOLD_PX) {
            val signature = uriCandidates.joinToString("|")
            if (signature != currentArtUriAttempted) {
                currentArtUriAttempted = signature
                val targetKey = currentTrackKey
                loadHigherResArtworkFromUris(uriCandidates, targetKey, chosenMaxDim)
            }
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

    private fun selectLargestArtworkBitmap(
        compatMeta: MediaMetadataCompat?,
        platformMeta: MediaMetadata?,
    ): Bitmap? {
        val candidates = ArrayList<Bitmap>(6)
        if (compatMeta != null) {
            runCatching { compatMeta.getBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART) }.getOrNull()?.let(candidates::add)
            runCatching { compatMeta.getBitmap(MediaMetadataCompat.METADATA_KEY_ART) }.getOrNull()?.let(candidates::add)
            runCatching { compatMeta.getBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON) }.getOrNull()?.let(candidates::add)
        }
        if (platformMeta != null) {
            runCatching { platformMeta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) }.getOrNull()?.let(candidates::add)
            runCatching { platformMeta.getBitmap(MediaMetadata.METADATA_KEY_ART) }.getOrNull()?.let(candidates::add)
            runCatching { platformMeta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON) }.getOrNull()?.let(candidates::add)
        }
        return candidates.maxByOrNull { it.width.toLong() * it.height.toLong() }
    }

    private fun collectArtworkUriCandidates(
        compatMeta: MediaMetadataCompat?,
        platformMeta: MediaMetadata?,
    ): List<String> = buildList {
        fun addIfLocal(raw: String?) {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return
            if (trimmed.startsWith("content://", ignoreCase = true) ||
                trimmed.startsWith("file://", ignoreCase = true) ||
                trimmed.startsWith("android.resource://", ignoreCase = true)
            ) {
                if (!contains(trimmed)) add(trimmed)
            }
        }
        if (compatMeta != null) {
            addIfLocal(compatMeta.getString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI))
            addIfLocal(compatMeta.getString(MediaMetadataCompat.METADATA_KEY_ART_URI))
            addIfLocal(compatMeta.getString(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON_URI))
        }
        if (platformMeta != null) {
            addIfLocal(platformMeta.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI))
            addIfLocal(platformMeta.getString(MediaMetadata.METADATA_KEY_ART_URI))
            addIfLocal(platformMeta.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI))
        }
    }

    private fun loadHigherResArtworkFromUris(
        uriStrings: List<String>,
        expectedTrackKey: String,
        currentBestMaxDim: Int,
    ) {
        artworkLoadJob?.cancel()
        artworkLoadJob = scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                var bestBitmap: Bitmap? = null
                var bestMaxDim = currentBestMaxDim
                for (uriStr in uriStrings) {
                    val bmp = decodeScaledBitmapFromLocalUri(uriStr, maxArtworkPx) ?: continue
                    val maxDim = maxOf(bmp.width, bmp.height)
                    if (maxDim > bestMaxDim) {
                        bestBitmap = bmp
                        bestMaxDim = maxDim
                    } else if (bmp !== bestBitmap) {
                        bmp.recycle()
                    }
                    if (bestMaxDim >= HIGH_RES_ART_THRESHOLD_PX) break
                }
                bestBitmap?.let { bmp ->
                    val scaled = scaleDownArtwork(bmp)
                    scaled to extractAccentColorArgb(scaled)
                }
            } ?: return@launch
            if (currentTrackKey != expectedTrackKey) return@launch
            val (bitmap, accent) = loaded
            val newMaxDim = maxOf(bitmap.width, bitmap.height)
            if (newMaxDim <= currentArtMaxDim) return@launch
            currentArtMaxDim = newMaxDim
            _state.update { current ->
                current.copy(
                    albumArt = bitmap.asImageBitmap(),
                    artAccentColorArgb = accent ?: current.artAccentColorArgb,
                )
            }
        }
    }

    private fun decodeScaledBitmapFromLocalUri(uriString: String, maxDim: Int): Bitmap? = runCatching {
        val uri = Uri.parse(uriString)
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return@runCatching null

        var inSampleSize = 1
        while ((origW / (inSampleSize * 2)) >= maxDim && (origH / (inSampleSize * 2)) >= maxDim) {
            inSampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }.getOrNull()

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

        _positionMs.value = clampedPos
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
        val platformQueue = runCatching { activePlatformController?.queue }.getOrNull().orEmpty()
        _diagnostics.update {
            it.copy(
                activePackage = _state.value.sourcePackage,
                activeAppName = _state.value.sourceAppName,
                hasNotificationAccess = _state.value.hasNotificationAccess,
                sessionQueueCount = compatQueue.size,
                platformQueueCount = platformQueue.size,
            )
        }
        if (compatQueue.isNotEmpty()) return compatQueue
        if (platformQueue.isEmpty()) return emptyList()
        return platformQueue.mapNotNull { item ->
            runCatching { MediaSessionCompat.QueueItem.fromQueueItem(item) }.getOrNull()
        }
    }

    private fun loadPowerampData(packageName: String, forceBrowseRoot: Boolean) {
        if (!PowerampApiHelper.isPowerampPackage(packageName)) return
        powerampJob?.cancel()
        powerampJob = scope.launch {
            val probe = withContext(Dispatchers.IO) { PowerampApiHelper.probe(appContext) }
            if (_state.value.sourcePackage != packageName) return@launch

            val needsPerm = probe.accessStatus == PowerampAccessStatus.PERMISSION_DENIED
            _state.update { it.copy(powerampNeedsPermission = needsPerm) }
            _diagnostics.update {
                it.copy(
                    powerampInstalled = probe.installed,
                    powerampStatus = probe.statusLabel,
                    powerampQueueCount = probe.queueCount,
                    powerampPlaylistCount = probe.playlistCount,
                    lastError = probe.detail,
                    lastCheckedTimeMs = System.currentTimeMillis(),
                )
            }

            if (probe.accessStatus == PowerampAccessStatus.GRANTED || probe.accessStatus == PowerampAccessStatus.EMPTY) {
                val paQueue = withContext(Dispatchers.IO) {
                    PowerampApiHelper.queryQueue(appContext, activeTitle = _state.value.title)
                }
                if (_state.value.sourcePackage != packageName) return@launch

                if (paQueue.isNotEmpty() && (_state.value.queue.isEmpty() || isPowerampQueueActive || isBrowserFallbackQueue)) {
                    isPowerampQueueActive = true
                    isBrowserFallbackQueue = false
                    _state.update {
                        it.copy(
                            queue = paQueue,
                            queueSource = MediaQueueSource.POWERAMP_API,
                        )
                    }
                    _diagnostics.update { it.copy(activeQueueSource = MediaQueueSource.POWERAMP_API) }
                }

                if (forceBrowseRoot || _state.value.browseStack.isEmpty()) {
                    val rootPage = MediaBrowsePage(
                        nodeId = PowerampApiHelper.NODE_ROOT,
                        title = "Poweramp",
                        items = PowerampApiHelper.buildRootBrowseItems(
                            queueCount = paQueue.size.coerceAtLeast(probe.queueCount),
                            playlistCount = probe.playlistCount,
                        ),
                    )
                    _state.update { it.copy(browseStack = listOf(rootPage)) }
                }
            } else if (needsPerm) {
                // Still try Android Auto MediaBrowser fallback in case Poweramp allows it
                attemptMediaBrowserFallback(packageName, force = false)
            }
        }
    }

    private fun openPowerampNode(nodeId: String, title: String) {
        val loadingPage = MediaBrowsePage(nodeId = nodeId, title = title, isLoading = true)
        _state.update { it.copy(browseStack = it.browseStack + loadingPage) }
        powerampJob?.cancel()
        powerampJob = scope.launch {
            val items = withContext(Dispatchers.IO) {
                when {
                    nodeId == PowerampApiHelper.NODE_QUEUE -> {
                        PowerampApiHelper.queryQueue(appContext, activeTitle = _state.value.title).map { q ->
                            MediaBrowserItemState(
                                id = q.powerampUri ?: q.mediaId ?: q.queueId.toString(),
                                title = q.title,
                                subtitle = q.subtitle,
                                isBrowsable = false,
                                isPlayable = true,
                                queueId = q.queueId,
                                isActive = q.isActive,
                                powerampUri = q.powerampUri,
                            )
                        }
                    }
                    nodeId == PowerampApiHelper.NODE_PLAYLISTS -> {
                        PowerampApiHelper.queryPlaylists(appContext)
                    }
                    nodeId == PowerampApiHelper.NODE_ALL_FILES -> {
                        PowerampApiHelper.queryAllFiles(appContext, activeTitle = _state.value.title)
                    }
                    nodeId.startsWith(PowerampApiHelper.NODE_PLAYLIST_PREFIX) -> {
                        val id = nodeId.removePrefix(PowerampApiHelper.NODE_PLAYLIST_PREFIX).toLongOrNull()
                        if (id != null) {
                            PowerampApiHelper.queryPlaylistTracks(appContext, id, activeTitle = _state.value.title)
                        } else {
                            emptyList()
                        }
                    }
                    else -> emptyList()
                }
            }
            _state.update { current ->
                val updated = current.browseStack.map { page ->
                    if (page.nodeId == nodeId && page.isLoading) {
                        page.copy(
                            items = items,
                            isLoading = false,
                            error = if (items.isEmpty()) "No tracks found in this folder" else null,
                        )
                    } else {
                        page
                    }
                }
                current.copy(browseStack = updated)
            }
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
            if (PowerampApiHelper.isPowerampPackage(targetPackage)) {
                loadPowerampData(targetPackage, forceBrowseRoot = forceBrowser)
            }
            if (forceBrowser || _state.value.queue.isEmpty() || _state.value.browseStack.isEmpty()) {
                attemptMediaBrowserFallback(targetPackage, force = forceBrowser)
            }
        }
    }

    private fun disconnectMediaBrowser() {
        browserGeneration++
        browserPendingSubscriptions = 0
        browserCollectedItems.clear()
        browserVisitedIds.clear()
        browserRootId = ""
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
        if (mediaBrowser?.isConnected == true && connectedBrowserPackage == packageName && !force) return
        browserAttemptedPackage = packageName

        val components = resolveMediaBrowserComponents(packageName)
        _diagnostics.update {
            it.copy(
                activePackage = packageName,
                browserServicesFound = components.map { c -> c.shortClassName.ifBlank { c.className } },
                browserConnectionStatus = if (components.isEmpty()) "No MediaBrowserService" else "Connecting…",
                browserRootFolders = emptyList(),
                lastCheckedTimeMs = System.currentTimeMillis(),
            )
        }
        if (components.isEmpty()) return

        disconnectMediaBrowser()
        val generation = browserGeneration
        connectedBrowserPackage = packageName
        connectNextBrowserComponent(components, index = 0, packageName = packageName, generation = generation)
    }

    private fun connectNextBrowserComponent(
        components: List<ComponentName>,
        index: Int,
        packageName: String,
        generation: Int,
    ) {
        if (generation != browserGeneration) return
        if (index >= components.size) {
            _diagnostics.update {
                it.copy(
                    browserConnectionStatus = "Connection rejected or failed",
                    lastError = "Tried ${components.size} service(s) for $packageName",
                )
            }
            disconnectMediaBrowser()
            return
        }
        val component = components[index]
        val rootHints = Bundle().apply {
            putBoolean("android.media.browse.CONTENT_STYLE_SUPPORTED", true)
            putInt("android.media.browse.CONTENT_STYLE_BROWSABLE_HINT", 1)
            putInt("android.media.browse.CONTENT_STYLE_PLAYABLE_HINT", 1)
            putBoolean("android.service.media.extra.RECENT", false)
            putBoolean("android.service.media.extra.SUGGESTED", false)
        }

        val connectionCallback = object : MediaBrowserCompat.ConnectionCallback() {
            override fun onConnected() {
                if (generation != browserGeneration) return
                val browser = mediaBrowser ?: return
                val rootId = runCatching { browser.root }.getOrNull()?.takeIf { it.isNotBlank() } ?: run {
                    _diagnostics.update {
                        it.copy(browserConnectionStatus = "Connected (empty root)")
                    }
                    connectNextBrowserComponent(components, index + 1, packageName, generation)
                    return
                }
                browserRootId = rootId
                _diagnostics.update {
                    it.copy(
                        browserConnectionStatus = "Connected",
                        browserRootId = rootId,
                        lastError = "",
                    )
                }
                loadBrowserChildren(
                    browser = browser,
                    nodeId = rootId,
                    title = _state.value.sourceAppName.ifBlank { "Library" },
                    pushRoot = true,
                    generation = generation,
                )
            }

            override fun onConnectionSuspended() {
                if (generation == browserGeneration) {
                    _diagnostics.update { it.copy(browserConnectionStatus = "Suspended") }
                }
            }

            override fun onConnectionFailed() {
                if (generation != browserGeneration) return
                runCatching { mediaBrowser?.disconnect() }
                mediaBrowser = null
                connectNextBrowserComponent(components, index + 1, packageName, generation)
            }
        }

        runCatching {
            val browser = MediaBrowserCompat(
                appContext,
                component,
                connectionCallback,
                rootHints,
            )
            mediaBrowser = browser
            browser.connect()
        }.onFailure { error ->
            _diagnostics.update {
                it.copy(lastError = error.message ?: error.javaClass.simpleName)
            }
            connectNextBrowserComponent(components, index + 1, packageName, generation)
        }
    }

    private fun resolveMediaBrowserComponents(packageName: String): List<ComponentName> {
        val intent = Intent(MediaBrowserServiceCompat.SERVICE_INTERFACE).setPackage(packageName)
        val services = runCatching {
            packageManager.queryIntentServices(intent, 0)
        }.getOrNull().orEmpty()
        return services.mapNotNull { resolveInfo ->
            val info = resolveInfo.serviceInfo ?: return@mapNotNull null
            ComponentName(info.packageName, info.name)
        }.distinct()
    }

    private fun loadBrowserChildren(
        browser: MediaBrowserCompat,
        nodeId: String,
        title: String,
        pushRoot: Boolean,
        generation: Int,
    ) {
        if (generation != browserGeneration) return
        val loadingPage = MediaBrowsePage(nodeId = nodeId, title = title, isLoading = true)
        if (!isPowerampQueueActive || !PowerampApiHelper.isPowerampPackage(_state.value.sourcePackage)) {
            _state.update { current ->
                val nextStack = if (pushRoot) listOf(loadingPage) else current.browseStack + loadingPage
                current.copy(browseStack = nextStack)
            }
        }

        browser.subscribe(
            nodeId,
            object : MediaBrowserCompat.SubscriptionCallback() {
                override fun onChildrenLoaded(
                    parentId: String,
                    children: MutableList<MediaBrowserCompat.MediaItem>,
                ) {
                    if (generation != browserGeneration) return
                    runCatching { browser.unsubscribe(parentId, this) }

                    val pageItems = ArrayList<MediaBrowserItemState>(children.size)
                    val rootFolderNames = ArrayList<String>()
                    val playableAsQueue = ArrayList<MediaQueueItemState>()

                    children.forEachIndexed { idx, item ->
                        val desc = item.description
                        val id = item.mediaId ?: desc.mediaId ?: return@forEachIndexed
                        val itemTitle = desc.title?.toString()?.trim().orEmpty()
                            .ifBlank { return@forEachIndexed }
                        val itemSubtitle = desc.subtitle?.toString()?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?: desc.description?.toString()?.trim().orEmpty()
                        if (item.isBrowsable) rootFolderNames.add(itemTitle)
                        val activeMatch = itemTitle.equals(_state.value.title, ignoreCase = true) &&
                            _state.value.title.isNotBlank()
                        pageItems.add(
                            MediaBrowserItemState(
                                id = id,
                                title = itemTitle,
                                subtitle = itemSubtitle,
                                isBrowsable = item.isBrowsable,
                                isPlayable = item.isPlayable,
                                queueId = -(idx + 1L),
                                isActive = activeMatch,
                            ),
                        )
                        if (item.isPlayable && playableAsQueue.size < MAX_QUEUE_ITEMS) {
                            playableAsQueue.add(
                                MediaQueueItemState(
                                    queueId = -(idx + 1L),
                                    title = itemTitle,
                                    subtitle = itemSubtitle,
                                    isActive = activeMatch,
                                    mediaId = id,
                                ),
                            )
                        }
                    }

                    if (pushRoot) {
                        _diagnostics.update {
                            it.copy(
                                browserRootFolders = rootFolderNames,
                                browserConnectionStatus = "Connected (${children.size} items)",
                            )
                        }
                    }

                    // Keep Poweramp virtual root if Poweramp API already loaded it
                    val keepPowerampRoot = pushRoot &&
                        PowerampApiHelper.isPowerampPackage(_state.value.sourcePackage) &&
                        !_state.value.powerampNeedsPermission &&
                        _state.value.browseStack.firstOrNull()?.nodeId == PowerampApiHelper.NODE_ROOT

                    if (!keepPowerampRoot) {
                        val loadedPage = MediaBrowsePage(
                            nodeId = nodeId,
                            title = title,
                            items = pageItems,
                            isLoading = false,
                            error = if (pageItems.isEmpty()) "No items returned by player" else null,
                        )
                        _state.update { current ->
                            val updatedStack = if (pushRoot) {
                                listOf(loadedPage)
                            } else {
                                current.browseStack.map { existing ->
                                    if (existing.nodeId == nodeId && existing.isLoading) loadedPage else existing
                                }
                            }
                            current.copy(browseStack = updatedStack)
                        }
                    }

                    if (playableAsQueue.isNotEmpty() && _state.value.queue.isEmpty() && !isPowerampQueueActive) {
                        isBrowserFallbackQueue = true
                        _state.update { current ->
                            if (current.queue.isEmpty() && !isPowerampQueueActive) {
                                current.copy(
                                    queue = playableAsQueue,
                                    queueSource = MediaQueueSource.MEDIA_BROWSER,
                                )
                            } else {
                                current
                            }
                        }
                        _diagnostics.update { it.copy(activeQueueSource = MediaQueueSource.MEDIA_BROWSER) }
                    }
                }

                override fun onError(parentId: String) {
                    if (generation != browserGeneration) return
                    runCatching { browser.unsubscribe(parentId, this) }
                    if (pushRoot) {
                        _diagnostics.update {
                            it.copy(
                                browserConnectionStatus = "Root browse error",
                                lastError = "Failed to load children for root $parentId",
                            )
                        }
                    }
                    _state.update { current ->
                        val updatedStack = current.browseStack.map { existing ->
                            if (existing.nodeId == nodeId && existing.isLoading) {
                                existing.copy(isLoading = false, error = "Unable to load this folder")
                            } else {
                                existing
                            }
                        }
                        current.copy(browseStack = updatedStack)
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
            isPowerampQueueActive = false
            isBrowserFallbackQueue = false
            _state.update {
                it.copy(
                    queue = items,
                    activeQueueItemId = normalizedActiveId,
                    queueSource = MediaQueueSource.MEDIA_SESSION,
                )
            }
            _diagnostics.update {
                it.copy(
                    sessionQueueCount = items.size,
                    activeQueueSource = MediaQueueSource.MEDIA_SESSION,
                )
            }
        } else if (!isBrowserFallbackQueue && !isPowerampQueueActive) {
            val fallbackSource = if (trackHistoryList.isNotEmpty()) {
                MediaQueueSource.RECENT_HISTORY
            } else {
                MediaQueueSource.NONE
            }
            _state.update {
                it.copy(
                    queue = emptyList(),
                    activeQueueItemId = normalizedActiveId,
                    queueSource = fallbackSource,
                )
            }
            _diagnostics.update { it.copy(activeQueueSource = fallbackSource) }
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
                if (_positionMs.value != clamped) {
                    _positionMs.value = clamped
                }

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
        val maxDim = maxArtworkPx
        val result = if (bitmap.width <= maxDim && bitmap.height <= maxDim) {
            bitmap
        } else {
            val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
            val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
            val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, width, height, true)
        }
        runCatching { result.prepareToDraw() }
        return result
    }

    private fun mapRepeatMode(mode: Int): RepeatModeState = when (mode) {
        PlaybackStateCompat.REPEAT_MODE_ONE -> RepeatModeState.ONE
        PlaybackStateCompat.REPEAT_MODE_ALL,
        PlaybackStateCompat.REPEAT_MODE_GROUP -> RepeatModeState.ALL
        else -> RepeatModeState.NONE
    }

    companion object {
        private const val MAX_ARTWORK_PX = 512
        private const val LOW_RAM_ARTWORK_PX = 320
        private const val HIGH_RES_ART_THRESHOLD_PX = 420
        private const val SOURCE_ICON_PX = 72
        const val MAX_QUEUE_ITEMS = 500
        private const val MAX_BROWSER_DEPTH = 2
        private const val MAX_PREFERRED_BRANCHES = 3
        private val QUEUE_RETRY_DELAYS_MS = longArrayOf(350L, 750L)
        private const val RESUME_VERIFY_DELAY_MS = 650L
        private const val AUTO_WAKE_DELAY_MS = 1_400L
        private const val AUTO_WAKE_POST_LAUNCH_DELAY_MS = 1_100L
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
