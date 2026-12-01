package com.example.ui.stopwatch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.stopwatch.components.StopwatchControls
import com.example.ui.stopwatch.components.StopwatchLapsSection
import com.example.ui.stopwatch.components.StopwatchReadoutCard

@Composable
fun StopwatchScreen(
    viewModel: StopwatchViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.stopwatch_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item(key = "readout") {
                StopwatchReadoutCard(
                    elapsedMillis = uiState.elapsedMillis,
                    currentLapMillis = uiState.currentLapMillis,
                    phase = uiState.phase,
                    hasLaps = uiState.laps.isNotEmpty()
                )
            }

            item(key = "controls") {
                StopwatchControls(
                    phase = uiState.phase,
                    onStartOrResume = viewModel::onStartOrResume,
                    onPause = viewModel::onPause,
                    onReset = viewModel::onReset,
                    onLap = viewModel::onLap
                )
            }

            if (uiState.laps.isNotEmpty()) {
                item(key = "laps") {
                    StopwatchLapsSection(laps = uiState.laps)
                }
            }
        }
    }
}
