package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject

interface DeleteAccountUseCase {
    operator fun invoke(): FlowBaseErrorWrapper<Unit>
}

class DeleteAccountUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : DeleteAccountUseCase {
    override fun invoke(): FlowBaseErrorWrapper<Unit> = repository.deleteAccount()
}
