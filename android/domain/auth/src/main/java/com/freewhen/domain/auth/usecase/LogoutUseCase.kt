package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject

interface LogoutUseCase {
    operator fun invoke(): FlowBaseErrorWrapper<Unit>
}

class LogoutUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : LogoutUseCase {
    override fun invoke(): FlowBaseErrorWrapper<Unit> = repository.logout()
}
