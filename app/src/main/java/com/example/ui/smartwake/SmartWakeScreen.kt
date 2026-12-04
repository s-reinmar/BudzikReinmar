package com.example.ui.smartwake

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.SleepPhase
import com.example.domain.model.SmartSensitivity
import com.example.system.AlarmIntentContract
import com.example.system.AlarmRingingService
import com.example.system.SmartWakeMonitorService
import com.example.ui.common.labelRes
import com.example.ui.smartwake.components.MotionWaveformCanvas

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartWakeScreen(
    viewModel: SmartWakeViewModel,
    onOpenNightClock: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.smart_screen_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.smart_screen_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenNightClock,
                        modifier = Modifier.testTag("smart_header_night_clock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NightsStay,
                            contentDescription = stringResource(R.string.night_clock_open_cd),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            item(key = "active_smart_alarm") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_status_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bedtime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (uiState.isServiceMonitoring) R.string.smart_monitoring_active
                                    else R.string.smart_monitoring_idle
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val smartAlarm = uiState.nextSmartAlarm
                        if (smartAlarm != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = uiState.smartWindowRange ?: smartAlarm.formattedTime(),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = smartAlarm.label.ifBlank {
                                            stringResource(R.string.alarms_default_label)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.alarms_smart_window_short,
                                            smartAlarm.smartWake.windowMinutes
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (uiState.isServiceMonitoring) {
                                        val stopIntent = Intent(
                                            context,
                                            SmartWakeMonitorService::class.java
                                        ).apply {
                                            action = AlarmIntentContract.ACTION_STOP_SMART_MONITOR
                                        }
                                        context.startService(stopIntent)
                                    } else {
                                        val startIntent = Intent(
                                            context,
                                            SmartWakeMonitorService::class.java
                                        ).apply {
                                            action = AlarmIntentContract.ACTION_START_SMART_MONITOR
                                            putExtra(AlarmIntentContract.EXTRA_ALARM_ID, smartAlarm.id)
                                        }
                                        ContextCompat.startForegroundService(context, startIntent)
                                    }
                                },
                                colors = if (uiState.isServiceMonitoring) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    )
                                } else {
                                    ButtonDefaults.buttonColors()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("toggle_smart_watch_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.isServiceMonitoring) {
                                        Icons.Filled.Stop
                                    } else {
                                        Icons.Filled.PlayArrow
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = stringResource(
                                        if (uiState.isServiceMonitoring) R.string.smart_stop_watch
                                        else R.string.smart_start_watch
                                    )
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.smart_no_smart_alarm),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "live_sensor_card") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_sensor_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.smart_sensor_live_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (!uiState.sensorAvailable) {
                            Text(
                                text = stringResource(R.string.smart_sensor_unavailable),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SensorMetricTile(
                                    label = stringResource(R.string.smart_phase_label),
                                    value = phaseLabel(uiState.currentPhase),
                                    modifier = Modifier.weight(1f)
                                )
                                SensorMetricTile(
                                    label = stringResource(R.string.smart_motion_index_label),
                                    value = "%.2f".format(uiState.currentMotionScore),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            MotionWaveformCanvas(
                                samples = uiState.samples,
                                threshold = uiState.calibrationSensitivity.movementThreshold
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SmartSensitivity.entries.forEach { sensitivity ->
                                    FilterChip(
                                        selected = uiState.calibrationSensitivity == sensitivity,
                                        onClick = { viewModel.selectCalibrationSensitivity(sensitivity) },
                                        label = { Text(stringResource(sensitivity.labelRes())) },
                                        modifier = Modifier.testTag(
                                            "calibrate_sensitivity_${sensitivity.name.lowercase()}"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "night_clock_entry") {
                FilledTonalButton(
                    onClick = onOpenNightClock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("smart_open_night_clock_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NightsStay,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.night_clock_entry_button))
                }
            }

            item(key = "sunrise_preview") {
                FilledTonalButton(
                    onClick = {
                        val alarm = uiState.nextSmartAlarm
                        val intent = Intent(context, AlarmRingingService::class.java).apply {
                            action = AlarmIntentContract.ACTION_PREVIEW_ALARM
                            putExtra(AlarmIntentContract.EXTRA_ALARM_HOUR, alarm?.hour ?: 7)
                            putExtra(AlarmIntentContract.EXTRA_ALARM_MINUTE, alarm?.minute ?: 0)
                            putExtra(
                                AlarmIntentContract.EXTRA_ALARM_LABEL,
                                alarm?.label?.ifBlank { context.getString(R.string.smart_preview_sunrise) }
                                    ?: context.getString(R.string.smart_preview_sunrise)
                            )
                            putExtra(AlarmIntentContract.EXTRA_FADE_IN_SECONDS, 15)
                            putExtra(AlarmIntentContract.EXTRA_VIBRATE, alarm?.vibrate ?: true)
                            putExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES, alarm?.snoozeMinutes ?: 10)
                            putExtra(AlarmIntentContract.EXTRA_RINGTONE_URI, alarm?.ringtoneUri)
                        }
                        ContextCompat.startForegroundService(context, intent)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("smart_preview_sunrise_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WbTwilight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.smart_preview_sunrise))
                }
            }

            item(key = "placement_tip") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.smart_tip_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.smart_tip_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun phaseLabel(phase: SleepPhase): String = when (phase) {
    SleepPhase.DEEP_SLEEP -> stringResource(R.string.smart_phase_deep)
    SleepPhase.LIGHT_SLEEP -> stringResource(R.string.smart_phase_light)
    SleepPhase.AWAKE -> stringResource(R.string.smart_phase_awake)
}
