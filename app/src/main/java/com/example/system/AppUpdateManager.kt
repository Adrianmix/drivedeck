package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed class AppUpdateDownloadState {
    data object Idle : AppUpdateDownloadState()
    data class Downloading(
        val version: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float?,
    ) : AppUpdateDownloadState()
    data class ReadyToInstall(
        val version: String,
        val filePath: String,
        val fileName: String,
    ) : AppUpdateDownloadState()
    data class Error(
        val version: String,
        val message: String,
    ) : AppUpdateDownloadState()
}

data class AppUpdateUiState(
    val status: AppUpdateStatus = AppUpdateStatus.Idle,
    val downloadState: AppUpdateDownloadState = AppUpdateDownloadState.Idle,
    val autoCheckEnabled: Boolean = true,
    val dismissedVersion: String? = null,
) {
    val availableUpdate: AppUpdateStatus.UpdateAvailable?
        get() = status as? AppUpdateStatus.UpdateAvailable

    val shouldShowBanner: Boolean
        get() {
            val update = availableUpdate ?: return false
            if (downloadState is AppUpdateDownloadState.Downloading ||
                downloadState is AppUpdateDownloadState.ReadyToInstall
            ) {
                return dismissedVersion != "banner_${update.latestVersion}"
            }
            return dismissedVersion != update.latestVersion
        }
}

/**
 * Process-scoped update checker and in-app APK downloader/installer backed by GitHub Releases.
 * Shared by both the floating Dashboard banner and Settings → About.
 */
object AppUpdateManager {
    private const val PREFS_NAME = "drivedeck_updates"
    private const val KEY_AUTO_CHECK = "auto_check_enabled"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_DISMISSED_VERSION = "dismissed_version"

