package com.freewhen.data.local

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalDataWiper @Inject constructor(
    private val database: FreeWhenDatabase,
    private val calendarLocalDataSource: CalendarLocalDataSource,
) {
    suspend fun wipeAll() {
        database.clearAllTables()
        calendarLocalDataSource.resetSeedFlag()
    }
}
