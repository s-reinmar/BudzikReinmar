package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.di.AppContainer
import com.example.system.TimerPhase
import com.example.ui.alarms.AlarmsScreen
import com.example.ui.alarms.AlarmsViewModel
import com.example.ui.common.ActiveTimerGlobalBanner
import com.example.ui.common.StartupPermissionsGate
import com.example.ui.editor.AlarmEditorScreen
import com.example.ui.editor.AlarmEditorViewModel
import com.example.ui.history.HistoryScreen
import com.example.ui.history.HistoryViewModel
import com.example.ui.navigation.BudzikRoutes
import com.example.ui.navigation.TopLevelTab
import com.example.ui.nightclock.NightClockOverlay
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.smartwake.SmartWakeScreen
import com.example.ui.smartwake.SmartWakeViewModel
import com.example.ui.stopwatch.StopwatchScreen
import com.example.ui.stopwatch.StopwatchViewModel
import com.example.ui.theme.BudzikTheme
import com.example.ui.timer.TimerScreen
import com.example.ui.timer.TimerViewModel

@Composable
fun BudzikApp(container: AppContainer) {
    val isDarkTheme by container.preferencesRepository.isDarkTheme
        .collectAsStateWithLifecycle(initialValue = true)
    val timerState by container.timerController.state.collectAsStateWithLifecycle()
    val alarms by container.alarmRepository.alarms
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var isNightClockActive by rememberSaveable { mutableStateOf(false) }

    BudzikTheme(darkTheme = isDarkTheme) {
        // Check required permissions immediately upon startup
        StartupPermissionsGate(alarmScheduler = container.alarmScheduler)

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val isTopLevelRoute = TopLevelTab.entries.any { it.route == currentRoute }

        val navigateToTab: (TopLevelTab) -> Unit = { tab ->
            navController.navigate(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (isTopLevelRoute && !useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            TopLevelTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) {
                                                tab.selectedIcon
                                            } else {
                                                tab.unselectedIcon
                                            },
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isTopLevelRoute && useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            TopLevelTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) {
                                                tab.selectedIcon
                                            } else {
                                                tab.unselectedIcon
                                            },
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        // Allow stopping/pausing active timer from anywhere without entering Minutnik
                        ActiveTimerGlobalBanner(
                            timerState = timerState,
                            visible = currentRoute != BudzikRoutes.TIMER,
                            onOpenTimer = { navigateToTab(TopLevelTab.TIMER) },
                            onTogglePause = {
                                if (timerState.phase == TimerPhase.RUNNING) {
                                    container.timerController.pauseTimer()
                                } else {
                                    container.timerController.resumeTimer()
                                }
                            },
                            onStopTimer = { container.timerController.resetToIdle() }
                        )

                        NavHost(
                            navController = navController,
                            startDestination = BudzikRoutes.ALARMS,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(BudzikRoutes.ALARMS) {
                                val vm: AlarmsViewModel = viewModel(
                                    factory = AlarmsViewModel.Factory(
                                        alarmRepository = container.alarmRepository,
                                        alarmScheduler = container.alarmScheduler,
                                        alarmRescheduler = container.alarmRescheduler,
                                        preferencesRepository = container.preferencesRepository
                                    )
                                )
                                AlarmsScreen(
                                    viewModel = vm,
                                    onAddAlarm = { navController.navigate(BudzikRoutes.editorRoute(0L)) },
                                    onEditAlarm = { id -> navController.navigate(BudzikRoutes.editorRoute(id)) },
                                    onOpenSettings = { navController.navigate(BudzikRoutes.SETTINGS) },
                                    onOpenNightClock = { isNightClockActive = true }
                                )
                            }

                            composable(BudzikRoutes.TIMER) {
                                val vm: TimerViewModel = viewModel(
                                    factory = TimerViewModel.Factory(
                                        timerController = container.timerController
                                    )
                                )
                                TimerScreen(viewModel = vm)
                            }

                            composable(BudzikRoutes.STOPWATCH) {
                                val vm: StopwatchViewModel = viewModel(
                                    factory = StopwatchViewModel.Factory(
                                        stopwatchController = container.stopwatchController
                                    )
                                )
                                StopwatchScreen(viewModel = vm)
                            }

                            composable(BudzikRoutes.SMART_WAKE) {
                                val vm: SmartWakeViewModel = viewModel(
                                    factory = SmartWakeViewModel.Factory(
                                        alarmRepository = container.alarmRepository,
                                        runtimeStateHolder = container.runtimeStateHolder,
                                        accelerometerFeed = container.liveAccelerometerFeed
                                    )
                                )
                                SmartWakeScreen(
                                    viewModel = vm,
                                    onOpenNightClock = { isNightClockActive = true }
                                )
                            }

                            composable(BudzikRoutes.SETTINGS) {
                                val vm: SettingsViewModel = viewModel(
                                    factory = SettingsViewModel.Factory(
                                        preferencesRepository = container.preferencesRepository,
                                        wakeHistoryRepository = container.wakeHistoryRepository,
                                        alarmScheduler = container.alarmScheduler,
                                        accelerometerFeed = container.liveAccelerometerFeed,
                                        polishTimeSpeaker = container.polishTimeSpeaker
                                    )
                                )
                                SettingsScreen(
                                    viewModel = vm,
                                    onNavigateBack = { navController.popBackStack() },
                                    onOpenHistory = { navController.navigate(BudzikRoutes.HISTORY) }
                                )
                            }

                            composable(BudzikRoutes.HISTORY) {
                                val vm: HistoryViewModel = viewModel(
                                    factory = HistoryViewModel.Factory(
                                        wakeHistoryRepository = container.wakeHistoryRepository
                                    )
                                )
                                HistoryScreen(
                                    viewModel = vm,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = BudzikRoutes.EDITOR_PATTERN,
                                arguments = listOf(
                                    navArgument("alarmId") {
                                        type = NavType.LongType
                                        defaultValue = 0L
                                    }
                                )
                            ) { entry ->
                                val alarmId = entry.arguments?.getLong("alarmId") ?: 0L
                                val defaultRingtoneTitle = stringResource(R.string.editor_ringtone_default)
                                val vm: AlarmEditorViewModel = viewModel(
                                    key = "alarm_editor_$alarmId",
                                    factory = AlarmEditorViewModel.Factory(
                                        alarmId = alarmId,
                                        defaultRingtoneLabel = defaultRingtoneTitle,
                                        alarmRepository = container.alarmRepository,
                                        preferencesRepository = container.preferencesRepository,
                                        alarmScheduler = container.alarmScheduler,
                                        ringtoneCatalog = container.ringtoneCatalog
                                    )
                                )
                                AlarmEditorScreen(
                                    viewModel = vm,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
            }

            AnimatedVisibility(
                visible = isNightClockActive,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                NightClockOverlay(
                    alarms = alarms,
                    onDismiss = { isNightClockActive = false }
                )
            }
        }
    }
}
