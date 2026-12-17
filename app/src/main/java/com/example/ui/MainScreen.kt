package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.*
import java.util.UUID

enum class HomeTool {
    MEDIA, VISUALIZER, TEXT, SETTINGS, EXPORT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: VidelizerViewModel) {
    var activeTool by remember { mutableStateOf(HomeTool.MEDIA) }

    val projectState by viewModel.projectState.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentPosition by viewModel.currentPosition.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val frequencyData by viewModel.frequencyData.collectAsState()
    val visualizerError by viewModel.visualizerError.collectAsState()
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

    val context = LocalContext.current
    var audioPermissionMessage by remember { mutableStateOf<String?>(null) }
    var microphoneEnabled by remember { mutableStateOf(false) }
    var pendingAudioImport by remember { mutableStateOf(false) }
    val microphonePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        audioPermissionMessage = if (granted) null else
            "Izin mikrofon ditolak. Aktifkan izin Mikrofon melalui Pengaturan aplikasi."
        if (granted) {
            if (pendingAudioImport) {
                pendingAudioImport = false
                audioPickerLauncher.launch(arrayOf("audio/*"))
            } else { viewModel.pause(); microphoneEnabled = true }
        } else pendingAudioImport = false
    }

    var newTextContent by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MusicVideo, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("VIDELIZER", fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "PRO STUDIO",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F111A))
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0E17))
                .padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Preview Player
            item {
                PreviewPlayer(
                    projectState = projectState,
                    isPlaying = isPlaying,
                    currentPosition = currentPosition,
                    duration = duration,
                    frequencyData = frequencyData,
                    microphoneEnabled = microphoneEnabled,
                    onPlayClick = { viewModel.play() },
                    onPauseClick = { viewModel.pause() },
                    onStopClick = { viewModel.stop() },
                    onSeek = { viewModel.seekTo(it) }
                )
            }

            // 2. Timeline Editor
            item {
                TimelineEditor(
                    projectState = projectState,
                    currentPosition = currentPosition,
                    duration = duration,
                    onSeek = { viewModel.seekTo(it) }
                )
            }

            // 3. Tools Grid (Tepat di bawah preview & timeline)
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text("Editing Tools & Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item { ToolChip(icon = Icons.Default.PermMedia, label = "Media Library", isSelected = activeTool == HomeTool.MEDIA) { activeTool = HomeTool.MEDIA } }
                        item { ToolChip(icon = Icons.Default.Equalizer, label = "Visualizer", isSelected = activeTool == HomeTool.VISUALIZER) { activeTool = HomeTool.VISUALIZER } }
                        item { ToolChip(icon = Icons.Default.TextFields, label = "Text Overlays", isSelected = activeTool == HomeTool.TEXT) { activeTool = HomeTool.TEXT } }
                        item { ToolChip(icon = Icons.Default.Settings, label = "Settings", isSelected = activeTool == HomeTool.SETTINGS) { activeTool = HomeTool.SETTINGS } }
                        item { ToolChip(icon = Icons.Default.Download, label = "Export MP4", isSelected = activeTool == HomeTool.EXPORT) { activeTool = HomeTool.EXPORT } }
                    }
                }
            }

            // 4. Active Tool Panel Content
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141824)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        when (activeTool) {
                            HomeTool.MEDIA -> {
                                Text("Media Import & Assets", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { videoPickerLauncher.launch(arrayOf("video/*")) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Video", fontSize = 12.sp)
                                    }
                                    Button(onClick = { photoPickerLauncher.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Photo", fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = {
                                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (granted) audioPickerLauncher.launch(arrayOf("audio/*"))
                                            else { pendingAudioImport = true; microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Audio", fontSize = 12.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Active Background: ${projectState.backgroundMedia?.name ?: "None"}", color = Color.LightGray, fontSize = 12.sp)
                                Text("Active Music Audio: ${projectState.audioMedia?.name ?: "None"}", color = Color.LightGray, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        if (microphoneEnabled) {
                                            microphoneEnabled = false
                                            if (projectState.audioMedia != null) viewModel.play()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) { viewModel.pause(); microphoneEnabled = true }
                                            else { pendingAudioImport = false; microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (microphoneEnabled) Color(0xFFB91C1C) else MaterialTheme.colorScheme.secondary
                                    )
                                ) {
                                    Icon(
                                        if (microphoneEnabled) Icons.Default.MicOff else Icons.Default.Mic,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (microphoneEnabled) "Matikan Mikrofon" else "Aktifkan Mikrofon Langsung")
                                }
                                audioPermissionMessage?.let { Text(it, color = Color(0xFFFFB74D), fontSize = 11.sp) }
                                visualizerError?.let { error ->
                                    if (projectState.audioMedia != null) Text(error, color = Color(0xFFFFB74D), fontSize = 11.sp)
                                }
                            }

                            HomeTool.VISUALIZER -> {
                                Text("SonicVision Pro — 8 Visualizer Modes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Pilih gaya visualizer langsung dari strip mode di atas video. Semua mode membaca FFT audio secara real-time.", color = Color.LightGray, fontSize = 12.sp)
                                visualizerError?.let { Text(it, color = Color(0xFFFFB74D), fontSize = 11.sp) }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Spectrum Density: ${projectState.visualizerConfig.barCount}", color = Color.LightGray, fontSize = 12.sp)
                                Slider(
                                    value = projectState.visualizerConfig.barCount.toFloat(),
                                    onValueChange = { count -> viewModel.updateVisualizerConfig { it.copy(barCount = count.toInt().coerceIn(8, 64)) } },
                                    valueRange = 8f..64f,
                                    steps = 55
                                )
                                Text("Sensitivity: ${String.format("%.1f", projectState.visualizerConfig.sensitivity)}x", color = Color.LightGray, fontSize = 12.sp)
                                Slider(
                                    value = projectState.visualizerConfig.sensitivity,
                                    onValueChange = { s -> viewModel.updateVisualizerConfig { it.copy(sensitivity = s) } },
                                    valueRange = 0.5f..3.0f
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Opacity: ${(projectState.visualizerConfig.opacity * 100).toInt()}%", color = Color.LightGray, fontSize = 12.sp)
                                Slider(
                                    value = projectState.visualizerConfig.opacity,
                                    onValueChange = { o -> viewModel.updateVisualizerConfig { it.copy(opacity = o) } },
                                    valueRange = 0.1f..1.0f
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Neon Glow Effect", color = Color.White, fontSize = 13.sp)
                                    Switch(
                                        checked = projectState.visualizerConfig.glow,
                                        onCheckedChange = { g -> viewModel.updateVisualizerConfig { it.copy(glow = g) } }
                                    )
                                }
                            }

                            HomeTool.TEXT -> {
                                Text("Text Overlay Editor", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = newTextContent,
                                    onValueChange = { newTextContent = it },
                                    label = { Text("Add Text Overlay") },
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
                                    Text("Add Text")
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                projectState.textOverlays.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(item.text, color = Color.White, fontSize = 13.sp)
                                        IconButton(onClick = { viewModel.removeTextOverlay(item.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                        }
                                    }
                                }
                            }

                            HomeTool.SETTINGS -> {
                                Text("Project Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(12.dp))

                                Text("Aspect Ratio", color = Color.LightGray, fontSize = 12.sp)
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

                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Resolution", color = Color.LightGray, fontSize = 12.sp)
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

                                Spacer(modifier = Modifier.height(16.dp))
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

                            HomeTool.EXPORT -> {
                                Text("Export MP4 Video", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(12.dp))

                                Text("Resolution: ${projectState.settings.resolution} | Ratio: ${projectState.settings.aspectRatio}", color = Color.LightGray, fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(16.dp))

                                if (isExporting) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                        LinearProgressIndicator(progress = { exportProgress }, modifier = Modifier.fillMaxWidth())
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Rendering MP4 Video... ${(exportProgress * 100).toInt()}%", color = Color.White, fontSize = 12.sp)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.exportVideo() },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Export Final MP4 Video")
                                    }
                                }

                                if (exportSuccessMessage != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B382B))) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(text = exportSuccessMessage!!, color = Color.Green, fontSize = 12.sp)
                                            Spacer(modifier = Modifier.height(4.dp))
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
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun ToolChip(icon: ImageVector, label: String, isSelected: Boolean, onClick: () -> Unit) {
    val bg = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF1E2336)
    val contentColor = if (isSelected) Color.White else Color.LightGray

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, color = contentColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}
