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
            val t = if (i < target.size) target[i] else 0.05f
            val cur = if (i < smoothedFrequencyData.size) smoothedFrequencyData[i] else 0.05f
            val coeff = if (t > cur) 0.6f else 0.25f // Attack and release smoothing
            result[i] = (cur + (t - cur) * coeff).coerceIn(0.05f, 1f)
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
                                // Android Visualizer FFT layout:
                                // [DC, Nyquist, real(1), imag(1), real(2), imag(2), ...].
                                // Use peak energy in each logarithmic band so quiet bins do not
                                // flatten the whole spectrum and every band gets a useful response.
                                val maxBin = (fft.size / 2 - 1).coerceAtLeast(2)
                                val minLog = kotlin.math.ln(1.0)
                                val maxLog = kotlin.math.ln(maxBin.toDouble())
                                for (i in 0 until n) {
                                    val startRatio = i.toDouble() / n
                                    val endRatio = (i + 1).toDouble() / n
                                    val startBin = kotlin.math.exp(minLog + (maxLog - minLog) * startRatio)
                                        .toInt().coerceIn(1, maxBin)
                                    val endBin = kotlin.math.ceil(
                                        kotlin.math.exp(minLog + (maxLog - minLog) * endRatio)
                                    ).toInt().coerceIn(startBin + 1, maxBin + 1)

                                    var peakMagnitude = 0.0
                                    for (bin in startBin until endBin) {
                                        val realIndex = bin * 2
                                        val imagIndex = realIndex + 1
                                        if (imagIndex < fft.size) {
                                            val real = fft[realIndex].toInt()
                                            val imag = fft[imagIndex].toInt()
                                            val magnitude = kotlin.math.sqrt(
                                                (real * real + imag * imag).toDouble()
                                            )
                                            if (magnitude > peakMagnitude) peakMagnitude = magnitude
                                        }
                                    }

                                    val db = if (peakMagnitude > 0.0) {
                                        20.0 * kotlin.math.log10(peakMagnitude / 128.0)
                                    } else -72.0
                                    val normalized = ((db + 54.0) / 54.0).toFloat().coerceIn(0f, 1f)
                                    out[i] = (kotlin.math.sqrt(normalized.toDouble()).toFloat() * 1.15f)
                                        .coerceIn(0.035f, 1f)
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
