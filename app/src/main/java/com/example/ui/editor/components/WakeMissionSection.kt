package com.example.ui.editor.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.mission.MathDifficulty
import com.example.domain.mission.WakeMissionType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WakeMissionSection(
    missionType: WakeMissionType,
    mathDifficulty: MathDifficulty,
    shakeTargetCount: Int,
    onMissionTypeChange: (WakeMissionType) -> Unit,
    onMathDifficultyChange: (MathDifficulty) -> Unit,
    onShakeTargetCountChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wake_mission_section"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.mission_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.mission_section_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(2.dp))

            MissionOptionCard(
                title = stringResource(R.string.mission_none_title),
                description = stringResource(R.string.mission_none_desc),
                icon = Icons.Outlined.AlarmOff,
                selected = missionType == WakeMissionType.NONE,
                onClick = { onMissionTypeChange(WakeMissionType.NONE) },
                testTag = "mission_option_none"
            )

            MissionOptionCard(
                title = stringResource(R.string.mission_math_title),
                description = stringResource(R.string.mission_math_desc),
                icon = Icons.Outlined.Calculate,
                selected = missionType == WakeMissionType.MATH,
                onClick = { onMissionTypeChange(WakeMissionType.MATH) },
                testTag = "mission_option_math"
            )

            MissionOptionCard(
                title = stringResource(R.string.mission_shake_title),
                description = stringResource(R.string.mission_shake_desc, shakeTargetCount),
                icon = Icons.Outlined.ScreenRotation,
                selected = missionType == WakeMissionType.SHAKE,
                onClick = { onMissionTypeChange(WakeMissionType.SHAKE) },
                testTag = "mission_option_shake"
            )

            AnimatedVisibility(visible = missionType == WakeMissionType.MATH) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = stringResource(R.string.mission_math_difficulty_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MathDifficulty.entries.forEach { difficulty ->
                            val labelRes = when (difficulty) {
                                MathDifficulty.EASY -> R.string.mission_math_easy
                                MathDifficulty.MEDIUM -> R.string.mission_math_medium
                                MathDifficulty.HARD -> R.string.mission_math_hard
                            }
                            FilterChip(
                                selected = mathDifficulty == difficulty,
                                onClick = { onMathDifficultyChange(difficulty) },
                                label = { Text(stringResource(labelRes)) },
                                modifier = Modifier.testTag("mission_math_${difficulty.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = missionType == WakeMissionType.SHAKE) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = stringResource(R.string.mission_shake_count_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val shakeOptions = listOf(5, 10, 15, 20).let { base ->
                        if (shakeTargetCount in base) base else (base + shakeTargetCount).sorted()
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        shakeOptions.forEach { count ->
                            FilterChip(
                                selected = shakeTargetCount == count,
                                onClick = { onShakeTargetCountChange(count) },
                                label = { Text(stringResource(R.string.mission_shake_count_chip, count)) },
                                modifier = Modifier.testTag("mission_shake_count_$count")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionOptionCard(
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
                .heightIn(min = 60.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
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
                modifier = Modifier.size(22.dp)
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
