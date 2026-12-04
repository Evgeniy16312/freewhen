package com.freewhen.data.local

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class LocalDataWiper @Inject constructor(
    private val database: FreeWhenDatabase,
    private val authSessionStore: AuthSessionStore,
    private val avatarFileStore: AvatarFileStore,
    private val busySyncSettingsStore: BusySyncSettingsStore,
) {
    suspend fun wipeAll() = withContext(Dispatchers.IO) {
        // Сначала сессия — даже если Room упадёт, повторный вход не подхватит старый токен.
        runCatching { authSessionStore.clear() }
        wipeCachedUserDataUnlocked()
    }

    /** Сброс Room/аватара при смене пользователя, сессию не трогает. */
    suspend fun wipeCachedUserData() = withContext(Dispatchers.IO) {
        wipeCachedUserDataUnlocked()
    }

    private suspend fun wipeCachedUserDataUnlocked() {
        runCatching { database.clearAllTables() }
        runCatching { avatarFileStore.deleteAll() }
        // Busy-sync toggle is per account; never inherit after logout / switch.
        runCatching { busySyncSettingsStore.clear() }
    }
}
