package com.example.ui.ringing

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.mission.MathDifficulty
import com.example.domain.mission.MathProblemGenerator
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.DawnAmberBright
import com.example.ui.theme.DawnCoral
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.OnDawnAmber
import com.example.ui.theme.SleepTeal

@Composable
fun MathMissionControl(
    alarmId: Long,
    difficulty: MathDifficulty,
    audioPauseRemainingSeconds: Int,
    onTypingStarted: () -> Unit,
    onSolved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val problem = remember(alarmId, difficulty) {
        MathProblemGenerator.generate(difficulty)
    }
    var answerInput by remember(alarmId, difficulty) { mutableStateOf("") }
    var showWrongAnswerError by remember(alarmId, difficulty) { mutableStateOf(false) }

    val difficultyLabelRes = when (difficulty) {
        MathDifficulty.EASY -> R.string.mission_math_easy_short
        MathDifficulty.MEDIUM -> R.string.mission_math_medium_short
        MathDifficulty.HARD -> R.string.mission_math_hard_short
    }

    fun submitAnswer() {
        val entered = answerInput.toIntOrNull()
        if (entered != null && entered == problem.answer) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSolved()
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            showWrongAnswerError = true
            answerInput = ""
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MoonIvory.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, DawnAmber.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ringing_math_mission_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Calculate,
                        contentDescription = null,
                        tint = DawnAmberBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.ringing_mission_math_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = MoonIvory
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = DawnAmber.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = stringResource(difficultyLabelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = DawnAmberBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (audioPauseRemainingSeconds > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SleepTeal.copy(alpha = 0.22f),
                    modifier = Modifier.testTag("ringing_math_pause_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VolumeOff,
                            contentDescription = null,
                            tint = SleepTeal,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.ringing_mission_math_paused,
                                audioPauseRemainingSeconds
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MoonIvory
                        )
                    }
                }
            }

            Text(
                text = "${problem.expression} = ?",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MoonIvory,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("ringing_math_expression")
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MoonIvory.copy(alpha = 0.12f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (showWrongAnswerError) DawnCoral else MoonIvory.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ringing_math_answer_box")
            ) {
                Text(
                    text = answerInput.ifEmpty {
                        stringResource(R.string.ringing_mission_math_answer_placeholder)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (answerInput.isEmpty()) MoonIvory.copy(alpha = 0.45f) else DawnAmberBright,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 16.dp)
                )
            }

            if (showWrongAnswerError) {
                Text(
                    text = stringResource(R.string.ringing_mission_math_wrong),
                    style = MaterialTheme.typography.bodySmall,
                    color = DawnCoral,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("ringing_math_error")
                )
            } else {
                Text(
                    text = stringResource(R.string.ringing_mission_math_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MoonIvory.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowDigits ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowDigits.forEach { digit ->
                            FilledTonalButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTypingStarted()
                                    showWrongAnswerError = false
                                    if (answerInput.length < 4) {
                                        answerInput += digit
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("mission_math_key_$digit")
                            ) {
                                Text(
                                    text = digit,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTypingStarted()
                            showWrongAnswerError = false
                            if (answerInput.isNotEmpty()) {
                                answerInput = answerInput.dropLast(1)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mission_math_backspace")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = stringResource(R.string.ringing_mission_math_backspace_cd),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTypingStarted()
                            showWrongAnswerError = false
                            if (answerInput.length < 4) {
                                answerInput += "0"
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mission_math_key_0")
                    ) {
                        Text(
                            text = "0",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Button(
                        onClick = ::submitAnswer,
                        enabled = answerInput.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DawnAmber,
                            contentColor = OnDawnAmber
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mission_math_submit")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = stringResource(R.string.ringing_mission_math_submit_cd),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ShakeMissionControl(
    targetCount: Int,
    shakeCount: Int,
    accelerometerAvailable: Boolean,
    onFallbackDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTarget = targetCount.coerceAtLeast(1)
    val clampedCount = shakeCount.coerceIn(0, safeTarget)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedCount.toFloat() / safeTarget.toFloat(),
        label = "shake_mission_progress"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MoonIvory.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, SleepTeal.copy(alpha = 0.50f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ringing_shake_mission_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ScreenRotation,
                    contentDescription = null,
                    tint = SleepTeal,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.ringing_mission_shake_badge),
                    style = MaterialTheme.typography.titleSmall,
                    color = MoonIvory
                )
            }

            if (accelerometerAvailable) {
                Text(
                    text = stringResource(
                        R.string.ringing_mission_shake_progress,
                        clampedCount,
                        safeTarget
                    ),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = DawnAmberBright,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("mission_shake_progress_text")
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                ) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = DawnAmberBright,
                        trackColor = MoonIvory.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .testTag("mission_shake_progress_bar")
                    )
                }

                Text(
                    text = stringResource(R.string.ringing_mission_shake_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MoonIvory.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = stringResource(R.string.ringing_mission_shake_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = DawnAmberBright,
                    textAlign = TextAlign.Center
                )
                SlideToDismissControl(
                    onDismiss = onFallbackDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
