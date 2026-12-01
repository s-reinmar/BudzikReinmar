package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AvTimer
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class TopLevelTab(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    ALARMS(
        route = BudzikRoutes.ALARMS,
        labelRes = R.string.nav_alarms,
        selectedIcon = Icons.Filled.Alarm,
        unselectedIcon = Icons.Outlined.Alarm,
        testTag = "nav_tab_alarms"
    ),
    TIMER(
        route = BudzikRoutes.TIMER,
        labelRes = R.string.nav_timer,
        selectedIcon = Icons.Filled.Timer,
        unselectedIcon = Icons.Outlined.Timer,
        testTag = "nav_tab_timer"
    ),
    STOPWATCH(
        route = BudzikRoutes.STOPWATCH,
        labelRes = R.string.nav_stopwatch,
        selectedIcon = Icons.Filled.AvTimer,
        unselectedIcon = Icons.Outlined.AvTimer,
        testTag = "nav_tab_stopwatch"
    ),
    SMART_WAKE(
        route = BudzikRoutes.SMART_WAKE,
        labelRes = R.string.nav_smart_wake,
        selectedIcon = Icons.Filled.Bedtime,
        unselectedIcon = Icons.Outlined.Bedtime,
        testTag = "nav_tab_smart_wake"
    ),
    HISTORY(
        route = BudzikRoutes.HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_history"
    )
}

object BudzikRoutes {
    const val ALARMS = "alarms"
    const val TIMER = "timer"
    const val STOPWATCH = "stopwatch"
    const val SMART_WAKE = "smart_wake"
    const val HISTORY = "history"
    const val EDITOR_PATTERN = "editor/{alarmId}"

    fun editorRoute(alarmId: Long = 0L): String = "editor/$alarmId"
}
