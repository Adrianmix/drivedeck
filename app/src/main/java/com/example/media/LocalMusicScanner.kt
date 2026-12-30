package com.example.media

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.system.DevicePerformance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class RemovableVolumeInfo(
    val label: String,
    val uuid: String = "",
    val directoryPath: String = "",
    val mediaStoreVolumeName: String = "",
)

data class LocalLibraryScanResult(
    val tracks: List<LocalTrack>,
    val grouped: GroupedLocalLibrary,
    val hasAudioPermission: Boolean,
    val customFolderName: String,
    val errorMessage: String = "",
    val isUsbConnected: Boolean = false,
    val usbDeviceLabel: String = "",
    val usbTrackCount: Int = 0,
)

data class DecodedArtworkResult(
    val bitmap: Bitmap?,
    val accentColorArgb: Int?,
)

class LocalMusicScanner(context: Context) {

    private val appContext = context.applicationContext
    private val maxArtworkPx = if (DevicePerformance.isLowRamDevice(appContext)) 220 else 384

    fun hasAudioPermission(): Boolean {
        val permission = requiredAudioPermission()
        return ContextCompat.checkSelfPermission(appContext, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun getConnectedRemovableVolumes(): List<RemovableVolumeInfo> {
        val storageManager = appContext.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
            ?: return emptyList()
        return runCatching {
            storageManager.storageVolumes.mapNotNull { volume ->
                if (!volume.isRemovable || volume.state != Environment.MEDIA_MOUNTED) {
                    return@mapNotNull null
                }
                val uuid = volume.uuid.orEmpty().trim()
                val dirPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    volume.directory?.absolutePath.orEmpty()
                } else {
                    if (uuid.isNotBlank()) "/storage/$uuid" else ""
                }
                val label = runCatching { volume.getDescription(appContext) }.getOrNull()
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: uuid.takeIf { it.isNotEmpty() }
                    ?: "USB"
                val msVolume = uuid.lowercase(Locale.US)
                RemovableVolumeInfo(
                    label = label,
                    uuid = uuid,
                    directoryPath = dirPath,
                    mediaStoreVolumeName = msVolume,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun detectUsbStorage(): Pair<Boolean, String> {
        val volumes = getConnectedRemovableVolumes()
        if (volumes.isEmpty()) return false to ""
        return true to volumes.first().label
    }

    suspend fun scan(customFolderUriString: String): LocalLibraryScanResult =
        withContext(Dispatchers.IO) {
            val hasPermission = hasAudioPermission()
            val removableVolumes = getConnectedRemovableVolumes()
            val usbConnected = removableVolumes.isNotEmpty()
            val usbLabel = removableVolumes.firstOrNull()?.label.orEmpty()
            val combined = LinkedHashMap<String, LocalTrack>()
            val errors = mutableListOf<String>()

            if (hasPermission) {
                runCatching { scanMediaStore(removableVolumes) }
                    .onSuccess { list ->
                        for (track in list) {
                            combined[trackDedupeKey(track)] = track
                        }
                    }
                    .onFailure { err ->
                        errors.add(err.localizedMessage ?: "Media scan failed")
                    }

                // Some car head units mount USB drives without indexing them in MediaStore.
                if (removableVolumes.isNotEmpty()) {
                    runCatching { scanReadableRemovableDirectories(removableVolumes) }
                        .onSuccess { list ->
                            for (track in list) {
                                combined.putIfAbsent(trackDedupeKey(track), track)
                            }
                        }
                }
            }

            var folderDisplayName = ""
            if (customFolderUriString.isNotBlank()) {
                runCatching {
                    val treeUri = Uri.parse(customFolderUriString)
                    folderDisplayName = resolveTreeDisplayName(treeUri)
                    scanCustomFolderTree(treeUri, folderDisplayName, removableVolumes)
                }.onSuccess { list ->
                    for (track in list) {
                        combined.putIfAbsent(trackDedupeKey(track), track)
                    }
                }.onFailure { err ->
                    errors.add(err.localizedMessage ?: "Folder scan failed")
                }
            }

            val tracks = combined.values
                .sortedWith(compareBy<LocalTrack> { it.title.lowercase() }.thenBy { it.artist.lowercase() })
            val usbCount = tracks.count { it.isRemovableUsb }

            LocalLibraryScanResult(
                tracks = tracks,
                grouped = LocalMusicConstants.groupLocalLibrary(tracks),
                hasAudioPermission = hasPermission,
                customFolderName = folderDisplayName,
                errorMessage = if (tracks.isEmpty()) errors.firstOrNull().orEmpty() else "",
                isUsbConnected = usbConnected,
                usbDeviceLabel = usbLabel,
                usbTrackCount = usbCount,
            )
        }

    suspend fun loadArtwork(track: LocalTrack): DecodedArtworkResult =
        withContext(Dispatchers.IO) {
            var decoded: Bitmap? = null

            // 1. Try MediaStore album art URI first (fast and cached by system).
            if (!track.albumArtUriString.isNullOrBlank()) {
                decoded = runCatching {
                    decodeScaledUri(Uri.parse(track.albumArtUriString), maxArtworkPx)
                }.getOrNull()
            }

            // 2. Fallback to embedded cover art inside the audio file (works for SAF folders too).
            if (decoded == null) {
                decoded = runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(appContext, Uri.parse(track.uriString))
                        val bytes = retriever.embeddedPicture ?: return@runCatching null
                        decodeScaledBytes(bytes, maxArtworkPx)
                    } finally {
                        runCatching { retriever.release() }
                    }
                }.getOrNull()
            }

            val accent = decoded?.let { extractAccentColor(it) }
            DecodedArtworkResult(bitmap = decoded, accentColorArgb = accent)
        }

    fun resolveTreeDisplayName(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        if (!docId.isNullOrBlank()) {
            val cleaned = docId.substringAfter(':').trim('/')
            if (cleaned.isNotEmpty()) {
                return cleaned.substringAfterLast('/')
            }
            if (docId.startsWith("primary", ignoreCase = true)) {
                return "Internal Storage"
            }
        }
        return treeUri.lastPathSegment?.substringAfter(':')?.substringAfterLast('/').orEmpty()
            .ifEmpty { "Selected Folder" }
    }

    private fun scanMediaStore(removableVolumes: List<RemovableVolumeInfo>): List<LocalTrack> {
        val resolver = appContext.contentResolver
        val result = mutableListOf<LocalTrack>()
        val removableHints = removableVolumes.flatMap { listOf(it.uuid, it.directoryPath) }.filter { it.isNotBlank() }
        val removableByVolume = removableVolumes
            .filter { it.mediaStoreVolumeName.isNotBlank() }
            .associateBy { it.mediaStoreVolumeName.lowercase(Locale.US) }

        val targetVolumes: List<Pair<String, Uri>> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val names = runCatching { MediaStore.getExternalVolumeNames(appContext) }
                .getOrDefault(setOf(MediaStore.VOLUME_EXTERNAL_PRIMARY))
                .ifEmpty { setOf(MediaStore.VOLUME_EXTERNAL_PRIMARY) }
            names.map { name -> name to MediaStore.Audio.Media.getContentUri(name) }
        } else {
            listOf("external" to MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                add(MediaStore.Audio.Media.VOLUME_NAME)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(LocalMusicConstants.MIN_TRACK_DURATION_MS.toString())
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        for ((volumeName, collectionUri) in targetVolumes) {
            runCatching {
                resolver.query(
                    collectionUri,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder,
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val durationIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                    val dateAddedIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                    val trackIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                    val displayNameIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                    val pathIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                    } else {
                        @Suppress("DEPRECATION")
                        cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                    }
                    val volIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.VOLUME_NAME)
                    } else {
                        -1
                    }

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idIdx)
                        val durationMs = cursor.getLong(durationIdx).coerceAtLeast(0L)
                        val displayName = cursor.getString(displayNameIdx).orEmpty()
                        val rawTitle = cursor.getString(titleIdx).orEmpty().trim()
                        val title = rawTitle.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) }
                            ?: LocalMusicConstants.extractTitleFromFilename(displayName.ifEmpty { "Track $id" })
                        val rawArtist = cursor.getString(artistIdx).orEmpty().trim()
                        val artist = rawArtist.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) }
                            ?: "Unknown Artist"
                        val rawAlbum = cursor.getString(albumIdx).orEmpty().trim()
                        val album = rawAlbum.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) }
                            ?: "Unknown Album"
                        val albumId = cursor.getLong(albumIdIdx)
                        val rawPath = if (pathIdx >= 0) cursor.getString(pathIdx).orEmpty() else ""
                        val rowVolume = if (volIdx >= 0) {
                            cursor.getString(volIdx).orEmpty().lowercase(Locale.US)
                        } else {
                            volumeName.lowercase(Locale.US)
                        }
                        val isSecondaryVolume = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            rowVolume.isNotBlank() &&
                            rowVolume != MediaStore.VOLUME_EXTERNAL_PRIMARY
                        val matchedVolume = removableByVolume[rowVolume]
                        val isUsb = isSecondaryVolume ||
                            matchedVolume != null ||
                            LocalMusicConstants.looksLikeRemovableUsbPath(rawPath, removableHints)
                        val volLabel = when {
                            matchedVolume != null -> matchedVolume.label
                            isUsb -> removableVolumes.firstOrNull()?.label ?: "USB"
                            else -> ""
                        }
                        val folderPath = normalizeFolderPath(rawPath)
                        val folderName = folderPath.trimEnd('/').substringAfterLast('/').ifEmpty {
                            if (isUsb) volLabel.ifEmpty { "USB" } else "Music"
                        }
                        val contentUri = ContentUris.withAppendedId(collectionUri, id)
                        val albumArtUri = if (albumId > 0L) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isSecondaryVolume) {
                                ContentUris.withAppendedId(
                                    Uri.parse("content://media/$rowVolume/audio/albumart"),
                                    albumId,
                                ).toString()
                            } else {
                                ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId).toString()
                            }
                        } else {
                            null
                        }
                        val rawTrackNum = cursor.getInt(trackIdx)
                        val normalizedTrackNum = if (rawTrackNum >= 1000) rawTrackNum % 1000 else rawTrackNum

                        result.add(
                            LocalTrack(
                                id = "ms:$rowVolume:$id",
                                uriString = contentUri.toString(),
                                title = title,
                                artist = artist,
                                album = album,
                                folderPath = folderPath,
                                folderName = folderName,
                                durationMs = durationMs,
                                albumArtUriString = albumArtUri,
                                sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L),
                                dateAddedSec = cursor.getLong(dateAddedIdx).coerceAtLeast(0L),
                                trackNumber = normalizedTrackNum.coerceAtLeast(0),
                                isFromCustomFolder = false,
                                isRemovableUsb = isUsb,
                                storageVolumeLabel = volLabel,
                            ),
                        )
                    }
                }
            }
        }

        return result
    }

    private fun scanReadableRemovableDirectories(volumes: List<RemovableVolumeInfo>): List<LocalTrack> {
        val result = mutableListOf<LocalTrack>()
        data class DirNode(val file: File, val depth: Int, val volumeLabel: String)

        val queue = ArrayDeque<DirNode>()
        for (volume in volumes) {
            if (volume.directoryPath.isBlank()) continue
            val root = File(volume.directoryPath)
            if (root.exists() && root.isDirectory && root.canRead()) {
                queue.add(DirNode(root, 0, volume.label))
            }
        }

        while (queue.isNotEmpty() && result.size < LocalMusicConstants.MAX_CUSTOM_FOLDER_TRACKS) {
            val node = queue.removeFirst()
            val children = runCatching { node.file.listFiles() }.getOrNull() ?: continue
            for (child in children) {
                if (result.size >= LocalMusicConstants.MAX_CUSTOM_FOLDER_TRACKS) break
                val name = child.name
                if (name.startsWith(".")) continue
                if (child.isDirectory) {
                    if (node.depth < LocalMusicConstants.MAX_CUSTOM_FOLDER_DEPTH && child.canRead()) {
                        queue.add(DirNode(child, node.depth + 1, node.volumeLabel))
                    }
                } else if (child.isFile && isAudioFile(name, "")) {
                    val parent = child.parentFile
                    val folderName = parent?.name?.ifEmpty { node.volumeLabel } ?: node.volumeLabel
                    result.add(
                        LocalTrack(
                            id = "usb:${child.absolutePath.hashCode()}",
                            uriString = Uri.fromFile(child).toString(),
                            title = LocalMusicConstants.extractTitleFromFilename(name),
                            artist = "Unknown Artist",
                            album = folderName.ifEmpty { "USB" },
                            folderPath = parent?.absolutePath ?: node.volumeLabel,
                            folderName = folderName.ifEmpty { "USB" },
                            durationMs = 0L,
                            albumArtUriString = null,
                            sizeBytes = child.length().coerceAtLeast(0L),
                            dateAddedSec = (child.lastModified() / 1000L).coerceAtLeast(0L),
                            isFromCustomFolder = false,
                            isRemovableUsb = true,
                            storageVolumeLabel = node.volumeLabel,
                        ),
                    )
                }
            }
        }
        return result
    }

    private fun scanCustomFolderTree(
        treeUri: Uri,
        rootFolderName: String,
        removableVolumes: List<RemovableVolumeInfo>,
    ): List<LocalTrack> {
        val resolver = appContext.contentResolver
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val volumePrefix = rootDocId.substringBefore(':', "")
        val matchedRemovable = removableVolumes.firstOrNull {
            it.uuid.isNotBlank() && it.uuid.equals(volumePrefix, ignoreCase = true)
        }
        val isRemovableTree = matchedRemovable != null ||
            (volumePrefix.isNotBlank() &&
                !volumePrefix.equals("primary", ignoreCase = true) &&
                !volumePrefix.equals("home", ignoreCase = true) &&
                !volumePrefix.equals("raw", ignoreCase = true))
        val removableLabel = matchedRemovable?.label ?: if (isRemovableTree) volumePrefix else ""
        val result = mutableListOf<LocalTrack>()

        val childrenProjection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )

        data class DirEntry(val docId: String, val pathLabel: String, val folderName: String, val depth: Int)

        val queue = ArrayDeque<DirEntry>()
        queue.add(DirEntry(rootDocId, rootFolderName, rootFolderName, 0))

        while (queue.isNotEmpty() && result.size < LocalMusicConstants.MAX_CUSTOM_FOLDER_TRACKS) {
            val current = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, current.docId)
            runCatching {
                resolver.query(childrenUri, childrenProjection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext() && result.size < LocalMusicConstants.MAX_CUSTOM_FOLDER_TRACKS) {
                        val docId = cursor.getString(idIdx) ?: continue
                        val name = cursor.getString(nameIdx).orEmpty()
                        val mime = cursor.getString(mimeIdx).orEmpty()

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (current.depth < LocalMusicConstants.MAX_CUSTOM_FOLDER_DEPTH) {
                                queue.add(
                                    DirEntry(
                                        docId = docId,
                                        pathLabel = "${current.pathLabel}/$name",
                                        folderName = name.ifEmpty { current.folderName },
                                        depth = current.depth + 1,
                                    ),
                                )
                            }
                            continue
                        }

                        if (!isAudioFile(name, mime)) continue
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                        val modifiedSec = cursor.getLong(modIdx).coerceAtLeast(0L) / 1000L

                        result.add(
                            LocalTrack(
                                id = "saf:${docId.hashCode()}",
                                uriString = docUri.toString(),
                                title = LocalMusicConstants.extractTitleFromFilename(name.ifEmpty { "Audio Track" }),
                                artist = "Unknown Artist",
                                album = current.folderName.ifEmpty { "Folder" },
                                folderPath = current.pathLabel,
                                folderName = current.folderName.ifEmpty { "Folder" },
                                durationMs = 0L,
                                albumArtUriString = null,
                                sizeBytes = size,
                                dateAddedSec = modifiedSec,
                                isFromCustomFolder = true,
                                isRemovableUsb = isRemovableTree,
                                storageVolumeLabel = removableLabel,
                            ),
                        )
                    }
                }
            }
        }

        return result
    }

    private fun normalizeFolderPath(rawPath: String): String {
        if (rawPath.isBlank()) return "Music/"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            rawPath.trim('/').ifEmpty { "Music" }
        } else {
            File(rawPath).parent?.trim('/').orEmpty().ifEmpty { "Music" }
        }
    }

    private fun isAudioFile(name: String, mime: String): Boolean {
        if (mime.startsWith("audio/", ignoreCase = true)) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in SUPPORTED_AUDIO_EXTENSIONS
    }

    private fun trackDedupeKey(track: LocalTrack): String {
        return if (track.sizeBytes > 0L) {
            "${track.title.lowercase()}|${track.sizeBytes}"
        } else {
            track.uriString
        }
    }

    private fun decodeScaledUri(uri: Uri, targetMaxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetMaxPx)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return appContext.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        }
    }

    private fun decodeScaledBytes(bytes: ByteArray, targetMaxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetMaxPx)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxPx: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(width, height)
        while ((largest / inSampleSize) > maxPx) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun extractAccentColor(bitmap: Bitmap): Int? {
        return runCatching {
            val scaled = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
            val hsv = FloatArray(3)
            var bestColor: Int? = null
            var bestScore = -1f
            for (y in 0 until scaled.height) {
                for (x in 0 until scaled.width) {
                    val px = scaled.getPixel(x, y)
                    Color.colorToHSV(px, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (value < 0.2f || value > 0.95f) continue
                    val score = sat * 0.7f + value * 0.3f
                    if (score > bestScore && sat > 0.22f) {
                        bestScore = score
                        bestColor = px
                    }
                }
            }
            if (scaled !== bitmap) scaled.recycle()
            bestColor
        }.getOrNull()
    }

    companion object {
        private val ALBUM_ART_BASE_URI: Uri = Uri.parse("content://media/external/audio/albumart")
        private val SUPPORTED_AUDIO_EXTENSIONS = setOf(
            "mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "wma", "amr", "3gp", "webm",
        )

        fun requiredAudioPermission(): String =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
    }
}
