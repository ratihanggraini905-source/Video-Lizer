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
    DOTS("Dots", "Responsive audio dots with soft glow and particle movement"),
    CLASSIC_BARS("Classic Bars", "Clean mirrored frequency bars"),
    MIRROR_BARS("Mirror Bars", "Symmetric mirrored spectrum with gradient fade"),
    NEON_TUBES("Neon Tubes", "Bright neon tubes with bloom and glow"),
    RADIAL_CIRCLE("Radial Circle", "Circular spectrum reacting to bass and treble"),
    ARC_BURST("Arc Burst", "Pulsing radial arc segments"),
    RIBBON_WAVE("Ribbon Wave", "Smooth flowing ribbon driven by FFT"),
    STACKED_BLOCKS("Stacked Blocks", "Segmented blocks with responsive peaks")
}

enum class VisualizerPosition {
    TOP, BOTTOM, CENTER, LEFT, RIGHT, CUSTOM
}

data class VisualizerConfig(
    val style: VisualizerStyle = VisualizerStyle.RGB_EQUALIZER,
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
