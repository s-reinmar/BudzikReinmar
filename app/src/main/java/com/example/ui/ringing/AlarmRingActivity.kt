package com.example.ui.ringing

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BudzikApplication
import com.example.system.AlarmIntentContract
import com.example.system.AlarmRingingService
import com.example.ui.theme.BudzikTheme

/**
 * Lockscreen-capable full-screen wake-up activity launched by AlarmRingingService.
 */
class AlarmRingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureShowOverLockScreen()

        val stateHolder = (application as BudzikApplication).container.runtimeStateHolder

        setContent {
            val ringingState by stateHolder.ringingState.collectAsStateWithLifecycle()

            LaunchedEffect(ringingState) {
                if (ringingState == null) {
                    finish()
                }
            }

            BudzikTheme(darkTheme = true) {
                ringingState?.let { activeState ->
                    AlarmRingScreen(
                        state = activeState,
                        onSnooze = { sendServiceAction(AlarmIntentContract.ACTION_SNOOZE_ALARM) },
                        onDismiss = { sendServiceAction(AlarmIntentContract.ACTION_DISMISS_ALARM) }
                    )
                }
            }
        }
    }

    private fun sendServiceAction(action: String) {
        val intent = Intent(this, AlarmRingingService::class.java).apply {
            this.action = action
        }
        startService(intent)
        finish()
    }

    private fun configureShowOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
