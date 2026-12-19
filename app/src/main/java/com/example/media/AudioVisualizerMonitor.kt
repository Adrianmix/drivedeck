package com.example.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

data class AudioSpectrumState(
    val bands: List<Float> = List(AudioVisualizerMonitor.DEFAULT_BAND_COUNT) { 0f },
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val trebleEnergy: Float = 0f,
    val overallEnergy: Float = 0f,
    val isLiveActive: Boolean = false,
    val hasPermission: Boolean = false,
)

class AudioVisualizerMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val _state = MutableStateFlow(
        AudioSpectrumState(hasPermission = hasAudioPermission()),
    )
    val state: StateFlow<AudioSpectrumState> = _state.asStateFlow()

    private var visualizer: Visualizer? = null
    private var isStarted = false
    private var isPlaybackActive = false
    private var visualizerUnavailable = false
    private var lastPermissionGranted = hasAudioPermission()
    private val smoothedBands = FloatArray(DEFAULT_BAND_COUNT)
    private val rawBandBuffer = FloatArray(DEFAULT_BAND_COUNT)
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
            val listCopy = smoothedBands.toList()

            _state.update {
                it.copy(
                    bands = listCopy,
                    bassEnergy = bass,
                    midEnergy = mid,
                    trebleEnergy = treble,
                    overallEnergy = overall,
                    isLiveActive = hasEnergy || (it.isLiveActive && overall > 0.025f),
                    hasPermission = true,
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
        refreshState()
    }

    fun setPlaybackActive(playing: Boolean) {
        if (isPlaybackActive == playing) return
        isPlaybackActive = playing
        refreshState()
    }

    fun onPermissionUpdated() {
        val grantedNow = hasAudioPermission()
        if (grantedNow && !lastPermissionGranted) {
            // Permission just transitioned denied -> granted; allow a fresh init attempt
            visualizerUnavailable = false
        }
        lastPermissionGranted = grantedNow
        refreshState()
    }

    fun stop() {
        isStarted = false
        releaseVisualizer()
        resetLevels()
    }

    private fun isAudioActive(): Boolean =
        isPlaybackActive || runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)

    private fun refreshState() {
        val granted = hasAudioPermission()
        lastPermissionGranted = granted
        _state.update { it.copy(hasPermission = granted) }

        val shouldCapture = isStarted && isAudioActive() && granted
        if (!shouldCapture) {
            releaseVisualizer()
            if (!isAudioActive() || !granted) {
                resetLevels()
            }
            return
        }

        if (visualizer != null || visualizerUnavailable) return

        if (!isVisualizerEffectAvailable()) {
            visualizerUnavailable = true
            _state.update { it.copy(isLiveActive = false) }
            return
        }

        runCatching {
            val sizeRange = Visualizer.getCaptureSizeRange()
            val desiredSize = 512.coerceIn(sizeRange[0], sizeRange[1])
            val maxRate = Visualizer.getMaxCaptureRate()
            val captureRate = (maxRate * 3 / 4).coerceIn(2_000, 20_000)

            val instance = Visualizer(0).apply {
                captureSize = desiredSize
                scalingMode = Visualizer.SCALING_MODE_NORMALIZED
                setDataCaptureListener(
                    captureListener,
                    captureRate,
                    true,
                    true,
                )
                enabled = true
            }
            visualizer = instance
        }.onFailure {
            // Latch unavailable so devices/emulators that reject output-mix Visualizer
            // never repeatedly spam AudioFlinger / JNI errors into logcat.
            visualizerUnavailable = true
            releaseVisualizer()
            _state.update { it.copy(isLiveActive = false) }
        }
    }

    private fun isVisualizerEffectAvailable(): Boolean = runCatching {
        val effects = AudioEffect.queryEffects()
        effects?.any { it.type == EFFECT_TYPE_VISUALIZER_UUID } == true
    }.getOrDefault(false)

    private fun releaseVisualizer() {
        visualizer?.let { instance ->
            runCatching {
                instance.enabled = false
                instance.release()
            }
        }
        visualizer = null
    }

    private fun resetLevels() {
        smoothedBands.fill(0f)
        lastWaveformEnergy = 0f
        val current = _state.value
        if (!current.isLiveActive &&
            current.overallEnergy == 0f &&
            current.bassEnergy == 0f &&
            current.midEnergy == 0f &&
            current.trebleEnergy == 0f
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
            )
        }
    }

    companion object {
        const val DEFAULT_BAND_COUNT = 12
        private val ZERO_BANDS: List<Float> = List(DEFAULT_BAND_COUNT) { 0f }
        private val EFFECT_TYPE_VISUALIZER_UUID: UUID =
            UUID.fromString("e46b26a0-dddd-11db-8afd-0002a5d5c51b")
        private const val ATTACK_FACTOR = 0.78f
        private const val DECAY_FACTOR = 0.28f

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
            if (blended < 0.015) return 0f
            return (blended * 1.85).toFloat().coerceIn(0f, 1f)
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
                    val bandBoost = 1.0 + (band.toDouble() / safeCount.toDouble()) * 0.65
                    val normalized = (ln(1.0 + peak * 0.72) / ln(1.0 + 128.0 * 0.72)) * bandBoost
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
