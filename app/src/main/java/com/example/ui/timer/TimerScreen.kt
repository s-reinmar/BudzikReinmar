package com.example.ui.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.system.TimerPhase
import com.example.ui.timer.components.ActiveTimerRing
import com.example.ui.timer.components.TimerKeypadGrid
import com.example.ui.timer.components.TimerReadoutHeader

@Composable
fun TimerScreen(
    viewModel: TimerViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.timer_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            AnimatedContent(
                targetState = uiState.phase == TimerPhase.IDLE,
                label = "timer_mode_transition"
            ) { isIdle ->
                if (isIdle) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. 00 (godziny) : 00 (minuty) : 00 (sekundy)
                        TimerReadoutHeader(
                            parts = uiState.displayParts,
                            hasInput = uiState.canStart
                        )

                        // 2. Predefined durations: 1 min, 5 min, 10 min, 15 min
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("timer_presets_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 5, 10, 15).forEach { minutes ->
                                FilterChip(
                                    selected = uiState.selectedPresetMinutes == minutes,
                                    onClick = { viewModel.onPresetSelected(minutes) },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.minutes_short, minutes),
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("timer_preset_$minutes")
                                )
                            }
                        }

                        // 3. Start button ("Rozpocznij")
                        Button(
                            onClick = viewModel::onStartPressed,
                            enabled = uiState.canStart,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("timer_start_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.timer_start),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        // 4. Numeric keypad: 1-9, 00, 0, (del)
                        TimerKeypadGrid(
                            onDigitClick = viewModel::onDigitPressed,
                            onDoubleZeroClick = viewModel::onDoubleZeroPressed,
                            onDeleteClick = viewModel::onDeletePressed,
                            onClearLongClick = viewModel::onClearPressed
                        )
                    }
                } else {
                    ActiveTimerRing(
                        state = uiState,
                        onPause = viewModel::onPausePressed,
                        onResume = viewModel::onResumePressed,
                        onAddOneMinute = viewModel::onAddOneMinutePressed,
                        onRestart = viewModel::onRestartPressed,
                        onReset = viewModel::onResetPressed,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
