package com.example.ui.timer.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.example.domain.timer.TimerTimeParts

@Composable
fun TimerReadoutHeader(
    parts: TimerTimeParts,
    hasInput: Boolean,
    modifier: Modifier = Modifier
) {
    val activeDigitColor = if (hasInput) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    }
    val separatorColor = if (hasInput) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("timer_readout_header"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 22.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimeSegmentColumn(
                value = "%02d".format(parts.hours),
                unitLabel = stringResource(R.string.timer_unit_hours),
                digitColor = activeDigitColor,
                testTag = "timer_hours_value"
            )

            Text(
                text = ":",
                style = MaterialTheme.typography.displayMedium,
                color = separatorColor,
                modifier = Modifier.padding(bottom = 18.dp)
            )

            TimeSegmentColumn(
                value = "%02d".format(parts.minutes),
                unitLabel = stringResource(R.string.timer_unit_minutes),
                digitColor = activeDigitColor,
                testTag = "timer_minutes_value"
            )

            Text(
                text = ":",
                style = MaterialTheme.typography.displayMedium,
                color = separatorColor,
                modifier = Modifier.padding(bottom = 18.dp)
            )

            TimeSegmentColumn(
                value = "%02d".format(parts.seconds),
                unitLabel = stringResource(R.string.timer_unit_seconds),
                digitColor = activeDigitColor,
                testTag = "timer_seconds_value"
            )
        }
    }
}

@Composable
private fun TimeSegmentColumn(
    value: String,
    unitLabel: String,
    digitColor: androidx.compose.ui.graphics.Color,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium,
            color = digitColor,
            modifier = Modifier.testTag(testTag)
        )
        Text(
            text = unitLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
