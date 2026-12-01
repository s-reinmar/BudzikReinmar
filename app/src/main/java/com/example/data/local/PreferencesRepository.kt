package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.budzikDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "budzik_preferences"
)

interface PreferencesRepository {
    val isDarkTheme: Flow<Boolean>
    suspend fun setDarkTheme(enabled: Boolean)
}

class DataStorePreferencesRepository(
    private val context: Context
) : PreferencesRepository {

    private val darkThemeKey = booleanPreferencesKey("dark_theme_enabled")

    override val isDarkTheme: Flow<Boolean> = context.budzikDataStore.data.map { prefs ->
        prefs[darkThemeKey] ?: true
    }

    override suspend fun setDarkTheme(enabled: Boolean) {
        context.budzikDataStore.edit { prefs ->
            prefs[darkThemeKey] = enabled
        }
    }
}
