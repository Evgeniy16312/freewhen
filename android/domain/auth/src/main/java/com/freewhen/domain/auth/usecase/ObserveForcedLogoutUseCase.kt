package com.freewhen.domain.auth.usecase

import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

interface ObserveForcedLogoutUseCase {
    operator fun invoke(): Flow<Unit>
}

class ObserveForcedLogoutUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : ObserveForcedLogoutUseCase {
    override fun invoke(): Flow<Unit> = repository.observeForcedLogout()
}
