package com.example.ui.smartwake.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.model.MotionSample

/**
 * Real-time accelerometer motion energy waveform plotted on Jetpack Compose Canvas.
 */
@Composable
fun MotionWaveformCanvas(
    samples: List<MotionSample>,
    threshold: Float,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.secondary
    val thresholdColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
    ) {
        val maxScale = 2.0f
        val chartHeight = size.height
        val chartWidth = size.width

        // Horizontal reference guides
        listOf(0.25f, 0.5f, 0.75f).forEach { fraction ->
            val y = chartHeight * fraction
            drawLine(
                color = gridColor.copy(alpha = 0.45f),
                start = Offset(0f, y),
                end = Offset(chartWidth, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Light-sleep trigger threshold dashed line
        val thresholdNormalized = (threshold / maxScale).coerceIn(0.05f, 0.95f)
        val thresholdY = chartHeight * (1f - thresholdNormalized)
        drawLine(
            color = thresholdColor.copy(alpha = 0.85f),
            start = Offset(0f, thresholdY),
            end = Offset(chartWidth, thresholdY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
        )

        if (samples.size < 2) {
            // Baseline when sensor is still initializing
            drawLine(
                color = lineColor.copy(alpha = 0.5f),
                start = Offset(0f, chartHeight - 8.dp.toPx()),
                end = Offset(chartWidth, chartHeight - 8.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
            return@Canvas
        }

        val stepX = chartWidth / (samples.size - 1).coerceAtLeast(1)
        val linePath = Path()
        val fillPath = Path()

        samples.forEachIndexed { index, sample ->
            val x = index * stepX
            val normalized = (sample.smoothedScore / maxScale).coerceIn(0f, 1f)
            val y = chartHeight - (normalized * (chartHeight - 16.dp.toPx())) - 8.dp.toPx()

            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, chartHeight)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        val lastX = (samples.size - 1) * stepX
        val lastNormalized = (samples.last().smoothedScore / maxScale).coerceIn(0f, 1f)
        val lastY = chartHeight - (lastNormalized * (chartHeight - 16.dp.toPx())) - 8.dp.toPx()

        fillPath.lineTo(lastX, chartHeight)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = 0.34f),
                    Color.Transparent
                )
            )
        )

        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        drawCircle(
            color = lineColor.copy(alpha = 0.28f),
            radius = 9.dp.toPx(),
            center = Offset(lastX, lastY)
        )
        drawCircle(
            color = lineColor,
            radius = 4.dp.toPx(),
            center = Offset(lastX, lastY)
        )
    }
}
