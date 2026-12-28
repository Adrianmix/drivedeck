package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class JournalSummaryStats(
    val totalEntries: Int = 0,
    val totalDrives: Int = 0,
    val totalFuelStops: Int = 0,
    val totalServiceLogs: Int = 0,
    val totalDistanceMeters: Double = 0.0,
    val totalDurationMs: Long = 0L,
    val maxSpeedKmh: Int = 0,
    val last30DaysDistanceMeters: Double = 0.0,
    val last30DaysFuelStops: Int = 0,
)

/**
 * Pure CSV export and summary analytics helpers for the local Drive Journal.
 */
object DriveJournalUtils {
    private const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1_000L

    fun computeSummaryStats(
        entries: List<JournalEntry>,
        nowMs: Long = System.currentTimeMillis(),
    ): JournalSummaryStats {
        if (entries.isEmpty()) return JournalSummaryStats()
        val cutoffMs = nowMs - THIRTY_DAYS_MS
        var drives = 0
        var fuel = 0
        var service = 0
        var dist = 0.0
        var dur = 0L
        var maxSpd = 0
        var recentDist = 0.0
        var recentFuel = 0

        for (entry in entries) {
            when (entry.tag) {
                JournalTag.DRIVE -> {
                    drives++
                    dist += entry.distanceMeters.coerceAtLeast(0.0)
                    dur += entry.durationMs.coerceAtLeast(0L)
                    if (entry.maxSpeedKmh > maxSpd) maxSpd = entry.maxSpeedKmh
                    if (entry.timestampMs >= cutoffMs) {
                        recentDist += entry.distanceMeters.coerceAtLeast(0.0)
                    }
                }
                JournalTag.FUEL -> {
                    fuel++
                    if (entry.timestampMs >= cutoffMs) recentFuel++
                }
                JournalTag.SERVICE -> service++
                JournalTag.NOTE -> Unit
            }
        }
        return JournalSummaryStats(
            totalEntries = entries.size,
            totalDrives = drives,
            totalFuelStops = fuel,
            totalServiceLogs = service,
            totalDistanceMeters = dist,
            totalDurationMs = dur,
            maxSpeedKmh = maxSpd,
            last30DaysDistanceMeters = recentDist,
            last30DaysFuelStops = recentFuel,
        )
    }

    fun exportToCsv(entries: List<JournalEntry>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("Date,Tag,Title,Location,Distance_km,Duration_min,MaxSpeed_kmh,AvgSpeed_kmh,Odometer_km,Note")
            entries.forEach { entry ->
                val dateStr = dateFormat.format(Date(entry.timestampMs))
                val distKm = String.format(Locale.US, "%.2f", entry.distanceMeters / 1000.0)
                val durMin = String.format(Locale.US, "%.1f", entry.durationMs / 60_000.0)
                val odoKm = String.format(Locale.US, "%.1f", entry.odometerMeters / 1000.0)
                append(escapeCsv(dateStr)).append(',')
                append(escapeCsv(entry.tag.name)).append(',')
                append(escapeCsv(entry.title)).append(',')
                append(escapeCsv(entry.locationLabel)).append(',')
                append(distKm).append(',')
                append(durMin).append(',')
                append(entry.maxSpeedKmh).append(',')
                append(entry.avgSpeedKmh).append(',')
                append(odoKm).append(',')
                appendLine(escapeCsv(entry.note))
            }
        }
    }

    fun escapeCsv(value: String): String {
        val clean = value.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        return if (clean.contains(',') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
