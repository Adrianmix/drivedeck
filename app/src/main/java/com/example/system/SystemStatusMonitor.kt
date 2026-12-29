package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class NetworkType {
    WIFI,
    CELLULAR,
    ETHERNET,
    OFFLINE,
}

enum class BluetoothStatus {
    CONNECTED,
    ON,
    OFF,
    NO_PERMISSION,
    UNAVAILABLE,
}

data class SystemStatusState(
    val formattedTime: String = "",
    val formattedDate: String = "",
    val networkType: NetworkType = NetworkType.OFFLINE,
    val wifiName: String = "",
    val signalBars: Int = 0,
    val bluetoothStatus: BluetoothStatus = BluetoothStatus.OFF,
    val bluetoothDeviceName: String = "",
    val volume: Int = 0,
    val minVolume: Int = 0,
    val maxVolume: Int = 15,
    val isMuted: Boolean = false,
) {
    val volumeFraction: Float
        get() = SystemStatusMonitor.computeVolumeFraction(
            volume = volume,
            minVolume = minVolume,
            maxVolume = maxVolume,
            isMuted = isMuted,
        )
}

class SystemStatusMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val bluetoothManager =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private val timeFormatter12: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val timeFormatter24: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    private var use24HourClock: Boolean = false

    private var a2dpProxy: BluetoothA2dp? = null
    private var headsetProxy: BluetoothHeadset? = null
    private var a2dpProxyConnecting: Boolean = false
    private var headsetProxyConnecting: Boolean = false
    private var lastIntentBluetoothName: String = ""

    private val _state = MutableStateFlow(readInitialState())
    val state: StateFlow<SystemStatusState> = _state.asStateFlow()

    private var isStarted = false
    private var lastNonZeroVolume: Int = (_state.value.volume).coerceAtLeast(1)
    private var preferredVolumeMode: VolumeApplyMode = VolumeApplyMode.DIRECT
    private var lastUserSetTarget: Int? = null
    private var lastUserSetAtMs: Long = 0L
    private var pendingVerifyRunnable: Runnable? = null

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            when (profile) {
                BluetoothProfile.A2DP -> {
                    a2dpProxyConnecting = false
                    a2dpProxy = proxy as? BluetoothA2dp
                }
                BluetoothProfile.HEADSET -> {
                    headsetProxyConnecting = false
                    headsetProxy = proxy as? BluetoothHeadset
                }
            }
            if (!isStarted) {
                disconnectBluetoothProxies()
                return
            }
            refreshBluetooth()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                BluetoothProfile.A2DP -> {
                    a2dpProxyConnecting = false
                    a2dpProxy = null
                }
                BluetoothProfile.HEADSET -> {
                    headsetProxyConnecting = false
                    headsetProxy = null
                }
            }
            if (isStarted) refreshBluetooth()
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_LOCALE_CHANGED -> refreshTime()

                ACTION_VOLUME_CHANGED -> {
                    val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, AudioManager.STREAM_MUSIC)
                    if (streamType == AudioManager.STREAM_MUSIC) {
                        val extraValue = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
                            .takeIf { it >= 0 }
                        refreshVolume(force = false, hintVolume = extraValue)
                    }
                }

                ACTION_STREAM_MUTE_CHANGED -> {
                    val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, AudioManager.STREAM_MUSIC)
                    if (streamType == AudioManager.STREAM_MUSIC) {
                        refreshVolume(force = false)
                    }
                }

                @Suppress("DEPRECATION")
                WifiManager.NETWORK_STATE_CHANGED_ACTION -> refreshNetwork()

                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val deviceName = extractDeviceName(intent)
                    if (deviceName.isNotBlank()) {
                        lastIntentBluetoothName = deviceName
                    }
                    refreshBluetooth()
                }

                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val deviceName = extractDeviceName(intent)
                    if (deviceName.isNotBlank() && deviceName == lastIntentBluetoothName) {
                        lastIntentBluetoothName = ""
                    }
                    refreshBluetooth()
                }

                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(
                        BluetoothProfile.EXTRA_STATE,
                        BluetoothProfile.STATE_DISCONNECTED,
                    )
                    val deviceName = extractDeviceName(intent)
                    if (state == BluetoothProfile.STATE_CONNECTED && deviceName.isNotBlank()) {
                        lastIntentBluetoothName = deviceName
                    } else if (state == BluetoothProfile.STATE_DISCONNECTED &&
                        deviceName.isNotBlank() &&
                        deviceName == lastIntentBluetoothName
                    ) {
                        lastIntentBluetoothName = ""
                    }
                    refreshBluetooth()
                }

                BluetoothAdapter.ACTION_STATE_CHANGED,
                BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED -> refreshBluetooth()
            }
        }
    }

    private val volumeContentObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            if (uri == null || uri.lastPathSegment?.contains("volume", ignoreCase = true) == true) {
                refreshVolume(force = false)
            }
        }
    }

    private val networkCallback: ConnectivityManager.NetworkCallback =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onAvailable(network: Network) = refreshNetwork()
                override fun onLost(network: Network) = refreshNetwork()
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    updateNetworkFromCapabilities(networkCapabilities)
                }
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = refreshNetwork()
                override fun onLost(network: Network) = refreshNetwork()
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    updateNetworkFromCapabilities(networkCapabilities)
                }
            }
        }

    fun start() {
        if (isStarted) return
        isStarted = true

        connectBluetoothProxies()
        refreshAll()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
            addAction(ACTION_VOLUME_CHANGED)
            addAction(ACTION_STREAM_MUTE_CHANGED)
            @Suppress("DEPRECATION")
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            appContext,
            systemReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )

        appContext.contentResolver.registerContentObserver(
            Settings.System.CONTENT_URI,
            true,
            volumeContentObserver,
        )

        runCatching {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        }
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false

        disconnectBluetoothProxies()
        pendingVerifyRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingVerifyRunnable = null
        runCatching { appContext.unregisterReceiver(systemReceiver) }
        runCatching { appContext.contentResolver.unregisterContentObserver(volumeContentObserver) }
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
    }

    fun setUse24HourClock(enabled: Boolean) {
        if (use24HourClock == enabled) return
        use24HourClock = enabled
        refreshTime()
    }

    fun refreshAll() {
        refreshTime()
        refreshVolume()
        refreshNetwork()
        refreshBluetooth()
    }

    fun refreshNetwork() {
        val snapshot = readNetworkSnapshot()
        _state.update {
            it.copy(
                networkType = snapshot.first,
                signalBars = snapshot.second,
                wifiName = snapshot.third,
            )
        }
    }

    fun refreshBluetooth() {
        connectBluetoothProxies()
        val (status, deviceName) = readBluetoothInfo()
        _state.update {
            it.copy(
                bluetoothStatus = status,
                bluetoothDeviceName = deviceName,
            )
        }
    }

    fun refreshVolume(force: Boolean = true, hintVolume: Int? = null) {
        val (minVol, maxVol, systemVol) = readLiveVolumeBounds()
        val effectiveVol = (hintVolume ?: systemVol).coerceIn(minVol, maxVol)
        val muted = isStreamMutedSafe() || effectiveVol <= minVol
        val nowMs = SystemClock.elapsedRealtime()
        if (!force && shouldSuppressBroadcast(nowMs, lastUserSetAtMs, effectiveVol, lastUserSetTarget)) {
            if (minVol != _state.value.minVolume || maxVol != _state.value.maxVolume) {
                _state.update { it.copy(minVolume = minVol, maxVolume = maxVol) }
            }
            return
        }
        if (effectiveVol == lastUserSetTarget) {
            lastUserSetTarget = null
        }
        if (!muted && effectiveVol > minVol) {
            lastNonZeroVolume = effectiveVol
        }
        _state.update {
            it.copy(
                volume = if (muted) minVol else effectiveVol,
                minVolume = minVol,
                maxVolume = maxVol,
                isMuted = muted,
            )
        }
    }

    fun setVolume(targetVolume: Int, isFinal: Boolean = true) {
        val (minVol, maxVol, actualBefore) = readLiveVolumeBounds()
        val clamped = targetVolume.coerceIn(minVol, maxVol)
        val muted = clamped <= minVol
        val current = _state.value
        val actualMuted = isStreamMutedSafe()
        if (clamped == current.volume &&
            muted == current.isMuted &&
            actualBefore == clamped &&
            actualMuted == muted &&
            minVol == current.minVolume &&
            maxVol == current.maxVolume
        ) {
            return
        }
        if (clamped > minVol) {
            lastNonZeroVolume = clamped
        }
        lastUserSetTarget = clamped
        lastUserSetAtMs = SystemClock.elapsedRealtime()
        _state.update {
            it.copy(
                volume = clamped,
                minVolume = minVol,
                maxVolume = maxVol,
                isMuted = muted,
            )
        }

        if (audioManager.isVolumeFixed) {
            if (isFinal) {
                runCatching {
                    audioManager.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
                }
            }
            return
        }

        val appliedOk = applyStreamVolumeWithMode(
            target = clamped,
            minVol = minVol,
            maxVol = maxVol,
            muted = muted,
            mode = preferredVolumeMode,
        )
        if (!appliedOk) {
            // Immediate exception fallback to next compatible mode
            val nextMode = preferredVolumeMode.nextFallback()
            if (nextMode != null) {
                preferredVolumeMode = nextMode
                applyStreamVolumeWithMode(clamped, minVol, maxVol, muted, nextMode)
            }
        }

        pendingVerifyRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingVerifyRunnable = null
        if (isFinal && (actualBefore != clamped || actualMuted != muted)) {
            scheduleVolumeVerification(
                target = clamped,
                minVol = minVol,
                maxVol = maxVol,
                muted = muted,
                actualBefore = actualBefore,
                attempt = 0,
            )
        }
    }

    fun toggleMute() {
        val (minVol, maxVol, actualVol) = readLiveVolumeBounds()
        val current = _state.value
        val currentlyMuted = current.isMuted || isStreamMutedSafe() || actualVol <= minVol
        if (currentlyMuted) {
            val restoreLevel = lastNonZeroVolume.coerceIn(
                (minVol + 1).coerceAtMost(maxVol),
                maxVol,
            )
            setVolume(restoreLevel, isFinal = true)
        } else {
            lastNonZeroVolume = actualVol.coerceAtLeast(current.volume).coerceIn(minVol, maxVol)
            lastUserSetTarget = minVol
            lastUserSetAtMs = SystemClock.elapsedRealtime()
            _state.update {
                it.copy(
                    volume = minVol,
                    minVolume = minVol,
                    maxVolume = maxVol,
                    isMuted = true,
                )
            }
            val flags = if (preferredVolumeMode == VolumeApplyMode.DIRECT) 0 else AudioManager.FLAG_SHOW_UI
            val directOk = runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, minVol, flags)
            }.isSuccess
            val afterVol = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(actualVol)
            if (!directOk || (afterVol > minVol && !isStreamMutedSafe())) {
                runCatching {
                    audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, flags)
                }
            }
            pendingVerifyRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingVerifyRunnable = null
            scheduleVolumeVerification(
                target = minVol,
                minVol = minVol,
                maxVol = maxVol,
                muted = true,
                actualBefore = actualVol,
                attempt = 0,
            )
        }
    }

    private fun applyStreamVolumeWithMode(
        target: Int,
        minVol: Int,
        maxVol: Int,
        muted: Boolean,
        mode: VolumeApplyMode,
    ): Boolean = runCatching {
        val flags = if (mode == VolumeApplyMode.DIRECT) 0 else AudioManager.FLAG_SHOW_UI
        if (!muted && isStreamMutedSafe()) {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_UNMUTE,
                flags,
            )
        }
        when (mode) {
            VolumeApplyMode.DIRECT,
            VolumeApplyMode.WITH_UI_FLAG -> {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, flags)
                if (muted) {
                    val after = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    if (after > minVol && !isStreamMutedSafe()) {
                        audioManager.adjustStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_MUTE,
                            flags,
                        )
                    }
                }
            }

            VolumeApplyMode.ADJUST_STEP -> {
                if (muted) {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_MUTE,
                        AudioManager.FLAG_SHOW_UI,
                    )
                } else {
                    applyVolumeByStepping(target, minVol, maxVol, AudioManager.FLAG_SHOW_UI)
                }
            }
        }
        true
    }.getOrDefault(false)

    private fun applyVolumeByStepping(target: Int, minVol: Int, maxVol: Int, flags: Int) {
        val maxIterations = (maxVol - minVol).coerceIn(1, 50)
        repeat(maxIterations) {
            val current = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) }
                .getOrDefault(target)
                .coerceIn(minVol, maxVol)
            val direction = computeStepDirection(current, target)
            if (direction == 0) return
            val ok = runCatching {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, flags)
            }.isSuccess
            if (!ok) return
            val after = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) }
                .getOrDefault(current)
            if (after == current) {
                // Hardware ignored step or updates asynchronously; avoid spamming blind steps.
                return
            }
        }
    }

    private fun scheduleVolumeVerification(
        target: Int,
        minVol: Int,
        maxVol: Int,
        muted: Boolean,
        actualBefore: Int,
        attempt: Int,
    ) {
        val runnable = Runnable {
            pendingVerifyRunnable = null
            if (!isStarted) return@Runnable
            if (lastUserSetTarget != target) return@Runnable
            val (_, _, actualNow) = readLiveVolumeBounds()
            val moved = kotlin.math.abs(actualNow - target) < kotlin.math.abs(actualBefore - target)
            val reached = actualNow == target || (muted && isStreamMutedSafe())
            if (reached || moved) {
                // Working mode verified; sync state once settled.
                if (actualNow == target || attempt >= 1) {
                    lastUserSetTarget = null
                    refreshVolume(force = true)
                }
                return@Runnable
            }
            val nextMode = preferredVolumeMode.nextFallback()
            if (nextMode != null && attempt < 2) {
                preferredVolumeMode = nextMode
                applyStreamVolumeWithMode(target, minVol, maxVol, muted, nextMode)
                scheduleVolumeVerification(
                    target = target,
                    minVol = minVol,
                    maxVol = maxVol,
                    muted = muted,
                    actualBefore = actualBefore,
                    attempt = attempt + 1,
                )
            } else {
                // Unit ignores third-party volume writes; surface native OSD bar as last resort.
                runCatching {
                    audioManager.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
                }
                lastUserSetTarget = null
                refreshVolume(force = true)
            }
        }
        pendingVerifyRunnable = runnable
        val delayMs = if (attempt == 0) 140L else 190L
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun readLiveVolumeBounds(): Triple<Int, Int, Int> {
        val minVol = readMinVolume()
        val maxVol = runCatching { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
            .getOrDefault(15)
            .coerceAtLeast(minVol + 1)
        val vol = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) }
            .getOrDefault(minVol)
            .coerceIn(minVol, maxVol)
        return Triple(minVol, maxVol, vol)
    }

    private fun isStreamMutedSafe(): Boolean = runCatching {
        audioManager.isStreamMute(AudioManager.STREAM_MUSIC)
    }.getOrDefault(false)

    private fun connectBluetoothProxies() {
        if (!isStarted) return
        val adapter = bluetoothManager?.adapter ?: return
        if (!hasBluetoothConnectPermission()) return
        try {
            if (a2dpProxy == null && !a2dpProxyConnecting && adapter.isEnabled) {
                a2dpProxyConnecting = adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.A2DP)
            }
            if (headsetProxy == null && !headsetProxyConnecting && adapter.isEnabled) {
                headsetProxyConnecting = adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.HEADSET)
            }
        } catch (_: SecurityException) {
            a2dpProxyConnecting = false
            headsetProxyConnecting = false
        }
    }

    private fun disconnectBluetoothProxies() {
        a2dpProxyConnecting = false
        headsetProxyConnecting = false
        val adapter = bluetoothManager?.adapter ?: return
        runCatching {
            a2dpProxy?.let { adapter.closeProfileProxy(BluetoothProfile.A2DP, it) }
            headsetProxy?.let { adapter.closeProfileProxy(BluetoothProfile.HEADSET, it) }
        }
        a2dpProxy = null
        headsetProxy = null
    }

    private fun readInitialState(): SystemStatusState {
        val (minVol, maxVol, vol) = readLiveVolumeBounds()
        val muted = isStreamMutedSafe() || vol <= minVol
        val (netType, bars, wifiName) = readNetworkSnapshot()
        val (btStatus, btName) = readBluetoothInfo()
        return SystemStatusState(
            formattedTime = formatNow(),
            formattedDate = formatDateNow(),
            networkType = netType,
            wifiName = wifiName,
            signalBars = bars,
            bluetoothStatus = btStatus,
            bluetoothDeviceName = btName,
            volume = if (muted) minVol else vol,
            minVolume = minVol,
            maxVolume = maxVol,
            isMuted = muted,
        )
    }

    private fun readMinVolume(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { audioManager.getStreamMinVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        } else {
            0
        }

    private fun formatNow(): String {
        val formatter = if (use24HourClock) timeFormatter24 else timeFormatter12
        return LocalTime.now().format(formatter).uppercase(Locale.US)
    }

    private fun formatDateNow(): String =
        LocalDate.now().format(dateFormatter)

    private fun refreshTime() {
        _state.update {
            it.copy(
                formattedTime = formatNow(),
                formattedDate = formatDateNow(),
            )
        }
    }

    private fun readNetworkSnapshot(): Triple<NetworkType, Int, String> {
        val activeNetwork = runCatching { connectivityManager.activeNetwork }.getOrNull()
            ?: return Triple(NetworkType.OFFLINE, 0, "")
        val capabilities = runCatching {
            connectivityManager.getNetworkCapabilities(activeNetwork)
        }.getOrNull() ?: return Triple(NetworkType.OFFLINE, 0, "")
        return parseCapabilities(capabilities)
    }

    private fun updateNetworkFromCapabilities(capabilities: NetworkCapabilities) {
        val (type, bars, wifiName) = parseCapabilities(capabilities)
        _state.update { it.copy(networkType = type, signalBars = bars, wifiName = wifiName) }
    }

    private fun parseCapabilities(capabilities: NetworkCapabilities): Triple<NetworkType, Int, String> {
        val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return Triple(NetworkType.OFFLINE, 0, "")

        val type = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.CELLULAR
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkType.ETHERNET
            else -> NetworkType.OFFLINE
        }
        if (type == NetworkType.OFFLINE) return Triple(type, 0, "")

        val bars = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rssi = capabilities.signalStrength
            if (rssi == NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                4
            } else {
                when {
                    rssi >= -60 -> 4
                    rssi >= -72 -> 3
                    rssi >= -84 -> 2
                    else -> 1
                }
            }
        } else {
            4
        }

        val ssid = if (type == NetworkType.WIFI) {
            readWifiSsid(capabilities)
        } else {
            ""
        }
        return Triple(type, bars, ssid)
    }

    @Suppress("DEPRECATION")
    private fun readWifiSsid(capabilities: NetworkCapabilities): String {
        val infoFromCaps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            capabilities.transportInfo as? WifiInfo
        } else {
            null
        }
        val fromCaps = cleanWifiSsid(infoFromCaps?.ssid)
        if (fromCaps.isNotBlank()) return fromCaps

        return runCatching {
            cleanWifiSsid(wifiManager?.connectionInfo?.ssid)
        }.getOrDefault("")
    }

    private fun hasBluetoothConnectPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    @SuppressLint("MissingPermission")
    private fun extractDeviceName(intent: Intent): String {
        if (!hasBluetoothConnectPermission()) return ""
        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        } ?: return ""
        return readDeviceLabel(device)
    }

    @SuppressLint("MissingPermission")
    private fun readDeviceLabel(device: BluetoothDevice): String = try {
        val alias = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) device.alias else null
        alias?.takeIf { it.isNotBlank() } ?: device.name.orEmpty().trim()
    } catch (_: SecurityException) {
        ""
    }

    @SuppressLint("MissingPermission")
    private fun readBluetoothInfo(): Pair<BluetoothStatus, String> {
        if (!hasBluetoothConnectPermission()) return BluetoothStatus.NO_PERMISSION to ""

        val adapter = bluetoothManager?.adapter ?: return BluetoothStatus.UNAVAILABLE to ""
        return try {
            if (!adapter.isEnabled) {
                lastIntentBluetoothName = ""
                BluetoothStatus.OFF to ""
            } else {
                val a2dpDevice = a2dpProxy?.connectedDevices?.firstOrNull()
                val headsetDevice = headsetProxy?.connectedDevices?.firstOrNull()
                val proxyConnectedName = (a2dpDevice ?: headsetDevice)?.let(::readDeviceLabel).orEmpty()

                val a2dpConnected =
                    a2dpDevice != null ||
                        adapter.getProfileConnectionState(BluetoothProfile.A2DP) ==
                        BluetoothProfile.STATE_CONNECTED
                val headsetConnected =
                    headsetDevice != null ||
                        adapter.getProfileConnectionState(BluetoothProfile.HEADSET) ==
                        BluetoothProfile.STATE_CONNECTED

                if (a2dpConnected || headsetConnected) {
                    val resolvedName = proxyConnectedName.ifBlank { lastIntentBluetoothName }
                    BluetoothStatus.CONNECTED to resolvedName
                } else {
                    lastIntentBluetoothName = ""
                    BluetoothStatus.ON to ""
                }
            }
        } catch (_: SecurityException) {
            BluetoothStatus.NO_PERMISSION to ""
        }
    }

    private enum class VolumeApplyMode {
        DIRECT,
        WITH_UI_FLAG,
        ADJUST_STEP;

        fun nextFallback(): VolumeApplyMode? = when (this) {
            DIRECT -> WITH_UI_FLAG
            WITH_UI_FLAG -> ADJUST_STEP
            ADJUST_STEP -> null
        }
    }

    companion object {
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val ACTION_STREAM_MUTE_CHANGED = "android.media.STREAM_MUTE_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
        const val USER_SET_SUPPRESS_MS = 500L

        fun cleanWifiSsid(rawSsid: String?): String {
            if (rawSsid.isNullOrBlank()) return ""
            val trimmed = rawSsid.trim().removePrefix("\"").removeSuffix("\"").trim()
            if (trimmed.isEmpty()) return ""
            val lower = trimmed.lowercase(Locale.US)
            if (lower == "<unknown ssid>" || lower == "unknown ssid" || lower == "0x") {
                return ""
            }
            return trimmed
        }

        fun computeVolumeFraction(
            volume: Int,
            minVolume: Int,
            maxVolume: Int,
            isMuted: Boolean,
        ): Float {
            if (isMuted) return 0f
            val span = (maxVolume - minVolume).coerceAtLeast(1)
            return ((volume - minVolume).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        fun computeStepDirection(currentVolume: Int, targetVolume: Int): Int = when {
            targetVolume > currentVolume -> AudioManager.ADJUST_RAISE
            targetVolume < currentVolume -> AudioManager.ADJUST_LOWER
            else -> 0
        }

        fun shouldSuppressBroadcast(
            nowMs: Long,
            lastUserSetAtMs: Long,
            receivedVolume: Int,
            lastUserSetTarget: Int?,
        ): Boolean {
            if (lastUserSetTarget == null) return false
            if (receivedVolume == lastUserSetTarget) return false
            return (nowMs - lastUserSetAtMs) in 0L..USER_SET_SUPPRESS_MS
        }
    }
}
