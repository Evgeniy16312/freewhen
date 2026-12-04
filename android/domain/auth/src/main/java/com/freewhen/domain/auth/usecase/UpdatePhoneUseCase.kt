package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.Either
import com.freewhen.core.either.ErrorCodes
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.model.RuPhoneNumber
import com.freewhen.domain.auth.repository.AuthRepository
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

interface UpdatePhoneUseCase {
    operator fun invoke(phoneNumber: String): FlowBaseErrorWrapper<AuthSession>
}

class UpdatePhoneUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : UpdatePhoneUseCase {
    override fun invoke(phoneNumber: String): FlowBaseErrorWrapper<AuthSession> {
        val national = RuPhoneNumber.nationalDigits(phoneNumber)
        if (national.length != 10) {
            return flow {
                emit(Either.Left(MessageError(ErrorCodes.PHONE_INVALID)))
            }
        }
        val e164 = RuPhoneNumber.toE164OrNull(national)
            ?: return flow { emit(Either.Left(MessageError(ErrorCodes.PHONE_INVALID))) }
        return repository.updatePhoneNumber(e164)
    }
}
