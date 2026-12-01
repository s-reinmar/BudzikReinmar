package com.example.ui.editor.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.Weekday
import com.example.ui.common.formatRepeatSummary
import com.example.ui.common.shortLabelRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepeatDaysSelector(
    selectedDays: Set<Weekday>,
    onToggleDay: (Weekday) -> Unit,
    onSelectPreset: (Set<Weekday>) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("repeat_days_section"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.editor_repeat_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatRepeatSummary(selectedDays),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Weekday.entries.forEach { day ->
                    val isSelected = day in selectedDays
                    val bgColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val fgColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Surface(
                        shape = CircleShape,
                        color = bgColor,
                        border = if (isSelected) null else BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .sizeIn(minWidth = 42.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable { onToggleDay(day) }
                            .testTag("repeat_day_${day.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(day.shortLabelRes()),
                                style = MaterialTheme.typography.labelMedium,
                                color = fgColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = selectedDays == Weekday.WORKDAYS,
                    onClick = { onSelectPreset(Weekday.WORKDAYS) },
                    label = { Text(stringResource(R.string.alarms_weekdays)) },
                    modifier = Modifier.testTag("repeat_preset_workdays")
                )
                FilterChip(
                    selected = selectedDays == Weekday.WEEKENDS,
                    onClick = { onSelectPreset(Weekday.WEEKENDS) },
                    label = { Text(stringResource(R.string.alarms_weekends)) },
                    modifier = Modifier.testTag("repeat_preset_weekends")
                )
                FilterChip(
                    selected = selectedDays == Weekday.ALL,
                    onClick = { onSelectPreset(Weekday.ALL) },
                    label = { Text(stringResource(R.string.alarms_everyday)) },
                    modifier = Modifier.testTag("repeat_preset_everyday")
                )
                FilterChip(
                    selected = selectedDays.isEmpty(),
                    onClick = { onSelectPreset(emptySet()) },
                    label = { Text(stringResource(R.string.alarms_once)) },
                    modifier = Modifier.testTag("repeat_preset_once")
                )
            }
        }
    }
}
