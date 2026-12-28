package com.example.media

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import android.view.KeyEvent
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Snapshot parsed from legacy AOSP / MediaTek / OEM music broadcasts (e.g. `com.android.music.*`),
 * commonly emitted by pre-installed head-unit music players such as those on `Alps K80_bsp` units
 * that do not publish a standard Android `MediaSession`.
 */
@Immutable
data class LegacyMediaBroadcastState(
    val isActive: Boolean = false,
    val sourcePackage: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val timestampMs: Long = 0L,
)

enum class LegacyMediaActionKind {
    PLAY_PAUSE,
    PLAY,
    PAUSE,
    NEXT,
    PREVIOUS,
}

/**
 * Fallback media state extracted from an ongoing `MediaStyle` / `CATEGORY_TRANSPORT` notification
 * when a stock music player does not expose a live `MediaController` via `MediaSessionManager`.
 */
@Immutable
data class LegacyMediaNotificationState(
    val isActive: Boolean = false,
    val key: String = "",
    val packageName: String = "",
    val appName: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArt: ImageBitmap? = null,
    val artAccentColorArgb: Int? = null,
    val contentIntent: PendingIntent? = null,
    val playPauseIntent: PendingIntent? = null,
    val playIntent: PendingIntent? = null,
    val pauseIntent: PendingIntent? = null,
    val previousIntent: PendingIntent? = null,
    val nextIntent: PendingIntent? = null,
    val isLikelyPlaying: Boolean? = null,
    val postedTimeMs: Long = 0L,
)

object LegacyMediaFallback {

    val LEGACY_MEDIA_BROADCAST_ACTIONS: List<String> = listOf(
        "com.android.music.metachanged",
        "com.android.music.playstatechanged",
        "com.android.music.playbackcomplete",
        "com.android.music.queuechanged",
        "com.android.music.updateprogress",
        "com.mediatek.music.metachanged",
        "com.mediatek.music.playstatechanged",
        "com.mediatek.music.playbackcomplete",
        "com.htc.music.metachanged",
        "com.htc.music.playstatechanged",
        "com.htc.music.playbackcomplete",
        "com.miui.player.metachanged",
        "com.miui.player.playstatechanged",
        "com.miui.player.playbackcomplete",
        "com.sonyericsson.music.metachanged",
        "com.sonyericsson.music.playstatechanged",
        "com.sonyericsson.music.playbackcomplete",
        "com.samsung.sec.android.MusicPlayer.metachanged",
        "com.samsung.sec.android.MusicPlayer.playstatechanged",
        "com.samsung.sec.android.MusicPlayer.playbackcomplete",
        "com.android.mediacenter.metachanged",
        "com.android.mediacenter.playstatechanged",
        "com.android.mediacenter.playbackcomplete",
        "com.syu.music.metachanged",
        "com.syu.music.playstatechanged",
        "com.tw.music.metachanged",
        "com.tw.music.playstatechanged",
    )

    const val ACTION_MUSIC_SERVICE_COMMAND = "com.android.music.musicservicecommand"
    const val EXTRA_COMMAND = "command"
    const val CMD_PLAY = "play"
    const val CMD_PAUSE = "pause"
    const val CMD_TOGGLE_PAUSE = "togglepause"
    const val CMD_NEXT = "next"
    const val CMD_PREVIOUS = "previous"

    private val PAUSE_KEYWORDS = listOf("pause", "stop", "توقف", "مکث")
    private val PLAY_KEYWORDS = listOf("play", "resume", "پخش", "ادامه")
    private val NEXT_KEYWORDS = listOf("next", "skip next", "forward", "بعدی", "بعد")
    private val PREVIOUS_KEYWORDS = listOf("prev", "previous", "back", "skip prev", "قبلی", "قبل")

