package com.freewhen.data.repository.friends

import com.freewhen.core.either.Either
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ErrorCodes
import com.freewhen.core.network.safeApiCall
import com.freewhen.data.remote.api.CommonWindowApi
import com.freewhen.data.remote.api.CommonWindowRequestDto
import com.freewhen.data.remote.api.ProposeCommonWindowRequestDto
import com.freewhen.domain.friends.model.CommonWindow
import com.freewhen.domain.friends.model.CommonWindowProposeResult
import com.freewhen.domain.friends.repository.CommonWindowRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CommonWindowRepositoryImpl @Inject constructor(
    private val api: CommonWindowApi,
) : CommonWindowRepository {

    override suspend fun findWindows(
        friendIds: List<String>,
        days: Int,
        minDurationMinutes: Int,
    ): Either<BaseError, List<CommonWindow>> {
        if (friendIds.isEmpty()) {
            return Either.Left(MessageError(ErrorCodes.GENERIC))
        }
        return when (
            val result = safeApiCall {
                api.findWindows(
                    CommonWindowRequestDto(
                        friendIds = friendIds,
                        days = days,
                        minDurationMinutes = minDurationMinutes,
                    ),
                )
            }
        ) {
            is Either.Left -> Either.Left(result.value)
            is Either.Right -> {
                runCatching {
                    result.value.windows.map { dto ->
                        CommonWindow(
                            startAt = parseInstant(dto.startAt),
                            endAt = parseInstant(dto.endAt),
                            durationMinutes = dto.durationMinutes,
                            participantIds = dto.participantIds,
                            grants = dto.grants,
                            partial = dto.partial,
                            sourceEventIdsByUser = dto.sourceEvents.associate { it.userId to it.eventId },
                        )
                    }
                }.fold(
                    onSuccess = { Either.Right(it) },
                    onFailure = { Either.Left(MessageError(ErrorCodes.GENERIC)) },
                )
            }
        }
    }

    override suspend fun propose(
        friendIds: List<String>,
        startAt: Instant,
        endAt: Instant,
        body: String,
    ): Either<BaseError, CommonWindowProposeResult> {
        return when (
            val result = safeApiCall {
                api.propose(
                    ProposeCommonWindowRequestDto(
                        friendIds = friendIds,
                        startAt = startAt.toString(),
                        endAt = endAt.toString(),
                        body = body,
                    ),
                )
            }
        ) {
            is Either.Left -> Either.Left(result.value)
            is Either.Right -> Either.Right(
                CommonWindowProposeResult(
                    hostEventId = result.value.hostEventId,
                    targetEventIds = result.value.targets.map { it.eventId }.distinct(),
                ),
            )
        }
    }

    private fun parseInstant(raw: String): Instant =
        runCatching { Instant.parse(raw) }
            .recoverCatching { Instant.parse(raw.replace(" ", "T")) }
            .getOrElse { error("Bad instant: $raw") }
}
