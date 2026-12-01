package com.example.ui.stopwatch.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.stopwatch.StopwatchFormatter
import com.example.system.StopwatchPhase

@Composable
fun StopwatchReadoutCard(
    elapsedMillis: Long,
    currentLapMillis: Long,
    phase: StopwatchPhase,
    hasLaps: Boolean,
    modifier: Modifier = Modifier
) {
    val formatted = StopwatchFormatter.formatParts(elapsedMillis)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val accentColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    // 60-second sweep progress for tactile visual motion
    val secondsSweep = ((elapsedMillis % 60_000L).toFloat() / 60_000f) * 360f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stopwatch_readout_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            // Subtle progress arc around the digital dial
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                val diameter = minOf(size.width, size.height)
                val stroke = 5.dp.toPx()
                val topLeft = Offset(
                    x = (size.width - diameter) / 2f + stroke / 2f,
                    y = (size.height - diameter) / 2f + stroke / 2f
                )
                val arcSize = Size(diameter - stroke, diameter - stroke)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                if (elapsedMillis > 0L) {
                    drawArc(
                        color = if (phase == StopwatchPhase.RUNNING) accentColor else secondaryColor,
                        startAngle = -90f,
                        sweepAngle = secondsSweep.coerceAtLeast(3f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.testTag("stopwatch_time_value")
                ) {
                    Text(
                        text = formatted.minutesSeconds,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = ".${formatted.centiseconds}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.stopwatch_units_caption),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hasLaps && elapsedMillis > 0L) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${stringResource(R.string.stopwatch_current_lap)}: ${
                            StopwatchFormatter.formatFull(currentLapMillis)
                        }",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.testTag("stopwatch_current_lap_value")
                    )
                }
            }
        }
    }
}
