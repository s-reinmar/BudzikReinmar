package com.example.system

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.UserManager
import android.util.Log
import com.example.BudzikApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * Restores all active alarms from Room into AlarmManager (via setAlarmClock) after device
 * reboot (ACTION_BOOT_COMPLETED), OEM quickboot, app update, clock/timezone changes, or
 * exact-alarm permission changes.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (!isSupportedAction(action)) return

        // Guard against calls before credential-encrypted storage (Room) is unlocked
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        if (userManager != null && !userManager.isUserUnlocked) {
            Log.i(TAG, "User storage still locked on $action; awaiting ACTION_BOOT_COMPLETED")
            return
        }

        val pendingResult = goAsync()
        val app = context.applicationContext as? BudzikApplication
        if (app == null) {
            pendingResult.finish()
            return
        }

        // Hold a brief CPU wake lock while reading Room and re-registering AlarmClock entries
        val wakeLock = runCatching {
            val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Budzik:BootRestoreWakeLock")?.apply {
                setReferenceCounted(false)
                acquire(BOOT_WAKE_LOCK_TIMEOUT_MS)
            }
        }.getOrNull()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val restoredCount = withTimeout(RESTORE_TIMEOUT_MS) {
                    app.container.alarmRescheduler.rescheduleAllEnabledAlarms()
                }
                Log.i(TAG, "Restored $restoredCount active alarms on action=$action")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to restore alarms on action=$action", e)
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                }
                pendingResult.finish()
            }
        }
    }

    private fun isSupportedAction(action: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        ) {
            return true
        }
        return action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == ACTION_QUICKBOOT_POWERON ||
            action == ACTION_HTC_QUICKBOOT_POWERON
    }

    companion object {
        private const val TAG = "BootReceiver"
        private const val BOOT_WAKE_LOCK_TIMEOUT_MS = 10_000L
        private const val RESTORE_TIMEOUT_MS = 8_500L
        private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        private const val ACTION_HTC_QUICKBOOT_POWERON = "com.htc.intent.action.QUICKBOOT_POWERON"
    }
}
