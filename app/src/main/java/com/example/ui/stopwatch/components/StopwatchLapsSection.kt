package com.example.ui.stopwatch.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.stopwatch.StopwatchFormatter
import com.example.domain.stopwatch.StopwatchLap

@Composable
fun StopwatchLapsSection(
    laps: List<StopwatchLap>,
    modifier: Modifier = Modifier
) {
    if (laps.isEmpty()) return

    val fastestLapNumber = if (laps.size >= 2) {
        laps.minByOrNull { it.lapDurationMillis }?.number
    } else {
        null
    }
    val slowestLapNumber = if (laps.size >= 2) {
        laps.maxByOrNull { it.lapDurationMillis }?.number
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stopwatch_laps_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.stopwatch_laps_header),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        laps.forEach { lap ->
            val isFastest = lap.number == fastestLapNumber
            val isSlowest = lap.number == slowestLapNumber && !isFastest

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stopwatch_lap_item_${lap.number}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.stopwatch_lap_number, lap.number),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (isFastest || isSlowest) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isFastest) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                }
                            ) {
                                Text(
                                    text = stringResource(
                                        if (isFastest) R.string.stopwatch_lap_fastest
                                        else R.string.stopwatch_lap_slowest
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFastest) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "+${StopwatchFormatter.formatFull(lap.lapDurationMillis)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = StopwatchFormatter.formatFull(lap.totalElapsedMillis),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
