package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AlarmWakeMode
import com.example.domain.speech.PolishTimeSpeechFormatter
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Dedicated Settings section allowing the user to switch between Classic Sound,
 * Polish Speaking Time, and Mixed (Sound + Voice with audio ducking), customize
 * Polish TTS personalization & speech rate (0.75x–1.25x), and test the voice.
 */
@Composable
fun AlarmWakeVariantSection(
    selectedMode: AlarmWakeMode,
    ttsIncludeLabel: Boolean,
    ttsIncludeGreeting: Boolean,
    ttsSpeechRate: Float,
    ttsMissingWarning: Boolean,
    onSelectMode: (AlarmWakeMode) -> Unit,
    onSetTtsIncludeLabel: (Boolean) -> Unit,
    onSetTtsIncludeGreeting: (Boolean) -> Unit,
    onSetTtsSpeechRate: (Float) -> Unit,
    onTestPolishVoice: (sampleLabel: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sampleLabel = stringResource(R.string.settings_tts_sample_label)
    val nowCalendar = remember { Calendar.getInstance() }
    val previewPhrase = remember(ttsIncludeLabel, ttsIncludeGreeting, sampleLabel) {
        PolishTimeSpeechFormatter.formatSpokenAnnouncement(
            hour = nowCalendar.get(Calendar.HOUR_OF_DAY),
            minute = nowCalendar.get(Calendar.MINUTE),
            label = sampleLabel,
            includeGreeting = ttsIncludeGreeting,
            includeLabel = ttsIncludeLabel
        )
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_wake_variant_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_section_wake_variant),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            WakeVariantOptionCard(
                title = stringResource(R.string.settings_variant_classic_title),
                description = stringResource(R.string.settings_variant_classic_desc),
                icon = Icons.Filled.MusicNote,
                selected = selectedMode == AlarmWakeMode.CLASSIC_SOUND,
                onClick = { onSelectMode(AlarmWakeMode.CLASSIC_SOUND) },
                testTag = "settings_variant_classic"
            )

            WakeVariantOptionCard(
                title = stringResource(R.string.settings_variant_speaking_title),
                description = stringResource(R.string.settings_variant_speaking_desc),
                icon = Icons.Filled.RecordVoiceOver,
                selected = selectedMode == AlarmWakeMode.SPEAKING_TIME_PL,
                onClick = { onSelectMode(AlarmWakeMode.SPEAKING_TIME_PL) },
                testTag = "settings_variant_speaking"
            )

            WakeVariantOptionCard(
                title = stringResource(R.string.settings_variant_mixed_title),
                description = stringResource(R.string.settings_variant_mixed_desc),
                icon = Icons.Filled.GraphicEq,
                selected = selectedMode == AlarmWakeMode.SOUND_AND_VOICE_PL,
                onClick = { onSelectMode(AlarmWakeMode.SOUND_AND_VOICE_PL) },
                testTag = "settings_variant_mixed"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Polish TTS personalization + speech rate controls
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_tts_personalization_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_tts_personalization_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_tts_include_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_tts_include_label_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = ttsIncludeLabel,
                            onCheckedChange = onSetTtsIncludeLabel,
                            modifier = Modifier.testTag("settings_tts_label_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_tts_include_greeting),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_tts_include_greeting_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = ttsIncludeGreeting,
                            onCheckedChange = onSetTtsIncludeGreeting,
                            modifier = Modifier.testTag("settings_tts_greeting_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Speech rate slider (0.75x - 1.25x in 0.05x increments)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.settings_tts_speech_rate),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.settings_tts_speech_rate_value,
                                    ttsSpeechRate.coerceIn(0.75f, 1.25f)
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("settings_tts_speech_rate_value")
                            )
                        }

                        Slider(
                            value = ttsSpeechRate.coerceIn(0.75f, 1.25f),
                            onValueChange = { raw ->
                                val stepped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.75f, 1.25f)
                                onSetTtsSpeechRate(stepped)
                            },
                            valueRange = 0.75f..1.25f,
                            steps = 9,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_tts_speech_rate_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_tts_speech_rate_value, 0.75f),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.settings_tts_speech_rate_value, 1.00f),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.settings_tts_speech_rate_value, 1.25f),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Live formatted announcement preview
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_tts_phrase_preview")
                    ) {
                        Text(
                            text = previewPhrase,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = { onTestPolishVoice(sampleLabel) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_test_voice_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.settings_variant_test_voice),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (ttsMissingWarning) {
                Text(
                    text = stringResource(R.string.settings_variant_tts_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("settings_tts_missing_notice")
                )
            }
        }
    }
}

@Composable
private fun WakeVariantOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioButton(
                selected = selected,
                onClick = null
            )
        }
    }
}
