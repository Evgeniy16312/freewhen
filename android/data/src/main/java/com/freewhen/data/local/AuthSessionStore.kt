package com.freewhen.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.freewhen.data.remote.AuthTokenHolder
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
    private val tokenHolder: AuthTokenHolder,
) {
    private val dataStore = context.authSessionDataStore

    val sessionFlow: Flow<AuthSession?> = dataStore.data.map { prefs ->
        val access = prefs[Keys.ACCESS] ?: return@map null
        val refresh = prefs[Keys.REFRESH] ?: return@map null
        val email = prefs[Keys.EMAIL] ?: return@map null
        val session = AuthSession(
            accessToken = access,
            refreshToken = refresh,
            email = email,
            displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
            isGuest = prefs[Keys.IS_GUEST] ?: false,
            userId = prefs[Keys.USER_ID].orEmpty(),
            avatarPath = prefs[Keys.AVATAR_PATH].orEmpty(),
        )
        tokenHolder.set(session.accessToken)
        session
    }

    suspend fun getSession(): AuthSession? = sessionFlow.first()

    suspend fun save(session: AuthSession) {
        tokenHolder.set(session.accessToken)
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS] = session.accessToken
            prefs[Keys.REFRESH] = session.refreshToken
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.DISPLAY_NAME] = session.displayName
            prefs[Keys.IS_GUEST] = session.isGuest
            if (session.userId.isBlank()) {
                prefs.remove(Keys.USER_ID)
            } else {
                prefs[Keys.USER_ID] = session.userId
            }
            if (session.avatarPath.isBlank()) {
                prefs.remove(Keys.AVATAR_PATH)
            } else {
                prefs[Keys.AVATAR_PATH] = session.avatarPath
            }
        }
    }

    suspend fun clear() {
        tokenHolder.set(null)
        dataStore.edit { it.clear() }
    }

    private object Keys {
        val ACCESS = stringPreferencesKey("access_token")
        val REFRESH = stringPreferencesKey("refresh_token")
        val EMAIL = stringPreferencesKey("email")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val IS_GUEST = booleanPreferencesKey("is_guest")
        val USER_ID = stringPreferencesKey("user_id")
        val AVATAR_PATH = stringPreferencesKey("avatar_path")
    }
}
