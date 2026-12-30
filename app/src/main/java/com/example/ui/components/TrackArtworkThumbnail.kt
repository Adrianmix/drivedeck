package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.system.DevicePerformance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * Lightweight, memory-bounded async thumbnail cache for local and playlist album art.
 * Keeps decoding off the main thread with a small concurrency cap so scrolling stays
 * smooth on 1–2 GB RAM car head units.
 */
object TrackArtworkCache {
    private const val THUMB_MAX_PX = 96
    private const val STANDARD_CACHE_SIZE = 120
    private const val LOW_RAM_CACHE_SIZE = 56
    private val decodeSemaphore = Semaphore(3)

    @Volatile
    private var cache: LruCache<String, ImageBitmap>? = null
    private val missingKeys = LinkedHashSet<String>()

    private fun getCache(context: Context): LruCache<String, ImageBitmap> {
        cache?.let { return it }
        return synchronized(this) {
            cache ?: run {
                val limit = if (DevicePerformance.isLowRamDevice(context.applicationContext)) {
                    LOW_RAM_CACHE_SIZE
                } else {
                    STANDARD_CACHE_SIZE
                }
                LruCache<String, ImageBitmap>(limit).also { cache = it }
            }
        }
    }

    fun getCached(context: Context, key: String): ImageBitmap? {
        if (key.isBlank()) return null
        return synchronized(this) { getCache(context).get(key) }
    }

    fun isKnownMissing(key: String): Boolean {
        if (key.isBlank()) return true
        return synchronized(this) { missingKeys.contains(key) }
    }

    suspend fun load(
        context: Context,
        albumArtUriString: String?,
        trackUriString: String?,
    ): ImageBitmap? {
        val key = buildKey(albumArtUriString, trackUriString)
        if (key.isBlank()) return null
        getCached(context, key)?.let { return it }
        if (isKnownMissing(key)) return null

        val appCtx = context.applicationContext
        return withContext(Dispatchers.IO) {
            decodeSemaphore.withPermit {
                getCached(appCtx, key)?.let { return@withPermit it }
                if (isKnownMissing(key)) return@withPermit null

                var bitmap: Bitmap? = null
                if (!albumArtUriString.isNullOrBlank()) {
                    bitmap = runCatching {
                        decodeSampledUri(appCtx, Uri.parse(albumArtUriString), THUMB_MAX_PX)
                    }.getOrNull()
                }
                if (bitmap == null && !trackUriString.isNullOrBlank()) {
                    bitmap = runCatching {
                        val retriever = MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(appCtx, Uri.parse(trackUriString))
                            val bytes = retriever.embeddedPicture ?: return@runCatching null
                            decodeSampledBytes(bytes, THUMB_MAX_PX)
                        } finally {
                            runCatching { retriever.release() }
                        }
                    }.getOrNull()
                }

                val imageBitmap = bitmap?.asImageBitmap()
                synchronized(TrackArtworkCache) {
                    if (imageBitmap != null) {
                        getCache(appCtx).put(key, imageBitmap)
                        missingKeys.remove(key)
                    } else {
                        if (missingKeys.size > 400) {
                            val first = missingKeys.firstOrNull()
                            if (first != null) missingKeys.remove(first)
                        }
                        missingKeys.add(key)
                    }
                }
                imageBitmap
            }
        }
    }

    fun buildKey(albumArtUriString: String?, trackUriString: String?): String =
        albumArtUriString?.takeIf { it.isNotBlank() }
            ?: trackUriString?.takeIf { it.isNotBlank() }
            ?: ""

    fun clear() {
        synchronized(this) {
            cache?.evictAll()
            missingKeys.clear()
        }
    }

    private fun decodeSampledUri(context: Context, uri: Uri, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxPx)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }

    private fun decodeSampledBytes(bytes: ByteArray, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxPx)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun sampleSize(width: Int, height: Int, maxPx: Int): Int {
        var sample = 1
        val largest = maxOf(width, height)
        while ((largest / sample) > maxPx) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }
}

@Composable
fun TrackArtworkThumbnail(
    albumArtUriString: String?,
    trackUriString: String? = null,
    contentDescription: String? = null,
    size: Dp = 40.dp,
    cornerRadius: Dp = 10.dp,
    fallbackIcon: ImageVector = Icons.Rounded.MusicNote,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    activeTint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cacheKey = remember(albumArtUriString, trackUriString) {
        TrackArtworkCache.buildKey(albumArtUriString, trackUriString)
    }
    var bitmap by remember(cacheKey) {
        mutableStateOf(TrackArtworkCache.getCached(context, cacheKey))
    }

    LaunchedEffect(cacheKey) {
        if (cacheKey.isNotBlank() && bitmap == null && !TrackArtworkCache.isKnownMissing(cacheKey)) {
            bitmap = TrackArtworkCache.load(context, albumArtUriString, trackUriString)
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                if (isActive) activeTint.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (isPlaying || isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.48f),
                    )
                }
            }
        } else {
            Icon(
                imageVector = when {
                    isPlaying -> Icons.Rounded.GraphicEq
                    isActive -> Icons.Rounded.PlayArrow
                    else -> fallbackIcon
                },
                contentDescription = null,
                tint = if (isActive || isPlaying) activeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}