    fun parseLegacyMediaIntent(
        intent: Intent,
        previous: LegacyMediaBroadcastState?,
        nowMs: Long = System.currentTimeMillis(),
    ): LegacyMediaBroadcastState? {
        val action = intent.action ?: return null
        val extras = intent.extras
        val rawTitle = readFirstString(extras, "track", "title", "song", "trackname")
        val rawArtist = readFirstString(extras, "artist", "singer", "artistname")
        val rawAlbum = readFirstString(extras, "album", "albumname")
        val rawPackage = readFirstString(extras, "package", "pkg", "player")
            ?: inferPackageFromAction(action)
        val rawDuration = readFirstLong(extras, "duration", "durationMs", "length")
        val rawPosition = readFirstLong(extras, "position", "positionMs", "pos")
        val rawPlaying = readPlayingFlag(extras)

        return parseLegacyMediaFields(
            action = action,
            rawTitle = rawTitle,
            rawArtist = rawArtist,
            rawAlbum = rawAlbum,
            rawDurationMs = rawDuration,
            rawPositionMs = rawPosition,
            rawPlaying = rawPlaying,
            rawPackage = rawPackage,
            previous = previous,
            nowMs = nowMs,
        )
    }

    internal fun parseLegacyMediaFields(
        action: String,
        rawTitle: String?,
        rawArtist: String?,
        rawAlbum: String?,
        rawDurationMs: Long?,
        rawPositionMs: Long?,
        rawPlaying: Boolean?,
        rawPackage: String?,
        previous: LegacyMediaBroadcastState?,
        nowMs: Long,
    ): LegacyMediaBroadcastState? {
        val lowerAction = action.lowercase()
        val isComplete = lowerAction.endsWith(".playbackcomplete")
        val title = cleanTag(rawTitle).ifBlank { previous?.title.orEmpty() }
        val artist = cleanTag(rawArtist).ifBlank {
            if (cleanTag(rawTitle).isNotBlank()) "" else previous?.artist.orEmpty()
        }
        val album = cleanTag(rawAlbum).ifBlank {
            if (cleanTag(rawTitle).isNotBlank()) "" else previous?.album.orEmpty()
        }
        val pkg = rawPackage?.trim().orEmpty()
            .ifBlank { previous?.sourcePackage.orEmpty() }
            .ifBlank { inferPackageFromAction(action) }
        val durationMs = rawDurationMs?.coerceAtLeast(0L) ?: previous?.durationMs ?: 0L
        val positionMs = when {
            isComplete -> 0L
            rawPositionMs != null -> rawPositionMs.coerceAtLeast(0L)
            else -> previous?.positionMs ?: 0L
        }
        val isPlaying = when {
            isComplete -> false
            rawPlaying != null -> rawPlaying
            else -> previous?.isPlaying ?: false
        }

        if (title.isBlank() && artist.isBlank() && !isPlaying && previous == null) {
            return null
        }

        return LegacyMediaBroadcastState(
            isActive = true,
            sourcePackage = pkg,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            positionMs = positionMs,
            isPlaying = isPlaying,
            timestampMs = nowMs,
        )
    }

