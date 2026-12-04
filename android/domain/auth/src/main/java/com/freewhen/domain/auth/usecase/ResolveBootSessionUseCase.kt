package com.freewhen.domain.auth.usecase

import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject

interface ResolveBootSessionUseCase {
    suspend operator fun invoke(): AuthSession?
}

class ResolveBootSessionUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : ResolveBootSessionUseCase {
    override suspend fun invoke(): AuthSession? = repository.resolveBootSession()
}
