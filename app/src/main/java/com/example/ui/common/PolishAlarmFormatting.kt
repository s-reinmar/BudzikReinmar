package com.example.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.domain.model.SmartSensitivity
import com.example.domain.model.Weekday

@StringRes
fun Weekday.shortLabelRes(): Int = when (this) {
    Weekday.MONDAY -> R.string.day_mon_short
    Weekday.TUESDAY -> R.string.day_tue_short
    Weekday.WEDNESDAY -> R.string.day_wed_short
    Weekday.THURSDAY -> R.string.day_thu_short
    Weekday.FRIDAY -> R.string.day_fri_short
    Weekday.SATURDAY -> R.string.day_sat_short
    Weekday.SUNDAY -> R.string.day_sun_short
}

@StringRes
fun SmartSensitivity.labelRes(): Int = when (this) {
    SmartSensitivity.LOW -> R.string.sensitivity_low
    SmartSensitivity.MEDIUM -> R.string.sensitivity_medium
    SmartSensitivity.HIGH -> R.string.sensitivity_high
}

@Composable
fun formatRepeatSummary(days: Set<Weekday>): String {
    return when {
        days.isEmpty() -> stringResource(R.string.alarms_once)
        days == Weekday.ALL -> stringResource(R.string.alarms_everyday)
        days == Weekday.WORKDAYS -> stringResource(R.string.alarms_weekdays)
        days == Weekday.WEEKENDS -> stringResource(R.string.alarms_weekends)
        else -> Weekday.entries
            .filter { it in days }
            .map { stringResource(it.shortLabelRes()) }
            .joinToString(", ")
    }
}
