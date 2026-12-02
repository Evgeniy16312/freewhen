package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject

interface UpdateDisplayNameUseCase {
    operator fun invoke(displayName: String): FlowBaseErrorWrapper<AuthSession>
}

class UpdateDisplayNameUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : UpdateDisplayNameUseCase {
    override fun invoke(displayName: String): FlowBaseErrorWrapper<AuthSession> =
        repository.updateDisplayName(displayName)
}
