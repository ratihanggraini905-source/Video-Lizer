package com.example.model

import android.net.Uri

enum class MediaType {
    VIDEO, PHOTO, AUDIO
}

data class MediaItem(
    val id: String,
    val name: String,
    val type: MediaType,
    val uri: Uri?,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L
)

enum class VisualizerStyle(val displayName: String, val description: String) {
    CLASSIC_BARS("Classic Equalizer Bars", "Traditional vertical frequency bars with peak caps"),
    RAINBOW_SPECTRUM("Rainbow Spectrum", "Vibrant multi-color frequency spectrum analyzer"),
    MIRROR_SPECTRUM("Mirror Spectrum", "Symmetric center-mirrored audio bars"),
    NEON_SPECTRUM("Neon Spectrum", "Glowing futuristic neon peaks and bars"),
    CIRCULAR_SPECTRUM("Circular Audio Spectrum", "Radial spectrum bars surrounding the center"),
    RADIAL_WAVEFORM("Radial Waveform", "Circular oscillating audio waveform"),
    FREQUENCY_WAVE("Frequency Wave", "Smooth flowing wave responding to bass and treble"),
    DOT_MATRIX("Dot Matrix Equalizer", "Retro LED dot matrix style equalizer"),
    STYLE_3D("3D Style Equalizer", "Perspective isometric 3D-styled frequency bars"),
    GRADIENT_SPECTRUM("Gradient Audio Spectrum", "Smooth color-gradient audio frequency visualizer"),
    RGB_EQUALIZER("RGB Audio Visualizer", "Vibrant rainbow LED blocks with bottom reflection")
}

enum class VisualizerPosition {
    TOP, BOTTOM, CENTER, LEFT, RIGHT, CUSTOM
}

data class VisualizerConfig(
    val style: VisualizerStyle = VisualizerStyle.NEON_SPECTRUM,
    val colorPrimary: Long = 0xFF9C27B0, // Purple
    val colorSecondary: Long = 0xFF00E5FF, // Cyan
    val position: VisualizerPosition = VisualizerPosition.BOTTOM,
    val customX: Float = 0.5f,
    val customY: Float = 0.8f,
    val width: Float = 0.9f,
    val height: Float = 0.25f,
    val opacity: Float = 0.9f,
    val sensitivity: Float = 1.5f,
    val barCount: Int = 32,
    val glow: Boolean = true,
    val lineThickness: Float = 4f,
    val bassBoost: Float = 1.2f,
    val midBoost: Float = 1.0f,
    val trebleBoost: Float = 1.0f,
    val locked: Boolean = false
)

data class TextOverlayItem(
    val id: String,
    val text: String,
    val x: Float = 0.5f,
    val y: Float = 0.2f,
    val fontSize: Int = 28,
    val color: Long = 0xFFFFFFFF,
    val opacity: Float = 1.0f,
    val hasShadow: Boolean = true
)

data class ProjectSettings(
    val projectName: String = "My Music Video",
    val aspectRatio: String = "16:9", // "16:9", "9:16", "1:1"
    val resolution: String = "1080p", // "720p", "1080p", "4K"
    val backgroundFit: String = "Cover", // "Cover", "Fit", "Fill"
    val musicVolume: Float = 1.0f,
    val videoAudioVolume: Float = 0.0f,
    val fadeDurationMs: Long = 1000L
)

data class ProjectState(
    val settings: ProjectSettings = ProjectSettings(),
    val backgroundMedia: MediaItem? = null,
    val audioMedia: MediaItem? = null,
    val visualizerConfig: VisualizerConfig = VisualizerConfig(),
    val textOverlays: List<TextOverlayItem> = emptyList(),
    val durationMs: Long = 15000L // 15 seconds default or audio duration
)
