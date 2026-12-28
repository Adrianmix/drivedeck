package com.example.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Build

enum class PowerampAccessStatus {
    NOT_INSTALLED,
    GRANTED,
    PERMISSION_DENIED,
    EMPTY,
    ERROR,
}

data class PowerampProbeResult(
    val installed: Boolean,
    val accessStatus: PowerampAccessStatus,
    val statusLabel: String,
    val queueCount: Int,
    val playlistCount: Int,
    val detail: String = "",
)

/**
 * Integrates with Poweramp's official public Intent & ContentProvider API (`com.maxmpz.audioplayer`)
 * so DriveDeck can read the live queue, playlists, and tracks even when Poweramp doesn't push
 * them into Android's `MediaSession.queue`.
 */
object PowerampApiHelper {
    const val PACKAGE_NAME = "com.maxmpz.audioplayer"
    private const val API_RECEIVER_NAME = "com.maxmpz.audioplayer.player.PowerampAPIReceiver"
    private const val API_ACTIVITY_NAME = "com.maxmpz.audioplayer.player.PowerampAPIActivity"
    private const val PLAYER_SERVICE_NAME = "com.maxmpz.audioplayer.player.PlayerService"

    private const val ACTION_API_COMMAND = "com.maxmpz.audioplayer.API_COMMAND"
    private const val ACTION_ASK_FOR_DATA_PERMISSION = "com.maxmpz.audioplayer.ACTION_ASK_FOR_DATA_PERMISSION"
    private const val EXTRA_COMMAND = "cmd"
    private const val EXTRA_PACKAGE = "package"
    private const val CMD_TOGGLE_PLAY_PAUSE = 1
    private const val CMD_PAUSE = 2
    private const val CMD_RESUME = 3
    private const val CMD_NEXT = 4
    private const val CMD_PREVIOUS = 5
    private const val CMD_OPEN_TO_PLAY = 20

    const val NODE_ROOT = "__poweramp_root__"
    const val NODE_QUEUE = "__poweramp_queue__"
    const val NODE_PLAYLISTS = "__poweramp_playlists__"
    const val NODE_ALL_FILES = "__poweramp_all_files__"
    const val NODE_PLAYLIST_PREFIX = "__poweramp_playlist__:"

    private const val BASE_URI = "content://com.maxmpz.audioplayer.data"
    private val URI_QUEUE: Uri by lazy { Uri.parse("$BASE_URI/queue") }
    private val URI_PLAYLISTS: Uri by lazy { Uri.parse("$BASE_URI/playlists") }
    private val URI_FILES: Uri by lazy { Uri.parse("$BASE_URI/files") }

    private const val MAX_ITEMS = 500

    fun isInstalled(context: Context): Boolean = runCatching {
        context.packageManager.getPackageInfo(PACKAGE_NAME, 0)
        true
    }.getOrDefault(false)

    fun isPowerampPackage(packageName: String): Boolean =
        packageName == PACKAGE_NAME || packageName.startsWith("$PACKAGE_NAME.")

