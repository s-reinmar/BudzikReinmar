package com.example.ui.ringing

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.mission.WakeMissionType
import com.example.domain.model.AlarmWakeMode
import com.example.domain.model.WakeTriggerReason
import com.example.system.ActiveRingingState
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.DawnAmberBright
import com.example.ui.theme.DawnCoral
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.SleepTeal

@Composable
fun AlarmRingScreen(
    state: ActiveRingingState,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    shakeCount: Int = 0,
    accelerometerAvailable: Boolean = true,
    onPauseMissionAudio: () -> Unit = {}
) {
    val pulseTransition = rememberInfiniteTransition(label = "sunrise_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val glowIntensity = (0.35f + 0.65f * state.sunriseProgress).coerceIn(0.35f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.42f)
            val maxRadius = maxOf(size.width, size.height) * 0.68f * pulseScale

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DawnAmberBright.copy(alpha = 0.48f * glowIntensity),
                        DawnAmber.copy(alpha = 0.28f * glowIntensity),
                        DawnCoral.copy(alpha = 0.14f * glowIntensity),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius
                ),
                radius = maxRadius,
                center = center
            )
        }

        val hasMission = state.wakeMissionType != WakeMissionType.NONE

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 540.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = 24.dp,
                    vertical = if (hasMission) 18.dp else 32.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (hasMission) {
                Arrangement.spacedBy(16.dp)
            } else {
                Arrangement.SpaceBetween
            }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!hasMission) {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (state.triggerReason == WakeTriggerReason.SMART_LIGHT_SLEEP) {
                        SleepTeal.copy(alpha = 0.22f)
                    } else {
                        DawnAmber.copy(alpha = 0.22f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (state.triggerReason == WakeTriggerReason.SMART_LIGHT_SLEEP) {
                                SleepTeal
                            } else {
                                DawnAmberBright
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when (state.triggerReason) {
                                WakeTriggerReason.SMART_LIGHT_SLEEP ->
                                    stringResource(R.string.ringing_smart_badge)
                                WakeTriggerReason.PREVIEW_TEST ->
                                    stringResource(R.string.ringing_sunrise_hint)
                                WakeTriggerReason.SCHEDULED_EXACT ->
                                    stringResource(R.string.ringing_scheduled_badge)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MoonIvory
                        )
                    }
                }
                if (state.wakeMode.usesPolishVoice) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SleepTeal.copy(alpha = 0.24f),
                        modifier = Modifier.testTag("ringing_speaking_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RecordVoiceOver,
                                contentDescription = null,
                                tint = SleepTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (state.wakeMode == AlarmWakeMode.SOUND_AND_VOICE_PL) {
                                        R.string.ringing_mixed_badge
                                    } else {
                                        R.string.ringing_speaking_badge
                                    }
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MoonIvory
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = state.formattedTime,
                    style = MaterialTheme.typography.displayLarge,
                    color = MoonIvory,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = state.label,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MoonIvory.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
                if (state.wakeMode.usesPolishVoice && !state.spokenAnnouncement.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.spokenAnnouncement,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SleepTeal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("ringing_spoken_phrase")
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.canSnooze) {
                    val snoozeLabel = if (state.maxSnoozeCount > 0) {
                        stringResource(
                            R.string.ringing_snooze_with_count,
                            state.snoozeMinutes,
                            state.snoozeCount,
                            state.maxSnoozeCount
                        )
                    } else {
                        stringResource(R.string.ringing_snooze, state.snoozeMinutes)
                    }
                    FilledTonalButton(
                        onClick = onSnooze,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("ringing_snooze_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Snooze,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(
                            text = snoozeLabel,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MoonIvory.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ringing_snooze_limit_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Snooze,
                                contentDescription = null,
                                tint = MoonIvory.copy(alpha = 0.55f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = stringResource(
                                    R.string.ringing_snooze_limit_reached,
                                    state.snoozeCount,
                                    state.maxSnoozeCount
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MoonIvory.copy(alpha = 0.72f)
                            )
                        }
                    }
                }

                when (state.wakeMissionType) {
                    WakeMissionType.NONE -> {
                        SlideToDismissControl(
                            onDismiss = onDismiss,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    WakeMissionType.MATH -> {
                        MathMissionControl(
                            alarmId = state.alarmId,
                            difficulty = state.mathDifficulty,
                            audioPauseRemainingSeconds = state.audioPauseRemainingSeconds,
                            onTypingStarted = onPauseMissionAudio,
                            onSolved = onDismiss,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    WakeMissionType.SHAKE -> {
                        ShakeMissionControl(
                            targetCount = state.shakeTargetCount,
                            shakeCount = shakeCount,
                            accelerometerAvailable = accelerometerAvailable,
                            onFallbackDismiss = onDismiss,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
