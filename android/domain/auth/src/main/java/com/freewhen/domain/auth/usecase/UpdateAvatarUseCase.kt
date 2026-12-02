package com.freewhen.domain.auth.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.repository.AuthRepository
import javax.inject.Inject

interface UpdateAvatarUseCase {
    operator fun invoke(sourceUri: String): FlowBaseErrorWrapper<AuthSession>
}

class UpdateAvatarUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : UpdateAvatarUseCase {
    override fun invoke(sourceUri: String): FlowBaseErrorWrapper<AuthSession> =
        repository.updateAvatar(sourceUri)
}

interface ClearAvatarUseCase {
    operator fun invoke(): FlowBaseErrorWrapper<AuthSession>
}

class ClearAvatarUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : ClearAvatarUseCase {
    override fun invoke(): FlowBaseErrorWrapper<AuthSession> = repository.clearAvatar()
}
