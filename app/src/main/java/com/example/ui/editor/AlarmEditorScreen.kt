package com.example.ui.editor

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.system.AlarmIntentContract
import com.example.system.AlarmRingingService
import com.example.ui.editor.components.RepeatDaysSelector
import com.example.ui.editor.components.SmartWakeConfigSection
import com.example.ui.editor.components.SoundAndSnoozeSection
import com.example.ui.editor.components.TimeSelectorCard
import com.example.ui.editor.components.WakeMissionSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorScreen(
    viewModel: AlarmEditorViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showFallbackRingtoneDialog by remember { mutableStateOf(false) }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            viewModel.onSystemRingtonePicked(pickedUri?.toString())
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopRingtonePreview() }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (uiState.isEditingExisting) R.string.editor_title_edit
                            else R.string.editor_title_new
                        )
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            viewModel.stopRingtonePreview()
                            onNavigateBack()
                        },
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.editor_back_cd)
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = { viewModel.saveAlarm(onNavigateBack) },
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("editor_save_button")
                    ) {
                        Text(stringResource(R.string.editor_save))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 36.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "time_selector") {
                        TimeSelectorCard(
                            hour = uiState.hour,
                            minute = uiState.minute,
                            onTimeChange = viewModel::updateTime
                        )
                    }

                    item(key = "label_input") {
                        OutlinedTextField(
                            value = uiState.label,
                            onValueChange = viewModel::updateLabel,
                            singleLine = true,
                            label = { Text(stringResource(R.string.editor_label_hint)) },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alarm_label_input")
                        )
                    }

                    item(key = "repeat_days") {
                        RepeatDaysSelector(
                            selectedDays = uiState.repeatDays,
                            onToggleDay = viewModel::toggleRepeatDay,
                            onSelectPreset = viewModel::setRepeatDaysPreset
                        )
                    }

                    item(key = "smart_wake") {
                        SmartWakeConfigSection(
                            enabled = uiState.smartWakeEnabled,
                            windowMinutes = uiState.smartWindowMinutes,
                            sensitivity = uiState.smartSensitivity,
                            onEnabledChange = viewModel::setSmartWakeEnabled,
                            onWindowMinutesChange = viewModel::setSmartWindowMinutes,
                            onSensitivityChange = viewModel::setSmartSensitivity
                        )
                    }

                    item(key = "sound_snooze") {
                        val pickerTitle = stringResource(R.string.editor_ringtone_dialog_title)
                        SoundAndSnoozeSection(
                            ringtoneTitle = uiState.ringtoneTitle,
                            ringtoneUri = uiState.ringtoneUri,
                            availableRingtones = uiState.availableRingtones,
                            isPreviewPlaying = uiState.isPreviewPlaying,
                            showFallbackDialog = showFallbackRingtoneDialog,
                            vibrate = uiState.vibrate,
                            snoozeMinutes = uiState.snoozeMinutes,
                            fadeInSeconds = uiState.fadeInSeconds,
                            onOpenRingtonePicker = {
                                viewModel.stopRingtonePreview()
                                val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, pickerTitle)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                    val existingUri = uiState.ringtoneUri?.takeIf { it.isNotBlank() }
                                        ?.let { Uri.parse(it) }
                                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                                }
                                val launched = runCatching {
                                    if (pickerIntent.resolveActivity(context.packageManager) != null) {
                                        ringtonePickerLauncher.launch(pickerIntent)
                                        true
                                    } else {
                                        false
                                    }
                                }.getOrDefault(false)
                                if (!launched) {
                                    showFallbackRingtoneDialog = true
                                }
                            },
                            onToggleShortPreview = viewModel::toggleShortPreview,
                            onSelectFallbackRingtone = viewModel::selectRingtone,
                            onDismissFallbackDialog = { showFallbackRingtoneDialog = false },
                            onStopPreview = viewModel::stopRingtonePreview,
                            onVibrateChange = viewModel::setVibrate,
                            onSnoozeMinutesChange = viewModel::setSnoozeMinutes,
                            onFadeInSecondsChange = viewModel::setFadeInSeconds
                        )
                    }

                    item(key = "wake_mission") {
                        WakeMissionSection(
                            missionType = uiState.wakeMissionType,
                            mathDifficulty = uiState.mathDifficulty,
                            shakeTargetCount = uiState.shakeTargetCount,
                            onMissionTypeChange = viewModel::setWakeMissionType,
                            onMathDifficultyChange = viewModel::setMathDifficulty,
                            onShakeTargetCountChange = viewModel::setShakeTargetCount
                        )
                    }

                    item(key = "actions") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    viewModel.stopRingtonePreview()
                                    val previewIntent = Intent(
                                        context,
                                        AlarmRingingService::class.java
                                    ).apply {
                                        action = AlarmIntentContract.ACTION_PREVIEW_ALARM
                                        putExtra(AlarmIntentContract.EXTRA_ALARM_HOUR, uiState.hour)
                                        putExtra(AlarmIntentContract.EXTRA_ALARM_MINUTE, uiState.minute)
                                        putExtra(AlarmIntentContract.EXTRA_ALARM_LABEL, uiState.label)
                                        putExtra(
                                            AlarmIntentContract.EXTRA_FADE_IN_SECONDS,
                                            uiState.fadeInSeconds
                                        )
                                        putExtra(AlarmIntentContract.EXTRA_VIBRATE, uiState.vibrate)
                                        putExtra(
                                            AlarmIntentContract.EXTRA_SNOOZE_MINUTES,
                                            uiState.snoozeMinutes
                                        )
                                        putExtra(
                                            AlarmIntentContract.EXTRA_RINGTONE_URI,
                                            uiState.ringtoneUri
                                        )
                                        putExtra(
                                            AlarmIntentContract.EXTRA_WAKE_MISSION_TYPE,
                                            uiState.wakeMissionType.name
                                        )
                                        putExtra(
                                            AlarmIntentContract.EXTRA_MATH_DIFFICULTY,
                                            uiState.mathDifficulty.name
                                        )
                                        putExtra(
                                            AlarmIntentContract.EXTRA_SHAKE_TARGET_COUNT,
                                            uiState.shakeTargetCount
                                        )
                                    }
                                    ContextCompat.startForegroundService(context, previewIntent)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("editor_test_alarm_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(stringResource(R.string.editor_test_alarm))
                                }
                            }

                            if (uiState.isEditingExisting) {
                                OutlinedButton(
                                    onClick = { viewModel.deleteAlarm(onNavigateBack) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("editor_delete_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(stringResource(R.string.editor_delete))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}
