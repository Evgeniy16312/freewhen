package com.freewhen.domain.friends.repository

import com.freewhen.core.either.Either
import com.freewhen.core.either.BaseError
import com.freewhen.domain.friends.model.CommonWindow
import com.freewhen.domain.friends.model.CommonWindowProposeResult
import java.time.Instant

interface CommonWindowRepository {
    suspend fun findWindows(
        friendIds: List<String>,
        days: Int = 7,
        minDurationMinutes: Int = 45,
    ): Either<BaseError, List<CommonWindow>>

    suspend fun propose(
        friendIds: List<String>,
        startAt: Instant,
        endAt: Instant,
        body: String,
    ): Either<BaseError, CommonWindowProposeResult>
}
