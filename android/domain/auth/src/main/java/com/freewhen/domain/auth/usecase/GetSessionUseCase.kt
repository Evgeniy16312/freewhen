package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject

interface GetSessionUseCase {
    operator fun invoke(): FlowBaseErrorWrapper<AuthSession?>
}

class GetSessionUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : GetSessionUseCase {
    override fun invoke(): FlowBaseErrorWrapper<AuthSession?> = repository.getSession()
}
