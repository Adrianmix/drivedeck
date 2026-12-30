package com.example.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.audiofx.Visualizer
import android.os.SystemClock
import com.example.system.DevicePerformance
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

enum class VisualizerCaptureStatus {
    IDLE,
    ACTIVE,
    PERMISSION_NEEDED,
    UNAVAILABLE,
}

data class AudioSpectrumState(
    val bands: List<Float> = List(AudioVisualizerMonitor.DEFAULT_BAND_COUNT) { 0f },
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val trebleEnergy: Float = 0f,
    val overallEnergy: Float = 0f,
    val isLiveActive: Boolean = false,
    val hasPermission: Boolean = false,
    val captureStatus: VisualizerCaptureStatus = VisualizerCaptureStatus.IDLE,
)

class AudioVisualizerMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val _state = MutableStateFlow(
        AudioSpectrumState(
            hasPermission = hasAudioPermission(),
            captureStatus = if (hasAudioPermission()) VisualizerCaptureStatus.IDLE else VisualizerCaptureStatus.PERMISSION_NEEDED,
        ),
    )
    val state: StateFlow<AudioSpectrumState> = _state.asStateFlow()

    private val workerExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "drivedeck-visualizer").apply { isDaemon = true }
    }
    @Volatile
    private var isReleased = false
    private var visualizer: Visualizer? = null
    private var attachedSessionId: Int = 0
    @Volatile
    private var preferredSessionId: Int = 0
    @Volatile
    private var isStarted = false
    @Volatile
    private var isPlaybackActive = false
    private var consecutiveFailures = 0
    private var lastFailureRealtimeMs = 0L
    private var lastPermissionGranted = hasAudioPermission()
    private val smoothedBands = FloatArray(DEFAULT_BAND_COUNT)
    private val lastEmittedBands = FloatArray(DEFAULT_BAND_COUNT)
    private val rawBandBuffer = FloatArray(DEFAULT_BAND_COUNT)
    private val isLowRamDevice: Boolean = DevicePerformance.isLowRamDevice(appContext)
    @Volatile
    private var lastWaveformEnergy = 0f

    private val captureListener = object : Visualizer.OnDataCaptureListener {
        override fun onWaveFormDataCapture(
            visualizer: Visualizer?,
            waveform: ByteArray?,
            samplingRate: Int,
        ) {
            if (waveform == null || waveform.isEmpty()) return
            val energy = computeWaveformEnergy(waveform)
            lastWaveformEnergy = if (energy > lastWaveformEnergy) {
                lastWaveformEnergy + (energy - lastWaveformEnergy) * ATTACK_FACTOR
            } else {
                lastWaveformEnergy + (energy - lastWaveformEnergy) * DECAY_FACTOR
            }
        }

        override fun onFftDataCapture(
            visualizer: Visualizer?,
            fft: ByteArray?,
            samplingRate: Int,
        ) {
            if (fft == null || fft.isEmpty()) return
            extractFftBandsInto(fft, rawBandBuffer)
            val waveEnergy = lastWaveformEnergy
            var hasEnergy = waveEnergy > 0.03f

            for (i in smoothedBands.indices) {
                val raw = rawBandBuffer[i]
                if (!hasEnergy && raw > 0.02f) {
                    hasEnergy = true
                }
                // Blend waveform amplitude into bass/lower-mids when FFT bins are sparse
                val waveLift = when {
                    i < 3 -> waveEnergy * 0.85f
                    i < 6 -> waveEnergy * 0.55f
                    else -> waveEnergy * 0.25f
                }
                val target = maxOf(raw, waveLift).coerceIn(0f, 1f)
                val prev = smoothedBands[i]
                // Fast attack for crisp beat response, smooth decay for soft glowing shadow
                val blend = if (target > prev) ATTACK_FACTOR else DECAY_FACTOR
                smoothedBands[i] = (prev + (target - prev) * blend).coerceIn(0f, 1f)
            }

            val bass = averageRange(smoothedBands, 0, 4)
            val mid = averageRange(smoothedBands, 4, 8)
            val treble = averageRange(smoothedBands, 8, DEFAULT_BAND_COUNT)
            val overall = (bass * 0.48f + mid * 0.34f + treble * 0.18f).coerceIn(0f, 1f)

            val prevState = _state.value
            val liveNow = hasEnergy || (prevState.isLiveActive && overall > 0.02f)
            val statusNow = if (liveNow) VisualizerCaptureStatus.ACTIVE else VisualizerCaptureStatus.IDLE
            var deltaExceeded = liveNow != prevState.isLiveActive || statusNow != prevState.captureStatus
            if (!deltaExceeded) {
                for (i in smoothedBands.indices) {
                    if (abs(smoothedBands[i] - lastEmittedBands[i]) >= MIN_BAND_EMIT_DELTA) {
                        deltaExceeded = true
                        break
                    }
                }
            }
            if (!deltaExceeded) return

            smoothedBands.copyInto(lastEmittedBands)
            val listCopy = smoothedBands.toList()
            _state.update {
                it.copy(
                    bands = listCopy,
                    bassEnergy = bass,
                    midEnergy = mid,
                    trebleEnergy = treble,
                    overallEnergy = overall,
                    isLiveActive = liveNow,
                    hasPermission = true,
                    captureStatus = statusNow,
                )
            }
        }
    }

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

    fun start() {
        isStarted = true
        scheduleRefresh()
    }

    fun setPlaybackActive(playing: Boolean) {
        val changed = isPlaybackActive != playing
        isPlaybackActive = playing
        scheduleRefresh(resetFailures = playing && changed)
    }

    fun onMediaSessionChanged() {
        scheduleRefresh(resetFailures = true, clearCooldown = true)
    }

    /**
     * Attaches the visualizer directly to a specific playback session ID (e.g., DriveDeck's
     * built-in ExoPlayer session) or resets to the global output mix (`0`) for external players.
     */
    fun setAudioSessionId(sessionId: Int) {
        val normalized = if (sessionId > 0) sessionId else 0
        if (preferredSessionId == normalized) return
        preferredSessionId = normalized
        scheduleRefresh(resetFailures = true, clearCooldown = true, reattachIfDifferent = true)
    }

    fun onPermissionUpdated() {
        scheduleRefresh(resetFailuresOnPermissionGrant = true)
    }

    fun stop() {
        isStarted = false
        if (isReleased) return
        runCatching {
            workerExecutor.execute {
                releaseVisualizer()
                resetLevels()
            }
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        isStarted = false
        runCatching {
            workerExecutor.execute {
                releaseVisualizer()
                resetLevels()
            }
            workerExecutor.shutdown()
        }
    }

    private fun scheduleRefresh(
        resetFailures: Boolean = false,
        clearCooldown: Boolean = false,
        reattachIfDifferent: Boolean = false,
        resetFailuresOnPermissionGrant: Boolean = false,
    ) {
        if (isReleased) return
        runCatching {
            workerExecutor.execute {
                if (isReleased) return@execute
                if (resetFailures) {
                    consecutiveFailures = 0
                }
                if (clearCooldown) {
                    lastFailureRealtimeMs = 0L
                }
                if (resetFailuresOnPermissionGrant) {
                    val grantedNow = hasAudioPermission()
                    if (grantedNow && !lastPermissionGranted) {
                        consecutiveFailures = 0
                        lastFailureRealtimeMs = 0L
                    }
                    lastPermissionGranted = grantedNow
                }
                if (reattachIfDifferent && visualizer != null && attachedSessionId != preferredSessionId) {
                    releaseVisualizer()
                }
                refreshState()
            }
        }
    }

    private fun isAudioActive(): Boolean =
        isPlaybackActive || runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)

    private fun refreshState() {
        if (isReleased) {
            releaseVisualizer()
            return
        }
        val granted = hasAudioPermission()
        lastPermissionGranted = granted
        if (!granted) {
            releaseVisualizer()
            resetLevels(VisualizerCaptureStatus.PERMISSION_NEEDED)
            _state.update {
                it.copy(
                    hasPermission = false,
                    captureStatus = VisualizerCaptureStatus.PERMISSION_NEEDED,
                )
            }
            return
        }

        _state.update { it.copy(hasPermission = true) }

        val shouldCapture = isStarted && isAudioActive()
        if (!shouldCapture) {
            releaseVisualizer()
            resetLevels(VisualizerCaptureStatus.IDLE)
            return
        }

        if (visualizer != null) return

        val now = SystemClock.elapsedRealtime()
        if (consecutiveFailures >= MAX_TRANSIENT_RETRIES &&
            (now - lastFailureRealtimeMs) < RETRY_COOLDOWN_MS
        ) {
            return
        }

        val initialized = tryCreateVisualizer()
        if (initialized != null) {
            visualizer = initialized
            consecutiveFailures = 0
            _state.update {
                it.copy(
                    hasPermission = true,
                    captureStatus = VisualizerCaptureStatus.IDLE,
                )
            }
        } else {
            consecutiveFailures++
            lastFailureRealtimeMs = now
            releaseVisualizer()
            _state.update {
                it.copy(
                    isLiveActive = false,
                    captureStatus = VisualizerCaptureStatus.UNAVAILABLE,
                )
            }
        }
    }

    private fun tryCreateVisualizer(): Visualizer? {
        val sizeRange = runCatching { Visualizer.getCaptureSizeRange() }.getOrNull() ?: return null
        if (sizeRange.size < 2) return null
        val minSize = sizeRange[0].coerceAtLeast(128)
        val maxSize = sizeRange[1].coerceAtLeast(minSize)
        val candidates = (if (isLowRamDevice) listOf(256, 128, minSize) else listOf(512, 256, 128, minSize))
            .map { it.coerceIn(minSize, maxSize) }
            .distinct()
        val maxRate = runCatching { Visualizer.getMaxCaptureRate() }.getOrDefault(20_000)
        val capRate = if (isLowRamDevice) 15_000 else 20_000
        val captureRate = (maxRate * 3 / 4).coerceIn(2_000, capRate)

        val sessionCandidates = if (preferredSessionId > 0) {
            listOf(preferredSessionId, 0)
        } else {
            listOf(0)
        }

        for (sessionId in sessionCandidates) {
            for (captureSizeCandidate in candidates) {
                var instance: Visualizer? = null
                val ok = runCatching {
                    instance = Visualizer(sessionId).apply {
                        captureSize = captureSizeCandidate
                        runCatching { scalingMode = Visualizer.SCALING_MODE_NORMALIZED }
                        runCatching { measurementMode = Visualizer.MEASUREMENT_MODE_NONE }
                        setDataCaptureListener(
                            captureListener,
                            captureRate,
                            true,
                            true,
                        )
                        enabled = true
                    }
                }.isSuccess
                if (ok && instance != null) {
                    attachedSessionId = sessionId
                    return instance
                }
                runCatching {
                    instance?.enabled = false
                    instance?.release()
                }
            }
        }
        return null
    }

    private fun releaseVisualizer() {
        visualizer?.let { instance ->
            runCatching {
                instance.enabled = false
                instance.release()
            }
        }
        visualizer = null
        attachedSessionId = 0
    }

    private fun resetLevels(
        nextStatus: VisualizerCaptureStatus = if (hasAudioPermission()) {
            VisualizerCaptureStatus.IDLE
        } else {
            VisualizerCaptureStatus.PERMISSION_NEEDED
        },
    ) {
        smoothedBands.fill(0f)
        lastEmittedBands.fill(0f)
        lastWaveformEnergy = 0f
        val current = _state.value
        if (!current.isLiveActive &&
            current.overallEnergy == 0f &&
            current.bassEnergy == 0f &&
            current.midEnergy == 0f &&
            current.trebleEnergy == 0f &&
            current.captureStatus == nextStatus
        ) {
            return
        }
        _state.update {
            it.copy(
                bands = ZERO_BANDS,
                bassEnergy = 0f,
                midEnergy = 0f,
                trebleEnergy = 0f,
                overallEnergy = 0f,
                isLiveActive = false,
                captureStatus = nextStatus,
            )
        }
    }

    companion object {
        const val DEFAULT_BAND_COUNT = 12
        private val ZERO_BANDS: List<Float> = List(DEFAULT_BAND_COUNT) { 0f }
        private const val ATTACK_FACTOR = 0.82f
        private const val DECAY_FACTOR = 0.24f
        private const val MAX_TRANSIENT_RETRIES = 3
        private const val RETRY_COOLDOWN_MS = 12_000L
        private const val MIN_BAND_EMIT_DELTA = 0.004f

        /**
         * Computes normalized amplitude energy (0f..1f) from Android's unsigned 8-bit PCM
         * waveform array (0..255 centered at 128).
         */
        fun computeWaveformEnergy(waveformBytes: ByteArray): Float {
            if (waveformBytes.isEmpty()) return 0f
            var sumSq = 0.0
            var peak = 0.0
            for (b in waveformBytes) {
                val amp = abs((b.toInt() and 0xFF) - 128) / 128.0
                sumSq += amp * amp
                if (amp > peak) peak = amp
            }
            val rms = sqrt(sumSq / waveformBytes.size.toDouble())
            val blended = rms * 0.65 + peak * 0.35
            if (blended < 0.01) return 0f
            return (blended * 2.25).toFloat().coerceIn(0f, 1f)
        }

        /**
         * Converts Android's packed FFT byte array ([DC, Nyquist, re1, im1, re2, im2, ...])
         * into logarithmically spaced equalizer bands normalized to 0f..1f.
         */
        fun extractFftBands(fftBytes: ByteArray, bandCount: Int = DEFAULT_BAND_COUNT): List<Float> {
            val safeCount = bandCount.coerceAtLeast(1)
            val buffer = FloatArray(safeCount)
            extractFftBandsInto(fftBytes, buffer)
            return buffer.toList()
        }

        /**
         * Zero-allocation variant of [extractFftBands] writing directly into [out].
         */
        fun extractFftBandsInto(fftBytes: ByteArray, out: FloatArray) {
            val safeCount = out.size
            if (safeCount == 0) return
            val binCount = (fftBytes.size / 2) - 1
            if (binCount <= 0) {
                out.fill(0f)
                return
            }

            val minBin = 1
            val maxBin = binCount.coerceAtLeast(minBin + 1)
            val logSpan = maxBin.toDouble() / minBin.toDouble()

            for (band in 0 until safeCount) {
                val startRatio = band.toDouble() / safeCount.toDouble()
                val endRatio = (band + 1).toDouble() / safeCount.toDouble()
                val startBin = (minBin * logSpan.pow(startRatio)).toInt().coerceIn(minBin, binCount)
                val rawEndBin = (minBin * logSpan.pow(endRatio)).toInt().coerceIn(startBin, binCount)
                val endBin = if (rawEndBin == startBin) startBin else rawEndBin

                var peak = 0.0
                for (bin in startBin..endBin) {
                    val idx = bin * 2
                    if (idx + 1 >= fftBytes.size) break
                    val real = fftBytes[idx].toDouble()
                    val imag = fftBytes[idx + 1].toDouble()
                    val mag = hypot(real, imag)
                    if (mag > peak) peak = mag
                }

                // Noise gate keeps true silence at 0 while lifting real music peaks cleanly
                if (peak < 1.2) {
                    out[band] = 0f
                } else {
                    val bandBoost = 1.08 + (band.toDouble() / safeCount.toDouble()) * 0.72
                    val normalized = (ln(1.0 + peak * 0.90) / ln(1.0 + 128.0 * 0.90)) * bandBoost
                    out[band] = normalized.toFloat().coerceIn(0f, 1f)
                }
            }
        }

        private fun averageRange(values: FloatArray, startInclusive: Int, endExclusive: Int): Float {
            if (values.isEmpty() || startInclusive >= endExclusive) return 0f
            val safeStart = startInclusive.coerceIn(0, values.size)
            val safeEnd = endExclusive.coerceIn(safeStart, values.size)
            if (safeStart == safeEnd) return 0f
            var sum = 0f
            for (i in safeStart until safeEnd) sum += values[i]
            return (sum / (safeEnd - safeStart)).coerceIn(0f, 1f)
        }
    }
}
