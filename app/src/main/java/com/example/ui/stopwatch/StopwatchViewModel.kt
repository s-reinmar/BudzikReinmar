package com.example.ui.stopwatch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.system.StopwatchController
import com.example.system.StopwatchState
import kotlinx.coroutines.flow.StateFlow

class StopwatchViewModel(
    private val stopwatchController: StopwatchController
) : ViewModel() {

    val uiState: StateFlow<StopwatchState> = stopwatchController.state

    fun onStartOrResume() = stopwatchController.startOrResume()
    fun onPause() = stopwatchController.pause()
    fun onLap() = stopwatchController.recordLap()
    fun onReset() = stopwatchController.reset()

    class Factory(
        private val stopwatchController: StopwatchController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            StopwatchViewModel(stopwatchController) as T
    }
}
