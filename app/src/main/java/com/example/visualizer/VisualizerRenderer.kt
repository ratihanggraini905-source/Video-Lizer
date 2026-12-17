package com.example.visualizer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.model.VisualizerConfig

// Legacy renderer retired. The preview now hosts the authorized I/US Canvas 2D visualizer.
@Composable
fun VisualizerRenderer(
    config: VisualizerConfig,
    frequencyData: FloatArray,
    modifier: Modifier = Modifier
) {
    // Compatibility shim for any older call sites.
}
