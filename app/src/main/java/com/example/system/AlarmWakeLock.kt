package com.example.system

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.util.Log

/**
 * Process-wide WakeLock handoff helper that prevents the CPU from re-entering Deep Doze
 * between AlarmReceiver.onReceive() returning and AlarmRingingService acquiring its own lock.
 * Also provides a short screen-wake fallback for API 26 devices (before setTurnScreenOn).
 */
object AlarmWakeLock {

    private const val TAG = "AlarmWakeLock"
    private const val CPU_LOCK_TIMEOUT_MS = 60_000L
    private const val SCREEN_WAKE_TIMEOUT_MS = 10_000L

    private val lockMonitor = Any()
    private var cpuWakeLock: PowerManager.WakeLock? = null

    fun acquireCpuWakeLock(context: Context, timeoutMs: Long = CPU_LOCK_TIMEOUT_MS) {
        synchronized(lockMonitor) {
            runCatching {
                if (cpuWakeLock?.isHeld == true) {
                    return
                }
                val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    ?: return
                cpuWakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "Budzik:AlarmHandoffWakeLock"
                ).apply {
                    setReferenceCounted(false)
                    acquire(timeoutMs)
                }
            }.onFailure { error ->
                Log.w(TAG, "Failed to acquire handoff CPU wake lock", error)
            }
        }
    }

    fun releaseCpuWakeLock() {
        synchronized(lockMonitor) {
            runCatching {
                if (cpuWakeLock?.isHeld == true) {
                    cpuWakeLock?.release()
                }
            }.onFailure { error ->
                Log.w(TAG, "Failed to release handoff CPU wake lock", error)
            }
            cpuWakeLock = null
        }
    }

    /**
     * On API 26 (Android 8.0), Activity.setTurnScreenOn(true) is unavailable (added in API 27).
     * Acquire a brief ACQUIRE_CAUSES_WAKEUP lock to reliably illuminate the display on lockscreen.
     */
    @Suppress("DEPRECATION")
    fun wakeScreenIfNeededOnLegacyApi(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) return
        runCatching {
            val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                ?: return
            if (!pm.isInteractive) {
                val screenLock = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE,
                    "Budzik:LegacyScreenWakeLock"
                )
                screenLock.setReferenceCounted(false)
                screenLock.acquire(SCREEN_WAKE_TIMEOUT_MS)
            }
        }.onFailure { error ->
            Log.w(TAG, "Failed to wake screen on API 26", error)
        }
    }
}
