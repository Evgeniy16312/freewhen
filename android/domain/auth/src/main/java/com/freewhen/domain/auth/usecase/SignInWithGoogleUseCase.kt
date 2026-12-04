package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.model.RuPhoneNumber
import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject

interface SignInWithGoogleUseCase {
    operator fun invoke(params: SignInWithGoogleParams): FlowBaseErrorWrapper<AuthSession>
}

data class SignInWithGoogleParams(
    val idToken: String,
    val email: String,
    val displayName: String,
    val phoneNumber: String = "",
    val profilePictureUrl: String? = null,
)

class SignInWithGoogleUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : SignInWithGoogleUseCase {
    override fun invoke(params: SignInWithGoogleParams): FlowBaseErrorWrapper<AuthSession> {
        val email = params.email.trim().ifBlank { "user@gmail.com" }
        val displayName = params.displayName.trim().ifBlank {
            email.substringBefore("@").ifBlank { "User" }
        }
        val national = RuPhoneNumber.nationalDigits(params.phoneNumber)
        // Телефон из Google часто пустой — не блокируем вход.
        val e164 = national.takeIf { it.length == 10 }?.let { RuPhoneNumber.toE164OrNull(it) }
        return repository.signInWithGoogle(
            idToken = params.idToken,
            email = email,
            displayName = displayName,
            phoneNumber = e164,
            profilePictureUrl = params.profilePictureUrl,
        )
    }
}
