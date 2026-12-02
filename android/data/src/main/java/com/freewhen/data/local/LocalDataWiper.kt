package com.freewhen.data.local

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalDataWiper @Inject constructor(
    private val database: FreeWhenDatabase,
    private val authSessionStore: AuthSessionStore,
    private val avatarFileStore: AvatarFileStore,
) {
    suspend fun wipeAll() {
        database.clearAllTables()
        avatarFileStore.deleteAll()
        authSessionStore.clear()
    }
}