    internal fun cleanTag(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.equals("<unknown>", ignoreCase = true)) "" else trimmed
    }

    internal fun inferPackageFromAction(action: String): String = when {
        action.startsWith("com.mediatek.music.") -> "com.android.music"
        action.startsWith("com.android.music.") -> "com.android.music"
        action.startsWith("com.htc.music.") -> "com.htc.music"
        action.startsWith("com.miui.player.") -> "com.miui.player"
        action.startsWith("com.sonyericsson.music.") -> "com.sonyericsson.music"
        action.startsWith("com.samsung.sec.android.MusicPlayer.") -> "com.sec.android.app.music"
        action.startsWith("com.android.mediacenter.") -> "com.android.mediacenter"
        else -> ""
    }

    internal fun classifyNotificationAction(title: String?): LegacyMediaActionKind? {
        val normalized = title?.trim()?.lowercase().orEmpty()
        if (normalized.isEmpty()) return null
        return when {
            PAUSE_KEYWORDS.any { normalized.contains(it) } -> LegacyMediaActionKind.PAUSE
            PLAY_KEYWORDS.any { normalized.contains(it) } -> LegacyMediaActionKind.PLAY
            NEXT_KEYWORDS.any { normalized.contains(it) } -> LegacyMediaActionKind.NEXT
            PREVIOUS_KEYWORDS.any { normalized.contains(it) } -> LegacyMediaActionKind.PREVIOUS
            else -> null
        }
    }

    internal fun mapKeyCodeToLegacyCommand(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_MEDIA_PLAY -> CMD_PLAY
        KeyEvent.KEYCODE_MEDIA_PAUSE -> CMD_PAUSE
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> CMD_TOGGLE_PAUSE
        KeyEvent.KEYCODE_MEDIA_NEXT -> CMD_NEXT
        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> CMD_PREVIOUS
        else -> null
    }

    internal fun shouldPreserveSnapshot(previous: MediaPlaybackState): Boolean =
        previous.sourcePackage.isNotBlank() || previous.title.isNotBlank()

    internal fun buildPreservedIdleState(
        previous: MediaPlaybackState,
        trackHistory: List<MediaTrackHistoryItem>,
    ): MediaPlaybackState = previous.copy(
        hasNotificationAccess = true,
        hasActiveSession = false,
        isPlaying = false,
        isBuffering = false,
        canSeek = false,
        activeSessions = emptyList(),
        trackHistory = trackHistory,
    )

    internal fun sendTargetedMediaButton(
        context: Context,
        targetPackage: String,
        keyCode: Int,
    ): Boolean {
        val pkg = targetPackage.trim()
        if (pkg.isEmpty()) return false
        val pm = context.packageManager
        val resolvedReceivers = runCatching {
            val probe = Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(pkg)
            pm.queryBroadcastReceivers(probe, 0)
        }.getOrNull().orEmpty()

        val now = SystemClock.uptimeMillis()
        var sentAny = false

        val wakeFlags = Intent.FLAG_INCLUDE_STOPPED_PACKAGES or Intent.FLAG_RECEIVER_FOREGROUND

        if (resolvedReceivers.isNotEmpty()) {
            for (info in resolvedReceivers) {
                val receiverInfo = info.activityInfo ?: continue
                val component = ComponentName(receiverInfo.packageName, receiverInfo.name)
                runCatching {
                    val down = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                        this.component = component
                        putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
                        addFlags(wakeFlags)
                    }
                    val up = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                        this.component = component
                        putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
                        addFlags(wakeFlags)
                    }
                    context.sendBroadcast(down)
                    context.sendBroadcast(up)
                    sentAny = true
                }
            }
        } else {
            runCatching {
                val down = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                    setPackage(pkg)
                    putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
                    addFlags(wakeFlags)
                }
                val up = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                    setPackage(pkg)
                    putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
                    addFlags(wakeFlags)
                }
                context.sendBroadcast(down)
                context.sendBroadcast(up)
                sentAny = true
            }
        }
        return sentAny
    }

    internal fun sendLegacyMusicServiceCommand(
        context: Context,
        targetPackage: String?,
        command: String,
    ): Boolean {
        val cleanCmd = command.trim()
        if (cleanCmd.isEmpty()) return false
        var sent = false
        val wakeFlags = Intent.FLAG_INCLUDE_STOPPED_PACKAGES or Intent.FLAG_RECEIVER_FOREGROUND
        val pkg = targetPackage?.trim().orEmpty()
        if (pkg.isNotEmpty()) {
            sent = runCatching {
                val targeted = Intent(ACTION_MUSIC_SERVICE_COMMAND).apply {
                    setPackage(pkg)
                    putExtra(EXTRA_COMMAND, cleanCmd)
                    addFlags(wakeFlags)
                }
                context.sendBroadcast(targeted)
                true
            }.getOrDefault(false) || sent
        }
        // Also fire an untargeted legacy command for stock MTK/AOSP receivers that filter by action only.
        sent = runCatching {
            val general = Intent(ACTION_MUSIC_SERVICE_COMMAND).apply {
                putExtra(EXTRA_COMMAND, cleanCmd)
                addFlags(wakeFlags)
            }
            context.sendBroadcast(general)
            true
        }.getOrDefault(false) || sent
        return sent
    }

    private fun readFirstString(extras: Bundle?, vararg keys: String): String? {
        if (extras == null) return null
        for (key in keys) {
            if (!extras.containsKey(key)) continue
            val raw = runCatching { extras.getCharSequence(key)?.toString() }.getOrNull()
            if (!raw.isNullOrBlank()) return raw
        }
        return null
    }

    private fun readFirstLong(extras: Bundle?, vararg keys: String): Long? {
        if (extras == null) return null
        for (key in keys) {
            if (!extras.containsKey(key)) continue
            @Suppress("DEPRECATION")
            val value = extras.get(key)
            val parsed = when (value) {
                is Long -> value
                is Int -> value.toLong()
                is Double -> value.toLong()
                is Float -> value.toLong()
                is String -> value.trim().toLongOrNull()
                else -> null
            }
            if (parsed != null) return parsed
        }
        return null
    }

    private fun readPlayingFlag(extras: Bundle?): Boolean? {
        if (extras == null) return null
        for (key in listOf("playing", "isplaying", "is_playing")) {
            if (!extras.containsKey(key)) continue
            @Suppress("DEPRECATION")
            val value = extras.get(key)
            when (value) {
                is Boolean -> return value
                is Int -> return value != 0
                is String -> return value.equals("true", ignoreCase = true) || value == "1"
            }
        }
        if (extras.containsKey("state")) {
            @Suppress("DEPRECATION")
            val stateVal = extras.get("state")
            if (stateVal is Int) {
                return stateVal == 1 || stateVal == 3 // PlaybackState.STATE_PLAYING == 3, legacy 1
            }
        }
        return null
    }
}

