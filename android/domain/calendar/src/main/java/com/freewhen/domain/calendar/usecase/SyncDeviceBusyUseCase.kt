package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.BaseError
import com.freewhen.core.either.Either
import com.freewhen.domain.calendar.repository.BusySyncResult
import com.freewhen.domain.calendar.repository.DeviceBusySyncRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

interface SyncDeviceBusyUseCase {
    fun observeEnabled(): Flow<Boolean>

    suspend fun setEnabled(enabled: Boolean)

    fun hasPermission(): Boolean

    suspend fun syncNow(clearOnly: Boolean = false): Either<BaseError, BusySyncResult>

    suspend fun enableAndSync(): Either<BaseError, BusySyncResult>

    suspend fun disableAndClear(): Either<BaseError, BusySyncResult>

    suspend fun syncIfDue(
        minIntervalMs: Long = DeviceBusySyncRepository.DEFAULT_MIN_INTERVAL_MS,
    ): Either<BaseError, BusySyncResult?>
}

class SyncDeviceBusyUseCaseImpl @Inject constructor(
    private val repository: DeviceBusySyncRepository,
) : SyncDeviceBusyUseCase {
    override fun observeEnabled(): Flow<Boolean> = repository.observeEnabled()

    override suspend fun setEnabled(enabled: Boolean) = repository.setEnabled(enabled)

    override fun hasPermission(): Boolean = repository.hasPermission()

    override suspend fun syncNow(clearOnly: Boolean): Either<BaseError, BusySyncResult> =
        repository.syncNow(clearOnly = clearOnly)

    override suspend fun enableAndSync(): Either<BaseError, BusySyncResult> =
        repository.enableAndSync()

    override suspend fun disableAndClear(): Either<BaseError, BusySyncResult> =
        repository.disableAndClear()

    override suspend fun syncIfDue(
        minIntervalMs: Long,
    ): Either<BaseError, BusySyncResult?> =
        repository.syncIfDue(minIntervalMs = minIntervalMs)
}
