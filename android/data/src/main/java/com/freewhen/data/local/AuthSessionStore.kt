package com.freewhen.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.freewhen.domain.auth.model.AuthSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "auth_session",
)

@Singleton
class AuthSessionStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dataStore = context.authSessionDataStore

    val sessionFlow: Flow<AuthSession?> = dataStore.data.map { prefs ->
        val access = prefs[Keys.ACCESS] ?: return@map null
        val refresh = prefs[Keys.REFRESH] ?: return@map null
        val email = prefs[Keys.EMAIL] ?: return@map null
        AuthSession(
            accessToken = access,
            refreshToken = refresh,
            email = email,
            displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
            isGuest = prefs[Keys.IS_GUEST] ?: false,
        )
    }

    suspend fun getSession(): AuthSession? = sessionFlow.first()

    suspend fun save(session: AuthSession) {
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS] = session.accessToken
            prefs[Keys.REFRESH] = session.refreshToken
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.DISPLAY_NAME] = session.displayName
            prefs[Keys.IS_GUEST] = session.isGuest
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private object Keys {
        val ACCESS = stringPreferencesKey("access_token")
        val REFRESH = stringPreferencesKey("refresh_token")
        val EMAIL = stringPreferencesKey("email")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val IS_GUEST = booleanPreferencesKey("is_guest")
    }
}
