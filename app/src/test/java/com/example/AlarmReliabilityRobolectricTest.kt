package com.example

import android.app.AlarmManager
import android.app.Notification
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.Alarm
import com.example.domain.model.WakeTriggerReason
import com.example.system.ActiveRingingState
import com.example.system.AlarmIntentContract
import com.example.system.AlarmNotificationHelper
import com.example.system.AndroidAlarmScheduler
import com.example.ui.ringing.AlarmRingActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AlarmReliabilityRobolectricTest {

    @Test
    fun scheduleAndCancelUseAlarmManagerSetAlarmClock() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        val scheduler = AndroidAlarmScheduler(context)
        val alarm = Alarm(
            id = 42L,
            hour = 7,
            minute = 15,
            label = "Poranny trening",
            isEnabled = true
        )

        scheduler.schedule(alarm)

        val nextClock = alarmManager.nextAlarmClock
        assertNotNull("Expected AlarmManager.setAlarmClock() to register an AlarmClockInfo", nextClock)
        assertNotNull("Expected AlarmClockInfo.showIntent to be set", nextClock?.showIntent)
        assertTrue(
            "Expected trigger time to be in the future",
            (nextClock?.triggerTime ?: 0L) > System.currentTimeMillis()
        )

        scheduler.cancel(alarm.id)
        assertNull("Expected cancel() to remove the AlarmClockInfo", alarmManager.nextAlarmClock)
    }

    @Test
    fun scheduleSnoozeUsesAlarmManagerSetAlarmClockWithSnoozeFlag() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        val scheduler = AndroidAlarmScheduler(context)
        val alarm = Alarm(id = 7L, hour = 6, minute = 30, label = "Praca", snoozeMinutes = 10)

        scheduler.scheduleSnooze(alarm, 5)

        val scheduledClock = alarmManager.nextAlarmClock
        assertNotNull("Expected snooze to use setAlarmClock()", scheduledClock)

        val scheduledAlarm = shadowAlarmManager.peekNextScheduledAlarm()
        assertNotNull(scheduledAlarm)
        val broadcastIntent = Shadows.shadowOf(scheduledAlarm!!.operation).savedIntent
        assertEquals(AlarmIntentContract.ACTION_ALARM_TRIGGER, broadcastIntent.action)
        assertTrue(broadcastIntent.getBooleanExtra(AlarmIntentContract.EXTRA_IS_SNOOZE, false))
    }

    @Test
    fun buildAlarmNotificationAttachesFullScreenIntentAndImmediateForegroundBehavior() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = AlarmNotificationHelper(context)

        val notification = helper.buildAlarmNotification(
            alarmId = 12L,
            timeFormatted = "06:45",
            label = "Budzik testowy",
            isSmartTrigger = false,
            snoozeMinutes = 10
        )

        assertNotNull("Expected fullScreenIntent to be populated", notification.fullScreenIntent)
        assertEquals(Notification.CATEGORY_ALARM, notification.category)
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
        assertTrue((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0)
        assertEquals(2, notification.actions.size)

        val fsiIntent = Shadows.shadowOf(notification.fullScreenIntent).savedIntent
        assertEquals(AlarmRingActivity::class.java.name, fsiIntent.component?.className)
        assertEquals(12L, fsiIntent.getLongExtra(AlarmIntentContract.EXTRA_ALARM_ID, -1L))
        assertEquals("06:45", fsiIntent.getStringExtra(AlarmIntentContract.EXTRA_ALARM_TIME))
        assertEquals("Budzik testowy", fsiIntent.getStringExtra(AlarmIntentContract.EXTRA_ALARM_LABEL))
        assertEquals(10, fsiIntent.getIntExtra(AlarmIntentContract.EXTRA_SNOOZE_MINUTES, -1))
    }

    @Test
    fun snoozeCountAndLimitEnforcedAcrossScheduleAndNotification() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        val scheduler = AndroidAlarmScheduler(context)
        val alarm = Alarm(id = 9L, hour = 7, minute = 0, label = "Praca", snoozeMinutes = 10)
        scheduler.scheduleSnooze(alarm, snoozeMinutes = 10, snoozeCount = 2)

        val scheduledAlarm = shadowAlarmManager.peekNextScheduledAlarm()
        assertNotNull(scheduledAlarm)
        val broadcastIntent = Shadows.shadowOf(scheduledAlarm!!.operation).savedIntent
        assertEquals(2, broadcastIntent.getIntExtra(AlarmIntentContract.EXTRA_SNOOZE_COUNT, -1))

        val unlimitedState = ActiveRingingState(
            alarmId = 9L,
            label = "Praca",
            formattedTime = "07:00",
            snoozeMinutes = 10,
            triggerReason = WakeTriggerReason.SCHEDULED_EXACT,
            minutesEarly = 0,
            sunriseProgress = 0.5f,
            isPreview = false,
            snoozeCount = 4,
            maxSnoozeCount = 0
        )
        assertTrue(unlimitedState.canSnooze)

        val cappedAllowedState = unlimitedState.copy(snoozeCount = 2, maxSnoozeCount = 3)
        assertTrue(cappedAllowedState.canSnooze)

        val cappedBlockedState = unlimitedState.copy(snoozeCount = 3, maxSnoozeCount = 3)
        assertFalse(cappedBlockedState.canSnooze)

        val helper = AlarmNotificationHelper(context)
        val notificationWithoutSnooze = helper.buildAlarmNotification(
            alarmId = 9L,
            timeFormatted = "07:00",
            label = "Praca",
            isSmartTrigger = false,
            snoozeMinutes = 10,
            canSnooze = false
        )
        assertEquals(1, notificationWithoutSnooze.actions.size)

        val missionNotification = helper.buildAlarmNotification(
            alarmId = 9L,
            timeFormatted = "07:00",
            label = "Praca",
            isSmartTrigger = false,
            snoozeMinutes = 10,
            canSnooze = true,
            requiresMission = true
        )
        assertEquals(1, missionNotification.actions.size)
    }
}
