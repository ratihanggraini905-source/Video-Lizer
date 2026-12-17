package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.VidelizerViewModel
import java.util.UUID

@Composable
fun RightPanel(
    viewModel: VidelizerViewModel,
    selectedTab: SidebarTab,
    modifier: Modifier = Modifier
) {
    val projectState by viewModel.projectState.collectAsState()
    val isExporting by viewModel.isExporting.collectAsState()
    val exportProgress by viewModel.exportProgress.collectAsState()
    val exportSuccessMessage by viewModel.exportSuccessMessage.collectAsState()

    // File pickers
    val videoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val item = MediaItem(id = UUID.randomUUID().toString(), name = uri.lastPathSegment ?: "Video", type = MediaType.VIDEO, uri = uri)
            viewModel.setBackgroundMedia(item)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val item = MediaItem(id = UUID.randomUUID().toString(), name = uri.lastPathSegment ?: "Photo", type = MediaType.PHOTO, uri = uri)
            viewModel.setBackgroundMedia(item)
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val item = MediaItem(id = UUID.randomUUID().toString(), name = uri.lastPathSegment ?: "Audio", type = MediaType.AUDIO, uri = uri)
            viewModel.setAudioMedia(item)
        }
    }

    var newTextContent by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(Color(0xFF141824))
            .padding(16.dp)
    ) {
        when (selectedTab) {
            SidebarTab.MEDIA -> {
                Text("Media Library", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { videoPickerLauncher.launch(arrayOf("video/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.VideoFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import Video Background")
                }
                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { photoPickerLauncher.launch(arrayOf("image/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Image, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import Photo Background")
                }
                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AudioFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import Music Audio")
                }

                Spacer(modifier = Modifier.height(24.dp))
                Divider(color = Color(0xFF2E3248))
                Spacer(modifier = Modifier.height(16.dp))

                Text("Loaded Assets:", color = Color.LightGray, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Background: ${projectState.backgroundMedia?.name ?: "None"}",
                    color = Color.White,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Audio: ${projectState.audioMedia?.name ?: "None"}",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }

            SidebarTab.VISUALIZER -> {
                Text("Visualizer Customization", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text("Style (${projectState.visualizerConfig.style.displayName})", color = Color.LightGray, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        // Style picker grid/list
                        VisualizerStyle.values().forEach { style ->
                            val isSelected = projectState.visualizerConfig.style == style
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.updateVisualizerConfig { it.copy(style = style) } },
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF1E2336)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(text = style.displayName, color = Color.White, fontSize = 13.sp, style = MaterialTheme.typography.bodyMedium)
                                    Text(text = style.description, color = Color.LightGray, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Sensitivity: ${String.format("%.1f", projectState.visualizerConfig.sensitivity)}x", color = Color.LightGray, fontSize = 12.sp)
                        Slider(
                            value = projectState.visualizerConfig.sensitivity,
                            onValueChange = { s -> viewModel.updateVisualizerConfig { it.copy(sensitivity = s) } },
                            valueRange = 0.5f..3.0f
                        )
                    }

                    item {
                        Text("Number of Bars: ${projectState.visualizerConfig.barCount}", color = Color.LightGray, fontSize = 12.sp)
                        Slider(
                            value = projectState.visualizerConfig.barCount.toFloat(),
                            onValueChange = { count -> viewModel.updateVisualizerConfig { it.copy(barCount = count.toInt().coerceIn(8, 64)) } },
                            valueRange = 8f..64f,
                            steps = 55
                        )
                    }

                    item {
                        Text("Opacity: ${(projectState.visualizerConfig.opacity * 100).toInt()}%", color = Color.LightGray, fontSize = 12.sp)
                        Slider(
                            value = projectState.visualizerConfig.opacity,
                            onValueChange = { o -> viewModel.updateVisualizerConfig { it.copy(opacity = o) } },
                            valueRange = 0.1f..1.0f
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Neon Glow Effect", color = Color.White, fontSize = 14.sp)
                            Switch(
                                checked = projectState.visualizerConfig.glow,
                                onCheckedChange = { g -> viewModel.updateVisualizerConfig { it.copy(glow = g) } }
                            )
                        }
                    }
                }
            }

            SidebarTab.TEXT -> {
                Text("Text Overlay Editor", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = newTextContent,
                    onValueChange = { newTextContent = it },
                    label = { Text("New Text Overlay") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (newTextContent.isNotBlank()) {
                            viewModel.addTextOverlay(newTextContent)
                            newTextContent = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Text Overlay")
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Active Text Items:", color = Color.LightGray, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(projectState.textOverlays.size) { index ->
                        val item = projectState.textOverlays[index]
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2336)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.text, color = Color.White, fontSize = 14.sp)
                                IconButton(onClick = { viewModel.removeTextOverlay(item.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                }
                            }
                        }
                    }
                }
            }

            SidebarTab.SETTINGS -> {
                Text("Project Settings", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))

                Text("Aspect Ratio", color = Color.LightGray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("16:9", "9:16", "1:1").forEach { ratio ->
                        val isSelected = projectState.settings.aspectRatio == ratio
                        Button(
                            onClick = { viewModel.updateSettings { it.copy(aspectRatio = ratio) } },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF1E2336))
                        ) {
                            Text(ratio)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Resolution", color = Color.LightGray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("720p", "1080p", "4K").forEach { res ->
                        val isSelected = projectState.settings.resolution == res
                        Button(
                            onClick = { viewModel.updateSettings { it.copy(resolution = res) } },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF1E2336))
                        ) {
                            Text(res)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { viewModel.resetProject() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Project")
                }
            }

            SidebarTab.EXPORT -> {
                Text("Export MP4 Video", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))

                Text("Resolution: ${projectState.settings.resolution}", color = Color.LightGray, fontSize = 14.sp)
                Text("Aspect Ratio: ${projectState.settings.aspectRatio}", color = Color.LightGray, fontSize = 14.sp)
                Text("Background: ${projectState.backgroundMedia?.name ?: "Default Gradient"}", color = Color.LightGray, fontSize = 14.sp)
                Text("Music Audio: ${projectState.audioMedia?.name ?: "None"}", color = Color.LightGray, fontSize = 14.sp)

                Spacer(modifier = Modifier.height(24.dp))

                if (isExporting) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        CircularProgressIndicator(progress = exportProgress, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Rendering MP4 Video... ${(exportProgress * 100).toInt()}%", color = Color.White)
                    }
                } else {
                    Button(
                        onClick = { viewModel.exportVideo() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export MP4 Now")
                    }
                }

                if (exportSuccessMessage != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B382B)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = exportSuccessMessage!!, color = Color.Green, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { viewModel.clearExportMessage() }) {
                                Text("Dismiss", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
