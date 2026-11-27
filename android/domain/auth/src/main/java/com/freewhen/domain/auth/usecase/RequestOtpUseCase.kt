package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject

interface RequestOtpUseCase {
    operator fun invoke(params: RequestOtpParams): FlowBaseErrorWrapper<Unit>
}

data class RequestOtpParams(
    val phone: String,
)

class RequestOtpUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : RequestOtpUseCase {
    override fun invoke(params: RequestOtpParams): FlowBaseErrorWrapper<Unit> =
        repository.requestOtp(params.phone)
}
