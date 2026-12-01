package com.example.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.system.TimerController
import com.example.system.TimerState
import kotlinx.coroutines.flow.StateFlow

class TimerViewModel(
    private val timerController: TimerController
) : ViewModel() {

    val uiState: StateFlow<TimerState> = timerController.state

    fun onDigitPressed(digit: Char) = timerController.appendDigit(digit)
    fun onDoubleZeroPressed() = timerController.appendDoubleZero()
    fun onDeletePressed() = timerController.deleteLastDigit()
    fun onClearPressed() = timerController.clearDigits()
    fun onPresetSelected(minutes: Int) = timerController.selectPresetMinutes(minutes)
    fun onStartPressed() = timerController.startTimer()
    fun onPausePressed() = timerController.pauseTimer()
    fun onResumePressed() = timerController.resumeTimer()
    fun onAddOneMinutePressed() = timerController.addOneMinute()
    fun onRestartPressed() = timerController.restartLastTimer()
    fun onResetPressed() = timerController.resetToIdle()

    class Factory(
        private val timerController: TimerController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TimerViewModel(timerController) as T
    }
}
