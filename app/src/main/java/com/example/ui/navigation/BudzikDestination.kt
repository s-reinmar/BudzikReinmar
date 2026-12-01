package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.History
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
        route = "alarms",
        labelRes = R.string.nav_alarms,
        selectedIcon = Icons.Filled.Alarm,
        unselectedIcon = Icons.Outlined.Alarm,
        testTag = "nav_tab_alarms"
    ),
    SMART_WAKE(
        route = "smart_wake",
        labelRes = R.string.nav_smart_wake,
        selectedIcon = Icons.Filled.Bedtime,
        unselectedIcon = Icons.Outlined.Bedtime,
        testTag = "nav_tab_smart_wake"
    ),
    HISTORY(
        route = "history",
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_history"
    )
}

object BudzikRoutes {
    const val ALARMS = "alarms"
    const val SMART_WAKE = "smart_wake"
    const val HISTORY = "history"
    const val EDITOR_PATTERN = "editor/{alarmId}"

    fun editorRoute(alarmId: Long = 0L): String = "editor/$alarmId"
}
