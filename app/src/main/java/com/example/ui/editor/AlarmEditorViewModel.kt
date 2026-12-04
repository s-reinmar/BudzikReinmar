package com.example.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.repository.AlarmRepository
import com.example.domain.mission.MathDifficulty
import com.example.domain.mission.ShakeMissionDetector
import com.example.domain.mission.WakeMissionType
import com.example.domain.model.Alarm
import com.example.domain.model.SmartSensitivity
import com.example.domain.model.SmartWakeConfig
import com.example.domain.model.Weekday
import com.example.system.AlarmScheduler
import com.example.system.RingtoneCatalog
import com.example.system.RingtoneOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class AlarmEditorUiState(
    val alarmId: Long = 0L,
    val isEditingExisting: Boolean = false,
    val isLoading: Boolean = true,
    val hour: Int = 7,
    val minute: Int = 0,
    val label: String = "",
    val repeatDays: Set<Weekday> = Weekday.WORKDAYS,
    val smartWakeEnabled: Boolean = true,
    val smartWindowMinutes: Int = 30,
    val smartSensitivity: SmartSensitivity = SmartSensitivity.MEDIUM,
    val fadeInSeconds: Int = 60,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 10,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String = "",
    val availableRingtones: List<RingtoneOption> = emptyList(),
    val isPreviewPlaying: Boolean = false,
    val wakeMissionType: WakeMissionType = WakeMissionType.NONE,
    val mathDifficulty: MathDifficulty = MathDifficulty.MEDIUM,
    val shakeTargetCount: Int = ShakeMissionDetector.DEFAULT_SHAKE_TARGET_COUNT
)