/**
 * Tracks ongoing media-style notifications from [HeadUnitNotificationListenerService] so DriveDeck
 * can display track info and dispatch transport `PendingIntent`s even for stock players that do not
 * publish a discoverable `MediaSession`.
 */
object LegacyMediaNotificationRepository {

    private const val MAX_ARTWORK_PX = 512
    private const val LOW_RAM_ARTWORK_PX = 320

    private val lock = Any()
    private val activeNotifications = LinkedHashMap<String, LegacyMediaNotificationState>()

    @Volatile
    private var preferredPackage: String = ""

    private val _state = MutableStateFlow(LegacyMediaNotificationState())
    val state: StateFlow<LegacyMediaNotificationState> = _state.asStateFlow()

    fun setPreferredPackage(packageName: String) {
        val trimmed = packageName.trim()
        synchronized(lock) {
            if (preferredPackage == trimmed) return
            preferredPackage = trimmed
            publishLocked()
        }
    }

    fun onListenerConnected(context: Context, notifications: Array<StatusBarNotification>?) {
        val appContext = context.applicationContext
        synchronized(lock) {
            activeNotifications.clear()
            notifications?.forEach { sbn ->
                ingestLocked(appContext, sbn)
            }
            publishLocked()
        }
    }

    fun onListenerDisconnected() {
        synchronized(lock) {
            activeNotifications.clear()
            _state.value = LegacyMediaNotificationState()
        }
    }

    fun onNotificationPosted(context: Context, sbn: StatusBarNotification) {
        val appContext = context.applicationContext
        synchronized(lock) {
            ingestLocked(appContext, sbn)
            publishLocked()
        }
    }

    fun onNotificationRemoved(sbn: StatusBarNotification) {
        synchronized(lock) {
            if (activeNotifications.remove(sbn.key) != null) {
                publishLocked()
            }
        }
    }

    fun reevaluateFromSystem(context: Context, notifications: Array<StatusBarNotification>?) {
        onListenerConnected(context, notifications)
    }

