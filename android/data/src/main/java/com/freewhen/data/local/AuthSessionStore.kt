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
        val session = parseSession(prefs)
        tokenHolder.set(session?.accessToken)
        session
    }

    suspend fun getSession(): AuthSession? {
        val prefs = dataStore.data.first()
        val session = parseSession(prefs)
        if (session == null && prefs.contains(Keys.ACCESS)) {
            // Drop pre-API local guest tokens (guest-access) that always 401 on VPS.
            clear()
            return null
        }
        tokenHolder.set(session?.accessToken)
        return session
    }

    suspend fun save(session: AuthSession) {
        require(session.accessToken.isNotBlank()) { "accessToken required" }
        require(session.userId.isNotBlank()) { "userId required" }
        tokenHolder.set(session.accessToken)
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS] = session.accessToken
            prefs[Keys.REFRESH] = session.refreshToken
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.DISPLAY_NAME] = session.displayName
            prefs[Keys.IS_GUEST] = session.isGuest
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.HAS_PHONE_HASH] = session.hasPhoneHash
            if (session.localPhoneDigits.isBlank()) {
                prefs.remove(Keys.LOCAL_PHONE_DIGITS)
            } else {
                prefs[Keys.LOCAL_PHONE_DIGITS] = session.localPhoneDigits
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

    private fun parseSession(prefs: Preferences): AuthSession? {
        val access = prefs[Keys.ACCESS] ?: return null
        val refresh = prefs[Keys.REFRESH] ?: return null
        val email = prefs[Keys.EMAIL] ?: return null
        val userId = prefs[Keys.USER_ID].orEmpty()
        if (access.isBlank() || refresh.isBlank()) return null
        // Legacy offline guest from before VPS auth.
        if (access == LEGACY_GUEST_ACCESS || refresh == LEGACY_GUEST_REFRESH || userId.isBlank()) {
            return null
        }
        return AuthSession(
            accessToken = access,
            refreshToken = refresh,
            email = email,
            displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
            isGuest = prefs[Keys.IS_GUEST] ?: false,
            userId = userId,
            avatarPath = prefs[Keys.AVATAR_PATH].orEmpty(),
            hasPhoneHash = prefs[Keys.HAS_PHONE_HASH] ?: false,
            localPhoneDigits = prefs[Keys.LOCAL_PHONE_DIGITS].orEmpty(),
        )
    }

    private object Keys {
        val ACCESS = stringPreferencesKey("access_token")
        val REFRESH = stringPreferencesKey("refresh_token")
        val EMAIL = stringPreferencesKey("email")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val IS_GUEST = booleanPreferencesKey("is_guest")
        val USER_ID = stringPreferencesKey("user_id")
        val AVATAR_PATH = stringPreferencesKey("avatar_path")
        val HAS_PHONE_HASH = booleanPreferencesKey("has_phone_hash")
        val LOCAL_PHONE_DIGITS = stringPreferencesKey("local_phone_digits")
    }

    private companion object {
        const val LEGACY_GUEST_ACCESS = "guest-access"
        const val LEGACY_GUEST_REFRESH = "guest-refresh"
    }
}
