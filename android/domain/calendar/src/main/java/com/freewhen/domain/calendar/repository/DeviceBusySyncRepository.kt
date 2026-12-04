package com.freewhen.domain.calendar.repository

import com.freewhen.core.either.BaseError
import com.freewhen.core.either.Either
import kotlinx.coroutines.flow.Flow

data class BusySyncResult(
    val deleted: Int,
    val created: Int,
)

interface DeviceBusySyncRepository {
    fun observeEnabled(): Flow<Boolean>

    suspend fun setEnabled(enabled: Boolean)

    fun hasPermission(): Boolean

    /**
     * Import device calendar busy into MyTime for the next [days] days.
     * [clearOnly]=true uploads empty blocks (wipe imported busy) without reading device.
     * Requires the feature to already be enabled (except [clearOnly]).
     */
    suspend fun syncNow(
        days: Int = 14,
        clearOnly: Boolean = false,
    ): Either<BaseError, BusySyncResult>

    /**
     * Sync under mutex, then set enabled=true. Soft sync cannot race in between.
     */
    suspend fun enableAndSync(days: Int = 14): Either<BaseError, BusySyncResult>

    /**
     * Clear imported busy under mutex, then set enabled=false.
     */
    suspend fun disableAndClear(days: Int = 14): Either<BaseError, BusySyncResult>

    /**
     * Soft sync for resume/foreground: no-op if disabled, no permission,
     * or last success was within [minIntervalMs].
     */
    suspend fun syncIfDue(
        minIntervalMs: Long = DEFAULT_MIN_INTERVAL_MS,
        days: Int = 14,
    ): Either<BaseError, BusySyncResult?>

    companion object {
        const val DEFAULT_MIN_INTERVAL_MS: Long = 20L * 60L * 1000L
    }
}
