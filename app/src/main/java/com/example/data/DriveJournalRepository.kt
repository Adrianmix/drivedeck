package com.example.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class JournalTag {
    DRIVE,
    FUEL,
    SERVICE,
    NOTE,
}

data class JournalEntry(
    val id: String = UUID.randomUUID().toString(),
    val tag: JournalTag = JournalTag.DRIVE,
    val timestampMs: Long = System.currentTimeMillis(),
    val title: String = "",
    val note: String = "",
    val distanceMeters: Double = 0.0,
    val durationMs: Long = 0L,
    val maxSpeedKmh: Int = 0,
    val avgSpeedKmh: Int = 0,
    val locationLabel: String = "",
    val odometerMeters: Double = 0.0,
)

class DriveJournalRepository(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val journalFile = File(context.applicationContext.filesDir, JOURNAL_FILE_NAME)

    private val _entries = MutableStateFlow<List<JournalEntry>>(emptyList())
    val entries: StateFlow<List<JournalEntry>> = _entries.asStateFlow()

    init {
        scope.launch {
            val loaded = loadFromDisk()
            _entries.value = loaded
        }
    }

    fun addEntry(entry: JournalEntry) {
        val updated = (listOf(entry) + _entries.value)
            .sortedByDescending { it.timestampMs }
            .take(MAX_JOURNAL_ENTRIES)
        _entries.value = updated
        persistAsync(updated)
    }

    fun updateEntry(updated: JournalEntry) {
        val current = _entries.value
        val index = current.indexOfFirst { it.id == updated.id }
        if (index < 0) return
        val next = current.toMutableList().apply { set(index, updated) }
            .sortedByDescending { it.timestampMs }
        _entries.value = next
        persistAsync(next)
    }

    fun deleteEntry(id: String) {
        val updated = _entries.value.filterNot { it.id == id }
        if (updated.size == _entries.value.size) return
        _entries.value = updated
        persistAsync(updated)
    }

    fun clearAll() {
        if (_entries.value.isEmpty()) return
        _entries.value = emptyList()
        persistAsync(emptyList())
    }

    private fun persistAsync(list: List<JournalEntry>) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val json = encodeEntries(list)
                val tempFile = File(journalFile.parentFile, "$JOURNAL_FILE_NAME.tmp")
                tempFile.writeText(json, Charsets.UTF_8)
                if (!tempFile.renameTo(journalFile)) {
                    journalFile.writeText(json, Charsets.UTF_8)
                    tempFile.delete()
                }
            }
        }
    }

    private suspend fun loadFromDisk(): List<JournalEntry> = withContext(Dispatchers.IO) {
        runCatching {
            if (!journalFile.exists()) return@runCatching emptyList()
            decodeEntries(journalFile.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val JOURNAL_FILE_NAME = "drive_journal.json"
        private const val MAX_JOURNAL_ENTRIES = 500

        fun encodeEntries(entries: List<JournalEntry>): String {
            val array = JSONArray()
            entries.forEach { entry ->
                val obj = JSONObject().apply {
                    put("id", entry.id)
                    put("tag", entry.tag.name)
                    put("timestampMs", entry.timestampMs)
                    put("title", entry.title)
                    put("note", entry.note)
                    put("distanceMeters", entry.distanceMeters)
                    put("durationMs", entry.durationMs)
                    put("maxSpeedKmh", entry.maxSpeedKmh)
                    put("avgSpeedKmh", entry.avgSpeedKmh)
                    put("locationLabel", entry.locationLabel)
                    put("odometerMeters", entry.odometerMeters)
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun decodeEntries(rawJson: String): List<JournalEntry> {
            if (rawJson.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(rawJson)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val tag = JournalTag.entries.firstOrNull {
                            it.name == obj.optString("tag")
                        } ?: JournalTag.NOTE
                        val distance = obj.optDouble("distanceMeters", 0.0)
                        val odometer = obj.optDouble("odometerMeters", 0.0)
                        add(
                            JournalEntry(
                                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                tag = tag,
                                timestampMs = obj.optLong("timestampMs", 0L),
                                title = obj.optString("title"),
                                note = obj.optString("note"),
                                distanceMeters = if (distance.isFinite()) distance.coerceAtLeast(0.0) else 0.0,
                                durationMs = obj.optLong("durationMs", 0L).coerceAtLeast(0L),
                                maxSpeedKmh = obj.optInt("maxSpeedKmh", 0).coerceAtLeast(0),
                                avgSpeedKmh = obj.optInt("avgSpeedKmh", 0).coerceAtLeast(0),
                                locationLabel = obj.optString("locationLabel"),
                                odometerMeters = if (odometer.isFinite()) odometer.coerceAtLeast(0.0) else 0.0,
                            ),
                        )
                    }
                }.sortedByDescending { it.timestampMs }
            }.getOrDefault(emptyList())
        }
    }
}
