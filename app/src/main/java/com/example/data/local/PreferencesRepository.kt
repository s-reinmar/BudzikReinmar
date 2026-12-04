package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AlarmWakeMode
import com.example.domain.model.SmartSensitivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.budzikDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "budzik_preferences"
)

data class AppSettings(
    val isDarkTheme: Boolean = true,
    val alarmWakeMode: AlarmWakeMode = AlarmWakeMode.CLASSIC_SOUND,
    val ttsIncludeLabel: Boolean = true,
    val ttsIncludeGreeting: Boolean = true,
    val ttsSpeechRate: Float = 1.0f,
    val defaultSmartWindowMinutes: Int = 30,
    val defaultSmartSensitivity: SmartSensitivity = SmartSensitivity.MEDIUM,
    val defaultSnoozeMinutes: Int = 10,
    val defaultSnoozeLimit: Int = 0,
    val defaultFadeInSeconds: Int = 30,
    val defaultVibrate: Boolean = true
)

interface PreferencesRepository {
    val settings: Flow<AppSettings>
    val isDarkTheme: Flow<Boolean>
    suspend fun setDarkTheme(enabled: Boolean)
    suspend fun setAlarmWakeMode(mode: AlarmWakeMode)
    suspend fun setTtsIncludeLabel(enabled: Boolean)
    suspend fun setTtsIncludeGreeting(enabled: Boolean)
    suspend fun setTtsSpeechRate(rate: Float)
    suspend fun setDefaultSmartWindowMinutes(minutes: Int)
    suspend fun setDefaultSmartSensitivity(sensitivity: SmartSensitivity)
    suspend fun setDefaultSnoozeMinutes(minutes: Int)
    suspend fun setDefaultSnoozeLimit(limit: Int)
    suspend fun setDefaultFadeInSeconds(seconds: Int)
    suspend fun setDefaultVibrate(enabled: Boolean)
}

class DataStorePreferencesRepository(
    private val context: Context
) : PreferencesRepository {

    private val darkThemeKey = booleanPreferencesKey("dark_theme_enabled")
    private val alarmWakeModeKey = stringPreferencesKey("alarm_wake_mode")
    private val ttsIncludeLabelKey = booleanPreferencesKey("tts_include_label")
    private val ttsIncludeGreetingKey = booleanPreferencesKey("tts_include_greeting")
    private val ttsSpeechRateKey = floatPreferencesKey("tts_speech_rate")
    private val smartWindowKey = intPreferencesKey("default_smart_window_minutes")
    private val smartSensitivityKey = stringPreferencesKey("default_smart_sensitivity")
    private val snoozeMinutesKey = intPreferencesKey("default_snooze_minutes")
    private val snoozeLimitKey = intPreferencesKey("default_snooze_limit")
    private val fadeInSecondsKey = intPreferencesKey("default_fade_in_seconds")
    private val vibrateKey = booleanPreferencesKey("default_vibrate")

    override val settings: Flow<AppSettings> = context.budzikDataStore.data.map { prefs ->
        AppSettings(
            isDarkTheme = prefs[darkThemeKey] ?: true,
            alarmWakeMode = AlarmWakeMode.fromName(
                prefs[alarmWakeModeKey] ?: AlarmWakeMode.CLASSIC_SOUND.name
            ),
            ttsIncludeLabel = prefs[ttsIncludeLabelKey] ?: true,
            ttsIncludeGreeting = prefs[ttsIncludeGreetingKey] ?: true,
            ttsSpeechRate = (prefs[ttsSpeechRateKey] ?: 1.0f).coerceIn(0.75f, 1.25f),
            defaultSmartWindowMinutes = prefs[smartWindowKey] ?: 30,
            defaultSmartSensitivity = SmartSensitivity.fromName(
                prefs[smartSensitivityKey] ?: SmartSensitivity.MEDIUM.name
            ),
            defaultSnoozeMinutes = prefs[snoozeMinutesKey] ?: 10,
            defaultSnoozeLimit = prefs[snoozeLimitKey] ?: 0,
            defaultFadeInSeconds = prefs[fadeInSecondsKey] ?: 30,
            defaultVibrate = prefs[vibrateKey] ?: true
        )
    }

    override val isDarkTheme: Flow<Boolean> = settings.map { it.isDarkTheme }

    override suspend fun setDarkTheme(enabled: Boolean) {
        context.budzikDataStore.edit { it[darkThemeKey] = enabled }
    }

    override suspend fun setAlarmWakeMode(mode: AlarmWakeMode) {
        context.budzikDataStore.edit { it[alarmWakeModeKey] = mode.name }
    }

    override suspend fun setTtsIncludeLabel(enabled: Boolean) {
        context.budzikDataStore.edit { it[ttsIncludeLabelKey] = enabled }
    }

    override suspend fun setTtsIncludeGreeting(enabled: Boolean) {
        context.budzikDataStore.edit { it[ttsIncludeGreetingKey] = enabled }
    }

    override suspend fun setTtsSpeechRate(rate: Float) {
        context.budzikDataStore.edit { it[ttsSpeechRateKey] = rate.coerceIn(0.75f, 1.25f) }
    }

    override suspend fun setDefaultSmartWindowMinutes(minutes: Int) {
        context.budzikDataStore.edit { it[smartWindowKey] = minutes }
    }

    override suspend fun setDefaultSmartSensitivity(sensitivity: SmartSensitivity) {
        context.budzikDataStore.edit { it[smartSensitivityKey] = sensitivity.name }
    }

    override suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.budzikDataStore.edit { it[snoozeMinutesKey] = minutes }
    }

    override suspend fun setDefaultSnoozeLimit(limit: Int) {
        context.budzikDataStore.edit { it[snoozeLimitKey] = limit.coerceAtLeast(0) }
    }

    override suspend fun setDefaultFadeInSeconds(seconds: Int) {
        context.budzikDataStore.edit { it[fadeInSecondsKey] = seconds.coerceAtLeast(0) }
    }

    override suspend fun setDefaultVibrate(enabled: Boolean) {
        context.budzikDataStore.edit { it[vibrateKey] = enabled }
    }
}
