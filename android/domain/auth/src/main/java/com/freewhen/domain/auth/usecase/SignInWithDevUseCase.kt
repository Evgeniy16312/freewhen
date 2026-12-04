package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.Either
import com.freewhen.core.either.ErrorCodes
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.domain.auth.model.AuthEnvironment
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.model.RuPhoneNumber
import com.freewhen.domain.auth.repository.AuthRepository
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

interface SignInWithDevUseCase {
    operator fun invoke(params: SignInWithDevParams): FlowBaseErrorWrapper<AuthSession>
}

data class SignInWithDevParams(
    val email: String,
    val displayName: String = "",
    val phoneNumber: String = "",
)

class SignInWithDevUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
    private val authEnvironment: AuthEnvironment,
) : SignInWithDevUseCase {
    override fun invoke(params: SignInWithDevParams): FlowBaseErrorWrapper<AuthSession> {
        if (!authEnvironment.allowSkipAuth) {
            return flow {
                emit(Either.Left(MessageError(ErrorCodes.DEV_AUTH_DISABLED)))
            }
        }
        val email = params.email.trim()
        if (email.length < 3 || '@' !in email) {
            return flow { emit(Either.Left(MessageError(ErrorCodes.EMAIL_INVALID))) }
        }
        // Повторный вход: достаточно email. Пустое имя — сервер не перезапишет существующее.
        val displayName = params.displayName.trim()
        val national = RuPhoneNumber.nationalDigits(params.phoneNumber)
        val e164 = when {
            national.isEmpty() -> null
            national.length != 10 -> {
                return flow {
                    emit(Either.Left(MessageError(ErrorCodes.PHONE_INVALID_OR_EMPTY)))
                }
            }
            else -> RuPhoneNumber.toE164OrNull(national)
        }
        return repository.signInWithDev(
            email = email,
            displayName = displayName,
            phoneNumber = e164,
        )
    }
}
