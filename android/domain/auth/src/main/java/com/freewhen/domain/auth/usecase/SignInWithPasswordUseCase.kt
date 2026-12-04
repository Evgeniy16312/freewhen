package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.Either
import com.freewhen.core.either.ErrorCodes
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.model.PasswordPolicy
import com.freewhen.domain.auth.repository.AuthRepository
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

interface SignInWithPasswordUseCase {
    operator fun invoke(params: SignInWithPasswordParams): FlowBaseErrorWrapper<AuthSession>
}

data class SignInWithPasswordParams(
    val email: String,
    val password: String,
    val isRegister: Boolean,
    val displayName: String = "",
)

class SignInWithPasswordUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : SignInWithPasswordUseCase {
    override fun invoke(params: SignInWithPasswordParams): FlowBaseErrorWrapper<AuthSession> {
        val email = params.email.trim().lowercase()
        if (email.isBlank() || '@' !in email) {
            return flow { emit(Either.Left(MessageError(ErrorCodes.EMAIL_INVALID))) }
        }
        if (params.isRegister) {
            val passwordError = PasswordPolicy.validate(params.password)
            if (passwordError != null) {
                return flow { emit(Either.Left(MessageError(passwordError))) }
            }
            return repository.registerWithPassword(
                email = email,
                password = params.password,
                displayName = params.displayName.trim(),
            )
        }
        if (params.password.isEmpty()) {
            return flow { emit(Either.Left(MessageError(ErrorCodes.PASSWORD_REQUIRED))) }
        }
        return repository.loginWithPassword(
            email = email,
            password = params.password,
        )
    }
}
