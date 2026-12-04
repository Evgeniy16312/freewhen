package com.freewhen.domain.friends.usecase

import com.freewhen.core.either.Either
import com.freewhen.core.either.BaseError
import com.freewhen.domain.friends.model.CommonWindow
import com.freewhen.domain.friends.repository.CommonWindowRepository
import javax.inject.Inject

interface FindCommonWindowsUseCase {
    suspend operator fun invoke(
        friendIds: List<String>,
        days: Int = 7,
        minDurationMinutes: Int = 45,
    ): Either<BaseError, List<CommonWindow>>
}

class FindCommonWindowsUseCaseImpl @Inject constructor(
    private val repository: CommonWindowRepository,
) : FindCommonWindowsUseCase {
    override suspend fun invoke(
        friendIds: List<String>,
        days: Int,
        minDurationMinutes: Int,
    ): Either<BaseError, List<CommonWindow>> =
        repository.findWindows(friendIds, days, minDurationMinutes)
}
