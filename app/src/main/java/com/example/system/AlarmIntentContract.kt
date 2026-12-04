package com.example.system

object AlarmIntentContract {
    const val ACTION_ALARM_TRIGGER = "com.example.budzik.ACTION_ALARM_TRIGGER"
    const val ACTION_SMART_WINDOW_START = "com.example.budzik.ACTION_SMART_WINDOW_START"
    const val ACTION_DISMISS_ALARM = "com.example.budzik.ACTION_DISMISS_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.example.budzik.ACTION_SNOOZE_ALARM"
    const val ACTION_PREVIEW_ALARM = "com.example.budzik.ACTION_PREVIEW_ALARM"
    const val ACTION_START_SMART_MONITOR = "com.example.budzik.ACTION_START_SMART_MONITOR"
    const val ACTION_STOP_SMART_MONITOR = "com.example.budzik.ACTION_STOP_SMART_MONITOR"

    // Background Timer Service & Notification actions
    const val ACTION_TIMER_SYNC = "com.example.budzik.ACTION_TIMER_SYNC"
    const val ACTION_TIMER_PAUSE = "com.example.budzik.ACTION_TIMER_PAUSE"
    const val ACTION_TIMER_RESUME = "com.example.budzik.ACTION_TIMER_RESUME"
    const val ACTION_TIMER_ADD_MINUTE = "com.example.budzik.ACTION_TIMER_ADD_MINUTE"
    const val ACTION_TIMER_STOP = "com.example.budzik.ACTION_TIMER_STOP"
    const val ACTION_TIMER_RESTART = "com.example.budzik.ACTION_TIMER_RESTART"
    const val ACTION_TIMER_EXPIRED = "com.example.budzik.ACTION_TIMER_EXPIRED"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_ALARM_HOUR = "extra_alarm_hour"
    const val EXTRA_ALARM_MINUTE = "extra_alarm_minute"
    const val EXTRA_SCHEDULED_MILLIS = "extra_scheduled_millis"
    const val EXTRA_TRIGGER_REASON = "extra_trigger_reason"
    const val EXTRA_MINUTES_EARLY = "extra_minutes_early"
    const val EXTRA_PEAK_MOTION = "extra_peak_motion"
    const val EXTRA_FADE_IN_SECONDS = "extra_fade_in_seconds"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val EXTRA_RINGTONE_URI = "extra_ringtone_uri"
    const val EXTRA_IS_PREVIEW = "extra_is_preview"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val EXTRA_SNOOZE_COUNT = "extra_snooze_count"
    const val EXTRA_ALARM_TIME = "extra_alarm_time"
}
