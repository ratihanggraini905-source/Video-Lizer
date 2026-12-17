package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.ProjectState
import com.example.visualizer.VisualizerRenderer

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
        "1:1" -> Modifier.aspectRatio(1f / 1f)
        else -> Modifier.aspectRatio(16f / 9f)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F111A))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Preview Window
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .then(aspectRatioModifier)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
                .border(1.dp, Color(0xFF2E3248), RoundedCornerShape(12.dp))
        ) {
            // Background Video or Photo
            val bgMedia = projectState.backgroundMedia
            if (bgMedia != null && bgMedia.uri != null) {
                AsyncImage(
                    model = bgMedia.uri,
                    contentDescription = "Background Media",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                // Default artistic gradient background
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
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
                        Text(
                            text = "No Background Media",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // Visualizer Overlay (Transparent)
            VisualizerRenderer(
                config = projectState.visualizerConfig,
                frequencyData = frequencyData,
                modifier = Modifier.fillMaxSize()
            )

            // Text Overlays
            projectState.textOverlays.forEach { textItem ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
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

            // Status Badge top right
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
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

        // Transport Controls & Scrub bar
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .background(Color(0xFF1A1F30), RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTime(currentPosition),
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onStopClick) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop", tint = Color.White)
                    }
                    if (isPlaying) {
                        FilledIconButton(onClick = onPauseClick, colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause", tint = Color.White)
                        }
                    } else {
                        FilledIconButton(onClick = onPlayClick, colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
                        }
                    }
                }
                Text(
                    text = formatTime(duration),
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
            }

            val sliderValue = if (duration > 0) (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
            Slider(
                value = sliderValue,
                onValueChange = { newVal ->
                    onSeek((newVal * duration).toInt())
                },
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