    private fun ingestLocked(context: Context, sbn: StatusBarNotification) {
        val pkg = sbn.packageName.orEmpty()
        if (pkg.isBlank() || pkg == context.packageName) {
            activeNotifications.remove(sbn.key)
            return
        }
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        val isMediaStyle = template.contains("MediaStyle", ignoreCase = true)
        val hasMediaSession = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        val isTransport = notification.category == Notification.CATEGORY_TRANSPORT
        val actions = notification.actions.orEmpty()
        val isPreferredWithActions = pkg == preferredPackage && actions.size >= 2 && sbn.isOngoing

        if (!isMediaStyle && !hasMediaSession && !isTransport && !isPreferredWithActions) {
            activeNotifications.remove(sbn.key)
            return
        }

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val artist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val album = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()?.trim().orEmpty()

        if (title.isBlank() && artist.isBlank()) {
            activeNotifications.remove(sbn.key)
            return
        }

        var playIntent: PendingIntent? = null
        var pauseIntent: PendingIntent? = null
        var prevIntent: PendingIntent? = null
        var nextIntent: PendingIntent? = null

        actions.forEach { action ->
            val pending = action.actionIntent ?: return@forEach
            val label = action.title?.toString()
            when (LegacyMediaFallback.classifyNotificationAction(label)) {
                LegacyMediaActionKind.PLAY -> if (playIntent == null) playIntent = pending
                LegacyMediaActionKind.PAUSE -> if (pauseIntent == null) pauseIntent = pending
                LegacyMediaActionKind.NEXT -> if (nextIntent == null) nextIntent = pending
                LegacyMediaActionKind.PREVIOUS -> if (prevIntent == null) prevIntent = pending
                LegacyMediaActionKind.PLAY_PAUSE -> {
                    if (playIntent == null) playIntent = pending
                    if (pauseIntent == null) pauseIntent = pending
                }
                null -> Unit
            }
        }

        val likelyPlaying: Boolean? = when {
            pauseIntent != null && playIntent == null -> true
            playIntent != null && pauseIntent == null -> false
            else -> null
        }

        // Positional fallback when stock players use icon-only buttons without text labels.
        var playPauseIntent: PendingIntent? = pauseIntent ?: playIntent
        if (prevIntent == null && nextIntent == null && playPauseIntent == null && actions.size >= 3) {
            prevIntent = actions[0].actionIntent
            playPauseIntent = actions[1].actionIntent
            nextIntent = actions[2].actionIntent
        }

        val rawBitmap = extractLargeBitmap(context, notification)
        val maxPx = if (com.example.system.DevicePerformance.isLowRamDevice(context)) {
            LOW_RAM_ARTWORK_PX
        } else {
            MAX_ARTWORK_PX
        }
        val scaledBitmap = rawBitmap?.let { scaleDown(it, maxPx) }
        val accentArgb = scaledBitmap?.let { MediaSessionHelper.extractAccentColorArgb(it) }
        val appName = resolveAppLabel(context, pkg)

        activeNotifications[sbn.key] = LegacyMediaNotificationState(
            isActive = true,
            key = sbn.key,
            packageName = pkg,
            appName = appName,
            title = title,
            artist = artist,
            album = album,
            albumArt = scaledBitmap?.asImageBitmap(),
            artAccentColorArgb = accentArgb,
            contentIntent = notification.contentIntent,
            playPauseIntent = playPauseIntent,
            playIntent = playIntent,
            pauseIntent = pauseIntent,
            previousIntent = prevIntent,
            nextIntent = nextIntent,
            isLikelyPlaying = likelyPlaying,
            postedTimeMs = sbn.postTime,
        )
    }

    private fun publishLocked() {
        val candidates = activeNotifications.values
        if (candidates.isEmpty()) {
            _state.value = LegacyMediaNotificationState()
            return
        }
        val chosen = candidates.firstOrNull { preferredPackage.isNotBlank() && it.packageName == preferredPackage }
            ?: candidates.maxWithOrNull(
                compareBy<LegacyMediaNotificationState> { it.isLikelyPlaying == true }
                    .thenBy { it.postedTimeMs },
            )
            ?: candidates.last()
        _state.value = chosen
    }

    private fun resolveAppLabel(context: Context, packageName: String): String =
        runCatching {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString().trim()
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: packageName.substringAfterLast('.')

    private fun extractLargeBitmap(context: Context, notification: Notification): Bitmap? {
        val candidates = ArrayList<Bitmap>(3)
        notification.getLargeIcon()?.let { icon ->
            runCatching { icon.loadDrawable(context) }.getOrNull()
                ?.let { drawableToBitmap(it) }
                ?.let(candidates::add)
        }
        val extras = notification.extras
        if (extras != null) {
            extractParcelableBitmap(extras, Notification.EXTRA_PICTURE)?.let(candidates::add)
            extractParcelableBitmap(extras, Notification.EXTRA_LARGE_ICON)?.let(candidates::add)
        }
        return candidates.maxByOrNull { it.width.toLong() * it.height.toLong() }
    }

    @Suppress("DEPRECATION")
    private fun extractParcelableBitmap(extras: Bundle, key: String): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(key, Bitmap::class.java)
        } else {
            extras.getParcelable(key)
        }
    }.getOrNull()

    private fun drawableToBitmap(drawable: Drawable): Bitmap? = runCatching {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 128
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 128
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bitmap
    }.getOrNull()

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        if (bitmap.width <= maxDim && bitmap.height <= maxDim) return bitmap
        val ratio = minOf(
            maxDim.toFloat() / bitmap.width,
            maxDim.toFloat() / bitmap.height,
        )
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
