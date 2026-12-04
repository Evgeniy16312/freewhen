package com.freewhen.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.busySyncDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "busy_sync_settings",
)

@Singleton
class BusySyncSettingsStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val dataStore = context.busySyncDataStore

    /** Raw flag; callers must gate by [isEnabledForUser]. */
    val enabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.ENABLED] == true
    }

    fun isEnabledForUser(userId: String): Flow<Boolean> =
        dataStore.data.map { prefs ->
            prefs[Keys.ENABLED] == true &&
                userId.isNotBlank() &&
                prefs[Keys.OWNER_USER_ID] == userId
        }

    suspend fun setEnabled(userId: String, value: Boolean) {
        dataStore.edit { prefs ->
            if (value) {
                prefs[Keys.ENABLED] = true
                prefs[Keys.OWNER_USER_ID] = userId
            } else {
                prefs[Keys.ENABLED] = false
                prefs.remove(Keys.OWNER_USER_ID)
                prefs.remove(Keys.LAST_SYNC_AT_MS)
            }
        }
    }

    suspend fun lastSyncAtMs(): Long =
        dataStore.data.map { prefs -> prefs[Keys.LAST_SYNC_AT_MS] ?: 0L }.first()

    suspend fun markSyncedNow() {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_AT_MS] = System.currentTimeMillis()
        }
    }

    /** Logout / account switch — never leak toggle to the next session. */
    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private object Keys {
        val ENABLED = booleanPreferencesKey("device_calendar_busy_enabled")
        val OWNER_USER_ID = stringPreferencesKey("device_calendar_busy_owner_user_id")
        val LAST_SYNC_AT_MS = longPreferencesKey("device_calendar_busy_last_sync_ms")
    }
}
