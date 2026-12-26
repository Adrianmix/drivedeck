package com.example.apps

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.system.DevicePerformance

@Immutable
data class InstalledApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: ImageBitmap?,
    val isMediaApp: Boolean = false,
    val isNavigationApp: Boolean = false,
    val isEqApp: Boolean = false,
    val isBluetoothPlayerApp: Boolean = false,
    val searchKey: String = "",
) {
    val id: String get() = "$packageName/$activityName"
}

class InstalledAppsRepository(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var isObserving = false
    private var reloadJob: kotlinx.coroutines.Job? = null

    private val isLowRamDevice = DevicePerformance.isLowRamDevice(appContext)
    private val iconSizePx = if (isLowRamDevice) LOW_RAM_ICON_SIZE_PX else ICON_SIZE_PX

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            reload(debounceMs = PACKAGE_CHANGE_DEBOUNCE_MS)
        }
    }

    fun start() {
        if (!isObserving) {
            isObserving = true
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            }
            ContextCompat.registerReceiver(
                appContext,
                packageReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
        }
        // Only query on cold start or if empty; packageReceiver handles installs/updates/removals.
        if (_apps.value.isEmpty()) {
            reload()
        }
    }

    fun stop() {
        if (!isObserving) return
        isObserving = false
        reloadJob?.cancel()
        reloadJob = null
        runCatching { appContext.unregisterReceiver(packageReceiver) }
    }

    fun reload(debounceMs: Long = 0L) {
        reloadJob?.cancel()
        reloadJob = scope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            _isLoading.value = _apps.value.isEmpty()
            val loaded = withContext(Dispatchers.IO) { queryLaunchableApps() }
            _apps.value = loaded
            _isLoading.value = false
        }
    }

    fun buildLaunchIntent(app: InstalledApp): Intent =
        Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }

    fun buildLaunchIntentForPackage(packageName: String): Intent? {
        if (packageName.isBlank()) return null
        val match = _apps.value.firstOrNull { it.packageName == packageName }
        if (match != null) return buildLaunchIntent(match)
        return packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
    }

    private fun queryLaunchableApps(): List<InstalledApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = queryActivities(launcherIntent)
        val mediaPackages = queryMediaPackageNames()
        val navigationPackages = queryNavigationPackageNames()
        val eqPackages = queryEqualizerPackageNames()

        val selfPackage = appContext.packageName
        return resolveInfos
            .asSequence()
            .filter { it.activityInfo?.packageName != selfPackage }
            .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(packageManager).toString().trim()
                    .takeIf { it.isNotEmpty() }
                    ?: pkg
                val icon = runCatching {
                    info.loadIcon(packageManager)
                        .toBitmap(width = iconSizePx, height = iconSizePx)
                        .apply { prepareToDraw() }
                        .asImageBitmap()
                }.getOrNull()
                val isMedia = isLikelyMediaApp(pkg, label, mediaPackages)
                val isNav = isLikelyNavigationApp(pkg, label, navigationPackages)
                val isEq = isLikelyEqApp(pkg, label, eqPackages)
                val isBtPlayer = isLikelyBluetoothPlayerApp(pkg, label, info.activityInfo.name, isMedia)
                InstalledApp(
                    label = label,
                    packageName = pkg,
                    activityName = info.activityInfo.name,
                    icon = icon,
                    isMediaApp = isMedia,
                    isNavigationApp = isNav,
                    isEqApp = isEq,
                    isBluetoothPlayerApp = isBtPlayer,
                    searchKey = "$label $pkg ${info.activityInfo.name}".lowercase(),
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun queryNavigationPackageNames(): Set<String> {
        val result = HashSet<String>()
        val geoIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0"))
        queryActivities(geoIntent).forEach { info ->
            info.activityInfo?.packageName?.let { result.add(it) }
        }
        val navIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("google.navigation:q=0,0"))
        queryActivities(navIntent).forEach { info ->
            info.activityInfo?.packageName?.let { result.add(it) }
        }
        return result
    }

    private fun queryEqualizerPackageNames(): Set<String> {
        val result = HashSet<String>()
        val eqIntent = Intent(android.media.audiofx.AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
        queryActivities(eqIntent).forEach { info ->
            info.activityInfo?.packageName?.let { result.add(it) }
        }
        return result
    }

    private fun queryMediaPackageNames(): Set<String> {
        val result = HashSet<String>()
        val musicIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_MUSIC)
        }
        queryActivities(musicIntent).forEach { info ->
            info.activityInfo?.packageName?.let { result.add(it) }
        }

        val mediaButtonIntent = Intent(Intent.ACTION_MEDIA_BUTTON)
        queryBroadcastReceivers(mediaButtonIntent).forEach { info ->
            info.activityInfo?.packageName?.let { result.add(it) }
        }

        val browserServiceIntent = Intent("android.media.browse.MediaBrowserService")
        queryServices(browserServiceIntent).forEach { info ->
            info.serviceInfo?.packageName?.let { result.add(it) }
        }
        return result
    }

    private fun queryActivities(intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

    private fun queryBroadcastReceivers(intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryBroadcastReceivers(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryBroadcastReceivers(intent, 0)
        }

    private fun queryServices(intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentServices(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentServices(intent, 0)
        }

    companion object {
        private const val ICON_SIZE_PX = 96
        private const val LOW_RAM_ICON_SIZE_PX = 72
        private const val PACKAGE_CHANGE_DEBOUNCE_MS = 350L

        private val MEDIA_KEYWORDS = listOf(
            "music", "audio", "radio", "podcast", "spotify", "deezer", "tidal",
            "soundcloud", "pandora", "vlc", "player", "media", "fm", "amp", "cast",
            "youtube", "plex", "jellyfin", "kodi", "audible", "book", "video",
            "movie", "netflix", "twitch", "musicolet", "poweramp", "symfonium",
            "antenna", "pocket", "tunein", "iheart", "sirius", "shazam", "bandcamp",
        )

        private val NAVIGATION_KEYWORDS = listOf(
            "map", "nav", "waze", "neshan", "balad", "osmand", "sygic",
            "here", "tomtom", "garmin", "gps", "route", "direction", "copilot",
            "organic", "magic", "yandex", "2gis", "petal",
        )

        private val EQ_KEYWORDS = listOf(
            "dsp", "equalizer", "eq", "sound", "audio", "bass", "dolby", "atmos",
            "viper", "jamesdsp", "wavelet", "mixer", "amp", "booster", "effect",
            "musicfx", "dirac", "dts", "hifi", "hi-fi",
        )

        private val BLUETOOTH_PLAYER_KEYWORDS = listOf(
            "bluetooth", "btmusic", "btaudio", "btplayer", "bt_music", "bt_audio",
            "a2dp", "carbt", "bt ", " bt",
        )

        fun isLikelyMediaApp(
            packageName: String,
            label: String,
            systemMediaPackages: Set<String>,
        ): Boolean {
            if (packageName in systemMediaPackages) return true
            val lowerPkg = packageName.lowercase()
            val lowerLabel = label.lowercase()
            return MEDIA_KEYWORDS.any { keyword ->
                lowerPkg.contains(keyword) || lowerLabel.contains(keyword)
            }
        }

        fun isLikelyNavigationApp(
            packageName: String,
            label: String,
            systemNavigationPackages: Set<String>,
        ): Boolean {
            if (packageName in systemNavigationPackages) return true
            val lowerPkg = packageName.lowercase()
            val lowerLabel = label.lowercase()
            return NAVIGATION_KEYWORDS.any { keyword ->
                lowerPkg.contains(keyword) || lowerLabel.contains(keyword)
            }
        }

        fun isLikelyEqApp(
            packageName: String,
            label: String,
            systemEqPackages: Set<String>,
        ): Boolean {
            if (packageName in systemEqPackages) return true
            val lowerPkg = packageName.lowercase()
            val lowerLabel = label.lowercase()
            return EQ_KEYWORDS.any { keyword ->
                if (keyword == "eq") {
                    lowerLabel == "eq" || lowerLabel.contains(" eq") || lowerLabel.contains("eq ") ||
                        lowerPkg.endsWith(".eq") || lowerPkg.contains(".eq.")
                } else {
                    lowerPkg.contains(keyword) || lowerLabel.contains(keyword)
                }
            }
        }

        fun isLikelyBluetoothPlayerApp(
            packageName: String,
            label: String,
            activityName: String,
            isMediaApp: Boolean,
        ): Boolean {
            val lowerPkg = packageName.lowercase()
            val lowerLabel = label.lowercase()
            val lowerActivity = activityName.lowercase()
            if (BLUETOOTH_PLAYER_KEYWORDS.any { keyword ->
                    lowerPkg.contains(keyword) || lowerLabel.contains(keyword) || lowerActivity.contains(keyword)
                }
            ) {
                return true
            }
            return isMediaApp && (lowerLabel.contains("bt") || lowerActivity.contains("bluetooth"))
        }
    }
}
