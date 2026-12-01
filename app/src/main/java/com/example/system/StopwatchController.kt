package com.example.system

import android.os.SystemClock
import com.example.domain.stopwatch.StopwatchLap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class StopwatchPhase {
    IDLE,
    RUNNING,
    PAUSED
}

data class StopwatchState(
    val phase: StopwatchPhase = StopwatchPhase.IDLE,
    val elapsedMillis: Long = 0L,
    val currentLapMillis: Long = 0L,
    val laps: List<StopwatchLap> = emptyList()
) {
    val isActive: Boolean
        get() = phase == StopwatchPhase.RUNNING || phase == StopwatchPhase.PAUSED
}

/**
 * Application-scoped drift-free stopwatch controller backed by SystemClock.elapsedRealtime().
 */
class StopwatchController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    private var accumulatedMillis: Long = 0L
    private var lastStartRealtime: Long = 0L
    private var lastLapTotalMillis: Long = 0L

    private val _state = MutableStateFlow(StopwatchState())
    val state: StateFlow<StopwatchState> = _state.asStateFlow()

    fun startOrResume() {
        if (_state.value.phase == StopwatchPhase.RUNNING) return
        lastStartRealtime = SystemClock.elapsedRealtime()
        _state.update { it.copy(phase = StopwatchPhase.RUNNING) }
        launchTicker()
    }

    fun pause() {
        if (_state.value.phase != StopwatchPhase.RUNNING) return
        tickJob?.cancel()
        val nowElapsed = currentTotalElapsedMillis()
        accumulatedMillis = nowElapsed
        _state.update {
            it.copy(
                phase = StopwatchPhase.PAUSED,
                elapsedMillis = nowElapsed,
                currentLapMillis = (nowElapsed - lastLapTotalMillis).coerceAtLeast(0L)
            )
        }
    }

    fun recordLap() {
        val phase = _state.value.phase
        if (phase != StopwatchPhase.RUNNING) return

        val totalElapsed = currentTotalElapsedMillis()
        val lapDuration = (totalElapsed - lastLapTotalMillis).coerceAtLeast(0L)
        lastLapTotalMillis = totalElapsed

        _state.update { current ->
            val nextNumber = current.laps.size + 1
            val lap = StopwatchLap(
                number = nextNumber,
                lapDurationMillis = lapDuration,
                totalElapsedMillis = totalElapsed
            )
            current.copy(
                elapsedMillis = totalElapsed,
                currentLapMillis = 0L,
                laps = listOf(lap) + current.laps
            )
        }
    }

    fun reset() {
        tickJob?.cancel()
        accumulatedMillis = 0L
        lastStartRealtime = 0L
        lastLapTotalMillis = 0L
        _state.value = StopwatchState()
    }

    private fun currentTotalElapsedMillis(): Long {
        return if (_state.value.phase == StopwatchPhase.RUNNING) {
            accumulatedMillis + (SystemClock.elapsedRealtime() - lastStartRealtime).coerceAtLeast(0L)
        } else {
            accumulatedMillis
        }
    }

    private fun launchTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val total = currentTotalElapsedMillis()
                _state.update {
                    it.copy(
                        elapsedMillis = total,
                        currentLapMillis = (total - lastLapTotalMillis).coerceAtLeast(0L)
                    )
                }
                delay(16L)
            }
        }
    }
}
