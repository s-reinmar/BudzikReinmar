package com.example.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.WakeHistoryRepository
import com.example.domain.model.WakeHistoryRecord
import com.example.domain.model.WakeTriggerReason
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class HistoryUiState(
    val records: List<WakeHistoryRecord> = emptyList(),
    val totalWakeUps: Int = 0,
    val smartWakeUps: Int = 0,
    val averageMinutesEarly: Int = 0
)

class HistoryViewModel(
    private val wakeHistoryRepository: WakeHistoryRepository
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = wakeHistoryRepository.recentHistory
        .map { records ->
            val smartRecords = records.filter {
                it.triggerReason == WakeTriggerReason.SMART_LIGHT_SLEEP
            }
            val avgEarly = if (smartRecords.isNotEmpty()) {
                smartRecords.map { it.minutesEarly }.average().roundToInt()
            } else {
                0
            }
            HistoryUiState(
                records = records,
                totalWakeUps = records.size,
                smartWakeUps = smartRecords.size,
                averageMinutesEarly = avgEarly
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HistoryUiState()
        )

    fun clearHistory() {
        viewModelScope.launch {
            wakeHistoryRepository.clearAll()
        }
    }

    class Factory(
        private val wakeHistoryRepository: WakeHistoryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HistoryViewModel(wakeHistoryRepository) as T
    }
}
