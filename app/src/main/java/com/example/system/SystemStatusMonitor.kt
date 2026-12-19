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
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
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
    private var lastIntentBluetoothName: String = ""

    private val _state = MutableStateFlow(readInitialState())
    val state: StateFlow<SystemStatusState> = _state.asStateFlow()

    private var isStarted = false
    private var lastNonZeroVolume: Int = (_state.value.volume).coerceAtLeast(1)

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dpProxy = proxy as? BluetoothA2dp
                BluetoothProfile.HEADSET -> headsetProxy = proxy as? BluetoothHeadset
            }
            refreshBluetooth()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dpProxy = null
                BluetoothProfile.HEADSET -> headsetProxy = null
            }
            refreshBluetooth()
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_LOCALE_CHANGED -> refreshTime()

                ACTION_VOLUME_CHANGED,
                ACTION_STREAM_MUTE_CHANGED -> refreshVolume()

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
        override fun onChange(selfChange: Boolean) {
            refreshVolume()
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

    fun setVolume(targetVolume: Int) {
        val current = _state.value
        val clamped = targetVolume.coerceIn(current.minVolume, current.maxVolume)
        val muted = clamped <= current.minVolume
        if (clamped == current.volume && muted == current.isMuted) {
            return
        }
        if (clamped > current.minVolume) {
            lastNonZeroVolume = clamped
        }
        _state.update { it.copy(volume = clamped, isMuted = muted) }
        runCatching {
            if (!muted && audioManager.isStreamMute(AudioManager.STREAM_MUSIC)) {
                audioManager.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_UNMUTE,
                    0,
                )
            }
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
        }
    }

    fun toggleMute() {
        val current = _state.value
        val shouldUnmute = current.isMuted || current.volume <= current.minVolume
        if (shouldUnmute) {
            val restoreLevel = lastNonZeroVolume.coerceIn(
                (current.minVolume + 1).coerceAtMost(current.maxVolume),
                current.maxVolume,
            )
            setVolume(restoreLevel)
        } else {
            lastNonZeroVolume = current.volume
            _state.update { it.copy(volume = current.minVolume, isMuted = true) }
            runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, current.minVolume, 0)
            }
        }
    }

    private fun connectBluetoothProxies() {
        val adapter = bluetoothManager?.adapter ?: return
        if (!hasBluetoothConnectPermission()) return
        try {
            if (a2dpProxy == null && adapter.isEnabled) {
                adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.A2DP)
            }
            if (headsetProxy == null && adapter.isEnabled) {
                adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.HEADSET)
            }
        } catch (_: SecurityException) {
            // Permission revoked mid-session
        }
    }

    private fun disconnectBluetoothProxies() {
        val adapter = bluetoothManager?.adapter ?: return
        runCatching {
            a2dpProxy?.let { adapter.closeProfileProxy(BluetoothProfile.A2DP, it) }
            headsetProxy?.let { adapter.closeProfileProxy(BluetoothProfile.HEADSET, it) }
        }
        a2dpProxy = null
        headsetProxy = null
    }

    private fun readInitialState(): SystemStatusState {
        val minVol = readMinVolume()
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val vol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(minVol, maxVol)
        val muted = audioManager.isStreamMute(AudioManager.STREAM_MUSIC) || vol <= minVol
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
            audioManager.getStreamMinVolume(AudioManager.STREAM_MUSIC)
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

    private fun refreshVolume() {
        val minVol = readMinVolume()
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val vol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(minVol, maxVol)
        val muted = audioManager.isStreamMute(AudioManager.STREAM_MUSIC) || vol <= minVol
        if (!muted && vol > minVol) {
            lastNonZeroVolume = vol
        }
        _state.update {
            it.copy(
                volume = if (muted) minVol else vol,
                minVolume = minVol,
                maxVolume = maxVol,
                isMuted = muted,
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

    companion object {
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val ACTION_STREAM_MUTE_CHANGED = "android.media.STREAM_MUTE_CHANGED_ACTION"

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
    }
}
