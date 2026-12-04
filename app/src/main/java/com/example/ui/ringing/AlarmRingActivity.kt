package com.example.ui.ringing

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BudzikApplication
import com.example.R
import com.example.domain.mission.WakeMissionType
import com.example.domain.model.WakeTriggerReason
import com.example.system.ActiveRingingState
import com.example.system.AlarmIntentContract
import com.example.system.AlarmRingingService
import com.example.ui.theme.BudzikTheme
import java.util.Calendar
import java.util.Locale

/**
 * Dedicated lockscreen-capable full-screen wake-up activity launched via Full-Screen Intent
 * or directly from AlarmRingingService. Displays directly above the lockscreen (API 26–35)
 * with screen turn-on flags and without requiring device unlock.
 */
class AlarmRingActivity : ComponentActivity() {

    private var fallbackState by mutableStateOf<ActiveRingingState?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureShowOverLockScreen()
        fallbackState = parseFallbackState(intent)

        val container = (application as BudzikApplication).container
        val stateHolder = container.runtimeStateHolder
        val accelerometerAvailable = container.liveAccelerometerFeed.isAccelerometerAvailable()

        setContent {
            val ringingState by stateHolder.ringingState.collectAsStateWithLifecycle()
            var sawLiveServiceState by remember { mutableStateOf(false) }

            LaunchedEffect(ringingState) {
                if (ringingState != null) {
                    sawLiveServiceState = true
                } else if (sawLiveServiceState || fallbackState == null) {
                    finishAndRemoveTask()
                }
            }

            val displayState = ringingState ?: fallbackState

            // Prevent accidental back swipe from dismissing UI while alarm keeps ringing
            BackHandler(enabled = displayState != null) {
                // Intentionally ignore back press; user must complete mission, snooze, or slide to dismiss
            }

            BudzikTheme(darkTheme = true) {
                displayState?.let { activeState ->
                    var shakeCount by remember(
                        activeState.alarmId,
                        activeState.wakeMissionType
                    ) {
                        mutableIntStateOf(0)
                    }

                    LaunchedEffect(
                        activeState.alarmId,
                        activeState.wakeMissionType,
                        activeState.shakeTargetCount
                    ) {
                        if (activeState.wakeMissionType == WakeMissionType.SHAKE &&
                            accelerometerAvailable
                        ) {
                            shakeCount = 0
                            var dismissed = false
                            container.liveAccelerometerFeed.observeShakeEvents().collect {
                                if (!dismissed) {
                                    shakeCount += 1
                                    if (shakeCount >= activeState.shakeTargetCount) {
                                        dismissed = true
                                        sendServiceAction(
                                            action = AlarmIntentContract.ACTION_DISMISS_ALARM,
                                            alarmId = activeState.alarmId
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AlarmRingScreen(
                        state = activeState,
                        shakeCount = shakeCount,
                        accelerometerAvailable = accelerometerAvailable,
                        onPauseMissionAudio = {
                            sendPauseAudioAction(activeState.alarmId)
                        },
                        onSnooze = {
                            sendServiceAction(
                                action = AlarmIntentContract.ACTION_SNOOZE_ALARM,
                                alarmId = activeState.alarmId
                            )
                        },
                        onDismiss = {
                            sendServiceAction(
                                action = AlarmIntentContract.ACTION_DISMISS_ALARM,
                                alarmId = activeState.alarmId
                            )
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureShowOverLockScreen()
        fallbackState = parseFallbackState(intent)
    }

    private fun parseFallbackState(intent: Intent?): ActiveRingingState? {
        if (intent == null) return null
        val alarmId = intent.getLongExtra(AlarmIntentContract.EXTRA_ALARM_ID, -1L)
        val timeExtra = intent.getStringExtra(AlarmIntentContract.EXTRA_ALARM_TIME)
        val labelExtra = intent.getStringExtra(AlarmIntentContract.EXTRA_ALARM_LABEL)
        if (alarmId == -1L && timeExtra.isNullOrBlank() && labelExtra.isNullOrBlank()) {
            return null
        }
        val nowCal = Calendar.getInstance()
        val formattedTime = timeExtra?.takeIf { it.isNotBlank() } ?: String.format(
            Locale.getDefault(),
            "%02d:%02d",
            nowCal.get(Calendar.HOUR_OF_DAY),
            nowCal.get(Calendar.MINUTE)
        )
        val label = labelExtra?.takeIf { it.isNotBlank() }
            ?: getString(R.string.alarms_default_label)
        val snoozeMinutes = intent.getIntExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES, 10)
            .coerceAtLeast(1)

        return ActiveRingingState(
            alarmId = alarmId,
            label = label,
            formattedTime = formattedTime,
            snoozeMinutes = snoozeMinutes,
            triggerReason = WakeTriggerReason.SCHEDULED_EXACT,
            minutesEarly = 0,
            sunriseProgress = 0.25f,
            isPreview = alarmId < 0L
        )
    }

    private fun sendPauseAudioAction(alarmId: Long) {
        val serviceIntent = Intent(this, AlarmRingingService::class.java).apply {
            action = AlarmIntentContract.ACTION_PAUSE_MISSION_AUDIO
            if (alarmId > 0L) {
                putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
            }
        }
        runCatching { startService(serviceIntent) }
    }

    private fun sendServiceAction(action: String, alarmId: Long) {
        val serviceIntent = Intent(this, AlarmRingingService::class.java).apply {
            this.action = action
            if (alarmId > 0L) {
                putExtra(AlarmIntentContract.EXTRA_ALARM_ID, alarmId)
            }
        }
        runCatching { startService(serviceIntent) }
        finishAndRemoveTask()
    }

    private fun configureShowOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
    }
}
