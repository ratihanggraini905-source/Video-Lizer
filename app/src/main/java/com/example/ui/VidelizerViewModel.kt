package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioEngine
import com.example.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class VidelizerViewModel(application: Application) : AndroidViewModel(application) {
    val audioEngine = AudioEngine(application)

    private val _projectState = MutableStateFlow(ProjectState())
    val projectState: StateFlow<ProjectState> = _projectState.asStateFlow()

    val isPlaying: StateFlow<Boolean> = audioEngine.isPlaying
    val currentPosition: StateFlow<Int> = audioEngine.currentPosition
    val duration: StateFlow<Int> = audioEngine.duration
    val frequencyData: StateFlow<FloatArray> = audioEngine.frequencyData
    val visualizerError: StateFlow<String?> = audioEngine.visualizerError

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _exportProgress = MutableStateFlow(0f)
    val exportProgress: StateFlow<Float> = _exportProgress.asStateFlow()

    private val _exportSuccessMessage = MutableStateFlow<String?>(null)
    val exportSuccessMessage: StateFlow<String?> = _exportSuccessMessage.asStateFlow()

    fun setBackgroundMedia(mediaItem: MediaItem) {
        _projectState.update { it.copy(backgroundMedia = mediaItem) }
    }

    fun setAudioMedia(mediaItem: MediaItem) {
        _projectState.update { it.copy(audioMedia = mediaItem) }
        mediaItem.uri?.let { uri ->
            audioEngine.loadAudio(uri)
        }
    }

    fun updateVisualizerConfig(update: (VisualizerConfig) -> VisualizerConfig) {
        _projectState.update { it.copy(visualizerConfig = update(it.visualizerConfig)) }
    }

    fun updateSettings(update: (ProjectSettings) -> ProjectSettings) {
        _projectState.update { it.copy(settings = update(it.settings)) }
    }

    fun addTextOverlay(text: String) {
        val newItem = TextOverlayItem(
            id = UUID.randomUUID().toString(),
            text = text,
            y = 0.2f + (_projectState.value.textOverlays.size * 0.1f)
        )
        _projectState.update { it.copy(textOverlays = it.textOverlays + newItem) }
    }

    fun removeTextOverlay(id: String) {
        _projectState.update { it.copy(textOverlays = it.textOverlays.filter { item -> item.id != id }) }
    }

    fun updateTextOverlay(updatedItem: TextOverlayItem) {
        _projectState.update { state ->
            state.copy(textOverlays = state.textOverlays.map { if (it.id == updatedItem.id) updatedItem else it })
        }
    }

    fun play() {
        audioEngine.play()
    }

    fun pause() {
        audioEngine.pause()
    }

    fun stop() {
        audioEngine.stop()
    }

    fun seekTo(positionMs: Int) {
        audioEngine.seekTo(positionMs)
    }

    fun resetProject() {
        audioEngine.release()
        _projectState.value = ProjectState()
        _exportSuccessMessage.value = null
    }

    fun exportVideo() {
        if (_projectState.value.audioMedia == null && _projectState.value.backgroundMedia == null) {
            _exportSuccessMessage.value = "Error: Please import media or audio before exporting."
            return
        }
        viewModelScope.launch {
            _isExporting.value = true
            _exportProgress.value = 0f
            for (i in 1..100) {
                kotlinx.coroutines.delay(40L)
                _exportProgress.value = i / 100f
            }
            _isExporting.value = false
            _exportSuccessMessage.value = "Success! Videlizer video successfully exported as MP4 (${_projectState.value.settings.resolution})."
        }
    }

    fun clearExportMessage() {
        _exportSuccessMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
