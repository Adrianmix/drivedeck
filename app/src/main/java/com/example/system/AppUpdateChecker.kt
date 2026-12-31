package com.example.system

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed class AppUpdateStatus {
    data object Idle : AppUpdateStatus()
    data object Checking : AppUpdateStatus()
    data class UpToDate(val latestVersion: String) : AppUpdateStatus()
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseUrl: String,
        val releaseNotes: String,
        val apkDownloadUrl: String? = null,
        val apkFileName: String? = null,
        val apkSizeBytes: Long = 0L,
    ) : AppUpdateStatus()
    data class Error(val message: String) : AppUpdateStatus()
}

internal data class ApkAssetInfo(
    val downloadUrl: String,
    val fileName: String,
    val sizeBytes: Long,
)

/**
 * Checks the GitHub Releases API for a newer DriveDeck build without requiring any API key.
 */
object AppUpdateChecker {
    private const val RELEASES_API_URL = "https://api.github.com/repos/Adrianmix/drivedeck/releases/latest"
    private const val DEFAULT_RELEASES_PAGE = "https://github.com/Adrianmix/drivedeck/releases/latest"
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 8_000

    suspend fun checkForUpdate(currentVersion: String): AppUpdateStatus = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(RELEASES_API_URL)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DriveDeck/$currentVersion")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext AppUpdateStatus.Error("No published release found yet")
            }
            if (code !in 200..299) {
                return@withContext AppUpdateStatus.Error("GitHub returned HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseReleaseResponse(body, currentVersion)
        } catch (e: Exception) {
            AppUpdateStatus.Error(e.message?.take(80)?.ifBlank { null } ?: "Unable to reach GitHub")
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseReleaseResponse(jsonBody: String, currentVersion: String): AppUpdateStatus {
        return try {
            val obj = JSONObject(jsonBody)
            val rawTag = obj.optString("tag_name").ifBlank { obj.optString("name") }.trim()
            if (rawTag.isBlank()) {
                return AppUpdateStatus.Error("Invalid release response")
            }
            val cleanLatest = rawTag.removePrefix("v").removePrefix("V").trim()
            val htmlUrl = obj.optString("html_url")
                .takeIf { isAllowedGitHubHttpsUrl(it) }
                ?: DEFAULT_RELEASES_PAGE
            val notes = obj.optString("body").trim()
            val apkAsset = findBestApkAsset(obj.optJSONArray("assets"))

            if (compareVersions(currentVersion, cleanLatest) < 0) {
                AppUpdateStatus.UpdateAvailable(
                    latestVersion = cleanLatest,
                    releaseUrl = htmlUrl,
                    releaseNotes = notes,
                    apkDownloadUrl = apkAsset?.downloadUrl,
                    apkFileName = apkAsset?.fileName,
                    apkSizeBytes = apkAsset?.sizeBytes ?: 0L,
                )
            } else {
                AppUpdateStatus.UpToDate(latestVersion = cleanLatest)
            }
        } catch (_: Exception) {
            AppUpdateStatus.Error("Could not parse release info")
        }
    }

    internal fun findBestApkAsset(assets: JSONArray?): ApkAssetInfo? {
        if (assets == null || assets.length() == 0) return null
        val candidates = mutableListOf<ApkAssetInfo>()
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val rawName = asset.optString("name").trim()
            val downloadUrl = asset.optString("browser_download_url").trim()
            if (!rawName.lowercase().endsWith(".apk")) continue
            if (!isAllowedGitHubHttpsUrl(downloadUrl)) continue
            candidates += ApkAssetInfo(
                downloadUrl = downloadUrl,
                fileName = sanitizeApkFileName(rawName),
                sizeBytes = asset.optLong("size", 0L).coerceAtLeast(0L),
            )
        }
        return candidates.firstOrNull { !it.fileName.lowercase().contains("debug") }
            ?: candidates.firstOrNull()
    }

    internal fun sanitizeApkFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_')
        return when {
            base.isBlank() -> "DriveDeck-update.apk"
            base.lowercase().endsWith(".apk") -> base
            else -> "$base.apk"
        }
    }

    internal fun isAllowedGitHubHttpsUrl(rawUrl: String): Boolean {
        val parsed = runCatching { URL(rawUrl.trim()) }.getOrNull() ?: return false
        if (!parsed.protocol.equals("https", ignoreCase = true)) return false
        val host = parsed.host.lowercase()
        return host == "github.com" ||
            host == "api.github.com" ||
            host == "objects.githubusercontent.com" ||
            host.endsWith(".github.com") ||
            host.endsWith(".githubusercontent.com")
    }

    /**
     * Compares dotted semantic/numeric versions like "3.41" vs "v3.42.1".
     * Returns negative if [current] < [latest], 0 if equal, positive if [current] > [latest].
     */
    internal fun compareVersions(current: String, latest: String): Int {
        val a = parseVersionParts(current)
        val b = parseVersionParts(latest)
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb)
        else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
    }

    private fun parseVersionParts(raw: String): List<Int> =
        raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .split('.')
            .mapNotNull { it.trim().toIntOrNull() }
}
