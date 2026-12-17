package com.example.visualizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.VisualizerConfig
import com.example.model.VisualizerStyle
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VisualizerRenderer(
    config: VisualizerConfig,
    frequencyData: FloatArray,
    modifier: Modifier = Modifier
) {
    val primaryColor = Color(config.colorPrimary)
    val secondaryColor = Color(config.colorSecondary)
    val opacity = config.opacity
    val sensitivity = config.sensitivity
    val displayData = remember(frequencyData, config.barCount) {
        val count = config.barCount.coerceIn(8, 64)
        if (frequencyData.isEmpty()) FloatArray(0) else {
            // Mirror the spectrum around the horizontal center so both sides react
            // evenly instead of making the visualizer look weighted to one side.
            val half = (count + 1) / 2
            val leftToCenter = FloatArray(half) { index ->
                val sourceIndex = index.toFloat() * (frequencyData.size - 1) /
                    (half - 1).coerceAtLeast(1)
                val low = sourceIndex.toInt().coerceIn(0, frequencyData.lastIndex)
                val high = (low + 1).coerceAtMost(frequencyData.lastIndex)
                val fraction = sourceIndex - low
                frequencyData[low] * (1f - fraction) + frequencyData[high] * fraction
            }
            FloatArray(count) { index ->
                val mirroredIndex = if (index < half) index else count - 1 - index
                leftToCenter[mirroredIndex]
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (displayData.isEmpty()) return@Canvas

        drawWithOpacity(opacity) {
            when (config.style) {
                VisualizerStyle.CLASSIC_BARS -> drawClassicBars(displayData, primaryColor, sensitivity)
                VisualizerStyle.RAINBOW_SPECTRUM -> drawRainbowSpectrum(displayData, sensitivity)
                VisualizerStyle.MIRROR_SPECTRUM -> drawMirrorSpectrum(displayData, primaryColor, secondaryColor, sensitivity)
                VisualizerStyle.NEON_SPECTRUM -> drawNeonSpectrum(displayData, primaryColor, secondaryColor, config.glow, sensitivity)
                VisualizerStyle.CIRCULAR_SPECTRUM -> drawCircularSpectrum(displayData, primaryColor, secondaryColor, sensitivity)
                VisualizerStyle.RADIAL_WAVEFORM -> drawRadialWaveform(displayData, secondaryColor, sensitivity)
                VisualizerStyle.FREQUENCY_WAVE -> drawFrequencyWave(displayData, primaryColor, config.lineThickness, sensitivity)
                VisualizerStyle.DOT_MATRIX -> drawDotMatrix(displayData, primaryColor, secondaryColor, sensitivity)
                VisualizerStyle.STYLE_3D -> draw3DStyleBars(displayData, primaryColor, secondaryColor, sensitivity)
                VisualizerStyle.GRADIENT_SPECTRUM -> drawGradientSpectrum(displayData, primaryColor, secondaryColor, sensitivity)
                VisualizerStyle.RGB_EQUALIZER -> drawRgbEqualizer(displayData, sensitivity)
            }
        }
    }
}

inline fun DrawScope.drawWithOpacity(opacity: Float, block: DrawScope.() -> Unit) {
    drawContext.canvas.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), Paint().apply { this.alpha = opacity })
    block()
    drawContext.canvas.restore()
}

fun DrawScope.drawClassicBars(data: FloatArray, color: Color, sensitivity: Float) {
    val count = data.size.coerceAtMost(24)
    val barWidth = (size.width / (count * 1.5f))
    val spacing = barWidth * 0.5f
    val startX = (size.width - (count * (barWidth + spacing))) / 2f

    for (i in 0 until count) {
        val value = (data[i] * sensitivity).coerceIn(0.05f, 1f)
        val barHeight = value * size.height * 0.7f
        val x = startX + i * (barWidth + spacing)
        val y = size.height - barHeight - 20f

        // Bar
        drawRect(
            color = color,
            topLeft = Offset(x, y),
            size = Size(barWidth, barHeight)
        )
        // Peak cap
        drawRect(
            color = Color.White,
            topLeft = Offset(x, y - 6f),
            size = Size(barWidth, 4f)
        )
    }
}

fun DrawScope.drawRainbowSpectrum(data: FloatArray, sensitivity: Float) {
    val count = data.size.coerceAtMost(28)
    val width = size.width / count
    val colors = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta)

    for (i in 0 until count) {
        val value = (data[i] * sensitivity).coerceIn(0.05f, 1f)
        val h = value * size.height * 0.8f
        val color = colors[i % colors.size]
        drawRect(
            color = color,
            topLeft = Offset(i * width + 2f, size.height - h),
            size = Size(width - 4f, h)
        )
    }
}

