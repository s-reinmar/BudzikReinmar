package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppSettings
import com.example.data.local.PreferencesRepository
import com.example.data.repository.WakeHistoryRepository
import com.example.domain.model.SmartSensitivity
import com.example.system.AlarmScheduler
import com.example.system.LiveAccelerometerFeed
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
    val accelerometerAvailable: Boolean = true
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    wakeHistoryRepository: WakeHistoryRepository,
    private val alarmScheduler: AlarmScheduler,
    private val accelerometerFeed: LiveAccelerometerFeed
) : ViewModel() {

    private val exactAlarmStatus = MutableStateFlow(alarmScheduler.canScheduleExactAlarms())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.settings,
        wakeHistoryRepository.recentHistory,
        exactAlarmStatus
    ) { settings, history, exactAllowed ->
        SettingsUiState(
            settings = settings,
            historyCount = history.size,
            exactAlarmGranted = exactAllowed,
            accelerometerAvailable = accelerometerFeed.isAccelerometerAvailable()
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

    fun setDefaultFadeInSeconds(seconds: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultFadeInSeconds(seconds) }
    }

    fun setDefaultVibrate(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDefaultVibrate(enabled) }
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val wakeHistoryRepository: WakeHistoryRepository,
        private val alarmScheduler: AlarmScheduler,
        private val accelerometerFeed: LiveAccelerometerFeed
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(
                preferencesRepository,
                wakeHistoryRepository,
                alarmScheduler,
                accelerometerFeed
            ) as T
    }
}