    private const val AUTO_CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L
    private const val STARTUP_CHECK_DELAY_MS = 3_500L
    private const val UPDATES_SUBDIR = "updates"
    private const val MAX_REDIRECTS = 5
    private const val BUFFER_BYTES = 32 * 1024
    private const val PROGRESS_EMIT_INTERVAL_MS = 100L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(AppUpdateUiState())
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    @Volatile
    private var prefsLoaded = false
    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    private fun ensurePrefsLoaded(context: Context) {
        if (prefsLoaded) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val autoCheck = prefs.getBoolean(KEY_AUTO_CHECK, true)
        val dismissed = prefs.getString(KEY_DISMISSED_VERSION, null)
        _state.update {
            it.copy(
                autoCheckEnabled = autoCheck,
                dismissedVersion = dismissed,
            )
        }
        prefsLoaded = true
    }

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        ensurePrefsLoaded(appContext)
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_CHECK, enabled)
            .apply()
        _state.update { it.copy(autoCheckEnabled = enabled) }
    }

    fun dismissBanner(context: Context) {
        val appContext = context.applicationContext
        ensurePrefsLoaded(appContext)
        val version = _state.value.availableUpdate?.latestVersion ?: return
        val keyVal = if (
            _state.value.downloadState is AppUpdateDownloadState.Downloading ||
            _state.value.downloadState is AppUpdateDownloadState.ReadyToInstall
        ) {
            "banner_$version"
        } else {
            version
        }
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISMISSED_VERSION, keyVal)
            .apply()
        _state.update { it.copy(dismissedVersion = keyVal) }
    }

    fun maybeAutoCheck(context: Context, currentVersion: String) {
        val appContext = context.applicationContext
        ensurePrefsLoaded(appContext)
        if (!_state.value.autoCheckEnabled) return
        if (checkJob?.isActive == true) return
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastCheckMs = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        val now = System.currentTimeMillis()
        if (now - lastCheckMs < AUTO_CHECK_INTERVAL_MS && _state.value.status !is AppUpdateStatus.Idle) {
            return
        }
        if (now - lastCheckMs < AUTO_CHECK_INTERVAL_MS && lastCheckMs > 0L) {
            return
        }
        checkJob = scope.launch {
            delay(STARTUP_CHECK_DELAY_MS)
            if (!_state.value.autoCheckEnabled) return@launch
            performCheck(appContext, currentVersion, isManual = false)
        }
    }

    fun checkNow(context: Context, currentVersion: String) {
        val appContext = context.applicationContext
        ensurePrefsLoaded(appContext)
        if (_state.value.status is AppUpdateStatus.Checking) return
        checkJob?.cancel()
        checkJob = scope.launch {
            performCheck(appContext, currentVersion, isManual = true)
        }
    }

    private suspend fun performCheck(
        appContext: Context,
        currentVersion: String,
        isManual: Boolean,
    ) {
        _state.update { it.copy(status = AppUpdateStatus.Checking) }
        val result = AppUpdateChecker.checkForUpdate(currentVersion)
        if (result !is AppUpdateStatus.Error) {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis())
                .apply()
        }
        _state.update { current ->
            val resetDismiss = isManual && result is AppUpdateStatus.UpdateAvailable
            val nextDismissed = if (resetDismiss) null else current.dismissedVersion
            if (resetDismiss) {
                appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .remove(KEY_DISMISSED_VERSION)
                    .apply()
            }
            // If an update APK for this exact version is already ready on disk, keep ReadyToInstall
            val existingReady = current.downloadState as? AppUpdateDownloadState.ReadyToInstall
            val keepReady = result is AppUpdateStatus.UpdateAvailable &&
                existingReady != null &&
                existingReady.version == result.latestVersion &&
                File(existingReady.filePath).exists()
            current.copy(
                status = result,
                dismissedVersion = nextDismissed,
                downloadState = if (keepReady) current.downloadState else AppUpdateDownloadState.Idle,
            )
        }
    }

    fun startDownloadOrInstall(context: Context) {
        val appContext = context.applicationContext
        val update = _state.value.availableUpdate ?: return
        val dl = _state.value.downloadState
        if (dl is AppUpdateDownloadState.ReadyToInstall && dl.version == update.latestVersion) {
            val file = File(dl.filePath)
            if (file.exists()) {
                launchApkInstaller(appContext, file)
                return
            }
        }
        val apkUrl = update.apkDownloadUrl
        if (apkUrl.isNullOrBlank() || !AppUpdateChecker.isAllowedGitHubHttpsUrl(apkUrl)) {
            openReleasePage(appContext, update.releaseUrl)
            return
        }
        if (downloadJob?.isActive == true) return
        val safeFileName = AppUpdateChecker.sanitizeApkFileName(
            update.apkFileName ?: "DriveDeck-v${update.latestVersion}.apk",
        )
        // Ensure banner stays visible while actively downloading if user started it manually
        if (_state.value.dismissedVersion == update.latestVersion) {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_DISMISSED_VERSION)
                .apply()
            _state.update { it.copy(dismissedVersion = null) }
        }
        downloadJob = scope.launch {
            _state.update {
                it.copy(
                    downloadState = AppUpdateDownloadState.Downloading(
                        version = update.latestVersion,
                        downloadedBytes = 0L,
                        totalBytes = update.apkSizeBytes,
                        progress = if (update.apkSizeBytes > 0L) 0f else null,
                    ),
                )
            }
            try {
                val apkFile = withContext(Dispatchers.IO) {
                    downloadApkFile(
                        appContext = appContext,
                        initialUrl = apkUrl,
                        fileName = safeFileName,
                        expectedSize = update.apkSizeBytes,
                        version = update.latestVersion,
                        shouldContinue = { isActive },
                    )
                }
                _state.update {
                    it.copy(
                        downloadState = AppUpdateDownloadState.ReadyToInstall(
                            version = update.latestVersion,
                            filePath = apkFile.absolutePath,
                            fileName = apkFile.name,
                        ),
                    )
                }
                launchApkInstaller(appContext, apkFile)
            } catch (_: CancellationException) {
                _state.update { it.copy(downloadState = AppUpdateDownloadState.Idle) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        downloadState = AppUpdateDownloadState.Error(
                            version = update.latestVersion,
                            message = e.message?.take(80)?.ifBlank { null } ?: "Download failed",
                        ),
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    private fun downloadApkFile(
        appContext: Context,
        initialUrl: String,
        fileName: String,
        expectedSize: Long,
        version: String,
        shouldContinue: () -> Boolean,
    ): File {
        val updatesDir = File(appContext.cacheDir, UPDATES_SUBDIR).apply {
            if (!exists()) mkdirs()
        }
        // Clean stale APKs from previous update attempts
        updatesDir.listFiles()?.forEach { old ->
            if (old.isFile) runCatching { old.delete() }
        }
        val targetFile = File(updatesDir, fileName)
        require(targetFile.canonicalPath.startsWith(updatesDir.canonicalPath + File.separator)) {
            "Invalid update path"
        }

        val conn = openFollowingGitHubRedirects(initialUrl)
        try {
            val contentLength = conn.contentLengthLong.takeIf { it > 0L } ?: expectedSize
            var downloaded = 0L
            var lastEmitMs = 0L
            val buffer = ByteArray(BUFFER_BYTES)

            conn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    while (true) {
                        if (!shouldContinue()) {
                            throw CancellationException("Download cancelled")
                        }
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastEmitMs >= PROGRESS_EMIT_INTERVAL_MS) {
                            lastEmitMs = now
                            val frac = if (contentLength > 0L) {
                                (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                            } else {
                                null
                            }
                            _state.update {
                                it.copy(
                                    downloadState = AppUpdateDownloadState.Downloading(
                                        version = version,
                                        downloadedBytes = downloaded,
                                        totalBytes = contentLength,
                                        progress = frac,
                                    ),
                                )
                            }
                        }
                    }
                    output.flush()
                }
            }
            if (downloaded <= 0L || !targetFile.exists()) {
                runCatching { targetFile.delete() }
                throw IllegalStateException("Downloaded APK is empty")
            }
            if (contentLength > 0L && downloaded < contentLength) {
                runCatching { targetFile.delete() }
                throw IllegalStateException("Download incomplete")
            }
            return targetFile
        } catch (e: Exception) {
            runCatching { targetFile.delete() }
            throw e
        } finally {
            conn.disconnect()
        }
    }

    private fun openFollowingGitHubRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            if (!AppUpdateChecker.isAllowedGitHubHttpsUrl(currentUrl)) {
                throw SecurityException("Blocked non-GitHub redirect")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                setRequestProperty("User-Agent", "DriveDeck-Updater")
            }
            val code = conn.responseCode
            if (code in 301..308) {
                val location = conn.getHeaderField("Location")?.trim()
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Missing redirect location")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                throw IllegalStateException("Download failed (HTTP $code)")
            }
        }
        throw IllegalStateException("Too many redirects")
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !appContext.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(
                appContext,
                appContext.getString(R.string.about_install_permission_needed),
                Toast.LENGTH_LONG,
            ).show()
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { appContext.startActivity(settingsIntent) }
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(installIntent)
        }.onFailure {
            Toast.makeText(
                appContext,
                appContext.getString(R.string.about_install_failed),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun openReleasePage(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