fun DrawScope.drawMirrorSpectrum(data: FloatArray, primary: Color, secondary: Color, sensitivity: Float) {
    val count = data.size.coerceAtMost(20)
    val centerY = size.height / 2f
    val barWidth = size.width / (count * 2f)

    for (i in 0 until count) {
        val value = (data[i] * sensitivity).coerceIn(0.05f, 1f)
        val h = value * centerY * 0.8f
        val x = size.width / 2f + (i - count / 2f) * barWidth * 1.2f

        val brush = Brush.verticalGradient(listOf(primary, secondary))
        // Top mirror
        drawRect(brush = brush, topLeft = Offset(x, centerY - h), size = Size(barWidth - 2f, h))
        // Bottom mirror
        drawRect(brush = brush, topLeft = Offset(x, centerY), size = Size(barWidth - 2f, h))
    }
}

fun DrawScope.drawNeonSpectrum(data: FloatArray, primary: Color, secondary: Color, glow: Boolean, sensitivity: Float) {
    val count = data.size.coerceAtMost(24)
    val step = size.width / count

    for (i in 0 until count) {
        val value = (data[i] * sensitivity).coerceIn(0.05f, 1f)
        val h = value * size.height * 0.75f
        val x = i * step + step * 0.2f
        val w = step * 0.6f
        val y = size.height - h - 15f

        val color = if (i % 2 == 0) primary else secondary
        if (glow) {
            drawRect(color = color.copy(alpha = 0.3f), topLeft = Offset(x - 4f, y - 4f), size = Size(w + 8f, h + 8f))
        }
        drawRect(color = color, topLeft = Offset(x, y), size = Size(w, h))
    }
}

