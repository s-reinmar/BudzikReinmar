package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppSettings
import com.example.data.local.PreferencesRepository
import com.example.data.repository.WakeHistoryRepository
import com.example.domain.model.AlarmWakeMode
import com.example.domain.model.SmartSensitivity
import com.example.system.AlarmScheduler
import com.example.system.LiveAccelerometerFeed
import com.example.system.PolishTimeSpeaker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val historyCount: Int = 0,
    val exactAlarmGranted: Boolean = true,
    val accelerometerAvailable: Boolean = true,
    val ttsMissingWarning: Boolean = false
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    wakeHistoryRepository: WakeHistoryRepository,
    private val alarmScheduler: AlarmScheduler,
    private val accelerometerFeed: LiveAccelerometerFeed,
    private val polishTimeSpeaker: PolishTimeSpeaker
) : ViewModel() {

    private val exactAlarmStatus = MutableStateFlow(alarmScheduler.canScheduleExactAlarms())
    private val ttsMissingWarning = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.settings,
        wakeHistoryRepository.recentHistory,
        exactAlarmStatus,
        ttsMissingWarning
    ) { settings, history, exactAllowed, missingTts ->
        SettingsUiState(
            settings = settings,
            historyCount = history.size,
            exactAlarmGranted = exactAllowed,
            accelerometerAvailable = accelerometerFeed.isAccelerometerAvailable(),
            ttsMissingWarning = missingTts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState(
            exactAlarmGranted = alarmScheduler.canScheduleExactAlarms(),
            accelerometerAvailable = accelerometerFeed.isAccelerometerAvailable()
        )
    )

    fun refreshPermissions() {
        exactAlarmStatus.value = alarmScheduler.canScheduleExactAlarms()
    }

    fun setAlarmWakeMode(mode: AlarmWakeMode) {
        ttsMissingWarning.value = false
        viewModelScope.launch { preferencesRepository.setAlarmWakeMode(mode) }
    }

    fun testPolishVoice(sampleLabel: String) {
        ttsMissingWarning.value = false
        val currentSettings = uiState.value.settings
        polishTimeSpeaker.speakPreviewCurrentTime(
            speechRate = currentSettings.ttsSpeechRate,
            includeLabel = currentSettings.ttsIncludeLabel,
            includeGreeting = currentSettings.ttsIncludeGreeting,
            sampleLabel = sampleLabel,
            onFallbackNeeded = {
                ttsMissingWarning.value = true
            }
        )
    }

    fun setTtsIncludeLabel(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setTtsIncludeLabel(enabled) }
    }

    fun setTtsIncludeGreeting(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setTtsIncludeGreeting(enabled) }
    }

    fun setTtsSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.75f, 1.25f)
        polishTimeSpeaker.setSpeechRate(clamped)
        viewModelScope.launch { preferencesRepository.setTtsSpeechRate(clamped) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDarkTheme(enabled) }
    }

    fun setDefaultSmartWindowMinutes(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultSmartWindowMinutes(minutes) }
    }

    fun setDefaultSmartSensitivity(sensitivity: SmartSensitivity) {
        viewModelScope.launch { preferencesRepository.setDefaultSmartSensitivity(sensitivity) }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultSnoozeMinutes(minutes) }
    }

    fun setDefaultSnoozeLimit(limit: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultSnoozeLimit(limit) }
    }

    fun setDefaultFadeInSeconds(seconds: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultFadeInSeconds(seconds) }
    }

    fun setDefaultVibrate(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDefaultVibrate(enabled) }
    }

    override fun onCleared() {
        polishTimeSpeaker.stop()
        super.onCleared()
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val wakeHistoryRepository: WakeHistoryRepository,
        private val alarmScheduler: AlarmScheduler,
        private val accelerometerFeed: LiveAccelerometerFeed,
        private val polishTimeSpeaker: PolishTimeSpeaker
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(
                preferencesRepository,
                wakeHistoryRepository,
                alarmScheduler,
                accelerometerFeed,
                polishTimeSpeaker
            ) as T
    }
}
