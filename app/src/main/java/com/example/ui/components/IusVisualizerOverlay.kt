package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.VisualizerStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Native Android renderer for the IUS-inspired visualizer styles.
 * Uses the app's live Android Visualizer FFT bands directly; no WebView/audio URI bridge.
 */
@Composable
fun IusVisualizerOverlay(
    frequencyData: FloatArray,
    style: VisualizerStyle,
    barCount: Int,
    sensitivity: Float,
    opacity: Float,
    glow: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val count = barCount.coerceIn(8, 64)
        val values = List(count) { index ->
            val source = if (frequencyData.isEmpty()) 0.05f else {
                val position = index.toFloat() / count * frequencyData.size
                val low = position.toInt().coerceIn(0, frequencyData.lastIndex)
                val high = (low + 1).coerceAtMost(frequencyData.lastIndex)
                val fraction = position - low
                frequencyData[low] * (1f - fraction) + frequencyData[high] * fraction
            }
            (0.06f + source.coerceIn(0f, 1f) * sensitivity.coerceIn(0.5f, 3f) * 0.72f)
                .coerceIn(0.05f, 1f)
        }
        val alpha = opacity.coerceIn(0.1f, 1f)
        val color = Color(0xFFB8C8FF).copy(alpha = alpha)
        val glowColor = Color(0xFF8DAAFF).copy(alpha = alpha * if (glow) 0.32f else 0.10f)
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val maxHeight = size.height * 0.28f
        val width = size.width * 0.78f
        val step = width / count

        when (style) {
            VisualizerStyle.DOTS -> {
                values.forEachIndexed { index, value ->
                    val x = centerX - width / 2f + step * (index + 0.5f)
                    val activeHeight = max(8f, value * maxHeight)
                    val dotRadius = max(2.4f, step * 0.18f)
                    val dots = max(2, (activeHeight / (dotRadius * 2.8f)).toInt())
                    for (j in 0 until dots) {
                        val yOffset = (j + 0.5f) / dots * activeHeight
                        drawCircle(glowColor, dotRadius * 2.1f, Offset(x, centerY - yOffset))
                        drawCircle(color, dotRadius, Offset(x, centerY - yOffset))
                        drawCircle(glowColor, dotRadius * 2.1f, Offset(x, centerY + yOffset))
                        drawCircle(color, dotRadius, Offset(x, centerY + yOffset))
                    }
                }
            }
            VisualizerStyle.CLASSIC_BARS, VisualizerStyle.MIRROR_BARS,
            VisualizerStyle.NEON_TUBES, VisualizerStyle.STACKED_BLOCKS -> {
                values.forEachIndexed { index, value ->
                    val x = centerX - width / 2f + step * (index + 0.5f)
                    val h = max(5f, value * maxHeight)
                    val barWidth = max(2f, step * if (style == VisualizerStyle.MIRROR_BARS) 0.72f else 0.58f)
                    when (style) {
                        VisualizerStyle.CLASSIC_BARS -> {
                            drawRoundRect(glowColor, Offset(x - barWidth, centerY - h), Size(barWidth * 2f, h * 2f), androidx.compose.ui.geometry.CornerRadius(barWidth))
                            drawRoundRect(color, Offset(x - barWidth / 2f, centerY - h), Size(barWidth, h * 2f), androidx.compose.ui.geometry.CornerRadius(barWidth / 2f))
                        }
                        VisualizerStyle.MIRROR_BARS -> {
                            drawRoundRect(glowColor, Offset(x - barWidth / 2f, centerY - h), Size(barWidth, h * 2f), androidx.compose.ui.geometry.CornerRadius(barWidth / 2f))
                            drawRoundRect(color, Offset(x - barWidth / 2f, centerY - h), Size(barWidth, h * 2f), androidx.compose.ui.geometry.CornerRadius(barWidth / 2f))
                        }
                        VisualizerStyle.NEON_TUBES -> {
                            drawLine(glowColor, Offset(x, centerY - h), Offset(x, centerY + h), barWidth * 3f, cap = StrokeCap.Round)
                            drawLine(color, Offset(x, centerY - h), Offset(x, centerY + h), barWidth, cap = StrokeCap.Round)
                        }
                        VisualizerStyle.STACKED_BLOCKS -> {
                            val blockCount = max(1, (h / 8f).toInt())
                            val blockHeight = min(6f, h / blockCount)
                            repeat(blockCount) { block ->
                                val y = centerY - (block + 1) * (blockHeight + 2f)
                                drawRoundRect(if (block % 2 == 0) color else glowColor, Offset(x - barWidth / 2f, y), Size(barWidth, blockHeight), androidx.compose.ui.geometry.CornerRadius(2f))
                                val mirrorY = centerY + block * (blockHeight + 2f)
                                drawRoundRect(if (block % 2 == 0) color else glowColor, Offset(x - barWidth / 2f, mirrorY), Size(barWidth, blockHeight), androidx.compose.ui.geometry.CornerRadius(2f))
                            }
                        }
                        else -> Unit
                    }
                }
            }
            VisualizerStyle.RADIAL_CIRCLE, VisualizerStyle.ARC_BURST -> {
                val baseRadius = min(size.width, size.height) * 0.16f
                val outerRadius = min(size.width, size.height) * 0.36f
                values.forEachIndexed { index, value ->
                    val angle = (index.toFloat() / count * 2f * PI.toFloat()) - PI.toFloat() / 2f
                    val inner = if (style == VisualizerStyle.ARC_BURST) baseRadius + value * 8f else baseRadius
                    val outer = baseRadius + value * (outerRadius - baseRadius)
                    val start = Offset(centerX + cos(angle) * inner, centerY + sin(angle) * inner)
                    val end = Offset(centerX + cos(angle) * outer, centerY + sin(angle) * outer)
                    drawLine(glowColor, start, end, 8f, cap = StrokeCap.Round)
                    drawLine(color, start, end, 3f, cap = StrokeCap.Round)
                }
            }
            VisualizerStyle.RIBBON_WAVE -> {
                val top = Path()
                val bottom = Path()
                values.forEachIndexed { index, value ->
                    val x = centerX - width / 2f + step * index
                    val yTop = centerY - value * maxHeight
                    val yBottom = centerY + value * maxHeight
                    if (index == 0) {
                        top.moveTo(x, yTop)
                        bottom.moveTo(x, yBottom)
                    } else {
                        val prevX = centerX - width / 2f + step * (index - 1)
                        val midX = (prevX + x) / 2f
                        top.quadraticTo(prevX, centerY - values[index - 1] * maxHeight, midX, (centerY - values[index - 1] * maxHeight + yTop) / 2f)
                        bottom.quadraticTo(prevX, centerY + values[index - 1] * maxHeight, midX, (centerY + values[index - 1] * maxHeight + yBottom) / 2f)
                    }
                }
                val fill = Path().apply {
                    addPath(top)
                    lineTo(centerX + width / 2f, centerY + values.last() * maxHeight)
                    addPath(bottom)
                    close()
                }
                drawPath(fill, glowColor)
                drawPath(top, color, style = Stroke(width = 3f, cap = StrokeCap.Round))
                drawPath(bottom, color, style = Stroke(width = 3f, cap = StrokeCap.Round))
            }
        }
    }
}
