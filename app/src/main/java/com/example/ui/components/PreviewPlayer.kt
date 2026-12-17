package com.example.ui.components

import android.net.Uri
import android.view.LayoutInflater
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.model.MediaType
import com.example.model.ProjectState

@Composable
fun PreviewPlayer(
    projectState: ProjectState,
    isPlaying: Boolean,
    currentPosition: Int,
    duration: Int,
    frequencyData: FloatArray,
    onPlayClick: () -> Unit,
    onPauseClick: () -> Unit,
    onStopClick: () -> Unit,
    onSeek: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val aspectRatioModifier = when (projectState.settings.aspectRatio) {
        "9:16" -> Modifier.aspectRatio(9f / 16f)
        "1:1" -> Modifier.aspectRatio(1f)
        else -> Modifier.aspectRatio(16f / 9f)
    }
    // Gesture transform state for positioning and resizing the visualizer overlay.
    var visualizerScale by remember { mutableFloatStateOf(1f) }
    var visualizerOffset by remember { mutableStateOf(Offset.Zero) }
    val backgroundMedia = projectState.backgroundMedia
    val videoUri = if (backgroundMedia?.type == MediaType.VIDEO) backgroundMedia.uri else null
    val context = androidx.compose.ui.platform.LocalContext.current
    val videoPlayer = remember(videoUri) {
        if (videoUri != null) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(ExoMediaItem.fromUri(videoUri))
                volume = 0f
                repeatMode = Player.REPEAT_MODE_OFF
                prepare()
                playWhenReady = false
            }
        } else null
    }

    DisposableEffect(videoPlayer) {
        onDispose { videoPlayer?.release() }
    }

    LaunchedEffect(videoPlayer, isPlaying) {
        videoPlayer?.playWhenReady = isPlaying
    }

    // Keep the silent video preview aligned with the imported audio timeline.
    LaunchedEffect(videoPlayer, currentPosition, isPlaying) {
        val player = videoPlayer ?: return@LaunchedEffect
        if (kotlin.math.abs(player.currentPosition - currentPosition.toLong()) > 900L) {
            player.seekTo(currentPosition.toLong().coerceAtLeast(0L))
        }
    }

    Column(
        modifier = modifier.fillMaxSize().background(Color(0xFF0F111A)).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(0.9f).then(aspectRatioModifier)
                .clip(RoundedCornerShape(12.dp)).background(Color.Black)
                .border(1.dp, Color(0xFF2E3248), RoundedCornerShape(12.dp))
        ) {
            when {
                videoUri != null && videoPlayer != null -> {
                    AndroidView(
                        factory = { viewContext ->
                            (LayoutInflater.from(viewContext).inflate(
                                com.example.R.layout.video_player_texture,
                                null,
                                false
                            ) as PlayerView).apply {
                                player = videoPlayer
                            }
                        },
                        update = { it.player = videoPlayer },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                backgroundMedia?.type == MediaType.PHOTO && backgroundMedia.uri != null -> {
                    AsyncImage(
                        model = backgroundMedia.uri,
                        contentDescription = "Background Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF1E1035), Color(0xFF0F172A), Color(0xFF0A0F1D))
                            )
                        )
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicVideo,
                                contentDescription = null,
                                tint = Color(0xFF9C27B0).copy(alpha = 0.5f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No Background Media", color = Color.Gray, fontSize = 14.sp)
                        }
                    }
                }
            }

            // Visualizer and text remain transparent overlays above the video/photo.
            IusVisualizerOverlay(
                audioUri = projectState.audioMedia?.uri?.toString(),
                isPlaying = isPlaying,
                currentPosition = currentPosition,
                style = projectState.visualizerConfig.style,
                barCount = projectState.visualizerConfig.barCount,
                sensitivity = projectState.visualizerConfig.sensitivity,
                opacity = projectState.visualizerConfig.opacity,
                glow = projectState.visualizerConfig.glow,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(projectState.visualizerConfig.locked) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (!projectState.visualizerConfig.locked) {
                                visualizerScale = (visualizerScale * zoom).coerceIn(0.35f, 3f)
                                val maxX = size.width * 0.45f
                                val maxY = size.height * 0.45f
                                visualizerOffset = Offset(
                                    (visualizerOffset.x + pan.x).coerceIn(-maxX, maxX),
                                    (visualizerOffset.y + pan.y).coerceIn(-maxY, maxY)
                                )
                            }
                        }
                    }
                    .graphicsLayer {
                        scaleX = visualizerScale
                        scaleY = visualizerScale
                        translationX = visualizerOffset.x
                        translationY = visualizerOffset.y
                    }
            )

            projectState.textOverlays.forEach { textItem ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        text = textItem.text,
                        color = Color(textItem.color).copy(alpha = textItem.opacity),
                        fontSize = textItem.fontSize.sp,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "${projectState.settings.aspectRatio} | ${projectState.settings.resolution}",
                    color = Color.White,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier.fillMaxWidth(0.9f)
                .background(Color(0xFF1A1F30), RoundedCornerShape(12.dp)).padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatTime(currentPosition), color = Color.LightGray, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onStopClick) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop", tint = Color.White)
                    }
                    if (isPlaying) {
                        FilledIconButton(onClick = onPauseClick) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause", tint = Color.White)
                        }
                    } else {
                        FilledIconButton(onClick = onPlayClick) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
                        }
                    }
                }
                Text(formatTime(duration), color = Color.LightGray, fontSize = 12.sp)
            }
            val sliderValue = if (duration > 0) {
                (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            } else 0f
            Slider(
                value = sliderValue,
                onValueChange = { onSeek((it * duration).toInt()) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

fun formatTime(ms: Int): String {
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    return String.format("%02d:%02d", minutes, seconds)
}
