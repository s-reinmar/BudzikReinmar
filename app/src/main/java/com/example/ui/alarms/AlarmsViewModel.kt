package com.example.ui.alarms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.repository.AlarmRepository
import com.example.domain.model.Alarm
import com.example.domain.scheduler.AlarmTimeCalculator
import com.example.system.AlarmRescheduler
import com.example.system.AlarmScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NextAlarmSummary(
    val alarm: Alarm,
    val targetMillis: Long,
    val countdownText: String,
    val smartWindowRange: String?
)

data class AlarmsUiState(
    val currentTimeText: String = "",
    val currentDateText: String = "",
    val alarms: List<Alarm> = emptyList(),
    val nextAlarm: NextAlarmSummary? = null,
    val canScheduleExactAlarms: Boolean = true,
    val isDarkTheme: Boolean = true
)

class AlarmsViewModel(
    private val alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler,
    private val alarmRescheduler: AlarmRescheduler,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val exactAlarmAllowed = MutableStateFlow(alarmScheduler.canScheduleExactAlarms())

    private val clockTicker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000L)
        }
    }

    private val timeFormat = SimpleDateFormat("HH:mm", Locale("pl", "PL"))
    private val dateFormat = SimpleDateFormat("EEEE, d MMMM", Locale("pl", "PL"))

    val uiState: StateFlow<AlarmsUiState> = combine(
        alarmRepository.alarms,
        clockTicker,
        exactAlarmAllowed,
        preferencesRepository.isDarkTheme
    ) { alarms, nowMillis, canExact, isDark ->
        val nextSummary = alarms
            .filter { it.isEnabled }
            .map { alarm ->
                val window = AlarmTimeCalculator.calculateNextSchedule(alarm, nowMillis)
                alarm to window
            }
            .minByOrNull { (_, window) -> window.targetTriggerMillis }
            ?.let { (alarm, window) ->
                NextAlarmSummary(
                    alarm = alarm,
                    targetMillis = window.targetTriggerMillis,
                    countdownText = AlarmTimeCalculator.formatTimeRemainingPolish(
                        window.targetTriggerMillis,
                        nowMillis
                    ),
                    smartWindowRange = if (alarm.smartWake.enabled) {
                        AlarmTimeCalculator.formatSmartWindowRange(alarm)
                    } else {
                        null
                    }
                )
            }

        val formattedDate = dateFormat.format(Date(nowMillis))
            .replaceFirstChar { it.titlecase(Locale("pl", "PL")) }

        AlarmsUiState(
            currentTimeText = timeFormat.format(Date(nowMillis)),
            currentDateText = formattedDate,
            alarms = alarms,
            nextAlarm = nextSummary,
            canScheduleExactAlarms = canExact,
            isDarkTheme = isDark
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AlarmsUiState(
            currentTimeText = timeFormat.format(Date()),
            currentDateText = dateFormat.format(Date())
                .replaceFirstChar { it.titlecase(Locale("pl", "PL")) },
            canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms()
        )
    )

    fun refreshExactAlarmPermission() {
        val previouslyAllowed = exactAlarmAllowed.value
        val nowAllowed = alarmScheduler.canScheduleExactAlarms()
        exactAlarmAllowed.value = nowAllowed
        if (!previouslyAllowed && nowAllowed) {
            viewModelScope.launch {
                runCatching { alarmRescheduler.rescheduleAllEnabledAlarms() }
            }
        }
    }

    fun toggleAlarm(alarm: Alarm, enabled: Boolean) {
        viewModelScope.launch {
            alarmRepository.setEnabled(alarm.id, enabled)
            val updated = alarm.copy(isEnabled = enabled)
            if (enabled) {
                alarmScheduler.schedule(updated)
            } else {
                alarmScheduler.cancel(alarm.id)
            }
        }
    }

    fun deleteAlarm(alarmId: Long) {
        viewModelScope.launch {
            alarmScheduler.cancel(alarmId)
            alarmRepository.deleteById(alarmId)
        }
    }

    fun toggleTheme() {
        viewModelScope.launch {
            preferencesRepository.setDarkTheme(!uiState.value.isDarkTheme)
        }
    }

    class Factory(
        private val alarmRepository: AlarmRepository,
        private val alarmScheduler: AlarmScheduler,
        private val alarmRescheduler: AlarmRescheduler,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AlarmsViewModel(alarmRepository, alarmScheduler, alarmRescheduler, preferencesRepository) as T
    }
}
