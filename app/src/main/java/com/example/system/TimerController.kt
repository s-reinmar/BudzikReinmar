package com.example.system

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.domain.timer.TimerDigitsParser
import com.example.domain.timer.TimerTimeParts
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

enum class TimerPhase {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED
}

data class TimerState(
    val phase: TimerPhase = TimerPhase.IDLE,
    val inputDigits: String = "",
    val totalDurationMillis: Long = 0L,
    val remainingMillis: Long = 0L,
    val selectedPresetMinutes: Int? = null
) {
    val displayParts: TimerTimeParts
        get() = when (phase) {
            TimerPhase.IDLE -> TimerDigitsParser.parseInputParts(inputDigits)
            TimerPhase.FINISHED -> TimerTimeParts(0, 0, 0)
            TimerPhase.RUNNING, TimerPhase.PAUSED -> TimerDigitsParser.fromTotalMillis(remainingMillis)
        }

    val canStart: Boolean
        get() = TimerDigitsParser.parseInputParts(inputDigits).totalSeconds > 0L

    val progressFraction: Float
        get() = if (totalDurationMillis <= 0L) 0f
        else (remainingMillis.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)
}

/**
 * Application-scoped timer controller so countdowns continue seamlessly across tab switches
 * and play the built-in DawnChimeSynthesizer + vibration upon completion.
 */
class TimerController(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val chimeSynthesizer = DawnChimeSynthesizer()
    private var tickJob: Job? = null
    private var endElapsedRealtime: Long = 0L

    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state.asStateFlow()

    fun appendDigit(digit: Char) {
        if (_state.value.phase != TimerPhase.IDLE) return
        _state.update { current ->
            current.copy(
                inputDigits = TimerDigitsParser.appendDigit(current.inputDigits, digit),
                selectedPresetMinutes = null
            )
        }
    }

    fun appendDoubleZero() {
        if (_state.value.phase != TimerPhase.IDLE) return
        _state.update { current ->
            current.copy(
                inputDigits = TimerDigitsParser.appendDoubleZero(current.inputDigits),
                selectedPresetMinutes = null
            )
        }
    }

    fun deleteLastDigit() {
        if (_state.value.phase != TimerPhase.IDLE) return
        _state.update { current ->
            current.copy(
                inputDigits = TimerDigitsParser.deleteLast(current.inputDigits),
                selectedPresetMinutes = null
            )
        }
    }

    fun clearDigits() {
        if (_state.value.phase != TimerPhase.IDLE) return
        _state.update { current ->
            current.copy(inputDigits = "", selectedPresetMinutes = null)
        }
    }

    fun selectPresetMinutes(minutes: Int) {
        stopAlertAudioAndVibration()
        tickJob?.cancel()
        _state.value = TimerState(
            phase = TimerPhase.IDLE,
            inputDigits = TimerDigitsParser.fromMinutes(minutes),
            selectedPresetMinutes = minutes
        )
    }

    fun startTimer() {
        val current = _state.value
        val totalSeconds = TimerDigitsParser.parseInputParts(current.inputDigits).totalSeconds
        if (totalSeconds <= 0L) return

        val durationMs = totalSeconds * 1000L
        stopAlertAudioAndVibration()
        _state.value = current.copy(
            phase = TimerPhase.RUNNING,
            totalDurationMillis = durationMs,
            remainingMillis = durationMs
        )
        launchCountdownLoop(durationMs)
    }

    fun pauseTimer() {
        if (_state.value.phase != TimerPhase.RUNNING) return
        tickJob?.cancel()
        val remaining = (endElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        _state.update { it.copy(phase = TimerPhase.PAUSED, remainingMillis = remaining) }
    }

    fun resumeTimer() {
        val current = _state.value
        if (current.phase != TimerPhase.PAUSED || current.remainingMillis <= 0L) return
        _state.update { it.copy(phase = TimerPhase.RUNNING) }
        launchCountdownLoop(current.remainingMillis)
    }

    fun addOneMinute() {
        val current = _state.value
        if (current.phase != TimerPhase.RUNNING && current.phase != TimerPhase.PAUSED) return
        val extraMs = 60_000L
        if (current.phase == TimerPhase.RUNNING) {
            endElapsedRealtime += extraMs
            val updatedRemaining = (endElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            _state.update {
                it.copy(
                    totalDurationMillis = maxOf(it.totalDurationMillis + extraMs, updatedRemaining),
                    remainingMillis = updatedRemaining
                )
            }
        } else {
            _state.update {
                it.copy(
                    totalDurationMillis = it.totalDurationMillis + extraMs,
                    remainingMillis = it.remainingMillis + extraMs
                )
            }
        }
    }

    fun restartLastTimer() {
        val current = _state.value
        if (current.totalDurationMillis <= 0L) {
            resetToIdle()
            return
        }
        stopAlertAudioAndVibration()
        _state.update {
            it.copy(
                phase = TimerPhase.RUNNING,
                remainingMillis = it.totalDurationMillis
            )
        }
        launchCountdownLoop(current.totalDurationMillis)
    }

    fun resetToIdle() {
        tickJob?.cancel()
        stopAlertAudioAndVibration()
        _state.update { current ->
            current.copy(
                phase = TimerPhase.IDLE,
                totalDurationMillis = 0L,
                remainingMillis = 0L
            )
        }
    }

    private fun launchCountdownLoop(durationMillis: Long) {
        tickJob?.cancel()
        endElapsedRealtime = SystemClock.elapsedRealtime() + durationMillis
        tickJob = scope.launch {
            while (isActive) {
                val remaining = (endElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _state.update { it.copy(remainingMillis = remaining) }
                if (remaining <= 0L) {
                    onTimerFinished()
                    break
                }
                delay(100L)
            }
        }
    }

    private fun onTimerFinished() {
        _state.update { it.copy(phase = TimerPhase.FINISHED, remainingMillis = 0L) }
        chimeSynthesizer.start(
            useMediaStream = true,
            initialVolume = 0.85f,
            loop = true
        )
        startFinishedVibration()
    }

    private fun startFinishedVibration() {
        val vibrator = resolveVibrator() ?: return
        if (!vibrator.hasVibrator()) return
        val pattern = longArrayOf(0L, 400L, 500L, 400L, 900L)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, 0)
            }
        }
    }

    private fun stopAlertAudioAndVibration() {
        chimeSynthesizer.stop()
        runCatching { resolveVibrator()?.cancel() }
    }

    private fun resolveVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
