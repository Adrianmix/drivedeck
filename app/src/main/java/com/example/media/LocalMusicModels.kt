package com.example.media

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

enum class LocalLibraryTab {
    SONGS,
    ALBUMS,
    ARTISTS,
    FOLDERS,
    QUEUE,
}

@Immutable
data class LocalTrack(
    val id: String,
    val uriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val folderPath: String,
    val folderName: String,
    val durationMs: Long,
    val albumArtUriString: String? = null,
    val sizeBytes: Long = 0L,
    val dateAddedSec: Long = 0L,
    val trackNumber: Int = 0,
    val isFromCustomFolder: Boolean = false,
    val isRemovableUsb: Boolean = false,
    val storageVolumeLabel: String = "",
)

@Immutable
data class LocalAlbum(
    val key: String,
    val name: String,
    val artist: String,
    val trackCount: Int,
    val albumArtUriString: String? = null,
    val tracks: List<LocalTrack>,
)

@Immutable
data class LocalArtist(
    val key: String,
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val tracks: List<LocalTrack>,
)

@Immutable
data class LocalFolder(
    val path: String,
    val name: String,
    val trackCount: Int,
    val tracks: List<LocalTrack>,
)

@Immutable
data class LocalLibraryState(
    val tracks: List<LocalTrack> = emptyList(),
    val albums: List<LocalAlbum> = emptyList(),
    val artists: List<LocalArtist> = emptyList(),
    val folders: List<LocalFolder> = emptyList(),
    val isScanning: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val customFolderUri: String = "",
    val customFolderName: String = "",
    val lastScanMs: Long = 0L,
    val errorMessage: String = "",
    val isUsbConnected: Boolean = false,
    val usbDeviceLabel: String = "",
    val isUsbOnlyMode: Boolean = false,
    val usbTrackCount: Int = 0,
)

@Immutable
data class LocalMusicPlaybackState(
    val hasLoadedTrack: Boolean = false,
    val queue: List<LocalTrack> = emptyList(),
    val currentIndex: Int = -1,
    val currentTrack: LocalTrack? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.NONE,
    val albumArt: ImageBitmap? = null,
    val artAccentColorArgb: Int? = null,
    val audioSessionId: Int = 0,
    val canSeek: Boolean = true,
)

data class GroupedLocalLibrary(
    val albums: List<LocalAlbum>,
    val artists: List<LocalArtist>,
    val folders: List<LocalFolder>,
)

object LocalMusicConstants {
    const val LOCAL_SOURCE_PACKAGE = "com.example.localmusic"
    const val LOCAL_SOURCE_APP_NAME = "DriveDeck Music"
    const val MIN_TRACK_DURATION_MS = 5_000L
    const val MAX_CUSTOM_FOLDER_TRACKS = 1_500
    const val MAX_CUSTOM_FOLDER_DEPTH = 4
    val CROSSFADE_OPTIONS_SECONDS: List<Int> = listOf(0, 2, 4, 6)

    fun normalizeCrossfadeSeconds(seconds: Int): Int =
        when {
            seconds <= 0 -> 0
            seconds <= 2 -> 2
            seconds <= 4 -> 4
            else -> 6
        }

    fun groupLocalLibrary(tracks: List<LocalTrack>): GroupedLocalLibrary {
        if (tracks.isEmpty()) {
            return GroupedLocalLibrary(emptyList(), emptyList(), emptyList())
        }

        val albums = tracks
            .groupBy { it.album.trim().ifEmpty { "Unknown Album" }.lowercase() }
            .map { (key, list) ->
                val sorted = list.sortedWith(compareBy<LocalTrack> { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }.thenBy { it.title.lowercase() })
                val first = sorted.first()
                LocalAlbum(
                    key = key,
                    name = first.album.trim().ifEmpty { "Unknown Album" },
                    artist = sorted.map { it.artist.trim() }.filter { it.isNotEmpty() }.distinct().let { artists ->
                        when {
                            artists.isEmpty() -> "Unknown Artist"
                            artists.size == 1 -> artists.first()
                            else -> "Various Artists"
                        }
                    },
                    trackCount = sorted.size,
                    albumArtUriString = sorted.firstNotNullOfOrNull { it.albumArtUriString },
                    tracks = sorted,
                )
            }
            .sortedBy { it.name.lowercase() }

        val artists = tracks
            .groupBy { it.artist.trim().ifEmpty { "Unknown Artist" }.lowercase() }
            .map { (key, list) ->
                val sorted = list.sortedWith(compareBy<LocalTrack> { it.album.lowercase() }.thenBy { it.title.lowercase() })
                val albumCount = sorted.map { it.album.trim().ifEmpty { "Unknown Album" }.lowercase() }.distinct().size
                LocalArtist(
                    key = key,
                    name = sorted.first().artist.trim().ifEmpty { "Unknown Artist" },
                    trackCount = sorted.size,
                    albumCount = albumCount,
                    tracks = sorted,
                )
            }
            .sortedBy { it.name.lowercase() }

        val folders = tracks
            .groupBy { it.folderPath.trim().ifEmpty { "/" } }
            .map { (path, list) ->
                val sorted = list.sortedBy { it.title.lowercase() }
                LocalFolder(
                    path = path,
                    name = sorted.first().folderName.trim().ifEmpty { path.trimEnd('/').substringAfterLast('/').ifEmpty { "Music" } },
                    trackCount = sorted.size,
                    tracks = sorted,
                )
            }
            .sortedBy { it.name.lowercase() }

        return GroupedLocalLibrary(
            albums = albums,
            artists = artists,
            folders = folders,
        )
    }

    fun filterTracks(tracks: List<LocalTrack>, query: String): List<LocalTrack> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return tracks
        return tracks.filter { track ->
            track.title.lowercase().contains(q) ||
                track.artist.lowercase().contains(q) ||
                track.album.lowercase().contains(q) ||
                track.folderName.lowercase().contains(q)
        }
    }

    fun filterUsbTracks(tracks: List<LocalTrack>): List<LocalTrack> =
        tracks.filter { it.isRemovableUsb }

    fun looksLikeRemovableUsbPath(rawPath: String, removableHints: Collection<String> = emptyList()): Boolean {
        if (rawPath.isBlank()) return false
        val normalized = rawPath.lowercase()
        if (removableHints.any { hint ->
                hint.isNotBlank() && normalized.contains(hint.lowercase())
            }
        ) {
            return true
        }
        return normalized.contains("/mnt/media_rw/") ||
            normalized.contains("/mnt/usb") ||
            normalized.contains("/storage/usb") ||
            normalized.contains("/udisk") ||
            normalized.contains("usb_storage")
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }

    /**
     * Smooth equal-power-like curve (cosine S-curve) for pleasant audio fades and crossfades.
     */
    fun fadeCurve(progress: Float): Float {
        val clamped = progress.coerceIn(0f, 1f)
        return (0.5 - 0.5 * kotlin.math.cos(clamped * Math.PI)).toFloat().coerceIn(0f, 1f)
    }

    fun extractTitleFromFilename(filename: String): String {
        val withoutExt = filename.substringBeforeLast('.')
        return withoutExt.replace('_', ' ').trim().ifEmpty { filename }
    }
}
