package com.freewhen.domain.friends.usecase

import com.freewhen.core.either.Either
import com.freewhen.core.either.BaseError
import com.freewhen.domain.friends.model.CommonWindowProposeResult
import com.freewhen.domain.friends.repository.CommonWindowRepository
import java.time.Instant
import javax.inject.Inject

interface ProposeCommonWindowUseCase {
    suspend operator fun invoke(
        friendIds: List<String>,
        startAt: Instant,
        endAt: Instant,
        body: String,
    ): Either<BaseError, CommonWindowProposeResult>
}

class ProposeCommonWindowUseCaseImpl @Inject constructor(
    private val repository: CommonWindowRepository,
) : ProposeCommonWindowUseCase {
    override suspend fun invoke(
        friendIds: List<String>,
        startAt: Instant,
        endAt: Instant,
        body: String,
    ): Either<BaseError, CommonWindowProposeResult> =
        repository.propose(friendIds, startAt, endAt, body)
}
