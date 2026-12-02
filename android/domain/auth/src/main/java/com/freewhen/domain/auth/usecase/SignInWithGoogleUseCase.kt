package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject

interface SignInWithGoogleUseCase {
    operator fun invoke(params: SignInWithGoogleParams): FlowBaseErrorWrapper<AuthSession>
}

data class SignInWithGoogleParams(
    val idToken: String,
    val email: String,
    val displayName: String,
)

class SignInWithGoogleUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : SignInWithGoogleUseCase {
    override fun invoke(params: SignInWithGoogleParams): FlowBaseErrorWrapper<AuthSession> =
        repository.signInWithGoogle(
            idToken = params.idToken,
            email = params.email,
            displayName = params.displayName,
        )
}
