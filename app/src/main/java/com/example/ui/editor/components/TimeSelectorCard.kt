package com.example.ui.editor.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimeSelectorCard(
    hour: Int,
    minute: Int,
    onTimeChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPickerDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("time_selector_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimeUnitStepper(
                    value = hour,
                    onIncrement = { onTimeChange((hour + 1) % 24, minute) },
                    onDecrement = { onTimeChange((hour + 23) % 24, minute) },
                    onTapValue = { showPickerDialog = true },
                    testTagPrefix = "hour"
                )

                Text(
                    text = ":",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                TimeUnitStepper(
                    value = minute,
                    onIncrement = { onTimeChange(hour, (minute + 1) % 60) },
                    onDecrement = { onTimeChange(hour, (minute + 59) % 60) },
                    onTapValue = { showPickerDialog = true },
                    testTagPrefix = "minute"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = { showPickerDialog = true },
                modifier = Modifier.testTag("open_clock_dial_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(text = "Wybierz na tarczy zegara")
            }

            Spacer(modifier = Modifier.height(8.dp))

            val quickPresets = listOf(6 to 0, 6 to 30, 7 to 0, 7 to 30, 8 to 0)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                quickPresets.forEach { (presetHour, presetMinute) ->
                    val selected = hour == presetHour && minute == presetMinute
                    FilterChip(
                        selected = selected,
                        onClick = { onTimeChange(presetHour, presetMinute) },
                        label = { Text("%02d:%02d".format(presetHour, presetMinute)) },
                        modifier = Modifier.testTag("preset_time_${presetHour}_${presetMinute}")
                    )
                }
            }
        }
    }

    if (showPickerDialog) {
        val pickerState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showPickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeChange(pickerState.hour, pickerState.minute)
                        showPickerDialog = false
                    },
                    modifier = Modifier.testTag("time_picker_confirm")
                ) {
                    Text(stringResource(R.string.editor_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPickerDialog = false }) {
                    Text(stringResource(R.string.editor_cancel))
                }
            },
            text = {
                TimePicker(state = pickerState)
            }
        )
    }
}

@Composable
private fun TimeUnitStepper(
    value: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onTapValue: () -> Unit,
    testTagPrefix: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(
            onClick = onIncrement,
            modifier = Modifier.testTag("${testTagPrefix}_increment")
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = "Zwiększ",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onTapValue)
                .testTag("${testTagPrefix}_value")
        ) {
            Text(
                text = "%02d".format(value),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }

        IconButton(
            onClick = onDecrement,
            modifier = Modifier.testTag("${testTagPrefix}_decrement")
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Zmniejsz",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
