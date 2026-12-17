package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.audiofx.Visualizer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioEngine(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var androidVisualizer: Visualizer? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0)
    val currentPosition: StateFlow<Int> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0)
    val duration: StateFlow<Int> = _duration.asStateFlow()

    private val _frequencyData = MutableStateFlow(FloatArray(32) { 0.05f })
    val frequencyData: StateFlow<FloatArray> = _frequencyData.asStateFlow()

    private val _visualizerError = MutableStateFlow<String?>(null)
    val visualizerError: StateFlow<String?> = _visualizerError.asStateFlow()

    private var smoothedFrequencyData = FloatArray(32) { 0.05f }

    private var playbackJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private fun applySmoothing(target: FloatArray): FloatArray {
        val n = 32
        val result = FloatArray(n)
        for (i in 0 until n) {
            val t = target.getOrElse(i) { 0.10f }.coerceIn(0.08f, 1f)
            val cur = smoothedFrequencyData.getOrElse(i) { 0.10f }
            // Fast attack keeps transients lively; slower release avoids flicker.
            val coeff = if (t > cur) 0.72f else 0.20f
            result[i] = (cur + (t - cur) * coeff).coerceIn(0.08f, 1f)
        }
        smoothedFrequencyData = result
        return result
    }

    fun loadAudio(uri: Uri?) {
        release()
        if (uri == null) return
        _visualizerError.value = null
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, uri)
                prepare()
                _duration.value = duration
                setOnCompletionListener {
                    _isPlaying.value = false
                    _currentPosition.value = 0
                    _frequencyData.value = FloatArray(32) { 0.05f }
                    stopAudioVisualizer()
                }
            }
            setupAndroidVisualizer()
        } catch (e: Exception) {
            Log.e("AudioEngine", "Error loading audio", e)
            _visualizerError.value = "Failed to load audio: ${e.localizedMessage}"
        }
    }

    private fun setupAndroidVisualizer() {
        val mp = mediaPlayer ?: return
        try {
            val audioSessionId = mp.audioSessionId
            if (audioSessionId != 0) {
                androidVisualizer = Visualizer(audioSessionId).apply {
                    captureSize = Visualizer.getCaptureSizeRange()[1]
                    setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(visualizer: Visualizer?, waveform: ByteArray?, samplingRate: Int) {}
                        override fun onFftDataCapture(visualizer: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                            if (fft != null && fft.isNotEmpty() && _isPlaying.value) {
                                val n = 32
                                val out = FloatArray(n)
                                // Decode Android's interleaved FFT bins into logarithmic bands.
                                val maxBin = (fft.size / 2 - 1).coerceAtLeast(2)
                                val minLog = kotlin.math.ln(1.0)
                                val maxLog = kotlin.math.ln(maxBin.toDouble())
                                val raw = FloatArray(n)
                                var totalEnergy = 0.0
                                var totalSamples = 0

                                for (i in 0 until n) {
                                    val lowEdge = kotlin.math.exp(minLog + (maxLog - minLog) * i / n)
                                    val highEdge = kotlin.math.exp(minLog + (maxLog - minLog) * (i + 1) / n)
                                    val firstBin = lowEdge.toInt().coerceIn(1, maxBin)
                                    val lastBin = kotlin.math.ceil(highEdge).toInt()
                                        .coerceIn(firstBin + 1, maxBin + 1)
                                    var peak = 0.0
                                    var sum = 0.0
                                    var samples = 0
                                    for (bin in firstBin until lastBin) {
                                        val reIndex = bin * 2
                                        val imIndex = reIndex + 1
                                        if (imIndex < fft.size) {
                                            val re = fft[reIndex].toInt().toDouble()
                                            val im = fft[imIndex].toInt().toDouble()
                                            val magnitude = kotlin.math.sqrt(re * re + im * im)
                                            peak = maxOf(peak, magnitude)
                                            sum += magnitude * magnitude
                                            samples++
                                        }
                                    }
                                    val rms = if (samples == 0) 0.0 else kotlin.math.sqrt(sum / samples)
                                    val magnitude = peak * 0.68 + rms * 0.32
                                    raw[i] = (kotlin.math.sqrt(magnitude / 48.0)).toFloat()
                                        .coerceIn(0f, 1f)
                                    totalEnergy += sum
                                    totalSamples += samples
                                }

                                // A small broadband component keeps quiet frequency bands visibly
                                // responsive, while local energy still determines each bar's shape.
                                val globalLevel = if (totalSamples > 0) {
                                    kotlin.math.sqrt(totalEnergy / totalSamples / 48.0).toFloat()
                                        .coerceIn(0f, 1f)
                                } else 0f
                                for (i in 0 until n) {
                                    val left = if (i > 0) raw[i - 1] * 0.62f else raw[i] * 0.35f
                                    val right = if (i < n - 1) raw[i + 1] * 0.62f else raw[i] * 0.35f
                                    val neighborhood = maxOf(raw[i], left, right)
                                    val broadband = globalLevel * 0.18f
                                    out[i] = (0.055f + neighborhood * 0.78f + broadband)
                                        .coerceIn(0.055f, 1f)
                                }
                                _frequencyData.value = applySmoothing(out)
                            }
                        }
                    }, Visualizer.getMaxCaptureRate() / 2, false, true)
                    enabled = true
                }
            } else {
                _visualizerError.value = "Warning: Invalid audio session ID for visualizer."
            }
        } catch (e: Throwable) {
            Log.e("AudioEngine", "Android Visualizer initialization error: ${e.localizedMessage}", e)
            _visualizerError.value = "Visualizer not supported or permission denied: ${e.localizedMessage}"
            androidVisualizer = null
        }
    }

    private fun stopAudioVisualizer() {
        try {
            androidVisualizer?.enabled = false
            androidVisualizer?.release()
            androidVisualizer = null
        } catch (e: Exception) {
            // ignore
        }
    }

    fun play() {
        val mp = mediaPlayer ?: return
        try {
            if (!mp.isPlaying) {
                mp.start()
                _isPlaying.value = true
                androidVisualizer?.enabled = true
                startPlaybackTicker()
            }
        } catch (e: Exception) {
            Log.e("AudioEngine", "Error starting playback", e)
        }
    }

    fun pause() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                }
            }
            _isPlaying.value = false
            _frequencyData.value = FloatArray(32) { 0.05f }
            smoothedFrequencyData = FloatArray(32) { 0.05f }
            playbackJob?.cancel()
            androidVisualizer?.enabled = false
        } catch (e: Exception) {
            Log.e("AudioEngine", "Error pausing playback", e)
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                    it.prepare()
                }
                it.seekTo(0)
            }
            _isPlaying.value = false
            _currentPosition.value = 0
            _frequencyData.value = FloatArray(32) { 0.05f }
            smoothedFrequencyData = FloatArray(32) { 0.05f }
            playbackJob?.cancel()
            androidVisualizer?.enabled = false
        } catch (e: Exception) {
            Log.e("AudioEngine", "Error stopping playback", e)
        }
    }

    fun seekTo(positionMs: Int) {
        try {
            mediaPlayer?.seekTo(positionMs)
            _currentPosition.value = positionMs
        } catch (e: Exception) {
            Log.e("AudioEngine", "Error seeking", e)
        }
    }

    fun setVolume(volume: Float) {
        try {
            mediaPlayer?.setVolume(volume, volume)
        } catch (e: Exception) {
            Log.e("AudioEngine", "Error setting volume", e)
        }
    }

    private fun startPlaybackTicker() {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            while (isActive && (_isPlaying.value)) {
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        _currentPosition.value = mp.currentPosition
                    } catch (e: Exception) {
                        // ignore
                    }
                }
                // Strict rule: No synthetic sine-wave fallback when FFT is unavailable.
                // If visualizer is not capturing or disabled, frequency data stays idle (0.05f) or shows error state.
                if (androidVisualizer == null || !androidVisualizer!!.enabled) {
                    if (_visualizerError.value == null) {
                        _visualizerError.value = "Real-time FFT Visualizer inactive. Ensure audio is playing."
                    }
                    _frequencyData.value = FloatArray(32) { 0.05f }
                }
                delay(50L)
            }
        }
    }

    fun release() {
        playbackJob?.cancel()
        stopAudioVisualizer()
        try {
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            // ignore
        }
        _isPlaying.value = false
        _currentPosition.value = 0
        _frequencyData.value = FloatArray(32) { 0.05f }
    }
}
