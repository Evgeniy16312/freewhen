package com.freewhen.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.themeSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "theme_settings",
)

@Singleton
class ThemeSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dataStore = context.themeSettingsDataStore

    val isDarkFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.DARK] ?: false
    }

    suspend fun setDark(dark: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.DARK] = dark
        }
    }

    private object Keys {
        val DARK = booleanPreferencesKey("dark_theme")
    }
}
