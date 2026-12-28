package com.example.navigation

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

@Immutable
data class SavedPlace(
    val label: String,
    val point: GeoPoint,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Immutable
data class SavedPlacesState(
    val home: SavedPlace? = null,
    val work: SavedPlace? = null,
    val recents: List<SavedPlace> = emptyList(),
)

/**
 * Local persistence for pinned Home/Work destinations and recent map searches/routes
 * under `filesDir/saved_places.json` (included in Android Auto Backup rules).
 */
class SavedPlacesRepository(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val placesFile = File(context.applicationContext.filesDir, FILE_NAME)

    private val _state = MutableStateFlow(SavedPlacesState())
    val state: StateFlow<SavedPlacesState> = _state.asStateFlow()

    init {
        scope.launch {
            _state.value = loadFromDisk()
        }
    }

    fun setHome(label: String, point: GeoPoint) {
        val cleaned = sanitizePlace(label, point) ?: return
        _state.update { it.copy(home = cleaned) }
        persistAsync(_state.value)
    }

    fun clearHome() {
        if (_state.value.home == null) return
        _state.update { it.copy(home = null) }
        persistAsync(_state.value)
    }

    fun setWork(label: String, point: GeoPoint) {
        val cleaned = sanitizePlace(label, point) ?: return
        _state.update { it.copy(work = cleaned) }
        persistAsync(_state.value)
    }

    fun clearWork() {
        if (_state.value.work == null) return
        _state.update { it.copy(work = null) }
        persistAsync(_state.value)
    }

    fun recordRecent(label: String, point: GeoPoint) {
        val cleaned = sanitizePlace(label, point) ?: return
        _state.update { current ->
            val filtered = current.recents.filterNot { existing ->
                existing.label.equals(cleaned.label, ignoreCase = true) ||
                    OsmMapMath.haversineMeters(existing.point, cleaned.point) < DUPLICATE_DISTANCE_M
            }
            current.copy(recents = (listOf(cleaned) + filtered).take(MAX_RECENTS))
        }
        persistAsync(_state.value)
    }

    fun clearRecents() {
        if (_state.value.recents.isEmpty()) return
        _state.update { it.copy(recents = emptyList()) }
        persistAsync(_state.value)
    }

    private fun sanitizePlace(label: String, point: GeoPoint): SavedPlace? {
        if (!point.lat.isFinite() || !point.lon.isFinite()) return null
        val cleanLabel = label.trim().take(120)
        if (cleanLabel.isEmpty()) return null
        return SavedPlace(
            label = cleanLabel,
            point = GeoPoint(point.lat.coerceIn(-90.0, 90.0), OsmMapMath.wrapLon(point.lon)),
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    private fun persistAsync(snapshot: SavedPlacesState) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val json = encodeJson(snapshot)
                val tmp = File(placesFile.parentFile, "$FILE_NAME.tmp")
                tmp.writeText(json, Charsets.UTF_8)
                if (!tmp.renameTo(placesFile)) {
                    placesFile.writeText(json, Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }
    }

    private suspend fun loadFromDisk(): SavedPlacesState = withContext(Dispatchers.IO) {
        runCatching {
            if (!placesFile.exists()) return@runCatching SavedPlacesState()
            decodeJson(placesFile.readText(Charsets.UTF_8))
        }.getOrDefault(SavedPlacesState())
    }

    companion object {
        private const val FILE_NAME = "saved_places.json"
        private const val MAX_RECENTS = 6
        private const val DUPLICATE_DISTANCE_M = 80.0

        fun encodeJson(state: SavedPlacesState): String {
            val root = JSONObject()
            state.home?.let { root.put("home", encodePlace(it)) }
            state.work?.let { root.put("work", encodePlace(it)) }
            val arr = JSONArray()
            state.recents.forEach { arr.put(encodePlace(it)) }
            root.put("recents", arr)
            return root.toString()
        }

        fun decodeJson(rawJson: String): SavedPlacesState {
            if (rawJson.isBlank()) return SavedPlacesState()
            return runCatching {
                val root = JSONObject(rawJson)
                val home = root.optJSONObject("home")?.let(::decodePlace)
                val work = root.optJSONObject("work")?.let(::decodePlace)
                val recentsArr = root.optJSONArray("recents")
                val recents = buildList {
                    if (recentsArr != null) {
                        for (i in 0 until recentsArr.length()) {
                            recentsArr.optJSONObject(i)?.let(::decodePlace)?.let(::add)
                        }
                    }
                }.take(MAX_RECENTS)
                SavedPlacesState(home = home, work = work, recents = recents)
            }.getOrDefault(SavedPlacesState())
        }

        private fun encodePlace(place: SavedPlace): JSONObject = JSONObject().apply {
            put("label", place.label)
            put("lat", place.point.lat)
            put("lon", place.point.lon)
            put("updatedAtMs", place.updatedAtMs)
        }

        private fun decodePlace(obj: JSONObject): SavedPlace? {
            val label = obj.optString("label").trim()
            val lat = obj.optDouble("lat", Double.NaN)
            val lon = obj.optDouble("lon", Double.NaN)
            if (label.isEmpty() || !lat.isFinite() || !lon.isFinite()) return null
            return SavedPlace(
                label = label,
                point = GeoPoint(lat.coerceIn(-90.0, 90.0), OsmMapMath.wrapLon(lon)),
                updatedAtMs = obj.optLong("updatedAtMs", 0L),
            )
        }
    }
}
