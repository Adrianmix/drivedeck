package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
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
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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
    val networkType: NetworkType = NetworkType.OFFLINE,
    val signalBars: Int = 0,
    val bluetoothStatus: BluetoothStatus = BluetoothStatus.OFF,
    val volume: Int = 0,
    val minVolume: Int = 0,
    val maxVolume: Int = 15,
    val isMuted: Boolean = false,
)

class SystemStatusMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val bluetoothManager =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private val timeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault())

    private val _state = MutableStateFlow(readInitialState())
    val state: StateFlow<SystemStatusState> = _state.asStateFlow()

    private var isStarted = false
    private var lastNonZeroVolume: Int = (_state.value.volume).coerceAtLeast(1)

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_LOCALE_CHANGED -> refreshTime()

                ACTION_VOLUME_CHANGED,
                ACTION_STREAM_MUTE_CHANGED -> refreshVolume()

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

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshNetwork()
        }

        override fun onLost(network: Network) {
            refreshNetwork()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            updateNetworkFromCapabilities(networkCapabilities)
        }
    }

    fun start() {
        if (isStarted) return
        isStarted = true

        refreshAll()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
            addAction(ACTION_VOLUME_CHANGED)
            addAction(ACTION_STREAM_MUTE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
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

        runCatching { appContext.unregisterReceiver(systemReceiver) }
        runCatching { appContext.contentResolver.unregisterContentObserver(volumeContentObserver) }
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
    }

    fun refreshAll() {
        refreshTime()
        refreshVolume()
        refreshNetwork()
        refreshBluetooth()
    }

    fun refreshBluetooth() {
        val status = readBluetoothStatus()
        _state.update { it.copy(bluetoothStatus = status) }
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

    private fun readInitialState(): SystemStatusState {
        val minVol = readMinVolume()
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val vol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(minVol, maxVol)
        val muted = audioManager.isStreamMute(AudioManager.STREAM_MUSIC) || vol <= minVol
        val (netType, bars) = readNetworkPair()
        return SystemStatusState(
            formattedTime = formatNow(),
            networkType = netType,
            signalBars = bars,
            bluetoothStatus = readBluetoothStatus(),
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

    private fun formatNow(): String = LocalTime.now().format(timeFormatter).uppercase(Locale.getDefault())

    private fun refreshTime() {
        _state.update { it.copy(formattedTime = formatNow()) }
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

    private fun refreshNetwork() {
        val (type, bars) = readNetworkPair()
        _state.update { it.copy(networkType = type, signalBars = bars) }
    }

    private fun readNetworkPair(): Pair<NetworkType, Int> {
        val activeNetwork = runCatching { connectivityManager.activeNetwork }.getOrNull()
            ?: return NetworkType.OFFLINE to 0
        val capabilities = runCatching {
            connectivityManager.getNetworkCapabilities(activeNetwork)
        }.getOrNull() ?: return NetworkType.OFFLINE to 0
        return parseCapabilities(capabilities)
    }

    private fun updateNetworkFromCapabilities(capabilities: NetworkCapabilities) {
        val (type, bars) = parseCapabilities(capabilities)
        _state.update { it.copy(networkType = type, signalBars = bars) }
    }

    private fun parseCapabilities(capabilities: NetworkCapabilities): Pair<NetworkType, Int> {
        val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return NetworkType.OFFLINE to 0

        val type = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.CELLULAR
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkType.ETHERNET
            else -> NetworkType.OFFLINE
        }
        if (type == NetworkType.OFFLINE) return type to 0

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
        return type to bars
    }

    @SuppressLint("MissingPermission")
    private fun readBluetoothStatus(): BluetoothStatus {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return BluetoothStatus.NO_PERMISSION
        }

        val adapter = bluetoothManager?.adapter ?: return BluetoothStatus.UNAVAILABLE
        return try {
            if (!adapter.isEnabled) {
                BluetoothStatus.OFF
            } else {
                val a2dpConnected =
                    adapter.getProfileConnectionState(BluetoothProfile.A2DP) ==
                        BluetoothProfile.STATE_CONNECTED
                val headsetConnected =
                    adapter.getProfileConnectionState(BluetoothProfile.HEADSET) ==
                        BluetoothProfile.STATE_CONNECTED
                if (a2dpConnected || headsetConnected) {
                    BluetoothStatus.CONNECTED
                } else {
                    BluetoothStatus.ON
                }
            }
        } catch (_: SecurityException) {
            BluetoothStatus.NO_PERMISSION
        }
    }

    companion object {
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val ACTION_STREAM_MUTE_CHANGED = "android.media.STREAM_MUTE_CHANGED_ACTION"
    }
}