class AlarmEditorViewModel(
    private val alarmId: Long,
    private val defaultRingtoneLabel: String,
    private val alarmRepository: AlarmRepository,
    private val preferencesRepository: PreferencesRepository,
    private val alarmScheduler: AlarmScheduler,
    private val ringtoneCatalog: RingtoneCatalog
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AlarmEditorUiState(
            alarmId = alarmId,
            isEditingExisting = alarmId > 0L,
            ringtoneTitle = defaultRingtoneLabel
        )
    )
    val uiState: StateFlow<AlarmEditorUiState> = _uiState.asStateFlow()

    private var previewJob: Job? = null

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val ringtones = ringtoneCatalog.loadAlarmRingtones(defaultRingtoneLabel)
            val existing = if (alarmId > 0L) alarmRepository.getById(alarmId) else null

            if (existing != null) {
                _uiState.value = AlarmEditorUiState(
                    alarmId = existing.id,
                    isEditingExisting = true,
                    isLoading = false,
                    hour = existing.hour,
                    minute = existing.minute,
                    label = existing.label,
                    repeatDays = existing.repeatDays,
                    smartWakeEnabled = existing.smartWake.enabled,
                    smartWindowMinutes = existing.smartWake.windowMinutes,
                    smartSensitivity = existing.smartWake.sensitivity,
                    fadeInSeconds = existing.smartWake.fadeInSeconds,
                    vibrate = existing.vibrate,
                    snoozeMinutes = existing.snoozeMinutes,
                    ringtoneUri = existing.ringtoneUri,
                    ringtoneTitle = existing.ringtoneTitle.ifBlank {
                        ringtoneCatalog.resolveRingtoneTitle(existing.ringtoneUri, defaultRingtoneLabel)
                    },
                    availableRingtones = ringtones,
                    wakeMissionType = existing.wakeMissionType,
                    mathDifficulty = existing.mathDifficulty,
                    shakeTargetCount = existing.shakeTargetCount
                )
            } else {
                val defaults = preferencesRepository.settings.first()
                val defaultCal = Calendar.getInstance().apply {
                    add(Calendar.HOUR_OF_DAY, 1)
                    set(Calendar.MINUTE, 0)
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hour = defaultCal.get(Calendar.HOUR_OF_DAY),
                        minute = defaultCal.get(Calendar.MINUTE),
                        smartWindowMinutes = defaults.defaultSmartWindowMinutes,
                        smartSensitivity = defaults.defaultSmartSensitivity,
                        fadeInSeconds = defaults.defaultFadeInSeconds,
                        vibrate = defaults.defaultVibrate,
                        snoozeMinutes = defaults.defaultSnoozeMinutes,
                        availableRingtones = ringtones,
                        ringtoneTitle = defaultRingtoneLabel
                    )
                }
            }
        }
    }

    fun updateTime(hour: Int, minute: Int) {
        _uiState.update { it.copy(hour = hour.coerceIn(0, 23), minute = minute.coerceIn(0, 59)) }
    }

    fun updateLabel(label: String) {
        _uiState.update { it.copy(label = label.take(40)) }
    }

    fun toggleRepeatDay(day: Weekday) {
        _uiState.update { state ->
            val next = if (day in state.repeatDays) state.repeatDays - day else state.repeatDays + day
            state.copy(repeatDays = next)
        }
    }

    fun setRepeatDaysPreset(days: Set<Weekday>) {
        _uiState.update { it.copy(repeatDays = days) }
    }

    fun setSmartWakeEnabled(enabled: Boolean) {
        _uiState.update { it.copy(smartWakeEnabled = enabled) }
    }

    fun setSmartWindowMinutes(minutes: Int) {
        _uiState.update { it.copy(smartWindowMinutes = minutes) }
    }

    fun setSmartSensitivity(sensitivity: SmartSensitivity) {
        _uiState.update { it.copy(smartSensitivity = sensitivity) }
    }

    fun setFadeInSeconds(seconds: Int) {
        _uiState.update { it.copy(fadeInSeconds = seconds) }
    }

    fun setVibrate(enabled: Boolean) {
        _uiState.update { it.copy(vibrate = enabled) }
    }

    fun setSnoozeMinutes(minutes: Int) {
        _uiState.update { it.copy(snoozeMinutes = minutes) }
    }

    fun setWakeMissionType(type: WakeMissionType) {
        _uiState.update { it.copy(wakeMissionType = type) }
    }

    fun setMathDifficulty(difficulty: MathDifficulty) {
        _uiState.update { it.copy(mathDifficulty = difficulty) }
    }

    fun setShakeTargetCount(count: Int) {
        _uiState.update { it.copy(shakeTargetCount = count.coerceIn(5, 30)) }
    }

    fun onSystemRingtonePicked(uriString: String?) {
        stopRingtonePreview()
        val resolvedTitle = ringtoneCatalog.resolveRingtoneTitle(uriString, defaultRingtoneLabel)
        _uiState.update {
            it.copy(
                ringtoneUri = uriString,
                ringtoneTitle = resolvedTitle
            )
        }
    }

    fun selectRingtone(option: RingtoneOption) {
        stopRingtonePreview()
        _uiState.update {
            it.copy(
                ringtoneUri = option.uriString,
                ringtoneTitle = option.title
            )
        }
        startShortPreview(option.uriString)
    }

    fun toggleShortPreview() {
        if (_uiState.value.isPreviewPlaying) {
            stopRingtonePreview()
        } else {
            startShortPreview(_uiState.value.ringtoneUri)
        }
    }

    private fun startShortPreview(uriString: String?) {
        previewJob?.cancel()
        _uiState.update { it.copy(isPreviewPlaying = true) }
        ringtoneCatalog.playPreview(uriString)
        previewJob = viewModelScope.launch {
            delay(SHORT_PREVIEW_DURATION_MS)
            stopRingtonePreview()
        }
    }

    fun stopRingtonePreview() {
        previewJob?.cancel()
        previewJob = null
        ringtoneCatalog.stopPreview()
        _uiState.update { it.copy(isPreviewPlaying = false) }
    }

    fun saveAlarm(onSaved: () -> Unit) {
        stopRingtonePreview()
        val state = _uiState.value
        val alarm = Alarm(
            id = state.alarmId,
            hour = state.hour,
            minute = state.minute,
            label = state.label.trim(),
            isEnabled = true,
            repeatDays = state.repeatDays,
            smartWake = SmartWakeConfig(
                enabled = state.smartWakeEnabled,
                windowMinutes = state.smartWindowMinutes,
                sensitivity = state.smartSensitivity,
                fadeInSeconds = state.fadeInSeconds
            ),
            vibrate = state.vibrate,
            snoozeMinutes = state.snoozeMinutes,
            ringtoneUri = state.ringtoneUri,
            ringtoneTitle = state.ringtoneTitle,
            wakeMissionType = state.wakeMissionType,
            mathDifficulty = state.mathDifficulty,
            shakeTargetCount = state.shakeTargetCount
        )
        viewModelScope.launch {
            val savedId = alarmRepository.upsert(alarm)
            alarmScheduler.schedule(alarm.copy(id = savedId))
            onSaved()
        }
    }

    fun deleteAlarm(onDeleted: () -> Unit) {
        stopRingtonePreview()
        val id = _uiState.value.alarmId
        if (id <= 0L) {
            onDeleted()
            return
        }
        viewModelScope.launch {
            alarmScheduler.cancel(id)
            alarmRepository.deleteById(id)
            onDeleted()
        }
    }

    override fun onCleared() {
        previewJob?.cancel()
        ringtoneCatalog.stopPreview()
        super.onCleared()
    }

    companion object {
        private const val SHORT_PREVIEW_DURATION_MS = 5_000L
    }

    class Factory(
        private val alarmId: Long,
        private val defaultRingtoneLabel: String,
        private val alarmRepository: AlarmRepository,
        private val preferencesRepository: PreferencesRepository,
        private val alarmScheduler: AlarmScheduler,
        private val ringtoneCatalog: RingtoneCatalog
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AlarmEditorViewModel(
                alarmId,
                defaultRingtoneLabel,
                alarmRepository,
                preferencesRepository,
                alarmScheduler,
                ringtoneCatalog
            ) as T
    }
}
