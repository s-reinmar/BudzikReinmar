package com.example.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.SmartSensitivity
import com.example.ui.common.hasFullScreenIntentPermission
import com.example.ui.common.hasNotificationPermission
import com.example.ui.common.labelRes
import com.example.ui.common.openExactAlarmSettings
import com.example.ui.common.openFullScreenIntentSettings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var fullScreenGranted by remember { mutableStateOf(hasFullScreenIntentPermission(context)) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = hasNotificationPermission(context)
                fullScreenGranted = hasFullScreenIntentPermission(context)
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.editor_back_cd)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = 36.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 0. Alarm Wake Variants (Classic sound, Polish speaking clock, or Mixed Sound + Voice)
                item(key = "wake_variant") {
                    AlarmWakeVariantSection(
                        selectedMode = uiState.settings.alarmWakeMode,
                        ttsIncludeLabel = uiState.settings.ttsIncludeLabel,
                        ttsIncludeGreeting = uiState.settings.ttsIncludeGreeting,
                        ttsSpeechRate = uiState.settings.ttsSpeechRate,
                        ttsMissingWarning = uiState.ttsMissingWarning,
                        onSelectMode = viewModel::setAlarmWakeMode,
                        onSetTtsIncludeLabel = viewModel::setTtsIncludeLabel,
                        onSetTtsIncludeGreeting = viewModel::setTtsIncludeGreeting,
                        onSetTtsSpeechRate = viewModel::setTtsSpeechRate,
                        onTestPolishVoice = viewModel::testPolishVoice
                    )
                }

                // 1. Current Settings
                item(key = "current_settings") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_current_section")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_section_current),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Theme row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_theme_label),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(
                                            if (uiState.settings.isDarkTheme) R.string.settings_theme_dark
                                            else R.string.settings_theme_light
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.settings.isDarkTheme,
                                    onCheckedChange = viewModel::setDarkTheme,
                                    modifier = Modifier.testTag("settings_dark_theme_switch")
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Default Smart Wake window
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_default_smart_window),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(15, 20, 30, 45).forEach { minutes ->
                                        FilterChip(
                                            selected = uiState.settings.defaultSmartWindowMinutes == minutes,
                                            onClick = { viewModel.setDefaultSmartWindowMinutes(minutes) },
                                            label = { Text(stringResource(R.string.minutes_short, minutes)) }
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Default sensitivity
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_default_sensitivity),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    SmartSensitivity.entries.forEach { sensitivity ->
                                        FilterChip(
                                            selected = uiState.settings.defaultSmartSensitivity == sensitivity,
                                            onClick = { viewModel.setDefaultSmartSensitivity(sensitivity) },
                                            label = { Text(stringResource(sensitivity.labelRes())) }
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Default snooze
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_default_snooze),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(5, 10, 15).forEach { minutes ->
                                        FilterChip(
                                            selected = uiState.settings.defaultSnoozeMinutes == minutes,
                                            onClick = { viewModel.setDefaultSnoozeMinutes(minutes) },
                                            label = { Text(stringResource(R.string.minutes_short, minutes)) },
                                            modifier = Modifier.testTag("settings_snooze_$minutes")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Snooze limit
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_default_snooze_limit),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(0, 1, 2, 3, 5).forEach { limit ->
                                        val label = if (limit == 0) {
                                            stringResource(R.string.settings_snooze_limit_unlimited)
                                        } else {
                                            stringResource(R.string.settings_snooze_limit_count, limit)
                                        }
                                        FilterChip(
                                            selected = uiState.settings.defaultSnoozeLimit == limit,
                                            onClick = { viewModel.setDefaultSnoozeLimit(limit) },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("settings_snooze_limit_$limit")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Default fade-in (0 | 15 | 30 | 60 s)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_default_fade_in),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_default_fade_in_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(0, 15, 30, 60).forEach { seconds ->
                                        val label = if (seconds == 0) {
                                            stringResource(R.string.editor_fade_off)
                                        } else {
                                            stringResource(R.string.seconds_short, seconds)
                                        }
                                        FilterChip(
                                            selected = uiState.settings.defaultFadeInSeconds == seconds,
                                            onClick = { viewModel.setDefaultFadeInSeconds(seconds) },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("settings_fade_in_$seconds")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Default vibrate (independent of sound variant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_default_vibrate),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_default_vibrate_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.settings.defaultVibrate,
                                    onCheckedChange = viewModel::setDefaultVibrate,
                                    modifier = Modifier.testTag("settings_vibrate_switch")
                                )
                            }
                        }
                    }
                }

                // 2. Permissions Status
                item(key = "permissions") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_permissions_section")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_section_permissions),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )

                            SettingsPermissionRow(
                                title = stringResource(R.string.settings_perm_notifications),
                                isOk = notificationsGranted,
                                okText = stringResource(R.string.settings_status_granted),
                                missingText = stringResource(R.string.settings_status_missing),
                                onFixClick = if (!notificationsGranted &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                ) {
                                    { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                } else {
                                    null
                                },
                                testTag = "settings_perm_notifications"
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            SettingsPermissionRow(
                                title = stringResource(R.string.settings_perm_exact_alarm),
                                isOk = uiState.exactAlarmGranted,
                                okText = stringResource(R.string.settings_status_granted),
                                missingText = stringResource(R.string.settings_status_missing),
                                onFixClick = if (!uiState.exactAlarmGranted &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                                ) {
                                    { openExactAlarmSettings(context) }
                                } else {
                                    null
                                },
                                testTag = "settings_perm_exact_alarm"
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                SettingsPermissionRow(
                                    title = stringResource(R.string.settings_perm_full_screen),
                                    isOk = fullScreenGranted,
                                    okText = stringResource(R.string.settings_status_granted),
                                    missingText = stringResource(R.string.settings_status_missing),
                                    onFixClick = if (!fullScreenGranted) {
                                        { openFullScreenIntentSettings(context) }
                                    } else {
                                        null
                                    },
                                    testTag = "settings_perm_full_screen"
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }

                            SettingsPermissionRow(
                                title = stringResource(R.string.settings_perm_sensor),
                                isOk = uiState.accelerometerAvailable,
                                okText = stringResource(R.string.settings_status_available),
                                missingText = stringResource(R.string.settings_status_unavailable),
                                onFixClick = null,
                                testTag = "settings_perm_sensor"
                            )
                        }
                    }
                }

                // 3. History entry (moved from bottom nav into Settings)
                item(key = "history_entry") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenHistory)
                            .testTag("settings_open_history_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_history_entry_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(
                                        R.string.settings_history_entry_subtitle,
                                        uiState.historyCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPermissionRow(
    title: String,
    isOk: Boolean,
    okText: String,
    missingText: String,
    onFixClick: (() -> Unit)?,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (isOk) Icons.Filled.CheckCircle else Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = if (isOk) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (onFixClick != null) {
            FilledTonalButton(
                onClick = onFixClick,
                modifier = Modifier.testTag("${testTag}_fix")
            ) {
                Text(stringResource(R.string.startup_perms_grant))
            }
        } else {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isOk) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                }
            ) {
                Text(
                    text = if (isOk) okText else missingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOk) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
