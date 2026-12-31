package com.example.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R

/**
 * Shared metadata and session bridge connecting [LocalMusicController] to
 * [LocalMusicPlaybackService] without duplicating players.
 */
object LocalMusicSessionRegistry {
    @Volatile
    var activeSession: MediaSession? = null

    @Volatile
    var isServiceRunning: Boolean = false

    @Volatile
    var currentTitle: String = ""

    @Volatile
    var currentArtist: String = ""

    @Volatile
    var isPlaying: Boolean = false

    @Volatile
    var onTogglePlayPause: (() -> Unit)? = null

    @Volatile
    var onSkipNext: (() -> Unit)? = null

    @Volatile
    var onSkipPrevious: (() -> Unit)? = null

    @Volatile
    var onPauseAndSave: (() -> Unit)? = null

    @Volatile
    var onSaveSnapshot: (() -> Unit)? = null

    fun updateNowPlaying(title: String, artist: String, playing: Boolean) {
        currentTitle = title
        currentArtist = artist
        isPlaying = playing
    }

    fun clearCallbacks() {
        onTogglePlayPause = null
        onSkipNext = null
        onSkipPrevious = null
        onPauseAndSave = null
        onSaveSnapshot = null
    }
}

class LocalMusicPlaybackService : MediaSessionService() {

    private var addedSession: MediaSession? = null
    private var notificationManager: NotificationManager? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        ensureNotificationChannel()
        LocalMusicSessionRegistry.isServiceRunning = true
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return LocalMusicSessionRegistry.activeSession
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        val session = LocalMusicSessionRegistry.activeSession

        // Always promote to foreground immediately to satisfy Android's 5s FGS deadline
        // (prevents ForegroundServiceDidNotStartInTimeException on all API 26–35+ devices).
        val initialNotification = buildNotification(session)
        promoteToForeground(initialNotification)

        when (intent?.action) {
            ACTION_TOGGLE_PLAY_PAUSE -> LocalMusicSessionRegistry.onTogglePlayPause?.invoke()
            ACTION_NEXT -> LocalMusicSessionRegistry.onSkipNext?.invoke()
            ACTION_PREVIOUS -> LocalMusicSessionRegistry.onSkipPrevious?.invoke()
            ACTION_STOP -> {
                LocalMusicSessionRegistry.onPauseAndSave?.invoke()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_NOTIFICATION -> {
                if (session == null) {
                    stopForegroundAndSelf()
                    return START_NOT_STICKY
                }
                refreshPostedNotification(session)
            }
        }

        if (session == null) {
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }

        attachSessionIfNeeded(session)
        configureSessionActivity(session)
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        ensureNotificationChannel()
        val notification = buildNotification(session)
        if (startInForegroundRequired || LocalMusicSessionRegistry.isPlaying) {
            promoteToForeground(notification)
        } else {
            runCatching { notificationManager?.notify(NOTIFICATION_ID, notification) }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        LocalMusicSessionRegistry.onSaveSnapshot?.invoke()
        val player = LocalMusicSessionRegistry.activeSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopForegroundAndSelf()
        }
    }

    override fun onDestroy() {
        LocalMusicSessionRegistry.isServiceRunning = false
        addedSession?.let { session ->
            runCatching { removeSession(session) }
        }
        addedSession = null
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    private fun attachSessionIfNeeded(session: MediaSession) {
        if (addedSession === session) return
        addedSession?.let { previous ->
            runCatching { removeSession(previous) }
        }
        runCatching {
            addSession(session)
            addedSession = session
        }
    }

    private fun configureSessionActivity(session: MediaSession) {
        val activityIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching { session.setSessionActivity(pendingIntent) }
    }

    private fun promoteToForeground(notification: Notification) {
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgType)
        }.onFailure {
            runCatching {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
    }

    private fun refreshPostedNotification(session: MediaSession) {
        val notification = buildNotification(session)
        runCatching { notificationManager?.notify(NOTIFICATION_ID, notification) }
    }

    private fun stopForegroundAndSelf() {
        LocalMusicSessionRegistry.isServiceRunning = false
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = notificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_music_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_music_desc)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(session: MediaSession?): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = LocalMusicSessionRegistry.currentTitle
            .ifBlank { session?.player?.mediaMetadata?.title?.toString().orEmpty() }
            .ifBlank { getString(R.string.app_name) }
        val artist = LocalMusicSessionRegistry.currentArtist
            .ifBlank { session?.player?.mediaMetadata?.artist?.toString().orEmpty() }
            .ifBlank { getString(R.string.notification_music_playing_sub) }
        val playing = LocalMusicSessionRegistry.isPlaying

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_music_notification)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(contentIntent)
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(false)

        if (session != null) {
            builder.addAction(
                android.R.drawable.ic_media_previous,
                getString(R.string.cd_previous_track),
                serviceActionIntent(ACTION_PREVIOUS, REQUEST_PREV),
            )
            builder.addAction(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                getString(if (playing) R.string.cd_pause else R.string.cd_play),
                serviceActionIntent(ACTION_TOGGLE_PLAY_PAUSE, REQUEST_PLAY_PAUSE),
            )
            builder.addAction(
                android.R.drawable.ic_media_next,
                getString(R.string.cd_next_track),
                serviceActionIntent(ACTION_NEXT, REQUEST_NEXT),
            )
        }

        return builder.build()
    }

    private fun serviceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, LocalMusicPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_ID = "drivedeck_local_music"
        const val NOTIFICATION_ID = 4201
        const val ACTION_UPDATE_NOTIFICATION = "com.example.action.LOCAL_MUSIC_UPDATE"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.action.LOCAL_MUSIC_TOGGLE"
        const val ACTION_NEXT = "com.example.action.LOCAL_MUSIC_NEXT"
        const val ACTION_PREVIOUS = "com.example.action.LOCAL_MUSIC_PREV"
        const val ACTION_STOP = "com.example.action.LOCAL_MUSIC_STOP"

        private const val REQUEST_OPEN_APP = 100
        private const val REQUEST_PREV = 101
        private const val REQUEST_PLAY_PAUSE = 102
        private const val REQUEST_NEXT = 103

        fun refreshNotification(context: Context) {
            if (!LocalMusicSessionRegistry.isServiceRunning) return
            val intent = Intent(context, LocalMusicPlaybackService::class.java).apply {
                action = ACTION_UPDATE_NOTIFICATION
            }
            runCatching { context.startService(intent) }
        }
    }
}
