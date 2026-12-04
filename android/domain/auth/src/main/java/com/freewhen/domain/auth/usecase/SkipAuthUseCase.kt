package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.Either
import com.freewhen.core.either.ErrorCodes
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.domain.auth.model.AuthEnvironment
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.repository.AuthRepository
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

interface SkipAuthUseCase {
    operator fun invoke(): FlowBaseErrorWrapper<AuthSession>
}

class SkipAuthUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
    private val authEnvironment: AuthEnvironment,
) : SkipAuthUseCase {
    override fun invoke(): FlowBaseErrorWrapper<AuthSession> {
        if (!authEnvironment.allowSkipAuth) {
            return flow {
                emit(Either.Left(MessageError(ErrorCodes.SKIP_AUTH_DISABLED)))
            }
        }
        return repository.skipAuth()
    }
}