fun DrawScope.drawCircularSpectrum(data: FloatArray, primary: Color, secondary: Color, sensitivity: Float) {
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val radius = kotlin.math.min(centerX, centerY) * 0.45f
    val count = data.size.coerceAtMost(32)
    val angleStep = (2.0f * Math.PI / count).toFloat()

    for (i in 0 until count) {
        val value = (data[i] * sensitivity).coerceIn(0.05f, 1f)
        val angle = i * angleStep
        val barLength = value * 120f
        val startX = centerX + cos(angle) * radius
        val startY = centerY + sin(angle) * radius
        val endX = centerX + cos(angle) * (radius + barLength)
        val endY = centerY + sin(angle) * (radius + barLength)

        drawLine(
            color = if (i % 2 == 0) primary else secondary,
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
    }
}

fun DrawScope.drawRadialWaveform(data: FloatArray, color: Color, sensitivity: Float) {
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val baseRadius = kotlin.math.min(centerX, centerY) * 0.35f
    val path = Path()
    val count = data.size.coerceAtMost(32)
    val angleStep = (2.0f * Math.PI / count).toFloat()

    for (i in 0..count) {
        val idx = i % count
        val value = (data[idx] * sensitivity).coerceIn(0f, 1f)
        val angle = i * angleStep
        val r = baseRadius + value * 80f
        val x = centerX + cos(angle) * r
        val y = centerY + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color, style = Stroke(width = 4f))
}

fun DrawScope.drawFrequencyWave(data: FloatArray, color: Color, thickness: Float, sensitivity: Float) {
    val path = Path()
    val step = size.width / (data.size - 1).coerceAtLeast(1)
    val centerY = size.height / 2f

    for (i in data.indices) {
        val value = (data[i] * sensitivity).coerceIn(0f, 1f)
        val x = i * step
        val y = centerY + sin(i * 0.5f) * (value * size.height * 0.35f)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, color, style = Stroke(width = thickness, cap = StrokeCap.Round))
}

fun DrawScope.drawDotMatrix(data: FloatArray, primary: Color, secondary: Color, sensitivity: Float) {
    val cols = data.size.coerceAtMost(24)
    val colWidth = size.width / cols
    val rows = 10

    for (c in 0 until cols) {
        val value = (data[c] * sensitivity).coerceIn(0f, 1f)
        val activeRows = (value * rows).toInt()
        for (r in 0 until rows) {
            val x = c * colWidth + colWidth / 2f
            val y = size.height - (r * 16f) - 20f
            val isLit = r <= activeRows
            val color = if (isLit) (if (r > 6) Color.Red else primary) else secondary.copy(alpha = 0.2f)
            drawCircle(color = color, radius = 5f, center = Offset(x, y))
        }
    }
}

fun DrawScope.draw3DStyleBars(data: FloatArray, primary: Color, secondary: Color, sensitivity: Float) {
    val count = data.size.coerceAtMost(20)
    val width = size.width / (count * 1.3f)
    val startX = 30f

    for (i in 0 until count) {
        val value = (data[i] * sensitivity).coerceIn(0.05f, 1f)
        val h = value * size.height * 0.65f
        val x = startX + i * (width + 10f)
        val y = size.height - h - 30f

        // Front face
        drawRect(primary, topLeft = Offset(x, y), size = Size(width, h))
        // Top 3D cap
        val path = Path().apply {
            moveTo(x, y)
            lineTo(x + 12f, y - 12f)
            lineTo(x + width + 12f, y - 12f)
            lineTo(x + width, y)
            close()
        }
        drawPath(path, secondary)
    }
}

fun DrawScope.drawGradientSpectrum(data: FloatArray, primary: Color, secondary: Color, sensitivity: Float) {
    val count = data.size.coerceAtMost(28)
    val step = size.width / count
    val brush = Brush.verticalGradient(listOf(secondary, primary, Color.Transparent))

    for (i in 0 until count) {
        val value = (data[i] * sensitivity).coerceIn(0.05f, 1f)
        val h = value * size.height * 0.8f
        val x = i * step + 2f
        val y = size.height - h
        drawRect(brush = brush, topLeft = Offset(x, y), size = Size(step - 4f, h))
    }
}

fun DrawScope.drawRgbEqualizer(data: FloatArray, sensitivity: Float) {
    if (data.isEmpty() || size.width <= 0f || size.height <= 0f) return

    // A wide, segmented LED spectrum with a soft mirrored floor reflection.
    val count = data.size.coerceIn(8, 64)
    val sideMargin = size.width * 0.025f
    val usableWidth = size.width - sideMargin * 2f
    val gap = (usableWidth / count * 0.22f).coerceIn(1.5f, 5f)
    val barWidth = (usableWidth - gap * (count - 1)) / count
    val baselineY = size.height * 0.59f
    val segmentGap = (size.height * 0.008f).coerceIn(1.5f, 3.5f)
    val segmentHeight = ((size.height * 0.39f) / 20f - segmentGap).coerceAtLeast(3f)
    val maxBlocks = (((baselineY - size.height * 0.08f) / (segmentHeight + segmentGap))
        .toInt()).coerceIn(5, 24)
    val reflectionBlocks = (maxBlocks * 0.72f).toInt().coerceAtLeast(3)

    // Subtle luminous baseline anchors the equalizer without obscuring the video.
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, Color(0x66FFFFFF), Color.Transparent)
        ),
        topLeft = Offset(sideMargin, baselineY),
        size = Size(usableWidth, 1.5f)
    )

    for (i in 0 until count) {
        val value = (data[i.coerceAtMost(data.lastIndex)] * sensitivity)
            .coerceIn(0f, 1f)
        // Round upward so low-level frequency activity still lights the first LED segment.\n        val activeBlocks = if (value > 0.045f) kotlin.math.ceil(value * maxBlocks).toInt().coerceIn(1, maxBlocks) else 0
        val x = sideMargin + i * (barWidth + gap)
        val hue = (275f + (i.toFloat() / (count - 1).coerceAtLeast(1)) * 360f) % 360f
        val color = Color.hsv(hue, 0.92f, 1f)

        // Soft glow behind active LED segments.
        if (activeBlocks > 0) {
            val glowHeight = activeBlocks * (segmentHeight + segmentGap)
            drawRect(
                color = color.copy(alpha = 0.12f),
                topLeft = Offset(x - gap * 0.45f, baselineY - glowHeight),
                size = Size(barWidth + gap * 0.9f, glowHeight + 2f)
            )
        }

        // Main upward LED column; inactive cells stay invisible for a clean look.
        for (block in 0 until activeBlocks) {
            val y = baselineY - (block + 1) * (segmentHeight + segmentGap)
            val fade = (0.72f + 0.28f * (block.toFloat() / maxBlocks)).coerceIn(0f, 1f)
            drawRoundRect(
                color = color.copy(alpha = fade),
                topLeft = Offset(x, y),
                size = Size(barWidth, segmentHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                    (segmentHeight * 0.12f).coerceAtMost(2f)
                )
            )
        }

        // Short mirrored reflection, fading smoothly toward the bottom.
        val reflected = if (activeBlocks > 0) (activeBlocks * 0.72f).toInt().coerceAtLeast(1).coerceAtMost(reflectionBlocks) else 0
        for (block in 0 until reflected) {
            val y = baselineY + segmentGap + block * (segmentHeight + segmentGap)
            val fade = (0.30f * (1f - block.toFloat() / reflectionBlocks))
                .coerceAtLeast(0.025f)
            drawRoundRect(
                color = color.copy(alpha = fade),
                topLeft = Offset(x, y),
                size = Size(barWidth, segmentHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                    (segmentHeight * 0.12f).coerceAtMost(2f)
                )
            )
        }
    }
}
