package com.example.media

import android.content.Context
import org.json.JSONArray

/**
 * Lightweight SharedPreferences store that remembers the built-in music player's last track,
 * queue ordering, playback position, shuffle, and repeat mode across launcher panel switches,
 * Activity recreations, and full car power-off/reboot cycles.
 */
class LocalMusicPlaybackStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): SavedLocalPlaybackState? {
        val trackId = prefs.getString(KEY_TRACK_ID, "").orEmpty()
        val trackUri = prefs.getString(KEY_TRACK_URI, "").orEmpty()
        val hasQueue = prefs.contains(KEY_QUEUE_IDS)
        if (trackId.isBlank() && trackUri.isBlank() && !hasQueue) return null

        val positionMs = prefs.getLong(KEY_POSITION_MS, 0L).coerceAtLeast(0L)
        val shuffle = prefs.getBoolean(KEY_SHUFFLE, false)
        val repeatRaw = prefs.getString(KEY_REPEAT_MODE, RepeatModeState.NONE.name).orEmpty()
        val repeat = RepeatModeState.entries.firstOrNull { it.name == repeatRaw } ?: RepeatModeState.NONE
        val queueIds = decodeQueueIds(prefs.getString(KEY_QUEUE_IDS, "").orEmpty())

        return SavedLocalPlaybackState(
            trackId = trackId,
            trackUri = trackUri,
            positionMs = positionMs,
            isShuffleEnabled = shuffle,
            repeatMode = repeat,
            queueTrackIds = queueIds,
        )
    }

    fun save(state: SavedLocalPlaybackState) {
        val trimmedQueue = if (state.queueTrackIds.size > MAX_PERSISTED_QUEUE_IDS) {
            state.queueTrackIds.take(MAX_PERSISTED_QUEUE_IDS)
        } else {
            state.queueTrackIds
        }
        prefs.edit()
            .putString(KEY_TRACK_ID, state.trackId)
            .putString(KEY_TRACK_URI, state.trackUri)
            .putLong(KEY_POSITION_MS, state.positionMs.coerceAtLeast(0L))
            .putBoolean(KEY_SHUFFLE, state.isShuffleEnabled)
            .putString(KEY_REPEAT_MODE, state.repeatMode.name)
            .putString(KEY_QUEUE_IDS, encodeQueueIds(trimmedQueue))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "drivedeck_local_music_playback"
        private const val KEY_TRACK_ID = "track_id"
        private const val KEY_TRACK_URI = "track_uri"
        private const val KEY_POSITION_MS = "position_ms"
        private const val KEY_SHUFFLE = "shuffle"
        private const val KEY_REPEAT_MODE = "repeat_mode"
        private const val KEY_QUEUE_IDS = "queue_ids"
        internal const val MAX_PERSISTED_QUEUE_IDS = 500

        fun encodeQueueIds(ids: List<String>): String {
            if (ids.isEmpty()) return ""
            val array = JSONArray()
            for (id in ids) {
                if (id.isNotBlank()) array.put(id)
            }
            return array.toString()
        }

        fun decodeQueueIds(raw: String): List<String> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList(array.length()) {
                    for (i in 0 until array.length()) {
                        val value = array.optString(i, "")
                        if (value.isNotBlank()) add(value)
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
