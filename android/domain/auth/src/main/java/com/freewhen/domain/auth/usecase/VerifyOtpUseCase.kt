package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject

interface VerifyOtpUseCase {
    operator fun invoke(params: VerifyOtpParams): FlowBaseErrorWrapper<AuthSession>
}

data class VerifyOtpParams(
    val phone: String,
    val code: String,
)

class VerifyOtpUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : VerifyOtpUseCase {
    override fun invoke(params: VerifyOtpParams): FlowBaseErrorWrapper<AuthSession> =
        repository.verifyOtp(
            phone = params.phone,
            code = params.code,
        )
}