    /**
     * Asks Poweramp to grant DriveDeck read access to `content://com.maxmpz.audioplayer.data`.
     * Sends via explicit API receiver broadcast first, with activity fallback for Android 8+ rules.
     */
    fun requestDataPermission(context: Context): Boolean {
        if (!isInstalled(context)) return false
        val sentBroadcast = runCatching {
            val intent = Intent(ACTION_ASK_FOR_DATA_PERMISSION).apply {
                component = ComponentName(PACKAGE_NAME, API_RECEIVER_NAME)
                putExtra(EXTRA_PACKAGE, context.packageName)
            }
            context.sendBroadcast(intent)
            true
        }.getOrDefault(false)

        val sentActivity = runCatching {
            val intent = Intent(ACTION_ASK_FOR_DATA_PERMISSION).apply {
                component = ComponentName(PACKAGE_NAME, API_ACTIVITY_NAME)
                putExtra(EXTRA_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)

        return sentBroadcast || sentActivity
    }

    fun probe(context: Context): PowerampProbeResult {
        if (!isInstalled(context)) {
            return PowerampProbeResult(
                installed = false,
                accessStatus = PowerampAccessStatus.NOT_INSTALLED,
                statusLabel = "Not installed",
                queueCount = 0,
                playlistCount = 0,
            )
        }
        return try {
            val queueCount = queryCount(context, URI_QUEUE)
            val playlistCount = queryCount(context, URI_PLAYLISTS)
            val status = if (queueCount > 0 || playlistCount > 0) {
                PowerampAccessStatus.GRANTED
            } else {
                PowerampAccessStatus.EMPTY
            }
            PowerampProbeResult(
                installed = true,
                accessStatus = status,
                statusLabel = if (status == PowerampAccessStatus.GRANTED) {
                    "Access granted"
                } else {
                    "Access granted (empty)"
                },
                queueCount = queueCount,
                playlistCount = playlistCount,
            )
        } catch (se: SecurityException) {
            PowerampProbeResult(
                installed = true,
                accessStatus = PowerampAccessStatus.PERMISSION_DENIED,
                statusLabel = "Permission needed",
                queueCount = 0,
                playlistCount = 0,
                detail = se.message ?: "Poweramp denied content provider access",
            )
        } catch (t: Throwable) {
            PowerampProbeResult(
                installed = true,
                accessStatus = PowerampAccessStatus.ERROR,
                statusLabel = "Unavailable",
                queueCount = 0,
                playlistCount = 0,
                detail = t.message ?: t.javaClass.simpleName,
            )
        }
    }

    fun queryQueue(context: Context, activeTitle: String = ""): List<MediaQueueItemState> {
        if (!isInstalled(context)) return emptyList()
        return runCatching {
            val out = ArrayList<MediaQueueItemState>()
            context.contentResolver.query(URI_QUEUE, null, null, null, null)?.use { cursor ->
                val idIdx = findColumnIndex(cursor, listOf("_id", "queue._id", "folder_file_id"))
                val titleIdx = findColumnIndex(cursor, listOf("title_tag", "title", "name"))
                val artistIdx = findColumnIndex(cursor, listOf("artist", "artist_tag", "album", "album_tag"))
                val albumIdx = findColumnIndex(cursor, listOf("album", "album_tag"))
                val pathIdx = findColumnIndex(cursor, listOf("path", "name"))

                var row = 0
                while (cursor.moveToNext() && out.size < MAX_ITEMS) {
                    val rowId = if (idIdx >= 0) cursor.getLong(idIdx) else (row + 1L)
                    val title = cleanTrackTitle(
                        raw = readString(cursor, titleIdx),
                        fallbackPath = readString(cursor, pathIdx),
                    )
                    if (title.isEmpty()) continue
                    val artist = readString(cursor, artistIdx)
                    val album = readString(cursor, albumIdx)
                    val subtitle = when {
                        artist.isNotBlank() && artist != "<unknown>" -> artist
                        album.isNotBlank() && album != "<unknown>" -> album
                        else -> ""
                    }
                    val playUri = "$BASE_URI/queue/$rowId"
                    out.add(
                        MediaQueueItemState(
                            queueId = -(row + 10_000L),
                            title = title,
                            subtitle = subtitle,
                            isActive = activeTitle.isNotBlank() && title.equals(activeTitle, ignoreCase = true),
                            mediaId = playUri,
                            powerampUri = playUri,
                        ),
                    )
                    row++
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    fun queryPlaylists(context: Context): List<MediaBrowserItemState> {
        if (!isInstalled(context)) return emptyList()
        return runCatching {
            val out = ArrayList<MediaBrowserItemState>()
            context.contentResolver.query(URI_PLAYLISTS, null, null, null, null)?.use { cursor ->
                val idIdx = findColumnIndex(cursor, listOf("_id", "playlist_id"))
                val nameIdx = findColumnIndex(cursor, listOf("name", "playlist", "title"))
                val countIdx = findColumnIndex(cursor, listOf("count", "tracks_count", "num_files"))
                while (cursor.moveToNext() && out.size < MAX_ITEMS) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val name = readString(cursor, nameIdx).ifBlank { "Playlist #$id" }
                    val count = if (countIdx >= 0 && !cursor.isNull(countIdx)) {
                        runCatching { cursor.getInt(countIdx) }.getOrNull()
                    } else {
                        null
                    }
                    val subtitle = when {
                        count == 1 -> "1 track"
                        count != null && count >= 0 -> "$count tracks"
                        else -> "Poweramp playlist"
                    }
                    out.add(
                        MediaBrowserItemState(
                            id = "$NODE_PLAYLIST_PREFIX$id",
                            title = name,
                            subtitle = subtitle,
                            isBrowsable = true,
                            isPlayable = false,
                            powerampUri = "$BASE_URI/playlists/$id/files",
                        ),
                    )
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    fun queryPlaylistTracks(
        context: Context,
        playlistId: Long,
        activeTitle: String = "",
    ): List<MediaBrowserItemState> {
        val uri = Uri.parse("$BASE_URI/playlists/$playlistId/files")
        return queryTracksFromUri(context, uri, activeTitle) { rowId ->
            "$BASE_URI/playlists/$playlistId/files/$rowId"
        }
    }

    fun queryAllFiles(context: Context, activeTitle: String = ""): List<MediaBrowserItemState> {
        val uri = URI_FILES.buildUpon().appendQueryParameter("lim", MAX_ITEMS.toString()).build()
        return queryTracksFromUri(context, uri, activeTitle) { rowId ->
            "$BASE_URI/files/$rowId"
        }
    }

    fun buildRootBrowseItems(queueCount: Int, playlistCount: Int): List<MediaBrowserItemState> = listOf(
        MediaBrowserItemState(
            id = NODE_QUEUE,
            title = "Poweramp Queue",
            subtitle = if (queueCount == 1) "1 track queued" else "$queueCount tracks queued",
            isBrowsable = true,
            isPlayable = false,
            powerampUri = "$BASE_URI/queue",
        ),
        MediaBrowserItemState(
            id = NODE_PLAYLISTS,
            title = "Playlists",
            subtitle = if (playlistCount == 1) "1 playlist" else "$playlistCount playlists",
            isBrowsable = true,
            isPlayable = false,
            powerampUri = "$BASE_URI/playlists",
        ),
        MediaBrowserItemState(
            id = NODE_ALL_FILES,
            title = "All Songs",
            subtitle = "Browse up to $MAX_ITEMS library tracks",
            isBrowsable = true,
            isPlayable = false,
            powerampUri = "$BASE_URI/files",
        ),
    )

    fun playUri(context: Context, uriString: String, shuffle: Boolean = false): Boolean {
        if (!isInstalled(context) || uriString.isBlank()) return false
        val parsed = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        val targetUri = if (shuffle) {
            parsed.buildUpon().appendQueryParameter("shf", "1").build()
        } else {
            parsed
        }

        // 1) Explicit API receiver broadcast (works reliably under Android 8+ background restrictions)
        val broadcastOk = runCatching {
            val intent = Intent(ACTION_API_COMMAND).apply {
                component = ComponentName(PACKAGE_NAME, API_RECEIVER_NAME)
                putExtra(EXTRA_COMMAND, CMD_OPEN_TO_PLAY)
                putExtra("shf", shuffle)
                data = targetUri
                addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES or Intent.FLAG_RECEIVER_FOREGROUND)
            }
            context.sendBroadcast(intent)
            true
        }.getOrDefault(false)

        // 2) Direct PlayerService call (handles Poweramp builds expecting service intent with data URI)
        val serviceOk = runCatching {
            val intent = Intent(ACTION_API_COMMAND).apply {
                component = ComponentName(PACKAGE_NAME, PLAYER_SERVICE_NAME)
                putExtra(EXTRA_COMMAND, CMD_OPEN_TO_PLAY)
                putExtra("shf", shuffle)
                data = targetUri
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            true
        }.getOrDefault(false)

        if (broadcastOk || serviceOk) return true

        // 3) Fallback ACTION_VIEW directly targeting Poweramp
        return runCatching {
            val viewIntent = Intent(Intent.ACTION_VIEW, targetUri).apply {
                setPackage(PACKAGE_NAME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
            true
        }.getOrDefault(false)
    }

    fun sendTransportCommand(
        context: Context,
        keyCode: Int,
        wakeServiceIfStopped: Boolean = false,
    ): Boolean {
        if (!isInstalled(context)) return false
        val cmd = when (keyCode) {
            android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> CMD_RESUME
            android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> CMD_PAUSE
            android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> CMD_TOGGLE_PLAY_PAUSE
            android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> CMD_NEXT
            android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS -> CMD_PREVIOUS
            else -> return false
        }
        val broadcastOk = runCatching {
            val intent = Intent(ACTION_API_COMMAND).apply {
                component = ComponentName(PACKAGE_NAME, API_RECEIVER_NAME)
                putExtra(EXTRA_COMMAND, cmd)
                addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES or Intent.FLAG_RECEIVER_FOREGROUND)
            }
            context.sendBroadcast(intent)
            true
        }.getOrDefault(false)

        val shouldWakeService = wakeServiceIfStopped &&
            (cmd == CMD_RESUME || cmd == CMD_TOGGLE_PLAY_PAUSE)
        val serviceOk = if (shouldWakeService) {
            runCatching {
                val serviceIntent = Intent(ACTION_API_COMMAND).apply {
                    component = ComponentName(PACKAGE_NAME, PLAYER_SERVICE_NAME)
                    putExtra(EXTRA_COMMAND, cmd)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
                true
            }.getOrDefault(false)
        } else {
            false
        }
        return broadcastOk || serviceOk
    }

    private fun queryTracksFromUri(
        context: Context,
        uri: Uri,
        activeTitle: String,
        buildPlayUri: (Long) -> String,
    ): List<MediaBrowserItemState> {
        if (!isInstalled(context)) return emptyList()
        return runCatching {
            val out = ArrayList<MediaBrowserItemState>()
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idIdx = findColumnIndex(cursor, listOf("_id", "playlist_entries._id", "queue._id", "folder_file_id"))
                val titleIdx = findColumnIndex(cursor, listOf("title_tag", "title", "name"))
                val artistIdx = findColumnIndex(cursor, listOf("artist", "artist_tag", "album", "album_tag"))
                val albumIdx = findColumnIndex(cursor, listOf("album", "album_tag"))
                val pathIdx = findColumnIndex(cursor, listOf("path", "name"))

                var row = 0
                while (cursor.moveToNext() && out.size < MAX_ITEMS) {
                    val rowId = if (idIdx >= 0) cursor.getLong(idIdx) else (row + 1L)
                    val title = cleanTrackTitle(
                        raw = readString(cursor, titleIdx),
                        fallbackPath = readString(cursor, pathIdx),
                    )
                    if (title.isEmpty()) continue
                    val artist = readString(cursor, artistIdx)
                    val album = readString(cursor, albumIdx)
                    val subtitle = when {
                        artist.isNotBlank() && artist != "<unknown>" -> artist
                        album.isNotBlank() && album != "<unknown>" -> album
                        else -> ""
                    }
                    val playUri = buildPlayUri(rowId)
                    out.add(
                        MediaBrowserItemState(
                            id = playUri,
                            title = title,
                            subtitle = subtitle,
                            isBrowsable = false,
                            isPlayable = true,
                            queueId = -(row + 20_000L),
                            isActive = activeTitle.isNotBlank() && title.equals(activeTitle, ignoreCase = true),
                            powerampUri = playUri,
                        ),
                    )
                    row++
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun queryCount(context: Context, uri: Uri): Int =
        context.contentResolver.query(uri, arrayOf("_id"), null, null, null)?.use { it.count } ?: 0

    private fun findColumnIndex(cursor: Cursor, candidates: List<String>): Int {
        for (name in candidates) {
            val idx = cursor.getColumnIndex(name)
            if (idx >= 0) return idx
        }
        return -1
    }

    private fun readString(cursor: Cursor, idx: Int): String {
        if (idx < 0 || cursor.isNull(idx)) return ""
        return runCatching { cursor.getString(idx)?.trim().orEmpty() }.getOrDefault("")
    }

    internal fun cleanTrackTitle(raw: String, fallbackPath: String): String {
        val cleaned = raw.trim()
        if (cleaned.isNotEmpty() && cleaned != "<unknown>") return cleaned
        val fileName = fallbackPath.trim().substringAfterLast('/').substringAfterLast('\\')
        if (fileName.isBlank()) return ""
        return fileName.substringBeforeLast('.', fileName).trim()
    }
}
