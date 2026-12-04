package com.freewhen.data.repository.calendar

import com.freewhen.core.either.BaseError
import com.freewhen.core.either.Either
import com.freewhen.core.either.ErrorCodes
import com.freewhen.core.either.MessageError
import com.freewhen.core.network.safeApiCall
import com.freewhen.data.calendar.DeviceBusyReadResult
import com.freewhen.data.calendar.DeviceCalendarBusyReader
import com.freewhen.data.local.AuthSessionStore
import com.freewhen.data.local.BusySyncSettingsStore
import com.freewhen.data.remote.api.BusyBlockDto
import com.freewhen.data.remote.api.EventsApi
import com.freewhen.data.remote.api.SyncBusyRequestDto
import com.freewhen.domain.calendar.repository.BusySyncResult
import com.freewhen.domain.calendar.repository.CalendarRepository
import com.freewhen.domain.calendar.repository.DeviceBusySyncRepository
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class DeviceBusySyncRepositoryImpl @Inject constructor(
    private val reader: DeviceCalendarBusyReader,
    private val settings: BusySyncSettingsStore,
    private val eventsApi: EventsApi,
    private val calendarRepository: CalendarRepository,
    private val sessionStore: AuthSessionStore,
) : DeviceBusySyncRepository {

    private val syncMutex = Mutex()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeEnabled(): Flow<Boolean> =
        sessionStore.sessionFlow.flatMapLatest { session ->
            val userId = session?.userId.orEmpty()
            if (userId.isBlank()) {
                flowOf(false)
            } else {
                settings.isEnabledForUser(userId)
            }
        }

    override suspend fun setEnabled(enabled: Boolean) {
        val userId = sessionStore.getSession()?.userId.orEmpty()
        if (userId.isBlank()) {
            settings.clear()
            return
        }
        settings.setEnabled(userId = userId, value = enabled)
    }

    override fun hasPermission(): Boolean = reader.hasPermission()

    override suspend fun syncNow(
        days: Int,
        clearOnly: Boolean,
    ): Either<BaseError, BusySyncResult> =
        syncMutex.withLock {
            val session = sessionStore.getSession()
                ?: return@withLock Either.Left(MessageError(ErrorCodes.AUTH_REQUIRED))
            val userId = session.userId
            if (!clearOnly && !settings.isEnabledForUser(userId).first()) {
                return@withLock Either.Left(MessageError(ErrorCodes.GENERIC))
            }
            syncInternal(
                clearOnly = clearOnly,
                sessionUserId = userId,
                accessToken = session.accessToken,
            )
        }

    override suspend fun enableAndSync(days: Int): Either<BaseError, BusySyncResult> =
        syncMutex.withLock {
            val session = sessionStore.getSession()
                ?: return@withLock Either.Left(MessageError(ErrorCodes.AUTH_REQUIRED))
            when (
                val result = syncInternal(
                    clearOnly = false,
                    sessionUserId = session.userId,
                    accessToken = session.accessToken,
                    requireEnabled = false,
                )
            ) {
                is Either.Left -> result
                is Either.Right -> {
                    // Only flip on after a successful import — under the same lock.
                    if (sessionStore.getSession()?.userId == session.userId) {
                        settings.setEnabled(userId = session.userId, value = true)
                    }
                    result
                }
            }
        }

    override suspend fun disableAndClear(days: Int): Either<BaseError, BusySyncResult> =
        syncMutex.withLock {
            val session = sessionStore.getSession()
                ?: return@withLock Either.Left(MessageError(ErrorCodes.AUTH_REQUIRED))
            when (
                val result = syncInternal(
                    clearOnly = true,
                    sessionUserId = session.userId,
                    accessToken = session.accessToken,
                )
            ) {
                is Either.Left -> result
                is Either.Right -> {
                    if (sessionStore.getSession()?.userId == session.userId) {
                        settings.setEnabled(userId = session.userId, value = false)
                    }
                    result
                }
            }
        }

    override suspend fun syncIfDue(
        minIntervalMs: Long,
        days: Int,
    ): Either<BaseError, BusySyncResult?> =
        syncMutex.withLock {
            val session = sessionStore.getSession() ?: return@withLock Either.Right(null)
            val userId = session.userId
            if (userId.isBlank()) return@withLock Either.Right(null)
            if (!settings.isEnabledForUser(userId).first()) return@withLock Either.Right(null)
            if (!reader.hasPermission()) return@withLock Either.Right(null)
            val last = settings.lastSyncAtMs()
            val age = System.currentTimeMillis() - last
            if (last > 0L && age < minIntervalMs) return@withLock Either.Right(null)
            when (
                val result = syncInternal(
                    clearOnly = false,
                    sessionUserId = userId,
                    accessToken = session.accessToken,
                )
            ) {
                is Either.Left -> {
                    settings.markSyncedNow()
                    Either.Left(result.value)
                }
                is Either.Right -> Either.Right(result.value)
            }
        }

    private suspend fun syncInternal(
        clearOnly: Boolean,
        sessionUserId: String,
        accessToken: String,
        requireEnabled: Boolean = true,
    ): Either<BaseError, BusySyncResult> {
        if (sessionUserId.isBlank() || accessToken.isBlank()) {
            return Either.Left(MessageError(ErrorCodes.AUTH_REQUIRED))
        }
        if (requireEnabled && !clearOnly && !settings.isEnabledForUser(sessionUserId).first()) {
            return Either.Left(MessageError(ErrorCodes.GENERIC))
        }
        val zone = ZoneId.systemDefault()
        val today = Instant.now().atZone(zone).toLocalDate()
        val (from, to, monthsToRefresh) = busySyncWindow(today = today, zone = zone)

        val blocks = if (clearOnly) {
            emptyList()
        } else {
            if (!reader.hasPermission()) {
                return Either.Left(MessageError(ErrorCodes.GENERIC))
            }
            when (val read = reader.readBusy(fromInclusive = from, toExclusive = to)) {
                DeviceBusyReadResult.Failed -> {
                    return Either.Left(MessageError(ErrorCodes.GENERIC))
                }
                is DeviceBusyReadResult.Success -> read.blocks.map { block ->
                    BusyBlockDto(
                        startAt = block.startAt.toString(),
                        endAt = block.endAt.toString(),
                        externalKey = block.externalKey.take(512),
                    )
                }
            }
        }

        // Abort if account switched before the network call.
        if (sessionStore.getSession()?.userId != sessionUserId) {
            return Either.Left(MessageError(ErrorCodes.AUTH_REQUIRED))
        }

        return when (
            val remote = safeApiCall {
                eventsApi.syncBusy(
                    authorization = "Bearer $accessToken",
                    body = SyncBusyRequestDto(
                        from = from.toString(),
                        to = to.toString(),
                        source = SOURCE_DEVICE,
                        blocks = blocks,
                    ),
                )
            }
        ) {
            is Either.Left -> Either.Left(remote.value)
            is Either.Right -> {
                val stillSameUser = sessionStore.getSession()?.userId == sessionUserId
                if (stillSameUser) {
                    for (month in monthsToRefresh) {
                        runCatching {
                            calendarRepository.refreshOwnerCalendar(
                                month = month,
                                force = true,
                            ).first()
                        }
                    }
                    if (!clearOnly) {
                        settings.markSyncedNow()
                    }
                }
                Either.Right(
                    BusySyncResult(
                        deleted = remote.value.deleted,
                        created = remote.value.created,
                    ),
                )
            }
        }
    }

    /**
     * Full current month from day 1.
     * If today is in the last 7 days of the month — include the entire next month.
     */
    internal companion object {
        const val SOURCE_DEVICE = "device_calendar"

        fun busySyncWindow(
            today: LocalDate,
            zone: ZoneId,
        ): Triple<Instant, Instant, List<YearMonth>> {
            val current = YearMonth.from(today)
            val fromDate = current.atDay(1)
            val endOfMonth = current.atEndOfMonth()
            val inLastWeek = !today.isBefore(endOfMonth.minusDays(6))
            val toDateExclusive = if (inLastWeek) {
                current.plusMonths(2).atDay(1)
            } else {
                current.plusMonths(1).atDay(1)
            }
            val months = buildList {
                add(current)
                if (inLastWeek) add(current.plusMonths(1))
            }
            return Triple(
                fromDate.atStartOfDay(zone).toInstant(),
                toDateExclusive.atStartOfDay(zone).toInstant(),
                months,
            )
        }
    }
}
