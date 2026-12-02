package com.example.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.system.TimerPhase
import com.example.system.TimerState

/**
 * Persistent mini-banner allowing the user to monitor, pause/resume, or turn off
 * an active or finished timer from any tab without navigating into the Timer screen.
 */
@Composable
fun ActiveTimerGlobalBanner(
    timerState: TimerState,
    visible: Boolean,
    onOpenTimer: () -> Unit,
    onTogglePause: () -> Unit,
    onStopTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && timerState.isActive,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        val isFinished = timerState.phase == TimerPhase.FINISHED
        val containerColor = if (isFinished) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
        val contentColor = if (isFinished) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        }

        val statusText = when (timerState.phase) {
            TimerPhase.RUNNING -> stringResource(R.string.timer_banner_running, timerState.formattedTime)
            TimerPhase.PAUSED -> stringResource(R.string.timer_banner_paused, timerState.formattedTime)
            TimerPhase.FINISHED -> stringResource(R.string.timer_banner_finished)
            TimerPhase.IDLE -> ""
        }

        Surface(
            color = containerColor,
            contentColor = contentColor,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clickable(onClick = onOpenTimer)
                .testTag("active_timer_global_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor,
                    modifier = Modifier.weight(1f)
                )

                if (!isFinished) {
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.testTag("timer_banner_pause_resume")
                    ) {
                        Icon(
                            imageVector = if (timerState.phase == TimerPhase.RUNNING) {
                                Icons.Filled.Pause
                            } else {
                                Icons.Filled.PlayArrow
                            },
                            contentDescription = stringResource(
                                if (timerState.phase == TimerPhase.RUNNING) R.string.timer_pause
                                else R.string.timer_resume
                            ),
                            tint = contentColor
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onStopTimer,
                    modifier = Modifier.testTag("timer_banner_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.timer_banner_dismiss),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
    }
}
