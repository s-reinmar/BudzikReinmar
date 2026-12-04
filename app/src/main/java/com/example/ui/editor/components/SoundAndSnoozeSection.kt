package com.example.ui.editor.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.system.RingtoneOption

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundAndSnoozeSection(
    ringtoneTitle: String,
    ringtoneUri: String?,
    availableRingtones: List<RingtoneOption>,
    isPreviewPlaying: Boolean,
    showFallbackDialog: Boolean,
    vibrate: Boolean,
    snoozeMinutes: Int,
    fadeInSeconds: Int,
    onOpenRingtonePicker: () -> Unit,
    onToggleShortPreview: () -> Unit,
    onSelectFallbackRingtone: (RingtoneOption) -> Unit,
    onDismissFallbackDialog: () -> Unit,
    onStopPreview: () -> Unit,
    onVibrateChange: (Boolean) -> Unit,
    onSnoozeMinutesChange: (Int) -> Unit,
    onFadeInSecondsChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sound_snooze_section"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = stringResource(R.string.editor_sound_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenRingtonePicker() }
                        .padding(vertical = 10.dp)
                        .testTag("ringtone_picker_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.editor_ringtone_label),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = ringtoneTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.editor_ringtone_system_picker_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onToggleShortPreview,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("ringtone_preview_button")
                ) {
                    Icon(
                        imageVector = if (isPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(
                            if (isPreviewPlaying) R.string.editor_ringtone_stop_cd
                            else R.string.editor_ringtone_preview_cd
                        ),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isPreviewPlaying) R.string.editor_ringtone_stop_action
                            else R.string.editor_ringtone_preview_action
                        ),
                        maxLines = 1
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Vibration,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.editor_vibration_label),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.editor_vibration_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = vibrate,
                    onCheckedChange = onVibrateChange,
                    modifier = Modifier.testTag("vibrate_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.editor_fade_in_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            val fadeOptions = listOf(0, 15, 30, 60).let { base ->
                if (fadeInSeconds in base) base else (base + fadeInSeconds).sorted()
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                fadeOptions.forEach { seconds ->
                    val label = if (seconds == 0) {
                        stringResource(R.string.editor_fade_off)
                    } else {
                        stringResource(R.string.seconds_short, seconds)
                    }
                    FilterChip(
                        selected = fadeInSeconds == seconds,
                        onClick = { onFadeInSecondsChange(seconds) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("fade_in_$seconds")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.editor_snooze_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            val snoozeOptions = listOf(5, 10, 15).let { base ->
                if (snoozeMinutes in base) base else (base + snoozeMinutes).sorted()
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                snoozeOptions.forEach { minutes ->
                    FilterChip(
                        selected = snoozeMinutes == minutes,
                        onClick = { onSnoozeMinutesChange(minutes) },
                        label = { Text(stringResource(R.string.minutes_short, minutes)) },
                        modifier = Modifier.testTag("snooze_$minutes")
                    )
                }
            }
        }
    }

    if (showFallbackDialog) {
        AlertDialog(
            onDismissRequest = {
                onStopPreview()
                onDismissFallbackDialog()
            },
            title = { Text(stringResource(R.string.editor_ringtone_dialog_title)) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(availableRingtones, key = { it.uriString ?: "default" }) { option ->
                        val selected = option.uriString == ringtoneUri
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectFallbackRingtone(option) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectFallbackRingtone(option) }
                            )
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            dismissButton = if (isPreviewPlaying) {
                {
                    TextButton(onClick = onStopPreview) {
                        Text(stringResource(R.string.editor_ringtone_stop_preview))
                    }
                }
            } else {
                null
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onStopPreview()
                        onDismissFallbackDialog()
                    },
                    modifier = Modifier.testTag("ringtone_dialog_done")
                ) {
                    Text(stringResource(R.string.editor_save))
                }
            }
        )
    }
}
