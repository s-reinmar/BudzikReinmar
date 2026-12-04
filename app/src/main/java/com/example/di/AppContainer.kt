package com.example.di

import android.content.Context
import android.util.Log
import com.example.data.local.BudzikDatabase
import com.example.data.local.DataStorePreferencesRepository
import com.example.data.local.PreferencesRepository
import com.example.data.repository.AlarmRepository
import com.example.data.repository.RoomAlarmRepository
import com.example.data.repository.RoomWakeHistoryRepository
import com.example.data.repository.WakeHistoryRepository
import com.example.system.AlarmNotificationHelper
import com.example.system.AlarmRescheduler
import com.example.system.AlarmRuntimeStateHolder
import com.example.system.AlarmScheduler
import com.example.system.AndroidAlarmScheduler
import com.example.system.LiveAccelerometerFeed
import com.example.system.PolishTimeSpeaker
import com.example.system.RingtoneCatalog

/**
 * Lightweight manual dependency container following Dependency Inversion and Constructor Injection.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = BudzikDatabase.getInstance(appContext)

    val alarmRepository: AlarmRepository = RoomAlarmRepository(database.alarmDao())
    val wakeHistoryRepository: WakeHistoryRepository =
        RoomWakeHistoryRepository(database.wakeHistoryDao())
    val preferencesRepository: PreferencesRepository = DataStorePreferencesRepository(appContext)

    val alarmScheduler: AlarmScheduler = AndroidAlarmScheduler(appContext)
    val alarmRescheduler: AlarmRescheduler = AlarmRescheduler(
        alarmRepository = alarmRepository,
        alarmScheduler = alarmScheduler,
        onError = { alarmId, error ->
            Log.e("AppContainer", "Failed to reschedule alarm id=$alarmId", error)
        }
    )
    val notificationHelper: AlarmNotificationHelper = AlarmNotificationHelper(appContext)
    val runtimeStateHolder: AlarmRuntimeStateHolder = AlarmRuntimeStateHolder()
    val liveAccelerometerFeed: LiveAccelerometerFeed = LiveAccelerometerFeed(appContext)
    val ringtoneCatalog: RingtoneCatalog = RingtoneCatalog(appContext)
    val polishTimeSpeaker: PolishTimeSpeaker = PolishTimeSpeaker(appContext)
    val timerController: com.example.system.TimerController =
        com.example.system.TimerController(appContext)
    val stopwatchController: com.example.system.StopwatchController =
        com.example.system.StopwatchController()
}
